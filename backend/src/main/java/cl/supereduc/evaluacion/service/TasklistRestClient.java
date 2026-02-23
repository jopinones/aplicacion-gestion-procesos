package cl.supereduc.evaluacion.service;

import cl.supereduc.evaluacion.dto.TareaDto;
import cl.supereduc.evaluacion.exception.ApiException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.*;
import java.util.function.Supplier;

/**
 * Cliente REST para la API de Tasklist de Camunda 8.8.
 *
 * En Camunda 8.8 el Docker Developer Quickstart expone un único contenedor
 * "orchestration" con la REST API en puerto 8088 (host) -> 8080 (container).
 *
 * Autenticación: cookie de sesión via POST /api/login con JSON {"username","password"}.
 */
@Service
public class TasklistRestClient {

    private static final Logger log = LoggerFactory.getLogger(TasklistRestClient.class);

    @Value("${camunda.tasklist.base-url:http://localhost:8088}")
    private String tasklistBaseUrl;

    @Value("${camunda.auth.username:demo}")
    private String username;

    @Value("${camunda.auth.password:demo}")
    private String password;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private volatile String sessionCookie;

    // ── API pública ──────────────────────────────────────────────────────────

    public List<TareaDto> searchTasks() {
        return executeWithRetry(this::doSearchTasks);
    }

    // ── Búsqueda de tareas ───────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private List<TareaDto> doSearchTasks() {
        RestClient client = buildClient();
        Map<String, Object> body = Map.of("state", "CREATED", "pageSize", 50);

        List<Map<String, Object>> rawTasks = client.post()
                .uri("/v1/tasks/search")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(List.class);

        if (rawTasks == null) return Collections.emptyList();

        List<TareaDto> result = new ArrayList<>();
        for (Map<String, Object> task : rawTasks) {
            String taskId   = (String) task.get("id");
            String nombre   = (String) task.get("name");
            String assignee = (String) task.get("assignee");
            Map<String, Object> variables = fetchVariables(client, taskId);
            result.add(new TareaDto(taskId, nombre, assignee, variables));
        }
        log.debug("Tareas encontradas en Tasklist: {}", result.size());
        return result;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> fetchVariables(RestClient client, String taskId) {
        try {
            List<Map<String, Object>> vars = client.post()
                    .uri("/v1/tasks/{id}/variables/search", taskId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of())
                    .retrieve()
                    .body(List.class);

            if (vars == null) return Collections.emptyMap();

            Map<String, Object> result = new LinkedHashMap<>();
            for (Map<String, Object> v : vars) {
                String name     = (String) v.get("name");
                String rawValue = (String) v.get("value");
                result.put(name, parseJsonValue(rawValue));
            }
            return result;
        } catch (Exception e) {
            log.warn("No se pudieron obtener variables para tarea {}: {}", taskId, e.getMessage());
            return Collections.emptyMap();
        }
    }

    // ── Autenticación por cookie (Camunda 8.8) ───────────────────────────────

    private synchronized void login() {
        log.info("Autenticando en Tasklist ({}) como '{}'", tasklistBaseUrl, username);
        try {
            var response = RestClient.builder()
                    .baseUrl(tasklistBaseUrl)
                    .build()
                    .post()
                    .uri("/api/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("username", username, "password", password))
                    .retrieve()
                    .toBodilessEntity();

            List<String> cookies = response.getHeaders().get(HttpHeaders.SET_COOKIE);
            if (cookies != null && !cookies.isEmpty()) {
                sessionCookie = cookies.stream()
                        .filter(c -> c.toLowerCase().contains("session") || c.toLowerCase().contains("camunda"))
                        .findFirst()
                        .orElse(cookies.getFirst())
                        .split(";")[0]
                        .trim();
                log.info("Sesión iniciada. Cookie obtenida correctamente.");
            } else {
                log.warn("Login respondio {} sin Set-Cookie. Se intentara sin cookie.", response.getStatusCode());
                sessionCookie = null;
            }
        } catch (Exception e) {
            sessionCookie = null;
            log.error("Error al hacer login en Tasklist: {}", e.getMessage());
            throw new ApiException(
                    "No se pudo autenticar en Tasklist (" + tasklistBaseUrl + "): " + e.getMessage(),
                    HttpStatus.SERVICE_UNAVAILABLE.value(), e);
        }
    }

    private RestClient buildClient() {
        RestClient.Builder builder = RestClient.builder().baseUrl(tasklistBaseUrl);
        if (sessionCookie != null) {
            builder.defaultHeader(HttpHeaders.COOKIE, sessionCookie);
        }
        return builder.build();
    }

    // ── Ejecución con reintento tras 401 ─────────────────────────────────────

    private <T> T executeWithRetry(Supplier<T> operation) {
        // Intento 1: sin cookie (puede que no requiera auth en dev mode)
        if (sessionCookie == null) {
            try {
                return operation.get();
            } catch (HttpClientErrorException.Unauthorized e) {
                log.info("Tasklist requiere autenticacion (401). Haciendo login...");
                login();
            } catch (Exception e) {
                handleConnectionError(e);
            }
        }

        // Intento 2: con cookie
        try {
            return operation.get();
        } catch (HttpClientErrorException.Unauthorized e) {
            log.warn("401 con cookie existente. Refrescando sesion...");
            sessionCookie = null;
            login();
        } catch (Exception e) {
            handleConnectionError(e);
        }

        // Intento 3: cookie recien refrescada
        try {
            return operation.get();
        } catch (Exception e) {
            log.error("Error definitivo al llamar a Tasklist: {}", e.getMessage(), e);
            throw wrapException(e);
        }
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private void handleConnectionError(Exception e) {
        String msg = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
        if (msg.contains("connection refused") || msg.contains("connect to") || msg.contains("timed out")) {
            throw new ApiException(
                    "No se puede conectar con Camunda Tasklist en " + tasklistBaseUrl +
                    ". Verifica que el contenedor 'orchestration' este corriendo (puerto 8088).",
                    HttpStatus.SERVICE_UNAVAILABLE.value(), e);
        }
        throw wrapException(e);
    }

    private ApiException wrapException(Exception e) {
        if (e instanceof ApiException ae) return ae;
        return new ApiException("Error al comunicarse con Tasklist: " + e.getMessage(),
                HttpStatus.SERVICE_UNAVAILABLE.value(), e);
    }

    private Object parseJsonValue(String jsonValue) {
        if (jsonValue == null) return null;
        try {
            return objectMapper.readValue(jsonValue, Object.class);
        } catch (Exception e) {
            return jsonValue;
        }
    }
}

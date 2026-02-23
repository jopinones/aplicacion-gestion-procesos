package cl.supereduc.evaluacion.service;

import cl.supereduc.evaluacion.dto.*;
import cl.supereduc.evaluacion.exception.ApiException;
import io.camunda.zeebe.client.ZeebeClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Servicio que gestiona las tareas de usuario del proceso de evaluación.
 *
 * <p>Estrategia dual:</p>
 * <ul>
 *   <li><strong>Listar tareas</strong> → Tasklist REST API (puerto 8082).</li>
 *   <li><strong>Asignar / Completar</strong> → ZeebeClient gRPC (puerto 26500).</li>
 * </ul>
 */
@Service
public class TareasService {

    private static final Logger log = LoggerFactory.getLogger(TareasService.class);

    private final ZeebeClient zeebeClient;
    private final TasklistRestClient tasklistRestClient;

    public TareasService(ZeebeClient zeebeClient, TasklistRestClient tasklistRestClient) {
        this.zeebeClient = zeebeClient;
        this.tasklistRestClient = tasklistRestClient;
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Listar tareas
    // ──────────────────────────────────────────────────────────────────────────

    public TareasResponse listarTareas() {
        List<TareaDto> tareas = tasklistRestClient.searchTasks();
        log.debug("Tareas activas encontradas: {}", tareas.size());
        return new TareasResponse(tareas);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Asignar tarea
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Asigna la tarea de usuario al usuario indicado usando el SDK Zeebe gRPC.
     */
    public Map<String, String> asignarTarea(String tareaId, AsignarTareaRequest request) {
        try {
            long taskKey = parseTaskKey(tareaId);
            log.info("Asignando tarea {} al usuario '{}'", taskKey, request.usuario());

            zeebeClient.newUserTaskAssignCommand(taskKey)
                    .assignee(request.usuario())
                    .send()
                    .join();

            log.info("Tarea {} asignada exitosamente a '{}'", taskKey, request.usuario());
            Map<String, String> response = new HashMap<>();
            response.put("mensaje", "Tarea asignada exitosamente a " + request.usuario());
            return response;

        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error al asignar tarea {}: {}", tareaId, e.getMessage(), e);
            throw new ApiException("Error al asignar tarea: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR.value(), e);
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Completar tarea
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Completa la tarea de usuario enviando las variables del proceso.
     * El Gateway XOR evaluará la variable {@code edad} para determinar
     * si el solicitante es Aprobado o Rechazado.
     */
    public Map<String, String> completarTarea(String tareaId, CompletarTareaRequest request) {
        try {
            long taskKey = parseTaskKey(tareaId);
            log.info("Completando tarea {} con variables: {}", taskKey,
                    request.variables() != null ? request.variables() : "{}");

            var command = zeebeClient.newUserTaskCompleteCommand(taskKey);
            if (request.variables() != null && !request.variables().isEmpty()) {
                command = command.variables(request.variables());
            }
            command.send().join();

            log.info("Tarea {} completada exitosamente", taskKey);
            Map<String, String> response = new HashMap<>();
            response.put("mensaje", "Tarea completada exitosamente");
            return response;

        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error al completar tarea {}: {}", tareaId, e.getMessage(), e);
            throw new ApiException("Error al completar tarea: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR.value(), e);
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Helpers
    // ──────────────────────────────────────────────────────────────────────────

    private long parseTaskKey(String tareaId) {
        try {
            return Long.parseLong(tareaId);
        } catch (NumberFormatException e) {
            throw new ApiException("ID de tarea inválido: " + tareaId,
                    HttpStatus.BAD_REQUEST.value());
        }
    }
}

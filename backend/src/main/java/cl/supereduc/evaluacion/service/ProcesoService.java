package cl.supereduc.evaluacion.service;

import cl.supereduc.evaluacion.dto.IniciarProcesoRequest;
import cl.supereduc.evaluacion.dto.IniciarProcesoResponse;
import cl.supereduc.evaluacion.exception.ApiException;
import io.camunda.zeebe.client.ZeebeClient;
import io.camunda.zeebe.client.api.response.ProcessInstanceEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Servicio que gestiona el inicio del proceso BPMN "proceso-evaluacion"
 * en Camunda 8 a través del SDK Zeebe Java Client (gRPC).
 */
@Service
public class ProcesoService {

    private static final Logger log = LoggerFactory.getLogger(ProcesoService.class);
    private static final String PROCESS_ID = "proceso-evaluacion";

    private final ZeebeClient zeebeClient;

    public ProcesoService(ZeebeClient zeebeClient) {
        this.zeebeClient = zeebeClient;
    }

    /**
     * Inicia una nueva instancia del proceso de evaluación con las variables
     * {@code nombre} y {@code edad} proporcionadas en el request.
     *
     * @param request datos del solicitante
     * @return clave de la instancia de proceso creada
     */
    public IniciarProcesoResponse iniciarProceso(IniciarProcesoRequest request) {
        try {
            log.info("Iniciando proceso '{}' para nombre='{}', edad={}",
                    PROCESS_ID, request.nombre(), request.edad());

            ProcessInstanceEvent event = zeebeClient
                    .newCreateInstanceCommand()
                    .bpmnProcessId(PROCESS_ID)
                    .latestVersion()
                    .variables(Map.of(
                            "nombre", request.nombre(),
                            "edad",   request.edad()
                    ))
                    .send()
                    .join();

            String key = String.valueOf(event.getProcessInstanceKey());
            log.info("Proceso iniciado exitosamente con processInstanceKey={}", key);

            return new IniciarProcesoResponse(key, "Proceso iniciado exitosamente");

        } catch (Exception e) {
            log.error("Error al iniciar proceso en Camunda: {}", e.getMessage(), e);
            throw new ApiException(
                    "Error al iniciar proceso en Camunda: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR.value(),
                    e);
        }
    }
}

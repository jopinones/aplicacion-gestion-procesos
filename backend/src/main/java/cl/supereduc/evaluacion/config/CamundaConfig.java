package cl.supereduc.evaluacion.config;

import io.camunda.zeebe.client.ZeebeClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.URI;

/**
 * Configuración del cliente Zeebe para Camunda 8.8.
 *
 * En Camunda 8.8 el ZeebeClient usa DOS transportes:
 *
 *   1. gRPC  (puerto 26500) → iniciar proceso (newCreateInstanceCommand)
 *   2. REST  (puerto 8088)  → asignar y completar tareas de usuario
 *                             (newUserTaskAssignCommand / newUserTaskCompleteCommand)
 *
 * Si NO se configura restAddress, el cliente usa el default 0.0.0.0:8080
 * que no existe, causando "Connection refused: getsockopt".
 */
@Configuration
public class CamundaConfig {

    private static final Logger log = LoggerFactory.getLogger(CamundaConfig.class);

    @Value("${camunda.zeebe.grpc-address:localhost:26500}")
    private String zeebeGrpcAddress;

    @Value("${camunda.zeebe.rest-address:http://localhost:8088}")
    private String zeebeRestAddress;

    @Bean(destroyMethod = "close")
    public ZeebeClient zeebeClient() {
        log.info("Iniciando ZeebeClient → gRPC: {} | REST: {}", zeebeGrpcAddress, zeebeRestAddress);

        return ZeebeClient.newClientBuilder()
                .gatewayAddress(zeebeGrpcAddress)        // gRPC: iniciar proceso
                .restAddress(URI.create(zeebeRestAddress)) // REST: asignar/completar tareas
                .usePlaintext()                            // sin TLS en desarrollo local
                .build();
    }
}

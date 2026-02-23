package cl.supereduc.evaluacion.service;

import cl.supereduc.evaluacion.dto.IniciarProcesoRequest;
import cl.supereduc.evaluacion.dto.IniciarProcesoResponse;
import cl.supereduc.evaluacion.exception.ApiException;
import io.camunda.zeebe.client.ZeebeClient;
import io.camunda.zeebe.client.api.ZeebeFuture;
import io.camunda.zeebe.client.api.command.CreateProcessInstanceCommandStep1;
import io.camunda.zeebe.client.api.response.ProcessInstanceEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProcesoServiceTest {

    @Mock ZeebeClient zeebeClient;
    @Mock CreateProcessInstanceCommandStep1 step1;
    @Mock CreateProcessInstanceCommandStep1.CreateProcessInstanceCommandStep2 step2;
    @Mock CreateProcessInstanceCommandStep1.CreateProcessInstanceCommandStep3 step3;
    @Mock ZeebeFuture<ProcessInstanceEvent> future;
    @Mock ProcessInstanceEvent event;

    ProcesoService procesoService;

    @BeforeEach
    void setUp() {
        procesoService = new ProcesoService(zeebeClient);
    }

    @Test
    void iniciarProceso_retornaKeyYMensaje() {
        // Arrange
        when(zeebeClient.newCreateInstanceCommand()).thenReturn(step1);
        when(step1.bpmnProcessId("proceso-evaluacion")).thenReturn(step2);
        when(step2.latestVersion()).thenReturn(step3);
        when(step3.variables(anyMap())).thenReturn(step3);
        when(step3.send()).thenReturn(future);
        when(future.join()).thenReturn(event);
        when(event.getProcessInstanceKey()).thenReturn(12345L);

        IniciarProcesoRequest request = new IniciarProcesoRequest("Juan Pérez", 25);

        // Act
        IniciarProcesoResponse response = procesoService.iniciarProceso(request);

        // Assert
        assertThat(response.processInstanceKey()).isEqualTo("12345");
        assertThat(response.mensaje()).isEqualTo("Proceso iniciado exitosamente");
    }

    @Test
    void iniciarProceso_lanzaApiException_cuandoCamundaFalla() {
        // Arrange
        when(zeebeClient.newCreateInstanceCommand()).thenThrow(new RuntimeException("Zeebe no disponible"));

        IniciarProcesoRequest request = new IniciarProcesoRequest("Test", 20);

        // Act & Assert
        assertThatThrownBy(() -> procesoService.iniciarProceso(request))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Error al iniciar proceso");
    }
}

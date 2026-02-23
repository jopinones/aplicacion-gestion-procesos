package cl.supereduc.evaluacion.service;

import cl.supereduc.evaluacion.dto.*;
import cl.supereduc.evaluacion.exception.ApiException;
import io.camunda.zeebe.client.ZeebeClient;
import io.camunda.zeebe.client.api.ZeebeFuture;
import io.camunda.zeebe.client.api.command.AssignUserTaskCommandStep1;
import io.camunda.zeebe.client.api.command.CompleteUserTaskCommandStep1;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TareasServiceTest {

    @Mock ZeebeClient zeebeClient;
    @Mock TasklistRestClient tasklistRestClient;
    @Mock AssignUserTaskCommandStep1 assignStep;
    @Mock CompleteUserTaskCommandStep1 completeStep;
    @Mock ZeebeFuture<Void> voidFuture;

    TareasService tareasService;

    @BeforeEach
    void setUp() {
        tareasService = new TareasService(zeebeClient, tasklistRestClient);
    }

    @Test
    void listarTareas_retornaListaDesdeTasklist() {
        // Arrange
        TareaDto tarea = new TareaDto("111", "Revisar Solicitud", null,
                Map.of("nombre", "Ana", "edad", 25));
        when(tasklistRestClient.searchTasks()).thenReturn(List.of(tarea));

        // Act
        TareasResponse response = tareasService.listarTareas();

        // Assert
        assertThat(response.tareas()).hasSize(1);
        assertThat(response.tareas().getFirst().tareaId()).isEqualTo("111");
    }

    @Test
    void listarTareas_retornaListaVacia_cuandoNoHayTareas() {
        when(tasklistRestClient.searchTasks()).thenReturn(Collections.emptyList());
        TareasResponse response = tareasService.listarTareas();
        assertThat(response.tareas()).isEmpty();
    }

    @Test
    void asignarTarea_exitoso() {
        // Arrange
        when(zeebeClient.newUserTaskAssignCommand(222L)).thenReturn(assignStep);
        when(assignStep.assignee("demo")).thenReturn(assignStep);
        when(assignStep.send()).thenReturn(voidFuture);
        doNothing().when(voidFuture).join();

        // Act
        Map<String, String> response = tareasService.asignarTarea("222",
                new AsignarTareaRequest("demo"));

        // Assert
        assertThat(response.get("mensaje")).contains("demo");
    }

    @Test
    void asignarTarea_lanzaApiException_conIdInvalido() {
        assertThatThrownBy(() -> tareasService.asignarTarea("no-es-numero",
                new AsignarTareaRequest("demo")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("ID de tarea inválido");
    }

    @Test
    void completarTarea_exitoso() {
        // Arrange
        when(zeebeClient.newUserTaskCompleteCommand(333L)).thenReturn(completeStep);
        when(completeStep.variables(anyMap())).thenReturn(completeStep);
        when(completeStep.send()).thenReturn(voidFuture);
        doNothing().when(voidFuture).join();

        // Act
        Map<String, String> response = tareasService.completarTarea("333",
                new CompletarTareaRequest(Map.of("aprobado", true)));

        // Assert
        assertThat(response.get("mensaje")).isEqualTo("Tarea completada exitosamente");
    }
}

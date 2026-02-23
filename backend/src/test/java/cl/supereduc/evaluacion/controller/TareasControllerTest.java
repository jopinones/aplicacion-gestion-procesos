package cl.supereduc.evaluacion.controller;

import cl.supereduc.evaluacion.dto.*;
import cl.supereduc.evaluacion.service.TareasService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TareasController.class)
class TareasControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockitoBean TareasService tareasService;

    @Test
    void listarTareas_retorna200_conListaDeTareas() throws Exception {
        TareaDto tarea = new TareaDto("111", "Revisar Solicitud", null,
                Map.of("nombre", "Ana", "edad", 25));
        when(tareasService.listarTareas())
                .thenReturn(new TareasResponse(List.of(tarea)));

        mockMvc.perform(get("/api/tareas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tareas").isArray())
                .andExpect(jsonPath("$.tareas[0].tareaId").value("111"))
                .andExpect(jsonPath("$.tareas[0].nombre").value("Revisar Solicitud"))
                .andExpect(jsonPath("$.tareas[0].usuarioAsignado").doesNotExist());
    }

    @Test
    void listarTareas_retorna200_conListaVacia() throws Exception {
        when(tareasService.listarTareas()).thenReturn(new TareasResponse(List.of()));

        mockMvc.perform(get("/api/tareas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tareas").isArray())
                .andExpect(jsonPath("$.tareas").isEmpty());
    }

    @Test
    void asignarTarea_retorna200() throws Exception {
        when(tareasService.asignarTarea(eq("111"), any()))
                .thenReturn(Map.of("mensaje", "Tarea asignada exitosamente a demo"));

        mockMvc.perform(post("/api/tareas/111/asignar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "usuario": "demo" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Tarea asignada exitosamente a demo"));
    }

    @Test
    void asignarTarea_retorna400_sinUsuario() throws Exception {
        mockMvc.perform(post("/api/tareas/111/asignar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "usuario": "" }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void completarTarea_retorna200() throws Exception {
        when(tareasService.completarTarea(eq("111"), any()))
                .thenReturn(Map.of("mensaje", "Tarea completada exitosamente"));

        mockMvc.perform(post("/api/tareas/111/completar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "variables": { "aprobado": true } }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Tarea completada exitosamente"));
    }
}

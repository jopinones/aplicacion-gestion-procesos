package cl.supereduc.evaluacion.controller;

import cl.supereduc.evaluacion.dto.IniciarProcesoResponse;
import cl.supereduc.evaluacion.exception.ApiException;
import cl.supereduc.evaluacion.service.ProcesoService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProcesoController.class)
class ProcesoControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockitoBean ProcesoService procesoService;

    @Test
    void iniciarProceso_retorna200_conDatosValidos() throws Exception {
        when(procesoService.iniciarProceso(any()))
                .thenReturn(new IniciarProcesoResponse("12345", "Proceso iniciado exitosamente"));

        mockMvc.perform(post("/api/proceso/iniciar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "nombre": "Juan Pérez", "edad": 25 }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.processInstanceKey").value("12345"))
                .andExpect(jsonPath("$.mensaje").value("Proceso iniciado exitosamente"));
    }

    @Test
    void iniciarProceso_retorna400_conNombreVacio() throws Exception {
        mockMvc.perform(post("/api/proceso/iniciar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "nombre": "", "edad": 25 }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalle.nombre").exists());
    }

    @Test
    void iniciarProceso_retorna400_conEdadFueraDeRango() throws Exception {
        mockMvc.perform(post("/api/proceso/iniciar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "nombre": "Test", "edad": 200 }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void iniciarProceso_retorna400_sinEdad() throws Exception {
        mockMvc.perform(post("/api/proceso/iniciar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "nombre": "Test" }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void iniciarProceso_retorna503_cuandoCamundaNoDisponible() throws Exception {
        when(procesoService.iniciarProceso(any()))
                .thenThrow(new ApiException("Camunda no disponible", 503));

        mockMvc.perform(post("/api/proceso/iniciar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "nombre": "Test", "edad": 20 }
                                """))
                .andExpect(status().isServiceUnavailable());
    }
}

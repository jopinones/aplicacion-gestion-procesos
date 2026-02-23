package cl.supereduc.evaluacion.controller;

import cl.supereduc.evaluacion.dto.IniciarProcesoRequest;
import cl.supereduc.evaluacion.dto.IniciarProcesoResponse;
import cl.supereduc.evaluacion.service.ProcesoService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Controlador REST para iniciar el proceso de evaluación.
 *
 * <p>POST /api/proceso/iniciar</p>
 */
@RestController
@RequestMapping("/api/proceso")
public class ProcesoController {

    private final ProcesoService procesoService;

    public ProcesoController(ProcesoService procesoService) {
        this.procesoService = procesoService;
    }

    /**
     * Inicia una nueva instancia del proceso de evaluación.
     *
     * @param request nombre y edad del solicitante
     * @return clave de la instancia creada y mensaje de confirmación
     */
    @PostMapping("/iniciar")
    public ResponseEntity<IniciarProcesoResponse> iniciarProceso(
            @Valid @RequestBody IniciarProcesoRequest request) {
        IniciarProcesoResponse response = procesoService.iniciarProceso(request);
        return ResponseEntity.ok(response);
    }
}

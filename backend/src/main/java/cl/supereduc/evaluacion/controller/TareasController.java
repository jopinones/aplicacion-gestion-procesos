package cl.supereduc.evaluacion.controller;

import cl.supereduc.evaluacion.dto.*;
import cl.supereduc.evaluacion.service.TareasService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Controlador REST para la gestión de tareas de usuario.
 *
 * <ul>
 *   <li>GET  /api/tareas               — Listar tareas activas</li>
 *   <li>POST /api/tareas/{id}/asignar  — Asignar tarea a usuario</li>
 *   <li>POST /api/tareas/{id}/completar — Completar tarea</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/tareas")
public class TareasController {

    private final TareasService tareasService;

    public TareasController(TareasService tareasService) {
        this.tareasService = tareasService;
    }

    /**
     * Obtiene todas las tareas activas del proceso de evaluación.
     */
    @GetMapping
    public ResponseEntity<TareasResponse> listarTareas() {
        return ResponseEntity.ok(tareasService.listarTareas());
    }

    /**
     * Asigna la tarea especificada al usuario indicado en el cuerpo.
     */
    @PostMapping("/{tareaId}/asignar")
    public ResponseEntity<Map<String, String>> asignarTarea(
            @PathVariable String tareaId,
            @Valid @RequestBody AsignarTareaRequest request) {
        return ResponseEntity.ok(tareasService.asignarTarea(tareaId, request));
    }

    /**
     * Completa la tarea especificada con las variables proporcionadas.
     */
    @PostMapping("/{tareaId}/completar")
    public ResponseEntity<Map<String, String>> completarTarea(
            @PathVariable String tareaId,
            @RequestBody(required = false) CompletarTareaRequest request) {
        // Si no envían body, construir un request vacío
        if (request == null) {
            request = new CompletarTareaRequest(null);
        }
        return ResponseEntity.ok(tareasService.completarTarea(tareaId, request));
    }
}

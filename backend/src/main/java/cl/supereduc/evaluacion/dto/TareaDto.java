package cl.supereduc.evaluacion.dto;

import java.util.Map;

/**
 * Representa una tarea de usuario activa en el proceso de evaluación.
 */
public record TareaDto(
        String tareaId,
        String nombre,
        String usuarioAsignado,
        Map<String, Object> variables
) {}

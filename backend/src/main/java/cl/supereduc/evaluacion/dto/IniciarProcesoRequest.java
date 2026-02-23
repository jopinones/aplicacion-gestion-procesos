package cl.supereduc.evaluacion.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Cuerpo de la petición para iniciar el proceso de evaluación.
 */
public record IniciarProcesoRequest(
        @NotBlank(message = "El nombre es obligatorio")
        String nombre,

        @NotNull(message = "La edad es obligatoria")
        @Min(value = 1, message = "La edad debe ser al menos 1")
        @Max(value = 120, message = "La edad no puede superar 120")
        Integer edad
) {}

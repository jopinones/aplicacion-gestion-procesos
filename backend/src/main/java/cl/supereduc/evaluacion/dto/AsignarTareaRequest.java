package cl.supereduc.evaluacion.dto;

import jakarta.validation.constraints.NotBlank;

public record AsignarTareaRequest(
        @NotBlank(message = "El usuario es obligatorio")
        String usuario
) {}

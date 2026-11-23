package mx.com.mesaregia.seguridad.api.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
    @NotBlank @Size(max = 150) String username,
    @NotBlank String password) {
}

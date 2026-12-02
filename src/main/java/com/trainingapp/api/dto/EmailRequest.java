package com.trainingapp.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "E-mail da conta que vai receber o link")
public record EmailRequest(@NotBlank @Email @Size(max = 254) String email) {
}

package com.github.matheusmarqs1.study_slot.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
    @NotBlank(message = "Email is required")
    @Size(max = 160, message = "Email cannot exceed 160 characters")
    @Email(message = "Email is invalid")
    String email,

    @NotBlank(message = "Password is required")
    String password
) {

}

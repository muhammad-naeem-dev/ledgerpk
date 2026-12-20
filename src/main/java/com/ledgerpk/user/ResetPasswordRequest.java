package com.ledgerpk.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record ResetPasswordRequest(

        @NotNull
        UUID challengeId,

        @NotBlank
        @Pattern(regexp = "^[0-9]{6}$", message = "must be 6 digits")
        String code,

        @NotBlank
        @Size(min = 8, max = 72, message = "must be 8 to 72 characters")
        String newPassword) {
}

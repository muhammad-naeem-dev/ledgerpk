package com.ledgerpk.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.util.UUID;

public record VerifyCodeRequest(

        @NotNull
        UUID challengeId,

        @NotBlank
        @Pattern(regexp = "^[0-9]{6}$", message = "must be 6 digits")
        String code) {
}

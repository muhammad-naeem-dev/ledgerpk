package com.ledgerpk.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ForgotPasswordRequest(

        @NotBlank
        @Pattern(regexp = "^\\+923[0-9]{9}$", message = "must look like +923001234567")
        String phone) {
}

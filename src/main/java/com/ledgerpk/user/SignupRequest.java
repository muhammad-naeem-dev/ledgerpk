package com.ledgerpk.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignupRequest(

        @NotBlank
        @Pattern(regexp = "^\\+923[0-9]{9}$", message = "must look like +923001234567")
        String phone,

        @NotBlank
        @Size(max = 100)
        String fullName,

        @NotBlank
        @Size(min = 8, max = 72, message = "must be 8 to 72 characters")   // BCrypt reads at most 72 bytes
        String password) {
}
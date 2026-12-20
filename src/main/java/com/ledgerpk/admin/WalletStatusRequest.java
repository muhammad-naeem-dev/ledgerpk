package com.ledgerpk.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record WalletStatusRequest(

        @NotBlank
        @Pattern(regexp = "^\\+923[0-9]{9}$", message = "must look like +923001234567")
        String phone,

        @NotBlank
        @Size(max = 200)
        String reason) {
}
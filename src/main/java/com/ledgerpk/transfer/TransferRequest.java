package com.ledgerpk.transfer;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

/** Amount is in paisa: 20000 = Rs 200. */
public record TransferRequest(

        @NotBlank
        @Pattern(regexp = "^\\+923[0-9]{9}$", message = "must look like +923001234567")
        String toPhone,

        @Positive
        @Max(value = 10_000_000, message = "must be at most 10000000 paisa (Rs 100,000)")
        long amount) {
}
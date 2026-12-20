package com.ledgerpk.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Every reversal needs a reason, kept for audit. */
public record ReversalRequest(@NotBlank @Size(max = 200) String reason) {
}

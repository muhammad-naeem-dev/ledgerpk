package com.ledgerpk.transfer;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/transfers")
public class TransferController {

    private final TransferService transferService;

    public TransferController(TransferService transferService) {
        this.transferService = transferService;
    }

    @PostMapping
    public ResponseEntity<Object> send(@AuthenticationPrincipal Jwt jwt,
                                       @RequestHeader("Idempotency-Key") String idempotencyKey,
                                       @Valid @RequestBody TransferRequest request) {
        TransferResponse transfer = transferService.send(UUID.fromString(jwt.getSubject()), idempotencyKey, request);
        if (transfer.status() == TransferStatus.REJECTED) {
            // 422: the request was fine, but the money could not move (e.g. not enough balance).
            ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(422),
                    "Transfer was rejected: " + transfer.failureCode());
            problem.setProperty("code", transfer.failureCode());
            problem.setProperty("transferId", transfer.transferId());
            return ResponseEntity.status(422).body(problem);
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(transfer);
    }

    @GetMapping("/{transferId}")
    public TransferDetails details(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID transferId) {
        return transferService.details(UUID.fromString(jwt.getSubject()), transferId);
    }
}

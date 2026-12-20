package com.ledgerpk.transfer;

import com.ledgerpk.shared.ApiException;
import org.springframework.http.HttpStatus;

/** Also used for someone else's transfer, so the answer does not reveal that it exists. */
public class TransferNotFoundException extends ApiException {

    public TransferNotFoundException() {
        super(HttpStatus.NOT_FOUND, "TRANSFER_NOT_FOUND", "Transfer not found");
    }
}

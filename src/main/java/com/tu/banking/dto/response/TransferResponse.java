package com.tu.banking.dto.response;

import java.util.UUID;

public record TransferResponse(UUID reference, TransactionResponse outgoing, TransactionResponse incoming) {
}

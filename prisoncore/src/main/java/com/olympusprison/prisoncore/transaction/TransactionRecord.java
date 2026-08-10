package com.olympusprison.prisoncore.transaction;

import com.olympusprison.prisoncore.economy.BalanceChange;
import java.util.UUID;

public record TransactionRecord(UUID id, long seasonId, String type, UUID actor, UUID subject,
                                String source, BalanceChange leg) {
    public TransactionRecord {
        if (id == null || type == null || type.isBlank() || source == null || source.isBlank()) {
            throw new IllegalArgumentException("Transaction identity, type and source are required");
        }
        if (leg == null || !leg.successful()) {
            throw new IllegalArgumentException("Only successful balance changes may be committed");
        }
    }
}

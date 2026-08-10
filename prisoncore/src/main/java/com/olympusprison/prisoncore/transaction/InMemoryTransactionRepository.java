package com.olympusprison.prisoncore.transaction;

import java.util.concurrent.CompletableFuture;

public final class InMemoryTransactionRepository implements TransactionRepository {
    @Override
    public CompletableFuture<Void> commit(TransactionRecord transaction) {
        return CompletableFuture.completedFuture(null);
    }
}

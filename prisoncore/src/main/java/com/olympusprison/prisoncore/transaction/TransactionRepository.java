package com.olympusprison.prisoncore.transaction;

import java.util.concurrent.CompletableFuture;

public interface TransactionRepository {
    CompletableFuture<Void> commit(TransactionRecord transaction);
}

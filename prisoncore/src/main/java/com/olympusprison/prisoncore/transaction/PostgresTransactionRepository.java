package com.olympusprison.prisoncore.transaction;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

public final class PostgresTransactionRepository implements TransactionRepository {
    private final DataSource dataSource;
    private final Executor executor;

    public PostgresTransactionRepository(DataSource dataSource, Executor executor) {
        this.dataSource = dataSource;
        this.executor = executor;
    }

    @Override
    public CompletableFuture<Void> commit(TransactionRecord transaction) {
        return CompletableFuture.runAsync(() -> commitBlocking(transaction), executor);
    }

    private void commitBlocking(TransactionRecord transaction) {
        try (Connection connection = dataSource.getConnection()) {
            try {
                try (PreparedStatement header = connection.prepareStatement("""
                        INSERT INTO transactions(id,season_id,transaction_type,status,actor_uuid,subject_uuid,source,committed_at)
                        VALUES (?,?,?,'COMMITTED',?,?,?,now())
                        """)) {
                    header.setObject(1, transaction.id()); header.setLong(2, transaction.seasonId());
                    header.setString(3, transaction.type()); header.setObject(4, transaction.actor());
                    header.setObject(5, transaction.subject()); header.setString(6, transaction.source());
                    header.executeUpdate();
                }
                try (PreparedStatement leg = connection.prepareStatement("""
                        INSERT INTO transaction_legs(transaction_id,leg_no,player_uuid,resource_type,before_value,delta_value,after_value)
                        VALUES (?,1,?,?,?,?,?)
                        """)) {
                    leg.setObject(1, transaction.id()); leg.setObject(2, transaction.subject());
                    leg.setString(3, transaction.leg().resource().name());
                    leg.setBigDecimal(4, new BigDecimal(transaction.leg().before()));
                    leg.setBigDecimal(5, new BigDecimal(transaction.leg().delta()));
                    leg.setBigDecimal(6, new BigDecimal(transaction.leg().after()));
                    leg.executeUpdate();
                }
                connection.commit();
            } catch (Exception exception) {
                connection.rollback();
                throw exception;
            }
        } catch (Exception exception) {
            throw new IllegalStateException("Could not commit transaction " + transaction.id(), exception);
        }
    }
}

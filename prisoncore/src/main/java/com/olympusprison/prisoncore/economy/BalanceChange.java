package com.olympusprison.prisoncore.economy;

import java.math.BigInteger;

public record BalanceChange(Status status, Resource resource, BigInteger before,
                            BigInteger delta, BigInteger after) {
    public enum Status { SUCCESS, INVALID_AMOUNT, INSUFFICIENT_FUNDS }
    public enum Resource { MONEY, TOKENS }

    public boolean successful() {
        return status == Status.SUCCESS;
    }
}

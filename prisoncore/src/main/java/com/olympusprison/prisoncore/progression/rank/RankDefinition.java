package com.olympusprison.prisoncore.progression.rank;

import java.math.BigDecimal;
import java.math.BigInteger;

public record RankDefinition(char letter, int index, BigInteger costToNext, BigDecimal saleMultiplier) {
    public RankDefinition {
        if (letter < 'A' || letter > 'Z' || index != letter - 'A') {
            throw new IllegalArgumentException("Rank definition must be A-Z with matching index");
        }
        if (costToNext.signum() < 0 || saleMultiplier.compareTo(BigDecimal.ONE) < 0) {
            throw new IllegalArgumentException("Rank values cannot be negative");
        }
    }

    public boolean isFinalRank() {
        return letter == 'Z';
    }
}

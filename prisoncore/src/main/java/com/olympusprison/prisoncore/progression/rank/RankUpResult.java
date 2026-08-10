package com.olympusprison.prisoncore.progression.rank;

import java.math.BigInteger;

public record RankUpResult(Status status, char previousRank, char currentRank,
                           BigInteger spent, BigInteger remainingMoney, int ranksAdvanced) {
    public enum Status { SUCCESS, INSUFFICIENT_FUNDS, ALREADY_MAX_RANK }
}

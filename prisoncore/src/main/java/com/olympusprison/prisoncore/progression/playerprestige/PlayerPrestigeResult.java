package com.olympusprison.prisoncore.progression.playerprestige;

import java.math.BigDecimal;
import java.math.BigInteger;

public record PlayerPrestigeResult(Status status, int previousPrestige, int currentPrestige,
                                   BigInteger requiredMoney, BigInteger moneyReset,
                                   BigDecimal newMoneyMultiplier) {
    public enum Status { SUCCESS, RANK_Z_REQUIRED, INSUFFICIENT_FUNDS, MAX_PRESTIGE }
}

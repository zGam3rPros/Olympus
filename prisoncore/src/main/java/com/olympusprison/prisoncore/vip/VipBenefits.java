package com.olympusprison.prisoncore.vip;

import java.math.BigDecimal;

public record VipBenefits(BigDecimal moneyMultiplier, BigDecimal tokenMultiplier,
                          BigDecimal pickaxeXpMultiplier, int privateVaults, int homes) {
    public VipBenefits {
        if (moneyMultiplier.signum() <= 0 || tokenMultiplier.signum() <= 0
            || pickaxeXpMultiplier.signum() <= 0 || privateVaults < 1 || homes < 1) {
            throw new IllegalArgumentException("VIP benefits must be positive");
        }
    }
}

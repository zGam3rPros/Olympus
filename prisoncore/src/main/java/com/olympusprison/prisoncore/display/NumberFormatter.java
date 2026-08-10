package com.olympusprison.prisoncore.display;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;

public final class NumberFormatter {
    private static final String[] SUFFIXES = {"", "K", "M", "B", "T", "Qa", "Qi", "Sx", "Sp", "Oc", "No", "Dc"};
    private NumberFormatter() {}

    public static String compact(BigInteger value) {
        BigInteger absolute = value.abs();
        int group = Math.min(SUFFIXES.length - 1, Math.max(0, (absolute.toString().length() - 1) / 3));
        if (group == 0) return value.toString();
        BigDecimal divisor = BigDecimal.valueOf(1000).pow(group);
        BigDecimal scaled = new BigDecimal(value).divide(divisor, 2, RoundingMode.DOWN).stripTrailingZeros();
        return scaled.toPlainString() + SUFFIXES[group];
    }
}

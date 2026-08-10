package com.olympusprison.prisoncore.progression.rank;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.math.BigInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RankCatalogTest {
    private final RankCatalog catalog = new RankCatalog(
        new RankCostCalculator(BigInteger.valueOf(25_000), new BigDecimal("1.55")),
        new RankMultiplierCalculator(BigDecimal.ONE, new BigDecimal("14.0")));

    @Test
    void exposesAllRanksAndExactEndpoints() {
        assertEquals(26, catalog.definitions().size());
        assertEquals(BigInteger.valueOf(25_000), catalog.definition('A').costToNext());
        assertEquals(BigInteger.ZERO, catalog.definition('Z').costToNext());
        assertEquals(new BigDecimal("1.000000"), catalog.definition('A').saleMultiplier());
        assertEquals(new BigDecimal("14.000000"), catalog.definition('Z').saleMultiplier());
    }

    @Test
    void costsAndMultipliersIncreaseMonotonically() {
        for (char rank = 'B'; rank <= 'Y'; rank++) {
            assertTrue(catalog.definition(rank).costToNext()
                .compareTo(catalog.definition((char) (rank - 1)).costToNext()) > 0);
            assertTrue(catalog.definition(rank).saleMultiplier()
                .compareTo(catalog.definition((char) (rank - 1)).saleMultiplier()) > 0);
        }
    }
}

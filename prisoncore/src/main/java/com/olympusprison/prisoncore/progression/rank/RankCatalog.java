package com.olympusprison.prisoncore.progression.rank;

import java.util.List;
import java.util.stream.IntStream;

public final class RankCatalog {
    private final List<RankDefinition> definitions;

    public RankCatalog(RankCostCalculator costs, RankMultiplierCalculator multipliers) {
        definitions = IntStream.range(0, 26)
            .mapToObj(index -> {
                char letter = (char) ('A' + index);
                return new RankDefinition(letter, index, costs.costToNext(letter), multipliers.multiplier(letter));
            }).toList();
    }

    public RankDefinition definition(char rank) {
        return definitions.get(RankCostCalculator.rankIndex(rank));
    }

    public List<RankDefinition> definitions() {
        return definitions;
    }
}

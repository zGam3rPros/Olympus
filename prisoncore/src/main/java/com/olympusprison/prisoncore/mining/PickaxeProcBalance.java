package com.olympusprison.prisoncore.mining;

public record PickaxeProcBalance(double keyFinderMin, double keyFinderMax,
                                 double luckyMiningMin, double luckyMiningMax,
                                 double luckyBlockMin, double luckyBlockMax,
                                 double multiplierMin, double multiplierMax,
                                 double tokenStormMin, double tokenStormMax,
                                 double keyStormMin, double keyStormMax,
                                 double jackpotMin, double jackpotMax,
                                 int stormDurationSeconds) {
    public static PickaxeProcBalance defaults() {
        return new PickaxeProcBalance(.0002, .005, .0001, .01, .00001, .002,
            .0000005, .00002, .000001, .0005, .0000002, .0002,
            .00000001, .00002, 10);
    }
}

package com.olympusprison.prisoncore.mining;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;

public final class MiningEngine {
    private static final MathContext PRECISION = MathContext.DECIMAL128;
    private final BigInteger baseBlockValue;
    private final BigInteger basePickaxeXp;
    private final BigInteger baseTokens;
    private final double tokenFinderMinimumChance;
    private final double tokenFinderMaximumChance;
    private final DoubleSupplier random;
    private final PickaxeProcBalance procs;

    public MiningEngine(BigInteger baseBlockValue, BigInteger basePickaxeXp, BigInteger baseTokens) {
        this(baseBlockValue, basePickaxeXp, baseTokens, 0.20D, 0.60D,
            () -> ThreadLocalRandom.current().nextDouble(), PickaxeProcBalance.defaults());
    }

    public MiningEngine(BigInteger baseBlockValue, BigInteger basePickaxeXp, BigInteger baseTokens,
                        double tokenFinderMinimumChance, double tokenFinderMaximumChance,
                        DoubleSupplier random) {
        this(baseBlockValue, basePickaxeXp, baseTokens, tokenFinderMinimumChance,
            tokenFinderMaximumChance, random, PickaxeProcBalance.defaults());
    }

    public MiningEngine(BigInteger baseBlockValue, BigInteger basePickaxeXp, BigInteger baseTokens,
                        double tokenFinderMinimumChance, double tokenFinderMaximumChance,
                        DoubleSupplier random, PickaxeProcBalance procs) {
        if (baseBlockValue.signum() <= 0 || basePickaxeXp.signum() <= 0 || baseTokens.signum() < 0) {
            throw new IllegalArgumentException("Mining base values must be positive");
        }
        this.baseBlockValue = baseBlockValue;
        this.basePickaxeXp = basePickaxeXp;
        this.baseTokens = baseTokens;
        if (tokenFinderMinimumChance < 0D || tokenFinderMaximumChance > 1D
                || tokenFinderMinimumChance > tokenFinderMaximumChance) {
            throw new IllegalArgumentException("Invalid Token Finder chance range");
        }
        this.tokenFinderMinimumChance = tokenFinderMinimumChance;
        this.tokenFinderMaximumChance = tokenFinderMaximumChance;
        this.random = random;
        this.procs = procs;
    }

    public MiningResult calculate(MiningContext context) {
        int fortuneLevel = context.enchants().getOrDefault("FORTUNE", 0);
        BigDecimal enchantFortune = BigDecimal.ONE.add(BigDecimal.valueOf(4D * fortuneLevel / 10_000D));
        BigDecimal multiplier = context.fortuneMultiplier().multiply(enchantFortune, PRECISION)
            .multiply(context.rankMultiplier(), PRECISION)
            .multiply(context.prestigeMultiplier(), PRECISION)
            .multiply(context.permanentMultiplier(), PRECISION)
            .multiply(context.boosterMultiplier(), PRECISION)
            .multiply(context.globalMultiplier(), PRECISION);
        BigInteger money = new BigDecimal(baseBlockValue)
            .multiply(BigDecimal.valueOf(context.blocksDestroyed()), PRECISION)
            .multiply(multiplier, PRECISION).setScale(0, RoundingMode.FLOOR).toBigIntegerExact();
        int devastation = Math.min(5, context.perks().getOrDefault("DEVASTATION", 0));
        if (devastation > 0) money = new BigDecimal(money)
            .multiply(BigDecimal.valueOf(1D + devastation * .10D), PRECISION)
            .setScale(0, RoundingMode.FLOOR).toBigIntegerExact();
        int overclock = Math.min(5, context.perks().getOrDefault("OVERCLOCK", 0));
        double xpBonus = new double[]{0D, .10D, .20D, .35D, .55D, .80D}[overclock];
        BigInteger xp = new BigDecimal(basePickaxeXp.multiply(BigInteger.valueOf(context.blocksDestroyed())))
            .multiply(BigDecimal.valueOf(1D + xpBonus), PRECISION).setScale(0, RoundingMode.FLOOR).toBigIntegerExact();
        BigInteger tokens = baseTokens.multiply(BigInteger.valueOf(context.blocksDestroyed()));
        Map<String, BigInteger> keys = new HashMap<>();
        Map<String, BigInteger> specials = new HashMap<>();
        int finder = context.enchants().getOrDefault("TOKEN_FINDER", 0);
        if (finder > 0) {
            double chance = tokenFinderMinimumChance
                + (tokenFinderMaximumChance - tokenFinderMinimumChance) * Math.min(1D, finder / 1000D);
            for (int block = 0; block < context.blocksDestroyed(); block++) {
                if (random.getAsDouble() < chance) {
                    int greed = context.enchants().getOrDefault("TOKEN_GREED", 0);
                    int mastery = context.perks().getOrDefault("TOKEN_MASTERY", 0);
                    long reward = Math.max(1L, Math.round((1D + 4D * greed / 1000D) * (1D + mastery * 0.20D)));
                    tokens = tokens.add(BigInteger.valueOf(reward));
                }
            }
        }
        int luck = Math.min(5, context.perks().getOrDefault("LUCK", 0));
        double luckMultiplier = 1D + luck * .10D;
        boolean hasSpecialProcs = context.enchants().keySet().stream().anyMatch(key -> switch (key) {
            case "KEY_FINDER", "LUCKY_MINING", "LUCKY_BLOCK", "MULTIPLIER", "TOKEN_STORM",
                 "KEY_STORM", "JACKPOT" -> context.enchants().getOrDefault(key, 0) > 0;
            default -> false;
        });
        if (hasSpecialProcs) for (int block = 0; block < context.blocksDestroyed(); block++) {
            int keyFinder = context.enchants().getOrDefault("KEY_FINDER", 0);
            if (keyFinder > 0 && roll(chance(keyFinder, 1000, procs.keyFinderMin(), procs.keyFinderMax()) * luckMultiplier)) {
                double quality = random.getAsDouble();
                String key = quality < .75D ? "MORTAL" : quality < .99D ? "HERO" : "DEMIGOD";
                int hunter = Math.min(5, context.perks().getOrDefault("KEY_HUNTER", 0));
                if (hunter > 0 && random.getAsDouble() < hunter * .04D)
                    key = key.equals("MORTAL") ? "HERO" : key.equals("HERO") ? "DEMIGOD" : key;
                keys.merge(key, BigInteger.ONE, BigInteger::add);
            }

            int luckyMining = context.enchants().getOrDefault("LUCKY_MINING", 0);
            if (luckyMining > 0 && roll(chance(luckyMining, 1000, procs.luckyMiningMin(), procs.luckyMiningMax()) * luckMultiplier)) {
                double reward = random.getAsDouble();
                if (reward < .45D) tokens = tokens.add(BigInteger.valueOf(10L + luckyMining / 10L));
                else if (reward < .85D) money = money.add(baseBlockValue.multiply(BigInteger.valueOf(25L + luckyMining)));
                else if (reward < .98D) keys.merge("MORTAL", BigInteger.ONE, BigInteger::add);
                else specials.merge("LUCKY_MINING_BOOST", BigInteger.ONE, BigInteger::add);
                specials.merge("LUCKY_MINING_PROC", BigInteger.ONE, BigInteger::add);
            }

            int luckyBlock = context.enchants().getOrDefault("LUCKY_BLOCK", 0);
            if (luckyBlock > 0 && roll(chance(luckyBlock, 1000, procs.luckyBlockMin(), procs.luckyBlockMax()) * luckMultiplier)) {
                tokens = tokens.add(BigInteger.valueOf(100L + luckyBlock));
                money = money.add(baseBlockValue.multiply(BigInteger.valueOf(500L + luckyBlock * 2L)));
                specials.merge("LUCKY_BLOCK", BigInteger.ONE, BigInteger::add);
            }

            int multiplierLevel = context.enchants().getOrDefault("MULTIPLIER", 0);
            if (multiplierLevel > 0 && roll(chance(multiplierLevel, 5, procs.multiplierMin(), procs.multiplierMax()) * luckMultiplier))
                specials.merge("PERMANENT_MULTIPLIER_BPS", BigInteger.valueOf(Math.min(3, multiplierLevel)), BigInteger::add);

            int tokenStorm = context.enchants().getOrDefault("TOKEN_STORM", 0);
            if (tokenStorm > 0 && roll(chance(tokenStorm, 1000, procs.tokenStormMin(), procs.tokenStormMax()) * luckMultiplier))
                specials.put("START_TOKEN_STORM", BigInteger.valueOf(procs.stormDurationSeconds()));

            int keyStorm = context.enchants().getOrDefault("KEY_STORM", 0);
            if (keyStorm > 0 && roll(chance(keyStorm, 1000, procs.keyStormMin(), procs.keyStormMax()) * luckMultiplier))
                specials.put("START_KEY_STORM", BigInteger.valueOf(procs.stormDurationSeconds()));

            int jackpot = context.enchants().getOrDefault("JACKPOT", 0);
            if (jackpot > 0 && roll(chance(jackpot, 1000, procs.jackpotMin(), procs.jackpotMax()) * luckMultiplier)) {
                money = money.add(baseBlockValue.multiply(BigInteger.valueOf(100_000L + jackpot * 1_000L)));
                tokens = tokens.add(BigInteger.valueOf(10_000L + jackpot * 100L));
                keys.merge("DEMIGOD", BigInteger.ONE, BigInteger::add);
                specials.merge("JACKPOT", BigInteger.ONE, BigInteger::add);
            }
        }
        return new MiningResult(context.blocksDestroyed(), money, tokens, xp, keys, specials);
    }

    private boolean roll(double chance) { return random.getAsDouble() < Math.min(1D, chance); }

    private static double chance(int level, int maximum, double minimum, double maximumChance) {
        return minimum + (maximumChance - minimum) * Math.min(1D, level / (double) maximum);
    }
}

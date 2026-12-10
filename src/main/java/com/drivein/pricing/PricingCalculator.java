package com.drivein.pricing;

import com.drivein.model.TariffType;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class PricingCalculator {

    public static final double POPCORN_PRICE = 100.0;

    private static final int MIN_DISCOUNT = 0;
    private static final int MAX_DISCOUNT = 100;
    private static final double PERCENT_BASE = 100.0;
    private static final double ROUNDING_FACTOR = 100.0;
    private static final Map<String, Integer> PROMO_CODES = Map.of(
            "RETRO10", 10,
            "SALE20", 20
    );

    private final Map<TariffType, PricingStrategy> strategies = new EnumMap<>(TariffType.class);

    public PricingCalculator(List<PricingStrategy> strategyList) {
        if (strategyList == null || strategyList.isEmpty()) {
            throw new IllegalArgumentException("Список стратегій не може бути порожнім");
        }
        for (PricingStrategy strategy : strategyList) {
            strategies.put(strategy.type(), strategy);
        }
    }

    public static PricingCalculator createDefault() {
        return new PricingCalculator(List.of(
                new StandardStrategy(),
                new StudentStrategy(),
                new VipStrategy()
        ));
    }

    public double calculate(double basePrice, TariffType tariff, boolean popcorn, String promoCode) {
        if (basePrice <= 0) {
            throw new IllegalArgumentException("Базова ціна має бути більшою за 0");
        }
        PricingStrategy strategy = strategies.get(tariff);
        if (strategy == null) {
            throw new IllegalArgumentException("Невідомий тариф: " + tariff);
        }

        double subtotal = strategy.apply(basePrice) + (popcorn ? POPCORN_PRICE : 0.0);
        int discountPercent = resolvePromoDiscount(promoCode);
        return applyDiscount(subtotal, discountPercent);
    }

    public double applyDiscount(double amount, int discountPercent) {
        if (amount < 0) {
            throw new IllegalArgumentException("Сума не може бути від'ємною");
        }
        if (discountPercent < MIN_DISCOUNT || discountPercent > MAX_DISCOUNT) {
            throw new IllegalArgumentException("Знижка має бути в межах 0..100%");
        }
        double discounted = amount * (MAX_DISCOUNT - discountPercent) / PERCENT_BASE;
        return roundToTwoDecimals(discounted);
    }

    private int resolvePromoDiscount(String promoCode) {
        if (promoCode == null || promoCode.isBlank()) {
            return MIN_DISCOUNT;
        }
        return PROMO_CODES.getOrDefault(promoCode.trim().toUpperCase(Locale.ROOT), MIN_DISCOUNT);
    }

    private static double roundToTwoDecimals(double value) {
        return Math.round(value * ROUNDING_FACTOR) / ROUNDING_FACTOR;
    }
}

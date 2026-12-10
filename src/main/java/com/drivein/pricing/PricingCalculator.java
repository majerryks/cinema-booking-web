package com.drivein.pricing;

import com.drivein.model.TariffType;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class PricingCalculator {

    public static final double POPCORN_PRICE = 100.0;
    private static final Map<String, Integer> PROMO_CODES = Map.of(
            "RETRO10", 10,
            "SALE20", 20
    );

    private final Map<TariffType, PricingStrategy> strategies = new EnumMap<>(TariffType.class);

    public PricingCalculator(List<PricingStrategy> strategyList) {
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
        if (tariff == null || !strategies.containsKey(tariff)) {
            throw new IllegalArgumentException("Невідомий тариф: " + tariff);
        }
        double sum = strategies.get(tariff).apply(basePrice);
        if (popcorn) {
            sum += POPCORN_PRICE;
        }
        int discount = 0;
        if (promoCode != null && !promoCode.isBlank()) {
            discount = PROMO_CODES.getOrDefault(promoCode.trim().toUpperCase(Locale.ROOT), 0);
        }
        return applyDiscount(sum, discount);
    }

    public double applyDiscount(double amount, int discountPercent) {
        if (amount < 0) {
            throw new IllegalArgumentException("Сума не може бути від'ємною");
        }
        if (discountPercent < 0 || discountPercent > 100) {
            throw new IllegalArgumentException("Знижка має бути від 0 до 100%");
        }
        double result = amount * (100 - discountPercent) / 100.0;
        return Math.round(result * 100.0) / 100.0;
    }
}

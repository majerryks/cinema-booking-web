package com.drivein.pricing;

import com.drivein.model.TariffType;

import java.util.List;

public class PricingCalculator {

    public static final double POPCORN_PRICE = 100.0;

    public PricingCalculator(List<PricingStrategy> strategies) {
    }

    public static PricingCalculator createDefault() {
        return new PricingCalculator(List.of(
                new StandardStrategy(),
                new StudentStrategy(),
                new VipStrategy()
        ));
    }

    public double calculate(double basePrice, TariffType tariff, boolean popcorn, String promoCode) {
        throw new UnsupportedOperationException("Not implemented");
    }

    public double applyDiscount(double amount, int discountPercent) {
        throw new UnsupportedOperationException("Not implemented");
    }
}

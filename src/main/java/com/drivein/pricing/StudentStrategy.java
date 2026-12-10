package com.drivein.pricing;

import com.drivein.model.TariffType;

public class StudentStrategy implements PricingStrategy {
    private static final double MULTIPLIER = 0.80;

    @Override
    public TariffType type() {
        return TariffType.STUDENT;
    }

    @Override
    public double apply(double basePrice) {
        return basePrice * MULTIPLIER;
    }
}

package com.drivein.pricing;

import com.drivein.model.TariffType;

public class VipStrategy implements PricingStrategy {
    private static final double MULTIPLIER = 1.30;

    @Override
    public TariffType type() {
        return TariffType.VIP;
    }

    @Override
    public double apply(double basePrice) {
        return basePrice * MULTIPLIER;
    }
}

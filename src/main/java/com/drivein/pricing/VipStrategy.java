package com.drivein.pricing;

import com.drivein.model.TariffType;

public class VipStrategy implements PricingStrategy {
    @Override
    public TariffType type() {
        return TariffType.VIP;
    }

    @Override
    public double apply(double basePrice) {
        throw new UnsupportedOperationException("Not implemented");
    }
}

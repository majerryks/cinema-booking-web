package com.drivein.pricing;

import com.drivein.model.TariffType;

public class StandardStrategy implements PricingStrategy {
    @Override
    public TariffType type() {
        return TariffType.STANDARD;
    }

    @Override
    public double apply(double basePrice) {
        throw new UnsupportedOperationException("Not implemented");
    }
}

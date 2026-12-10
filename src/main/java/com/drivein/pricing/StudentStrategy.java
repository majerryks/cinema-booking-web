package com.drivein.pricing;

import com.drivein.model.TariffType;

public class StudentStrategy implements PricingStrategy {
    @Override
    public TariffType type() {
        return TariffType.STUDENT;
    }

    @Override
    public double apply(double basePrice) {
        throw new UnsupportedOperationException("Not implemented");
    }
}

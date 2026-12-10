package com.drivein.pricing;

import com.drivein.model.TariffType;

public interface PricingStrategy {
    TariffType type();
    double apply(double basePrice);
}

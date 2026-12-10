package com.drivein.pricing;

import com.drivein.model.TariffType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PricingCalculatorTest {

    private PricingCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = PricingCalculator.createDefault();
    }

    @Test
    void calculatesStandardStudentAndVipTariffs() {
        assertEquals(250.0, calculator.calculate(250.0, TariffType.STANDARD, false, ""));
        assertEquals(200.0, calculator.calculate(250.0, TariffType.STUDENT, false, ""));
        assertEquals(325.0, calculator.calculate(250.0, TariffType.VIP, false, ""));
    }

    @Test
    void addsPopcornAndAppliesPromoCodes() {
        // (250 + 100) * 0.90 = 315.0
        assertEquals(315.0, calculator.calculate(250.0, TariffType.STANDARD, true, "retro10"));
        // 250 * 0.80 = 200.0
        assertEquals(200.0, calculator.calculate(250.0, TariffType.STANDARD, false, "SALE20"));
        // Невідомий промокод = 0% знижки
        assertEquals(250.0, calculator.calculate(250.0, TariffType.STANDARD, false, "UNKNOWN"));
    }

    @Test
    void checksZeroAndMaxDiscountBoundaries() {
        assertEquals(300.0, calculator.applyDiscount(300.0, 0));
        assertEquals(0.0, calculator.applyDiscount(300.0, 100));
        assertThrows(IllegalArgumentException.class, () -> calculator.applyDiscount(300.0, -1));
        assertThrows(IllegalArgumentException.class, () -> calculator.applyDiscount(300.0, 101));
    }

    @Test
    void rejectsInvalidBasePriceOrNullTariff() {
        assertThrows(IllegalArgumentException.class, () -> calculator.calculate(0, TariffType.STANDARD, false, ""));
        assertThrows(IllegalArgumentException.class, () -> calculator.calculate(-50, TariffType.STANDARD, false, ""));
        assertThrows(IllegalArgumentException.class, () -> calculator.calculate(200, null, false, ""));
    }
}

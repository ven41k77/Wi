package com.example.obuv.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class PricingServiceTest {

    @Test
    void discountAppliedWhenNoOrdersInPreviousMonth() {
        BigDecimal result = PricingService.priceWithDiscount(new BigDecimal("4690.00"), false);
        assertEquals(new BigDecimal("3517.50"), result);
    }

    @Test
    void noDiscountWhenOrdersExistInPreviousMonth() {
        BigDecimal base = new BigDecimal("4690.00");
        assertEquals(base, PricingService.priceWithDiscount(base, true));
    }

    @Test
    void quantityLabelBoundaryIsFive() {
        assertEquals("мало", PricingService.quantityLabel(0));
        assertEquals("мало", PricingService.quantityLabel(5));
        assertEquals("много", PricingService.quantityLabel(6));
    }

    @Test
    void lowStockBoundaryIsThree() {
        assertTrue(PricingService.isLowStock(0));
        assertTrue(PricingService.isLowStock(3));
        assertFalse(PricingService.isLowStock(4));
    }

    @Test
    void previousMonthRangeAcrossYearBoundary() {
        LocalDate today = LocalDate.of(2027, 1, 15);
        assertEquals(LocalDate.of(2026, 12, 1), PricingService.previousMonthStart(today));
        assertEquals(LocalDate.of(2027, 1, 1), PricingService.currentMonthStart(today));
    }
}

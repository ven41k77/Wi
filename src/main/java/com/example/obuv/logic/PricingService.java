package com.example.obuv.logic;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** Бизнес-правила каталога: скидка, метка количества, порог подсветки. */
public final class PricingService {

    public static final int NO_ORDERS_DISCOUNT_PERCENT = 25;
    public static final int MANY_QUANTITY_THRESHOLD = 5;
    public static final int LOW_STOCK_THRESHOLD = 3;

    private PricingService() {
    }

    /** Скидка 25% действует, если за предыдущий календарный месяц заказов на модель не было. */
    public static BigDecimal priceWithDiscount(BigDecimal basePrice, boolean hadOrdersInPreviousMonth) {
        if (hadOrdersInPreviousMonth) {
            return basePrice;
        }
        BigDecimal multiplier = BigDecimal.valueOf(100 - NO_ORDERS_DISCOUNT_PERCENT)
                .divide(BigDecimal.valueOf(100));
        return basePrice.multiply(multiplier).setScale(2, RoundingMode.HALF_UP);
    }

    /** «много» строго больше пяти пар суммарно по всем размерам, иначе «мало». */
    public static String quantityLabel(int totalPairs) {
        return totalPairs > MANY_QUANTITY_THRESHOLD ? "много" : "мало";
    }

    public static boolean isLowStock(int totalPairs) {
        return totalPairs <= LOW_STOCK_THRESHOLD;
    }

    public static LocalDate currentMonthStart(LocalDate today) {
        return today.withDayOfMonth(1);
    }

    public static LocalDate previousMonthStart(LocalDate today) {
        return currentMonthStart(today).minusMonths(1);
    }
}

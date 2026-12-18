package com.example.obuv.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record OrderSummary(int orderId, LocalDate orderDate, int customerId,
                           String customerName, BigDecimal total) {
}

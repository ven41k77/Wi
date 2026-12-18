package com.example.obuv.model;

import java.math.BigDecimal;

public record OrderLine(int orderItemId, int stockItemId, String productName, String manufacturerName,
                        String shoeSize, int quantity, BigDecimal unitPrice) {

    public BigDecimal total() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}

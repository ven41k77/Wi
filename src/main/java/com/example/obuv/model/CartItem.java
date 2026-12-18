package com.example.obuv.model;

import java.math.BigDecimal;

/** Позиция формируемого заказа. */
public class CartItem {

    private final int stockItemId;
    private final String productName;
    private final String manufacturerName;
    private final String shoeSize;
    private final BigDecimal unitPrice;
    private int quantity;

    public CartItem(int stockItemId, String productName, String manufacturerName,
                    String shoeSize, int quantity, BigDecimal unitPrice) {
        if (quantity < 1) throw new IllegalArgumentException("Количество должно быть положительным");
        this.stockItemId = stockItemId;
        this.productName = productName;
        this.manufacturerName = manufacturerName;
        this.shoeSize = shoeSize;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    public int getStockItemId() {
        return stockItemId;
    }

    public String getProductName() {
        return productName;
    }

    public String getManufacturerName() {
        return manufacturerName;
    }

    public String getShoeSize() {
        return shoeSize;
    }

    public int getQuantity() {
        return quantity;
    }

    public void addQuantity(int extra) {
        int next = Math.addExact(quantity, extra);
        if (next < 1) throw new IllegalArgumentException("Нужна хотя бы одна пара");
        quantity = next;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public BigDecimal getTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}

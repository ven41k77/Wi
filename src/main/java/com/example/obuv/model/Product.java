package com.example.obuv.model;

import com.example.obuv.logic.PricingService;
import java.math.BigDecimal;

public class Product {

    private final int productId;
    private final String imageName;
    private final String categoryName;
    private final String subcategoryName;
    private final String productName;
    private final String manufacturerName;
    private final String composition;
    private final String description;
    private final BigDecimal basePrice;
    private final int totalQuantity;
    private final BigDecimal finalPrice;

    public Product(int productId, String imageName, String categoryName, String subcategoryName,
                   String productName, String manufacturerName, String composition, String description,
                   BigDecimal basePrice, int totalQuantity, boolean hadOrdersInPreviousMonth) {
        this.productId = productId;
        this.imageName = imageName;
        this.categoryName = categoryName;
        this.subcategoryName = subcategoryName;
        this.productName = productName;
        this.manufacturerName = manufacturerName;
        this.composition = composition == null ? "" : composition;
        this.description = description == null ? "" : description;
        this.basePrice = basePrice;
        this.totalQuantity = totalQuantity;
        this.finalPrice = PricingService.priceWithDiscount(basePrice, hadOrdersInPreviousMonth);
    }

    public int getProductId() {
        return productId;
    }

    public String getImageName() {
        return imageName;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public String getSubcategoryName() {
        return subcategoryName;
    }

    public String getProductName() {
        return productName;
    }

    public String getManufacturerName() {
        return manufacturerName;
    }

    public String getComposition() {
        return composition;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getBasePrice() {
        return basePrice;
    }

    public BigDecimal getFinalPrice() {
        return finalPrice;
    }

    public boolean hasDiscount() {
        return finalPrice.compareTo(basePrice) < 0;
    }

    public int getTotalQuantity() {
        return totalQuantity;
    }

    public String getQuantityLabel() {
        return PricingService.quantityLabel(totalQuantity);
    }

    public boolean isLowStock() {
        return PricingService.isLowStock(totalQuantity);
    }
}

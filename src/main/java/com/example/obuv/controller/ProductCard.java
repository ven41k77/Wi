package com.example.obuv.controller;

import com.example.obuv.model.Product;
import com.example.obuv.ui.Formats;
import com.example.obuv.ui.Frame;
import com.example.obuv.ui.Images;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;

/** Строка каталога по макету: изображение | производство и наименование, категория, количество, состав | цена. */
public class ProductCard extends HBox {

    private static final String LOW_STOCK_STYLE = "low-stock";

    private final ImageView imageView = new ImageView();
    private final Label titleLabel = Frame.label("", "card-title");
    private final Label categoryLabel = Frame.label("", "card-text");
    private final Label quantityLabel = Frame.label("", "card-text");
    private final Label compositionLabel = Frame.label("", "card-small");
    private final Text oldPriceText = new Text();
    private final Label priceLabel = Frame.label("", "price");

    public ProductCard() {
        getStyleClass().add("product-card");
        setMinHeight(140);

        imageView.setFitWidth(160);
        imageView.setFitHeight(120);
        imageView.setPreserveRatio(true);
        StackPane imageBox = new StackPane(imageView);
        imageBox.setMinSize(160, 120);
        imageBox.setMaxSize(160, 120);

        titleLabel.setWrapText(true);
        compositionLabel.setWrapText(true);
        VBox textBox = new VBox(4, titleLabel, categoryLabel, quantityLabel, compositionLabel);
        textBox.setMinWidth(0);
        HBox.setHgrow(textBox, Priority.ALWAYS);

        oldPriceText.getStyleClass().add("price-old");
        oldPriceText.setStrikethrough(true);
        VBox priceBox = new VBox(2, oldPriceText, priceLabel);
        priceBox.setAlignment(Pos.CENTER_RIGHT);
        priceBox.setMinWidth(170);

        getChildren().addAll(imageBox, textBox, priceBox);
    }

    public void show(Product product) {
        imageView.setImage(Images.product(product.getImageName(), 320));
        titleLabel.setText(product.getManufacturerName() + " | " + product.getProductName());
        categoryLabel.setText("Категория: " + product.getCategoryName());
        quantityLabel.setText(product.getTotalQuantity() == 0 ? "Нет в наличии"
                : "В наличии: " + product.getTotalQuantity() + " пар • " + product.getQuantityLabel());
        compositionLabel.setText("Состав: " + product.getComposition());
        priceLabel.setText(Formats.money(product.getFinalPrice()));
        oldPriceText.setText(Formats.money(product.getBasePrice()));
        oldPriceText.setVisible(product.hasDiscount());
        oldPriceText.setManaged(product.hasDiscount());

        getStyleClass().remove(LOW_STOCK_STYLE);
        if (product.isLowStock()) {
            getStyleClass().add(LOW_STOCK_STYLE);
        }
    }
}

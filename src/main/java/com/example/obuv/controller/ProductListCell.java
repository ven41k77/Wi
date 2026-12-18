package com.example.obuv.controller;

import com.example.obuv.model.Product;
import java.util.function.Consumer;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.ListCell;
import javafx.scene.input.MouseButton;

public class ProductListCell extends ListCell<Product> {

    private static final double CARD_WIDTH_OFFSET = 50;

    private final ProductCard card = new ProductCard();

    /** Переход к форме товара выполняется одинарным кликом по элементу списка. */
    public ProductListCell(Consumer<Product> onOpen) {
        setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        getStyleClass().add("product-cell");
        setOnMouseClicked(event -> {
            if (!isEmpty() && getItem() != null && event.getButton() == MouseButton.PRIMARY) {
                onOpen.accept(getItem());
            }
        });
    }

    @Override
    protected void updateItem(Product product, boolean empty) {
        super.updateItem(product, empty);
        if (empty || product == null) {
            setGraphic(null);
            return;
        }
        card.show(product);
        card.prefWidthProperty().bind(getListView().widthProperty().subtract(CARD_WIDTH_OFFSET));
        setGraphic(card);
    }
}

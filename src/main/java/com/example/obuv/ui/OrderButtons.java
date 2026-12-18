package com.example.obuv.ui;

import com.example.obuv.controller.CartController;
import javafx.scene.control.Button;

/** Кнопки работы с формируемым заказом, общие для каталога и карточки товара. */
public final class OrderButtons {

    private OrderButtons() {
    }

    public static Button openCart() {
        int pairs = Session.cartPairs();
        Button button = Frame.button(pairs == 0 ? "Оформить заказ" : "Оформить заказ (" + pairs + ")", false);
        button.setDisable(pairs == 0);
        button.setOnAction(event -> Navigator.show("cart", CartController::new));
        return button;
    }

    /** Отказ от заказа возможен на любом этапе; после отказа окно перерисовывается. */
    public static Button cancelOrder() {
        Button button = Frame.button("Очистить корзину", true);
        button.setVisible(!Session.cart().isEmpty());
        button.setManaged(!Session.cart().isEmpty());
        button.setOnAction(event -> {
            if (Dialogs.confirm("Отказаться от оформления заказа? Все выбранные позиции будут удалены.")) {
                Session.clearCart();
                Navigator.refresh();
            }
        });
        return button;
    }
}

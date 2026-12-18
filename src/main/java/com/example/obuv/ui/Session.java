package com.example.obuv.ui;

import com.example.obuv.model.CartItem;
import com.example.obuv.model.User;
import java.util.ArrayList;
import java.util.List;

/** Текущий пользователь и формируемый заказ. */
public final class Session {

    private static User user;
    private static boolean guest;
    private static final List<CartItem> CART = new ArrayList<>();

    private Session() {
    }

    public static void signIn(User signedUser) {
        user = signedUser;
        guest = false;
        CART.clear();
    }

    public static void signInAsGuest() {
        user = null;
        guest = true;
        CART.clear();
    }

    public static void signOut() {
        user = null;
        guest = false;
        CART.clear();
    }

    public static User user() {
        return user;
    }

    public static boolean isAuthorized() {
        return user != null;
    }

    public static boolean isGuest() {
        return guest;
    }

    public static boolean canManageOrders() {
        return user != null && user.canManageOrders();
    }

    public static boolean isAdministrator() {
        return user != null && user.isAdministrator();
    }

    public static List<CartItem> cart() {
        return CART;
    }

    public static int cartPairs() {
        return CART.stream().mapToInt(CartItem::getQuantity).sum();
    }

    public static int cartQuantityFor(int stockItemId) {
        return CART.stream().filter(item -> item.getStockItemId() == stockItemId)
                .mapToInt(CartItem::getQuantity).sum();
    }

    /** Одинаковые размеры одной модели объединяются в одну позицию. */
    public static void addToCart(CartItem newItem) {
        for (CartItem item : CART) {
            if (item.getStockItemId() == newItem.getStockItemId()) {
                item.addQuantity(newItem.getQuantity());
                return;
            }
        }
        CART.add(newItem);
    }

    public static void clearCart() {
        CART.clear();
    }
}

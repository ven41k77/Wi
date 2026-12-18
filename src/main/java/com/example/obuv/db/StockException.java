package com.example.obuv.db;

/** Заказываемого количества нет на складе (остаток изменился с момента добавления в заказ). */
public class StockException extends Exception {

    private static final long serialVersionUID = 1L;

    public StockException(String message) {
        super(message);
    }
}

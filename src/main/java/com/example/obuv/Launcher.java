package com.example.obuv;

import javafx.application.Application;

/** Отдельная точка входа: нужна для запуска из fat-jar без module-path. */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        Application.launch(App.class, args);
    }
}

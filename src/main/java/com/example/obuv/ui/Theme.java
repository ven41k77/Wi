package com.example.obuv.ui;

import java.util.Objects;

public final class Theme {

    private static final String STYLESHEET = "/com/example/obuv/style/app.css";

    private Theme() {
    }

    public static String stylesheet() {
        return Objects.requireNonNull(Theme.class.getResource(STYLESHEET)).toExternalForm();
    }
}

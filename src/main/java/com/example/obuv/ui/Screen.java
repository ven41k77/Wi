package com.example.obuv.ui;

import javafx.scene.Parent;

/** Одно окно (страница) приложения. */
public interface Screen {

    String title();

    Parent view();
}

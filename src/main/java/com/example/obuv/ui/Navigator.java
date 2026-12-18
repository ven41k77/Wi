package com.example.obuv.ui;

import com.example.obuv.App;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Supplier;
import javafx.scene.Scene;
import javafx.scene.layout.Region;
import javafx.stage.Stage;

/**
 * Последовательная навигация внутри одного окна со стеком переходов.
 * При возврате окно создаётся заново, поэтому данные всегда актуальны.
 */
public final class Navigator {

    private record Entry(String key, Supplier<Screen> factory) {
    }

    private static final Deque<Entry> HISTORY = new ArrayDeque<>();
    private static Stage stage;
    private static Scene scene;

    private Navigator() {
    }

    public static void init(Stage primaryStage) {
        stage = primaryStage;
        scene = new Scene(new Region());
        scene.getStylesheets().add(Theme.stylesheet());
        stage.setScene(scene);
    }

    public static Stage stage() {
        return stage;
    }

    public static void show(String key, Supplier<Screen> factory) {
        HISTORY.push(new Entry(key, factory));
        display();
    }

    public static void resetTo(String key, Supplier<Screen> factory) {
        HISTORY.clear();
        show(key, factory);
    }

    public static void back() {
        if (HISTORY.size() > 1) {
            HISTORY.pop();
        }
        display();
    }

    public static void backTo(String key) {
        while (HISTORY.size() > 1 && !HISTORY.peek().key().equals(key)) {
            HISTORY.pop();
        }
        display();
    }

    /** Перерисовать текущее окно с повторной загрузкой данных. */
    public static void refresh() {
        display();
    }

    public static boolean contains(String key) {
        return HISTORY.stream().anyMatch(entry -> entry.key().equals(key));
    }

    private static void display() {
        Screen screen = HISTORY.peek().factory().get();
        scene.setRoot(screen.view());
        stage.setTitle(App.NAME + " — " + screen.title());
    }
}

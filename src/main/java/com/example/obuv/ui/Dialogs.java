package com.example.obuv.ui;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;

/** Окна сообщений с заголовком и пиктограммой соответствующего типа. */
public final class Dialogs {

    private static final ButtonType YES = new ButtonType("Да", ButtonBar.ButtonData.YES);
    private static final ButtonType NO = new ButtonType("Нет", ButtonBar.ButtonData.NO);

    private Dialogs() {
    }

    public static void info(String message) {
        create(Alert.AlertType.INFORMATION, "Информация", message, ButtonType.OK).showAndWait();
    }

    public static void warning(String message) {
        create(Alert.AlertType.WARNING, "Предупреждение", message, ButtonType.OK).showAndWait();
    }

    public static void error(String message) {
        create(Alert.AlertType.ERROR, "Ошибка", message, ButtonType.OK).showAndWait();
    }

    public static boolean confirm(String message) {
        return create(Alert.AlertType.CONFIRMATION, "Подтверждение", message, YES, NO)
                .showAndWait().filter(button -> button == YES).isPresent();
    }

    /** Подтверждение необратимой операции. */
    public static boolean confirmIrreversible(String message) {
        return create(Alert.AlertType.WARNING, "Предупреждение", message + "\n\nЭто действие нельзя отменить.", YES, NO)
                .showAndWait().filter(button -> button == YES).isPresent();
    }

    private static Alert create(Alert.AlertType type, String title, String message, ButtonType... buttons) {
        Alert alert = new Alert(type, message, buttons);
        alert.setTitle(title);
        alert.setHeaderText(null);
        if (Navigator.stage() != null) {
            alert.initOwner(Navigator.stage());
        }
        alert.getDialogPane().getStylesheets().add(Theme.stylesheet());
        alert.getDialogPane().setMinWidth(440);
        alert.getDialogPane().sceneProperty().addListener((observable, oldScene, newScene) -> {
            if (newScene != null && newScene.getWindow() instanceof Stage dialogStage) {
                dialogStage.getIcons().add(Images.logo());
            }
        });
        return alert;
    }
}

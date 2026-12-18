package com.example.obuv;

import com.example.obuv.controller.SignInController;
import com.example.obuv.ui.Dialogs;
import com.example.obuv.ui.Images;
import com.example.obuv.ui.Navigator;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;

public class App extends Application {

    public static final String NAME = "Чудо Обувь";

    @Override
    public void start(Stage stage) {
        stage.getIcons().add(Images.logo());
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.setWidth(1100);
        stage.setHeight(720);
        Navigator.init(stage);
        installGlobalErrorHandler();
        Navigator.resetTo("signin", SignInController::new);
        stage.show();
    }

    /** Непредвиденные ошибки показываем пользователю, а не завершаем приложение. */
    private void installGlobalErrorHandler() {
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            error.printStackTrace();
            Platform.runLater(() -> Dialogs.error("В работе приложения произошла непредвиденная ошибка: "
                    + error.getMessage() + "\nПовторите действие или перезапустите приложение."));
        });
    }
}

package com.example.obuv.controller;

import com.example.obuv.db.UserDao;
import com.example.obuv.model.User;
import com.example.obuv.ui.Dialogs;
import com.example.obuv.ui.Frame;
import com.example.obuv.ui.Navigator;
import com.example.obuv.ui.Screen;
import com.example.obuv.ui.Session;
import java.sql.SQLException;
import java.util.Optional;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

public class SignInController implements Screen {

    private static final int MAX_LOGIN_LENGTH = 50;

    private final UserDao userDao = new UserDao();
    private final TextField loginField = new TextField();

    @Override
    public String title() {
        return "Авторизация";
    }

    @Override
    public Parent view() {
        loginField.setAccessibleText("Логин");
        loginField.setPromptText("Введите логин");
        loginField.setMaxWidth(400);

        Button enterButton = Frame.button("Войти", false);
        enterButton.setDefaultButton(true);
        enterButton.setMaxWidth(400);
        enterButton.setOnAction(event -> signIn());

        Button guestButton = Frame.button("Зайти как гость", true);
        guestButton.setMaxWidth(400);
        guestButton.setOnAction(event -> signInAsGuest());

        VBox form = new VBox(14, Frame.label("Чудо Обувь", "heading"), Frame.label("Логин", "field-label"), loginField, enterButton, guestButton);
        form.setAlignment(Pos.CENTER);
        form.setMaxWidth(440);
        form.getStyleClass().add("login-form");

        VBox center = new VBox(form);
        center.setAlignment(Pos.CENTER);
        return Frame.page("Авторизация", center, null);
    }

    private void signIn() {
        String login = loginField.getText().trim();
        String problem = validateLogin(login);
        if (problem != null) {
            Dialogs.warning(problem);
            return;
        }
        try {
            Optional<User> user = userDao.findByLogin(login);
            if (user.isEmpty()) {
                Dialogs.error("Пользователь с логином «" + login + "» не найден. "
                        + "Проверьте правильность логина или войдите как гость.");
                return;
            }
            Session.signIn(user.get());
            ProductsListController.resetState();
            Navigator.resetTo("catalog", () -> new ProductsListController(false));
        } catch (SQLException e) {
            e.printStackTrace();
            if ("28P01".equals(e.getSQLState())) {
                Dialogs.error("PostgreSQL отклонил параметры подключения. Проверьте db.user и db.password в db.properties и перезапустите приложение.");
                return;
            }
            Dialogs.error("Не удалось подключиться к базе данных. Убедитесь, что сервер PostgreSQL запущен, "
                    + "а параметры подключения в файле db.properties указаны верно.");
        }
    }

    private String validateLogin(String login) {
        if (login.isEmpty()) {
            return "Введите логин в поле «Логин» и нажмите «Войти».";
        }
        if (login.length() > MAX_LOGIN_LENGTH || login.chars().anyMatch(Character::isWhitespace)) {
            return "Логин не должен содержать пробелы и быть длиннее " + MAX_LOGIN_LENGTH
                    + " символов. Исправьте логин и повторите вход.";
        }
        return null;
    }

    private void signInAsGuest() {
        Session.signInAsGuest();
        ProductsListController.resetState();
        Navigator.resetTo("catalog", () -> new ProductsListController(false));
    }
}

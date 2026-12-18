package com.example.obuv.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** Общий каркас окон: шапка с логотипом, заголовком и ФИО пользователя справа вверху. */
public final class Frame {

    private Frame() {
    }

    public static BorderPane page(String heading, Node center, Node footer) {
        BorderPane root = new BorderPane();
        root.setTop(header(heading));
        root.setCenter(center);
        if (footer != null) {
            root.setBottom(footer);
        }
        return root;
    }

    public static HBox footer(Node... nodes) {
        HBox footer = new HBox(nodes);
        footer.getStyleClass().add("footer");
        return footer;
    }

    public static Region spacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    public static Button button(String text, boolean secondary) {
        Button button = new Button(text);
        if (secondary) {
            button.getStyleClass().add("secondary");
        }
        return button;
    }

    public static Label label(String text, String... styleClasses) {
        Label label = new Label(text);
        label.getStyleClass().addAll(styleClasses);
        return label;
    }

    public static VBox content(Node... nodes) {
        VBox box = new VBox(12, nodes);
        box.setPadding(new Insets(16));
        return box;
    }

    private static HBox header(String heading) {
        ImageView logo = new ImageView(Images.logo());
        logo.setFitWidth(64);
        logo.setFitHeight(64);
        logo.setPreserveRatio(true);

        HBox header = new HBox(logo, label(heading, "heading"), spacer());
        header.getStyleClass().add("header");
        if (Session.isAuthorized()) {
            header.getChildren().add(userBox(Session.user().fullName(), Session.user().roleName()));
        } else if (Session.isGuest()) {
            header.getChildren().add(userBox("Гость", "Режим просмотра"));
        }
        return header;
    }

    private static VBox userBox(String name, String role) {
        VBox box = new VBox(2, label(name, "user-name"), label(role, "user-role"));
        box.setAlignment(Pos.TOP_RIGHT);
        return box;
    }
}

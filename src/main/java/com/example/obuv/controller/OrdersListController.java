package com.example.obuv.controller;

import com.example.obuv.db.OrderDao;
import com.example.obuv.model.OrderSummary;
import com.example.obuv.ui.Dialogs;
import com.example.obuv.ui.Formats;
import com.example.obuv.ui.Frame;
import com.example.obuv.ui.Navigator;
import com.example.obuv.ui.Screen;
import com.example.obuv.ui.Session;
import com.example.obuv.ui.Tables;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Список заказов для Менеджера и Администратора. */
public class OrdersListController implements Screen {

    private final OrderDao orderDao = new OrderDao();
    private final TableView<OrderSummary> table = new TableView<>();

    @Override
    public String title() {
        return "Список заказов";
    }

    @Override
    public Parent view() {
        if (!Session.canManageOrders()) {
            Dialogs.error("Просмотр доступен только менеджеру и администратору.");
            return Frame.page(title(), new Label("Нет доступа."), null);
        }
        List<OrderSummary> orders = new ArrayList<>();
        try {
            orders = orderDao.findOrders();
        } catch (SQLException e) {
            e.printStackTrace();
            Dialogs.error("Не удалось загрузить список заказов из базы данных.");
        }
        table.getColumns().add(Tables.column("№ заказа", 100, true, (OrderSummary o) -> String.valueOf(o.orderId())));
        table.getColumns().add(Tables.column("Дата заказа", 140, false, (OrderSummary o) -> Formats.date(o.orderDate())));
        table.getColumns().add(Tables.column("ФИО клиента", 420, false, OrderSummary::customerName));
        table.getColumns().add(Tables.column("Сумма", 160, true, (OrderSummary o) -> Formats.money(o.total())));
        table.getColumns().get(1).setComparator((a,b) -> java.time.LocalDate.parse(a.toString(), java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy")).compareTo(java.time.LocalDate.parse(b.toString(), java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"))));
        Tables.stretchColumn(table, 2);
        var search = new javafx.scene.control.TextField();
        search.setPromptText("Номер заказа, дата или ФИО клиента");
        var filtered = FXCollections.observableArrayList(orders).filtered(o -> true);
        search.textProperty().addListener((obs, old, value) -> {
            String q = value.strip().toLowerCase(java.util.Locale.ROOT).replace("№", "").strip();
            filtered.setPredicate(o -> (o.orderId() + " " + Formats.date(o.orderDate()) + " "
                    + o.customerName()).toLowerCase(java.util.Locale.ROOT).contains(q));
        });
        var sorted = new javafx.collections.transformation.SortedList<>(filtered);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);
        table.setOnKeyPressed(e -> {
            if (e.getCode() == javafx.scene.input.KeyCode.ENTER) openSelected();
        });
        table.setPlaceholder(new Label("Заказов пока нет"));
        table.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
                openSelected();
            }
        });
        VBox.setVgrow(table, Priority.ALWAYS);
        return Frame.page(title(), Frame.content(search, table), buildFooter());
    }

    private HBox buildFooter() {
        Button backButton = Frame.button("Назад", true);
        backButton.setOnAction(event -> Navigator.back());
        Button addButton = Frame.button("Добавить заказ", false);
        addButton.setOnAction(event ->
                Navigator.show("catalog-picking", () -> new ProductsListController(true)));
        Button openButton = Frame.button("Состав заказа", false);
        openButton.setOnAction(event -> openSelected());
        Button deleteButton = Frame.button("Удалить заказ", true);
        deleteButton.setOnAction(event -> deleteSelected());
        openButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        deleteButton.disableProperty().bind(openButton.disableProperty());

        return Frame.footer(backButton, Frame.spacer(), addButton, openButton, deleteButton);
    }

    private OrderSummary selectedOrder() {
        OrderSummary selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.warning("Выберите заказ в списке.");
        }
        return selected;
    }

    private void openSelected() {
        OrderSummary selected = selectedOrder();
        if (selected != null) {
            Navigator.show("order", () -> new OrderDetailsController(selected.orderId()));
        }
    }

    private void deleteSelected() {
        OrderSummary selected = selectedOrder();
        if (selected == null) {
            return;
        }
        if (!Dialogs.confirmIrreversible("Удалить заказ № " + selected.orderId() + " клиента «"
                + selected.customerName() + "»? Заказанные пары будут возвращены в остаток.")) {
            return;
        }
        try {
            orderDao.deleteOrder(selected.orderId());
            Navigator.refresh();
        } catch (SQLException e) {
            e.printStackTrace();
            Dialogs.error("Не удалось удалить заказ. Повторите попытку позже.");
        }
    }
}

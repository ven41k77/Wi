package com.example.obuv.controller;

import com.example.obuv.db.OrderDao;
import com.example.obuv.model.OrderLine;
import com.example.obuv.model.OrderSummary;
import com.example.obuv.ui.Dialogs;
import com.example.obuv.ui.Formats;
import com.example.obuv.ui.Frame;
import com.example.obuv.ui.Navigator;
import com.example.obuv.ui.Screen;
import com.example.obuv.ui.Session;
import com.example.obuv.ui.Tables;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Состав заказа. Менеджер только просматривает, Администратор редактирует дату и состав. */
public class OrderDetailsController implements Screen {

    private final OrderDao orderDao = new OrderDao();
    private final int orderId;
    private final TableView<OrderLine> table = new TableView<>();
    private final DatePicker datePicker = new DatePicker();
    private OrderSummary order;

    public OrderDetailsController(int orderId) {
        this.orderId = orderId;
    }

    @Override
    public String title() {
        return "Состав заказа № " + orderId;
    }

    @Override
    public Parent view() {
        if (!Session.canManageOrders()) return Frame.page(title(), new Label("Нет доступа к заказам."), buildFooter());
        List<OrderLine> lines;
        try {
            Optional<OrderSummary> loaded = orderDao.findById(orderId);
            if (loaded.isEmpty()) {
                Dialogs.error("Заказ не найден: возможно, он уже удалён.");
                return Frame.page(title(), new Label("Заказ не найден."), buildFooter());
            }
            order = loaded.get();
            lines = orderDao.findLines(orderId);
        } catch (SQLException e) {
            e.printStackTrace();
            Dialogs.error("Не удалось загрузить состав заказа из базы данных.");
            return Frame.page(title(), new Label("Данные недоступны."), buildFooter());
        }
        table.getColumns().add(Tables.column("Товар (модель | производство)", 380, false,
                (OrderLine line) -> line.productName() + " | " + line.manufacturerName()));
        table.getColumns().add(Tables.column("Размер", 90, true, (OrderLine l) -> String.valueOf(l.shoeSize())));
        table.getColumns().add(Tables.column("Кол-во", 80, true, (OrderLine l) -> String.valueOf(l.quantity())));
        table.getColumns().add(Tables.column("Цена за ед.", 140, true, (OrderLine l) -> Formats.money(l.unitPrice())));
        table.getColumns().add(Tables.column("Сумма", 150, true, (OrderLine l) -> Formats.money(l.total())));
        Tables.stretchColumn(table, 0);
        table.setItems(FXCollections.observableArrayList(lines));
        table.setPlaceholder(new Label("В заказе нет позиций"));
        VBox.setVgrow(table, Priority.ALWAYS);

        BigDecimal total = lines.stream().map(OrderLine::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        Label totalLabel = Frame.label("Итоговая сумма по заказу: " + Formats.money(total), "user-name");

        VBox content = Frame.content(buildInfoRow(), table, totalLabel);
        content.setPadding(new Insets(16));
        return Frame.page(title(), content, buildFooter());
    }

    private HBox buildInfoRow() {
        HBox row = new HBox(12, Frame.label("Клиент: " + order.customerName(), "field-label"));
        row.setAlignment(Pos.CENTER_LEFT);
        if (Session.isAdministrator()) {
            datePicker.setValue(order.orderDate());
            datePicker.setEditable(false);
            datePicker.setConverter(new javafx.util.StringConverter<>() {
                @Override
                public String toString(LocalDate date) {
                    return date == null ? "" : Formats.date(date);
                }

                @Override
                public LocalDate fromString(String text) {
                    return null;
                }
            });
            // Дату заказа в будущем выбрать нельзя
            datePicker.setDayCellFactory(picker -> new DateCell() {
                @Override
                public void updateItem(LocalDate date, boolean empty) {
                    super.updateItem(date, empty);
                    setDisable(empty || date.isAfter(LocalDate.now()));
                }
            });
            Button saveButton = Frame.button("Сохранить дату", false);
            saveButton.setOnAction(event -> saveDate());
            row.getChildren().addAll(Frame.spacer(), Frame.label("Дата заказа:", "field-label"), datePicker, saveButton);
        } else {
            row.getChildren().addAll(Frame.spacer(),
                    Frame.label("Дата заказа: " + Formats.date(order.orderDate()), "field-label"));
        }
        return row;
    }

    private HBox buildFooter() {
        Button backButton = Frame.button("Назад", true);
        backButton.setOnAction(event -> Navigator.back());
        HBox footer = Frame.footer(backButton);
        if (Session.isAdministrator() && order != null) {
            Button deleteButton = Frame.button("Удалить позицию", true);
            deleteButton.setOnAction(event -> deleteSelectedLine());
            Button add = Frame.button("Добавить позицию", false);
            Button edit = Frame.button("Изменить позицию", false);
            edit.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
            deleteButton.disableProperty().bind(edit.disableProperty());
            add.setOnAction(e -> Navigator.show("line", () -> new LineEditor(orderId, null)));
            edit.setOnAction(e -> {
                OrderLine selected = table.getSelectionModel().getSelectedItem();
                Navigator.show("line", () -> new LineEditor(orderId, selected));
            });
            footer.getChildren().addAll(Frame.spacer(), add, edit, deleteButton);
        }
        return footer;
    }

    private void saveDate() {
        LocalDate newDate = datePicker.getValue();
        if (newDate == null) {
            Dialogs.warning("Выберите дату заказа в календаре.");
            return;
        }
        if (newDate.isAfter(LocalDate.now())) {
            Dialogs.error("Дата заказа не может быть в будущем. Выберите сегодняшнюю или более раннюю дату.");
            return;
        }
        try {
            orderDao.updateOrderDate(orderId, newDate);
            Dialogs.info("Дата заказа изменена на " + Formats.date(newDate) + ".");
            Navigator.refresh();
        } catch (SQLException e) {
            e.printStackTrace();
            Dialogs.error("Не удалось сохранить дату заказа. Повторите попытку.");
        }
    }

    private void deleteSelectedLine() {
        OrderLine selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.warning("Выберите в таблице позицию, которую нужно удалить из заказа.");
            return;
        }
        boolean lastLine = table.getItems().size() == 1;
        String message = lastLine
                ? "Это единственная позиция заказа. Заказ будет удалён целиком, пары вернутся в остаток. Продолжить?"
                : "Удалить позицию «" + selected.productName() + "», размер " + selected.shoeSize()
                + "? Пары вернутся в остаток.";
        if (!Dialogs.confirmIrreversible(message)) {
            return;
        }
        try {
            if (lastLine) {
                orderDao.deleteOrder(orderId, selected.orderItemId());
                Navigator.back();
            } else {
                orderDao.deleteLine(orderId, selected.orderItemId());
                Navigator.refresh();
            }
        } catch (SQLException e) {
            e.printStackTrace();
            Dialogs.error("Не удалось удалить позицию. Повторите попытку.");
        }
    }
}

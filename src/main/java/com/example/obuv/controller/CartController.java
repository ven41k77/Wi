package com.example.obuv.controller;

import com.example.obuv.db.OrderDao;
import com.example.obuv.db.StockException;
import com.example.obuv.db.UserDao;
import com.example.obuv.model.CartItem;
import com.example.obuv.model.User;
import com.example.obuv.ui.Dialogs;
import com.example.obuv.ui.Formats;
import com.example.obuv.ui.Frame;
import com.example.obuv.ui.Navigator;
import com.example.obuv.ui.OrderButtons;
import com.example.obuv.ui.Screen;
import com.example.obuv.ui.Session;
import com.example.obuv.ui.Tables;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Оформление заказа: проверка позиций и подтверждение с фиксацией даты. */
public class CartController implements Screen {

    private final OrderDao orderDao = new OrderDao();
    private final TableView<CartItem> table = new TableView<>();
    private final ObservableList<CartItem> items = FXCollections.observableArrayList(Session.cart());
    private final Label totalLabel = Frame.label("", "user-name");
    private final ComboBox<User> clientCombo = new ComboBox<>();

    @Override
    public String title() {
        return "Оформление заказа";
    }

    @Override
    public Parent view() {
        if (!Session.isAuthorized()) return Frame.page(title(), new Label("Для оформления войдите в систему."), null);
        table.getColumns().add(Tables.column("Товар", 380, false,
                (CartItem item) -> item.getManufacturerName() + " | " + item.getProductName()));
        table.getColumns().add(Tables.column("Размер", 90, true, (CartItem item) -> String.valueOf(item.getShoeSize())));
        table.getColumns().add(Tables.column("Кол-во", 80, true, (CartItem item) -> String.valueOf(item.getQuantity())));
        table.getColumns().add(Tables.column("Цена за ед.", 140, true,
                (CartItem item) -> Formats.money(item.getUnitPrice())));
        table.getColumns().add(Tables.column("Сумма", 150, true, (CartItem item) -> Formats.money(item.getTotal())));
        Tables.stretchColumn(table, 0);
        table.setItems(items);
        table.setPlaceholder(new Label("В заказе пока нет позиций. Вернитесь в каталог и выберите товары."));
        VBox.setVgrow(table, Priority.ALWAYS);
        updateTotal();

        Button less = Frame.button("−", true);
        Button more = Frame.button("+", true);
        less.setOnAction(e -> adjust(-1));
        more.setOnAction(e -> adjust(1));
        var selection = table.getSelectionModel().selectedItemProperty();
        less.disableProperty().bind(selection.isNull());
        more.disableProperty().bind(selection.isNull());
        HBox summary = new HBox(10, new Label("Количество в выбранной строке"), less, more, Frame.spacer(), totalLabel);
        summary.setAlignment(Pos.CENTER_LEFT);
        VBox content = Frame.content(buildCustomerRow(), table, summary);
        content.setPadding(new Insets(16));
        return Frame.page(title(), content, buildFooter());
    }

    private HBox buildCustomerRow() {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        if (Session.canManageOrders()) {
            clientCombo.setPromptText("Выберите клиента");
            clientCombo.setPrefWidth(360);
            try {
                clientCombo.getItems().setAll(new UserDao().findClients());
            } catch (SQLException e) {
                e.printStackTrace();
                Dialogs.error("Не удалось загрузить список клиентов из базы данных.");
            }
            row.getChildren().addAll(Frame.label("Клиент:", "field-label"), clientCombo);
        } else {
            row.getChildren().add(Frame.label("Клиент: " + Session.user().fullName(), "field-label"));
        }
        return row;
    }

    private HBox buildFooter() {
        Button backButton = Frame.button("Назад", true);
        backButton.setOnAction(event -> Navigator.back());
        Button removeButton = Frame.button("Удалить позицию", true);
        removeButton.setOnAction(event -> removeSelected());
        Button confirmButton = Frame.button("Подтвердить заказ", false);
        confirmButton.disableProperty().bind(javafx.beans.binding.Bindings.isEmpty(items));
        removeButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        confirmButton.setOnAction(event -> confirmOrder());
        return Frame.footer(backButton, removeButton, OrderButtons.cancelOrder(), Frame.spacer(), confirmButton);
    }

    private void adjust(int delta) {
        CartItem item = table.getSelectionModel().getSelectedItem();
        if (item == null) return;
        if (delta < 0 && item.getQuantity() == 1) {
            if (Dialogs.confirm("Убрать товар из корзины?")) removeSelected();
            return;
        }
        try {
            if (delta > 0 && item.getQuantity() >= orderDao.available(item.getStockItemId())) {
                Dialogs.warning("Больше пар этого размера на складе нет.");
                return;
            }
            item.addQuantity(delta);
            table.refresh();
            table.sort();
            updateTotal();
        } catch (SQLException ex) {
            Dialogs.error("Не удалось проверить остаток. Количество не изменилось.");
        }
    }

    private void updateTotal() {
        BigDecimal total = items.stream().map(CartItem::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        totalLabel.setText("Пар: " + Session.cartPairs() + "    Итого: " + Formats.money(total));
    }

    private void removeSelected() {
        CartItem selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.warning("Выберите в таблице позицию, которую нужно удалить из заказа.");
            return;
        }
        Session.cart().remove(selected);
        items.remove(selected);
        updateTotal();
    }

    private void confirmOrder() {
        if (items.isEmpty()) {
            Dialogs.warning("В заказе нет ни одной позиции. Выберите товары в каталоге.");
            return;
        }
        User customer = Session.canManageOrders() ? clientCombo.getValue() : Session.user();
        if (customer == null) {
            Dialogs.warning("Выберите клиента, на которого оформляется заказ.");
            return;
        }
        if (!Dialogs.confirm("Подтвердить заказ для клиента «" + customer.fullName() + "»?\n"
                + totalLabel.getText())) {
            return;
        }
        try {
            LocalDate today = LocalDate.now();
            int orderId = orderDao.createOrder(customer.userId(), today, new ArrayList<>(items));
            Session.clearCart();
            Dialogs.info("Заказ № " + orderId + " оформлен " + Formats.date(today) + ".");
            Navigator.backTo(Navigator.contains("orders") ? "orders" : "catalog");
        } catch (StockException e) {
            Dialogs.error(e.getMessage() + "\nУдалите позицию или выберите другое количество и повторите оформление.");
        } catch (SQLException e) {
            e.printStackTrace();
            Dialogs.error("Не удалось сохранить заказ в базе данных. Заказ не оформлен, "
                    + "выбранные позиции сохранены — повторите попытку.");
        }
    }
}

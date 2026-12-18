package com.example.obuv.controller;

import com.example.obuv.db.*;
import com.example.obuv.model.*;
import com.example.obuv.ui.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

/** Изменение одной позиции без вмешательства в корзину нового заказа. */
public final class LineEditor implements Screen {
    private final int orderId;
    private final OrderLine old;
    private final ProductDao products = new ProductDao();
    private final ComboBox<Model> models = new ComboBox<>();
    private final ComboBox<Choice> sizes = new ComboBox<>();
    private final TextField count = new TextField("1");
    private final Label amount = Frame.label("", "user-name");
    private final Button save = Frame.button("Сохранить", false);

    private record Model(Product product) {
        public String toString() {
            return product.getManufacturerName() + " | " + product.getProductName() + "  № " + product.getProductId();
        }
    }

    private record Choice(SizeStock stock, int limit) {
        public String toString() { return stock.shoeSize() + "   •   доступно пар: " + limit; }
    }

    public LineEditor(int orderId, OrderLine old) {
        this.orderId = orderId;
        this.old = old;
    }

    public String title() {
        return (old == null ? "Добавление позиции" : "Изменение позиции") + " • заказ № " + orderId;
    }

    public Parent view() {
        Button back = Frame.button("Назад", true);
        back.setOnAction(e -> Navigator.back());
        if (!Session.isAdministrator()) return Frame.page(title(), new Label("Нет доступа"), Frame.footer(back));
        models.setMaxWidth(Double.MAX_VALUE);
        sizes.setMaxWidth(Double.MAX_VALUE);
        models.setPromptText("Выберите модель");
        sizes.setPromptText("Выберите размер");
        count.setTextFormatter(new TextFormatter<String>(c -> c.getControlNewText().matches("[0-9]{0,9}") ? c : null));
        count.textProperty().addListener((o, a, b) -> recalculate());
        sizes.valueProperty().addListener((o, a, b) -> {
            count.setText(same(b) ? String.valueOf(old.quantity()) : "1");
            recalculate();
        });
        models.valueProperty().addListener((o, a, b) -> loadSizes(b));
        save.setDisable(true);
        save.setOnAction(e -> submit());
        try {
            int original = old == null ? -1 : products.productForStock(old.stockItemId());
            for (Product p : products.findAll(LocalDate.now())) {
                if (p.getTotalQuantity() > 0 || p.getProductId() == original) {
                    Model m = new Model(p);
                    models.getItems().add(m);
                    if (p.getProductId() == original) models.setValue(m);
                }
            }
        } catch (SQLException e) {
            Dialogs.error("Не удалось загрузить модели. Откройте заказ повторно.");
        }
        VBox content = Frame.content(new Label("Модель"), models, new Label("Размер"), sizes,
                new Label("Количество пар"), count, amount);
        content.setMaxWidth(620);
        content.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        return Frame.page(title(), content, Frame.footer(back, Frame.spacer(), save));
    }

    private boolean same(Choice c) {
        return old != null && c != null && old.stockItemId() == c.stock().stockItemId();
    }

    private void loadSizes(Model model) {
        sizes.setValue(null);
        sizes.getItems().clear();
        save.setDisable(true);
        if (model == null) return;
        try {
            for (SizeStock s : products.findSizes(model.product().getProductId())) {
                boolean current = old != null && old.stockItemId() == s.stockItemId();
                int limit = s.quantity() + (current ? old.quantity() : 0);
                if (limit <= 0) continue;
                Choice c = new Choice(s, limit);
                sizes.getItems().add(c);
                if (current) sizes.setValue(c);
            }
            if (sizes.getItems().isEmpty()) amount.setText("Этой модели больше нет на складе.");
        } catch (SQLException e) {
            Dialogs.error("Не удалось проверить доступные размеры.");
        }
    }

    private BigDecimal price() {
        return same(sizes.getValue()) ? old.unitPrice() : models.getValue().product().getFinalPrice();
    }

    private void recalculate() {
        Choice c = sizes.getValue();
        int n = count.getText().isEmpty() ? 0 : Integer.parseInt(count.getText());
        save.setDisable(c == null || n < 1 || n > c.limit());
        if (c == null) amount.setText("");
        else if (save.isDisabled()) amount.setText("Укажите количество от 1 до " + c.limit());
        else amount.setText(Formats.money(price()) + " × " + n + " = " + Formats.money(price().multiply(BigDecimal.valueOf(n))));
    }

    private void submit() {
        if (!Session.isAdministrator() || save.isDisabled()) return;
        Product p = models.getValue().product();
        SizeStock s = sizes.getValue().stock();
        CartItem item = new CartItem(s.stockItemId(), p.getProductName(), p.getManufacturerName(),
                s.shoeSize(), Integer.parseInt(count.getText()), price());
        try {
            new OrderDao().saveLine(orderId, old, item);
            Navigator.back();
        } catch (StockException e) {
            Dialogs.warning(e.getMessage());
        } catch (SQLException e) {
            Dialogs.error("23505".equals(e.getSQLState())
                    ? "Такая модель этого размера уже есть в заказе. Измените количество в исходной строке."
                    : "Изменения не сохранены. Откройте заказ заново и проверьте его состав.");
        }
    }
}

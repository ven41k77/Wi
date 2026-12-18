package com.example.obuv.controller;

import com.example.obuv.db.ProductDao;
import com.example.obuv.model.CartItem;
import com.example.obuv.model.Product;
import com.example.obuv.model.SizeStock;
import com.example.obuv.ui.Dialogs;
import com.example.obuv.ui.Formats;
import com.example.obuv.ui.Frame;
import com.example.obuv.ui.Images;
import com.example.obuv.ui.Navigator;
import com.example.obuv.ui.OrderButtons;
import com.example.obuv.ui.Screen;
import com.example.obuv.ui.Session;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;

/** Форма просмотра товара: данные загружаются из БД при каждом открытии. */
public class ProductViewController implements Screen {

    /** Размер, доступный для заказа, с учётом того, что уже добавлено в заказ. */
    private record SizeOption(SizeStock stock, int available) {

        @Override
        public String toString() {
            return stock.shoeSize() + " (доступно: " + available + " пар.)";
        }
    }

    private static final int MAX_QUANTITY_DIGITS = 3;

    private final ProductDao productDao = new ProductDao();
    private final int productId;
    private final ComboBox<SizeOption> sizeCombo = new ComboBox<>();
    private final TextField quantityField = new TextField("1");
    private final Label quantityHint = Frame.label("", "hint-error");
    private Product product;

    public ProductViewController(int productId) {
        this.productId = productId;
    }

    @Override
    public String title() {
        return "Просмотр товара";
    }

    @Override
    public Parent view() {
        List<SizeStock> sizes;
        try {
            Optional<Product> loaded = productDao.findById(productId, LocalDate.now());
            if (loaded.isEmpty()) {
                return failure("Товар не найден: возможно, он был удалён из каталога.");
            }
            product = loaded.get();
            sizes = productDao.findSizes(productId);
        } catch (SQLException e) {
            e.printStackTrace();
            return failure("Не удалось загрузить данные товара из базы данных. Вернитесь назад и повторите попытку.");
        }
        List<SizeOption> options = sizes.stream()
                .map(size -> new SizeOption(size, size.quantity() - Session.cartQuantityFor(size.stockItemId())))
                .filter(option -> option.available() > 0)
                .collect(Collectors.toList());

        ScrollPane scroll = new ScrollPane(buildDetails(sizes, options));
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent;");
        return Frame.page(title(), scroll, buildFooter());
    }

    private Parent failure(String message) {
        Dialogs.error(message);
        return Frame.page(title(), Frame.content(Frame.label(message, "card-text")), buildFooter());
    }

    private HBox buildFooter() {
        Button backButton = Frame.button("Назад", true);
        backButton.setOnAction(event -> Navigator.back());
        HBox footer = Frame.footer(backButton);
        if (Session.isAuthorized()) {
            footer.getChildren().addAll(OrderButtons.openCart(), OrderButtons.cancelOrder());
        }
        return footer;
    }

    private HBox buildDetails(List<SizeStock> sizes, List<SizeOption> options) {
        ImageView image = new ImageView(Images.product(product.getImageName(), 720));
        image.setFitWidth(360);
        image.setFitHeight(360);
        image.setPreserveRatio(true);

        Label title = Frame.label(product.getManufacturerName() + " | " + product.getProductName(), "heading");
        title.setWrapText(true);

        VBox info = new VBox(10, title,
                row("Категория: ", product.getCategoryName() + " (" + product.getSubcategoryName() + ")"),
                buildPrice(),
                row("Состав: ", product.getComposition()),
                row("Описание: ", product.getDescription()),
                row("Размерный ряд: ", describeSizeRange(sizes)),
                row("Доступные для заказа размеры: ", options.isEmpty() ? "нет в наличии"
                        : options.stream().map(option -> option.stock().shoeSize() + " (" + option.available() + " шт.)")
                        .collect(Collectors.joining(", "))));
        if (Session.isAuthorized()) {
            info.getChildren().add(buildOrderControls(options));
        }
        HBox.setHgrow(info, javafx.scene.layout.Priority.ALWAYS);

        HBox details = new HBox(24, image, info);
        details.setPadding(new Insets(16));
        details.setStyle("-fx-background-color: #FFFFFF;");
        return details;
    }

    private HBox buildPrice() {
        Label price = Frame.label(Formats.money(product.getFinalPrice()), "price");
        HBox box = new HBox(12);
        box.setAlignment(Pos.BASELINE_LEFT);
        if (product.hasDiscount()) {
            Text oldPrice = new Text(Formats.money(product.getBasePrice()));
            oldPrice.getStyleClass().add("price-old");
            oldPrice.setStrikethrough(true);
            box.getChildren().add(oldPrice);
        }
        box.getChildren().add(price);
        return box;
    }

    private VBox buildOrderControls(List<SizeOption> options) {
        sizeCombo.getItems().setAll(options);
        sizeCombo.setPromptText("Выберите размер");
        sizeCombo.setPrefWidth(230);
        sizeCombo.valueProperty().addListener((observable, oldValue, newValue) -> {
            quantityField.setText("1");
            quantityHint.setText("");
        });

        quantityField.setPrefWidth(70);
        quantityField.setTextFormatter(new TextFormatter<String>(change -> {
            if (change.getControlNewText().matches("\\d{0," + MAX_QUANTITY_DIGITS + "}")) {
                quantityHint.setText("");
                return change;
            }
            quantityHint.setText("Количество вводится только цифрами (не более " + MAX_QUANTITY_DIGITS + " знаков).");
            return null;
        }));

        Button minusButton = Frame.button("−", true);
        minusButton.setOnAction(event -> changeQuantity(-1));
        Button plusButton = Frame.button("+", true);
        plusButton.setOnAction(event -> changeQuantity(1));

        Button addButton = Frame.button("Добавить в заказ", false);
        addButton.setDisable(options.isEmpty());
        addButton.setOnAction(event -> addToOrder());
        sizeCombo.setDisable(options.isEmpty());
        quantityField.setDisable(options.isEmpty());

        HBox sizeRow = new HBox(10, fixedLabel("Размер:"), sizeCombo);
        sizeRow.setAlignment(Pos.CENTER_LEFT);
        HBox quantityRow = new HBox(10, fixedLabel("Количество:"), minusButton, quantityField, plusButton);
        quantityRow.setAlignment(Pos.CENTER_LEFT);
        return new VBox(10, sizeRow, quantityRow, quantityHint, addButton);
    }

    private void changeQuantity(int delta) {
        int current = quantityField.getText().isEmpty() ? 0 : Integer.parseInt(quantityField.getText());
        SizeOption size = sizeCombo.getValue();
        int max = size == null ? 999 : Math.min(999, size.available());
        quantityField.setText(String.valueOf(Math.min(max, Math.max(1, current + delta))));
    }

    private void addToOrder() {
        SizeOption option = sizeCombo.getValue();
        if (option == null) {
            Dialogs.warning("Выберите размер обуви из списка доступных размеров.");
            return;
        }
        if (quantityField.getText().isEmpty() || Integer.parseInt(quantityField.getText()) < 1) {
            Dialogs.warning("Укажите количество пар: целое число не меньше 1.");
            return;
        }
        int quantity = Integer.parseInt(quantityField.getText());
        if (quantity > option.available()) {
            Dialogs.error("Нельзя заказать " + quantity + " пар размера " + option.stock().shoeSize()
                    + ": доступно только " + option.available() + ". Уменьшите количество.");
            return;
        }
        Session.addToCart(new CartItem(option.stock().stockItemId(), product.getProductName(),
                product.getManufacturerName(), option.stock().shoeSize(), quantity, product.getFinalPrice()));
        Dialogs.info("Позиция добавлена в заказ: " + product.getProductName() + ", размер "
                + option.stock().shoeSize() + ", " + quantity + " пар.\n"
                + "Можно выбрать другие товары или нажать «Оформить заказ».");
        Navigator.refresh();
    }

    private String describeSizeRange(List<SizeStock> sizes) {
        if (sizes.isEmpty()) {
            return "не указан";
        }
        return sizes.stream().map(size -> String.valueOf(size.shoeSize())).collect(Collectors.joining(", "));
    }

    /** Подпись не сокращается до «...» при нехватке места. */
    private Label fixedLabel(String text) {
        Label label = Frame.label(text, "field-label");
        label.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        return label;
    }

    private HBox row(String caption, String value) {
        Label captionLabel = fixedLabel(caption);
        captionLabel.setStyle("-fx-font-weight: bold;");
        Label valueLabel = Frame.label(value, "field-label");
        valueLabel.setWrapText(true);
        HBox.setHgrow(valueLabel, javafx.scene.layout.Priority.ALWAYS);
        HBox row = new HBox(6, captionLabel, valueLabel);
        row.setAlignment(Pos.TOP_LEFT);
        return row;
    }
}

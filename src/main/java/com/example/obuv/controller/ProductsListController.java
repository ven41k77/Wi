package com.example.obuv.controller;

import com.example.obuv.db.ProductDao;
import com.example.obuv.model.Product;
import com.example.obuv.ui.Dialogs;
import com.example.obuv.ui.Frame;
import com.example.obuv.ui.Navigator;
import com.example.obuv.ui.OrderButtons;
import com.example.obuv.ui.Screen;
import com.example.obuv.ui.Session;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Каталог моделей. Поиск, фильтр и сортировка применяются совместно и сразу, без кнопок. */
public class ProductsListController implements Screen {

    private static final String SORT_NONE = "Без сортировки";
    private static final String SORT_PRICE_ASC = "Цена: по возрастанию";
    private static final String SORT_NAME_ASC = "Название: А-Я";
    private static final String SORT_NAME_DESC = "Названия: Я-А";
    private static final String SORT_PRICE_DESC = "Цена: по убыванию";
    private static final String ALL_CATEGORIES = "Все категории";
    private static final Locale RUSSIAN = Locale.forLanguageTag("ru");

    // Параметры сохраняются при переходах между окнами и сбрасываются при смене пользователя
    private static boolean onlyStock;
    private static boolean onlyDiscount;
    private static String savedSearch = "";
    private static String savedSort = SORT_NONE;
    private static String savedCategory = ALL_CATEGORIES;

    private final ProductDao productDao = new ProductDao();
    private final boolean pickingMode;
    private final TextField searchField = new TextField();
    private final ComboBox<String> sortCombo = new ComboBox<>();
    private final ComboBox<String> categoryCombo = new ComboBox<>();
    private FilteredList<Product> filteredProducts;
    private SortedList<Product> sortedProducts;

    /** pickingMode: каталог открыт из списка заказов для добавления нового заказа. */
    public ProductsListController(boolean pickingMode) {
        this.pickingMode = pickingMode;
    }

    public static void resetState() {
        onlyStock = onlyDiscount = false;
        savedSearch = "";
        savedSort = SORT_NONE;
        savedCategory = ALL_CATEGORIES;
    }

    @Override
    public String title() {
        return pickingMode ? "Выбор товаров для заказа" : "Список товаров";
    }

    @Override
    public Parent view() {
        List<Product> products = new ArrayList<>();
        List<String> categories = new ArrayList<>();
        try {
            products = productDao.findAll(LocalDate.now());
            categories = productDao.findCategoryNames();
        } catch (SQLException e) {
            e.printStackTrace();
            Dialogs.error("Не удалось загрузить список товаров из базы данных. "
                    + "Проверьте подключение к PostgreSQL и повторите попытку.");
        }
        filteredProducts = new FilteredList<>(FXCollections.observableArrayList(products));
        sortedProducts = new SortedList<>(filteredProducts);

        ListView<Product> listView = new ListView<>(sortedProducts);
        listView.setPlaceholder(new Label("Товары не найдены"));
        listView.setCellFactory(view -> new ProductListCell(this::openProduct));
        VBox.setVgrow(listView, Priority.ALWAYS);

        VBox center = new VBox(listView);
        if (Session.isAuthorized()) {
            center.getChildren().add(0, buildToolbar(categories));
        }
        return Frame.page(title(), center, buildFooter());
    }

    private VBox buildToolbar(List<String> categories) {
        searchField.setPromptText("Модель, бренд, состав…");
        HBox.setHgrow(searchField, Priority.ALWAYS);

        sortCombo.getItems().setAll(SORT_NONE, SORT_PRICE_ASC, SORT_PRICE_DESC, SORT_NAME_ASC, SORT_NAME_DESC);
        sortCombo.setValue(savedSort);
        sortCombo.setPrefWidth(230);

        categoryCombo.getItems().add(ALL_CATEGORIES);
        categoryCombo.getItems().addAll(categories);
        categoryCombo.setValue(categoryCombo.getItems().contains(savedCategory) ? savedCategory : ALL_CATEGORIES);
        categoryCombo.setPrefWidth(220);

        searchField.setText(savedSearch);
        applyFilter();
        applySort();

        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            savedSearch = newValue;
            applyFilter();
        });
        categoryCombo.valueProperty().addListener((observable, oldValue, newValue) -> {
            savedCategory = newValue;
            applyFilter();
        });
        sortCombo.valueProperty().addListener((observable, oldValue, newValue) -> {
            savedSort = newValue;
            applySort();
        });

        HBox toolbar = new HBox(12, searchField, sortCombo, categoryCombo);
        toolbar.setPadding(new Insets(12, 16, 12, 16));
        var stock = new javafx.scene.control.CheckBox("В наличии");
        var discount = new javafx.scene.control.CheckBox("Со скидкой");
        stock.setSelected(onlyStock);
        discount.setVisible(com.example.obuv.db.Database.discountsEnabled());
        discount.setManaged(discount.isVisible());
        discount.setSelected(onlyDiscount);
        stock.setOnAction(e -> { onlyStock = stock.isSelected(); applyFilter(); });
        discount.setOnAction(e -> { onlyDiscount = discount.isSelected(); applyFilter(); });
        var count = Frame.label("", "user-role");
        count.textProperty().bind(javafx.beans.binding.Bindings.size(filteredProducts).asString("Найдено моделей: %d"));
        var reset = Frame.button("Сбросить", true);
        reset.setOnAction(e -> {
            resetState();
            stock.setSelected(false);
            discount.setSelected(false);
            searchField.clear();
            categoryCombo.setValue(ALL_CATEGORIES);
            sortCombo.setValue(SORT_NONE);
            applyFilter();
        });
        toolbar.getChildren().add(reset);
        var filters = new HBox(20, stock, discount, Frame.spacer(), count);
        filters.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        filters.setPadding(new Insets(0, 16, 10, 16));
        return new VBox(toolbar, filters);
    }

    private void applyFilter() {
        String query = searchField.getText().trim().toLowerCase(RUSSIAN);
        String category = categoryCombo.getValue();
        boolean allCategories = category == null || ALL_CATEGORIES.equals(category);
        String[] words = query.replace('ё', 'е').split("\\s+");
        filteredProducts.setPredicate(product -> {
            if (!allCategories && !category.equals(product.getCategoryName())) return false;
            if (onlyStock && product.getTotalQuantity() <= 0 || onlyDiscount && !product.hasDiscount()) return false;
            String text = String.join(" ", product.getProductName(), product.getManufacturerName(),
                    product.getCategoryName(), product.getSubcategoryName(), product.getComposition(),
                    product.getDescription()).toLowerCase(RUSSIAN).replace('ё', 'е');
            for (String word : words) if (!text.contains(word)) return false;
            return true;
        });
    }

    private void applySort() {
        Comparator<Product> byPrice =
                Comparator.comparing(Product::getFinalPrice);

        Comparator<Product> byName =
                Comparator.comparing(Product::getProductName,
                        java.text.Collator.getInstance(RUSSIAN));

        String sort = sortCombo.getValue();

        if (SORT_PRICE_ASC.equals(sort)) {
            sortedProducts.setComparator(byPrice);
        } else if (SORT_PRICE_DESC.equals(sort)) {
            sortedProducts.setComparator(byPrice.reversed());
        } else if (SORT_NAME_ASC.equals(sort)) {
            sortedProducts.setComparator(byName);
        } else if (SORT_NAME_DESC.equals(sort)) {
            sortedProducts.setComparator(byName.reversed());
        } else {
            sortedProducts.setComparator(null);
        }
    }

    private HBox buildFooter() {
        Button logoutButton = Frame.button(Session.isAuthorized() ? "Выйти" : "К авторизации", true);
        logoutButton.setOnAction(event -> signOut());

        Button reload = Frame.button("Обновить", true);
        reload.setOnAction(event -> Navigator.refresh());
        HBox footer = Frame.footer(reload);
        if (Session.isAuthorized()) {
            footer.getChildren().addAll(OrderButtons.openCart(), OrderButtons.cancelOrder());
        }
        if (pickingMode) {
            Button backButton = Frame.button("Назад", true);
            backButton.setOnAction(event -> Navigator.back());
            footer.getChildren().addAll(Frame.spacer(), backButton);
        } else {
            if (Session.canManageOrders()) {
                Button ordersButton = Frame.button("Заказы", false);
                ordersButton.setOnAction(event -> Navigator.show("orders", OrdersListController::new));
                footer.getChildren().add(ordersButton);
            }
            footer.getChildren().addAll(Frame.spacer(), logoutButton);
        }
        return footer;
    }

    private void signOut() {
        if (!Session.cart().isEmpty()
                && !Dialogs.confirm("В корзине остались товары. "
                + "При выходе они будут удалены. Выйти?")) {
            return;
        }
        Session.signOut();
        resetState();
        Navigator.resetTo("signin", SignInController::new);
    }

    private void openProduct(Product product) {
        Navigator.show("product", () -> new ProductViewController(product.getProductId()));
    }
}

package com.example.obuv.db;

import com.example.obuv.logic.PricingService;
import com.example.obuv.model.Product;
import com.example.obuv.model.SizeStock;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ProductDao {

    private static final String SELECT_PRODUCTS =
            "select p.product_id, p.image_name, c.category_name, sc.subcategory_name, p.product_name, "
                    + "m.manufacturer_name, p.composition, p.description, p.price, "
                    + "coalesce((select sum(si.quantity) from stock_items as si "
                    + "where si.product_id = p.product_id), 0) as total_quantity, "
                    + "exists (select 1 from order_items as oi "
                    + "inner join stock_items as si on si.stock_item_id = oi.stock_item_id "
                    + "inner join orders as o on o.order_id = oi.order_id "
                    + "where si.product_id = p.product_id and o.order_date >= ? and o.order_date < ?) "
                    + "as had_previous_month_orders "
                    + "from products as p "
                    + "inner join subcategories as sc on sc.subcategory_id = p.subcategory_id "
                    + "inner join categories as c on c.category_id = sc.category_id "
                    + "inner join manufacturers as m on m.manufacturer_id = p.manufacturer_id ";

    public int productForStock(int stockId) throws SQLException {
        try (Connection c = Database.openConnection();
             PreparedStatement p = c.prepareStatement("select product_id from stock_items where stock_item_id=?")) {
            p.setInt(1, stockId);
            try (ResultSet rs = p.executeQuery()) {
                if (!rs.next()) throw new SQLException("Позиция не найдена");
                return rs.getInt(1);
            }
        }
    }

    public List<Product> findAll(LocalDate today) throws SQLException {
        List<Product> products = new ArrayList<>();
        try (Connection connection = Database.openConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_PRODUCTS + "order by p.product_id")) {
            bindPreviousMonth(statement, today);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    products.add(readProduct(rows));
                }
            }
        }
        return products;
    }

    public Optional<Product> findById(int productId, LocalDate today) throws SQLException {
        try (Connection connection = Database.openConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_PRODUCTS + "where p.product_id = ?")) {
            bindPreviousMonth(statement, today);
            statement.setInt(3, productId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(readProduct(rows)) : Optional.empty();
            }
        }
    }

    /** Размерный ряд модели: все размеры, включая закончившиеся. */
    public List<SizeStock> findSizes(int productId) throws SQLException {
        List<SizeStock> sizes = new ArrayList<>();
        try (Connection connection = Database.openConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "select stock_item_id, size_value as shoe_size, quantity from stock_items join sizes using(size_id) "
                             + "where product_id = ? order by shoe_size")) {
            statement.setInt(1, productId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    sizes.add(new SizeStock(rows.getInt("stock_item_id"),
                            rows.getBigDecimal("shoe_size").stripTrailingZeros().toPlainString().replace('.', ','), rows.getInt("quantity")));
                }
            }
        }
        return sizes;
    }

    public List<String> findCategoryNames() throws SQLException {
        List<String> names = new ArrayList<>();
        try (Connection connection = Database.openConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "select category_name from categories order by category_id");
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                names.add(rows.getString("category_name"));
            }
        }
        return names;
    }

    private void bindPreviousMonth(PreparedStatement statement, LocalDate today) throws SQLException {
        statement.setObject(1, PricingService.previousMonthStart(today));
        statement.setObject(2, PricingService.currentMonthStart(today));
    }

    private Product readProduct(ResultSet rows) throws SQLException {
        return new Product(
                rows.getInt("product_id"),
                rows.getString("image_name"),
                rows.getString("category_name"),
                rows.getString("subcategory_name"),
                rows.getString("product_name"),
                rows.getString("manufacturer_name"),
                rows.getString("composition"),
                rows.getString("description"),
                rows.getBigDecimal("price"),
                rows.getInt("total_quantity"),
                !Database.discountsEnabled() || rows.getBoolean("had_previous_month_orders"));
    }
}

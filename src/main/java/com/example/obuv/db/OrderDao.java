package com.example.obuv.db;

import com.example.obuv.model.CartItem;
import com.example.obuv.ui.Session;
import com.example.obuv.model.OrderLine;
import com.example.obuv.model.OrderSummary;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class OrderDao {

    private static void requireStaff() throws SQLException {
        if (!Session.canManageOrders()) throw new SQLException("Нет доступа к заказам");
    }

    private static void requireAdmin() throws SQLException {
        if (!Session.isAdministrator()) throw new SQLException("Изменить заказ может только администратор");
    }

    private static final String SELECT_ORDERS =
            "select o.order_id, o.order_date, o.user_id, "
                    + "concat_ws(' ', u.last_name, u.first_name, u.middle_name) as customer_name, "
                    + "coalesce(sum(oi.quantity * oi.unit_price), 0) as total "
                    + "from orders as o "
                    + "inner join users as u on u.user_id = o.user_id "
                    + "left join order_items as oi on oi.order_id = o.order_id ";

    private static final String GROUP_ORDERS =
            "group by o.order_id, o.order_date, o.user_id, u.last_name, u.first_name, u.middle_name ";

    /** Оформление заказа одной транзакцией: списание остатков и запись позиций. */
    public int createOrder(int customerId, LocalDate orderDate, List<CartItem> items)
            throws SQLException, StockException {
        if (!Session.isAuthorized() || (!Session.canManageOrders() && customerId != Session.user().userId()))
            throw new SQLException("Нельзя оформить заказ для другого клиента");
        try (Connection connection = Database.openConnection()) {
            connection.setAutoCommit(false);
            try {
                if (items.isEmpty()) throw new StockException("Корзина пуста.");
                items = new ArrayList<>(items);
                items.sort(java.util.Comparator.comparingInt(CartItem::getStockItemId));
                int orderId = insertOrder(connection, customerId, orderDate);
                for (CartItem item : items) {
                    reserveStock(connection, item);
                    insertOrderItem(connection, orderId, item);
                }
                connection.commit();
                return orderId;
            } catch (SQLException | StockException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    public List<OrderSummary> findOrders() throws SQLException {
        requireStaff();
        List<OrderSummary> orders = new ArrayList<>();
        try (Connection connection = Database.openConnection();
             PreparedStatement statement = connection.prepareStatement(
                     SELECT_ORDERS + GROUP_ORDERS + "order by o.order_date desc, o.order_id desc")) {
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) orders.add(readOrder(rows));
            }
        }
        return orders;
    }

    public Optional<OrderSummary> findById(int orderId) throws SQLException {
        requireStaff();
        try (Connection connection = Database.openConnection();
             PreparedStatement statement = connection.prepareStatement(
                     SELECT_ORDERS + "where o.order_id = ? " + GROUP_ORDERS)) {
            statement.setInt(1, orderId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(readOrder(rows)) : Optional.empty();
            }
        }
    }

    public List<OrderLine> findLines(int orderId) throws SQLException {
        requireStaff();
        List<OrderLine> lines = new ArrayList<>();
        try (Connection connection = Database.openConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "select oi.order_item_id, oi.stock_item_id, p.product_name, m.manufacturer_name, "
                             + "sz.size_value as shoe_size, oi.quantity, oi.unit_price "
                             + "from order_items as oi "
                             + "inner join stock_items as si on si.stock_item_id = oi.stock_item_id "
                             + "inner join sizes sz on sz.size_id = si.size_id inner join products as p on p.product_id = si.product_id "
                             + "inner join manufacturers as m on m.manufacturer_id = p.manufacturer_id "
                             + "where oi.order_id = ? order by oi.order_item_id")) {
            statement.setInt(1, orderId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    lines.add(new OrderLine(rows.getInt("order_item_id"), rows.getInt("stock_item_id"),
                            rows.getString("product_name"), rows.getString("manufacturer_name"),
                            rows.getBigDecimal("shoe_size").stripTrailingZeros().toPlainString().replace('.', ','), rows.getInt("quantity"), rows.getBigDecimal("unit_price")));
                }
            }
        }
        return lines;
    }

    /** Удаление заказа возвращает заказанные пары в остаток. */
    private void lockOrder(Connection connection, int id) throws SQLException {
        try (PreparedStatement lock = connection.prepareStatement(
                "select order_id from orders where order_id = ? for update")) {
            lock.setInt(1, id);
            try (ResultSet rows = lock.executeQuery()) {
                if (!rows.next()) throw new SQLException("Заказ уже удалён");
            }
        }
    }

    public int available(int stockId) throws SQLException {
        try (Connection c = Database.openConnection();
             PreparedStatement p = c.prepareStatement("select quantity from stock_items where stock_item_id = ?")) {
            p.setInt(1, stockId);
            try (ResultSet rows = p.executeQuery()) {
                return rows.next() ? rows.getInt(1) : 0;
            }
        }
    }

    public void deleteOrder(int orderId) throws SQLException {
        deleteOrder(orderId, null);
    }

    public void deleteOrder(int orderId, Integer soleLine) throws SQLException {
        requireStaff();
        try (Connection connection = Database.openConnection()) {
            connection.setAutoCommit(false);
            try {
                lockOrder(connection, orderId);
                if (soleLine != null) {
                    requireAdmin();
                    try (var p = connection.prepareStatement("select order_item_id from order_items where order_id=?")) {
                        p.setInt(1, orderId);
                        try (var rows = p.executeQuery()) {
                            if (!rows.next() || rows.getInt(1) != soleLine || rows.next())
                                throw new SQLException("Состав заказа изменился");
                        }
                    }
                }
                try (PreparedStatement restore = connection.prepareStatement(
                        "update stock_items as si set quantity = si.quantity + oi.quantity "
                                + "from order_items as oi "
                                + "where oi.stock_item_id = si.stock_item_id and oi.order_id = ?")) {
                    restore.setInt(1, orderId);
                    restore.executeUpdate();
                }
                try (PreparedStatement delete = connection.prepareStatement(
                        "delete from orders where order_id = ?")) {
                    delete.setInt(1, orderId);
                    delete.executeUpdate();
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    public void deleteLine(int orderId, int orderItemId) throws SQLException {
        requireAdmin();
        try (Connection connection = Database.openConnection()) {
            connection.setAutoCommit(false);
            try {
                lockOrder(connection, orderId);
                try (PreparedStatement restore = connection.prepareStatement(
                        "update stock_items as si set quantity = si.quantity + oi.quantity "
                                + "from order_items as oi "
                                + "where oi.stock_item_id = si.stock_item_id and oi.order_item_id = ? and oi.order_id = ? " +
                                "and (select count(*) from order_items where order_id = ?) > 1")) {
                    restore.setInt(1, orderItemId);
                    restore.setInt(2, orderId);
                    restore.setInt(3, orderId);
                    if (restore.executeUpdate() != 1) throw new SQLException("Состав заказа изменился");
                }
                try (PreparedStatement delete = connection.prepareStatement(
                        "delete from order_items where order_item_id = ?")) {
                    delete.setInt(1, orderItemId);
                    delete.executeUpdate();
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    /** Замена и резервирование выполняются целиком или откатываются вместе. */
    public void saveLine(int orderId, OrderLine old, CartItem item) throws SQLException, StockException {
        requireAdmin();
        try (Connection c = Database.openConnection()) {
            c.setAutoCommit(false);
            try {
                lockOrder(c, orderId);
                if (old != null) {
                    try (var remove = c.prepareStatement("delete from order_items where order_id=? and order_item_id=? "
                            + "and stock_item_id=? and quantity=? and unit_price=?")) {
                        remove.setInt(1, orderId);
                        remove.setInt(2, old.orderItemId());
                        remove.setInt(3, old.stockItemId());
                        remove.setInt(4, old.quantity());
                        remove.setBigDecimal(5, old.unitPrice());
                        if (remove.executeUpdate() != 1) throw new StockException("Позиция уже изменена. Откройте заказ заново.");
                    }
                    try (var restore = c.prepareStatement("update stock_items set quantity=quantity+? where stock_item_id=?")) {
                        restore.setInt(1, old.quantity());
                        restore.setInt(2, old.stockItemId());
                        restore.executeUpdate();
                    }
                }
                reserveStock(c, item);
                insertOrderItem(c, orderId, item);
                c.commit();
            } catch (SQLException | StockException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public void updateOrderDate(int orderId, LocalDate orderDate) throws SQLException {
        requireAdmin();
        try (Connection connection = Database.openConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "update orders set order_date = ? where order_id = ?")) {
            statement.setObject(1, orderDate);
            statement.setInt(2, orderId);
            if (statement.executeUpdate() != 1) throw new SQLException("Заказ уже удалён");
        }
    }

    private int insertOrder(Connection connection, int customerId, LocalDate orderDate) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "insert into orders (user_id, order_date) values (?, ?) returning order_id")) {
            statement.setInt(1, customerId);
            statement.setObject(2, orderDate);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getInt(1);
            }
        }
    }

    /** Условие quantity >= ? защищает от заказа сверх остатка при параллельной работе. */
    private void reserveStock(Connection connection, CartItem item) throws SQLException, StockException {
        try (PreparedStatement statement = connection.prepareStatement(
                "update stock_items set quantity = quantity - ? where stock_item_id = ? and quantity >= ?")) {
            statement.setInt(1, item.getQuantity());
            statement.setInt(2, item.getStockItemId());
            statement.setInt(3, item.getQuantity());
            if (statement.executeUpdate() == 0) {
                throw new StockException("Товар «" + item.getProductName() + "», размер " + item.getShoeSize()
                        + ": нужного количества (" + item.getQuantity() + " пар) уже нет в наличии.");
            }
        }
    }

    private void insertOrderItem(Connection connection, int orderId, CartItem item) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "insert into order_items (order_id, stock_item_id, quantity, unit_price) values (?, ?, ?, ?)")) {
            statement.setInt(1, orderId);
            statement.setInt(2, item.getStockItemId());
            statement.setInt(3, item.getQuantity());
            statement.setBigDecimal(4, item.getUnitPrice());
            statement.executeUpdate();
        }
    }

    private OrderSummary readOrder(ResultSet rows) throws SQLException {
        return new OrderSummary(rows.getInt("order_id"), rows.getObject("order_date", LocalDate.class),
                rows.getInt("user_id"), rows.getString("customer_name"), rows.getBigDecimal("total"));
    }
}

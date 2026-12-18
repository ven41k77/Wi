package com.example.obuv.db;

import java.sql.SQLException;

public final class CheckDatabase {
    public static void main(String[] args) {
        try (var c = Database.openConnection()) {
            c.setReadOnly(true);
            try (var statement = c.createStatement()) {
                statement.executeQuery("""
                    select u.user_id,u.login,u.last_name,u.first_name,u.middle_name,r.role_name,
                    p.product_id,p.product_name,p.image_name,p.price,p.composition,p.description,
                    m.manufacturer_name,s.subcategory_name,k.category_name,si.stock_item_id,
                    sz.size_value,si.quantity,o.order_id,o.user_id,o.order_date,
                    i.order_item_id,i.stock_item_id,i.order_id,i.quantity,i.unit_price
                    from users u join roles r using(role_id), products p
                    join manufacturers m using(manufacturer_id)
                    join subcategories s using(subcategory_id) join categories k using(category_id)
                    join stock_items si using(product_id) join sizes sz using(size_id), orders o, order_items i where false
                    """).close();
                try (var rs = statement.executeQuery("select current_database(), (select count(*) from products), (select count(*) from users)")) {
                    rs.next();
                    System.out.printf("Подключение успешно. База %s. Моделей %d, пользователей %d.%n", rs.getString(1),rs.getLong(2),rs.getLong(3));
                }
                try (var rs = statement.executeQuery("select role_name, count(*) from roles join users using(role_id) group by role_name")) {
                    while (rs.next()) System.out.println(rs.getString(1)+" — "+rs.getLong(2));
                }
            }
        } catch (SQLException ex) {
            System.err.println(switch (String.valueOf(ex.getSQLState())) {
                case "28P01", "28000" -> "Проверьте db.user и db.password в db.properties.";
                case "3D000" -> "База не найдена. Проверьте имя базы и порт в db.url.";
                case "42P01", "42703" -> "Структура базы отличается от проекта. Проверьте таблицы и столбцы.";
                case "42501" -> "Пользователю PostgreSQL не хватает прав на чтение.";
                default -> "Проверьте адрес, порт и работу PostgreSQL.";
            });
            if ("42703".equals(ex.getSQLState()) || "42P01".equals(ex.getSQLState())) System.err.println(ex.getMessage());
            System.err.println("SQLSTATE " + ex.getSQLState());
            System.exit(1);
        }
    }
}

package com.example.obuv.db;

import com.example.obuv.model.User;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserDao {

    private static final String SELECT_USERS =
            "select u.user_id, concat_ws(' ', u.last_name, u.first_name, u.middle_name) as full_name, r.role_name "
                    + "from users as u inner join roles as r on r.role_id = u.role_id ";

    public Optional<User> findByLogin(String login) throws SQLException {
        try (Connection connection = Database.openConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_USERS + "where u.login = ?")) {
            statement.setString(1, login);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(readUser(rows)) : Optional.empty();
            }
        }
    }

    public List<User> findClients() throws SQLException {
        List<User> clients = new ArrayList<>();
        try (Connection connection = Database.openConnection();
             PreparedStatement statement = connection.prepareStatement(
                     SELECT_USERS + "where r.role_name = ? order by full_name")) {
            statement.setString(1, User.ROLE_CLIENT);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    clients.add(readUser(rows));
                }
            }
        }
        return clients;
    }

    private User readUser(ResultSet rows) throws SQLException {
        return new User(rows.getInt("user_id"), rows.getString("full_name"), rows.getString("role_name"));
    }
}

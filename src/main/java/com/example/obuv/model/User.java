package com.example.obuv.model;

public record User(int userId, String fullName, String roleName) {

    public static final String ROLE_CLIENT = "Авторизованный пользователь";
    public static final String ROLE_MANAGER = "Менеджер";
    public static final String ROLE_ADMINISTRATOR = "Администратор";

    public boolean isAdministrator() {
        return ROLE_ADMINISTRATOR.equals(roleName);
    }

    public boolean canManageOrders() {
        return isAdministrator() || ROLE_MANAGER.equals(roleName);
    }

    @Override
    public String toString() {
        return fullName;
    }
}

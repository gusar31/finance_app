package ru.finance;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

public final class AuthService {
    private final Storage storage;
    private final Map<String, User> users;

    public AuthService(Storage storage) { this.storage = storage; this.users = storage.loadUsers(); }

    public void register(String login, String password) {
        validate(login, password);
        String key = login.trim().toLowerCase(Locale.ROOT);
        if (users.containsKey(key)) throw new IllegalArgumentException("Пользователь с таким логином уже существует.");
        users.put(key, new User(login.trim(), hash(password)));
        storage.saveUsers(users);
    }

    public String login(String login, String password) {
        validate(login, password);
        User user = users.get(login.trim().toLowerCase(Locale.ROOT));
        if (user == null || !user.passwordMatches(hash(password))) throw new IllegalArgumentException("Неверный логин или пароль.");
        return user.login();
    }

    /** Возвращает исходное написание логина или null, если пользователя нет. */
    public String findLogin(String login) {
        if (login == null) return null;
        User user = users.get(login.trim().toLowerCase(Locale.ROOT));
        return user == null ? null : user.login();
    }

    private void validate(String login, String password) {
        if (login == null || !login.matches("[A-Za-zА-Яа-я0-9_-]{3,30}")) throw new IllegalArgumentException("Логин: 3–30 букв, цифр, _, -.");
        if (password == null || password.length() < 4) throw new IllegalArgumentException("Пароль должен содержать не менее 4 символов.");
    }
    private String hash(String value) {
        try { return toHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    private String toHex(byte[] bytes) {
        StringBuilder result = new StringBuilder(bytes.length * 2);
        for (byte item : bytes) result.append(String.format("%02x", item & 0xff));
        return result.toString();
    }
}

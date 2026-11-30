package ru.finance;

import java.io.Serializable;

final class User implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String login;
    private final String passwordHash;

    User(String login, String passwordHash) {
        this.login = login;
        this.passwordHash = passwordHash;
    }

    String login() { return login; }
    boolean passwordMatches(String hash) { return passwordHash.equals(hash); }
}

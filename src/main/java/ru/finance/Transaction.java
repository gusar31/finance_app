package ru.finance;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

/** Операция кошелька; категория может быть исправлена при переименовании. */
public final class Transaction implements Serializable {
    private static final long serialVersionUID = 1L;
    private final TransactionType type;
    private String category;
    private final double amount;
    private final LocalDateTime createdAt;
    /** Логин второй стороны перевода; для обычной операции отсутствует. */
    private final String counterpartyLogin;

    public Transaction(TransactionType type, String category, double amount) {
        this(type, category, amount, null);
    }

    public Transaction(TransactionType type, String category, double amount, String counterpartyLogin) {
        this(type, category, amount, counterpartyLogin, LocalDateTime.now());
    }

    Transaction(TransactionType type, String category, double amount, String counterpartyLogin, LocalDateTime createdAt) {
        this.type = Objects.requireNonNull(type);
        this.category = requireText(category, "Категория");
        if (!Double.isFinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("Сумма должна быть положительным числом.");
        }
        this.amount = amount;
        this.createdAt = Objects.requireNonNull(createdAt);
        this.counterpartyLogin = counterpartyLogin;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.trim().isEmpty()) throw new IllegalArgumentException(field + " не может быть пустым.");
        return value.trim();
    }

    public TransactionType getType() { return type; }
    public String getCategory() { return category; }
    public double getAmount() { return amount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getCounterpartyLogin() { return counterpartyLogin; }
    void renameCategory(String newName) { this.category = requireText(newName, "Категория"); }
}

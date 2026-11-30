package ru.finance;

import java.io.Serializable;

/** Категория расходов и необязательный лимит расходов для неё. */
public final class BudgetCategory implements Serializable {
    private static final long serialVersionUID = 1L;
    private String name;
    private Double budget;

    public BudgetCategory(String name) {
        if (name == null || name.trim().isEmpty()) throw new IllegalArgumentException("Название категории не может быть пустым.");
        this.name = name.trim();
    }

    public String getName() { return name; }
    public Double getBudget() { return budget; }

    public void setBudget(double budget) {
        if (!Double.isFinite(budget) || budget < 0) throw new IllegalArgumentException("Бюджет должен быть неотрицательным числом.");
        this.budget = budget;
    }
    void clearBudget() { this.budget = null; }
    void rename(String newName) {
        if (newName == null || newName.trim().isEmpty()) throw new IllegalArgumentException("Название категории не может быть пустым.");
        this.name = newName.trim();
    }
}

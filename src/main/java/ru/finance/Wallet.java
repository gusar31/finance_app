package ru.finance;

import java.io.Serializable;
import java.util.*;
import java.util.stream.Collectors;

/** Кошелёк одного пользователя: операции, категории и лимиты. */
public final class Wallet implements Serializable {
    private static final long serialVersionUID = 1L;
    public static final String TRANSFER_CATEGORY = "Переводы";
    private final List<Transaction> transactions = new ArrayList<>();
    private final Map<String, BudgetCategory> expenseCategories = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final Set<String> incomeCategories = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);

    public void createExpenseCategory(String name) { expenseCategories.putIfAbsent(normalize(name), new BudgetCategory(name)); }
    public void createIncomeCategory(String name) { incomeCategories.add(normalize(name)); }

    public void setBudget(String category, double budget) {
        BudgetCategory item = expenseCategories.get(normalize(category));
        if (item == null) throw new IllegalArgumentException("Категория расходов не найдена: " + category);
        item.setBudget(budget);
    }

    public List<String> addExpense(String category, double amount) {
        String key = normalize(category);
        if (!expenseCategories.containsKey(key)) throw new IllegalArgumentException("Категория расходов не найдена: " + category);
        transactions.add(new Transaction(TransactionType.EXPENSE, category, amount));
        return warningsFor(category);
    }

    public List<String> addIncome(String category, double amount) {
        String key = normalize(category);
        if (!incomeCategories.contains(key)) throw new IllegalArgumentException("Категория доходов не найдена: " + category);
        transactions.add(new Transaction(TransactionType.INCOME, category, amount));
        return warningsFor(null);
    }

    /** Создаёт расход, относящийся к переводу другому пользователю. */
    public List<String> recordTransferOut(String recipientLogin, double amount) {
        createExpenseCategory(TRANSFER_CATEGORY);
        transactions.add(new Transaction(TransactionType.EXPENSE, TRANSFER_CATEGORY, amount, recipientLogin));
        return warningsFor(TRANSFER_CATEGORY);
    }

    /** Создаёт доход, полученный переводом от другого пользователя. */
    public List<String> recordTransferIn(String senderLogin, double amount) {
        createIncomeCategory(TRANSFER_CATEGORY);
        transactions.add(new Transaction(TransactionType.INCOME, TRANSFER_CATEGORY, amount, senderLogin));
        return warningsFor(null);
    }

    public double total(TransactionType type) { return transactions.stream().filter(t -> t.getType() == type).mapToDouble(Transaction::getAmount).sum(); }
    public double totalByCategory(TransactionType type, String category) {
        return transactions.stream().filter(t -> t.getType() == type && t.getCategory().equalsIgnoreCase(category)).mapToDouble(Transaction::getAmount).sum();
    }

    public boolean hasCategory(String name) { return expenseCategories.containsKey(normalize(name)) || incomeCategories.contains(normalize(name)); }

    public List<String> warningsFor(String changedExpenseCategory) {
        List<String> result = new ArrayList<>();
        if (changedExpenseCategory != null) {
            BudgetCategory item = expenseCategories.get(normalize(changedExpenseCategory));
            if (item.getBudget() != null && totalByCategory(TransactionType.EXPENSE, item.getName()) > item.getBudget()) {
                result.add("Внимание: превышен бюджет категории «" + item.getName() + "».");
            }
        }
        if (total(TransactionType.EXPENSE) > total(TransactionType.INCOME)) result.add("Внимание: расходы превысили доходы.");
        return result;
    }

    public String report() {
        StringBuilder out = new StringBuilder();
        out.append("Общий доход: ").append(format(total(TransactionType.INCOME))).append('\n');
        out.append("Текущий баланс: ").append(format(total(TransactionType.INCOME) - total(TransactionType.EXPENSE))).append('\n');
        out.append("Доходы по категориям:\n");
        appendTotals(out, TransactionType.INCOME, incomeCategories);
        out.append("Общие расходы: ").append(format(total(TransactionType.EXPENSE))).append('\n');
        out.append("Расходы по категориям:\n");
        appendTotals(out, TransactionType.EXPENSE, expenseCategories.values().stream().map(BudgetCategory::getName).collect(Collectors.toList()));
        out.append("Бюджет по категориям:\n");
        for (BudgetCategory category : expenseCategories.values()) {
            if (category.getBudget() != null) {
                double remaining = category.getBudget() - totalByCategory(TransactionType.EXPENSE, category.getName());
                out.append("- ").append(category.getName()).append(": ").append(format(category.getBudget()))
                    .append(", Оставшийся бюджет: ").append(format(remaining)).append('\n');
            }
        }
        return out.toString();
    }

    public String statistics(Collection<String> categories) {
        StringBuilder out = new StringBuilder("Статистика по выбранным категориям:\n");
        for (String category : categories) {
            if (!hasCategory(category)) { out.append("- Категория не найдена: ").append(category).append('\n'); continue; }
            out.append("- ").append(category.trim()).append(": доходы ").append(format(totalByCategory(TransactionType.INCOME, category)))
                .append(", расходы ").append(format(totalByCategory(TransactionType.EXPENSE, category))).append('\n');
        }
        return out.toString();
    }

    private void appendTotals(StringBuilder out, TransactionType type, Collection<String> categories) {
        for (String category : categories) out.append("- ").append(category).append(": ").append(format(totalByCategory(type, category))).append('\n');
    }
    private String normalize(String value) { if (value == null || value.trim().isEmpty()) throw new IllegalArgumentException("Категория не может быть пустой."); return value.trim(); }
    private String format(double value) { return String.format(Locale.US, "%,.1f", value); }
}

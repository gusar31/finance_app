package ru.finance;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/** Доменная модель кошелька одного пользователя: операции, категории и лимиты. */
public final class Wallet implements Serializable {
    private static final long serialVersionUID = 1L;
    public static final String TRANSFER_CATEGORY = "Переводы";
    private final List<Transaction> transactions = new ArrayList<>();
    private final Map<String, BudgetCategory> expenseCategories = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final Set<String> incomeCategories = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);

    public void createExpenseCategory(String name) { expenseCategories.putIfAbsent(normalize(name), new BudgetCategory(name)); }
    public void createIncomeCategory(String name) { incomeCategories.add(normalize(name)); }

    public void renameExpenseCategory(String oldName, String newName) {
        BudgetCategory category = requiredExpenseCategory(oldName);
        if (expenseCategories.containsKey(normalize(newName))) throw new IllegalArgumentException("Категория расходов уже существует: " + newName);
        expenseCategories.remove(normalize(oldName));
        category.rename(newName);
        expenseCategories.put(category.getName(), category);
        renameOperations(TransactionType.EXPENSE, oldName, category.getName());
    }
    public void renameIncomeCategory(String oldName, String newName) {
        String oldKey = normalize(oldName);
        if (!incomeCategories.contains(oldKey)) throw new IllegalArgumentException("Категория доходов не найдена: " + oldName);
        if (incomeCategories.contains(normalize(newName))) throw new IllegalArgumentException("Категория доходов уже существует: " + newName);
        incomeCategories.remove(oldKey); incomeCategories.add(normalize(newName));
        renameOperations(TransactionType.INCOME, oldName, newName);
    }
    public void deleteExpenseCategory(String name) {
        BudgetCategory category = requiredExpenseCategory(name);
        if (hasOperations(TransactionType.EXPENSE, category.getName())) throw new IllegalArgumentException("Нельзя удалить категорию с операциями.");
        expenseCategories.remove(normalize(name));
    }
    public void deleteIncomeCategory(String name) {
        if (!incomeCategories.contains(normalize(name))) throw new IllegalArgumentException("Категория доходов не найдена: " + name);
        if (hasOperations(TransactionType.INCOME, name)) throw new IllegalArgumentException("Нельзя удалить категорию с операциями.");
        incomeCategories.remove(normalize(name));
    }

    public void setBudget(String category, double budget) { requiredExpenseCategory(category).setBudget(budget); }
    public void clearBudget(String category) { requiredExpenseCategory(category).clearBudget(); }
    public List<String> addExpense(String category, double amount) {
        BudgetCategory item = requiredExpenseCategory(category);
        transactions.add(new Transaction(TransactionType.EXPENSE, item.getName(), amount));
        return warningsFor(item.getName());
    }
    public List<String> addIncome(String category, double amount) {
        String item = requiredIncomeCategory(category);
        transactions.add(new Transaction(TransactionType.INCOME, item, amount));
        return warningsFor(null);
    }
    public List<String> recordTransferOut(String recipientLogin, double amount) { createExpenseCategory(TRANSFER_CATEGORY); transactions.add(new Transaction(TransactionType.EXPENSE, TRANSFER_CATEGORY, amount, recipientLogin)); return warningsFor(TRANSFER_CATEGORY); }
    public List<String> recordTransferIn(String senderLogin, double amount) { createIncomeCategory(TRANSFER_CATEGORY); transactions.add(new Transaction(TransactionType.INCOME, TRANSFER_CATEGORY, amount, senderLogin)); return warningsFor(null); }

    public double total(TransactionType type) { return total(type, null, null); }
    public double balance() { return total(TransactionType.INCOME) - total(TransactionType.EXPENSE); }
    public double totalByCategory(TransactionType type, String category) { return total(type, category, null); }
    public double totalByPeriod(TransactionType type, LocalDate from, LocalDate to) { validatePeriod(from, to); return total(type, null, period(from, to)); }
    public boolean hasCategory(String name) { return expenseCategories.containsKey(normalize(name)) || incomeCategories.contains(normalize(name)); }
    public List<Transaction> getTransactions() { return Collections.unmodifiableList(transactions); }
    public Collection<BudgetCategory> getExpenseCategories() { return Collections.unmodifiableCollection(expenseCategories.values()); }
    public Collection<String> getIncomeCategories() { return Collections.unmodifiableCollection(incomeCategories); }

    public List<String> warningsFor(String changedExpenseCategory) {
        List<String> result = new ArrayList<>();
        if (changedExpenseCategory != null) {
            BudgetCategory item = expenseCategories.get(normalize(changedExpenseCategory));
            if (item != null && item.getBudget() != null && totalByCategory(TransactionType.EXPENSE, item.getName()) > item.getBudget()) result.add("Внимание: превышен бюджет категории «" + item.getName() + "» на " + format(totalByCategory(TransactionType.EXPENSE, item.getName()) - item.getBudget()) + ".");
        }
        if (total(TransactionType.EXPENSE) > total(TransactionType.INCOME)) result.add("Внимание: расходы превысили доходы на " + format(total(TransactionType.EXPENSE) - total(TransactionType.INCOME)) + ".");
        return result;
    }

    public String report() {
        StringBuilder out = new StringBuilder("ФИНАНСОВАЯ СВОДКА\n");
        out.append("Общий доход: ").append(format(total(TransactionType.INCOME))).append(" | Общие расходы: ").append(format(total(TransactionType.EXPENSE))).append(" | Баланс: ").append(format(balance())).append("\n\n");
        out.append("Доходы по категориям:\n"); appendTotals(out, TransactionType.INCOME, incomeCategories);
        out.append("Расходы по категориям:\n"); appendTotals(out, TransactionType.EXPENSE, expenseCategories.values().stream().map(BudgetCategory::getName).collect(Collectors.toList()));
        out.append("Бюджеты расходов:\n").append(String.format("%-25s | %12s | %12s | %12s%n", "Категория", "Бюджет", "Расходы", "Остаток"));
        for (BudgetCategory category : expenseCategories.values()) if (category.getBudget() != null) {
            double spent = totalByCategory(TransactionType.EXPENSE, category.getName());
            out.append(String.format(Locale.US, "%-25s | %12s | %12s | %12s%n", category.getName(), format(category.getBudget()), format(spent), format(category.getBudget() - spent)));
        }
        return out.toString();
    }
    public String statistics(Collection<String> categories) { return statistics(categories, null, null); }
    public String statistics(Collection<String> categories, LocalDate from, LocalDate to) {
        validatePeriod(from, to);
        StringBuilder out = new StringBuilder("Статистика по выбранным категориям"); if (from != null) out.append(" за период ").append(from).append(" — ").append(to); out.append(":\n");
        for (String category : categories) {
            if (!hasCategory(category)) { out.append("- Категория не найдена: ").append(category.trim()).append('\n'); continue; }
            out.append("- ").append(category.trim()).append(": доходы ").append(format(total(TransactionType.INCOME, category, period(from, to)))).append(", расходы ").append(format(total(TransactionType.EXPENSE, category, period(from, to)))).append('\n');
        }
        return out.toString();
    }
    void importOperation(TransactionType type, String category, double amount, String counterparty, java.time.LocalDateTime createdAt) { if (type == TransactionType.EXPENSE) createExpenseCategory(category); else createIncomeCategory(category); transactions.add(new Transaction(type, category, amount, counterparty == null || counterparty.isEmpty() ? null : counterparty, createdAt)); }

    public String history() {
        StringBuilder out = new StringBuilder("История операций:\n");
        if (transactions.isEmpty()) return out.append("(операций пока нет)\n").toString();
        for (Transaction transaction : transactions) {
            out.append(transaction.getCreatedAt()).append(" | ").append(transaction.getType()).append(" | ").append(transaction.getCategory()).append(" | ").append(format(transaction.getAmount()));
            if (transaction.getCounterpartyLogin() != null) out.append(" | пользователь: ").append(transaction.getCounterpartyLogin());
            out.append('\n');
        }
        return out.toString();
    }

    private double total(TransactionType type, String category, LocalDate[] dates) { return transactions.stream().filter(t -> t.getType() == type).filter(t -> category == null || t.getCategory().equalsIgnoreCase(category)).filter(t -> dates == null || (!t.getCreatedAt().toLocalDate().isBefore(dates[0]) && !t.getCreatedAt().toLocalDate().isAfter(dates[1]))).mapToDouble(Transaction::getAmount).sum(); }
    private LocalDate[] period(LocalDate from, LocalDate to) { return from == null ? null : new LocalDate[] { from, to }; }
    private void validatePeriod(LocalDate from, LocalDate to) { if ((from == null) != (to == null)) throw new IllegalArgumentException("Для периода нужны обе даты."); if (from != null && from.isAfter(to)) throw new IllegalArgumentException("Дата начала не может быть позже даты окончания."); }
    private void renameOperations(TransactionType type, String oldName, String newName) { for (Transaction transaction : transactions) if (transaction.getType() == type && transaction.getCategory().equalsIgnoreCase(oldName)) transaction.renameCategory(newName); }
    private boolean hasOperations(TransactionType type, String name) { return totalByCategory(type, name) > 0; }
    private BudgetCategory requiredExpenseCategory(String category) { BudgetCategory value = expenseCategories.get(normalize(category)); if (value == null) throw new IllegalArgumentException("Категория расходов не найдена: " + category); return value; }
    private String requiredIncomeCategory(String category) { String key = normalize(category); if (!incomeCategories.contains(key)) throw new IllegalArgumentException("Категория доходов не найдена: " + category); for (String value : incomeCategories) if (value.equalsIgnoreCase(key)) return value; return key; }
    private void appendTotals(StringBuilder out, TransactionType type, Collection<String> categories) { for (String category : categories) out.append("- ").append(category).append(": ").append(format(totalByCategory(type, category))).append('\n'); }
    private String normalize(String value) { if (value == null || value.trim().isEmpty()) throw new IllegalArgumentException("Категория не может быть пустой."); return value.trim(); }
    private String format(double value) { return String.format(Locale.US, "%,.1f", value); }
}

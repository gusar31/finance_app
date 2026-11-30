package ru.finance;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Импорт и экспорт переносимого CSV-снимка кошелька без внешних библиотек. */
public final class WalletCsvCodec {
    private WalletCsvCodec() { }

    public static void exportTo(Path path, Wallet wallet) {
        List<String> rows = new ArrayList<>();
        rows.add("record,type,category,amount,counterparty,budget,createdAt");
        for (BudgetCategory category : wallet.getExpenseCategories()) rows.add(row("CATEGORY", "EXPENSE", category.getName(), "", "", category.getBudget() == null ? "" : String.valueOf(category.getBudget()), ""));
        for (String category : wallet.getIncomeCategories()) rows.add(row("CATEGORY", "INCOME", category, "", "", "", ""));
        for (Transaction transaction : wallet.getTransactions()) rows.add(row("OPERATION", transaction.getType().name(), transaction.getCategory(), String.valueOf(transaction.getAmount()), transaction.getCounterpartyLogin() == null ? "" : transaction.getCounterpartyLogin(), "", transaction.getCreatedAt().toString()));
        try { Files.write(path, rows, StandardCharsets.UTF_8); } catch (IOException e) { throw new IllegalStateException("Не удалось экспортировать CSV: " + e.getMessage(), e); }
    }

    /** Добавляет данные из CSV к текущему кошельку; существующие данные не удаляются. */
    public static void importFrom(Path path, Wallet wallet) {
        try {
            List<String> rows = Files.readAllLines(path, StandardCharsets.UTF_8);
            if (rows.isEmpty() || !rows.get(0).equals("record,type,category,amount,counterparty,budget,createdAt")) throw new IllegalArgumentException("Это не CSV-снимок финансового менеджера.");
            for (int i = 1; i < rows.size(); i++) importRow(parse(rows.get(i)), i + 1, wallet);
        } catch (IOException e) { throw new IllegalStateException("Не удалось импортировать CSV: " + e.getMessage(), e); }
    }

    private static void importRow(List<String> fields, int line, Wallet wallet) {
        if (fields.size() != 7) throw new IllegalArgumentException("Некорректный CSV в строке " + line + ".");
        TransactionType type;
        try { type = TransactionType.valueOf(fields.get(1)); } catch (IllegalArgumentException e) { throw new IllegalArgumentException("Неизвестный тип операции в строке " + line + "."); }
        if (fields.get(0).equals("CATEGORY")) {
            if (type == TransactionType.EXPENSE) { wallet.createExpenseCategory(fields.get(2)); if (!fields.get(5).isEmpty()) wallet.setBudget(fields.get(2), number(fields.get(5), line)); }
            else wallet.createIncomeCategory(fields.get(2));
        } else if (fields.get(0).equals("OPERATION")) {
            try { wallet.importOperation(type, fields.get(2), number(fields.get(3), line), fields.get(4), java.time.LocalDateTime.parse(fields.get(6))); }
            catch (java.time.format.DateTimeParseException e) { throw new IllegalArgumentException("Некорректная дата операции в CSV, строка " + line + "."); }
        }
        else throw new IllegalArgumentException("Неизвестная запись CSV в строке " + line + ".");
    }
    private static double number(String value, int line) { try { return Double.parseDouble(value); } catch (NumberFormatException e) { throw new IllegalArgumentException("Некорректная сумма в CSV, строка " + line + "."); } }
    private static String row(String... values) { StringBuilder result = new StringBuilder(); for (int i = 0; i < values.length; i++) { if (i > 0) result.append(','); result.append(quote(values[i])); } return result.toString(); }
    private static String quote(String value) { return "\"" + value.replace("\"", "\"\"") + "\""; }
    private static List<String> parse(String row) {
        List<String> result = new ArrayList<>(); StringBuilder value = new StringBuilder(); boolean quoted = false;
        for (int i = 0; i < row.length(); i++) { char ch = row.charAt(i); if (ch == '"') { if (quoted && i + 1 < row.length() && row.charAt(i + 1) == '"') { value.append(ch); i++; } else quoted = !quoted; } else if (ch == ',' && !quoted) { result.add(value.toString()); value.setLength(0); } else value.append(ch); }
        if (quoted) throw new IllegalArgumentException("Не закрыта кавычка в CSV."); result.add(value.toString()); return result;
    }
}

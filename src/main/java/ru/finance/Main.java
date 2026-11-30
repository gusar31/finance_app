package ru.finance;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

/** Точка входа и интерфейс командной строки. */
public final class Main {
    private static final String HELP =
            "Команды до входа: register <логин> <пароль>, login <логин> <пароль>, exit\n" +
            "Команды кошелька:\n" +
            "  category expense|income <название> | category rename|delete expense|income <...>\n" +
            "  budget <категория> <сумма> | budget clear <категория>\n" +
            "  expense <категория> <сумма> | income <категория> <сумма>\n" +
            "  transfer <логин_получателя> <сумма>\n" +
            "  report | history | stats <категория1,категория2> | stats-period <дата_с> <дата_по> <категории>\n" +
            "  report-file <путь> | export-csv <путь> | import-csv <путь>\n" +
            "  logout | exit\n" +
            "Название категории с пробелами заключайте в кавычки: expense \"Коммунальные услуги\" 3000\n";

    public static void main(String[] args) {
        Storage storage = new Storage(Paths.get("data"));
        AuthService auth = new AuthService(storage);
        String currentLogin = null;
        Wallet wallet = null;
        System.out.println("Личный финансовый менеджер. Введите help для справки.");
        try (Scanner scanner = new Scanner(System.in, "UTF-8")) {
            while (true) {
                System.out.print(currentLogin == null ? "guest> " : currentLogin + "> ");
                if (!scanner.hasNextLine()) break;
                try {
                    List<String> parts = split(scanner.nextLine());
                    if (parts.isEmpty()) continue;
                    String command = parts.get(0).toLowerCase(Locale.ROOT);
                    if (command.equals("help")) { System.out.print(HELP); continue; }
                    if (command.equals("exit")) {
                        if (currentLogin != null) storage.saveWallet(currentLogin, wallet);
                        System.out.println("Данные сохранены. До свидания!");
                        return;
                    }
                    if (currentLogin == null) {
                        if (command.equals("register")) { requireSize(parts, 3); auth.register(parts.get(1), parts.get(2)); System.out.println("Пользователь зарегистрирован."); }
                        else if (command.equals("login")) { requireSize(parts, 3); currentLogin = auth.login(parts.get(1), parts.get(2)); wallet = storage.loadWallet(currentLogin); System.out.println("Выполнен вход: " + currentLogin); }
                        else System.out.println("Сначала войдите: login <логин> <пароль>.");
                        continue;
                    }
                    if (command.equals("logout")) { storage.saveWallet(currentLogin, wallet); currentLogin = null; wallet = null; System.out.println("Вы вышли из аккаунта. Данные сохранены."); continue; }
                    handleWalletCommand(parts, wallet, currentLogin, storage, auth);
                } catch (IllegalArgumentException | IllegalStateException e) { System.out.println("Ошибка: " + e.getMessage()); }
            }
        }
    }

    private static void handleWalletCommand(List<String> p, Wallet wallet, String currentLogin, Storage storage, AuthService auth) {
        String command = p.get(0).toLowerCase(Locale.ROOT);
        switch (command) {
            case "category":
                category(p, wallet);
                break;
            case "budget":
                budget(p, wallet); break;
            case "expense":
                requireSize(p, 3); wallet.addExpense(p.get(1), amount(p.get(2))).forEach(System.out::println); System.out.println("Расход добавлен."); break;
            case "income":
                requireSize(p, 3); wallet.addIncome(p.get(1), amount(p.get(2))).forEach(System.out::println); System.out.println("Доход добавлен."); break;
            case "transfer":
                requireSize(p, 3);
                transfer(wallet, currentLogin, p.get(1), amount(p.get(2)), storage, auth);
                break;
            case "report": System.out.print(wallet.report()); break;
            case "history": System.out.print(wallet.history()); break;
            case "stats":
                requireSize(p, 2); System.out.print(wallet.statistics(Arrays.asList(p.get(1).split(",")))); break;
            case "stats-period":
                requireSize(p, 4); System.out.print(wallet.statistics(Arrays.asList(p.get(3).split(",")), date(p.get(1)), date(p.get(2)))); break;
            case "report-file":
                requireSize(p, 2); writeReport(p.get(1), wallet.report()); System.out.println("Отчёт записан в файл: " + p.get(1)); break;
            case "export-csv":
                requireSize(p, 2); WalletCsvCodec.exportTo(Paths.get(p.get(1)), wallet); System.out.println("CSV-снимок экспортирован: " + p.get(1)); break;
            case "import-csv":
                requireSize(p, 2); WalletCsvCodec.importFrom(Paths.get(p.get(1)), wallet); System.out.println("CSV-снимок импортирован. Данные добавлены к кошельку."); break;
            default: System.out.println("Неизвестная команда. Введите help.");
        }
    }

    private static void category(List<String> p, Wallet wallet) {
        if (p.size() == 3) {
            if (p.get(1).equalsIgnoreCase("expense")) wallet.createExpenseCategory(p.get(2));
            else if (p.get(1).equalsIgnoreCase("income")) wallet.createIncomeCategory(p.get(2));
            else throw new IllegalArgumentException("Тип категории: expense или income.");
            System.out.println("Категория создана."); return;
        }
        if (p.size() == 4 && p.get(1).equalsIgnoreCase("delete")) {
            if (p.get(2).equalsIgnoreCase("expense")) wallet.deleteExpenseCategory(p.get(3));
            else if (p.get(2).equalsIgnoreCase("income")) wallet.deleteIncomeCategory(p.get(3));
            else throw new IllegalArgumentException("Тип категории: expense или income.");
            System.out.println("Категория удалена."); return;
        }
        if (p.size() == 5 && p.get(1).equalsIgnoreCase("rename")) {
            if (p.get(2).equalsIgnoreCase("expense")) wallet.renameExpenseCategory(p.get(3), p.get(4));
            else if (p.get(2).equalsIgnoreCase("income")) wallet.renameIncomeCategory(p.get(3), p.get(4));
            else throw new IllegalArgumentException("Тип категории: expense или income.");
            System.out.println("Категория переименована."); return;
        }
        throw new IllegalArgumentException("Неверная команда category. Введите help.");
    }

    private static void budget(List<String> p, Wallet wallet) {
        if (p.size() == 3 && p.get(1).equalsIgnoreCase("clear")) { wallet.clearBudget(p.get(2)); System.out.println("Бюджет удалён."); return; }
        if (p.size() == 3) { wallet.setBudget(p.get(1), amount(p.get(2))); System.out.println("Бюджет установлен или обновлён."); return; }
        throw new IllegalArgumentException("Неверная команда budget. Введите help.");
    }

    private static void transfer(Wallet sender, String senderLogin, String recipientLogin, double value, Storage storage, AuthService auth) {
        if (senderLogin.equalsIgnoreCase(recipientLogin)) throw new IllegalArgumentException("Нельзя перевести деньги самому себе.");
        String recipient = auth.findLogin(recipientLogin);
        if (recipient == null) throw new IllegalArgumentException("Получатель не найден: " + recipientLogin);
        Wallet recipientWallet = storage.loadWallet(recipient);
        sender.recordTransferOut(recipient, value).forEach(System.out::println);
        recipientWallet.recordTransferIn(senderLogin, value);
        // Перевод затрагивает два кошелька: сохраняем оба сразу, не дожидаясь выхода.
        storage.saveWallet(senderLogin, sender);
        storage.saveWallet(recipient, recipientWallet);
        System.out.println("Перевод " + value + " отправлен пользователю " + recipient + ".");
    }

    private static double amount(String value) { try { return Double.parseDouble(value.replace(',', '.')); } catch (NumberFormatException e) { throw new IllegalArgumentException("Некорректная сумма: " + value); } }
    private static LocalDate date(String value) { try { return LocalDate.parse(value); } catch (DateTimeParseException e) { throw new IllegalArgumentException("Некорректная дата «" + value + "». Формат: ГГГГ-ММ-ДД."); } }
    private static void writeReport(String name, String report) { try { Files.write(Paths.get(name), report.getBytes(StandardCharsets.UTF_8)); } catch (IOException e) { throw new IllegalStateException("Не удалось записать отчёт: " + e.getMessage()); } }
    private static void requireSize(List<String> parts, int size) { if (parts.size() != size) throw new IllegalArgumentException("Неверное число аргументов. Введите help."); }
    private static List<String> split(String input) {
        List<String> result = new ArrayList<>(); boolean quote = false; StringBuilder word = new StringBuilder();
        for (char c : input.trim().toCharArray()) { if (c == '"') { quote = !quote; } else if (Character.isWhitespace(c) && !quote) { if (word.length() > 0) { result.add(word.toString()); word.setLength(0); } } else word.append(c); }
        if (quote) throw new IllegalArgumentException("Не закрыта кавычка."); if (word.length() > 0) result.add(word.toString()); return result;
    }
}

package ru.finance;

import org.junit.Test;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import static org.junit.Assert.*;

public class WalletTest {
    private Wallet wallet() { Wallet w = new Wallet(); w.createExpenseCategory("Еда"); w.createIncomeCategory("Зарплата"); return w; }

    @Test public void addsExpense() { Wallet w = wallet(); w.addExpense("Еда", 300); assertEquals(300, w.total(TransactionType.EXPENSE), 0.001); }
    @Test public void addsIncome() { Wallet w = wallet(); w.addIncome("Зарплата", 20000); assertEquals(20000, w.total(TransactionType.INCOME), 0.001); }
    @Test public void calculatesBalance() { Wallet w = wallet(); w.addIncome("Зарплата", 500); w.addExpense("Еда", 120); assertEquals(380, w.balance(), 0.001); }
    @Test public void calculatesCategoryTotal() { Wallet w = wallet(); w.addExpense("Еда", 100); w.addExpense("Еда", 200); assertEquals(300, w.totalByCategory(TransactionType.EXPENSE, "еда"), 0.001); }
    @Test public void storesBudget() { Wallet w = wallet(); w.setBudget("Еда", 1000); assertEquals(Double.valueOf(1000), w.getExpenseCategories().iterator().next().getBudget()); }
    @Test public void warnsAboutExceededBudget() { Wallet w = wallet(); w.setBudget("Еда", 100); assertTrue(w.addExpense("Еда", 101).get(0).contains("превышен бюджет")); }
    @Test public void warnsWhenExpensesExceedIncome() { Wallet w = wallet(); assertTrue(w.addExpense("Еда", 1).get(0).contains("расходы превысили доходы")); }
    @Test(expected = IllegalArgumentException.class) public void rejectsUnknownExpenseCategory() { wallet().addExpense("Нет", 1); }
    @Test(expected = IllegalArgumentException.class) public void rejectsUnknownIncomeCategory() { wallet().addIncome("Нет", 1); }
    @Test(expected = IllegalArgumentException.class) public void rejectsNegativeAmount() { wallet().addExpense("Еда", -1); }
    @Test public void renamesExpenseCategoryAndOperations() { Wallet w = wallet(); w.addExpense("Еда", 42); w.renameExpenseCategory("Еда", "Продукты"); assertEquals(42, w.totalByCategory(TransactionType.EXPENSE, "Продукты"), 0.001); }
    @Test public void renamesIncomeCategoryAndOperations() { Wallet w = wallet(); w.addIncome("Зарплата", 42); w.renameIncomeCategory("Зарплата", "Оклад"); assertEquals(42, w.totalByCategory(TransactionType.INCOME, "Оклад"), 0.001); }
    @Test(expected = IllegalArgumentException.class) public void preventsDeletingCategoryWithOperations() { Wallet w = wallet(); w.addExpense("Еда", 1); w.deleteExpenseCategory("Еда"); }
    @Test public void deletesEmptyCategory() { Wallet w = wallet(); w.deleteExpenseCategory("Еда"); assertFalse(w.hasCategory("Еда")); }
    @Test public void clearsBudget() { Wallet w = wallet(); w.setBudget("Еда", 1); w.clearBudget("Еда"); assertNull(w.getExpenseCategories().iterator().next().getBudget()); }
    @Test public void recordsTransferOnBothWallets() { Wallet a = wallet(); Wallet b = new Wallet(); a.recordTransferOut("bob", 50); b.recordTransferIn("alice", 50); assertEquals(50, a.total(TransactionType.EXPENSE), 0.001); assertEquals(50, b.total(TransactionType.INCOME), 0.001); assertEquals("bob", a.getTransactions().get(0).getCounterpartyLogin()); }
    @Test public void selectedStatisticsReportsMissingCategory() { assertTrue(wallet().statistics(Arrays.asList("Еда", "Нет")).contains("Категория не найдена: Нет")); }
    @Test public void periodStatisticsUsesCurrentTransactionDate() { Wallet w = wallet(); w.addExpense("Еда", 25); assertEquals(25, w.totalByPeriod(TransactionType.EXPENSE, LocalDate.now(), LocalDate.now()), 0.001); }
    @Test(expected = IllegalArgumentException.class) public void rejectsReversedPeriod() { wallet().totalByPeriod(TransactionType.INCOME, LocalDate.now(), LocalDate.now().minusDays(1)); }
    @Test public void csvRoundTripPreservesTotalsAndBudget() throws Exception { Wallet source = wallet(); source.setBudget("Еда", 500); source.addExpense("Еда", 100); source.addIncome("Зарплата", 700); Path file = Files.createTempFile("wallet", ".csv"); WalletCsvCodec.exportTo(file, source); Wallet restored = new Wallet(); WalletCsvCodec.importFrom(file, restored); assertEquals(100, restored.total(TransactionType.EXPENSE), 0.001); assertEquals(700, restored.total(TransactionType.INCOME), 0.001); }
}

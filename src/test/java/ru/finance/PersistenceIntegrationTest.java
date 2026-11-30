package ru.finance;

import org.junit.Test;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.Assert.*;

/** Интеграционные проверки сериализации и авторизации через реальную файловую систему. */
public class PersistenceIntegrationTest {
    @Test public void savesAndLoadsWallet() throws Exception {
        Path directory = Files.createTempDirectory("finance-storage");
        Storage storage = new Storage(directory);
        Wallet wallet = new Wallet(); wallet.createIncomeCategory("Зарплата"); wallet.addIncome("Зарплата", 100);
        storage.saveWallet("alice", wallet);
        assertEquals(100, storage.loadWallet("alice").total(TransactionType.INCOME), 0.001);
    }

    @Test public void registersAndAuthenticatesAfterServiceRestart() throws Exception {
        Storage storage = new Storage(Files.createTempDirectory("finance-auth"));
        AuthService first = new AuthService(storage); first.register("alice", "pass1234");
        AuthService restarted = new AuthService(storage);
        assertEquals("alice", restarted.login("ALICE", "pass1234"));
    }
}

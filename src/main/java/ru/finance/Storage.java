package ru.finance;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Файловый слой: в оперативной памяти работает Wallet, файл нужен между запусками. */
public final class Storage implements WalletRepository {
    private final Path directory;

    public Storage(Path directory) { this.directory = directory; }

    public Map<String, User> loadUsers() { return read(directory.resolve("users.db"), new HashMap<>()); }
    public void saveUsers(Map<String, User> users) { write(directory.resolve("users.db"), users); }
    @Override public Wallet loadWallet(String login) { return read(directory.resolve(walletFile(login)), new Wallet()); }
    @Override public void saveWallet(String login, Wallet wallet) { write(directory.resolve(walletFile(login)), wallet); }

    private String walletFile(String login) { return "wallet-" + login.replaceAll("[^a-zA-Z0-9_-]", "_") + ".db"; }

    @SuppressWarnings("unchecked")
    private <T> T read(Path path, T fallback) {
        if (!Files.exists(path)) return fallback;
        try (ObjectInputStream input = new ObjectInputStream(Files.newInputStream(path))) { return (T) input.readObject(); }
        catch (IOException | ClassNotFoundException | ClassCastException e) { throw new IllegalStateException("Не удалось загрузить " + path.getFileName() + ": " + e.getMessage(), e); }
    }

    private void write(Path path, Object value) {
        try {
            Files.createDirectories(directory);
            try (ObjectOutputStream output = new ObjectOutputStream(Files.newOutputStream(path))) { output.writeObject(value); }
        } catch (IOException e) { throw new IllegalStateException("Не удалось сохранить " + path.getFileName() + ": " + e.getMessage(), e); }
    }
}

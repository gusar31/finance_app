package ru.finance;

/** Порт хранения кошельков: доменная логика не зависит от формата файла. */
public interface WalletRepository {
    Wallet loadWallet(String login);
    void saveWallet(String login, Wallet wallet);
}

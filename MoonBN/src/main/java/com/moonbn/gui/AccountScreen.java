package com.moonbn.gui;

import com.moonbn.account.AccountManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;

import java.util.ArrayList;
import java.util.List;

/** Окно аккаунтов: список, добавление, переименование, удаление и переключение без перезапуска. */
public class AccountScreen extends PageScreen {
    public AccountScreen(Screen parent) {
        super(parent, "Аккаунты");
    }

    @Override protected String heading() { return "Аккаунты"; }

    @Override protected String hint() { return "ник (для добавить и переименовать)"; }

    /** Индекс 0 это аккаунт из лаунчера, дальше сохранённые. */
    @Override
    protected List<Item> items() {
        List<Item> items = new ArrayList<>();
        String cur = AccountManager.currentName();
        items.add(new Item(AccountManager.originalName() + "  (лаунчер)",
                AccountManager.isOriginalActive() ? "Сейчас используется" : "Основной аккаунт",
                AccountManager.isOriginalActive() ? 0xFF55FF77 : 0));
        for (AccountManager.Account a : AccountManager.ACCOUNTS) {
            boolean active = !AccountManager.isOriginalActive() && a.name.equals(cur);
            items.add(new Item(a.name, active ? "Сейчас используется" : "Оффлайн-аккаунт", active ? 0xFF55FF77 : 0));
        }
        return items;
    }

    @Override
    protected List<String> info() {
        List<String> info = new ArrayList<>();
        info.add("Текущий ник: " + AccountManager.currentName());
        info.add("Оффлайн-аккаунт меняет ник и UUID. Работает на серверах без проверки лицензии (свой сервер, оффлайн-режим).");
        info.add("На лицензионных серверах (с проверкой Mojang/Microsoft) оффлайн-ник не пустит. Вернись кнопкой «Основной».");
        info.add("Вход через Microsoft делается в лаунчере: Moon BN не хранит пароли и токены.");
        info.add("Скин берётся игрой по нику и может не отображаться у оффлайн-аккаунтов.");
        return info;
    }

    @Override
    protected List<Btn> buttons() {
        List<Btn> b = new ArrayList<>();
        b.add(new Btn("Выбрать", () -> {
            if (selected < 0) { fail("Выбери аккаунт в списке"); return; }
            String error = selected == 0 ? AccountManager.restoreOriginal()
                    : AccountManager.switchTo(AccountManager.ACCOUNTS.get(selected - 1).name);
            if (error == null) ok("Теперь: " + AccountManager.currentName()); else fail(error);
        }));
        b.add(new Btn("Основной", () -> {
            String error = AccountManager.restoreOriginal();
            if (error == null) ok("Вернул аккаунт лаунчера: " + AccountManager.currentName()); else fail(error);
        }));
        b.add(new Btn("Добавить", () -> {
            String error = AccountManager.add(text());
            if (error == null) { ok("Добавлен: " + text()); input = ""; } else fail(error);
        }));
        b.add(new Btn("Переименовать", () -> {
            if (selected < 1) { fail("Выбери сохранённый аккаунт"); return; }
            String error = AccountManager.rename(selected - 1, text());
            if (error == null) { ok("Переименован"); input = ""; } else fail(error);
        }));
        b.add(new Btn("Удалить", () -> {
            if (selected < 1) { fail("Выбери сохранённый аккаунт"); return; }
            AccountManager.remove(selected - 1);
            selected = -1;
            ok("Удалён");
        }, true));
        b.add(new Btn("Назад", this::back));
        return b;
    }
}

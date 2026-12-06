package com.moonbn.account;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Менеджер аккаунтов. Хранит только ники оффлайн-аккаунтов (никаких паролей и токенов) и переключает ник текущей сессии
 * без перезапуска игры. Аккаунт из лаунчера запоминается и возвращается кнопкой «Основной».
 * Оффлайн-аккаунт работает только на серверах без проверки лицензии (свой сервер, оффлайн-режим).
 */
public final class AccountManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final class Account {
        public String name = "";
        public String note = "";
    }

    public static final List<Account> ACCOUNTS = new ArrayList<>();
    private static Object original;
    private static String originalName = "";
    private static String activeName = "";

    private AccountManager() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("moon_bn_accounts.json");
    }

    public static void load() {
        remember();
        Path path = file();
        if (!Files.exists(path)) return;
        try {
            List<Account> list = GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8), new TypeToken<List<Account>>() {}.getType());
            ACCOUNTS.clear();
            if (list != null) ACCOUNTS.addAll(list);
        } catch (Exception e) {
            System.err.println("[moon_bn] Не удалось прочитать аккаунты: " + e);
        }
    }

    public static void save() {
        try {
            Files.writeString(file(), GSON.toJson(ACCOUNTS), StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.err.println("[moon_bn] Не удалось сохранить аккаунты: " + e);
        }
    }

    /** Запоминает сессию из лаунчера (один раз), чтобы можно было вернуться. */
    public static void remember() {
        if (original != null) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null) return;
        original = mc.getSession();
        originalName = mc.getSession().getUsername();
        activeName = originalName;
    }

    public static String currentName() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc == null ? "" : mc.getSession().getUsername();
    }

    public static String originalName() {
        remember();
        return originalName;
    }

    public static boolean isOriginalActive() {
        remember();
        return original != null && MinecraftClient.getInstance().getSession() == original;
    }

    public static String validate(String name) {
        if (name == null || name.isBlank()) return "Введи ник";
        if (!name.matches("[A-Za-z0-9_]{3,16}")) return "Ник: 3-16 символов, латиница, цифры и _";
        return null;
    }

    public static String add(String name) {
        String error = validate(name);
        if (error != null) return error;
        for (Account a : ACCOUNTS) if (a.name.equalsIgnoreCase(name)) return "Такой аккаунт уже есть";
        Account a = new Account();
        a.name = name;
        ACCOUNTS.add(a);
        save();
        return null;
    }

    public static String rename(int index, String newName) {
        String error = validate(newName);
        if (error != null) return error;
        if (index < 0 || index >= ACCOUNTS.size()) return "Выбери аккаунт";
        for (Account a : ACCOUNTS) if (a.name.equalsIgnoreCase(newName)) return "Такой аккаунт уже есть";
        ACCOUNTS.get(index).name = newName;
        save();
        return null;
    }

    public static void remove(int index) {
        if (index >= 0 && index < ACCOUNTS.size()) {
            ACCOUNTS.remove(index);
            save();
        }
    }

    public static UUID offlineUuid(String name) {
        return UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
    }

    /** Возвращает сессию из лаунчера. Null при успехе, иначе текст ошибки. */
    public static String restoreOriginal() {
        remember();
        if (original == null) return "Сессия лаунчера не найдена";
        return setSession(original);
    }

    /** Переключает на оффлайн-аккаунт. Null при успехе, иначе текст ошибки. */
    public static String switchTo(String name) {
        String error = validate(name);
        if (error != null) return error;
        remember();
        try {
            Object template = MinecraftClient.getInstance().getSession();
            Object session = build(template.getClass(), name);
            return setSession(session);
        } catch (Throwable t) {
            return "Не удалось создать сессию: " + t;
        }
    }

    /** Создаёт сессию через конструктор, подбирая значения по типам параметров (имена классов в разных версиях разные). */
    private static Object build(Class<?> type, String name) throws Exception {
        Constructor<?> best = null;
        for (Constructor<?> c : type.getDeclaredConstructors()) {
            if (best == null || c.getParameterCount() > best.getParameterCount()) best = c;
        }
        if (best == null) throw new IllegalStateException("нет конструктора");
        best.setAccessible(true);
        Parameter[] params = best.getParameters();
        Object[] args = new Object[params.length];
        int strings = 0;
        for (int i = 0; i < params.length; i++) {
            Class<?> t = params[i].getType();
            if (t == String.class) {
                args[i] = strings++ == 0 ? name : "0";
            } else if (t == UUID.class) {
                args[i] = offlineUuid(name);
            } else if (t == Optional.class) {
                args[i] = Optional.empty();
            } else if (t.isEnum()) {
                Object[] constants = t.getEnumConstants();
                Object pick = constants[0];
                for (Object k : constants) {
                    String n = k.toString().toUpperCase();
                    if (n.equals("LEGACY") || n.equals("MOJANG")) { pick = k; break; }
                }
                args[i] = pick;
            } else {
                args[i] = null;
            }
        }
        return best.newInstance(args);
    }

    private static String setSession(Object session) {
        try {
            MinecraftClient mc = MinecraftClient.getInstance();
            Class<?> sessionType = mc.getSession().getClass();
            Field target = null;
            for (Class<?> c = MinecraftClient.class; c != null && target == null; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    if (f.getType() == sessionType && !Modifier.isStatic(f.getModifiers())) {
                        target = f;
                        break;
                    }
                }
            }
            if (target == null) return "Поле сессии не найдено в этой версии игры";
            target.setAccessible(true);
            target.set(mc, session);
            activeName = mc.getSession().getUsername();
            return null;
        } catch (Throwable t) {
            return "Не удалось сменить аккаунт: " + t;
        }
    }
}

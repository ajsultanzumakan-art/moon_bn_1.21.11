package com.moonbn.friends;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Список друзей (без учёта регистра). Хранится в config/moon_bn.json. */
public final class FriendManager {
    private static final Map<String, String> FRIENDS = new LinkedHashMap<>();

    private FriendManager() {}

    public static List<String> all() {
        return new ArrayList<>(FRIENDS.values());
    }

    public static boolean isFriend(String name) {
        return name != null && FRIENDS.containsKey(name.toLowerCase(Locale.ROOT));
    }

    public static void add(String name) {
        FRIENDS.put(name.toLowerCase(Locale.ROOT), name);
    }

    public static void remove(String name) {
        FRIENDS.remove(name.toLowerCase(Locale.ROOT));
    }

    /** Добавляет или убирает игрока. Возвращает true, если теперь он друг. */
    public static boolean toggle(String name) {
        if (isFriend(name)) {
            remove(name);
            return false;
        }
        add(name);
        return true;
    }

    public static void clear() {
        FRIENDS.clear();
    }
}

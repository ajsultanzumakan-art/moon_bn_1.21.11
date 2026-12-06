package com.moonbn;

import com.moonbn.config.Config;
import com.moonbn.config.ConfigManager;
import com.moonbn.hw.Hw;
import com.moonbn.hw.HwData;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.module.impl.EventTimer;
import com.moonbn.module.impl.HwAutoBuy;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Команды ХВ Хелпера: .покупка, .событие, .хв. */
final class HwCommands {
    private HwCommands() {}

    private static final Pattern CLOCK = Pattern.compile("^(\\d{1,2}):(\\d{2})$");
    private static final Pattern PART = Pattern.compile("(\\d+)([чhмmсs]?)");

    // ---------- .покупка ----------

    static void buy(String[] parts) {
        if (parts.length < 2) {
            Hw.alert("Автопокупка. Команды:", Formatting.AQUA, false);
            for (String line : new String[]{
                    ".покупка добавить Название макс 5000 кол 1 (макс 0 = без лимита цены)",
                    ".покупка список, .покупка удалить N, .покупка вкл N, .покупка выкл N",
                    ".покупка макс N 5000, .покупка кол N 3",
                    ".покупка команда ah (команда, которая открывает аукцион)",
                    ".покупка старт, .покупка стоп",
                    ".покупка скан (показать в чате, что мод видит в меню аукциона)",
                    "Быстро: .buy ah кирка stinger макс 5000 (задаёт команду, добавляет предмет и запускает)"}) {
                Hw.alert(line, Formatting.GRAY, false);
            }
            return;
        }

        String sub = parts[1].toLowerCase(Locale.ROOT);
        List<String> rest = new ArrayList<>(Arrays.asList(parts).subList(2, parts.length));
        switch (sub) {
            case "старт", "start", "запуск" -> HwAutoBuy.start();
            case "стоп", "stop" -> HwAutoBuy.stop(null);
            case "скан", "scan" -> HwAutoBuy.scan();
            case "список", "list" -> {
                if (HwData.BUY.isEmpty()) Hw.alert("Список пуст", Formatting.GRAY, false);
                Hw.alert("Команда аукциона: /" + HwData.buyCommand, Formatting.GRAY, false);
                for (int i = 0; i < HwData.BUY.size(); i++) {
                    HwData.BuyItem item = HwData.BUY.get(i);
                    Hw.alert((i + 1) + ". " + item.name + ", цена " + (item.maxPrice > 0 ? "до " + item.maxPrice : "без лимита")
                            + ", осталось " + item.count + (item.enabled ? "" : " (выключено)"), Formatting.GRAY, false);
                }
            }
            case "добавить", "add" -> {
                String error = HwAutoBuy.addFromTokens(rest);
                if (error != null) Hw.alert(error, Formatting.RED, false);
                else Hw.alert("Добавлено: " + HwData.BUY.get(HwData.BUY.size() - 1).name, Formatting.GREEN, false);
            }
            case "удалить", "del", "remove" -> {
                int index = index(rest, HwData.BUY.size());
                if (index < 0) return;
                Hw.alert("Удалено: " + HwData.BUY.remove(index).name, Formatting.YELLOW, false);
                HwData.save();
            }
            case "вкл", "on", "выкл", "off" -> {
                int index = index(rest, HwData.BUY.size());
                if (index < 0) return;
                boolean on = sub.equals("вкл") || sub.equals("on");
                HwData.BUY.get(index).enabled = on;
                HwData.save();
                Hw.alert((on ? "Включено: " : "Выключено: ") + HwData.BUY.get(index).name, Formatting.YELLOW, false);
            }
            case "макс", "max", "кол", "count" -> {
                int index = index(rest, HwData.BUY.size());
                if (index < 0) return;
                if (rest.size() < 2) {
                    Hw.alert("Не хватает числа: .покупка " + sub + " N значение", Formatting.RED, false);
                    return;
                }
                long value = HwAutoBuy.parseNumber(rest.get(1));
                if (value < 0) {
                    Hw.alert("Не понял число: " + rest.get(1), Formatting.RED, false);
                    return;
                }
                HwData.BuyItem item = HwData.BUY.get(index);
                if (sub.equals("макс") || sub.equals("max")) item.maxPrice = value;
                else item.count = (int) Math.min(value, 100000);
                HwData.save();
                Hw.alert("Готово: " + item.name, Formatting.GREEN, false);
            }
            case "команда", "command" -> {
                if (rest.isEmpty()) {
                    Hw.alert("Сейчас: /" + HwData.buyCommand + ". Задать: .покупка команда ah", Formatting.AQUA, false);
                    return;
                }
                HwData.buyCommand = rest.get(0).replaceFirst("^/", "");
                HwData.save();
                Hw.alert("Команда аукциона: /" + HwData.buyCommand, Formatting.GREEN, false);
            }
            default -> {
                // Быстрая запись: .buy ah кирка stinger макс 5000
                HwData.buyCommand = parts[1].replaceFirst("^/", "");
                String error = HwAutoBuy.addFromTokens(rest);
                if (error != null) {
                    Hw.alert(error, Formatting.RED, false);
                    return;
                }
                HwData.save();
                HwAutoBuy.start();
            }
        }
    }

    private static int index(List<String> rest, int size) {
        if (rest.isEmpty()) {
            Hw.alert("Укажи номер из списка (.покупка список)", Formatting.RED, false);
            return -1;
        }
        try {
            int n = Integer.parseInt(rest.get(0));
            if (n < 1 || n > size) throw new NumberFormatException();
            return n - 1;
        } catch (NumberFormatException e) {
            Hw.alert("Нет такого номера: " + rest.get(0), Formatting.RED, false);
            return -1;
        }
    }

    // ---------- .событие ----------

    static void event(String[] parts) {
        if (parts.length < 2) {
            Hw.alert("Таймер событий. Команды:", Formatting.AQUA, false);
            for (String line : new String[]{
                    ".событие добавить Название 15м (через 15 минут; можно 1ч30м, 90с, число без буквы = минуты)",
                    ".событие добавить Название 18:30 (каждый день в 18:30 по времени твоего устройства)",
                    ".событие список, .событие удалить N, .событие очистить"}) {
                Hw.alert(line, Formatting.GRAY, false);
            }
            return;
        }

        String sub = parts[1].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "добавить", "add" -> {
                if (parts.length < 4) {
                    Hw.alert("Пример: .событие добавить Аирдроп 15м", Formatting.RED, false);
                    return;
                }
                String time = parts[parts.length - 1];
                String name = String.join(" ", Arrays.copyOfRange(parts, 2, parts.length - 1));
                Matcher clock = CLOCK.matcher(time);
                if (clock.matches()) {
                    int h = Integer.parseInt(clock.group(1));
                    int m = Integer.parseInt(clock.group(2));
                    if (h > 23 || m > 59) {
                        Hw.alert("Время вида ЧЧ:ММ, например 18:30", Formatting.RED, false);
                        return;
                    }
                    EventTimer.add(name, EventTimer.nextClock(h, m), true, h, m);
                    Hw.alert("Событие «" + name + "» каждый день в " + time, Formatting.GREEN, false);
                    return;
                }
                long ms = duration(time);
                if (ms <= 0) {
                    Hw.alert("Не понял время «" + time + "». Примеры: 15м, 1ч30м, 90с, 18:30", Formatting.RED, false);
                    return;
                }
                EventTimer.add(name, System.currentTimeMillis() + ms, false, 0, 0);
                Hw.alert("Событие «" + name + "» через " + Hw.clock(ms / 1000), Formatting.GREEN, false);
            }
            case "список", "list" -> {
                if (HwData.EVENTS.isEmpty()) Hw.alert("Событий нет", Formatting.GRAY, false);
                long now = System.currentTimeMillis();
                for (int i = 0; i < HwData.EVENTS.size(); i++) {
                    HwData.EventItem e = HwData.EVENTS.get(i);
                    long left = (e.at - now) / 1000;
                    Hw.alert((i + 1) + ". " + e.name + ": " + (left > 0 ? "через " + Hw.clock(left) : "началось")
                            + (e.daily ? " (каждый день)" : ""), Formatting.GRAY, false);
                }
            }
            case "удалить", "del", "remove" -> {
                int index = index(new ArrayList<>(Arrays.asList(parts).subList(2, parts.length)), HwData.EVENTS.size());
                if (index < 0) return;
                Hw.alert("Удалено: " + HwData.EVENTS.remove(index).name, Formatting.YELLOW, false);
                HwData.save();
            }
            case "очистить", "clear" -> {
                HwData.EVENTS.clear();
                HwData.save();
                Hw.alert("Все события удалены", Formatting.YELLOW, false);
            }
            default -> Hw.alert("Неизвестная команда. Напиши .событие, чтобы увидеть список", Formatting.RED, false);
        }
    }

    /** 1ч30м, 15м, 90с, 5 (минуты). Возвращает миллисекунды или -1. */
    private static long duration(String text) {
        Matcher m = PART.matcher(text.toLowerCase(Locale.ROOT));
        long total = 0;
        int end = 0;
        while (m.find()) {
            if (m.start() != end) return -1;
            end = m.end();
            long n = Long.parseLong(m.group(1));
            String unit = m.group(2);
            if (unit.equals("ч") || unit.equals("h")) total += n * 3_600_000L;
            else if (unit.equals("с") || unit.equals("s")) total += n * 1_000L;
            else total += n * 60_000L;
        }
        return end == text.length() ? total : -1;
    }

    // ---------- .хв ----------

    static void hw(String[] parts) {
        if (parts.length >= 2 && (parts[1].equalsIgnoreCase("сброс") || parts[1].equalsIgnoreCase("reset"))) {
            Hw.resetSettings();
            com.moonbn.config.Config.save();
            Hw.alert("Настройки ХВ Хелпера сброшены", Formatting.GREEN, false);
            return;
        }
        Hw.alert("ХВ Хелпер: .покупка, .событие, .хв сброс. Функции в меню, вкладка «ХВ Хелпер».", Formatting.AQUA, false);
    }

    // ---------- .скин ----------

    static void skin(String[] parts) {
        Feature changer = FeatureManager.get("skinchanger");
        String sub = parts.length >= 2 ? parts[1] : "";
        if (sub.isEmpty()) {
            Hw.alert("Скин: .скин Ник, .скин друзья Ник, .скин сброс. Сейчас: мне «" + (HwData.skinName.isEmpty() ? "-" : HwData.skinName)
                    + "», друзьям «" + (HwData.friendSkin.isEmpty() ? "-" : HwData.friendSkin) + "»", Formatting.AQUA, false);
            return;
        }
        String lower = sub.toLowerCase(Locale.ROOT);
        if (lower.equals("сброс") || lower.equals("reset")) {
            HwData.skinName = "";
            HwData.friendSkin = "";
            HwData.save();
            Hw.alert("Скины возвращены", Formatting.YELLOW, false);
            return;
        }
        if (lower.equals("друзья") || lower.equals("friends")) {
            if (parts.length < 3) { Hw.alert("Пример: .скин друзья Ник", Formatting.RED, false); return; }
            HwData.friendSkin = parts[2];
            HwData.save();
            if (changer != null && !changer.isEnabled()) changer.setEnabled(true);
            Config.save();
            Hw.alert("Друзья будут выглядеть как «" + parts[2] + "». Игрок должен быть в списке игроков (таб).", Formatting.GREEN, false);
            return;
        }
        HwData.skinName = sub;
        HwData.save();
        if (changer != null && !changer.isEnabled()) changer.setEnabled(true);
        Config.save();
        Hw.alert("Твой скин: «" + sub + "». Игрок должен быть в списке игроков (таб).", Formatting.GREEN, false);
    }

    // ---------- .звук ----------

    static void sound(String[] parts) {
        String sub = parts.length >= 2 ? parts[1].toLowerCase(Locale.ROOT) : "";
        if (sub.isEmpty() || sub.equals("список") || sub.equals("list")) {
            StringBuilder sb = new StringBuilder("Звуки удара (прослушать: .звук НОМЕР, выбрать в настройках «Звук удара»): ");
            for (int i = 0; i < com.moonbn.module.impl.HitSound.SOUNDS.length; i++) {
                if (i > 0) sb.append(", ");
                sb.append(i + 1).append(" ").append(com.moonbn.module.impl.HitSound.SOUNDS[i][0]);
            }
            Hw.alert(sb.toString(), Formatting.AQUA, false);
            return;
        }
        try {
            int n = Integer.parseInt(sub);
            if (!com.moonbn.module.impl.HitSound.preview(n, 1.0f, 0.8f)) {
                Hw.alert("Такого звука нет. Список: .звук список", Formatting.RED, false);
            }
        } catch (NumberFormatException e) {
            Hw.alert("Пример: .звук 7 или .звук список", Formatting.RED, false);
        }
    }

    // ---------- .оптимизация ----------

    static void fps(String[] parts) {
        Feature boost = FeatureManager.get("fpsboost");
        if (boost == null) return;
        String sub = parts.length >= 2 ? parts[1].toLowerCase(Locale.ROOT) : "";
        int profile = switch (sub) {
            case "макс", "max", "максимум" -> 1;
            case "баланс", "balance" -> 2;
            case "качество", "quality" -> 3;
            case "телефон", "phone" -> 4;
            default -> 0;
        };
        if (profile > 0) {
            for (var setting : boost.getSettings()) {
                if (setting.getId().equals("profile") && setting instanceof com.moonbn.module.setting.NumberSetting n) n.set(profile);
            }
            boost.setEnabled(true);
            Config.save();
            Hw.alert("Оптимизация включена, профиль: " + new String[]{"", "Максимальный FPS", "Баланс", "Качество", "Телефон"}[profile], Formatting.GREEN, false);
        } else if (sub.equals("вернуть") || sub.equals("выкл") || sub.equals("off")) {
            boost.setEnabled(false);
            Config.save();
            Hw.alert("Прежние настройки графики возвращены", Formatting.YELLOW, false);
        } else {
            Hw.alert("Оптимизация: .оптимизация макс, баланс, качество, телефон или вернуть", Formatting.AQUA, false);
        }
    }

    // ---------- .конфиги ----------

    static void configs(String[] parts) {
        String sub = parts.length >= 2 ? parts[1].toLowerCase(Locale.ROOT) : "";
        try {
            switch (sub) {
                case "список", "list" -> {
                    List<String> names = ConfigManager.list();
                    Hw.alert(names.isEmpty() ? "Сохранённых конфигураций нет" : "Конфигурации: " + String.join(", ", names), Formatting.GRAY, false);
                }
                case "сохранить", "save" -> {
                    if (parts.length < 3) { Hw.alert("Пример: .конфиги сохранить мой [все|худ|хв]", Formatting.RED, false); return; }
                    String scope = ConfigManager.normalizeScope(parts.length >= 4 ? parts[3] : null);
                    ConfigManager.save(parts[2], scope);
                    Hw.alert("Сохранено: " + ConfigManager.clean(parts[2]) + " (часть: " + scope + ")", Formatting.GREEN, false);
                }
                case "загрузить", "load" -> {
                    if (parts.length < 3 || !ConfigManager.exists(parts[2])) { Hw.alert("Нет такой конфигурации. Список: .конфиги список", Formatting.RED, false); return; }
                    ConfigManager.load(parts[2]);
                    Hw.alert("Загружено: " + ConfigManager.clean(parts[2]), Formatting.GREEN, false);
                }
                case "удалить", "delete" -> {
                    boolean ok = parts.length >= 3 && ConfigManager.delete(parts[2]);
                    Hw.alert(ok ? "Удалено" : "Нет такой конфигурации", ok ? Formatting.YELLOW : Formatting.RED, false);
                }
                case "переименовать", "rename" -> {
                    boolean ok = parts.length >= 4 && ConfigManager.rename(parts[2], parts[3]);
                    Hw.alert(ok ? "Переименовано" : "Не вышло: нет исходной конфигурации или имя занято", ok ? Formatting.GREEN : Formatting.RED, false);
                }
                case "экспорт", "export" -> {
                    if (parts.length < 3 || !ConfigManager.exists(parts[2])) { Hw.alert("Нет такой конфигурации", Formatting.RED, false); return; }
                    MinecraftClient.getInstance().keyboard.setClipboard(ConfigManager.json(parts[2]));
                    Hw.alert("Конфигурация скопирована в буфер обмена", Formatting.GREEN, false);
                }
                case "импорт", "import" -> {
                    if (parts.length < 3) { Hw.alert("Пример: .конфиги импорт имя (текст конфигурации должен быть в буфере обмена)", Formatting.RED, false); return; }
                    ConfigManager.importText(parts[2], MinecraftClient.getInstance().keyboard.getClipboard());
                    Hw.alert("Импортировано как «" + ConfigManager.clean(parts[2]) + "». Загрузить: .конфиги загрузить " + ConfigManager.clean(parts[2]), Formatting.GREEN, false);
                }
                default -> {
                    Hw.alert("Конфигурации: .конфиги список, сохранить имя [все|худ|хв], загрузить имя, удалить имя,", Formatting.AQUA, false);
                    Hw.alert("переименовать старое новое, экспорт имя, импорт имя (из буфера обмена)", Formatting.AQUA, false);
                }
            }
        } catch (Exception e) {
            Hw.alert("Ошибка: " + e.getMessage(), Formatting.RED, false);
        }
    }

    // ---------- .стафф и .чат ----------

    private static void editList(List<String> list, String[] parts, int from, String title, String example) {
        String sub = parts.length > from ? parts[from].toLowerCase(Locale.ROOT) : "";
        String value = parts.length > from + 1 ? String.join(" ", Arrays.copyOfRange(parts, from + 1, parts.length)) : "";
        switch (sub) {
            case "добавить", "add" -> {
                if (value.isEmpty()) { Hw.alert("Пример: " + example, Formatting.RED, false); return; }
                if (!list.contains(value)) list.add(value);
                HwData.save();
                Hw.alert(title + ": добавлено «" + value + "»", Formatting.GREEN, false);
            }
            case "удалить", "del", "remove" -> {
                boolean ok = list.remove(value);
                HwData.save();
                Hw.alert(ok ? title + ": удалено «" + value + "»" : "Такого нет в списке", ok ? Formatting.YELLOW : Formatting.RED, false);
            }
            case "список", "list" -> Hw.alert(list.isEmpty() ? title + ": список пуст" : title + ": " + String.join(", ", list), Formatting.GRAY, false);
            case "очистить", "clear" -> {
                list.clear();
                HwData.save();
                Hw.alert(title + ": список очищен", Formatting.YELLOW, false);
            }
            default -> Hw.alert(title + ": добавить, удалить, список, очистить. Пример: " + example, Formatting.AQUA, false);
        }
    }

    static void staff(String[] parts) {
        editList(HwData.STAFF, parts, 1, "Стафф", ".стафф добавить админ");
    }

    static void chat(String[] parts) {
        if (parts.length >= 2 && (parts[1].equalsIgnoreCase("фильтр") || parts[1].equalsIgnoreCase("filter"))) {
            editList(HwData.CHAT_WORDS, parts, 2, "Фильтр чата", ".чат фильтр добавить слово");
        } else {
            Hw.alert("Помощник чата: .чат фильтр добавить слово, .чат фильтр удалить слово, .чат фильтр список", Formatting.AQUA, false);
        }
    }
}

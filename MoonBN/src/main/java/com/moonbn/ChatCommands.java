package com.moonbn;

import com.moonbn.config.Config;
import com.moonbn.config.Presets;
import com.moonbn.map.Waypoints;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.module.impl.AutoSwap;
import com.moonbn.gui.MenuScreen;
import com.moonbn.module.impl.Follow;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.Locale;

/**
 * Команды с точкой в чате: .кфг КОД (или .cfg КОД), .кфг без кода покажет список конфигов, .меню открывает меню.
 * Такие сообщения не отправляются на сервер.
 */
public final class ChatCommands {
    private ChatCommands() {}

    private static void say(String text, Formatting color) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            mc.player.sendMessage(Text.literal("moon_bn > " + text).formatted(color), false);
        }
    }

    /** Возвращает true, если сообщение было нашей командой (тогда его не надо отправлять на сервер). */
    public static boolean handle(String message) {
        if (message == null || !message.startsWith(".")) return false;

        String[] parts = message.trim().substring(1).split("\\s+");
        if (parts.length == 0) return false;
        String command = parts[0].toLowerCase(Locale.ROOT);

        switch (command) {
            case "автопродажа", "autosell" -> {
                if (parts.length < 2) {
                    String cur = com.moonbn.config.ExtraData.sellCommand;
                    say("Команда продажи: " + (cur == null || cur.isBlank() ? "не задана" : cur)
                            + ". Задать: .автопродажа /команда, сбросить: .автопродажа сброс", Formatting.AQUA);
                    return true;
                }
                String value = message.trim().substring(1 + parts[0].length()).trim();
                if (value.equalsIgnoreCase("сброс") || value.equalsIgnoreCase("reset")) value = "";
                com.moonbn.config.ExtraData.sellCommand = value;
                com.moonbn.config.ExtraData.save();
                say(value.isEmpty() ? "Команда продажи сброшена" : "Команда продажи: " + value, Formatting.GREEN);
                return true;
            }
            case "кфг", "cfg", "конфиг", "config" -> {
                if (parts.length < 2) {
                    say("Использование: .кфг КОД (8 символов). Коды:", Formatting.AQUA);
                    for (var entry : Presets.CODES.entrySet()) {
                        String title = entry.getValue();
                        for (Presets.Preset p : Presets.ALL) {
                            if (p.id().equals(entry.getValue())) title = p.title();
                        }
                        say(entry.getKey() + " - " + title, Formatting.GRAY);
                    }
                    return true;
                }
                String title = Presets.applyCode(parts[1]);
                if (title != null) say("Конфиг «" + title + "» применён", Formatting.GREEN);
                else say("Неверный код", Formatting.RED);
                return true;
            }
            case "преследовать", "след", "follow", "f" -> {
                if (parts.length < 2) {
                    say("Использование: .преследовать НИК (остановить: .стоп)", Formatting.AQUA);
                    return true;
                }
                Follow.setTarget(parts[1]);
                Follow.setFollowing(true);
                say("Преследую: " + parts[1], Formatting.GREEN);
                return true;
            }
            case "свап", "swap" -> {
                if (parts.length < 2) {
                    String current = AutoSwap.nameB().isEmpty() ? "не задано (берётся предмет из настроек)" : AutoSwap.nameB();
                    say("Второй предмет свапа: " + current + ". Задать: .свап сфера, сбросить: .свап сброс", Formatting.AQUA);
                    return true;
                }
                String value = message.trim().substring(1 + parts[0].length()).trim();
                if (value.equalsIgnoreCase("сброс") || value.equalsIgnoreCase("reset")) value = "";
                AutoSwap.setNameB(value);
                Config.save();
                say(value.isEmpty() ? "Название сброшено" : "Второй предмет свапа: " + value, Formatting.GREEN);
                return true;
            }
            case "gps" -> {
                if (parts.length < 2) {
                    say("Использование: .gps X Z (лететь к координатам). Остановиться: .gps off", Formatting.AQUA);
                    return true;
                }
                if (parts[1].equalsIgnoreCase("off") || parts[1].equalsIgnoreCase("выкл")) {
                    com.moonbn.module.impl.Gps.stop();
                    say("GPS остановлен", Formatting.YELLOW);
                    return true;
                }
                MinecraftClient mc = MinecraftClient.getInstance();
                if (mc.player == null) return true;
                try {
                    int x;
                    int z;
                    if (parts.length >= 4) {
                        x = Integer.parseInt(parts[1]);
                        z = Integer.parseInt(parts[3]);
                    } else {
                        x = Integer.parseInt(parts[1]);
                        z = Integer.parseInt(parts[2]);
                    }
                    // Метка на карте для визуализации
                    Waypoints.removeByName("GPS");
                    Waypoints.add("GPS", x, (int) Math.floor(mc.player.getY()), z);
                    // Запуск навигации
                    com.moonbn.module.impl.Gps.goTo(x, z);
                    Feature minimap = FeatureManager.get("minimap");
                    if (minimap != null && !minimap.isEnabled()) minimap.setEnabled(true);
                    say("GPS: маршрут к " + x + " " + z + " (элитра: "
                            + (mc.player.getEquippedStack(net.minecraft.entity.EquipmentSlot.CHEST).isOf(net.minecraft.item.Items.ELYTRA))
                            + ")", Formatting.GREEN);
                } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
                    say("Координаты должны быть числами: .gps X Z", Formatting.RED);
                }
                return true;
            }
            case "метка", "wp" -> {
                MinecraftClient mc = MinecraftClient.getInstance();
                if (mc.player == null) return true;
                if (parts.length >= 3 && (parts[1].equalsIgnoreCase("удалить") || parts[1].equalsIgnoreCase("del"))) {
                    String name = message.trim().substring(1 + parts[0].length() + 1 + parts[1].length()).trim();
                    say(Waypoints.removeByName(name) ? "Метка удалена: " + name : "Нет такой метки: " + name,
                            Formatting.YELLOW);
                    return true;
                }
                if (parts.length >= 2 && (parts[1].equalsIgnoreCase("список") || parts[1].equalsIgnoreCase("list"))) {
                    var list = Waypoints.here();
                    if (list.isEmpty()) say("Меток здесь нет", Formatting.GRAY);
                    for (var w : list) say(w.name + ": " + w.x + " " + w.y + " " + w.z, Formatting.GRAY);
                    return true;
                }
                String name = parts.length >= 2 ? message.trim().substring(1 + parts[0].length()).trim() : null;
                var w = Waypoints.add(name, (int) Math.floor(mc.player.getX()), (int) Math.floor(mc.player.getY()),
                        (int) Math.floor(mc.player.getZ()));
                say("Метка «" + w.name + "» поставлена: " + w.x + " " + w.y + " " + w.z, Formatting.GREEN);
                return true;
            }
            case "покупка", "автопокупка", "buy", "купить" -> {
                HwCommands.buy(parts);
                return true;
            }
            case "событие", "event", "таймер", "timer" -> {
                HwCommands.event(parts);
                return true;
            }
            case "конфиги", "cfgs" -> {
                HwCommands.configs(parts);
                return true;
            }
            case "оптимизация", "fps" -> {
                HwCommands.fps(parts);
                return true;
            }
            case "смерть", "death" -> {
                String last = com.moonbn.module.impl.DeathCoords.last();
                say(last.isEmpty() ? "Смертей в этой сессии не было" : "Последняя смерть: " + last, Formatting.AQUA);
                return true;
            }
            case "gg", "гг" -> {
                ExtraCommands.gg(parts);
                return true;
            }
            case "автокоманда", "autocmd" -> {
                ExtraCommands.autoCommand(parts);
                return true;
            }
            case "автосообщение", "automsg" -> {
                ExtraCommands.autoMessage(parts);
                return true;
            }
            case "скин", "skin" -> {
                HwCommands.skin(parts);
                return true;
            }
            case "звук", "sound" -> {
                HwCommands.sound(parts);
                return true;
            }
            case "стафф", "staff" -> {
                HwCommands.staff(parts);
                return true;
            }
            case "чат", "chat" -> {
                HwCommands.chat(parts);
                return true;
            }
            case "хв", "hw" -> {
                HwCommands.hw(parts);
                return true;
            }
            case "стоп", "stop" -> {
                Follow.setFollowing(false);
                say("Преследование остановлено", Formatting.YELLOW);
                return true;
            }
            case "меню", "menu", "moon" -> {
                MinecraftClient mc = MinecraftClient.getInstance();
                // После отправки чат сам закрывается, поэтому открываем меню на следующем тике
                mc.send(() -> mc.setScreen(new com.moonbn.gui.GridMenuScreen()));
                return true;
            }
            default -> {
                return com.moonbn.script.ScriptEngine.command(command);
            }
        }
    }
}

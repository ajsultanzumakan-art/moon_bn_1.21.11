package com.moonbn.module.impl;

import com.moonbn.gui.Draw;
import com.moonbn.gui.MenuScreen;
import com.moonbn.hw.Hw;
import com.moonbn.hw.HwData;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Автопокупка: открывает аукцион командой (по умолчанию /ah), ищет в меню предмет по словам из названия и лора,
 * проверяет цену и нажимает на него. Если после клика появляется меню подтверждения, нажимает подтверждение.
 * Формат меню конкретного сервера мод заранее не знает: команда .покупка скан показывает, что он видит в меню.
 */
public class HwAutoBuy extends Feature {
    private enum State { IDLE, WAIT_MENU, SCAN, WAIT_CONFIRM, AFTER }

    private static boolean running;
    private static boolean dumpMode;
    private static String status = "выключена";
    private static State state = State.IDLE;
    private static int age;
    private static int waitBefore;
    private static int pendingIndex = -1;
    private static int scanSyncId = -1;
    private static int lastBuyIndex = -1;
    private static long lastBuyAt;
    private static boolean unreadablePrice;

    private final NumberSetting delay = number("delay", "Задержка между попытками (тики, 20 = 1 секунда)", 30, 10, 200, 5);
    private final BooleanSetting closeMenu = bool("close", "Закрывать меню, если ничего не найдено", true);
    private final BooleanSetting notify = bool("notify", "Уведомлять о покупках и ошибках", true);
    private final BooleanSetting sound = bool("sound", "Звук уведомлений", true);
    private final BooleanSetting hud = bool("hud", "Показывать панель статуса", true);
    private final NumberSetting offsetX = number("x", "Положение по горизонтали", 4, 0, 1000, 1);
    private final NumberSetting offsetY = number("y", "Положение по вертикали", 80, 0, 600, 1);
    private final NumberSetting scale = number("scale", "Размер (в процентах)", 100, 50, 200, 10);
    private final NumberSetting opacity = number("opacity", "Прозрачность подложки (в процентах)", 85, 10, 100, 5);

    private int bx, by, bw, bh;
    private boolean hasBounds;

    public HwAutoBuy() {
        super("hwautobuy", "HW Auto Buy",
                "Сама открывает аукцион и покупает предметы из твоего списка по названию и максимальной цене. "
                        + "Список ведётся командами: .покупка добавить Название макс 5000 кол 1, .покупка список, "
                        + ".покупка старт и .покупка стоп. Клавиша функции запускает и останавливает покупку.",
                Category.HW);
        setEnabledSilently(true);
    }

    // ---------- подписка на сообщения сервера ----------

    public static void register() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay) return;
            onServerMessage(message.getString());
        });
    }

    private static void onServerMessage(String text) {
        if (!running && System.currentTimeMillis() - lastBuyAt > 6000) return;
        String lower = text.toLowerCase(Locale.ROOT);

        boolean noMoney = lower.contains("недостаточно") || lower.contains("не хватает") || lower.contains("нет денег")
                || lower.contains("not enough");
        if (noMoney && System.currentTimeMillis() - lastBuyAt < 6000 && lastBuyIndex >= 0 && lastBuyIndex < HwData.BUY.size()) {
            HwData.BuyItem item = HwData.BUY.get(lastBuyIndex);
            item.count++;
            HwData.save();
            status = "денег недостаточно: " + item.name;
            alertIfNeeded("Не хватает денег на «" + item.name + "»", Formatting.RED);
            lastBuyIndex = -1;
            return;
        }

        boolean success = lower.contains("вы купили") || lower.contains("вы приобрели") || lower.contains("успешно куплен")
                || lower.contains("успешно приобрет") || lower.contains("покупка успешн");
        if (success && System.currentTimeMillis() - lastBuyAt < 6000 && lastBuyIndex >= 0) {
            status = "куплено, сервер подтвердил";
            alertIfNeeded("Покупка подтверждена сервером", Formatting.GREEN);
            lastBuyIndex = -1;
        }
    }

    private static void alertIfNeeded(String text, Formatting color) {
        HwAutoBuy self = instance();
        if (self != null && self.notify.get()) Hw.alert(text, color, self.sound.get());
    }

    // ---------- состояние ----------

    public static HwAutoBuy instance() {
        return FeatureManager.get("hwautobuy") instanceof HwAutoBuy a ? a : null;
    }

    public static boolean isRunning() {
        return running;
    }

    private static boolean hasWork() {
        for (HwData.BuyItem item : HwData.BUY) {
            if (item.enabled && item.count > 0) return true;
        }
        return false;
    }

    public static void start() {
        HwAutoBuy self = instance();
        if (self == null || !self.isEnabled()) {
            Hw.alert("Функция «Автопокупка» выключена в меню", Formatting.RED, false);
            return;
        }
        if (!hasWork()) {
            Hw.alert("Список пуст или всё куплено. Добавь: .покупка добавить Название макс 5000", Formatting.RED, false);
            return;
        }
        running = true;
        dumpMode = false;
        go(State.IDLE);
        waitBefore = 0;
        status = "запущена";
        Hw.alert("Автопокупка запущена, аукцион: /" + HwData.buyCommand, Formatting.GREEN, false);
    }

    public static void stop(String reason) {
        boolean was = running;
        running = false;
        dumpMode = false;
        status = "выключена";
        if (was) Hw.alert("Автопокупка остановлена" + (reason == null ? "" : ": " + reason), Formatting.YELLOW, false);
    }

    /** Разовый показ содержимого меню в чат: нужен, чтобы подогнать поиск под твой сервер. */
    public static void scan() {
        HwAutoBuy self = instance();
        if (self == null || !self.isEnabled()) {
            Hw.alert("Функция «Автопокупка» выключена в меню", Formatting.RED, false);
            return;
        }
        running = true;
        dumpMode = true;
        go(State.IDLE);
        waitBefore = 0;
        status = "скан меню";
    }

    private static void go(State next) {
        state = next;
        age = 0;
    }

    @Override
    public boolean hasCustomBind() {
        return true;
    }

    @Override
    public void onBindPressed(MinecraftClient mc) {
        if (!isEnabled()) return;
        if (running) stop(null); else start();
    }

    @Override
    protected void onDisable() {
        stop(null);
    }

    // ---------- разбор добавления из команды ----------

    /** Добавляет предмет из слов команды: Название ... [макс N] [кол N]. Возвращает текст ошибки или null. */
    public static String addFromTokens(List<String> tokens) {
        StringBuilder name = new StringBuilder();
        long max = -1;
        int count = 1;
        for (int i = 0; i < tokens.size(); i++) {
            String t = tokens.get(i);
            String lower = t.toLowerCase(Locale.ROOT);
            boolean hasNext = i + 1 < tokens.size();
            if ((lower.equals("макс") || lower.equals("max")) && hasNext) {
                max = parseNumber(tokens.get(++i));
                if (max < 0) return "Не понял число после «макс»";
            } else if ((lower.equals("кол") || lower.equals("count")) && hasNext) {
                long c = parseNumber(tokens.get(++i));
                if (c < 1) return "Не понял число после «кол»";
                count = (int) Math.min(c, 100000);
            } else {
                if (name.length() > 0) name.append(' ');
                name.append(t);
            }
        }
        if (name.length() == 0) return "Не указано название предмета";
        if (max < 0) return "Укажи максимальную цену: «макс 5000». Если лимит не нужен, напиши «макс 0»";

        HwData.BuyItem item = new HwData.BuyItem();
        item.name = name.toString();
        item.maxPrice = max;
        item.count = count;
        HwData.BUY.add(item);
        HwData.save();
        return null;
    }

    /** Число с суффиксами к (тысячи) и м (миллионы): 5000, 5к, 1.5м. Возвращает -1 при ошибке. */
    public static long parseNumber(String text) {
        String t = text.toLowerCase(Locale.ROOT).replace(",", ".").replace("_", "");
        double mul = 1;
        if (t.endsWith("к") || t.endsWith("k")) { mul = 1_000; t = t.substring(0, t.length() - 1); }
        else if (t.endsWith("м") || t.endsWith("m")) { mul = 1_000_000; t = t.substring(0, t.length() - 1); }
        try {
            double v = Double.parseDouble(t) * mul;
            return v < 0 ? -1 : Math.round(v);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    // ---------- тик ----------

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (!running || player == null || mc.world == null) return;
        age++;

        switch (state) {
            case IDLE -> {
                if (age < waitBefore) return;
                if (mc.currentScreen != null && !(mc.currentScreen instanceof HandledScreen<?>)) return;
                if (mc.currentScreen != null) player.closeHandledScreen();
                player.networkHandler.sendChatCommand(HwData.buyCommand);
                status = "открываю /" + HwData.buyCommand;
                go(State.WAIT_MENU);
            }
            case WAIT_MENU -> {
                if (containerSize(mc) > 0) {
                    go(State.SCAN);
                } else if (age > 60) {
                    status = "меню не открылось, проверь команду";
                    retryLater();
                }
            }
            case SCAN -> {
                if (containerSize(mc) <= 0) {
                    retryLater();
                    return;
                }
                if (age < 6) return; // даём серверу прислать содержимое меню
                if (dumpMode) {
                    dump(mc, player);
                    return;
                }
                scanMenu(mc, player);
            }
            case WAIT_CONFIRM -> confirm(mc, player);
            case AFTER -> {
                if (age < 3) return;
                if (mc.currentScreen instanceof HandledScreen<?> && closeMenu.get()) player.closeHandledScreen();
                if (!hasWork()) {
                    stop("всё куплено");
                    return;
                }
                retryLater();
            }
        }
    }

    private void retryLater() {
        waitBefore = delay.getInt();
        go(State.IDLE);
    }

    private static int containerSize(MinecraftClient mc) {
        if (!(mc.currentScreen instanceof HandledScreen<?> screen)) return 0;
        ScreenHandler handler = screen.getScreenHandler();
        return handler instanceof GenericContainerScreenHandler g ? g.getRows() * 9 : 0;
    }

    // ---------- поиск предмета ----------

    private void scanMenu(MinecraftClient mc, ClientPlayerEntity player) {
        HandledScreen<?> screen = (HandledScreen<?>) mc.currentScreen;
        ScreenHandler handler = screen.getScreenHandler();
        int size = containerSize(mc);
        boolean tooExpensive = false;
        unreadablePrice = false;

        for (int i = 0; i < size; i++) {
            ItemStack stack = handler.getSlot(i).getStack();
            if (stack.isEmpty()) continue;
            List<String> lines = tooltipLines(stack);
            String joined = String.join("\n", lines);

            for (int idx = 0; idx < HwData.BUY.size(); idx++) {
                HwData.BuyItem item = HwData.BUY.get(idx);
                if (!item.enabled || item.count <= 0 || !matches(joined, item.name) || !filterOk(joined, item)) continue;

                if (item.maxPrice > 0) {
                    long price = parsePrice(lines);
                    if (price < 0) {
                        unreadablePrice = true;
                        continue;
                    }
                    if (price > item.maxPrice) {
                        tooExpensive = true;
                        continue;
                    }
                }

                scanSyncId = handler.syncId;
                pendingIndex = idx;
                mc.interactionManager.clickSlot(handler.syncId, i, 0, SlotActionType.PICKUP, player);
                status = "нашла: " + item.name;
                go(State.WAIT_CONFIRM);
                return;
            }
        }

        if (unreadablePrice) status = "цена не распознана, запусти .покупка скан";
        else status = tooExpensive ? "есть, но дороже лимита" : "не найдено";
        if (closeMenu.get()) player.closeHandledScreen();
        retryLater();
    }

    private void confirm(MinecraftClient mc, ClientPlayerEntity player) {
        if (age < 3) return;

        if (mc.currentScreen instanceof HandledScreen<?> screen) {
            ScreenHandler handler = screen.getScreenHandler();
            int size = containerSize(mc);
            if (handler.syncId != scanSyncId && size > 0) {
                int slot = findConfirm(handler, size);
                if (slot >= 0) {
                    mc.interactionManager.clickSlot(handler.syncId, slot, 0, SlotActionType.PICKUP, player);
                    finishPurchase();
                    return;
                }
                if (age > 30) {
                    status = "не нашла кнопку подтверждения, запусти .покупка скан";
                    retryLater();
                }
                return;
            }
            // Меню не сменилось: ждём немного, затем считаем, что покупка прошла кликом
            if (age >= 12) finishPurchase();
            return;
        }
        // Меню закрылось после клика: покупка без подтверждения
        finishPurchase();
    }

    private static int findConfirm(ScreenHandler handler, int size) {
        int fallback = -1;
        for (int i = 0; i < size; i++) {
            ItemStack stack = handler.getSlot(i).getStack();
            if (stack.isEmpty()) continue;
            String name = stack.getName().getString().toLowerCase(Locale.ROOT);
            if (name.contains("подтверд") || name.contains("confirm") || name.contains("купить")) return i;
            if (fallback < 0 && (stack.isOf(Items.LIME_STAINED_GLASS_PANE) || stack.isOf(Items.LIME_WOOL)
                    || stack.isOf(Items.LIME_CONCRETE) || stack.isOf(Items.GREEN_STAINED_GLASS_PANE)
                    || stack.isOf(Items.EMERALD_BLOCK))) {
                fallback = i;
            }
        }
        return fallback;
    }

    private void finishPurchase() {
        if (pendingIndex >= 0 && pendingIndex < HwData.BUY.size()) {
            HwData.BuyItem item = HwData.BUY.get(pendingIndex);
            item.count = Math.max(0, item.count - 1);
            HwData.save();
            lastBuyIndex = pendingIndex;
            lastBuyAt = System.currentTimeMillis();
            status = "запрос на покупку: " + item.name;
            if (notify.get()) Hw.alert("Отправлен запрос на покупку: " + item.name + " (осталось " + item.count + ")",
                    Formatting.GREEN, sound.get());
        }
        pendingIndex = -1;
        go(State.AFTER);
    }

    // ---------- разбор текста предмета ----------

    private static List<String> tooltipLines(ItemStack stack) {
        List<String> lines = new ArrayList<>();
        lines.add(stack.getName().getString().toLowerCase(Locale.ROOT));
        LoreComponent lore = stack.get(DataComponentTypes.LORE);
        if (lore != null) {
            for (Text line : lore.lines()) lines.add(line.getString().toLowerCase(Locale.ROOT));
        }
        return lines;
    }

    /** Дополнительные фильтры предмета: обязательные слова и слова-исключения. */
    private static boolean filterOk(String text, HwData.BuyItem item) {
        if (item.require != null && !item.require.isBlank() && !matches(text, item.require)) return false;
        if (item.exclude != null) {
            for (String word : item.exclude.toLowerCase(Locale.ROOT).trim().split("\\s+")) {
                if (!word.isEmpty() && text.contains(word)) return false;
            }
        }
        return true;
    }

    private static boolean matches(String text, String query) {
        for (String word : query.toLowerCase(Locale.ROOT).trim().split("\\s+")) {
            if (!word.isEmpty() && !text.contains(word)) return false;
        }
        return true;
    }

    /** Ищет в лоре строку с ценой («цена», «стоимость», «price», «$») и берёт из неё число. -1, если не нашла. */
    private static long parsePrice(List<String> lines) {
        for (String line : lines) {
            if (!(line.contains("цена") || line.contains("стоимость") || line.contains("price") || line.contains("$"))) continue;
            StringBuilder digits = new StringBuilder();
            for (char c : line.toCharArray()) {
                if (Character.isDigit(c)) digits.append(c);
            }
            if (digits.length() == 0 || digits.length() > 15) continue;
            return Long.parseLong(digits.toString());
        }
        return -1;
    }

    private void dump(MinecraftClient mc, ClientPlayerEntity player) {
        HandledScreen<?> screen = (HandledScreen<?>) mc.currentScreen;
        ScreenHandler handler = screen.getScreenHandler();
        int size = containerSize(mc);
        Hw.alert("Меню: " + screen.getTitle().getString() + ", слотов " + size, Formatting.AQUA, false);
        int shown = 0;
        for (int i = 0; i < size && shown < 24; i++) {
            ItemStack stack = handler.getSlot(i).getStack();
            if (stack.isEmpty()) continue;
            shown++;
            List<String> lines = tooltipLines(stack);
            StringBuilder sb = new StringBuilder("[" + i + "] " + lines.get(0));
            for (int l = 1; l < Math.min(lines.size(), 5); l++) sb.append(" | ").append(lines.get(l));
            player.sendMessage(Text.literal(sb.toString()).formatted(Formatting.GRAY), false);
        }
        Hw.alert("Скан готов. Меню остаётся открытым.", Formatting.GREEN, false);
        running = false;
        dumpMode = false;
        status = "выключена";
    }

    // ---------- HUD ----------

    @Override
    public boolean isMovable() {
        return true;
    }

    @Override
    public int[] getHudBounds() {
        return hasBounds ? new int[]{bx, by, bw, bh} : null;
    }

    @Override
    public void moveBy(int dx, int dy) {
        offsetX.set(offsetX.get() + dx);
        offsetY.set(offsetY.get() + dy);
    }

    @Override
    public void onHud(DrawContext ctx) {
        hasBounds = false;
        if (!hud.get()) return;
        boolean menu = MenuScreen.isOpen();
        if (!running && !menu) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        TextRenderer tr = mc.textRenderer;

        List<String> lines = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        lines.add("Статус: " + status);
        colors.add(running ? 0xFF55FF77 : 0xFF9096A8);
        int shown = 0;
        for (HwData.BuyItem item : HwData.BUY) {
            if (shown >= 5) break;
            String price = item.maxPrice > 0 ? " до " + item.maxPrice : " без лимита";
            lines.add((item.enabled ? "" : "(выкл) ") + item.name + price + " x" + item.count);
            colors.add(item.enabled && item.count > 0 ? 0xFFE8E4F5 : 0xFF7A7F92);
            shown++;
        }
        if (HwData.BUY.isEmpty()) {
            lines.add("Список пуст: .покупка добавить");
            colors.add(0xFF9096A8);
        }

        int widest = tr.getWidth("Автопокупка");
        for (String line : lines) widest = Math.max(widest, tr.getWidth(line));
        int w = widest + 18;
        int h = 22 + lines.size() * 12 + 4;
        float s = (float) (scale.get() / 100.0);
        int x = offsetX.getInt();
        int y = offsetY.getInt();

        Hw.begin(ctx, x, y, s);
        Draw.rounded(ctx, 0, 0, w, h, 6, Hw.background(opacity.getInt()));
        Draw.rounded(ctx, 0, 4, 2, h - 8, 1, Draw.ACCENT);
        ctx.drawTextWithShadow(tr, "Автопокупка", 8, 6, Draw.ACCENT_TEXT);
        ctx.fill(8, 17, w - 8, 18, 0xFF2A2140);
        int ry = 22;
        for (int i = 0; i < lines.size(); i++) {
            ctx.drawTextWithShadow(tr, lines.get(i), 8, ry, colors.get(i));
            ry += 12;
        }
        Hw.end(ctx);

        bx = x;
        by = y;
        bw = Math.round(w * s);
        bh = Math.round(h * s);
        hasBounds = true;
    }
}

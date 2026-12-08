package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.Locale;

/**
 * Авто-свап: по клавише меняет предмет во второй руке между тотемом и вторым предметом (сфера, талисман и т.п.).
 * Второй предмет задаётся частью названия командой .свап сфера (или типом предмета в настройках, если название не задано).
 * Если название второго предмета совпадает и у тотема (например, «талисман»), то он считается вторым, а обычный тотем первым.
 */
public class AutoSwap extends Feature {
    private static String nameB = "";

    private final NumberSetting item = number("item",
            "Второй предмет без названия (1 голова, 2 золотое яблоко, 3 щит, 4 зачарованное яблоко)", 1, 1, 4, 1);
    private final NumberSetting health = number("health", "Возвращать тотем при ХП ниже (0 = выкл)", 0, 0, 20, 1);
    private final BooleanSetting radialMenu = bool("radial", "Радиальное меню (плавное открытие/закрытие)", true);
    private final NumberSetting radialSize = number("radialsize", "Размер радиального меню (%)", 100, 50, 200, 5);
    private final NumberSetting radialOpacity = number("radialopacity", "Прозрачность радиального меню (%)", 85, 10, 100, 5);
    private final NumberSetting radialX = number("radialx", "Расположение X (%)", 50, 0, 100, 1);
    private final NumberSetting radialY = number("radialy", "Расположение Y (%)", 50, 0, 100, 1);
    private final BooleanSetting radialSmooth = bool("radialsmooth", "Плавное открытие/закрытие", true);
    private final NumberSetting radialDuration = number("radialduration", "Длительность анимации (мс)", 200, 50, 500, 10);

    private int cooldown;

    public AutoSwap() {
        super("autoswap", "Auto Swap",
                "Клавиша быстро меняет предмет во второй руке: тотем и второй предмет (сфера, талисман). "
                        + "Название второго задаётся командой .свап сфера. Сервер видит перекладывание предметов.",
                Category.COMBAT);
        setEnabledSilently(true);
    }

    public static String nameB() {
        return nameB;
    }

    public static void setNameB(String value) {
        nameB = value == null ? "" : value.trim();
    }

    private Item defaultItem() {
        return switch (item.getInt()) {
            case 2 -> Items.GOLDEN_APPLE;
            case 3 -> Items.SHIELD;
            case 4 -> Items.ENCHANTED_GOLDEN_APPLE;
            default -> Items.PLAYER_HEAD;
        };
    }

    private boolean isB(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (nameB.isEmpty()) return stack.isOf(defaultItem());
        return stack.getName().getString().toLowerCase(Locale.ROOT).contains(nameB.toLowerCase(Locale.ROOT));
    }

    private boolean isA(ItemStack stack) {
        return stack.isOf(Items.TOTEM_OF_UNDYING) && !isB(stack);
    }

    @Override
    public boolean hasCustomBind() {
        return true;
    }

    @Override
    public void onBindPressed(MinecraftClient mc) {
        if (!isEnabled()) return;
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.interactionManager == null) return;

        // Сфера уже в руке: возвращаем тотем. Иначе (тотем, пусто, что-то другое): берём сферу
        boolean toB = !isB(player.getOffHandStack());
        if (!swapTo(mc, player, toB)) {
            player.sendMessage(Text.literal("moon_bn > Нет предмета для свапа (" + (toB ? "второй" : "тотем") + ")")
                    .formatted(Formatting.RED), true);
        }
    }

    /** Кладёт в левую руку первый подходящий предмет из инвентаря. */
    private boolean swapTo(MinecraftClient mc, ClientPlayerEntity player, boolean toB) {
        for (int i = 0; i < 36; i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (toB ? isB(stack) : isA(stack)) {
                int slot = i < 9 ? 36 + i : i;
                mc.interactionManager.clickSlot(player.playerScreenHandler.syncId, slot, 40, SlotActionType.SWAP, player);
                return true;
            }
        }
        return false;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.interactionManager == null || mc.currentScreen != null) return;
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (health.getInt() > 0 && player.getHealth() + player.getAbsorptionAmount() <= health.getInt()
                && !isA(player.getOffHandStack())) {
            if (swapTo(mc, player, false)) cooldown = 6;
        }
    }
}

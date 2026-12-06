package com.moonbn.module.impl;

import com.moonbn.friends.FriendManager;
import com.moonbn.hw.Hw;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Formatting;

import java.util.HashSet;
import java.util.Set;

/** Уведомления: броня почти сломана, мало места в инвентаре, мало здоровья, друзья зашли или вышли. */
public class HwNotices extends Feature {
    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final String[] ARMOR_NAMES = {"Шлем", "Нагрудник", "Поножи", "Ботинки"};

    private final BooleanSetting armor = bool("armor", "Предупреждать о почти сломанной броне", true);
    private final NumberSetting armorPercent = number("armorpercent", "Порог прочности брони (в процентах)", 15, 5, 50, 5);
    private final BooleanSetting inventory = bool("inventory", "Предупреждать о нехватке места в инвентаре", true);
    private final NumberSetting freeSlots = number("freeslots", "Предупреждать, если свободных слотов не больше", 2, 0, 10, 1);
    private final BooleanSetting health = bool("health", "Предупреждать о низком здоровье", true);
    private final NumberSetting healthValue = number("healthvalue", "Порог здоровья (HP)", 6, 1, 19, 1);
    private final BooleanSetting friends = bool("friends", "Сообщать, когда друзья заходят и выходят", true);
    private final BooleanSetting sound = bool("sound", "Звук уведомлений", true);

    private final boolean[] armorWarned = new boolean[4];
    private boolean inventoryWarned;
    private boolean healthWarned;
    private final Set<String> onlineFriends = new HashSet<>();
    private boolean friendsReady;
    private int tick;

    public HwNotices() {
        super("hwnotices", "HW Notices",
                "Пишет в чат и пищит, когда броня почти сломана, в инвентаре мало места, мало здоровья, "
                        + "а также когда твои друзья заходят на сервер или выходят (по списку игроков в табе).",
                Category.HW);
    }

    @Override
    protected void onEnable() {
        friendsReady = false;
        onlineFriends.clear();
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null) return;
        if (++tick % 20 != 0) return;

        if (armor.get()) {
            for (int i = 0; i < ARMOR.length; i++) {
                ItemStack stack = player.getEquippedStack(ARMOR[i]);
                if (stack.isEmpty() || stack.getMaxDamage() <= 0) {
                    armorWarned[i] = false;
                    continue;
                }
                int left = Math.round((stack.getMaxDamage() - stack.getDamage()) * 100.0f / stack.getMaxDamage());
                if (left <= armorPercent.getInt()) {
                    if (!armorWarned[i]) {
                        armorWarned[i] = true;
                        Hw.alert(ARMOR_NAMES[i] + ": осталось " + left + "% прочности", Formatting.RED, sound.get());
                    }
                } else if (left > armorPercent.getInt() + 5) {
                    armorWarned[i] = false;
                }
            }
        }

        if (inventory.get()) {
            int free = 0;
            for (int i = 0; i < 36; i++) {
                if (player.getInventory().getStack(i).isEmpty()) free++;
            }
            if (free <= freeSlots.getInt()) {
                if (!inventoryWarned) {
                    inventoryWarned = true;
                    Hw.alert("В инвентаре мало места: свободно " + free, Formatting.GOLD, sound.get());
                }
            } else {
                inventoryWarned = false;
            }
        }

        if (health.get() && player.isAlive()) {
            if (player.getHealth() <= healthValue.getInt()) {
                if (!healthWarned) {
                    healthWarned = true;
                    Hw.alert("Мало здоровья: " + Math.round(player.getHealth()) + " HP", Formatting.RED, sound.get());
                }
            } else if (player.getHealth() > healthValue.getInt() + 2) {
                healthWarned = false;
            }
        }

        if (friends.get() && mc.getNetworkHandler() != null) {
            Set<String> now = new HashSet<>();
            for (PlayerListEntry entry : mc.getNetworkHandler().getPlayerList()) {
                String name = entry.getProfile().name();
                if (FriendManager.isFriend(name)) now.add(name);
            }
            if (friendsReady) {
                for (String name : now) {
                    if (!onlineFriends.contains(name)) Hw.alert("Друг зашёл: " + name, Formatting.GREEN, sound.get());
                }
                for (String name : onlineFriends) {
                    if (!now.contains(name)) Hw.alert("Друг вышел: " + name, Formatting.YELLOW, sound.get());
                }
            }
            onlineFriends.clear();
            onlineFriends.addAll(now);
            friendsReady = true;
        }
    }
}

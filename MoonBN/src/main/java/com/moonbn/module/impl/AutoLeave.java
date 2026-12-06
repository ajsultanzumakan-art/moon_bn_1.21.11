package com.moonbn.module.impl;

import com.moonbn.friends.FriendManager;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;

/** АвтоВыход: выходит с сервера, когда здоровья мало или рядом чужой игрок. */
public class AutoLeave extends Feature {
    private final NumberSetting health = number("health", "Выйти при здоровье ниже (HP, 0 = выкл)", 6, 0, 19, 1);
    private final NumberSetting radius = number("radius", "Выйти, если чужой игрок ближе (блоки, 0 = выкл)", 0, 0, 100, 1);

    public AutoLeave() {
        super("autoleave", "Auto Leave",
                "Отключает от сервера, если здоровье упало ниже порога или рядом появился не друг. "
                        + "После срабатывания сам выключается, чтобы не выкидывать при следующем входе.",
                Category.MOVEMENT);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null || mc.getNetworkHandler() == null) return;

        String reason = null;
        if (health.getInt() > 0 && player.isAlive() && player.getHealth() < health.getInt()) {
            reason = "здоровье ниже " + health.getInt();
        } else if (radius.getInt() > 0) {
            for (PlayerEntity other : mc.world.getPlayers()) {
                if (other == player || FriendManager.isFriend(other.getName().getString())) continue;
                if (player.distanceTo(other) < radius.getInt()) {
                    reason = "рядом " + other.getName().getString();
                    break;
                }
            }
        }
        if (reason == null) return;

        setEnabled(false);
        mc.getNetworkHandler().getConnection().disconnect(Text.literal("moon_bn: АвтоВыход, " + reason));
    }
}

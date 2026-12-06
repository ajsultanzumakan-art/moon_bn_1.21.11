package com.moonbn.module.impl;

import com.moonbn.friends.FriendManager;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.FeatureManager;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import com.moonbn.module.setting.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;

import java.util.HashMap;
import java.util.Map;

/**
 * Умное преследование: одна система поверх «Преследования». Сама находит цель (если ты не выбрал игрока), смотрит на
 * ситуацию и переключает режим: воздух (элитра, фейерверки, булава), земля (бег и удары) или кристаллы (держит дистанцию
 * и включает Авто-кристалл). Режим можно зафиксировать вручную. Всё видно в подписи вверху экрана.
 */
public class SmartChase extends Feature {
    private final NumberSetting mode = number("mode", "Режим: 0 авто, 1 земля, 2 воздух, 3 кристаллы", 0, 0, 3, 1);
    private final BooleanSetting autoTarget = bool("autotarget", "Искать цель самому, если игрок не выбран", true);
    private final NumberSetting range = number("range", "Дальность поиска цели (блоки)", 40, 8, 100, 4);
    private final NumberSetting delay = number("delay", "Пауза перед сменой режима (тики)", 10, 1, 60, 1);
    private final BooleanSetting crystal = bool("crystal", "Разрешить режим кристаллов (нужны кристаллы в хотбаре)", true);
    private final NumberSetting crystalDist = number("crystaldist", "Дистанция в режиме кристаллов", 4.0, 3.0, 8.0, 0.5);
    private final BooleanSetting label = bool("label", "Подпись режима на экране", true);

    private enum Mode { NONE, GROUND, AIR, CRYSTAL }

    private Mode current = Mode.NONE;
    private Mode pending = Mode.NONE;
    private int pendingTicks;
    private boolean weEnabledCrystal;
    private final Map<String, Double> saved = new HashMap<>();
    private String targetName = "";

    public SmartChase() {
        super("smartchase", "Smart Chase",
                "Единая система преследования: сама ищет цель, распознаёт ситуацию (цель в воздухе, на земле, рядом с тобой) "
                        + "и переключает режимы воздух, земля, кристаллы. Режим можно зафиксировать. Использует «Преследование» "
                        + "и «Авто-кристалл», их настройки менять не нужно. Для своего мира и тренировок.",
                Category.MOVEMENT);
    }

    // ---------- помощники настроек ----------

    private static Setting find(String featureId, String settingId) {
        Feature f = FeatureManager.get(featureId);
        if (f == null) return null;
        for (Setting s : f.getSettings()) if (s.getId().equals(settingId)) return s;
        return null;
    }

    private void putBool(String featureId, String settingId, boolean value) {
        if (find(featureId, settingId) instanceof BooleanSetting b) {
            String key = featureId + "." + settingId;
            saved.putIfAbsent(key, b.get() ? 1.0 : 0.0);
            b.set(value);
        }
    }

    private void putNum(String featureId, String settingId, double value) {
        if (find(featureId, settingId) instanceof NumberSetting n) {
            saved.putIfAbsent(featureId + "." + settingId, n.get());
            n.set(value);
        }
    }

    private void restoreSaved() {
        for (Map.Entry<String, Double> e : saved.entrySet()) {
            String[] k = e.getKey().split("\\.");
            Setting s = find(k[0], k[1]);
            if (s instanceof BooleanSetting b) b.set(e.getValue() > 0.5);
            else if (s instanceof NumberSetting n) n.set(e.getValue());
        }
        saved.clear();
    }

    // ---------- цель и ситуация ----------

    private PlayerEntity resolve(MinecraftClient mc, ClientPlayerEntity me) {
        String wanted = Follow.target();
        if (!wanted.isEmpty()) {
            for (PlayerEntity p : mc.world.getPlayers()) {
                if (p != me && p.getName().getString().equalsIgnoreCase(wanted)) return p;
            }
        }
        if (!autoTarget.get()) return null;
        PlayerEntity best = null;
        double bestDist = range.get();
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == me || p.isSpectator() || !p.isAlive()) continue;
            if (FriendManager.isFriend(p.getName().getString())) continue;
            if (!Combat.valid(me, p, true, false, false)) continue;
            double d = me.distanceTo(p);
            if (d < bestDist) {
                bestDist = d;
                best = p;
            }
        }
        return best;
    }

    private boolean hasCrystals(ClientPlayerEntity me) {
        for (int i = 0; i < 9; i++) if (me.getInventory().getStack(i).isOf(Items.END_CRYSTAL)) return true;
        return me.getOffHandStack().isOf(Items.END_CRYSTAL);
    }

    private Mode detect(ClientPlayerEntity me, PlayerEntity t) {
        boolean airborne = !t.isOnGround() && !t.isTouchingWater()
                && (t.getY() > me.getY() + 2.5 || t.getVelocity().horizontalLength() > 0.6);
        int forced = mode.getInt();
        if (forced == 1) return Mode.GROUND;
        if (forced == 2) return Mode.AIR;
        if (forced == 3) return Mode.CRYSTAL;
        if (airborne) return Mode.AIR;
        if (crystal.get() && t.isOnGround() && me.distanceTo(t) <= 9.0 && hasCrystals(me)) return Mode.CRYSTAL;
        return Mode.GROUND;
    }

    // ---------- применение режима ----------

    private void apply(Mode m) {
        current = m;
        Feature ac = FeatureManager.get("autocrystal");
        switch (m) {
            case AIR -> {
                putBool("follow", "air", true);
                putBool("follow", "takeoff", true);
                putBool("follow", "boost", true);
                putBool("follow", "mace", true);
                putBool("follow", "attack", true);
                putNum("follow", "distance", 2.5);
                stopCrystal(ac);
            }
            case GROUND -> {
                putBool("follow", "air", false);
                putBool("follow", "takeoff", false);
                putBool("follow", "boost", false);
                putBool("follow", "mace", false);
                putBool("follow", "attack", true);
                putNum("follow", "distance", 2.5);
                stopCrystal(ac);
            }
            case CRYSTAL -> {
                putBool("follow", "air", false);
                putBool("follow", "takeoff", false);
                putBool("follow", "attack", false);
                putNum("follow", "distance", crystalDist.get());
                if (ac != null && !ac.isEnabled()) {
                    ac.setEnabled(true);
                    weEnabledCrystal = true;
                }
                // обсидиан мог быть поставлен до включения: берём уже стоящий и не требуем «нового» блока
                putBool("autocrystal", "existing", true);
                putBool("autocrystal", "search", true);
                putBool("autocrystal", "needenemy", false);
            }
            default -> stopCrystal(ac);
        }
    }

    private void stopCrystal(Feature ac) {
        if (weEnabledCrystal && ac != null && ac.isEnabled()) ac.setEnabled(false);
        weEnabledCrystal = false;
    }

    private void release() {
        Feature ac = FeatureManager.get("autocrystal");
        stopCrystal(ac);
        restoreSaved();
        if (Follow.isFollowing()) Follow.setFollowing(false);
        current = Mode.NONE;
        pending = Mode.NONE;
    }

    @Override
    protected void onDisable() {
        release();
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity me = mc.player;
        if (me == null || mc.world == null) return;

        PlayerEntity t = resolve(mc, me);
        if (t == null) {
            targetName = "";
            if (current != Mode.NONE) release();
            return;
        }
        targetName = t.getName().getString();
        if (!targetName.equalsIgnoreCase(Follow.target())) Follow.setTarget(targetName);
        if (!Follow.isFollowing()) Follow.setFollowing(true);

        Mode wanted = detect(me, t);
        if (current == Mode.NONE) {
            apply(wanted);
            return;
        }
        if (wanted == current) {
            pending = current;
            pendingTicks = 0;
            return;
        }
        if (wanted != pending) {
            pending = wanted;
            pendingTicks = 0;
        }
        if (++pendingTicks >= delay.getInt()) apply(wanted);
    }

    @Override
    public void onHud(DrawContext ctx) {
        if (!label.get() || current == Mode.NONE) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        String name = switch (current) {
            case AIR -> "воздух";
            case GROUND -> "земля";
            case CRYSTAL -> "кристаллы";
            default -> "";
        };
        String text = "Преследование: " + name + " > " + targetName + (mode.getInt() > 0 ? " (режим закреплён)" : "");
        int w = mc.getWindow().getScaledWidth();
        ctx.drawCenteredTextWithShadow(mc.textRenderer, text, w / 2, 34, 0xFFB794FF);
    }
}

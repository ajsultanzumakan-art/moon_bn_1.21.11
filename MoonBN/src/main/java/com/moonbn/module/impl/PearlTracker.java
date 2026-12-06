package com.moonbn.module.impl;

import com.moonbn.gui.WorldDraw;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Следит за чужими эндер-жемчугами: считает, сколько бросил каждый игрок, и рисует предполагаемую точку приземления. */
public class PearlTracker extends HudPanel {
    private final Map<String, Integer> thrown = new HashMap<>();
    private final Map<String, Long> last = new HashMap<>();
    private final Set<Integer> seen = new HashSet<>();

    private final BooleanSetting trail = bool("trail", "Draw Predicted Path", true);
    private final BooleanSetting mineToo = bool("mine", "Track My Pearls", false);
    private final NumberSetting thickness = number("thickness", "Line Thickness", 1.5, 0.5, 4.0, 0.5);
    private final NumberSetting forget = number("forget", "Hide After (seconds)", 60, 10, 300, 10);

    public PearlTracker() {
        super("pearltracker", "Pearl Tracker",
                "Считает эндер-жемчуг, брошенный каждым игроком, и рисует сквозь стены предполагаемый путь и точку приземления "
                        + "летящего жемчуга. Путь — расчёт по физике, реальное место может чуть отличаться.",
                6, 360);
    }

    private String ownerName(EnderPearlEntity e) {
        Entity o = e.getOwner();
        return o == null ? "?" : o.getName().getString();
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.world == null || mc.player == null) return;
        Set<Integer> now = new HashSet<>();
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof EnderPearlEntity pearl)) continue;
            now.add(pearl.getId());
            if (seen.add(pearl.getId())) {
                String n = ownerName(pearl);
                if (n.equals(mc.player.getName().getString()) && !mineToo.get()) continue;
                thrown.merge(n, 1, Integer::sum);
                last.put(n, System.currentTimeMillis());
            }
        }
        seen.retainAll(now);
    }

    /** Симуляция полёта: гравитация 0.03 и сопротивление 0.99 за тик, остановка при входе в твёрдый блок. */
    private List<Vec3d> predict(MinecraftClient mc, EnderPearlEntity pearl) {
        List<Vec3d> pts = new ArrayList<>();
        Vec3d pos = pearl.getEntityPos();
        Vec3d vel = pearl.getVelocity();
        pts.add(pos);
        for (int i = 0; i < 160; i++) {
            Vec3d next = pos.add(vel);
            BlockPos bp = BlockPos.ofFloored(next);
            if (!mc.world.getBlockState(bp).getCollisionShape(mc.world, bp).isEmpty()) {
                pts.add(next);
                break;
            }
            pts.add(next);
            pos = next;
            vel = vel.multiply(0.99).add(0, -0.03, 0);
        }
        return pts;
    }

    @Override
    public void onWorld() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null || !trail.get()) return;
        WorldDraw.walls(true);
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof EnderPearlEntity pearl)) continue;
            boolean me = ownerName(pearl).equals(mc.player.getName().getString());
            if (me && !mineToo.get()) continue;
            int color = me ? 0xFF55CCFF : 0xFFFF5566;
            List<Vec3d> pts = predict(mc, pearl);
            for (int i = 1; i < pts.size(); i++) WorldDraw.line(pts.get(i - 1), pts.get(i), color, thickness.get());
            Vec3d end = pts.get(pts.size() - 1);
            WorldDraw.outlineBox(new Box(end.x - 0.3, end.y - 0.3, end.z - 0.3, end.x + 0.3, end.y + 0.3, end.z + 0.3), color, thickness.get() + 0.5);
        }
    }

    @Override
    protected List<Line> lines(MinecraftClient mc, boolean sample) {
        List<Line> out = new ArrayList<>();
        long now = System.currentTimeMillis();
        for (Map.Entry<String, Integer> en : thrown.entrySet()) {
            Long t = last.get(en.getKey());
            if (t == null || now - t > forget.get() * 1000.0) continue;
            out.add(new Line(en.getKey() + "  " + en.getValue(), 0xFFFF8899));
        }
        if (mc.world != null && mc.player != null) {
            for (Entity e : mc.world.getEntities()) {
                if (e instanceof EnderPearlEntity pearl && (mineToo.get() || !ownerName(pearl).equals(mc.player.getName().getString()))) {
                    List<Vec3d> pts = predict(mc, pearl);
                    Vec3d end = pts.get(pts.size() - 1);
                    out.add(new Line(String.format(Locale.ROOT, "Landing  %.0f m from you", mc.player.getEntityPos().distanceTo(end)), 0xFFFFD84D));
                    break;
                }
            }
        }
        if (out.isEmpty() && sample) out.add(new Line("Enemy  1", 0xFFFF8899));
        return out;
    }
}

package com.moonbn.module.impl;

import com.moonbn.gui.Draw;
import com.moonbn.gui.Lines;
import com.moonbn.gui.WorldDraw;
import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

/** Фиолетовые частицы у выбранной цели. */
public class TargetHitParticles extends Feature {
    private final NumberSetting range = number("range", "Дальность (блоки)", 16, 4, 64, 2);
    private final NumberSetting count = number("count", "Частиц за тик", 4, 1, 20, 1);
    private final NumberSetting size = number("size", "Размер частиц", 1.0, 0.3, 3.0, 0.1);
    private final BooleanSetting players = bool("players", "Игроки", true);
    private final BooleanSetting hostile = bool("hostile", "Враждебные мобы", false);
    private final BooleanSetting passive = bool("passive", "Мирные мобы", false);

    public TargetHitParticles() {
        super("targethitparticles", "Target Hit Particles",
                "Фиолетовые частицы вокруг выбранной цели. Количество, размер и дальность настраиваются.",
                Category.VISUAL);
    }

    private boolean accept(LivingEntity e, MinecraftClient mc) {
        if (e instanceof ArmorStandEntity || !e.isAlive() || e == mc.player) return false;
        if (e instanceof PlayerEntity p) {
            if (p.isSpectator()) return false;
            return players.get();
        }
        if (e instanceof Monster) return hostile.get();
        return passive.get();
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;
        double maxRange = range.get();
        LivingEntity target = null;
        double best = Double.MAX_VALUE;
        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity e) || !accept(e, mc)) continue;
            double d = mc.player.distanceTo(e);
            if (d > maxRange || d >= best) continue;
            best = d;
            target = e;
        }
        if (target == null) return;

        Vec3d pos = target.getPos().add(0, target.getHeight() * 0.5, 0);
        int n = (int) count.get();
        float s = (float) size.get();
        DustParticleEffect dust = new DustParticleEffect(new Vector3f(0.6f, 0.2f, 0.9f), s);
        for (int i = 0; i < n; i++) {
            double ox = (Math.random() - 0.5) * target.getWidth();
            double oy = (Math.random() - 0.5) * target.getHeight();
            double oz = (Math.random() - 0.5) * target.getWidth();
            mc.world.addParticle(dust, pos.x + ox, pos.y + oy, pos.z + oz, 0, 0.02, 0);
        }
        mc.world.addParticle(ParticleTypes.SPELL_WITCH, pos.x, pos.y + target.getHeight() * 0.5, pos.z, 0, 0.05, 0);
    }
}
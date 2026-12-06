package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * Авто-кристалл. Два режима работы:
 * 1) Ты ставишь обсидиан: на него сразу ставится кристалл и взрывается (если враг рядом и урон тебе допустим).
 * 2) Если враг рядом, сам ищет выгодные обсидиан и бедрок вокруг него, ставит кристаллы и взрывает.
 * Урон оценивается приблизительно, без учёта брони.
 */
public class AutoCrystal extends Feature {
    private final BooleanSetting onPlaced = bool("onplaced", "Ставить кристалл на обсидиан, который поставил ты", true);
    private final BooleanSetting needEnemy = bool("needenemy", "Только когда враг рядом", false);
    private final BooleanSetting autoSearch = bool("search", "Искать позиции вокруг врага самому", true);
    private final NumberSetting targetRange = number("target", "Дальность до врага", 8.0, 3.0, 14.0, 0.5);
    private final NumberSetting minDamage = number("mindamage", "Мин. урон врагу для поиска (ХП)", 4.0, 1.0, 20.0, 0.5);
    private final NumberSetting maxSelf = number("maxself", "Максимальный урон тебе (ХП)", 12.0, 1.0, 20.0, 0.5);
    private final NumberSetting selfProt = number("selfprot", "Твоя защита от взрывов, чары и эффекты (%)", 60, 0, 90, 5);
    private final NumberSetting enemyProt = number("enemyprot", "Защита врага от взрывов (%)", 40, 0, 90, 5);
    private final NumberSetting placeDelay = number("place", "Задержка установки (тики)", 2, 1, 10, 1);
    private final NumberSetting breakDelay = number("break", "Задержка взрыва (тики)", 1, 1, 10, 1);
    private final BooleanSetting place = bool("doplace", "Ставить кристаллы", true);
    private final BooleanSetting explode = bool("dobreak", "Взрывать кристаллы", true);
    private final BooleanSetting existing = bool("existing", "Использовать обсидиан, который уже стоит рядом с врагом", true);
    private final BooleanSetting ignoreSelf = bool("ignoreself", "Не учитывать урон себе (для тестов; в творческом режиме так всегда)", false);
    private final BooleanSetting verbose = bool("verbose", "Писать причины над хотбаром (нет кристаллов, мал урон, сервер отклонил)", true);
    private final BooleanSetting restore = bool("restore", "Возвращать прежний слот", true);

    private int placeTimer;
    private int breakTimer;
    /** Поставленные кристаллы, которых ждём на сервере: основание -> сколько тиков ждём. */
    private final Map<BlockPos, Integer> placeWatch = new HashMap<>();
    /** Кристаллы, по которым ударили: id -> сколько тиков ждём исчезновения. */
    private final Map<Integer, Integer> hitWatch = new HashMap<>();
    private String lastReason = "";
    private long lastReasonAt;
    private int placeFails;
    private int hitFails;

    /** Обсидиан, замеченный рядом в прошлый тик (чтобы заметить новый). */
    private Set<BlockPos> knownObsidian = new HashSet<>();
    private boolean scanned;
    private Vec3d lastPos = Vec3d.ZERO;
    /** Новый обсидиан и сколько тиков он ждёт кристалла. */
    private final Map<BlockPos, Integer> pending = new HashMap<>();
    /** Основания, на которые кристаллы поставили мы (их взрываем при допустимом уроне для тебя). */
    private final Map<BlockPos, Integer> ours = new HashMap<>();

    public AutoCrystal() {
        super("autocrystal", "Auto Crystal",
                "Поставил обсидиан: на него сам ставится кристалл и взрывается. Ещё умеет сам искать позиции вокруг врага. "
                        + "Не ставит, если урон тебе слишком большой (оценка без учёта брони). Друзей не трогает. "
                        + "Нужны кристаллы в хотбаре или во второй руке.",
                Category.COMBAT);
    }

    @Override
    protected void onEnable() {
        scanned = false;
        pending.clear();
        ours.clear();
        placeWatch.clear();
        hitWatch.clear();
        placeFails = 0;
        hitFails = 0;
    }

    /** Короткое сообщение над хотбаром, одинаковые повторяются не чаще раза в 3 секунды. */
    private void reason(MinecraftClient mc, String text, boolean error) {
        if (!verbose.get() || mc.player == null) return;
        long now = System.currentTimeMillis();
        if (text.equals(lastReason) && now - lastReasonAt < 3000) return;
        lastReason = text;
        lastReasonAt = now;
        mc.player.sendMessage(Text.literal("Авто-кристалл: " + text).formatted(error ? Formatting.RED : Formatting.YELLOW), true);
    }

    /** Проверяет, что поставленные кристаллы появились, а удары их убрали. Иначе сообщает причину. */
    private void verify(MinecraftClient mc) {
        for (Iterator<Map.Entry<BlockPos, Integer>> it = placeWatch.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<BlockPos, Integer> e = it.next();
            BlockPos above = e.getKey().up();
            boolean present = !mc.world.getEntitiesByClass(EndCrystalEntity.class, new Box(above).expand(0.2), Entity::isAlive).isEmpty();
            e.setValue(e.getValue() + 1);
            if (present) {
                placeFails = 0;
                it.remove();
            } else if (e.getValue() > 15) {
                it.remove();
                ours.remove(e.getKey());
                if (++placeFails >= 2) {
                    reason(mc, "сервер не принял кристалл (проверь дальность, блок над обсидианом и права)", true);
                }
            }
        }
        for (Iterator<Map.Entry<Integer, Integer>> it = hitWatch.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Integer> e = it.next();
            Entity crystal = mc.world.getEntityById(e.getKey());
            e.setValue(e.getValue() + 1);
            if (crystal == null || !crystal.isAlive()) {
                hitFails = 0;
                it.remove();
            } else if (e.getValue() > 10) {
                it.remove();
                if (++hitFails >= 2) reason(mc, "кристалл не взрывается после удара (сервер отклонил удар)", true);
            }
        }
    }

    /** Приблизительный урон от кристалла (сила 6), без брони и без учёта укрытий. */
    private static double damage(Vec3d crystal, Vec3d entityPos) {
        double impact = 1.0 - crystal.distanceTo(entityPos) / 12.0;
        if (impact <= 0) return 0;
        return (impact * impact + impact) / 2.0 * 7.0 * 12.0 + 1.0;
    }

    /** Урон с учётом брони (по формуле игры, прочность брони оценена) и процента защиты от чар и эффектов. */
    private static double reduce(double raw, net.minecraft.entity.LivingEntity entity, double protectionPercent) {
        double armor = entity.getArmor();
        double toughness = armor * 0.4;
        double points = Math.min(20.0, Math.max(armor / 5.0, armor - raw / (2.0 + toughness / 4.0)));
        return raw * (1.0 - points / 25.0) * (1.0 - protectionPercent / 100.0);
    }

    private double selfDamage(ClientPlayerEntity player, Vec3d crystal) {
        Vec3d pos = player.getEntityPos().add(0, player.getHeight() / 2.0, 0);
        return reduce(damage(crystal, pos), player, selfProt.get());
    }

    private double enemyDamage(PlayerEntity target, Vec3d crystal) {
        Vec3d pos = target.getEntityPos().add(0, target.getHeight() / 2.0, 0);
        return reduce(damage(crystal, pos), target, enemyProt.get());
    }

    private PlayerEntity findTarget(MinecraftClient mc, ClientPlayerEntity player) {
        PlayerEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (PlayerEntity other : mc.world.getPlayers()) {
            if (other == player || !other.isAlive() || other.isSpectator() || Friends.protects(other)) continue;
            if (player.distanceTo(other) > targetRange.get()) continue;
            double score = other.getHealth() + other.getAbsorptionAmount();
            if (score < bestScore) {
                best = other;
                bestScore = score;
            }
        }
        return best;
    }

    private static boolean isBase(MinecraftClient mc, BlockPos pos) {
        return mc.world.getBlockState(pos).isOf(Blocks.OBSIDIAN) || mc.world.getBlockState(pos).isOf(Blocks.BEDROCK);
    }

    private static boolean canHoldCrystal(MinecraftClient mc, BlockPos base) {
        BlockPos above = base.up();
        return isBase(mc, base)
                && mc.world.getBlockState(above).isAir()
                && mc.world.getBlockState(above.up()).isAir()
                && mc.world.getOtherEntities(null, new Box(above)).isEmpty();
    }

    /** Замечает новый обсидиан рядом с игроком. */
    private void scanObsidian(MinecraftClient mc, ClientPlayerEntity player) {
        Vec3d pos = player.getEntityPos();
        boolean jumped = pos.distanceTo(lastPos) > 8.0;
        lastPos = pos;

        Set<BlockPos> current = new HashSet<>();
        BlockPos origin = player.getBlockPos();
        Vec3d eye = player.getEyePos();
        for (int dx = -7; dx <= 7; dx++) {
            for (int dy = -4; dy <= 4; dy++) {
                for (int dz = -7; dz <= 7; dz++) {
                    BlockPos p = origin.add(dx, dy, dz);
                    if (!mc.world.getBlockState(p).isOf(Blocks.OBSIDIAN)) continue;
                    current.add(p);
                    // новым считается только обсидиан в пределах досягаемости, которого не было в прошлый тик
                    if (scanned && !jumped && !knownObsidian.contains(p) && eye.distanceTo(Vec3d.ofCenter(p)) <= 4.5) {
                        pending.put(p, 0);
                    }
                }
            }
        }
        knownObsidian = current;
        scanned = true;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null || mc.interactionManager == null) return;

        if (placeTimer > 0) placeTimer--;
        if (breakTimer > 0) breakTimer--;

        if (onPlaced.get()) scanObsidian(mc, player);

        // устаревшее забываем
        for (Iterator<Map.Entry<BlockPos, Integer>> it = pending.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<BlockPos, Integer> e = it.next();
            e.setValue(e.getValue() + 1);
            if (e.getValue() > 40) it.remove();
        }
        for (Iterator<Map.Entry<BlockPos, Integer>> it = ours.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<BlockPos, Integer> e = it.next();
            e.setValue(e.getValue() + 1);
            if (e.getValue() > 100) it.remove();
        }

        verify(mc);

        if (mc.currentScreen != null || !player.isAlive()) return;

        PlayerEntity target = findTarget(mc, player);
        double selfLimit = (ignoreSelf.get() || player.isCreative())
                ? 1.0e9
                : Math.min(maxSelf.get(), player.getHealth() + player.getAbsorptionAmount() - 2.0);

        if (explode.get() && breakTimer == 0 && breakCrystal(mc, player, target, selfLimit)) {
            breakTimer = breakDelay.getInt();
            return;
        }

        if (!place.get() || placeTimer != 0) return;

        // 1) на обсидиан, который поставил ты
        if (!pending.isEmpty() && (target != null || !needEnemy.get())) {
            for (Iterator<BlockPos> it = pending.keySet().iterator(); it.hasNext(); ) {
                BlockPos base = it.next();
                if (!canHoldCrystal(mc, base)) continue;
                Vec3d crystalPos = new Vec3d(base.getX() + 0.5, base.getY() + 1.0, base.getZ() + 0.5);
                if (selfDamage(player, crystalPos) > selfLimit) continue;
                if (placeAt(mc, player, base)) {
                    ours.put(base, 0);
                    it.remove();
                    placeTimer = placeDelay.getInt();
                    return;
                }
            }
        }

        // 2) обсидиан, который уже стоит рядом с врагом (например, если Авто-кристалл включился позже обсидиана)
        if (existing.get() && target != null && placeExisting(mc, player, target, selfLimit)) {
            placeTimer = placeDelay.getInt();
            return;
        }

        // 3) самостоятельный поиск вокруг врага
        if (autoSearch.get() && target != null && placeBest(mc, player, target, selfLimit)) {
            placeTimer = placeDelay.getInt();
        } else if (target != null && !hasCrystals(player)) {
            reason(mc, "нет кристаллов в хотбаре или во второй руке", true);
        }
    }

    private static boolean hasCrystals(ClientPlayerEntity player) {
        if (player.getOffHandStack().isOf(Items.END_CRYSTAL)) return true;
        for (int i = 0; i < 9; i++) if (player.getInventory().getStack(i).isOf(Items.END_CRYSTAL)) return true;
        return false;
    }

    /** Ставит кристалл на ближайший к врагу готовый обсидиан или бедрок, который ты достаёшь. Мин. урон не требуется. */
    private boolean placeExisting(MinecraftClient mc, ClientPlayerEntity player, PlayerEntity target, double selfLimit) {
        BlockPos origin = player.getBlockPos();
        Vec3d eye = player.getEyePos();
        BlockPos best = null;
        double bestDist = 6.0;
        boolean tooHurtful = false;
        for (int dx = -5; dx <= 5; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                for (int dz = -5; dz <= 5; dz++) {
                    BlockPos base = origin.add(dx, dy, dz);
                    if (eye.distanceTo(Vec3d.ofCenter(base)) > 4.5 || !canHoldCrystal(mc, base)) continue;
                    Vec3d crystalPos = new Vec3d(base.getX() + 0.5, base.getY() + 1.0, base.getZ() + 0.5);
                    if (selfDamage(player, crystalPos) > selfLimit) {
                        tooHurtful = true;
                        continue;
                    }
                    double d = Vec3d.ofCenter(base).distanceTo(target.getEntityPos());
                    if (d < bestDist) {
                        bestDist = d;
                        best = base;
                    }
                }
            }
        }
        if (best == null) {
            reason(mc, tooHurtful ? "урон тебе от кристалла выше лимита (подойди дальше или подними лимит)"
                    : "рядом с тобой и врагом нет свободного обсидиана или бедрока", false);
            return false;
        }
        if (!placeAt(mc, player, best)) return false;
        ours.put(best, 0);
        return true;
    }

    private boolean breakCrystal(MinecraftClient mc, ClientPlayerEntity player, PlayerEntity target, double selfLimit) {
        Box area = player.getBoundingBox().expand(5.0);
        for (EndCrystalEntity crystal : mc.world.getEntitiesByClass(EndCrystalEntity.class, area, Entity::isAlive)) {
            if (player.getEyePos().distanceTo(crystal.getEntityPos()) > 4.5) continue;
            Vec3d at = crystal.getEntityPos().add(0, 1.0, 0);
            if (selfDamage(player, at) > selfLimit) continue;

            boolean mine = ours.containsKey(crystal.getBlockPos().down());
            boolean useful = target != null && enemyDamage(target, at) >= minDamage.get();
            if (!mine && !useful) continue;

            mc.interactionManager.attackEntity(player, crystal);
            player.swingHand(Hand.MAIN_HAND);
            hitWatch.putIfAbsent(crystal.getId(), 0);
            return true;
        }
        return false;
    }

    private boolean placeBest(MinecraftClient mc, ClientPlayerEntity player, PlayerEntity target, double selfLimit) {
        BlockPos origin = player.getBlockPos();
        Vec3d eye = player.getEyePos();
        BlockPos best = null;
        double bestScore = -Double.MAX_VALUE;

        for (int dx = -5; dx <= 5; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                for (int dz = -5; dz <= 5; dz++) {
                    BlockPos base = origin.add(dx, dy, dz);
                    if (eye.distanceTo(Vec3d.ofCenter(base)) > 4.5 || !canHoldCrystal(mc, base)) continue;

                    Vec3d crystalPos = new Vec3d(base.getX() + 0.5, base.getY() + 1.0, base.getZ() + 0.5);
                    double dealt = enemyDamage(target, crystalPos);
                    double taken = selfDamage(player, crystalPos);
                    if (dealt < minDamage.get() || taken > selfLimit) continue;

                    double score = dealt - taken;
                    if (score > bestScore) {
                        bestScore = score;
                        best = base;
                    }
                }
            }
        }
        if (best == null) {
            reason(mc, "нет подходящей позиции: нужен обсидиан или бедрок в досягаемости, урон врагу не меньше "
                    + minDamage.getInt() + " и допустимый урон тебе", false);
            return false;
        }
        if (!placeAt(mc, player, best)) return false;
        ours.put(best, 0);
        return true;
    }

    /** Ставит кристалл на верх блока: из второй руки, из выбранного слота или из хотбара. Проверяет ответ игры и сообщает причину отказа. */
    private boolean placeAt(MinecraftClient mc, ClientPlayerEntity player, BlockPos base) {
        PlayerInventory inv = player.getInventory();
        BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(base).add(0, 0.5, 0), Direction.UP, base, false);

        if (player.getOffHandStack().isOf(Items.END_CRYSTAL)) {
            ActionResult result = mc.interactionManager.interactBlock(player, Hand.OFF_HAND, hit);
            if (!result.isAccepted()) {
                reason(mc, "кристалл из второй руки не поставился: " + result, true);
                return false;
            }
            player.swingHand(Hand.OFF_HAND);
            placeWatch.put(base, 0);
            return true;
        }

        int slot = -1;
        if (player.getMainHandStack().isOf(Items.END_CRYSTAL)) {
            slot = inv.getSelectedSlot();
        } else {
            for (int i = 0; i < 9; i++) {
                if (inv.getStack(i).isOf(Items.END_CRYSTAL)) {
                    slot = i;
                    break;
                }
            }
        }
        if (slot < 0) {
            reason(mc, "нет кристаллов в хотбаре или во второй руке", true);
            return false;
        }

        int previous = inv.getSelectedSlot();
        boolean switched = slot != previous;
        if (switched) {
            inv.setSelectedSlot(slot);
            // сервер должен узнать о смене слота до использования предмета
            if (mc.getNetworkHandler() != null) mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(slot));
        }
        ActionResult result = mc.interactionManager.interactBlock(player, Hand.MAIN_HAND, hit);
        boolean accepted = result.isAccepted();
        if (accepted) player.swingHand(Hand.MAIN_HAND);
        if (switched && restore.get()) {
            inv.setSelectedSlot(previous);
            if (mc.getNetworkHandler() != null) mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(previous));
        }
        if (!accepted) {
            reason(mc, "кристалл не поставился: " + result, true);
            return false;
        }
        placeWatch.put(base, 0);
        return true;
    }
}

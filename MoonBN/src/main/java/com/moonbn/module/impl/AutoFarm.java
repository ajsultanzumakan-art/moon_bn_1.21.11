package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.block.NetherWartBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Map;

/**
 * Умная ферма адского нароста (до 5x5): сканирует область вокруг точки включения, выбирает ближайший созревший нарост,
 * подходит к нему (камера поворачивается открыто), ломает только созревшие и сажает обратно на песок душ.
 * Остальные культуры (пшеница, морковь и т.д.) включаются отдельной настройкой.
 */
public class AutoFarm extends Feature {
    private final BooleanSetting harvest = bool("harvest", "Auto Harvest", true);
    private final BooleanSetting replant = bool("replant", "Auto Replant", true);
    private final NumberSetting size = number("size", "Farm Size (NxN)", 5, 2, 5, 1);
    private final NumberSetting radius = number("farmradius", "Farm Radius (blocks from start)", 4, 1, 8, 1);
    private final NumberSetting scanDelay = number("scandelay", "Scan Delay (ticks)", 20, 5, 100, 5);
    private final NumberSetting walkSpeed = number("walkspeed", "Walk Speed", 0.7, 0.3, 1.0, 0.1);
    private final BooleanSetting smartTarget = bool("smart", "Smart Target", true);
    private final BooleanSetting invCheck = bool("invcheck", "Inventory Check", true);
    private final BooleanSetting antiStuck = bool("antistuck", "Anti-Stuck", true);
    private final BooleanSetting returnStart = bool("returnstart", "Return to Start", true);
    private final BooleanSetting autoSeeds = bool("autoseeds", "Auto Select Seeds", true);
    private final NumberSetting delay = number("delay", "Action Delay (ticks)", 3, 1, 20, 1);
    private final NumberSetting reach = number("reach", "Interaction Range", 4.0, 1.5, 4.5, 0.5);
    private final BooleanSetting look = bool("look", "Look at Target", true);
    private final BooleanSetting otherCrops = bool("crops", "Other Crops (wheat, carrots...)", false);
    private final BooleanSetting verbose = bool("verbose", "Status Messages", false);

    private BlockPos start;
    private BlockPos target;
    private boolean plantTarget;
    private int actionTimer;
    private int scanCool;
    private int walkTick;
    private int stuckTimer;
    private int stuckCount;
    private Vec3d lastPos;
    private int targetAge;
    private BlockPos pendingPlant;
    private int pendingWait;
    private Item pendingItem;
    private long lastNote;
    private boolean walking;
    private final Map<BlockPos, Long> blacklist = new HashMap<>();

    public AutoFarm() {
        super("autofarm", "Auto Farm",
                "Умная ферма адского нароста до 5x5: сканирует область вокруг места включения, идёт к ближайшему созревшему наросту, "
                        + "ломает только созревшие и сажает обратно на песок душ. Камера поворачивается открыто. "
                        + "Включайте, стоя на ферме. Нарост берётся из хотбара или из инвентаря.",
                Category.PVE);
    }

    @Override
    protected void onEnable() {
        start = null;
        reset();
    }

    @Override
    protected void onDisable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        releaseKeys(mc);
        reset();
    }

    private void reset() {
        target = null;
        pendingPlant = null;
        actionTimer = 0;
        scanCool = 0;
        stuckCount = 0;
        stuckTimer = 0;
        lastPos = null;
        walking = false;
        blacklist.clear();
    }

    private void releaseKeys(MinecraftClient mc) {
        if (mc != null && mc.options != null) {
            mc.options.forwardKey.setPressed(false);
            mc.options.jumpKey.setPressed(false);
        }
    }

    private void note(MinecraftClient mc, String s) {
        if (!verbose.get() || mc.player == null) return;
        if (System.currentTimeMillis() - lastNote < 2500) return;
        lastNote = System.currentTimeMillis();
        mc.player.sendMessage(Text.literal("Auto Farm: " + s).formatted(Formatting.YELLOW), true);
    }

    // ---------- область и растения ----------

    private boolean inArea(BlockPos p) {
        if (start == null) return false;
        int n = size.getInt();
        int minX = start.getX() - n / 2, minZ = start.getZ() - n / 2;
        if (p.getX() < minX || p.getX() >= minX + n || p.getZ() < minZ || p.getZ() >= minZ + n) return false;
        double dx = p.getX() - start.getX(), dz = p.getZ() - start.getZ();
        return dx * dx + dz * dz <= radius.get() * radius.get();
    }

    private boolean isWart(BlockState st) {
        return st.isOf(Blocks.NETHER_WART);
    }

    private boolean mature(BlockState st) {
        if (isWart(st)) return st.get(NetherWartBlock.AGE) >= 3;
        if (otherCrops.get() && st.getBlock() instanceof CropBlock cb) return cb.isMature(st);
        return false;
    }

    private Item seedFor(BlockState st) {
        if (st.isOf(Blocks.WHEAT)) return Items.WHEAT_SEEDS;
        if (st.isOf(Blocks.CARROTS)) return Items.CARROT;
        if (st.isOf(Blocks.POTATOES)) return Items.POTATO;
        if (st.isOf(Blocks.BEETROOTS)) return Items.BEETROOT_SEEDS;
        return Items.NETHER_WART;
    }

    /** Пустая клетка на песке душ в области — сюда можно посадить нарост. */
    private boolean emptySoil(MinecraftClient mc, BlockPos p) {
        return mc.world.getBlockState(p).isAir() && mc.world.getBlockState(p.down()).isOf(Blocks.SOUL_SAND);
    }

    private boolean blocked(BlockPos p) {
        Long until = blacklist.get(p);
        if (until == null) return false;
        if (System.currentTimeMillis() > until) {
            blacklist.remove(p);
            return false;
        }
        return true;
    }

    private boolean valid(MinecraftClient mc, BlockPos p, boolean plant) {
        if (p == null || blocked(p) || !inArea(p)) return false;
        return plant ? emptySoil(mc, p) : mature(mc.world.getBlockState(p));
    }

    /** Ближайшая цель в области: созревший нарост или (если можно сажать) пустая клетка. */
    private BlockPos pick(MinecraftClient mc, ClientPlayerEntity player, boolean plant) {
        if (start == null) return null;
        int n = size.getInt();
        int minX = start.getX() - n / 2, minZ = start.getZ() - n / 2;
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        Vec3d me = player.getEntityPos();
        for (int x = minX; x < minX + n; x++) {
            for (int z = minZ; z < minZ + n; z++) {
                for (int y = start.getY() - 1; y <= start.getY() + 1; y++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (!valid(mc, p, plant)) continue;
                    double d = me.squaredDistanceTo(Vec3d.ofCenter(p));
                    if (d < bestD && canReach(mc, player, p)) {
                        bestD = d;
                        best = p;
                    }
                }
            }
        }
        return best;
    }

    // ---------- проходимость ----------

    private boolean solid(MinecraftClient mc, BlockPos p) {
        BlockState st = mc.world.getBlockState(p);
        return !st.getCollisionShape(mc.world, p).isEmpty();
    }

    /** Грубая проверка пути по прямой: нет стен в рост игрока, нет ям глубже 1 блока и лавы под ногами. */
    private boolean canReach(MinecraftClient mc, ClientPlayerEntity player, BlockPos goal) {
        try {
            Vec3d from = player.getEntityPos();
            Vec3d to = Vec3d.ofCenter(goal);
            double dx = to.x - from.x, dz = to.z - from.z;
            double dist = Math.sqrt(dx * dx + dz * dz);
            int steps = (int) Math.ceil(dist / 0.5);
            int feetY = MathHelper.floor(player.getY() + 0.01);
            for (int i = 1; i <= steps; i++) {
                double t = Math.min(1.0, i * 0.5 / Math.max(0.001, dist));
                BlockPos feet = new BlockPos(MathHelper.floor(from.x + dx * t), feetY, MathHelper.floor(from.z + dz * t));
                if (feet.equals(goal)) continue;
                boolean feetSolid = solid(mc, feet);
                boolean headSolid = solid(mc, feet.up());
                if (headSolid) return false;
                if (feetSolid && solid(mc, feet.up(2))) return false;
                BlockPos below = feet.down();
                if (!solid(mc, below)) {
                    if (!solid(mc, below.down())) return false;
                }
                if (mc.world.getBlockState(below).getFluidState().isIn(FluidTags.LAVA)) return false;
            }
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    // ---------- поворот и ходьба ----------

    private static float step(float cur, float want, float max) {
        float d = MathHelper.wrapDegrees(want - cur);
        if (d > max) d = max;
        if (d < -max) d = -max;
        return cur + d;
    }

    private void faceYaw(ClientPlayerEntity p, Vec3d at, float max) {
        double dx = at.x - p.getX(), dz = at.z - p.getZ();
        p.setYaw(step(p.getYaw(), (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0), max));
    }

    private void faceFull(ClientPlayerEntity p, Vec3d at, float max) {
        Vec3d eye = p.getEyePos();
        double dx = at.x - eye.x, dy = at.y - eye.y, dz = at.z - eye.z;
        double h = Math.sqrt(dx * dx + dz * dz);
        p.setYaw(step(p.getYaw(), (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0), max));
        p.setPitch(step(p.getPitch(), (float) -Math.toDegrees(Math.atan2(dy, h)), max));
    }

    private boolean inRange(ClientPlayerEntity p, BlockPos pos) {
        return p.getEyePos().squaredDistanceTo(Vec3d.ofCenter(pos)) <= (reach.get() - 0.3) * (reach.get() - 0.3);
    }

    /** Идёт к точке. Возвращает true, если дошёл (или цель недостижима и снята). */
    private boolean walkTo(MinecraftClient mc, ClientPlayerEntity player, Vec3d goal, double stop) {
        double dx = goal.x - player.getX(), dz = goal.z - player.getZ();
        if (Math.sqrt(dx * dx + dz * dz) <= stop) {
            releaseKeys(mc);
            walking = false;
            return true;
        }
        walking = true;
        faceYaw(player, goal, 35f);
        walkTick++;
        boolean press = (walkTick % 10) < Math.round(walkSpeed.get() * 10);
        mc.options.forwardKey.setPressed(press);
        mc.options.jumpKey.setPressed(player.horizontalCollision && player.isOnGround());

        if (antiStuck.get() && ++stuckTimer >= 15) {
            stuckTimer = 0;
            Vec3d now = player.getEntityPos();
            if (lastPos != null && now.squaredDistanceTo(lastPos.x, now.y, lastPos.z) < 0.04) {
                stuckCount++;
                if (stuckCount >= 3) {
                    if (target != null) blacklist.put(target, System.currentTimeMillis() + 15000);
                    note(mc, "застрял, цель пропущена");
                    target = null;
                    stuckCount = 0;
                    releaseKeys(mc);
                    walking = false;
                    return true;
                }
            } else {
                stuckCount = 0;
            }
            lastPos = now;
        }
        return false;
    }

    // ---------- инвентарь ----------

    private int hotbarSlot(PlayerInventory inv, Item item) {
        for (int i = 0; i < 9; i++) if (inv.getStack(i).isOf(item)) return i;
        return -1;
    }

    private int mainSlot(PlayerInventory inv, Item item) {
        for (int i = 9; i < 36; i++) if (inv.getStack(i).isOf(item)) return i;
        return -1;
    }

    private void selectSlot(MinecraftClient mc, PlayerInventory inv, int slot) {
        inv.setSelectedSlot(slot);
        if (mc.getNetworkHandler() != null) mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(slot));
    }

    /** Кладёт нужный предмет в руку. false — предмета нет или он ещё перекладывается. */
    private boolean equip(MinecraftClient mc, ClientPlayerEntity player, Item item) {
        PlayerInventory inv = player.getInventory();
        int hot = hotbarSlot(inv, item);
        if (hot >= 0) {
            if (inv.getSelectedSlot() != hot) selectSlot(mc, inv, hot);
            return true;
        }
        if (autoSeeds.get()) {
            int main = mainSlot(inv, item);
            if (main >= 0) {
                mc.interactionManager.clickSlot(0, main, inv.getSelectedSlot(), SlotActionType.SWAP, player);
                return false;
            }
        }
        return false;
    }

    private boolean hasItem(PlayerInventory inv, Item item) {
        return hotbarSlot(inv, item) >= 0 || (autoSeeds.get() && mainSlot(inv, item) >= 0);
    }

    // ---------- основной цикл ----------

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null || mc.interactionManager == null) return;
        if (mc.currentScreen != null || !player.isAlive() || player.isUsingItem()) {
            releaseKeys(mc);
            return;
        }
        try {
            run(mc, player);
        } catch (RuntimeException e) {
            releaseKeys(mc);
            note(mc, "ошибка: " + e.getClass().getSimpleName());
        }
    }

    private void run(MinecraftClient mc, ClientPlayerEntity player) {
        if (start == null) {
            start = player.getBlockPos();
            note(mc, "ферма " + size.getInt() + "x" + size.getInt() + " вокруг " + start.toShortString());
        }
        PlayerInventory inv = player.getInventory();
        if (invCheck.get() && inv.getEmptySlot() < 0) {
            releaseKeys(mc);
            player.sendMessage(Text.literal("Auto Farm: инвентарь полон, выключаю").formatted(Formatting.RED), true);
            setEnabled(false);
            return;
        }

        // идём к текущей цели, пока не в зоне досягаемости
        if (target != null) {
            if (!valid(mc, target, plantTarget) || ++targetAge > 200) {
                if (targetAge > 200) blacklist.put(target, System.currentTimeMillis() + 15000);
                target = null;
            } else if (!inRange(player, target)) {
                walkTo(mc, player, Vec3d.ofCenter(target), 0.6);
                return;
            } else if (walking) {
                releaseKeys(mc);
                walking = false;
            }
        }

        if (++actionTimer < delay.getInt()) return;
        actionTimer = 0;

        // посадка на только что сломанное место
        if (pendingPlant != null) {
            pendingWait++;
            BlockPos at = pendingPlant;
            if (!mc.world.getBlockState(at).isAir() || pendingWait > 12) {
                pendingPlant = null;
            } else if (emptySoil(mc, at) && replant.get()) {
                if (plant(mc, player, at, pendingItem)) pendingPlant = null;
                return;
            }
        }

        if (scanCool > 0) {
            scanCool -= Math.max(1, delay.getInt());
            if (scanCool > 0) return;
        }

        // 1) созревшее растение
        if (harvest.get()) {
            if (target == null || plantTarget || !smartTarget.get()) {
                BlockPos t = pick(mc, player, false);
                if (t != null) {
                    if (!t.equals(target)) targetAge = 0;
                    target = t;
                    plantTarget = false;
                }
            }
            if (target != null && !plantTarget) {
                if (!inRange(player, target)) return;
                BlockState st = mc.world.getBlockState(target);
                if (!mature(st)) {
                    target = null;
                    return;
                }
                if (look.get()) faceFull(player, Vec3d.ofCenter(target), 60f);
                pendingItem = seedFor(st);
                mc.interactionManager.attackBlock(target, Direction.UP);
                player.swingHand(Hand.MAIN_HAND);
                pendingPlant = target;
                pendingWait = 0;
                target = null;
                return;
            }
        }

        // 2) пустая клетка для посадки
        if (replant.get()) {
            if (!hasItem(inv, Items.NETHER_WART)) {
                note(mc, "нет адского нароста для посадки");
            } else {
                BlockPos t = (target != null && plantTarget && smartTarget.get()) ? target : pick(mc, player, true);
                if (t != null) {
                    if (!t.equals(target)) targetAge = 0;
                    target = t;
                    plantTarget = true;
                    if (!inRange(player, t)) return;
                    if (plant(mc, player, t, Items.NETHER_WART)) target = null;
                    return;
                }
            }
        }

        // 3) делать нечего: вернуться на старт и подождать
        target = null;
        releaseKeys(mc);
        if (returnStart.get()) {
            double dx = start.getX() + 0.5 - player.getX(), dz = start.getZ() + 0.5 - player.getZ();
            if (dx * dx + dz * dz > 1.0) {
                walkTo(mc, player, Vec3d.ofCenter(start), 0.5);
                return;
            }
        }
        scanCool = scanDelay.getInt();
        note(mc, "созревших растений нет, жду");
    }

    private boolean plant(MinecraftClient mc, ClientPlayerEntity player, BlockPos at, Item item) {
        if (item == null || !emptySoil(mc, at)) return false;
        if (!equip(mc, player, item)) {
            note(mc, "нет предмета для посадки: " + item.getName().getString());
            return false;
        }
        BlockPos soil = at.down();
        Vec3d top = Vec3d.ofCenter(soil).add(0, 0.5, 0);
        if (look.get()) faceFull(player, top, 60f);
        BlockHitResult hit = new BlockHitResult(top, Direction.UP, soil, false);
        ActionResult res = mc.interactionManager.interactBlock(player, Hand.MAIN_HAND, hit);
        if (res.isAccepted()) {
            player.swingHand(Hand.MAIN_HAND);
            return true;
        }
        note(mc, "посадка не удалась: " + res);
        return false;
    }
}

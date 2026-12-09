package com.moonbn.module;

import com.moonbn.module.impl.AimAssist;
import com.moonbn.module.impl.TotemCounter;
import com.moonbn.module.impl.ComboCounter;
import com.moonbn.module.impl.HitRange;
import com.moonbn.module.impl.KillCounter;
import com.moonbn.module.impl.CooldownHud;
import com.moonbn.module.impl.PvPInfo;
import com.moonbn.module.impl.PearlTracker;
import com.moonbn.module.impl.AutoInvis;
import com.moonbn.module.impl.AutoFarm;
import com.moonbn.module.impl.AutoFish;
import com.moonbn.module.impl.AutoSell;
import com.moonbn.module.impl.OreEsp;
import com.moonbn.module.impl.TargetAura;
import com.moonbn.module.impl.TargetAim;
import com.moonbn.module.impl.AutoClicker;
import com.moonbn.module.impl.HitSelect;
import com.moonbn.module.impl.WTap;
import com.moonbn.module.impl.STap;
import com.moonbn.module.impl.SprintReset;
import com.moonbn.module.impl.Criticals;
import com.moonbn.module.impl.Velocity;
import com.moonbn.module.impl.AutoShield;
import com.moonbn.module.impl.AutoEat;
import com.moonbn.module.impl.Teams;
import com.moonbn.module.impl.AntiBot;
import com.moonbn.module.impl.HitSound;
import com.moonbn.module.impl.KillEffect;
import com.moonbn.module.impl.TargetEsp;
import com.moonbn.module.impl.SmartChase;
import com.moonbn.module.impl.ConfigAuto;
import com.moonbn.module.impl.BlockOverlay;
import com.moonbn.module.impl.ChunkBorders;
import com.moonbn.module.impl.BlockInfo;
import com.moonbn.module.impl.DirectionHud;
import com.moonbn.module.impl.LowHealthWarning;
import com.moonbn.module.impl.DeathCoords;
import com.moonbn.module.impl.DurabilityAlert;
import com.moonbn.module.impl.CpsDisplay;
import com.moonbn.module.impl.KeyStrokes;
import com.moonbn.module.impl.SessionStats;
import com.moonbn.module.impl.AutoGG;
import com.moonbn.module.impl.AutoCommand;
import com.moonbn.module.impl.AutoMessage;
import com.moonbn.module.impl.ChinaHat;
import com.moonbn.module.impl.Breadcrumbs;
import com.moonbn.module.impl.SkeletonEsp;
import com.moonbn.module.impl.HealthEsp;
import com.moonbn.module.impl.OutlineEsp;
import com.moonbn.module.impl.SkinChanger;
import com.moonbn.module.impl.NoHurtCam;
import com.moonbn.module.impl.PlayerArrows;
import com.moonbn.module.impl.Trajectory;
import com.moonbn.module.impl.DamageText;
import com.moonbn.module.impl.AntiAfk;
import com.moonbn.module.impl.StaffOnline;
import com.moonbn.module.impl.ChatHelper;
import com.moonbn.module.impl.FpsBoost;
import com.moonbn.module.impl.EventTimer;
import com.moonbn.module.impl.HwAutoBuy;
import com.moonbn.module.impl.HwInfo;
import com.moonbn.module.impl.InventoryHud;
import com.moonbn.module.impl.HwNotices;
import com.moonbn.module.impl.Speed;
import com.moonbn.module.impl.Fly;
import com.moonbn.module.impl.Scaffold;
import com.moonbn.module.impl.AutoTool;
import com.moonbn.module.impl.ChestStealer;
import com.moonbn.module.impl.AutoRespawn;
import com.moonbn.module.impl.AutoAccept;
import com.moonbn.module.impl.AutoLeave;
import com.moonbn.module.impl.ArmorHud;
import com.moonbn.module.impl.AirParticles;
import com.moonbn.module.impl.AutoArmor;
import com.moonbn.module.impl.AutoCrystal;
import com.moonbn.module.impl.AutoSprint;
import com.moonbn.module.impl.AutoSwap;
import com.moonbn.module.impl.AutoTotem;
import com.moonbn.module.impl.ElytraBoost;
import com.moonbn.module.impl.Crosshair;
import com.moonbn.module.impl.Esp;
import com.moonbn.module.impl.Follow;
import com.moonbn.module.impl.Freecam;
import com.moonbn.module.impl.Friends;
import com.moonbn.module.impl.HitParticles;
import com.moonbn.module.impl.Hitmarker;
import com.moonbn.module.impl.KeybindList;
import com.moonbn.module.impl.MaceAura;
import com.moonbn.module.impl.Minimap;
import com.moonbn.module.impl.Nametags;
import com.moonbn.module.impl.Notifications;
import com.moonbn.module.impl.Spider;
import com.moonbn.module.impl.Fullbright;
import com.moonbn.module.impl.KillAura;
import com.moonbn.module.impl.SilentAim;
import com.moonbn.module.impl.ModuleList;
import com.moonbn.module.impl.PotionHud;
import com.moonbn.module.impl.TargetHud;
import com.moonbn.module.impl.Theme;
import com.moonbn.module.impl.Tracers;
import com.moonbn.module.impl.TriggerBot;
import com.moonbn.module.impl.Watermark;
import com.moonbn.module.impl.NoFire;
import com.moonbn.module.impl.LowFire;
import com.moonbn.module.impl.NoFog;
import com.moonbn.module.impl.LowFog;
import com.moonbn.module.impl.NoWeather;
import com.moonbn.module.impl.NoParticles;
import com.moonbn.module.impl.LowParticles;

import java.util.ArrayList;
import java.util.List;

public final class FeatureManager {
    private static final List<Feature> FEATURES = new ArrayList<>();

    private FeatureManager() {}

    public static void init() {
        FEATURES.clear();
        FEATURES.add(new KillAura());
        FEATURES.add(new SilentAim());
        FEATURES.add(new TriggerBot());
        FEATURES.add(new MaceAura());
        FEATURES.add(new AutoCrystal());
        FEATURES.add(new AimAssist());
        FEATURES.add(new Friends());
        FEATURES.add(new AutoTotem());
        FEATURES.add(new ElytraBoost());
        FEATURES.add(new AutoSprint());
        FEATURES.add(new AutoArmor());
        FEATURES.add(new AutoSwap());
FEATURES.add(new AutoSwapRadialMenu());
        FEATURES.add(new Spider());
        FEATURES.add(new Follow());
        FEATURES.add(new Speed());
        FEATURES.add(new Fly());
        FEATURES.add(new Scaffold());
        FEATURES.add(new AutoTool());
        FEATURES.add(new ChestStealer());
        FEATURES.add(new AutoRespawn());
        FEATURES.add(new AutoAccept());
        FEATURES.add(new AutoLeave());
        FEATURES.add(new Fullbright());
        FEATURES.add(new HitParticles());
FEATURES.add(new TargetHitParticles());
        FEATURES.add(new AirParticles());
        FEATURES.add(new Esp());
FEATURES.add(new TargetEsp());
        FEATURES.add(new NoFire());
        FEATURES.add(new LowFire());
        FEATURES.add(new NoFog());
        FEATURES.add(new LowFog());
        FEATURES.add(new NoWeather());
        FEATURES.add(new NoParticles());
        FEATURES.add(new LowParticles());
        // 1.21.11: отключено до переписывания 3D-рендера: Freecam
        FEATURES.add(new Minimap());
        FEATURES.add(new Notifications());
        FEATURES.add(new Nametags());
        FEATURES.add(new Tracers());
        FEATURES.add(new Hitmarker());
        FEATURES.add(new Crosshair());
        FEATURES.add(new Watermark());
        FEATURES.add(new KeybindList());
        FEATURES.add(new Theme());
        FEATURES.add(new TargetHud());
        FEATURES.add(new PotionHud());
        FEATURES.add(new ArmorHud());
        FEATURES.add(new ModuleList());
        FEATURES.add(new EventTimer());
        FEATURES.add(new HwAutoBuy());
        FEATURES.add(new HwInfo());
        FEATURES.add(new InventoryHud());
        FEATURES.add(new HwNotices());
        FEATURES.add(new FpsBoost());
        FEATURES.add(new PlayerArrows());
        FEATURES.add(new Trajectory());
        FEATURES.add(new DamageText());
        FEATURES.add(new AntiAfk());
        FEATURES.add(new StaffOnline());
        FEATURES.add(new ChatHelper());
        FEATURES.add(new TargetAura());
        FEATURES.add(new TargetAim());
        FEATURES.add(new AutoClicker());
        FEATURES.add(new HitSelect());
        FEATURES.add(new WTap());
        FEATURES.add(new STap());
        FEATURES.add(new SprintReset());
        FEATURES.add(new Criticals());
        FEATURES.add(new Velocity());
        FEATURES.add(new AutoShield());
        FEATURES.add(new AutoEat());
        FEATURES.add(new Teams());
        FEATURES.add(new AntiBot());
        FEATURES.add(new HitSound());
        FEATURES.add(new KillEffect());
        // 1.21.11: отключено до переписывания 3D-рендера: TargetEsp
        // 1.21.11: отключено до переписывания 3D-рендера: ChinaHat
        // 1.21.11: отключено до переписывания 3D-рендера: Breadcrumbs
        // 1.21.11: отключено до переписывания 3D-рендера: SkeletonEsp
        // 1.21.11: отключено до переписывания 3D-рендера: HealthEsp
        // 1.21.11: отключено до переписывания 3D-рендера: OutlineEsp
        FEATURES.add(new SkinChanger());
        // 1.21.11: отключено до переписывания 3D-рендера: NoHurtCam
        FEATURES.add(new CpsDisplay());
        FEATURES.add(new KeyStrokes());
        FEATURES.add(new SessionStats());
        FEATURES.add(new AutoGG());
        FEATURES.add(new AutoCommand());
        FEATURES.add(new AutoMessage());
        FEATURES.add(new SmartChase());
        FEATURES.add(new ConfigAuto());
        // 1.21.11: отключено до переписывания 3D-рендера: BlockOverlay
        // 1.21.11: отключено до переписывания 3D-рендера: ChunkBorders
        FEATURES.add(new BlockInfo());
        FEATURES.add(new DirectionHud());
        FEATURES.add(new LowHealthWarning());
        FEATURES.add(new DeathCoords());
        FEATURES.add(new DurabilityAlert());
        FEATURES.add(new AutoInvis());
        FEATURES.add(new AutoFarm());
        FEATURES.add(new AutoFish());
        FEATURES.add(new AutoSell());
        // 1.21.11: отключено до переписывания 3D-рендера: OreEsp
        FEATURES.add(new TotemCounter());
        FEATURES.add(new ComboCounter());
        FEATURES.add(new HitRange());
        FEATURES.add(new KillCounter());
        FEATURES.add(new CooldownHud());
        FEATURES.add(new PvPInfo());
        FEATURES.add(new PearlTracker());
    }

    public static Feature get(String id) {
        for (Feature f : FEATURES) {
            if (f.getId().equals(id)) return f;
        }
        return null;
    }

    public static List<Feature> all() {
        return FEATURES;
    }

    public static List<Feature> byCategory(Category category) {
        List<Feature> result = new ArrayList<>();
        for (Feature f : FEATURES) {
            if (f.getCategory() == category) result.add(f);
        }
        return result;
    }
}

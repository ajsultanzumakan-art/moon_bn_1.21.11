package com.moonbn.module.impl;

import com.moonbn.module.Category;
import com.moonbn.module.Feature;
import com.moonbn.module.setting.BooleanSetting;
import com.moonbn.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/**
 * Звук удара: при каждом твоём ударе играет выбранный звук, при убийстве может играть другой.
 * Звуки берутся из реестра игры по id, список можно посмотреть командой .звук список, прослушать: .звук 7.
 */
public class HitSound extends Feature {
    public static final String[][] SOUNDS = {
            {"Опыт", "entity.experience_orb.pickup"},
            {"Попадание стрелы по игроку", "entity.arrow.hit_player"},
            {"Новый уровень", "entity.player.levelup"},
            {"Наковальня", "block.anvil.land"},
            {"Попадание стрелы", "entity.arrow.hit"},
            {"Крит", "entity.player.attack.crit"},
            {"Сильный удар", "entity.player.attack.strong"},
            {"Отбрасывание", "entity.player.attack.knockback"},
            {"Колокол", "block.bell.use"},
            {"Нота: пинг", "block.note_block.pling"},
            {"Нота: колокольчик", "block.note_block.bell"},
            {"Нота: гитара", "block.note_block.guitar"},
            {"Нота: ксилофон", "block.note_block.xylophone"},
            {"Нота: бас", "block.note_block.bass"},
            {"Стекло", "block.glass.break"},
            {"Гром", "item.trident.thunder"},
            {"Фейерверк", "entity.firework_rocket.blast"},
            {"Телепорт эндермена", "entity.enderman.teleport"},
            {"Удар голема", "entity.iron_golem.attack"},
            {"Блок щитом", "item.shield.block"},
            {"Тотем", "item.totem.use"},
            {"Бутылочка опыта", "entity.experience_bottle.throw"},
            {"Подбор предмета", "entity.item.pickup"},
            {"Клик кнопки", "ui.button.click"},
    };

    private static LivingEntity watched;
    private static long watchedAt;

    private final NumberSetting sound = number("sound", "Звук удара (номер, список: .звук список)", 2, 1, SOUNDS.length, 1);
    private final NumberSetting killSound = number("killsound", "Звук убийства (0 = выключен, номер из списка)", 0, 0, SOUNDS.length, 1);
    private final NumberSetting pitch = number("pitch", "Высота звука", 1.2, 0.5, 2.0, 0.1);
    private final NumberSetting killPitch = number("killpitch", "Высота звука убийства", 1.0, 0.5, 2.0, 0.1);
    private final NumberSetting volume = number("volume", "Громкость", 0.8, 0.1, 1.0, 0.1);
    private final BooleanSetting varyPitch = bool("vary", "Слегка менять высоту, чтобы не надоедало", false);
    private final BooleanSetting onHit = bool("onhit", "Играть звук при каждом ударе", true);

    public HitSound() {
        super("hitsound", "Hit Sound",
                "Проигрывает выбранный звук при каждом твоём ударе, ручном или автоматическом, и отдельный звук при "
                        + "убийстве. Выбор из " + SOUNDS.length + " звуков: список командой .звук список, прослушать номер: "
                        + ".звук 7. Слышишь только ты.",
                Category.COMBAT);
    }

    /** Возвращает звук по номеру (с 1) или null, если такого нет в этой версии игры. */
    public static SoundEvent byIndex(int index) {
        if (index < 1 || index > SOUNDS.length) return null;
        Identifier id = Identifier.of("minecraft", SOUNDS[index - 1][1]);
        return Registries.SOUND_EVENT.get(id);
    }

    /** Проиграть звук по номеру (для прослушивания командой). Возвращает false, если звука нет. */
    public static boolean preview(int index, float pitch, float volume) {
        SoundEvent event = byIndex(index);
        if (event == null) return false;
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(event, pitch, volume));
        return true;
    }

    public static void onAttack(LivingEntity target) {
        HitSound self = Combat.feature("hitsound", HitSound.class);
        if (self == null || !self.isEnabled()) return;

        if (self.onHit.get()) {
            float p = (float) self.pitch.get();
            if (self.varyPitch.get()) p += (float) ((Math.random() - 0.5) * 0.3);
            preview(self.sound.getInt(), p, (float) self.volume.get());
        }
        if (self.killSound.getInt() > 0 && target != null) {
            watched = target;
            watchedAt = System.currentTimeMillis();
        }
    }

    @Override
    public void onTick(MinecraftClient mc) {
        LivingEntity t = watched;
        if (t == null) return;
        if (System.currentTimeMillis() - watchedAt > 3000) {
            watched = null;
            return;
        }
        if (t.isAlive() && t.getHealth() > 0.0f && !t.isRemoved()) return;
        watched = null;
        if (killSound.getInt() > 0) preview(killSound.getInt(), (float) killPitch.get(), (float) volume.get());
    }
}

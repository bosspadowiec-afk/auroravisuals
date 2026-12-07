package pl.aurora.client.modules;

import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import pl.aurora.client.module.Category;
import pl.aurora.client.module.Module;
import pl.aurora.client.module.ModuleManager;
import pl.aurora.client.setting.Setting;
import pl.aurora.client.util.Combat;
import pl.aurora.client.util.Effects3D;
import pl.aurora.client.util.Notifications;

import java.util.Random;

/** 6 modułów efektów: uderzenia (duszek!), dźwięki, zabójstwa (Kosiarz!), powiadomienia. */
public final class EffectModules {
    private EffectModules() {}

    private static final Random RND = new Random();

    public static void register() {
        ModuleManager.add(new HitEffects());
        ModuleManager.add(new HitSound());
        ModuleManager.add(new CritParticles());
        ModuleManager.add(new KillEffects());
        ModuleManager.add(new KillSound());
        ModuleManager.add(new KillNotify());
    }

    static void play(SoundEvent s, float pitch, float volume) {
        net.minecraft.client.MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(s, pitch, volume));
    }

    // =====================================================================

    public static class HitEffects extends Module {
        final Setting.Mode mode = add(new Setting.Mode("Efekt", "Duszek", "Duszek", "Serca", "Iskry", "Dusze", "Totem", "Gwiazdki", "Losowy"));
        final Setting.Num amount = add(new Setting.Num("Ilość", 8, 1, 30, 1));
        final Setting.Num ghostSize = add(new Setting.Num("Rozmiar duszka", 1, 0.5, 2, 0.1));
        public HitEffects() { super("HitEffects", "Efekt przy uderzeniu gracza (np. duszek)", Category.EFFECTS); }
        @Override public String suffix() { return mode.get(); }

        @Override public void onAttack(LivingEntity t) {
            String m = mode.get();
            if (m.equals("Losowy")) m = mode.modes.get(RND.nextInt(mode.modes.size() - 1));
            Vec3d p = Combat.center(t);
            switch (m) {
                case "Duszek" -> {
                    Effects3D.add(new Effects3D.Ghost(p.add((RND.nextDouble() - 0.5) * 0.4, 0, (RND.nextDouble() - 0.5) * 0.4), ghostSize.f()));
                    Effects3D.Particles.burst(ParticleTypes.CLOUD, p, 3, 0.05);
                }
                case "Serca" -> Effects3D.Particles.burst(ParticleTypes.HEART, p.add(0, 0.4, 0), amount.i() / 2 + 1, 0.3);
                case "Iskry" -> Effects3D.Particles.burst(ParticleTypes.ELECTRIC_SPARK, p, amount.i(), 0.5);
                case "Dusze" -> Effects3D.Particles.burst(ParticleTypes.SOUL, p, amount.i() / 2 + 1, 0.1);
                case "Totem" -> Effects3D.Particles.burst(ParticleTypes.TOTEM_OF_UNDYING, p, amount.i() * 2, 0.6);
                case "Gwiazdki" -> Effects3D.Particles.burst(ParticleTypes.END_ROD, p, amount.i(), 0.25);
                default -> {}
            }
        }
    }

    public static class HitSound extends Module {
        final Setting.Mode sound = add(new Setting.Mode("Dźwięk", "Klik", "Klik", "Kryt", "Dzwonek", "Exp"));
        final Setting.Num volume = add(new Setting.Num("Głośność", 0.8, 0.1, 1.0, 0.05));
        public HitSound() { super("HitSound", "Dźwięk przy trafieniu", Category.EFFECTS); }
        @Override public String suffix() { return sound.get(); }
        @Override public void onAttack(LivingEntity t) {
            SoundEvent s = switch (sound.get()) {
                case "Kryt" -> SoundEvents.ENTITY_PLAYER_ATTACK_CRIT;
                case "Dzwonek" -> SoundEvents.BLOCK_AMETHYST_BLOCK_HIT;
                case "Exp" -> SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;
                default -> SoundEvents.ENTITY_ARROW_HIT_PLAYER;
            };
            play(s, 0.9f + RND.nextFloat() * 0.3f, volume.f());
        }
    }

    public static class CritParticles extends Module {
        final Setting.Num mult = add(new Setting.Num("Ilość", 10, 2, 40, 1));
        final Setting.Bool magic = add(new Setting.Bool("Magiczne", true));
        public CritParticles() { super("CritParticles", "Cząsteczki krytyka przy każdym hicie", Category.EFFECTS); }
        @Override public void onAttack(LivingEntity t) {
            Vec3d p = Combat.center(t);
            Effects3D.Particles.burst(ParticleTypes.CRIT, p, mult.i(), 0.6);
            if (magic.on()) Effects3D.Particles.burst(ParticleTypes.ENCHANTED_HIT, p, mult.i(), 0.6);
        }
    }

    public static class KillEffects extends Module {
        final Setting.Mode mode = add(new Setting.Mode("Efekt", "Kosiarz", "Kosiarz", "Piorun", "Krew", "Duszek", "Fajerwerki", "Totem", "Fala", "Losowy"));
        final Setting.Bool onlyPlayers = add(new Setting.Bool("Tylko gracze", false));
        public KillEffects() { super("KillEffects", "Efekt po zabiciu przeciwnika (np. Kosiarz)", Category.EFFECTS); }
        @Override public String suffix() { return mode.get(); }

        @Override public void onKill(LivingEntity v) {
            if (onlyPlayers.on() && !(v instanceof net.minecraft.entity.player.PlayerEntity)) return;
            String m = mode.get();
            if (m.equals("Losowy")) m = mode.modes.get(RND.nextInt(mode.modes.size() - 1));
            Vec3d feet = v.getPos(), mid = Combat.center(v);
            switch (m) {
                case "Kosiarz" -> {
                    Effects3D.add(new Effects3D.Reaper(feet));
                    play(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 0.6f, 1f);
                }
                case "Piorun" -> {
                    if (mc.world != null) {
                        LightningEntity bolt = new LightningEntity(EntityType.LIGHTNING_BOLT, mc.world);
                        bolt.refreshPositionAfterTeleport(feet.x, feet.y, feet.z);
                        bolt.setCosmetic(true);
                        mc.world.addEntity(bolt);
                    }
                }
                case "Krew" -> {
                    Effects3D.Particles.blood(mid, 70);
                    Effects3D.add(new Effects3D.Skull(mid.add(0, 0.8, 0)));
                }
                case "Duszek" -> {
                    Effects3D.add(new Effects3D.Ghost(mid, 2.2f));
                    Effects3D.Particles.burst(ParticleTypes.SOUL, mid, 15, 0.15);
                }
                case "Fajerwerki" -> {
                    Effects3D.Particles.burst(ParticleTypes.FIREWORK, mid.add(0, 1, 0), 80, 0.6);
                    play(SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, 1f, 1f);
                }
                case "Totem" -> {
                    Effects3D.Particles.burst(ParticleTypes.TOTEM_OF_UNDYING, mid, 90, 0.9);
                    play(SoundEvents.ITEM_TOTEM_USE, 1.2f, 0.5f);
                }
                case "Fala" -> {
                    Effects3D.add(new Effects3D.Shockwave(feet));
                    Effects3D.Particles.burst(ParticleTypes.SONIC_BOOM, mid, 1, 0);
                }
                default -> {}
            }
        }
    }

    public static class KillSound extends Module {
        final Setting.Mode sound = add(new Setting.Mode("Dźwięk", "Level up", "Level up", "Dzwonek", "Exp", "Wyzwanie", "Grzmot", "Totem"));
        final Setting.Num volume = add(new Setting.Num("Głośność", 0.8, 0.1, 1.0, 0.05));
        public KillSound() { super("KillSound", "Dźwięk po zabójstwie", Category.EFFECTS); }
        @Override public String suffix() { return sound.get(); }
        @Override public void onKill(LivingEntity v) {
            SoundEvent s = switch (sound.get()) {
                case "Dzwonek" -> SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME;
                case "Exp" -> SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;
                case "Wyzwanie" -> SoundEvents.UI_TOAST_CHALLENGE_COMPLETE;
                case "Grzmot" -> SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER;
                case "Totem" -> SoundEvents.ITEM_TOTEM_USE;
                default -> SoundEvents.ENTITY_PLAYER_LEVELUP;
            };
            play(s, 1f, volume.f());
        }
    }

    public static class KillNotify extends Module {
        final Setting.Bool chat = add(new Setting.Bool("Na czacie", false));
        public KillNotify() { super("KillNotify", "Powiadomienie o zabójstwie i serii", Category.EFFECTS); }
        @Override public void onKill(LivingEntity v) {
            String name = v.getName().getString();
            Notifications.push("Zabójstwo!", "Zabiłeś " + name + " (seria " + Combat.streak + ")", true);
            if (chat.on() && mc.inGameHud != null)
                mc.inGameHud.getChatHud().addMessage(Text.literal("§d[Aurora] §fZabiłeś §c" + name + " §7(seria " + Combat.streak + ")"));
        }
    }
}

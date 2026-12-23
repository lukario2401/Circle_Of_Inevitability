package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hanged_man;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.PathwayAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pathway_fx.FerryManFx;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.ConjuredArmor;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Key 7, Fallen Angel: the Dark Angel Form, Awaken Depravity, Monsters of Darkness, Divine Grazing and its Grazed Power.
 */
final class HangedManPathwayFallen {

    private HangedManPathwayFallen() {}

    // Dark Angel Form (Dark Angel 1): cast again to end it, free
    static final int FORM_SEQUENCE = HangedManPathway.DARK_ANGEL;
    static final int FORM_COST = 25000;
    static final int FORM_COOLDOWN = 600;
    static final int FORM_TICKS = 1200;
    static final float FORM_CUT = 0.3f;                      // the shadow armor takes 30% off every hit
    static final double FORM_AURA = 8.0;                     // enemies this close lose their good effects each second
    static final String FORM_ARMOR = "dark_angel_form";
    static final String FORM_UNTIL = "dark_angel_form_until";
    static final String FORM_WINGS = "dark_angel_form_wings";

    // Awaken Depravity (Hanged Man 0)
    static final int DEPRAVITY_SEQUENCE = HangedManPathway.HANGED_MAN;
    static final int DEPRAVITY_COST = 60000;
    static final int DEPRAVITY_COOLDOWN = 1800;
    static final double DEPRAVITY_RADIUS = 48.0;
    static final int DEPRAVITY_TICKS = 300;
    static final int DEPRAVITY_MADNESS = 5;
    static final int DEPRAVITY_CURSES = 3;                    // bad effects each player gets

    // Monsters of Darkness (Hanged Man 0)
    static final int MONSTERS_SEQUENCE = HangedManPathway.HANGED_MAN;
    static final int MONSTERS_COST = 50000;
    static final int MONSTERS_COOLDOWN = 1800;
    static final int MONSTERS_TICKS = 1200;
    static final int MONSTERS_COUNT = 4;
    static final int MONSTERS_RETURN = 200;                   // a fallen monster rises again this long after
    static final String MONSTER_OF = "dark_angel_monster_of";
    static final String MONSTERS_UNTIL = "dark_angel_monsters_until";

    // Divine Grazing (Hanged Man 0) and Grazed Power
    static final int GRAZING_SEQUENCE = HangedManPathway.HANGED_MAN;
    static final int GRAZING_COST = 40000;
    static final int GRAZING_COOLDOWN = 1200;
    static final double GRAZING_RANGE = 24.0;
    static final float GRAZING_WOUND = 0.1f;                  // tearing it out takes this share of its max health
    static final int GRAZED_COOLDOWN = 100;
    static final float GRAZED_COST_MULTIPLIER = 1f;           // its own price (luka: no extra cost on grazed powers)
    static final String GRAZED = "dark_angel_grazed";        // "Pathway|key"

    // =========================
    // Dark Angel Form
    // =========================

    static boolean inForm(Player player) {
        return HangedManPathway.isActive(player, FORM_UNTIL);
    }

    static AbilityWheel.Result darkAngelForm(ServerPlayer player, ServerLevel sl) {
        if (inForm(player)) {
            endForm(player, sl);
            return AbilityWheel.Result.FREE;
        }
        player.getPersistentData().putLong(FORM_UNTIL, sl.getGameTime() + FORM_TICKS);
        Flight.grant(player, FORM_TICKS);
        ConjuredArmor.of(FORM_ARMOR).lasts(FORM_TICKS).cut(FORM_CUT).wear(player);
        FerryManFx.wings(sl, player, FORM_TICKS, FORM_WINGS, 0xFF2A1438);
        HangedManPathwayFx.form(sl, player);
        return AbilityWheel.Result.DONE;
    }

    static void endForm(ServerPlayer player, ServerLevel sl) {
        player.getPersistentData().remove(FORM_UNTIL);
        if (Flight.has(player)) Flight.end(player);
        ConjuredArmor.takeOff(player, FORM_ARMOR);
        FerryManFx.foldWings(sl, player, FORM_WINGS);
    }

    /** Once a second in the form: enemies near lose every good effect. */
    static void secondTick(ServerPlayer player, ServerLevel sl) {
        if (!inForm(player)) return;
        for (LivingEntity enemy : Spells.enemiesAround(player, sl, player.position(), FORM_AURA)) {
            List<Holder<MobEffect>> good = new ArrayList<>();
            for (MobEffectInstance effect : enemy.getActiveEffects()) {
                if (effect.getEffect().value().isBeneficial()) good.add(effect.getEffect());
            }
            for (Holder<MobEffect> effect : good) enemy.removeEffect(effect);
            if (!good.isEmpty()) HangedManPathwayFx.stripped(sl, enemy);
        }
        HangedManPathwayFx.formAura(sl, player, FORM_AURA);
    }

    // =========================
    // Awaken Depravity
    // =========================

    private static final List<Holder<MobEffect>> CURSES = List.of(MobEffects.NAUSEA, MobEffects.WEAKNESS, MobEffects.SLOWNESS,
            MobEffects.BLINDNESS, MobEffects.HUNGER, MobEffects.POISON, MobEffects.MINING_FATIGUE);

    static AbilityWheel.Result awakenDepravity(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> enemies = Spells.enemiesAround(player, sl, player.position(), DEPRAVITY_RADIUS);
        if (enemies.isEmpty()) {
            Spells.tell(player, Component.literal("There is no one here to fall."));
            return AbilityWheel.Result.REFUSED;
        }
        List<LivingEntity> mobs = new ArrayList<>();
        for (LivingEntity enemy : enemies) {
            if (enemy instanceof Mob) {
                mobs.add(enemy);
            } else {
                List<Holder<MobEffect>> curses = new ArrayList<>(CURSES);
                java.util.Collections.shuffle(curses, new java.util.Random(sl.getRandom().nextLong()));
                for (int i = 0; i < DEPRAVITY_CURSES; i++) enemy.addEffect(new MobEffectInstance(curses.get(i), DEPRAVITY_TICKS, 0));
            }
            Madness.add(player, enemy, DEPRAVITY_MADNESS);
            HangedManPathwayFx.depraved(sl, enemy);
        }
        Taunt.brawl(mobs, DEPRAVITY_TICKS, sl.getRandom());
        HangedManPathwayFx.awakenDepravity(sl, player, DEPRAVITY_RADIUS);
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Monsters of Darkness
    // =========================

    static AbilityWheel.Result monstersOfDarkness(ServerPlayer player, ServerLevel sl) {
        player.getPersistentData().putLong(MONSTERS_UNTIL, sl.getGameTime() + MONSTERS_TICKS);
        for (int i = 0; i < MONSTERS_COUNT; i++) {
            double angle = i * Math.PI * 2 / MONSTERS_COUNT;
            monster(player, sl, player.position().add(Math.cos(angle) * 2.5, 0, Math.sin(angle) * 2.5));
        }
        return AbilityWheel.Result.DONE;
    }

    private static Mob monster(ServerPlayer player, ServerLevel sl, Vec3 near) {
        long left = player.getPersistentData().getLongOr(MONSTERS_UNTIL, 0L) - sl.getGameTime();
        if (left <= 20) return null;
        Vec3 feet = Spells.groundNear(player, sl, near, 4);
        if (feet == null) return null;
        Mob monster = Marionette.spawnSummon(EntityTypes.WITHER_SKELETON, player, sl, feet, player.getYRot(), (int) left);
        if (monster == null) return null;
        monster.getPersistentData().putString(MONSTER_OF, player.getUUID().toString());
        monster.setCustomName(Component.literal("Monster of Darkness"));
        monster.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, (int) left, 1, false, false));
        HangedManPathwayFx.monsterRises(sl, monster);
        return monster;
    }

    /** A Monster of Darkness that falls while the cast lasts rises again beside its master. */
    static void died(LivingDeathEvent event) {
        String owner = event.getEntity().getPersistentData().getStringOr(MONSTER_OF, "");
        if (owner.isEmpty() || !(event.getEntity().level() instanceof ServerLevel sl)) return;
        HangedManPathwayFx.monsterFalls(sl, event.getEntity());
        Later.run(sl, MONSTERS_RETURN, () -> {
            if (sl.getEntity(UUID.fromString(owner)) instanceof ServerPlayer player && player.isAlive()
                    && HangedManPathway.isActive(player, MONSTERS_UNTIL)) {
                monster(player, sl, player.position().add(1.5, 0, 1.5));
            }
        });
    }

    // =========================
    // Divine Grazing and Grazed Power
    // =========================

    static AbilityWheel.Result divineGrazing(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, GRAZING_RANGE);
        if (target == null || !Beyonders.isBeyonder(target)) {
            Spells.tell(player, Component.literal("Look at a Beyonder to graze."));
            return AbilityWheel.Result.REFUSED;
        }
        PathwayAbilities.Ability ability = Beyonders.randomTakeable(target, sl.getRandom(), null);
        if (ability == null) {
            Spells.tell(player, Component.literal("It has nothing you could take."));
            return AbilityWheel.Result.REFUSED;
        }
        player.getPersistentData().putString(GRAZED, ability.pathway() + "|" + ability.key());
        Spells.strikeTrue(player, target, target.getMaxHealth() * GRAZING_WOUND);
        HangedManPathwayFx.divineGrazing(sl, player, target);
        Spells.tell(player, Component.literal("You grazed " + ability.name() + " (" + ability.pathway() + "). Grazed Power casts it."));
        return AbilityWheel.Result.DONE;
    }

    static PathwayAbilities.Ability grazed(Player player) {
        String[] parts = player.getPersistentData().getStringOr(GRAZED, "").split("\\|");
        if (parts.length != 2) return null;
        try {
            return PathwayAbilities.of(parts[0], Integer.parseInt(parts[1]));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    static AbilityWheel.Result grazedPower(ServerPlayer player, ServerLevel sl) {
        PathwayAbilities.Ability ability = grazed(player);
        if (ability == null) {
            Spells.tell(player, Component.literal("You have grazed nothing yet. Use Divine Grazing on a Beyonder."));
            return AbilityWheel.Result.REFUSED;
        }
        boolean wentOff = Beyonder.castUnbound(player, GRAZED_COST_MULTIPLIER, () -> ability.cast().run(player, sl, sl));
        if (!wentOff) return AbilityWheel.Result.REFUSED;
        HangedManPathwayFx.grazedCast(sl, player);
        return AbilityWheel.Result.FREE;                       // castUnbound already took its price
    }

    static void clearState(Player player) {
        if (player instanceof ServerPlayer sp && player.level() instanceof ServerLevel sl && inForm(player)) endForm(sp, sl);
        player.getPersistentData().remove(FORM_UNTIL);
        player.getPersistentData().remove(MONSTERS_UNTIL);
    }
}

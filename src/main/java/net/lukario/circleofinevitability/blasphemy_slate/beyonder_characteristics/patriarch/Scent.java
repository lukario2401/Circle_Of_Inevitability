package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.*;

/**
 * The scents of a Hedonist, one entry each. A new one is one line in ALL (and an icon scent_<id>, a model "scent_<id>"): it shows up
 * in the list by itself. breathe runs every 5 ticks for everyone in the cloud ('ticks' = how long they have been in it); once
 * once runs for each the first time they are in it.
 */
record Scent(String id, String name, Item flower, String description, Breath breathe) {

    interface Breath {
        void breathe(ServerPlayer caster, ServerLevel sl, LivingEntity one, boolean friend, int ticks);
    }

    static final List<Scent> ALL = List.of(
            new Scent("sleeping_gas", "Sleeping Gas", Items.AZURE_BLUET, "Takes an azure bluet. Whoever breathes it for 3 seconds sleeps until struck, and wakes weak.", Scent::sleepingGas),
            new Scent("smelling_salts", "Smelling Salts", Items.ALLIUM, "Takes an allium. Friends wake and lose sleep, desires and weakness. Enemies sneeze and break off what they cast.", Scent::smellingSalts),
            new Scent("truth_serum", "Truth Serum", Items.LILY_OF_THE_VALLEY, "Takes a lily of the valley. For 30 seconds they hide nothing: you are told who they are and what they mean to do.", Scent::truthSerum),
            new Scent("perfume", "Perfume", Items.PEONY, "Takes a peony. For 5 minutes your Infatuation is stronger and monsters notice you only from close by.", Scent::perfume),
            new Scent("nectar", "Nectar", Items.SUNFLOWER, "Takes a sunflower. Friends heal 4 hearts and are no longer hungry.", Scent::nectar));

    static final Map<UUID, Long> PERFUMED = new HashMap<>();
    /** Whoever Truth Serum has: who is told, and until when. */
    static final Map<UUID, Truth> TRUTHFUL = new HashMap<>();

    record Truth(LivingEntity who, ServerPlayer caster, long until, LivingEntity[] told) {}

    private static void sleepingGas(ServerPlayer caster, ServerLevel sl, LivingEntity one, boolean friend, int ticks) {
        if (friend || ticks != 60) return;
        int sleep = one instanceof Player ? 40 : 120;
        if (Slumber.put(one, sleep, Slumber.Kind.SLEEP))
            one.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, sleep + 200, 0), caster);
    }

    private static void smellingSalts(ServerPlayer caster, ServerLevel sl, LivingEntity one, boolean friend, int ticks) {
        if (ticks != 5) return;
        if (friend) {
            Slumber.wake(one);
            Craving.clear(one);
            one.removeEffect(MobEffects.NAUSEA);
            one.removeEffect(MobEffects.WEAKNESS);
            one.removeEffect(MobEffects.BLINDNESS);
        } else {
            Silence.apply(one, 20);
            if (one instanceof Mob mob) mob.stopUsingItem();
            one.stopUsingItem();
        }
    }

    private static void truthSerum(ServerPlayer caster, ServerLevel sl, LivingEntity one, boolean friend, int ticks) {
        if (friend || ticks != 5) return;
        TRUTHFUL.put(one.getUUID(), new Truth(one, caster, sl.getGameTime() + 600, new LivingEntity[]{one instanceof Mob mob ? mob.getTarget() : null}));
        Unnoticed.end(one);
        one.removeEffect(MobEffects.INVISIBILITY);
        Spells.tell(caster, Component.literal(truthOf(one, sl)));
    }

    static String truthOf(LivingEntity one, ServerLevel sl) {
        String name = one.getName().getString();
        if (one instanceof Player player) {
            StringBuilder told = new StringBuilder(name + ": " + SoulCore.getPathway(player) + ", Sequence " + SoulCore.getSequence(player));
            String casts = String.join(", ", Casts.near(sl, player.position(), 64, 2400).stream()
                    .filter(cast -> cast.caster().equals(player.getUUID())).map(Casts.Cast::name).limit(3).toList());
            if (!casts.isEmpty()) told.append(". Last cast: ").append(casts);
            return told.toString();
        }
        String who = Beyonders.isBeyonder(one) ? " (" + Beyonders.describe(one) + ")" : "";
        LivingEntity next = one instanceof Mob mob ? mob.getTarget() : null;
        String with = one.getMainHandItem().isEmpty() ? "bare hands" : one.getMainHandItem().getHoverName().getString();
        return name + who + (next == null ? " means to strike nobody." : " will strike " + next.getName().getString() + " next, with " + with + ".");
    }

    /** Once a second: whoever had the serum still hides nothing, and a mob that picks somebody new says so. */
    static void second() {
        for (Iterator<Truth> all = TRUTHFUL.values().iterator(); all.hasNext(); ) {
            Truth truth = all.next();
            LivingEntity who = truth.who();
            if (who.isRemoved() || !who.isAlive() || !(who.level() instanceof ServerLevel sl) || sl.getGameTime() > truth.until()) {
                all.remove();
                continue;
            }
            Unnoticed.end(who);
            who.removeEffect(MobEffects.INVISIBILITY);
            if (who instanceof Mob mob && mob.getTarget() != null && mob.getTarget() != truth.told()[0]) {
                truth.told()[0] = mob.getTarget();
                Spells.tell(truth.caster(), Component.literal(truthOf(who, sl)));
            }
        }
    }

    private static void perfume(ServerPlayer caster, ServerLevel sl, LivingEntity one, boolean friend, int ticks) {}

    private static void nectar(ServerPlayer caster, ServerLevel sl, LivingEntity one, boolean friend, int ticks) {
        if (!friend) return;
        if (ticks % 20 == 5 && ticks < 80) one.heal(2f);
        if (ticks == 5) {
            if (one instanceof Player player) player.getFoodData().eat(20, 0.3f);
            OwnDesire.feed(caster, Patriarch.HEDONIST, 15);
        }
    }
}

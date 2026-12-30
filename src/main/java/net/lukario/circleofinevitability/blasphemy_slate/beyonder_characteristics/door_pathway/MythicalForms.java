package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Feud;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.GiantForm;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Mythical Form: you show what you are, and each form keeps what the one before it could do. It lasts until you end it or your bar is empty.
 * What a form does in a second is in second(): a new one is one more line there. Its looks: FormsFx.form.
 */
final class MythicalForms {

    static final float TAKEN = .7f, SLOWLY = .025f, WALKS = .05f, KEEPS = 2 / 3f;
    static final int KEYHOLES = 4, LOCKS = 5, RENEW = 10, AGAIN = 3;
    static final double SHOOTS = 32, HEARS = 64, MADDENS = 24, PINS = 16, UNLOCKS = 48;
    private static final double LOOKED_AT = Math.cos(Math.toRadians(25));

    private static final class Worn {
        final LivingEntity who;
        final int sequence;
        int seconds, blows;

        Worn(LivingEntity who, int sequence) {
            this.who = who;
            this.sequence = sequence;
        }
    }

    private static final Map<UUID, Worn> WORN = new HashMap<>();

    private MythicalForms() {}

    /** Whoever stands there as this Sequence or a stronger one. */
    static boolean is(LivingEntity who, int sequence) {
        Worn worn = WORN.isEmpty() ? null : WORN.get(who.getUUID());
        return worn != null && worn.sequence <= sequence;
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (is(player, 4)) {
            GiantForm.end(player);
            return AbilityWheel.Result.FREE;
        }
        grows(player, sl);
        return AbilityWheel.Result.DONE;
    }

    private static String tag(LivingEntity who) { return Space.tag("form", who); }

    /** For a creature too. */
    static void grows(LivingEntity who, ServerLevel sl) {
        int sequence = Math.min(4, DoorPathway.sequenceOf(who));
        double scale = FormsFx.height(sequence) / 1.8;
        Worn worn = new Worn(who, sequence);
        GiantForm.of(scale).reach(Math.min(7, scale)).stepHeight(scale > 4 ? 2 : 1).hidesBody().everySecond((giant, madness) -> second(worn)).onEnd((giant, why) -> ends(worn)).grow(who);
        WORN.put(who.getUUID(), worn);
        FormsFx.form(Eyes.all(sl), who, sequence, (RENEW + 1) * 20, tag(who));
        if (who instanceof ServerPlayer player) flies(player);
    }

    private static void ends(Worn worn) {
        if (!WORN.remove(worn.who.getUUID(), worn)) return;
        if (worn.who.level() instanceof ServerLevel sl) FormsFx.formEnds(Eyes.all(sl), worn.who, worn.sequence, tag(worn.who));
        if (!(worn.who instanceof ServerPlayer player)) return;
        player.getAbilities().setFlyingSpeed(WALKS);
        player.onUpdateAbilities();
        Flight.end(player);
        net.lukario.circleofinevitability.status.FallGuard.protect(player, 200);
    }

    private static void flies(ServerPlayer player) {
        Flight.grant(player, 40);
        if (Changes.isSymbols(player) || Wander.isAmongStars(player) || player.getAbilities().getFlyingSpeed() == SLOWLY) return;
        player.getAbilities().setFlyingSpeed(SLOWLY);
        player.onUpdateAbilities();
    }

    // ---------- each second ----------

    private static void second(Worn worn) {
        LivingEntity you = worn.who;
        if (!(you.level() instanceof ServerLevel sl)) return;
        worn.seconds++;
        if (you instanceof ServerPlayer player) {
            if (!Spells.paySpirituality(player, Spells.spiritualityRegenOf(player) * 20 * KEEPS)) {
                player.sendOverlayMessage(Component.literal("Your spirituality is gone, and so is your form."));
                GiantForm.end(player);
                return;
            }
            flies(player);
        }
        if (worn.seconds % RENEW == 0) {
            Eyes.all(sl).clear(you, tag(you));
            FormsFx.formLook(Eyes.all(sl), you, worn.sequence, true, (RENEW + 1) * 20, tag(you));
        }
        if (worn.sequence <= 3) {
            if (worn.seconds % KEYHOLES == 0) shoots(worn, sl);
            if (you instanceof ServerPlayer player) hears(player, sl);
        }
        if (worn.sequence <= 2) maddens(you, sl);
        if (worn.sequence <= 1) for (LivingEntity one : Spells.enemiesAround(you, sl, you.position(), PINS)) pins(one);
        if (worn.sequence == 0 && worn.seconds % LOCKS == 0) for (LivingEntity one : Spells.enemiesAround(you, sl, you.position(), UNLOCKS)) DoorLocks.openNext(you, one);
    }

    /** A Door of the mantle opens, and what comes out of it is a Keyhole: three from Sequence 2 on. */
    private static void shoots(Worn worn, ServerLevel sl) {
        LivingEntity you = worn.who;
        List<LivingEntity> near = new ArrayList<>(Spells.enemiesAround(you, sl, you.position(), SHOOTS));
        near.removeIf(one -> !you.hasLineOfSight(one));
        near.sort(java.util.Comparator.comparingDouble(you::distanceToSqr));
        if (near.isEmpty()) return;
        int many = worn.sequence <= 2 ? 3 : 1;
        FormsFx.mantleOpens(Eyes.all(sl), you);
        for (int i = 0; i < many; i++) {
            LivingEntity target = near.get(i % near.size());
            Later.run(sl, FormsFx.MANTLE_OPEN + i * 3, () -> {
                if (!is(you, 3) || !target.isAlive() || target.level() != sl) return;
                Vec3 from = FormsFx.mantleDoor(you);
                DoorsFx.keyhole(Eyes.all(sl), from, target.getBoundingBox().getCenter(), DoorsFx.Rides.NOTHING);
                Keyhole.hits(you, target, from, DoorGrowth.KEYHOLE.floatAt(worn.sequence), DoorsFx.Rides.NOTHING, false);
            });
        }
    }

    /** What moves is heard, through every wall. */
    private static void hears(ServerPlayer you, ServerLevel sl) {
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, you.getBoundingBox().inflate(HEARS), one -> one != you && one.isAlive() && !one.isSpectator()))
            if (one.getKnownMovement().horizontalDistanceSqr() > .001 && !KeptSecrets.hiddenFrom(you, one)) EntitySight.show(you, one, 25);
    }

    /** Creatures that look at you lose their mind: they fall upon each other, or run. */
    private static void maddens(LivingEntity you, ServerLevel sl) {
        Vec3 middle = you.getBoundingBox().getCenter();
        List<Mob> looks = new ArrayList<>();
        for (LivingEntity one : Spells.enemiesAround(you, sl, you.position(), MADDENS))
            if (one instanceof Mob mob && !Spells.isBoss(mob) && !Fear.isAfraid(mob) && Feud.of(mob) == null && looksAt(mob, middle) && mob.hasLineOfSight(you)) looks.add(mob);
        for (int i = 0; i < looks.size(); i++) {
            Mob one = looks.get(i);
            if (i + 1 < looks.size() && you.getRandom().nextBoolean() && Feud.start(one, looks.get(i + 1), 120, 16, null) != null) i++;
            else Fear.apply(one, you, 80);
        }
    }

    private static boolean looksAt(LivingEntity one, Vec3 at) { return Vec3.directionFromRotation(one.getXRot(), one.getYHeadRot()).dot(at.subtract(one.getEyePosition()).normalize()) > LOOKED_AT; }

    /** Nothing jumps or flies near nine planets. */
    private static void pins(LivingEntity one) {
        Root.applyOwned(one, "door_form", 25, java.util.Set.of(RootRestriction.JUMP));
        if (one instanceof Player player) {
            if (player.isFallFlying()) player.stopFallFlying();
            Flight.end(player);
        }
        if (!one.onGround() && !Spells.cannotBeMoved(one)) {
            one.setDeltaMovement(one.getDeltaMovement().multiply(.5, 0, .5).add(0, -.8, 0));
            one.hurtMarked = true;
        }
    }

    /** Each tick: shots curve into the planets. */
    static void tick(ServerPlayer player, ServerLevel sl) { if (is(player, 1)) Planets.bends(player, sl, 8); }

    // ---------- a blow at them ----------

    /** Twenty blocks of Doors inside of Doors: only every third blow finds one that is open. */
    static boolean finds(LivingEntity victim) {
        if (!is(victim, 0)) return true;
        return ++WORN.get(victim.getUUID()).blows % AGAIN == 0;
    }

    static float struck(LivingEntity victim, LivingEntity attacker, DamageSource source, float amount) {
        if (!is(victim, 4)) return amount;
        if (source.getDirectEntity() == attacker && !Spells.isSpellHit(victim)) {
            if (DoorLocks.isOpen(victim, attacker, Authority.CONCEPTUALIZATION)) DoorLocks.openNext(victim, attacker);
            else DoorLocks.open(victim, attacker, Authority.CONCEPTUALIZATION);
        }
        return amount * TAKEN;
    }

    static void stops() { WORN.clear(); }
}

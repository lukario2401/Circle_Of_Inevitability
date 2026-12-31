package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.FxPlaces;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.Madness;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Demonic Wolf, the Mythical Form: each form keeps what the one before it could do. What a form does in a second is in second(): a new one is one more
 * line there. Its looks: FormsFx.form. For creatures too.
 */
final class DemonicWolf {

    static final int[] LASTS = {0, 2400, 1800, 1200, 800};                      // by Sequence; 0: as long as you like
    static final float TAKEN = .75f, FASTER = .5f, BITE = 1 / 3f, REAPS = 250 / 3f;
    static final int BITES = 40, RENEW = 10, MAD = 5, HANDS = 4, WEAK = 400, REAP = 10, HORROR = 80, WITNESS = 60;
    static final double HOWLS = 24, LOOKS = 24, REAP_FAR = 48;
    private static final net.minecraft.resources.Identifier SPEED = Physique.id("darkness_wolf_speed");

    private static final class Worn {
        final LivingEntity who;
        final int sequence;
        int seconds;
        long bites;

        Worn(LivingEntity who, int sequence) {
            this.who = who;
            this.sequence = sequence;
        }
    }

    static final double DARK = 64;
    private static final Map<UUID, Worn> WORN = new HashMap<>();

    private DemonicWolf() {}

    static void init() {}

    static boolean is(LivingEntity who) { return !WORN.isEmpty() && WORN.containsKey(who.getUUID()); }

    static String tag(LivingEntity who) { return DarknessPathway.tag("form", who); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (is(player)) {
            GiantForm.end(player);
            return AbilityWheel.Result.FREE;
        }
        grows(player, sl);
        return AbilityWheel.Result.DONE;
    }

    static void grows(LivingEntity who, ServerLevel sl) {
        int sequence = Math.min(4, DarknessPathway.sequenceOf(who)), ticks = LASTS[sequence];
        double scale = Math.max(1, FormsFx.height(sequence) / 1.8);
        Worn worn = new Worn(who, sequence);
        FormsFx.form(Eyes.all(sl), who, sequence, (RENEW + 1) * 20, tag(who));
        Later.run(sl, FormsFx.CHANGES, () -> {
            if (!who.isAlive() || who.level() != sl) return;
            GiantForm form = GiantForm.of(scale).reach(Math.min(6, scale)).stepHeight(1).hidesBody().everySecond((wolf, madness) -> second(worn)).onEnd((wolf, why) -> ends(worn));
            if (ticks > 0) form.lasts(ticks);
            form.grow(who);
            WORN.put(who.getUUID(), worn);
            if (who.getAttribute(Attributes.MOVEMENT_SPEED) != null)
                who.getAttribute(Attributes.MOVEMENT_SPEED).addOrUpdateTransientModifier(new AttributeModifier(SPEED, FASTER, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            if (sequence <= 3) {
                FormsFx.formHowls(Eyes.all(sl), who, HOWLS);
                for (LivingEntity one : Spells.enemiesAround(who, sl, who.position(), HOWLS)) Moods.horror(who, one, HORROR);
            }
            // one is not supposed to look at a god
            for (LivingEntity one : Spells.livingAround(who, sl, who.position(), LOOKS))
                if (one != who && !Spells.isFriend(who, one) && net.lukario.circleofinevitability.combat.SequenceGap.sequenceOf(one) > 4 && one.hasLineOfSight(who)) Moods.horror(who, one, WITNESS);
        });
    }

    private static void ends(Worn worn) {
        LivingEntity who = worn.who;
        if (!WORN.remove(who.getUUID(), worn)) return;
        if (who.getAttribute(Attributes.MOVEMENT_SPEED) != null) who.getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(SPEED);
        if (who.level() instanceof ServerLevel sl) FormsFx.formEnds(Eyes.all(sl), who, worn.sequence, tag(who));
        if (worn.sequence > 2 && who.isAlive()) {
            who.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, WEAK, 0));
            who.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, WEAK, 0));
        }
        net.lukario.circleofinevitability.status.FallGuard.protect(who, 100);
    }

    // ---------- each second ----------

    private static void second(Worn worn) {
        LivingEntity you = worn.who;
        if (!(you.level() instanceof ServerLevel sl)) return;
        worn.seconds++;
        if (worn.seconds % RENEW == 0) {
            Eyes.all(sl).clear(you, tag(you));
            FormsFx.formLook(Eyes.all(sl), you, worn.sequence, (RENEW + 1) * 20, tag(you));
        }
        if (worn.sequence > 2 && worn.seconds % MAD == 0) {
            Madness.add(you, you, 1);
            if (you instanceof ServerPlayer) you.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 60, 0, false, false));
        }
        if (worn.sequence == 3 && you.onGround()) FormsFx.greyGround(Eyes.all(sl), you.position(), 100);
        if (worn.sequence <= 3) trembles(you, sl, worn.sequence);
        if (worn.sequence <= 2 && worn.seconds % HANDS == 0) hands(you, sl);
        if (worn.sequence == 0 && worn.seconds % REAP == 0) {
            List<LivingEntity> near = Spells.enemiesAround(you, sl, you.position(), REAP_FAR);
            if (!near.isEmpty()) {
                NightFx.reap(Eyes.all(sl), you, REAP_FAR);
                Later.run(sl, NightFx.REAPS, () -> { for (LivingEntity one : near) if (one.isAlive() && you.isAlive()) DarknessPathway.strikeFlat(you, one, REAPS, DarknessPathway.How.TRUE); });
            }
        }
    }

    /** Whoever looks at it trembles for as long as they look; whoever sees the eyes of Darkness is at peace and afraid at once. */
    private static void trembles(LivingEntity you, ServerLevel sl, int sequence) {
        boolean seen = false;
        for (LivingEntity one : Spells.enemiesAround(you, sl, you.position(), sequence == 0 ? 2 * LOOKS : LOOKS)) {
            if (!HorrorAura.looksAt(one, you, sequence == 0 ? 2 * LOOKS : LOOKS)) continue;
            seen = true;
            if (sequence == 0) Moods.both(you, one, 50);
            else Moods.horror(you, one, 50);
        }
        if (seen && sequence == 0) FormsFx.eyesOpen(Eyes.all(sl), you, 25);
    }

    /** The four extra hands work by themselves: each throws a Black Crescent at whoever is nearest. */
    private static void hands(LivingEntity you, ServerLevel sl) {
        List<LivingEntity> near = new ArrayList<>(Spells.enemiesAround(you, sl, you.position(), BlackCrescent.reach(you)));
        near.removeIf(one -> !you.hasLineOfSight(one));
        near.sort(Comparator.comparingDouble(you::distanceToSqr));
        if (near.isEmpty()) return;
        for (int i = 0; i < 4; i++) {
            LivingEntity one = near.get(i % near.size());
            float side = i < 2 ? -1 : 1;
            Vec3 from = FxPlaces.beside(you, you.yBodyRot, .4, side * (.8 + .3 * (i % 2))).add(0, you.getBbHeight() * .6, 0);
            Later.run(sl, i * 4, () -> {
                if (!one.isAlive() || one.level() != sl || !you.isAlive()) return;
                Vec3 way = one.getBoundingBox().getCenter().subtract(from);
                NightFx.crescent(Eyes.all(sl), from, way.normalize(), way.length(), Night.of(you));
                Later.run(sl, NightFx.crescentTicks(way.length()), () -> { if (one.isAlive() && one.level() == sl) BlackCrescent.hits(you, one, way.normalize(), 1); });
            });
        }
    }

    /** It climbs everything. */
    static void tick(ServerPlayer you) {
        if (!is(you)) return;
        climbs(you);
        boolean sneaks = you.isShiftKeyDown(), before = SNEAKS.contains(you.getUUID());
        if (sneaks == before) return;
        if (!sneaks) SNEAKS.remove(you.getUUID());
        else {
            SNEAKS.add(you.getUUID());
            if (WORN.get(you.getUUID()).sequence == 0) goes(you);
        }
    }

    private static final java.util.Set<UUID> SNEAKS = new HashSet<>();

    /** Darkness does not walk: a sneak takes you to the dark place you look at. */
    static boolean goes(ServerPlayer you) {
        if (!(you.level() instanceof ServerLevel sl) || !(you.pick(DARK, 1, false) instanceof net.minecraft.world.phys.BlockHitResult hit) || hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS) return false;
        Vec3 from = you.position(), there = net.lukario.circleofinevitability.combat.Teleport.standNear(you, sl, hit.getLocation(), 3);
        if (there == null || !OutOfTheDark.isDark(you, sl, net.minecraft.core.BlockPos.containing(there))) return false;
        if (!net.lukario.circleofinevitability.combat.Teleport.of(you).fallGuard(40).go(sl, there)) return false;
        TideFx.splash(Eyes.all(sl), from, 1);
        TideFx.splash(Eyes.all(sl), there, 1);
        return true;
    }

    /** Up any wall they walk against: sneaking holds on. */
    static void climbs(LivingEntity one) {
        boolean wall = one instanceof ServerPlayer player ? player.getLastClientInput().forward() && !player.level().noCollision(player, player.getBoundingBox().move(Spells.flatLook(player).scale(.15))) : one.horizontalCollision;
        if (!wall || one.onClimbable() || one.isPassenger()) return;
        Vec3 into = Spells.flatLook(one);
        one.setDeltaMovement(into.x * .1, one.isShiftKeyDown() ? 0 : .22, into.z * .1);
        one.fallDistance = 0;
        one.hurtMarked = true;
    }

    // ---------- blows ----------

    /** Every bite is a small Wolf's Jaws without a price, once every 2 seconds. */
    static void bites(LivingEntity you, LivingEntity target) {
        Worn worn = WORN.get(you.getUUID());
        if (worn == null || !(you.level() instanceof ServerLevel sl) || worn.bites > sl.getGameTime()) return;
        worn.bites = sl.getGameTime() + BITES;
        WolfsJaws.bites(you, sl, target, DarknessGrowth.JAWS.floatAt(DarknessPathway.sequenceOf(you)) * BITE, .6f, new HashSet<>());
    }

    static float softens(LivingEntity victim, float amount) { return is(victim) ? amount * TAKEN : amount; }

    /** From Sequence 1 on: killed in this form, you only lose the form. */
    static boolean saves(LivingEntity victim, DamageSource source) {
        Worn worn = WORN.get(victim.getUUID());
        if (worn == null || worn.sequence > 1 || victim instanceof ServerPlayer && !DeathSaves.allowed(victim, source, false)) return false;
        GiantForm.end(victim);
        victim.setHealth(victim.getMaxHealth() * .3f);
        DeathSaves.grace(victim, DeathSaves.GRACE);
        return true;
    }

    static void stops() {
        WORN.clear();
        SNEAKS.clear();
    }
}

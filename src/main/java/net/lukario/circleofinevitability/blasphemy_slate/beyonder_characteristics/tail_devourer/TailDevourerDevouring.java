package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.Creed;
import net.lukario.circleofinevitability.combat.EatenBlocks;
import net.lukario.circleofinevitability.combat.Fallen;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Maw;
import net.lukario.circleofinevitability.combat.OneWay;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Stomach;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.DamageWard;
import net.lukario.circleofinevitability.status.Dispel;
import net.lukario.circleofinevitability.status.EffectDuration;
import net.lukario.circleofinevitability.status.FallGuard;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Statue;
import net.lukario.circleofinevitability.status.Unbound;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Key 7 besides its rules and Sequence 0.
 *
 *   The Vortex (2)               the mouth pulls in every foe in front of it (a peaceful creature only when looked at as it opens), and whoever arrives is held there and eaten second by second
 *   Devour the Place (1)         teeth close round a sphere, and it is gone: blocks for 5 minutes (combat/EatenBlocks), and it lies in the
 *                                Stomach as a morsel
 *   Chaos Gastric Juices (1)     a field that dissolves enemies, their blessings and their armour, and whatever is foul on friends
 *   Digest Your Own Mind (1)     no mind to hurt, nothing to hold, no keys: the body bites by itself
 *
 * Rules and numbers: docs/pathways/tail_devourer/TAIL_DEVOURER.md. All four work for any LivingEntity.
 */
final class TailDevourerDevouring implements TailDevourerPart {

    static final int VORTEX_COST = 24000;
    static final int PLACE_COST = 48000;
    static final int JUICES_COST = 42000;
    static final int MIND_COST = 20000;

    // The Vortex: how long, how far, half of its cone, and what counts as its mouth
    static final int VORTEX_TICKS = 120, VORTEX_HOLDS = 12;
    static final double VORTEX_REACH = 40, VORTEX_ANGLE = 25, VORTEX_MOUTH = 2.5;
    /** Blocks a tick. Out of a mob's vortex whoever sprints the other way just gets away. */
    private static final double VORTEX_PULL = 0.42, VORTEX_PULL_OF_MOB = 0.24, SHOT_SPEED = 1.4, VORTEX_SLOWS = -0.6;
    /** One second at the mouth, in shares of the whole health. Ordinary creatures are simply gone. */
    static final float VORTEX_SHARE = 0.12f, VORTEX_PLAYER = 0.08f, VORTEX_BOSS = 0.02f;
    static final float VORTEX_FEEDS = 2;
    private static final Identifier VORTEX_WALK = Physique.id("tail_devourer_vortex");

    // Devour the Place
    static final double PLACE_RANGE = 64, PLACE_RADIUS = 12;
    static final int PLACE_CLOSES = 40, PLACE_BACK = 6000;
    static final float PLACE = 120, DIGESTS_UNDER = 0.40f, DIGESTED_FEEDS = 2;
    private static final int LANDS_SOFTLY = 100;

    // Chaos Gastric Juices
    static final double JUICES_RADIUS = 20, JUICES_HEIGHT = 8;
    static final int JUICES_TICKS = 300;
    static final float JUICES_SHARE = 0.03f, JUICES_BOSS = 0.005f;
    /** Every second a tenth of the armour more, once there is no blessing and no ward left. */
    static final float ARMOUR_EACH = 0.1f, ARMOUR_MOST = 0.9f;
    private static final int ARMOUR_BACK = 200, GONE_TICKS = 5;
    private static final String JUICES = "tail_devourer_juices";
    private static final Identifier DISSOLVED = Physique.id("tail_devourer_dissolved");

    // Digest Your Own Mind
    static final int MIND_TICKS = 300;
    static final double MIND_REACH = 8;
    static final float MIND_BITE = 45, MIND_HEALS = 0.25f, MIND_FEEDS = 1, MIND_FEEDS_MOST = 3;
    private static final String MIND = "tail_devourer_mind";

    /** Whose mouth is a vortex: a number that says which one (a new one ends the old). */
    private static final Map<UUID, Integer> VORTEX = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    /** Who has no mind, and until when. */
    private static final Map<UUID, Long> MINDLESS = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    /** Struck dead in the juices: until when nothing brings it back. */
    private static final Map<UUID, Long> GONE = new HashMap<>();
    private static int vortices;

    @Override public void setUp() {
        Root.addImmunity((one, restriction) -> restriction != RootRestriction.ABILITIES && !TailDevourerZero.isRing(one) && isMindless(one));
        Root.addHold((one, restriction) -> restriction == RootRestriction.ABILITIES && one instanceof LivingEntity living && isMindless(living));
        Fear.addImmunity(TailDevourerDevouring::isMindless);
        Slumber.addImmunity(TailDevourerDevouring::isMindless);
        Freeze.addImmunity(TailDevourerDevouring::isMindless);
        Madness.addImmunity(TailDevourerDevouring::isMindless);
        Resonance.addGain((speaker, listener) -> isMindless(listener) ? 0 : 1);
        EffectDuration.addRule((one, effect) -> !effect.getEffect().value().isBeneficial() && isMindless(one) ? 0 : 1);
        OneWay.addRule(new OneWay.Rule() {
            @Override public boolean holds(LivingEntity one) {
                return !GONE.isEmpty() && GONE.containsKey(one.getUUID());
            }
        });
    }

    // =========================
    // The Vortex
    // =========================

    static AbilityWheel.Result theVortex(ServerPlayer player, ServerLevel sl) {
        if (VORTEX.remove(player.getUUID()) != null) return AbilityWheel.Result.FREE;           // picked again: the mouth shuts
        TailDevourerFxHighest.vortexOpens(player, sl, VORTEX_TICKS);
        HudTimer.show(player, "tail_devourer_vortex", "The Vortex", VORTEX_TICKS, TailDevourerFx.WINE & 0xFFFFFF);
        vortex(player, sl);
        return AbilityWheel.Result.DONE;
    }

    /** Six seconds. Everything hostile in the cone slides to the mouth, shots go in, and whoever arrives is held there and digested. (vortexOpens is the caller's.) */
    static void vortex(LivingEntity caster, ServerLevel sl) {
        int mine = ++vortices;
        Set<UUID> chosen = new HashSet<>();
        VORTEX.put(caster.getUUID(), mine);
        Maw.of(caster).ticks(VORTEX_TICKS).onTaken(taken -> drinks(caster, sl, taken.from(), Maw.rgbOf(taken.element(), TailDevourerFx.WINE))).open();
        Physique.keep(caster, Attributes.MOVEMENT_SPEED, VORTEX_WALK, VORTEX_SLOWS, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, true);
        Later.repeat(sl, 1, VORTEX_TICKS, tick -> {
            if (!Spells.casterStillHere(caster, sl) || !Integer.valueOf(mine).equals(VORTEX.get(caster.getUUID()))) return false;
            vortexTick(caster, sl, tick, chosen);
            return true;
        }, () -> {
            if (VORTEX.containsKey(caster.getUUID()) && VORTEX.get(caster.getUUID()) != mine) return;       // a newer one goes on
            VORTEX.remove(caster.getUUID());
            Maw.close(caster);
            Physique.remove(caster, Attributes.MOVEMENT_SPEED, VORTEX_WALK);
            if (caster instanceof Player player) HudTimer.hide(player, "tail_devourer_vortex");
            TailDevourerFxHighest.vortexShuts(caster, sl);
        });
    }

    /** chosen: whom its caster looked at as the mouth opened. Other peaceful creatures are left alone. */
    static void vortexTick(LivingEntity caster, ServerLevel sl, int tick, Set<UUID> chosen) {
        double reach = TailDevourer.reach(caster, VORTEX_REACH);
        TailDevourerFxHighest.vortex(caster, sl, reach);
        LivingEntity seen = tick == 0 ? Spells.aimEnemy(caster, sl, reach) : null;
        if (seen != null) chosen.add(seen.getUUID());
        for (LivingEntity one : Spells.enemiesAround(caster, sl, caster.position(), reach)) if (chosen.contains(one.getUUID()) || Creed.isFoe(caster, one))
            if (isAtMouth(caster, one) || isInCone(caster, one.getBoundingBox().getCenter()) && caster.hasLineOfSight(one)) slides(caster, one, tick);
        for (Projectile shot : Spells.hostileShotsAround(caster, sl, caster.getEyePosition(), reach)) if (isInCone(caster, shot.position())) drawsShot(caster, shot, sl);
    }

    private static boolean isInCone(LivingEntity caster, Vec3 at) {
        return at.subtract(caster.getEyePosition()).normalize().dot(caster.getLookAngle()) >= Math.cos(Math.toRadians(VORTEX_ANGLE));
    }

    private static boolean isAtMouth(LivingEntity caster, LivingEntity one) {
        return one.distanceTo(caster) <= VORTEX_MOUTH + caster.getBbWidth() / 2;
    }

    private static void slides(LivingEntity caster, LivingEntity one, int tick) {
        if (isAtMouth(caster, one)) {
            Root.apply(one, VORTEX_HOLDS, RootRestriction.MOVEMENT);
            if (tick % 20 == 0) atTheMouth(caster, one);
            return;
        }
        double up = caster.getEyeY() - one.getBoundingBox().getCenter().y;
        double lift = caster instanceof Player ? Math.clamp(up * 0.1, one.onGround() ? 0 : -0.4, 0.4) : 0;
        Spells.pull(one, caster.getEyePosition(), caster instanceof Player ? VORTEX_PULL : VORTEX_PULL_OF_MOB, lift);
    }

    private static void drawsShot(LivingEntity caster, Projectile shot, ServerLevel sl) {
        Vec3 way = caster.getEyePosition().subtract(shot.position());
        if (way.length() <= VORTEX_MOUTH + 1) {
            drinks(caster, sl, shot.position(), TailDevourerFx.WINE);
            Maw.takeOut(shot);
            return;
        }
        shot.setDeltaMovement(way.normalize().scale(SHOT_SPEED));
        shot.hurtMarked = true;
    }

    private static void drinks(LivingEntity caster, ServerLevel sl, Vec3 from, int rgb) {
        TailDevourerFxHigher.swallowed(caster, sl, from, rgb);
        TailDevourerHunger.feed(caster, 1);
    }

    /** One second at its mouth. */
    static void atTheMouth(LivingEntity caster, LivingEntity one) {
        if (TailDevourerSeaMonster.isOrdinary(caster, one) && !Beyonders.isBeyonder(one)) digest(caster, one);
        else {
            Spells.strikeTrue(caster, one, one.getMaxHealth() * (one instanceof Player ? VORTEX_PLAYER : Spells.isBoss(one) ? VORTEX_BOSS : VORTEX_SHARE));
            TailDevourerHunger.feed(caster, VORTEX_FEEDS);
        }
    }

    /** Gone, body and all, and a little less hungry. */
    static void digest(LivingEntity caster, LivingEntity one) {
        Spells.execute(caster, one);
        TailDevourerHunger.feed(caster, DIGESTED_FEEDS);
        if (one instanceof Mob mob && mob.level() instanceof ServerLevel sl) Later.run(sl, 3, () -> {
            if (mob.isDeadOrDying()) mob.discard();
        });
    }

    // =========================
    // Devour the Place
    // =========================

    static AbilityWheel.Result devourThePlace(ServerPlayer player, ServerLevel sl) {
        devourThePlace(player, sl, Spells.aimGround(player, sl, TailDevourer.reach(player, PLACE_RANGE)));
        return AbilityWheel.Result.DONE;
    }

    /** A ring of teeth for two seconds: whoever is quick gets out of it. Then there is nothing any more. */
    static void devourThePlace(LivingEntity caster, ServerLevel sl, Vec3 at) {
        TailDevourerFxHighest.teethClose(sl, at, PLACE_RADIUS, PLACE_CLOSES);
        Later.run(sl, PLACE_CLOSES, () -> {
            if (Spells.casterStillHere(caster, sl)) placeGone(caster, sl, at, PLACE_RADIUS);
        });
    }

    static void placeGone(LivingEntity caster, ServerLevel sl, Vec3 at, double radius) {
        String name = nameOf(sl, at);
        int colour = TailDevourerFxHigher.groundColour(sl, at);
        for (LivingEntity one : Spells.enemiesAround(caster, sl, at, radius)) {
            if (isDigested(caster, one)) digest(caster, one);
            else Spells.strike(caster, one, PLACE * TailDevourer.might(caster, TailDevourer.JUICES));
        }
        fallsSoftly(caster, sl, at, radius);
        EatenBlocks.sphere(caster, sl, at, radius, PLACE_BACK);
        TailDevourerFxHighest.placeGone(sl, at, radius);
        Stomach.swallow(caster, Morsels.place(name, colour, new Place()));
    }

    /** Weak enough to be digested at once: under 40% of its health, no boss, and not above its eater. */
    static boolean isDigested(LivingEntity caster, LivingEntity one) {
        return one.getHealth() < one.getMaxHealth() * DIGESTS_UNDER && !Spells.isBoss(one) && !SequenceGap.stronger(one, caster);
    }

    /** The ground goes from under them and their friends too: that fall is not meant for them. */
    static void fallsSoftly(LivingEntity caster, ServerLevel sl, Vec3 at, double radius) {
        FallGuard.protect(caster, LANDS_SOFTLY);
        for (LivingEntity friend : Spells.alliesAround(caster, sl, at, radius + 2)) FallGuard.protect(friend, LANDS_SOFTLY);
    }

    /** "Forest": what kind of place this is. */
    private static String nameOf(ServerLevel sl, Vec3 at) {
        return sl.getBiome(BlockPos.containing(at)).unwrapKey().map(key -> Component.translatable(key.identifier().toLanguageKey("biome")).getString())
                .filter(name -> !name.contains(".")).orElse("A place");
    }

    /** Spat out, it comes down on whoever stands there (the damage is in Morsels). */
    private record Place() implements Morsels.Life {
        @Override public boolean spit(LivingEntity owner, ServerLevel sl, Stomach.Morsel morsel, @Nullable LivingEntity target, Vec3 at, float strength) {
            TailDevourerFxHigher.grounds(sl, at, Morsels.PLACE_RADIUS, 60, 0.5);
            TailDevourerFxHighest.placeGone(sl, at, Morsels.PLACE_RADIUS);
            return true;
        }
    }

    // =========================
    // Chaos Gastric Juices
    // =========================

    static AbilityWheel.Result chaosGastricJuices(ServerPlayer player, ServerLevel sl) {
        chaosGastricJuices((LivingEntity) player, sl);
        return AbilityWheel.Result.DONE;
    }

    static void chaosGastricJuices(LivingEntity caster, ServerLevel sl) {
        Vec3 at = Spells.groundAt(caster, sl, caster.position());
        Map<UUID, Integer> eaten = new HashMap<>();                                             // how much of each one's armour
        int[] beat = {0};
        TailDevourerFxHighest.juicesPour(caster, sl, at, JUICES_RADIUS, JUICES_TICKS);
        Zone.at(at, JUICES_RADIUS).height(JUICES_HEIGHT).lasts(JUICES_TICKS).every(10)
                .onPulse(left -> {
                    TailDevourerFxHighest.juices(sl, at, JUICES_RADIUS);
                    if (beat[0]++ % 2 == 0) cleans(caster, sl, at);
                })
                .onInside((one, ticks) -> {
                    if (ticks / 10 % 2 == 0) dissolves(caster, one, sl, eaten);
                })
                .open(caster, sl, JUICES);
        if (caster instanceof Player player) HudTimer.show(player, JUICES, "Chaos Gastric Juices", JUICES_TICKS, 0x9AD6B0);
    }

    /** One second in it: a share of its life, and one thing that keeps it safe. */
    static void dissolves(LivingEntity caster, LivingEntity one, ServerLevel sl, Map<UUID, Integer> eaten) {
        TailDevourerFxHighest.dissolved(one, sl);
        if (!losesBlessing(one)) {
            float share = Math.min(ARMOUR_MOST, ARMOUR_EACH * eaten.merge(one.getUUID(), 1, Integer::sum));
            TailDevourerGlutton.soften(one, DISSOLVED, share, ARMOUR_BACK);
        }
        Spells.strikeTrue(caster, one, one.getMaxHealth() * (Spells.isBoss(one) ? JUICES_BOSS : JUICES_SHARE));
    }

    /** One blessing, else its extra hearts, else its wards. False: there is nothing left but armour. */
    private static boolean losesBlessing(LivingEntity one) {
        Holder<MobEffect> blessing = one.getActiveEffects().stream().map(MobEffectInstance::getEffect).filter(effect -> effect.value().isBeneficial()).findFirst().orElse(null);
        if (blessing != null) return one.removeEffect(blessing);
        if (one.getAbsorptionAmount() > 0) {
            one.setAbsorptionAmount(0);
            return true;
        }
        DamageWard.clear(one);
        return Dispel.statuses(one) > 0;
    }

    /** What is foul on the caster and their friends dissolves as well. */
    private static void cleans(LivingEntity caster, ServerLevel sl, Vec3 at) {
        cleans(caster);
        for (LivingEntity friend : Spells.alliesAround(caster, sl, at, JUICES_RADIUS)) cleans(friend);
    }

    private static void cleans(LivingEntity one) {
        if (!OneWay.stops(one, one)) TailDevourerPassives.cleanser(one);
    }

    /** The blow that ends one in there: nothing brings it back. One that is above the caster is not theirs to end. */
    @Override public void damaged(LivingDamageEvent event) {
        LivingEntity struck = event.getEntity();
        if (event.getAmount() < struck.getHealth() || !(struck.level() instanceof ServerLevel sl) || !dissolvesFor(struck, sl)) return;
        GONE.put(struck.getUUID(), sl.getServer().overworld().getGameTime() + GONE_TICKS);
    }

    private static boolean dissolvesFor(LivingEntity one, ServerLevel sl) {
        for (Zone zone : Zone.near(sl, one.position(), JUICES_RADIUS + JUICES_HEIGHT, owner -> Zone.isOpen(owner, JUICES))) {
            LivingEntity owner = zone.owner();
            if (Zone.covers(owner, JUICES, one.position()) && Spells.isEnemy(owner, one) && !SequenceGap.stronger(one, owner)) return true;
        }
        return false;
    }

    /** Nothing to raise either. */
    @Override public void died(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!GONE.containsKey(dead.getUUID()) || !(dead.level() instanceof ServerLevel sl)) return;
        noBody(dead, sl);
        Later.run(sl, 1, () -> noBody(dead, sl));
    }

    private static void noBody(LivingEntity dead, ServerLevel sl) {
        for (Fallen.Body body : Fallen.near(sl, dead.position(), 4, 40)) if (body.id().equals(dead.getUUID())) Fallen.take(body);
    }

    // =========================
    // Digest Your Own Mind
    // =========================

    static AbilityWheel.Result digestYourOwnMind(ServerPlayer player, ServerLevel sl) {
        digestYourOwnMind((LivingEntity) player, sl);
        HudTimer.show(player, MIND, "No mind", MIND_TICKS, TailDevourerFx.WINE & 0xFFFFFF);
        Spells.tell(player, Component.literal("There is nobody in there any more. Only the mouth."));
        return AbilityWheel.Result.DONE;
    }

    /** Fifteen seconds without a mind: it walks, it bites, and nothing holds it. */
    static void digestYourOwnMind(LivingEntity caster, ServerLevel sl) {
        Unbound.free(caster, 0, true);                                                          // not a tick longer: it would free the keys as well
        MINDLESS.put(caster.getUUID(), sl.getGameTime() + MIND_TICKS);
        TailDevourerFxHighest.ownMind(caster, sl, MIND_TICKS);
        Later.repeat(sl, 20, MIND_TICKS, tick -> {
            if (!Spells.casterStillHere(caster, sl) || !isMindless(caster)) return false;
            bodyBites(caster, sl);
            return true;
        });
    }

    static boolean isMindless(LivingEntity one) {
        Long until = MINDLESS.isEmpty() || one == null ? null : MINDLESS.get(one.getUUID());
        return until != null && one.level().getGameTime() < until;
    }

    /** One second: whatever got through is shaken off, and everything hostile within reach is bitten. */
    static void bodyBites(LivingEntity caster, ServerLevel sl) {
        if (Silence.isSilenced(caster)) Silence.lift(caster);
        Statue.releaseAll(caster);
        Unbound.breakControl(caster);
        if (TailDevourerZero.isRing(caster)) return;
        float healed = 0, fed = 0;
        for (LivingEntity one : foes(caster, sl, caster.position(), TailDevourer.reach(caster, MIND_REACH))) {
            if (!caster.hasLineOfSight(one)) continue;
            float before = one.getHealth();
            TailDevourerFx.bite(caster, one, sl);
            Spells.strike(caster, one, MIND_BITE * TailDevourer.might(caster, TailDevourer.JUICES));
            float bitten = before - Math.max(0, one.getHealth());
            if (bitten <= 0) continue;
            healed += bitten * MIND_HEALS;
            fed += MIND_FEEDS;
            TailDevourerGlutton.bitten(caster, one, sl);
        }
        if (healed > 0) caster.heal(healed);
        TailDevourerHunger.feed(caster, Math.min(MIND_FEEDS_MOST, fed));
    }

    /** Only those who mean harm, and nobody on the caster's side: what goes on by itself leaves the sheep alone. */
    static List<LivingEntity> foes(LivingEntity caster, ServerLevel sl, Vec3 at, double radius) {
        return EatenRules.foes(caster, sl, at, radius);
    }

    // =========================
    // Moments
    // =========================

    @Override public void serverTick(long time) {
        if (!GONE.isEmpty()) GONE.values().removeIf(until -> time > until);
    }

    @Override public void clearState(Player player) {
        VORTEX.remove(player.getUUID());
        MINDLESS.remove(player.getUUID());
        Physique.remove(player, Attributes.MOVEMENT_SPEED, VORTEX_WALK);
        HudTimer.hide(player, "tail_devourer_vortex");
        HudTimer.hide(player, MIND);
        HudTimer.hide(player, JUICES);
    }

    @Override public void leaves(ServerPlayer player) {
        clearState(player);
        Zone.close(player, JUICES);
    }

    @Override public void stops() {
        VORTEX.clear();
        MINDLESS.clear();
        GONE.clear();
    }
}

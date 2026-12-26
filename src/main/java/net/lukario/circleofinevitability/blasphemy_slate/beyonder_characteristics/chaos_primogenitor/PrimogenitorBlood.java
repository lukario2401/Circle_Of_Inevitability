package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Fallen;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.ConjuredArmor;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Key 3 of the Chaos Primogenitor Pathway, the group "Blood": Blood Spirit in its three kinds, Blood Armour, Life Burning, and the open
 * wound they all look for. Rules and numbers: docs/pathways/chaos_primogenitor/CHAOS_PRIMOGENITOR.md.
 */
final class PrimogenitorBlood implements PrimogenitorPart {

    static final double REACH = 24;

    // Blood Spirit: out of a wound, a body, their own
    static final float WOUND_SPIRIT = 3, OWN_SPIRIT = 6;
    static final int WOUND_TICKS = 300, BODY_TICKS = 800, OWN_TICKS = 400;
    /** Each hit of an enemy's own blood makes it a tenth stronger, up to twice. */
    static final float STRONGER = 0.1f, MOST_STRONGER = 1;
    /** How long ago a body may have died, and how near the spot they look at. */
    static final int FRESH = 600;
    static final double BODY_NEAR = 3;
    /** 2 hearts for their own, and the last two stay. */
    static final float OWN_BLOOD = 4, LAST_HEARTS = 4;
    static final int DOUBLES = 2;
    /** Health of a figure, and what fire does to blood. */
    static final float FIGURE_HEALTH = 20, DRIES = 3;
    static final int STRIKES_EVERY = 20;
    private static final double GLIDE = 0.5, ARM = 2.4, SEEKS = 14, STRAYS = 24, LEFT_BEHIND = 40;
    private static final String CORPSE = "chaos_primogenitor_blood_corpse";

    // Blood Armour
    static final int ARMOUR_TICKS = 400;
    static final float ARMOUR_CUT = 0.25f, ARMOUR_HEARTS = 10, BURST = 8;
    static final double BURST_RADIUS = 3;
    static final String ARMOUR = "chaos_primogenitor_blood_armour";

    // Life Burning
    static final float BURNS = 5;
    static final int BURN_TICKS = 80, SELF_TICKS = 200;
    static final float SELF_MIGHT = 1.4f, SELF_PRICE = 1;
    static final double SELF_SPEED = 0.25;
    private static final Identifier SPEED = Physique.id("chaos_primogenitor_life_burning");
    private static final String TIMER = "chaos_primogenitor_burning", ARMOUR_TIMER = "chaos_primogenitor_armour";

    private record Wound(LivingEntity target, long until) {}

    /** Wounds left open by this Pathway (status/Bleeding keeps its own). */
    private static final Map<UUID, Wound> OPEN = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    /** Whose veins burn: the token is this very fire, so a new one puts the old one out. */
    private static final Map<UUID, Object> VEINS = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    /** Who burns their own life. */
    private static final Map<UUID, Object> BURNING = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    private static final Map<UUID, LivingEntity> ARMOURED = new HashMap<>();

    @Override public void setUp() {
        Fallen.KEEP_TICKS = Math.max(Fallen.KEEP_TICKS, FRESH);                    // the dead of the last 30 seconds
        BodyKind.addRule(one -> one instanceof Figure ? BodyKind.SPIRIT : null);
    }

    // =========================
    // The open wound
    // =========================

    /** Blood is out: it bleeds (status/Bleeding, whoever did it), or a word or a scythe of this Pathway left a wound open. */
    static boolean isOpen(LivingEntity target) {
        if (Bleeding.isBleeding(target)) return true;
        Wound wound = OPEN.isEmpty() ? null : OPEN.get(target.getUUID());
        return wound != null && wound.until > target.level().getGameTime();
    }

    /** Leaves a wound open for so long. Whatever has no blood (what was made, spirits) has none. */
    static void open(LivingEntity caster, LivingEntity target, int ticks) {
        if (!(target.level() instanceof ServerLevel sl) || !target.isAlive() || ticks <= 0 || !hasBlood(target)) return;
        long until = sl.getGameTime() + ticks;
        Wound before = OPEN.get(target.getUUID());
        if (before == null || before.target != target || before.until < until) OPEN.put(target.getUUID(), new Wound(target, until));
        if (before == null) PrimogenitorFx.openWound(target, sl);
    }

    static boolean hasBlood(LivingEntity one) {
        BodyKind kind = BodyKind.of(one);
        return kind == BodyKind.LIVING || kind == BodyKind.UNDEAD;
    }

    /** It closes (New Life Ritual). */
    static void close(LivingEntity one) {
        OPEN.remove(one.getUUID());
        VEINS.remove(one.getUUID());
        Bleeding.remove(one);
    }

    private static void showWounds() {
        for (Wound wound : List.copyOf(OPEN.values())) {
            LivingEntity target = wound.target;
            if (target.isRemoved() || wound.until <= target.level().getGameTime()) OPEN.remove(target.getUUID(), wound);
            else if (target.level() instanceof ServerLevel sl) PrimogenitorFx.openWound(target, sl);
        }
    }

    // =========================
    // Blood Spirit
    // =========================

    static AbilityWheel.Result bloodSpirit(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, REACH);
        if (target != null && raiseBlood(player, target, sl)) return AbilityWheel.Result.DONE;
        if (raiseBody(player, Spells.aimPoint(player, sl, REACH), sl) != null) return AbilityWheel.Result.DONE;
        if (raiseOwn(player, target, sl) != null) return AbilityWheel.Result.DONE;
        return ChaosPrimogenitor.refuse(player, "Nothing bleeds or lies dead there, and you cannot spare 2 hearts of your own.");
    }

    /** Blood Spirit out of the open wound of that target, for anyone. False: it has none. Raised again, the first one falls. */
    static boolean raiseBlood(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        if (!isOpen(target)) return false;
        for (Figure other : figures(caster)) if (other.victim == target) other.discard();
        return stand(caster, target, target, sl, WOUND_TICKS) != null;
    }

    /** The body that fell nearest to that spot gets up, wrapped in blood. Null: nothing died there lately. */
    static @Nullable Mob raiseBody(LivingEntity caster, Vec3 near, ServerLevel sl) {
        for (Fallen.Body body : Fallen.near(sl, near, BODY_NEAR, FRESH)) {
            Mob risen = Fallen.rise(body, caster, sl, BODY_TICKS);
            if (risen == null) continue;
            AttributeInstance health = risen.getAttribute(Attributes.MAX_HEALTH);
            if (health != null) health.setBaseValue(body.maxHealth());             // with the strength it had
            risen.setHealth(risen.getMaxHealth());
            risen.getPersistentData().putBoolean(CORPSE, true);
            PrimogenitorFx.corpseRises(risen, sl, BODY_TICKS);
            Later.run(sl, BODY_TICKS - 2, () -> {
                if (risen.isAlive()) PrimogenitorFx.bloodFalls(sl, risen.position());
            });
            return risen;
        }
        return null;
    }

    /** Their own blood stands up beside them, for 2 hearts. Null: they cannot spare them. */
    static @Nullable Mob raiseOwn(LivingEntity caster, @Nullable LivingEntity first, ServerLevel sl) {
        if (!Spells.payBlood(caster, OWN_BLOOD, OWN_BLOOD + LAST_HEARTS)) return null;
        List<Figure> doubles = new ArrayList<>(figures(caster));
        doubles.removeIf(one -> one.victim != null);
        while (doubles.size() >= DOUBLES) doubles.removeFirst().discard();
        return stand(caster, null, first, sl, OWN_TICKS);
    }

    /** Everything of theirs that is up with blood: figures and corpses. */
    static List<Mob> spirits(LivingEntity caster) {
        return Marionette.of(caster).stream().filter(one -> one instanceof Figure || isCorpse(one)).toList();
    }

    private static List<Figure> figures(LivingEntity caster) {
        List<Figure> theirs = new ArrayList<>();
        for (Mob one : Marionette.of(caster)) if (one instanceof Figure figure) theirs.add(figure);
        return theirs;
    }

    private static boolean isCorpse(Entity one) {
        return one.getPersistentData().getBooleanOr(CORPSE, false);
    }

    private static @Nullable Figure stand(LivingEntity caster, @Nullable LivingEntity victim, @Nullable LivingEntity first, ServerLevel sl, int ticks) {
        LivingEntity from = victim == null ? caster : victim;
        Vec3 at = from.position().add(Spells.rightOf(from).scale(from.getBbWidth() / 2 + 0.8));
        Figure figure = new Figure(sl, caster, victim);
        figure.snapTo(at.x, at.y, at.z, from.getYRot(), 0);
        figure.setYHeadRot(from.getYRot());
        if (!sl.addFreshEntity(figure)) return null;
        if (!Marionette.summon(figure, caster, ticks)) {
            figure.discard();
            return null;
        }
        BeyonderMobs.clear(figure);
        figure.foe = first;
        PrimogenitorFx.bloodRises(from, sl, at);
        HiddenBody.hide(figure, ticks + 20);
        PrimogenitorFx.bloodFigure(figure, sl, ticks, victim == null);
        return figure;
    }

    /**
     * Blood that stands: nobody sees this body, only the look over it. It does not walk, it runs along like water: through cracks, never slower
     * than whoever it is after, and strikes once a second. With a victim it is that one's own blood and knows nobody else; without, it is its
     * master's double and fights what they fight.
     */
    static final class Figure extends PathfinderMob implements NeutralMob {
        private final @Nullable LivingEntity victim;
        private final LivingEntity master;
        private @Nullable LivingEntity foe;
        private int hits, nextStrike = STRIKES_EVERY / 2;

        Figure(ServerLevel sl, LivingEntity master, @Nullable LivingEntity victim) {
            super(EntityTypes.PIGLIN_BRUTE, sl);                                    // as big as a person, and never seen
            this.master = master;
            this.victim = victim;
            xpReward = 0;
            AttributeInstance health = getAttribute(Attributes.MAX_HEALTH), armour = getAttribute(Attributes.ARMOR);
            if (health != null) health.setBaseValue(FIGURE_HEALTH * ChaosPrimogenitor.growth(master, ChaosPrimogenitor.SPELLMASTER));
            if (armour != null) armour.setBaseValue(0);
            setHealth(getMaxHealth());
            setNoAi(true);
            setNoGravity(true);
            setSilent(true);
            setInvisible(true);
            noPhysics = true;
        }

        @Override public void tick() {
            super.tick();
            if (level() instanceof ServerLevel sl && isAlive()) flow(sl);
        }

        private void flow(ServerLevel sl) {
            if (victim != null && (!victim.isAlive() || victim.isRemoved() || victim.level() != sl)) {
                discard();                                                          // no wound to run from any more
                return;
            }
            LivingEntity lord = lord(sl);
            if (lord == null) return;                                               // Marionette lets go of it
            LivingEntity after = victim != null ? victim : foe(lord, sl);
            glide(after != null ? beside(after) : behind(lord));
            Spells.faceNow(this, (after != null ? after : lord).getEyePosition());
            if (after == null || tickCount < nextStrike || Spells.distanceToBody(after, position().add(0, 1, 0)) > ARM) return;
            nextStrike = tickCount + STRIKES_EVERY;
            strike(after, lord, sl);
        }

        /** Its master as they are now. */
        private @Nullable LivingEntity lord(ServerLevel sl) {
            if (master.isAlive() && !master.isRemoved()) return master.level() == sl ? master : null;
            return sl.getEntity(master.getUUID()) instanceof LivingEntity again && again.isAlive() ? again : null;
        }

        void strike(LivingEntity target, LivingEntity lord, ServerLevel sl) {
            PrimogenitorFx.bloodStrikes(this, target, sl);
            float damage = victim == null ? OWN_SPIRIT : WOUND_SPIRIT * (1 + Math.min(MOST_STRONGER, STRONGER * hits));
            hits++;
            ChaosPrimogenitor.strike(lord, target, damage * ChaosPrimogenitor.spell(lord, ChaosPrimogenitor.SPELLMASTER));
        }

        /** What its master struck last, whoever struck them, the fight it is in, or an enemy near. */
        private @Nullable LivingEntity foe(LivingEntity lord, ServerLevel sl) {
            if (tickCount % 5 != 0 && isFoe(foe, lord)) return foe;
            LivingEntity hunted = lord instanceof Mob mob ? mob.getTarget() : lord.getLastHurtMob();
            if (isFoe(hunted, lord)) return foe = hunted;
            if (isFoe(foe, lord)) return foe;
            if (isFoe(lord.getLastHurtByMob(), lord)) return foe = lord.getLastHurtByMob();
            List<LivingEntity> near = lord instanceof Player player ? Spells.foesAround(player, sl, position(), SEEKS) : Spells.enemiesAround(lord, sl, position(), SEEKS);
            near.removeIf(one -> !isFoe(one, lord));
            return foe = Spells.nearest(near, this);
        }

        private boolean isFoe(@Nullable LivingEntity one, LivingEntity lord) {
            return one != null && one != this && one.level() == level() && one.distanceToSqr(lord) <= STRAYS * STRAYS && Spells.isEnemy(lord, one) && Spells.canBeChosen(lord, one);
        }

        private Vec3 beside(LivingEntity one) {
            Vec3 way = position().subtract(one.position()).multiply(1, 0, 1);
            if (way.lengthSqr() < 0.01) way = Spells.rightOf(one);
            return one.position().add(way.normalize().scale(one.getBbWidth() / 2 + 0.8));
        }

        private static Vec3 behind(LivingEntity one) {
            return one.position().subtract(Spells.flatLook(one).scale(1.2)).add(Spells.rightOf(one).scale(1.2));
        }

        private void glide(Vec3 to) {
            Vec3 way = to.subtract(position());
            double far = way.length();
            setPos(far <= GLIDE || far > LEFT_BEHIND ? to : position().add(way.scale(Math.max(GLIDE, far / 10) / far)));
            setDeltaMovement(Vec3.ZERO);
            fallDistance = 0;
        }

        /** Fire dries it. */
        @Override public boolean hurtServer(ServerLevel sl, DamageSource source, float amount) {
            return super.hurtServer(sl, source, source.is(DamageTypeTags.IS_FIRE) ? amount * DRIES : amount);
        }

        @Override public void remove(RemovalReason reason) {
            if (!isRemoved() && reason.shouldDestroy() && level() instanceof ServerLevel sl) PrimogenitorFx.bloodFalls(sl, position());
            super.remove(reason);
        }

        @Override public boolean isPushable() { return false; }
        @Override protected void pushEntities() {}
        @Override public void checkDespawn() {}
        @Override public boolean shouldBeSaved() { return false; }

        // whom it fights is its master's business
        @Override public long getPersistentAngerEndTime() { return NO_ANGER_END_TIME; }
        @Override public void setPersistentAngerEndTime(long time) {}
        @Override public @Nullable EntityReference<LivingEntity> getPersistentAngerTarget() { return null; }
        @Override public void setPersistentAngerTarget(@Nullable EntityReference<LivingEntity> target) {}
        @Override public void startPersistentAngerTimer() {}
    }

    // =========================
    // Blood Armour
    // =========================

    static AbilityWheel.Result bloodArmour(ServerPlayer player, ServerLevel sl) {
        wearArmour(player, sl);
        return AbilityWheel.Result.DONE;
    }

    /** Blood Armour, for anyone. Worn again it is whole again. */
    static void wearArmour(LivingEntity caster, ServerLevel sl) {
        ConjuredArmor.of(ARMOUR).lasts(ARMOUR_TICKS).cut(ARMOUR_CUT).absorption(ARMOUR_HEARTS).onEnd(PrimogenitorBlood::burst).wear(caster);
        ARMOURED.put(caster.getUUID(), caster);
        PrimogenitorFx.armour(caster, sl, ARMOUR_TICKS);
        if (caster instanceof Player player) HudTimer.show(player, ARMOUR_TIMER, "Blood Armour", ARMOUR_TICKS, 0x8E1B2B);
    }

    /** Broken, or its time is up: it bursts around whoever wore it. */
    private static void burst(LivingEntity wearer) {
        ARMOURED.remove(wearer.getUUID());
        if (wearer instanceof Player player) HudTimer.hide(player, ARMOUR_TIMER);
        if (wearer.isRemoved() || !(wearer.level() instanceof ServerLevel sl)) return;
        PrimogenitorFx.armourBursts(wearer, sl, BURST_RADIUS);
        for (LivingEntity one : Spells.enemiesAround(wearer, sl, wearer.position(), BURST_RADIUS))
            ChaosPrimogenitor.strike(wearer, one, BURST * ChaosPrimogenitor.spell(wearer, ChaosPrimogenitor.SPELLMASTER));
    }

    /** The extra hearts are gone: it is broken. */
    private static void breakArmour() {
        for (LivingEntity wearer : List.copyOf(ARMOURED.values())) {
            if (!ConjuredArmor.isWorn(wearer, ARMOUR)) ARMOURED.remove(wearer.getUUID());
            else if (wearer.getAbsorptionAmount() <= 0) ConjuredArmor.takeOff(wearer, ARMOUR);
        }
    }

    // =========================
    // Life Burning
    // =========================

    static AbilityWheel.Result lifeBurning(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, REACH);
        if (target != null) return light(player, target, sl) ? AbilityWheel.Result.DONE
                : ChaosPrimogenitor.refuse(player, "It has no open wound to light. Look at nobody to burn your own life.");
        if (burning(player) > 1) return ChaosPrimogenitor.refuse(player, "Your life is burning already.");
        if (!burnOwn(player, sl)) return ChaosPrimogenitor.refuse(player, "You have too little life left to burn.");
        return AbilityWheel.Result.DONE;
    }

    /** Life Burning in the open wound of that target, for anyone. False: it has none. It runs in the veins: no water reaches it. */
    static boolean light(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        if (!isOpen(target)) return false;
        Object fire = new Object();
        VEINS.put(target.getUUID(), fire);
        PrimogenitorFx.lifeBurning(target, sl, BURN_TICKS);
        Later.repeat(sl, 20, BURN_TICKS, tick -> {
            if (VEINS.get(target.getUUID()) != fire || !target.isAlive() || target.level() != sl || !Spells.casterStillHere(caster, sl)) return false;
            ChaosPrimogenitor.strike(caster, target, BURNS * ChaosPrimogenitor.spell(caster, ChaosPrimogenitor.SPELLMASTER));
            return true;
        }, () -> VEINS.remove(target.getUUID(), fire));
        return true;
    }

    /** They burn their own life: stronger and faster, for half a heart a second. It goes out before it takes the last two. For anyone. */
    static boolean burnOwn(LivingEntity caster, ServerLevel sl) {
        if (caster.getHealth() < SELF_PRICE + LAST_HEARTS) return false;
        Object fire = new Object();
        BURNING.put(caster.getUUID(), fire);
        Physique.keep(caster, Attributes.MOVEMENT_SPEED, SPEED, SELF_SPEED, Operation.ADD_MULTIPLIED_BASE, true);
        PrimogenitorFx.burnsItself(caster, sl, SELF_TICKS);
        if (caster instanceof Player player) HudTimer.show(player, TIMER, "Life Burning", SELF_TICKS, 0xD9EE7A);
        Later.repeat(sl, 20, SELF_TICKS, tick -> BURNING.get(caster.getUUID()) == fire && Spells.casterStillHere(caster, sl)
                && Spells.payBlood(caster, SELF_PRICE, SELF_PRICE + LAST_HEARTS), () -> {
            if (BURNING.get(caster.getUUID()) == fire) goOut(caster);
        });
        return true;
    }

    private static void goOut(LivingEntity one) {
        BURNING.remove(one.getUUID());
        Physique.remove(one, Attributes.MOVEMENT_SPEED, SPEED);
        if (one instanceof Player player) HudTimer.hide(player, TIMER);
    }

    /** 1.4 while this one burns its own life, else 1. */
    static float burning(LivingEntity caster) { return !BURNING.isEmpty() && BURNING.containsKey(caster.getUUID()) ? SELF_MIGHT : 1; }

    // =========================
    // Events
    // =========================

    @Override public void serverTick(long time) {
        if (!ARMOURED.isEmpty()) breakArmour();
        if (time % 20 == 0 && !OPEN.isEmpty()) showWounds();
    }

    /** Everything they do: weapons too. The spells have it already (ChaosPrimogenitor.might). */
    @Override public void hurt(LivingHurtEvent event) {
        if (BURNING.isEmpty() || !(event.getSource().getEntity() instanceof LivingEntity by) || by == event.getEntity() || Spells.isSpellHit(event.getEntity())) return;
        float might = burning(by);
        if (might > 1) event.setAmount(event.getAmount() * might);
    }

    /** What a corpse of theirs takes from the living is Life as well. */
    @Override public void damaged(LivingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof Mob one) || !isCorpse(one) || !(one.level() instanceof ServerLevel sl)) return;
        UUID master = Marionette.masterId(one);
        if (master != null && sl.getEntity(master) instanceof LivingEntity lord)
            PrimogenitorLife.taken(lord, event.getEntity(), Math.min(event.getAmount(), event.getEntity().getHealth()));
    }

    @Override public void died(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        boolean corpse = isCorpse(dead);
        if (!(dead.level() instanceof ServerLevel sl) || !corpse && !(dead instanceof Figure)) return;
        if (corpse) PrimogenitorFx.bloodFalls(sl, dead.position());
        Later.run(sl, 1, () -> {                                                    // what fell apart does not get up again
            for (Fallen.Body body : Fallen.near(sl, dead.position(), 2, 20)) if (body.id().equals(dead.getUUID())) Fallen.take(body);
        });
    }

    @Override public void clearState(Player player) {
        goOut(player);
        ConjuredArmor.takeOff(player, ARMOUR);
    }

    @Override public void leaves(ServerPlayer player) {
        goOut(player);
        figures(player).forEach(Entity::discard);
    }

    @Override public void stops() {
        ARMOURED.clear();
        OPEN.clear();
        VEINS.clear();
        BURNING.clear();
    }
}

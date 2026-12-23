package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.Companion;
import net.lukario.circleofinevitability.combat.FalseBody;
import net.lukario.circleofinevitability.combat.Gaze;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Rot;
import net.lukario.circleofinevitability.status.Silence;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import org.jspecify.annotations.Nullable;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The Left Hand (key 6, Sequence 3): raised, whoever has its owner in view sees nothing but the hand.
 *
 * A heartbeat, a second to turn away, and then every enemy within REACH that looks at the caster is held: it cannot move,
 * look away or act, and rots. The holds are leases of a few ticks that are renewed while the hand is up, so nobody can be
 * left stuck, whatever happens to the caster, the server or the chunk.
 */
final class SecondLawHand implements SecondLawPart {

    static final int HAND_COST = 25000;
    static final float GROWN_PRICE = 0.5f;
    /** How long it stays up, alone and with the hand grown (Mythical Form), and the heartbeat before it (ticks). */
    static final int HAND_TICKS = 120, GROWN_TICKS = 180, HEARTBEAT = 20;
    static final double REACH = 48;
    /** Degrees off the middle of the view in which the caster still counts as seen: about the edge of the screen. */
    static final double VIEW = 50;
    static final float ROT_PER_SECOND = 20f;
    private static final int ROT_EVERY = 10;
    /** Sequence 2 and stronger tear their eyes away after this, for as long as this hand is up (ticks). */
    static final int ANGEL = 2, ANGEL_HELD = 20;
    /** A blow for this share of the caster's max health, from someone it does not hold, lowers it. */
    static final float LOWERED_BY = 0.15f;
    static final double CASTER_SLOWED = -0.6;

    private static final int LOOK_EVERY = 4, HOLD_EVERY = 2, LEASE = 12, FILL_EVERY = 5;
    private static final int KEY = 6;                           // the caster's own key still works: it lowers the hand
    private static final String SOURCE = "second_law_hand", TIMER = "second_law_hand";
    private static final int RGB = 0x6E86B8;
    private static final Identifier SLOWED = Physique.id("second_law_hand_slowed");
    private static final Set<RootRestriction> BUSY = EnumSet.of(RootRestriction.ABILITIES, RootRestriction.USE_ITEMS, RootRestriction.BLOCKS, RootRestriction.TELEPORT);

    private static final class Hand {
        final LivingEntity caster;
        final ServerLevel sl;
        final long opens, ends;
        final boolean grown;
        boolean open;
        /** Whom it holds, and for how many ticks. */
        final Map<LivingEntity, Integer> held = new HashMap<>();
        /** Who has torn their eyes away. */
        final Set<UUID> free = new HashSet<>();

        Hand(LivingEntity caster, ServerLevel sl, int warning, int ticks) {
            this.caster = caster;
            this.sl = sl;
            this.opens = sl.getGameTime() + warning;
            this.ends = opens + ticks;
            this.grown = SecondLawForms.isHandGrown(caster);
        }

        String source() {
            return SOURCE + "_" + caster.getUUID();
        }
    }

    private static final Map<UUID, Hand> HANDS = new HashMap<>();

    @Override public void setUp() {
        // the key only lowers it: every other pick is refused, and so is this one while somebody else holds them
        Silence.addCastsThrough((player, key) -> key == KEY && isRaised(player) && Root.ticksLeft(player, RootRestriction.ATTACK) <= 0);
    }

    // =========================
    // Raising and lowering
    // =========================

    static AbilityWheel.Result theLeftHand(ServerPlayer player, ServerLevel sl) {
        if (isRaised(player)) {
            lower(player);
            return AbilityWheel.Result.FREE;
        }
        return raise(player, sl, SecondLawForms.isHandGrown(player) ? GROWN_TICKS : HAND_TICKS) ? AbilityWheel.Result.DONE : AbilityWheel.Result.REFUSED;
    }

    /** What it costs now: half with the hand grown. For .costBy(...) of its entry. */
    static int priceNow(ServerPlayer player, int cost) {
        return SecondLawForms.isHandGrown(player) ? Math.round(cost * GROWN_PRICE) : cost;
    }

    /** From the heartbeat on. */
    static boolean isRaised(LivingEntity caster) {
        return HANDS.containsKey(caster.getUUID());
    }

    /** The heartbeat, then the hand (mobs use it too). */
    static boolean raise(LivingEntity caster, ServerLevel sl, int ticks) {
        if (isRaised(caster) || !caster.isAlive() || ticks <= 0) return false;
        int warning = SecondLawTime.skipsBeginning(caster) ? 0 : HEARTBEAT;
        Hand hand = new Hand(caster, sl, warning, ticks);
        HANDS.put(caster.getUUID(), hand);
        if (warning > 0) SecondLawFxHighest.heartbeat(sl, caster);
        if (caster instanceof Player player) HudTimer.show(player, TIMER, "The Left Hand", warning + ticks, RGB);
        burden(hand);
        if (warning == 0) opens(hand);
        return true;
    }

    static void lower(LivingEntity caster) {
        Hand hand = HANDS.remove(caster.getUUID());
        if (hand == null) return;
        for (LivingEntity one : List.copyOf(hand.held.keySet())) release(hand, one);
        for (LivingEntity body : List.of(hand.caster, caster)) {              // not the same one after a respawn
            Root.removeOwned(body, SOURCE);
            Physique.remove(body, Attributes.MOVEMENT_SPEED, SLOWED);
        }
        if (caster instanceof Player player) HudTimer.hide(player, TIMER);
        SecondLawFxHighest.handFalls(hand.sl, hand.caster);
    }

    /** The caster walks slowly and can do nothing else. */
    private static void burden(Hand hand) {
        Root.applyOwned(hand.caster, SOURCE, LEASE, BUSY);
        Physique.keep(hand.caster, Attributes.MOVEMENT_SPEED, SLOWED, CASTER_SLOWED, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, true);
    }

    private static void opens(Hand hand) {
        hand.open = true;
        SecondLawFxHighest.handRises(hand.sl, hand.caster, (int) (hand.ends - hand.opens), hand.grown);
        look(hand);
    }

    // =========================
    // Whoever looks
    // =========================

    /** Whether this one has the caster in view now: within reach, on the screen (or before a mob's face), and not behind a wall. */
    static boolean sees(LivingEntity viewer, LivingEntity caster) {
        return !Blind.isBlind(viewer) && !viewer.isSleeping() && Gaze.lookingAt(viewer, caster, VIEW, REACH);
    }

    private static void look(Hand hand) {
        for (LivingEntity one : Spells.enemiesAround(hand.caster, hand.sl, hand.caster.position(), REACH)) {
            if (hand.held.containsKey(one) || hand.free.contains(one.getUUID()) || !sees(one, hand.caster)) continue;
            hand.held.put(one, 0);
            hold(hand, one);
            if (one instanceof ServerPlayer player) SecondLawFxHighest.handFills(player, hand.caster);
            SecondLawFxHighest.handHolds(hand.sl, one);
        }
    }

    private static boolean isLost(Hand hand, LivingEntity one) {
        return !Spells.casterStillHere(one, hand.sl) || !Spells.isEnemy(hand.caster, one)
                || Spells.distanceToBody(one, hand.caster.position()) > REACH || !Spells.clearLine(one, hand.sl, one.getEyePosition(), hand.caster.getEyePosition());
    }

    private static void hold(Hand hand, LivingEntity one) {
        Root.applyOwned(one, hand.source(), LEASE, RootRestriction.EVERYTHING);
        if (one instanceof ServerPlayer player) player.lookAt(EntityAnchorArgument.Anchor.EYES, hand.caster.getEyePosition());
        else Spells.face(one, hand.caster.getEyePosition());
    }

    private static void release(Hand hand, LivingEntity one) {
        hand.held.remove(one);
        Root.removeOwned(one, hand.source());
    }

    /** One tick for everyone it holds. */
    private static void holding(Hand hand, long now) {
        Set<UUID> harmed = new HashSet<>();                     // the owner of five clones suffers once
        for (LivingEntity one : List.copyOf(hand.held.keySet())) {
            if (isLost(hand, one)) {
                release(hand, one);
                continue;
            }
            int held = hand.held.merge(one, 1, Integer::sum);
            if (held % ROT_EVERY == 0) {
                LivingEntity bears = ownerOf(one);
                if (bears == null || !Spells.isEnemy(hand.caster, bears)) bears = one;
                if (harmed.add(bears.getUUID())) Rot.add(bears, hand.caster, ROT_PER_SECOND * ROT_EVERY / 20f);
                if (!HANDS.containsKey(hand.caster.getUUID())) return;
            }
            if (SequenceGap.sequenceOf(one) <= ANGEL && held >= ANGEL_HELD) {
                hand.free.add(one.getUUID());
                release(hand, one);
                Spells.tell(one, Component.literal("You tear your eyes away from the hand."));
                continue;
            }
            if (held % HOLD_EVERY == 0) hold(hand, one);
            if (held % FILL_EVERY == 0 && one instanceof ServerPlayer player) SecondLawFxHighest.handFills(player, hand.caster);
            if (held % 20 == 0) SecondLawFxHighest.handHolds(hand.sl, one);
        }
    }

    /** Whose eyes these really are: the owner of a clone, a summon, a puppet or a projection. Null: its own. */
    static @Nullable LivingEntity ownerOf(LivingEntity one) {
        UUID id = Marionette.isMarionette(one) ? Marionette.masterId(one) : null;
        if (id == null) id = Construct.ownerOf(one);
        if (id == null) id = FalseBody.ownerId(one);
        if (id == null) id = Companion.ownerOf(one);
        if (id == null || !(one.level() instanceof ServerLevel sl)) return null;
        LivingEntity owner = sl.getEntity(id) instanceof LivingEntity living ? living : sl.getServer().getPlayerList().getPlayer(id);
        return owner != null && owner.isAlive() ? owner : null;
    }

    // =========================
    // Moments
    // =========================

    @Override public void serverTick(long time) {
        for (Hand hand : List.copyOf(HANDS.values())) {
            long now = hand.sl.getGameTime();
            if (!Spells.casterStillHere(hand.caster, hand.sl) || now >= hand.ends) {
                lower(hand.caster);
                continue;
            }
            if (now % HOLD_EVERY == 0) burden(hand);
            if (!hand.open) {
                if (now >= hand.opens) opens(hand);
                continue;
            }
            if (now % LOOK_EVERY == 0) look(hand);
            holding(hand, now);
        }
    }

    /** While it is raised its owner strikes nobody by hand. */
    @Override public boolean attacked(LivingAttackEvent event) {
        return !HANDS.isEmpty() && event.getSource().getEntity() instanceof LivingEntity attacker && isRaised(attacker)
                && Spells.isMelee(event.getSource(), event.getEntity()) && !Spells.isSpellHit(event.getEntity());
    }

    /** One heavy blow from someone who is not looking lowers it. */
    @Override public void damaged(LivingDamageEvent event) {
        Hand hand = HANDS.isEmpty() ? null : HANDS.get(event.getEntity().getUUID());
        if (hand == null || !(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == hand.caster || hand.held.containsKey(attacker)) return;
        if (event.getAmount() < hand.caster.getMaxHealth() * LOWERED_BY) return;
        lower(hand.caster);
        Spells.tell(hand.caster, Component.literal("The blow forces your hand down."));
    }

    @Override public void clearState(Player player) {
        lower(player);
        Physique.remove(player, Attributes.MOVEMENT_SPEED, SLOWED);
    }

    @Override public void leaves(ServerPlayer player) {
        lower(player);
        for (Hand hand : HANDS.values()) if (hand.held.containsKey(player)) release(hand, player);
    }

    @Override public void stops() {
        for (Hand hand : List.copyOf(HANDS.values())) lower(hand.caster);
        HANDS.clear();
    }
}

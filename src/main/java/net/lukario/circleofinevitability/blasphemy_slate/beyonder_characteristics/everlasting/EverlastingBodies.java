package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.AimCreature;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Decree;
import net.lukario.circleofinevitability.status.KeySeal;
import net.lukario.circleofinevitability.status.Parasite;
import net.lukario.circleofinevitability.status.ParasiteControl;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.WallWalk;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jspecify.annotations.Nullable;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Key 7, Take a Body: a mind that needs no body of its own borrows one.
 *
 *   a creature   it is steered for a minute (status/Parasite, status/ParasiteControl) and hits twice as hard. Whoever was lived in is
 *                Enthralled afterwards
 *   a player     held for 3 seconds, and once a second strikes the nearest friend of theirs. Then nobody takes them for 10 seconds
 *   a block      unseen and untouched inside it for 20 seconds, and harmless: a voice from the wall still speaks (keys 2 and 3)
 *
 * The same pick on something else moves on, for nothing; but the whole journey lasts no longer than JOURNEY, and moving on does not make it
 * longer. Holding sneak steps out.
 */
final class EverlastingBodies implements EverlastingPart {

    // =========================
    // Costs (spirituality)
    // =========================
    static final int BODY_COST = 24000;

    static final double RANGE = 24;
    private static final double ANGLE = 4;
    /** The longest stay in each, and in all of them together. */
    static final int CREATURE_TICKS = 1200, PLAYER_TICKS = 60, BLOCK_TICKS = 400, JOURNEY = 1200;
    /** Nobody takes a player's body again before they have had it back for this long. */
    static final int PLAYER_BREATH = 200;
    static final float HITS = 2;
    /** Whoever steers a player looks this far for a friend of theirs to strike, once every so many ticks. */
    static final double FRIEND_REACH = 6;
    static final int FRIEND_EVERY = 20;
    /** Sneak is held this long to step out: shorter opens a wheel. */
    static final int SNEAK_OUT = 12;

    /** Input counts for 2 s, walks as it does, runs 1.4 times as fast, reach 3, a blow a second, 4 for whoever has no blow of its own. */
    private static final ParasiteControl.Settings STEERING = new ParasiteControl.Settings(40, 1.0, 1.4, 3.0, 20, 4f, 24, 30, 24);

    /** The keys that work without a body: Commentary, Oratory, and this one. */
    private static final Set<Integer> KEYS = Set.of(2, 3, 7);
    private static final int ALL_KEYS = 7;

    private static final String IN_BLOCK = "everlasting_in_block", TIMER = "everlasting_take_a_body", LIVED_IN = "everlasting_lived_in";
    /** Saved while they are inside a block: whatever ended the server, they can fly and move again. */
    private static final String PINNED = "everlasting_pinned";
    private static final Set<RootRestriction> NO_HANDS = EnumSet.of(RootRestriction.ATTACK, RootRestriction.USE_ITEMS, RootRestriction.BLOCKS, RootRestriction.JUMP);
    private static final int SPARE = 10, ROOM = 4, SOFT_LANDING = 100;
    /** Further than this from the middle of the block: something has taken them away. */
    private static final double PULLED_OUT = 2;
    private static final float NORMAL_FLIGHT = 0.05f;

    /** One stay in a block. */
    private static final class Stay {
        final ServerPlayer who;
        final ServerLevel in;
        final BlockPos block;
        /** Where they stand inside it, and where they went in: in front of it. */
        final Vec3 feet, door;
        final long until;
        int sneaked;

        Stay(ServerPlayer who, ServerLevel in, BlockPos block, Vec3 feet, Vec3 door, long until) {
            this.who = who;
            this.in = in;
            this.block = block;
            this.feet = feet;
            this.door = door;
            this.until = until;
        }
    }

    private static final Map<UUID, Stay> STAYS = new HashMap<>();
    /** Who lives in a creature of ours: the body, by its host, and the time sneak is held, by the player. */
    private static final Map<UUID, UUID> HOSTS = new HashMap<>();
    private static final Map<UUID, Integer> SNEAKED = new HashMap<>();
    /** When the whole journey is over (game time). */
    private static final Map<UUID, Long> JOURNEYS = new HashMap<>();
    /** Players who have just got their body back, and until when it is safe (game time). */
    private static final Map<UUID, Long> RELEASED = new HashMap<>();

    static final Parasite.Hooks HOOKS = new Parasite.Hooks() {
        @Override public void entered(ServerPlayer mind, LivingEntity host, ServerLevel sl) {
            HOSTS.put(host.getUUID(), mind.getUUID());
            EverlastingFxHighest.bodyTaken(sl, mind, host);
            if (host instanceof Player) Root.applyOwned(host, LIVED_IN, PLAYER_TICKS, EnumSet.of(RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.TELEPORT, RootRestriction.USE_ITEMS, RootRestriction.BLOCKS, RootRestriction.ABILITIES));
        }

        @Override public void tick(ServerPlayer mind, LivingEntity host, ServerLevel sl, int ticks) {
            if (ticks % 20 == 0) EverlastingFxHighest.bodyHeld(sl, host);
            if (host instanceof Player held && ticks % FRIEND_EVERY == FRIEND_EVERY / 2) strikesFriend(mind, held, sl);
            int sneaked = mind.isShiftKeyDown() ? SNEAKED.merge(mind.getUUID(), 1, Integer::sum) : 0;
            if (sneaked == 0) SNEAKED.remove(mind.getUUID());
            else if (sneaked >= SNEAK_OUT) Parasite.leave(mind, Parasite.End.LEFT);
        }

        @Override public void left(ServerPlayer mind, @Nullable LivingEntity host, ServerLevel sl, Parasite.End why) {
            HOSTS.values().remove(mind.getUUID());
            SNEAKED.remove(mind.getUUID());
            HudTimer.hide(mind, TIMER);
            EverlastingFxHighest.bodyLeft(sl, host == null ? mind.position() : host.getBoundingBox().getCenter());
            if (host instanceof Player) {
                Root.removeOwned(host, LIVED_IN);
                RELEASED.put(host.getUUID(), sl.getGameTime() + PLAYER_BREATH);
            }
            if (host != null && host.isAlive()) Resonance.set(mind, host, Resonance.MAX);
        }

        @Override public boolean allowsKey(int key) { return KEYS.contains(key); }

        @Override public ParasiteControl.Settings control(LivingEntity host) { return STEERING; }
    };

    @Override public void setUp() {
        // what they say from inside is not meant for the body they say it with
        Spells.addAllyCheck((caster, other) -> caster instanceof Player && isBodyOf(other, caster));
    }

    // =========================
    // The cast
    // =========================

    static AbilityWheel.Result takeABody(ServerPlayer player, ServerLevel sl) {
        LivingEntity host = Parasite.hostOf(player);
        if (host != null && !isBodyOf(host, player)) return Everlasting.refuse(player, "You are in somebody else's body already.");
        LivingEntity creature = aimedAt(player, sl);
        BlockHitResult block = creature == null ? blockAimedAt(player, sl) : null;
        if (creature == null && block == null) return Everlasting.refuse(player, "Look at a creature or a block.");
        String why = creature != null ? whyNot(player, creature) : whyNotBlock(player, sl, block.getBlockPos());
        if (!why.isEmpty()) return Everlasting.refuse(player, why);

        boolean movesOn = isInside(player);
        long end = movesOn ? JOURNEYS.getOrDefault(player.getUUID(), sl.getGameTime() + JOURNEY) : sl.getGameTime() + JOURNEY;
        if (movesOn) leave(player);
        JOURNEYS.put(player.getUUID(), end);
        int left = (int) Math.max(20, end - sl.getGameTime());
        boolean done = creature != null ? enter(player, creature, left) : enter(player, sl, block, left);
        if (!done) return Everlasting.refuse(player, "There is no way in.");
        return movesOn ? AbilityWheel.Result.FREE : AbilityWheel.Result.DONE;
    }

    /** Where their eyes are: the body they are in, or the face of the block they are in that they look through. */
    private static Vec3 eyes(ServerPlayer player) {
        LivingEntity host = Parasite.hostOf(player);
        if (host != null) return host.getEyePosition();
        Stay stay = STAYS.get(player.getUUID());
        if (stay == null) return player.getEyePosition();
        Vec3 middle = Vec3.atCenterOf(stay.block), look = player.getLookAngle();
        return new AABB(stay.block).clip(middle.add(look.scale(3)), middle).orElse(middle).add(look.scale(0.05));
    }

    private static @Nullable LivingEntity aimedAt(ServerPlayer player, ServerLevel sl) {
        if (!isInside(player)) return AimCreature.pick(player, sl, RANGE, ANGLE);
        Vec3 from = eyes(player);
        BlockHitResult wall = clip(player, sl, from);
        return Spells.firstEnemyOnLine(player, sl, from, wall.getLocation(), 0.4);
    }

    private static @Nullable BlockHitResult blockAimedAt(ServerPlayer player, ServerLevel sl) {
        BlockHitResult hit = clip(player, sl, eyes(player));
        return hit.getType() == HitResult.Type.BLOCK ? hit : null;
    }

    private static BlockHitResult clip(ServerPlayer player, ServerLevel sl, Vec3 from) {
        return sl.clip(new ClipContext(from, from.add(player.getLookAngle().scale(RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
    }

    /** Why there is no room for them in this one, or "". */
    static String whyNot(ServerPlayer player, LivingEntity creature) {
        if (creature instanceof Player && !Spells.isEnemy(player, creature)) return "Not a friend.";
        if (Spells.isNaturalBoss(creature) || Spells.isBoss(creature) && !(creature instanceof Player) && !Beyonders.isBeyonder(creature)) return "That one is too much for you.";
        if (SequenceGap.stronger(creature, player)) return "It is stronger than you. There is no room beside it.";
        if (EverlastingPassives.isCollected(creature)) return "Its mind is shut.";
        if (Parasite.isHost(creature)) return "Somebody lives in it already.";
        if (creature.level().getGameTime() < RELEASED.getOrDefault(creature.getUUID(), 0L)) return "They have only just got their body back.";
        return creature instanceof Player other && (other.isCreative() || other.isSpectator()) ? "There is no way in." : "";
    }

    private static String whyNotBlock(ServerPlayer player, ServerLevel sl, BlockPos block) {
        Stay stay = STAYS.get(player.getUUID());
        if (stay != null && stay.block.equals(block)) return "You are in it already.";
        if (!Teleport.canGo(player)) return "Something holds you where you are.";
        if (Decree.forbids(player, Decree.Rule.CONCEALMENT)) return "Nothing can hide here.";
        return holds(sl, block) ? "" : "There is nothing there to be inside of.";
    }

    /** Is there enough of this block to hide in. */
    private static boolean holds(ServerLevel sl, BlockPos block) {
        return sl.getWorldBorder().isWithinBounds(block) && !sl.getBlockState(block).getCollisionShape(sl, block).isEmpty();
    }

    // =========================
    // Asking about it
    // =========================

    static boolean isInside(Entity who) {
        return HOSTS.containsValue(who.getUUID()) || STAYS.containsKey(who.getUUID());
    }

    static boolean isInBlock(Entity who) {
        return STAYS.containsKey(who.getUUID());
    }

    /** Is this body the one they live in now. */
    static boolean isBodyOf(Entity host, Entity mind) {
        return !HOSTS.isEmpty() && mind.getUUID().equals(HOSTS.get(host.getUUID()));
    }

    // =========================
    // In and out
    // =========================

    /** Into a creature or a player, for so many ticks at most (a player: PLAYER_TICKS). */
    static boolean enter(ServerPlayer player, LivingEntity host, int most) {
        int ticks = Math.min(most, host instanceof Player ? PLAYER_TICKS : CREATURE_TICKS);
        if (!Parasite.canEnter(player, host)) return false;
        EverlastingForms.end(player);
        if (!Parasite.enter(player, host, ticks, HOOKS)) return false;
        HudTimer.show(player, TIMER, host instanceof Player ? "Their body" : "Its body", ticks, EverlastingFx.LILAC & 0xFFFFFF);
        EverlastingOratory.over(player, "You look out of its eyes. Hold sneak to step out.");
        return true;
    }

    private static boolean enter(ServerPlayer player, ServerLevel sl, BlockHitResult hit, int most) {
        BlockPos block = hit.getBlockPos();
        Vec3 door = hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getUnitVec3i()).scale(0.6)).subtract(0, 0.5, 0);
        int ticks = Math.min(most, BLOCK_TICKS);
        Vec3 feet = Vec3.atCenterOf(block).subtract(0, player.getEyeHeight(), 0);
        EverlastingForms.end(player);
        EverlastingSongs.stop(player);
        if (!Teleport.of(player).go(sl, feet)) return false;
        STAYS.put(player.getUUID(), new Stay(player, sl, block, feet, door, sl.getGameTime() + ticks));
        Concealment.hide(player, ticks + SPARE);
        Root.applyOwned(player, IN_BLOCK, ticks + SPARE, NO_HANDS);
        for (int key = 1; key <= ALL_KEYS; key++) if (!KEYS.contains(key)) KeySeal.seal(player, key, ticks);
        player.getPersistentData().putBoolean(PINNED, true);
        flySpeed(player, 0);
        WallWalk.start(player, IN_BLOCK);
        HudTimer.show(player, TIMER, "In the " + sl.getBlockState(block).getBlock().getName().getString(), ticks, EverlastingFx.LILAC & 0xFFFFFF);
        EverlastingFxHighest.bodyTaken(sl, player, player);
        EverlastingOratory.over(player, "Nobody looks twice at a wall. Hold sneak to step out.");
        return true;
    }

    /** Out of whatever they are in, now. Nothing happens when they are in nothing of this. */
    static void leave(ServerPlayer player) {
        if (HOSTS.containsValue(player.getUUID())) Parasite.leave(player, Parasite.End.LEFT);
        Stay stay = STAYS.get(player.getUUID());
        if (stay != null) comeOut(stay, true);
    }

    /** Out of the block, in front of it if they were not taken elsewhere meanwhile. */
    private static void comeOut(Stay stay, boolean inFront) {
        ServerPlayer player = stay.who;
        STAYS.remove(player.getUUID());
        unpin(player);
        if (player.isAlive() && inFront && player.level() == stay.in) {
            Vec3 spot = SafeSpots.landing(player, stay.in, stay.door, ROOM, false);
            if (spot != null) Teleport.of(player).ignoringTeleportRoots().fallGuard(SOFT_LANDING).go(stay.in, spot);
        }
        WallWalk.stop(player, IN_BLOCK);                  // only now: it puts whoever is still inside a wall out of it
        EverlastingFxHighest.bodyLeft(stay.in, stay.door);
    }

    /** Takes everything off that kept them in a block. */
    private static void unpin(ServerPlayer player) {
        if (!player.getPersistentData().contains(PINNED)) return;
        player.getPersistentData().remove(PINNED);
        flySpeed(player, NORMAL_FLIGHT);
        Root.removeOwned(player, IN_BLOCK);
        Concealment.reveal(player);
        for (int key = 1; key <= ALL_KEYS; key++) if (!KEYS.contains(key) && KeySeal.ticksLeft(player, key) <= BLOCK_TICKS) KeySeal.unseal(player, key);
        HudTimer.hide(player, TIMER);
    }

    private static void flySpeed(Player player, float speed) {
        if (player.getAbilities().getFlyingSpeed() == speed) return;
        player.getAbilities().setFlyingSpeed(speed);
        player.onUpdateAbilities();
    }

    // =========================
    // While it lasts
    // =========================

    @Override public void serverTick(long time) {
        if (!STAYS.isEmpty()) for (Stay stay : List.copyOf(STAYS.values())) stays(stay);
        if (time % 100 != 0) return;
        JOURNEYS.values().removeIf(end -> end + JOURNEY < time);
        RELEASED.values().removeIf(until -> until <= time);
    }

    /** One tick in a block. */
    private static void stays(Stay stay) {
        ServerPlayer player = stay.who;
        long left = stay.until - stay.in.getGameTime();
        stay.sneaked = player.isShiftKeyDown() ? stay.sneaked + 1 : 0;
        if (!player.isAlive() || player.isRemoved() || player.level() != stay.in || player.position().distanceToSqr(stay.feet) > PULLED_OUT * PULLED_OUT) comeOut(stay, false);
        else if (left <= 0 || stay.sneaked >= SNEAK_OUT || !holds(stay.in, stay.block) || !Concealment.isHidden(player)) comeOut(stay, true);
        else {
            player.setDeltaMovement(Vec3.ZERO);
            if (left % 20 == 0) EverlastingFxHighest.inThing(stay.in, Vec3.atCenterOf(stay.block));
        }
    }

    /** Their own hand goes against their own friend, with whatever it holds. Whom it struck, or null. */
    static @Nullable LivingEntity strikesFriend(ServerPlayer mind, Player held, ServerLevel sl) {
        List<LivingEntity> friends = Spells.livingAround(held, sl, held.position(), FRIEND_REACH);
        friends.removeIf(one -> one == mind || !Spells.isFriend(held, one) || !held.hasLineOfSight(one));
        LivingEntity friend = Spells.nearest(friends, held);
        if (friend == null) return null;
        Spells.faceNow(held, friend.getEyePosition());
        held.swing(InteractionHand.MAIN_HAND, true);
        friend.invulnerableTime = 0;
        friend.hurt(sl.damageSources().playerAttack(held), (float) held.getAttributeValue(Attributes.ATTACK_DAMAGE));
        return friend;
    }

    /** Whatever they live in does twice the harm. */
    @Override public void hurt(LivingHurtEvent event) {
        if (!HOSTS.isEmpty() && event.getSource().getEntity() instanceof LivingEntity striker && striker != event.getEntity() && HOSTS.containsKey(striker.getUUID()))
            event.setAmount(event.getAmount() * HITS);
    }

    // =========================
    // Coming and going
    // =========================

    @Override public void clearState(Player player) {
        if (!(player instanceof ServerPlayer one)) return;
        leave(one);
        unpin(one);                                       // the server stopped while they were in a wall
        JOURNEYS.remove(player.getUUID());
    }

    @Override public void leaves(ServerPlayer player) {
        leave(player);
        JOURNEYS.remove(player.getUUID());
    }

    @Override public void stops() {
        for (Stay stay : List.copyOf(STAYS.values())) comeOut(stay, true);
        HOSTS.clear();
        SNEAKED.clear();
        JOURNEYS.clear();
        RELEASED.clear();
    }
}

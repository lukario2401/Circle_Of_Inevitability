package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.combat.FalseBody;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Likeness;
import net.lukario.circleofinevitability.combat.Offspring;
import net.lukario.circleofinevitability.combat.PlainField;
import net.lukario.circleofinevitability.combat.Projection;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Dispel;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.Exposed;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.KeySeal;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Phase;
import net.lukario.circleofinevitability.status.Seal;
import net.lukario.circleofinevitability.status.SpellSeal;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Key 7 of the Chaos Primogenitor Pathway, the group "Reality": Broken Pillar (while it stands only what is real counts near it) and All
 * Things Have Spirit (whatever is looked at gets up). What gets up is the list THINGS, what a giant is made of the list MATTERS.
 * Weapons and armour: PrimogenitorArms. The passive of Sequence 2: PrimogenitorWorld. Both get their events from here.
 */
final class PrimogenitorReality implements PrimogenitorPart {

    // =========================
    // Numbers
    // =========================

    static final double PILLAR_REACH = 64, PILLAR_HITS = 6, REAL = 24;
    static final int PILLAR_FALLS = 24, PILLAR_STANDS = 400;
    static final float PILLAR_DAMAGE = 90;
    /** What is left of an enemy's abilities near it. */
    static final float ABILITIES = 0.6f;
    /** How often it looks who hides or is held near it. */
    private static final int LOOKS_EVERY = 5;
    private static final double BELOW = 1.5;
    private static final String PILLAR = "chaos_primogenitor_pillar";

    static final double SPIRIT_REACH = 32;
    static final int GIANT_TICKS = 1200;
    /** More than so many at once, and the oldest falls. */
    static final int GIANTS = 3;
    static final int GIANT_STRIKES = 20;
    /** An iron golem is 2.7 high: 5 blocks, or as big as there is room for. */
    private static final float[] SIZES = {1.85f, 1.4f, 1};
    private static final double GOLEM_WIDE = 1.4, GOLEM_HIGH = 2.7, GIANT_SPEED = 1.25;
    static final int BLINDS = 40, FREEZES = 30;
    private static final String GIANT = "chaos_primogenitor_giant";

    // =========================
    // Broken Pillar
    // =========================

    private record Pillar(LivingEntity caster, ServerLevel sl, Vec3 at, UUID id) {
        boolean covers(LivingEntity one) {
            Vec3 way = one.position().subtract(at);
            return one.level() == sl && way.horizontalDistanceSqr() <= REAL * REAL && way.y >= -BELOW && way.y <= REAL;
        }
    }

    /** By whoever called it down. */
    private static final Map<UUID, Pillar> PILLARS = new HashMap<>();

    static AbilityWheel.Result brokenPillar(ServerPlayer player, ServerLevel sl) {
        dropPillar(player, Spells.aimGround(player, sl, PILLAR_REACH), sl);
        return AbilityWheel.Result.DONE;
    }

    /** Broken Pillar on that spot, for anyone. The one they had before crumbles when it lands. */
    static void dropPillar(LivingEntity caster, Vec3 at, ServerLevel sl) {
        PrimogenitorFxHighest.pillarFalls(caster, sl, at, PILLAR_FALLS);
        Later.run(sl, PILLAR_FALLS, () -> {
            if (Spells.casterStillHere(caster, sl)) lands(caster, at, sl);
        });
    }

    private static void lands(LivingEntity caster, Vec3 at, ServerLevel sl) {
        for (LivingEntity one : Spells.enemiesAround(caster, sl, at, PILLAR_HITS))
            ChaosPrimogenitor.strike(caster, one, PILLAR_DAMAGE * ChaosPrimogenitor.might(caster, ChaosPrimogenitor.SUPREME));
        Pillar pillar = new Pillar(caster, sl, at, UUID.randomUUID());
        PlainField.at(at, REAL).height(REAL).lasts(PILLAR_STANDS).abilities(ABILITIES).blows(1).noTeleports()
                .spares(one -> Spells.isFriend(caster, one))
                .onEnd(() -> crumbles(pillar))
                .open(caster, sl, PILLAR);
        PILLARS.put(caster.getUUID(), pillar);
        PrimogenitorFxHighest.pillarStands(sl, at, REAL, PILLAR_STANDS, pillar.id);
        if (caster instanceof Player player) HudTimer.show(player, PILLAR, "Broken Pillar", PILLAR_STANDS, 0xF1E6CF);
        onlyReal(pillar);
    }

    private static void crumbles(Pillar pillar) {
        PILLARS.remove(pillar.caster.getUUID(), pillar);
        PrimogenitorFxHighest.pillarEnds(pillar.sl, pillar.at, pillar.id);
        if (pillar.caster instanceof Player player) HudTimer.hide(player, PILLAR);
    }

    static boolean pillarStands(LivingEntity caster) { return PILLARS.containsKey(caster.getUUID()); }

    /** Near a pillar, whoever called it down: nobody goes anywhere but on foot. */
    private static boolean isNearPillar(LivingEntity one) {
        if (PILLARS.isEmpty()) return false;
        for (Pillar pillar : PILLARS.values()) if (pillar.covers(one)) return true;
        return false;
    }

    /** Near a pillar of their own or of a friend: nobody seals, exiles or moves them. */
    static boolean isHeldByReality(LivingEntity one) {
        if (PILLARS.isEmpty()) return false;
        for (Pillar pillar : PILLARS.values()) if (pillar.covers(one) && Spells.isFriend(pillar.caster, one)) return true;
        return false;
    }

    private static void onlyReal(Pillar pillar) {
        AABB box = new AABB(pillar.at, pillar.at).inflate(REAL + 1);
        for (LivingEntity one : pillar.sl.getEntitiesOfClass(LivingEntity.class, box, pillar::covers)) {
            if (isIllusion(pillar, one)) {
                PrimogenitorFxHighest.onlyReal(one, pillar.sl);
                unmake(one);
                continue;
            }
            if (Spells.isFriend(pillar.caster, one)) free(one, pillar.sl);
            comesOut(one, pillar.sl);
        }
    }

    /** A false body, a phantom, a double with a player's face that an enemy sent. A child has its face by right. */
    private static boolean isIllusion(Pillar pillar, LivingEntity one) {
        if (FalseBody.isFalse(one))
            return !(FalseBody.ownerId(one) instanceof UUID owner && pillar.sl.getEntity(owner) instanceof LivingEntity whose && Spells.isFriend(pillar.caster, whose));
        if (Offspring.isOffspring(one) || Spells.isFriend(pillar.caster, one)) return false;
        return Projection.is(one) || Marionette.isSummoned(one) && Likeness.faceOf(one) != null;
    }

    private static void unmake(LivingEntity one) {
        if (FalseBody.isFalse(one)) FalseBody.end(one);
        else if (Projection.is(one) && one instanceof Mob shade) Projection.fade(shade);
        else Dispel.unmake(one);
    }

    /** Whatever hides or is between two worlds is here. Summoned bodies under a model of their own are left alone. */
    private static void comesOut(LivingEntity one, ServerLevel sl) {
        if (Construct.isBuilt(one) || Marionette.isSummoned(one) || Exile.isExiled(one)) return;
        if (Phase.isPhased(one) || Concealment.isHidden(one) || Unnoticed.isUnnoticed(one)) PrimogenitorFxHighest.onlyReal(one, sl);
        if (Phase.isPhased(one)) Phase.leave(one);
        Exposed.apply(one, LOOKS_EVERY * 2);
    }

    /** No seal and no banishment holds this one. */
    private static void free(LivingEntity one, ServerLevel sl) {
        boolean held = Exile.isExiled(one) || Seal.isSealed(one) || AbilityLock.isLocked(one);
        if (Exile.isExiled(one)) Exile.bringBack(one);
        if (Seal.isSealed(one)) Seal.lift(one);
        if (AbilityLock.isLocked(one)) AbilityLock.lift(one);
        SpellSeal.unsealAll(one);
        if (one instanceof Player player) KeySeal.unsealAll(player);
        if (held) PrimogenitorFxHighest.onlyReal(one, sl);
    }

    // =========================
    // All Things Have Spirit: what gets up
    // =========================

    /** What is looked at: someone, or (target null) a block, or (both null) nothing. 'at' is where a giant would stand. */
    record Looked(LivingEntity caster, ServerLevel sl, @Nullable LivingEntity target, @Nullable BlockPos block, Vec3 at) {
        boolean friend() { return target != null && Spells.isFriend(caster, target); }
    }

    @FunctionalInterface interface Wakes { boolean up(Looked looked); }

    /** One thing with a spirit: when it is this one, and how it gets up (false: it cannot). The first that fits counts. */
    record Thing(String id, Predicate<Looked> fits, Wakes wakes, String refused) {}

    static final List<Thing> THINGS = new ArrayList<>(List.of(
            new Thing("friends_weapon", Looked::friend, looked -> PrimogenitorArms.weaponLearns(looked.target, looked.sl), "They hold nothing that could learn to fight."),
            new Thing("enemys_weapon", looked -> looked.target != null && PrimogenitorArms.isArmed(looked.target),
                    looked -> PrimogenitorArms.armsItself(looked.caster, looked.target, looked.sl), "It does not let go."),
            new Thing("enemys_armour", looked -> looked.target != null && PrimogenitorArms.pieces(looked.target) > 0,
                    looked -> PrimogenitorArms.armourCloses(looked.caster, looked.target, looked.sl), "It wears nothing."),
            new Thing("ground", looked -> looked.block != null && !looked.sl.getBlockState(looked.block).isAir(),
                    looked -> wakeGiant(looked.caster, looked.block, looked.at, looked.sl) != null, "There is no room for it to get up."),
            new Thing("own_weapon", looked -> looked.target == null, looked -> PrimogenitorArms.weaponLearns(looked.caster, looked.sl), "You hold nothing that could learn to fight.")));

    static AbilityWheel.Result allThingsHaveSpirit(ServerPlayer player, ServerLevel sl) {
        String why = wake(look(player, sl));
        return why.isEmpty() ? AbilityWheel.Result.DONE : ChaosPrimogenitor.refuse(player, why);
    }

    /** It gets up, for anyone. Why it does not, or "". */
    static String wake(Looked looked) {
        for (Thing thing : THINGS) {
            if (!thing.fits.test(looked)) continue;
            if (!thing.wakes.up(looked)) return thing.refused;
            PrimogenitorFxHighest.spiritWakes(looked.caster, looked.sl, looked.target != null ? looked.target.getBoundingBox().getCenter() : looked.at);
            return "";
        }
        return "Nothing there has a spirit.";
    }

    private static Looked look(LivingEntity caster, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(caster, sl, SPIRIT_REACH);
        if (target == null) target = Spells.aimAlly(caster, sl, SPIRIT_REACH);
        if (target != null) return at(caster, target, sl);
        Vec3 eye = caster.getEyePosition();
        BlockHitResult hit = sl.clip(new ClipContext(eye, eye.add(caster.getLookAngle().scale(SPIRIT_REACH)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        if (hit.getType() != HitResult.Type.BLOCK) return new Looked(caster, sl, null, null, caster.position());
        Direction side = hit.getDirection();
        Vec3 before = hit.getLocation().add(side.getStepX() * 1.5, side.getStepY() * 0.1, side.getStepZ() * 1.5);           // out of the wall
        return new Looked(caster, sl, null, hit.getBlockPos(), side == Direction.UP ? before : Spells.groundAt(caster, sl, before));
    }

    /** That one, with the ground it stands on for when it has nothing on it. */
    static Looked at(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        return new Looked(caster, sl, target, target.getOnPos(), target.position());
    }

    // =========================
    // Giants
    // =========================

    /** What a giant is made of: its look's name, its health and its blow, how far it reaches (0: as far as its arms) and what its blow leaves. */
    record Matter(String id, Predicate<BlockState> is, float health, float damage, double reach, Consumer<LivingEntity> leaves) {}

    private static final Set<SoundType> METAL = Set.of(SoundType.METAL, SoundType.IRON, SoundType.COPPER, SoundType.COPPER_BULB, SoundType.COPPER_GRATE, SoundType.NETHERITE_BLOCK);

    /** The first that fits. Everything else is stone. */
    static final List<Matter> MATTERS = new ArrayList<>(List.of(
            new Matter("wood", state -> PrimogenitorBestow.isWood(state) || state.is(BlockTags.MINEABLE_WITH_AXE), 140, 18, 5, one -> {}),
            new Matter("ice", state -> state.is(BlockTags.ICE) || state.is(BlockTags.SNOW), 80, 20, 0, one -> Freeze.apply(one, Spells.holdLength(one, FREEZES))),
            new Matter("metal", state -> state.is(BlockTags.BEACON_BASE_BLOCKS) || METAL.contains(state.getSoundType()), 160, 24, 0, one -> {}),
            new Matter("earth", state -> state.is(BlockTags.MINEABLE_WITH_SHOVEL), 90, 16, 0, one -> Blind.apply(one, BLINDS))));
    static final Matter STONE = new Matter("stone", state -> true, 120, 22, 0, one -> {});

    static Matter matterOf(BlockState state) {
        for (Matter matter : MATTERS) if (matter.is.test(state)) return matter;
        return STONE;
    }

    private static final class Giant {
        final LivingEntity owner;
        final Mob body;
        final Matter matter;
        long struck = Long.MIN_VALUE / 2;

        Giant(LivingEntity owner, Mob body, Matter matter) {
            this.owner = owner;
            this.body = body;
            this.matter = matter;
        }
    }

    private static final Map<UUID, Giant> STANDING = new HashMap<>();

    /** A giant of what that block is made of gets up there, for anyone. Null: it has no room. The block stays where it is. */
    static @Nullable Mob wakeGiant(LivingEntity caster, BlockPos block, Vec3 at, ServerLevel sl) {
        return stand(caster, matterOf(sl.getBlockState(block)), at, sl, GIANT_TICKS, GIANT, GIANTS);
    }

    /** One more of the same beside it, for so long (Proliferate). It takes no other's place. */
    static @Nullable Mob twinOf(Mob body, ServerLevel sl, Vec3 at, int ticks) {
        Giant giant = STANDING.get(body.getUUID());
        return giant == null ? null : stand(giant.owner, giant.matter, at, sl, ticks, GIANT + "_twin", 0);
    }

    private static @Nullable Mob stand(LivingEntity caster, Matter matter, Vec3 at, ServerLevel sl, int ticks, String group, int most) {
        for (float size : SIZES) {
            Vec3 feet = roomFor(sl, at, size);
            if (feet == null) continue;
            float growth = ChaosPrimogenitor.growth(caster, ChaosPrimogenitor.SUPREME);
            Mob body = Construct.of(EntityTypes.IRON_GOLEM).health(matter.health * growth).damage(matter.damage).speed((float) GIANT_SPEED).scale(size).lasts(ticks)
                    .steady().shown().limit(group, most).onEnd((gone, why) -> falls(gone, matter)).build(caster, sl, feet, caster.getYRot());
            if (body == null) return null;
            body.setSilent(true);
            HiddenBody.hide(body, ticks + 40);                                      // only the look is seen, also where nothing is invisible
            STANDING.put(body.getUUID(), new Giant(caster, body, matter));
            PrimogenitorFxHighest.giant(body, sl, matter.id, ticks);
            return body;
        }
        return null;
    }

    /** There, or up to 2 blocks beside it, where a body of that size fits. */
    private static @Nullable Vec3 roomFor(ServerLevel sl, Vec3 at, float size) {
        double half = GOLEM_WIDE * size / 2 - 0.05, high = GOLEM_HIGH * size - 0.05;
        for (int away = 0; away <= 2; away++) {
            for (Direction way : Direction.Plane.HORIZONTAL) {
                Vec3 feet = at.add(way.getStepX() * away, 0.02, way.getStepZ() * away);
                if (sl.noCollision(new AABB(feet.x - half, feet.y, feet.z - half, feet.x + half, feet.y + high, feet.z + half))) return feet;
                if (away == 0) break;
            }
        }
        return null;
    }

    private static void falls(LivingEntity body, Matter matter) {
        if (STANDING.remove(body.getUUID()) != null && body.level() instanceof ServerLevel sl) PrimogenitorFxHighest.giantFalls(sl, body.position(), matter.id);
    }

    /** The giants that serve them now, the oldest first. */
    static List<Mob> giants(LivingEntity caster) { return Construct.ofOwner(caster, GIANT); }

    static @Nullable String matterOf(Mob body) {
        Giant giant = STANDING.get(body.getUUID());
        return giant == null ? null : giant.matter.id;
    }

    /** Its blow: the damage of what it is made of, dealt for its owner, and never faster than once a second. */
    private static void strike(Giant giant, LivingEntity target, ServerLevel sl) {
        long now = sl.getGameTime();
        if (now - giant.struck < GIANT_STRIKES) return;
        giant.struck = now;
        giant.body.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        PrimogenitorFxHighest.giantStrikes(giant.body, target, sl, giant.matter.id);
        ChaosPrimogenitor.strike(giant.owner, target, giant.matter.damage * ChaosPrimogenitor.might(giant.owner, ChaosPrimogenitor.SUPREME));
        if (target.isAlive()) giant.matter.leaves.accept(target);
    }

    /** One with a long reach need not come close. */
    private static void reachOut(Giant giant) {
        if (giant.body.isRemoved()) {
            STANDING.remove(giant.body.getUUID(), giant);
            return;
        }
        if (giant.matter.reach <= 0 || !(giant.body.level() instanceof ServerLevel sl)) return;
        LivingEntity target = giant.body.getTarget();
        if (target == null || !target.isAlive() || Spells.isFriend(giant.owner, target)) return;
        Vec3 nearest = giant.body.getBoundingBox().getCenter();
        if (Spells.distanceToBody(target, nearest) <= giant.matter.reach + giant.body.getBbWidth() / 2 && giant.body.hasLineOfSight(target)) strike(giant, target, sl);
    }

    // =========================
    // Events
    // =========================

    private static final PrimogenitorPart WORLD = new PrimogenitorWorld(), ARMS = new PrimogenitorArms();

    @Override public void setUp() {
        Teleport.addStop(PrimogenitorReality::isNearPillar);
        Spells.addMoveImmunity(PrimogenitorReality::isHeldByReality);
        AbilityLock.addImmunity(PrimogenitorReality::isHeldByReality);
    }

    @Override public void serverTick(long time) {
        if (!PILLARS.isEmpty() && time % LOOKS_EVERY == 0) List.copyOf(PILLARS.values()).forEach(PrimogenitorReality::onlyReal);
        if (!STANDING.isEmpty() && time % LOOKS_EVERY == 0) List.copyOf(STANDING.values()).forEach(PrimogenitorReality::reachOut);
        WORLD.serverTick(time);
        ARMS.serverTick(time);
    }

    /** The blow of the golem under a giant is not its own: the giant's lands in its place. */
    @Override public boolean attacked(LivingAttackEvent event) {
        if (STANDING.isEmpty() || !(event.getSource().getDirectEntity() instanceof Mob body) || !(event.getEntity().level() instanceof ServerLevel sl)) return false;
        Giant giant = STANDING.get(body.getUUID());
        if (giant == null) return false;
        LivingEntity target = event.getEntity();
        if (!Spells.isFriend(giant.owner, target)) Later.run(sl, 1, () -> {
            if (giant.body.isAlive() && target.isAlive() && target.level() == sl) strike(giant, target, sl);
        });
        return true;
    }

    @Override public void hurt(LivingHurtEvent event) { WORLD.hurt(event); }

    @Override public void died(LivingDeathEvent event) { ARMS.died(event); }

    @Override public void clearState(Player player) { ARMS.clearState(player); }

    @Override public void leaves(ServerPlayer player) {
        ARMS.leaves(player);
        PlainField.close(player, PILLAR);
        Construct.endAll(player, GIANT);
        Construct.endAll(player, GIANT + "_twin");
    }

    @Override public void stops() {
        ARMS.stops();
        WORLD.stops();
        PILLARS.clear();
        STANDING.clear();
    }
}

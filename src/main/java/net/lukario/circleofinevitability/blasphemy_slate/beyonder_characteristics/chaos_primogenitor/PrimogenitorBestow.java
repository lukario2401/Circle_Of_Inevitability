package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.combat.AimCreature;
import net.lukario.circleofinevitability.combat.Channel;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Wall;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.HidesIn;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.StandsOn;
import net.lukario.circleofinevitability.status.Traits;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Chaos Primogenitor, key 4 (Sower), the group Life: what gives life, and what takes it out of one body for another.
 *
 *   Bestow Life       what it does goes by whom one looks at: the list GIFTS, one line each
 *   Surgery           two seconds of steady hands. A friend is whole and can live without their organs (status/StandsOn)
 *   Merge with Wood   into a trunk, a plank or a hedge, unseen and healing (status/HidesIn), and over to other wood
 *   Teem              vermin and mould under an enemy, that grow with each death and go for the next one
 *
 * Everything but Merge with Wood takes any creature as the caster, so Beyonder mobs use it too (PrimogenitorMobs).
 */
final class PrimogenitorBestow implements PrimogenitorPart {

    // Bestow Life
    static final double BESTOW_RANGE = 24;
    private static final double BESTOW_SLACK = 5;                       // degrees beside the crosshair that still count
    static final float BESTOW_HEAL = 16, BESTOW_BURN = 16;
    private static final int BURNS_FOR = 4;
    /** How far animals of the same kind hear of it, and how many young there are at most. */
    static final double YOUNG_REACH = 8;
    static final int YOUNG_MOST = 4;
    static final int BLOOM_REACH = 6;
    private static final int BLOOM_UP = 3, BLOOM_MEALS = 3, BLOOM_FLOWERS = 6;

    // Surgery
    static final double SURGERY_RANGE = 3;
    private static final double SURGERY_SLIPS = 5;                      // further away than this the hands lose them
    static final int SURGERY_TICKS = 40;
    static final int ORGANLESS_TICKS = 1200, STANDS_TICKS = 100;
    static final int LOSS_TICKS = 1200;
    static final float LOSS = 0.2f, LOSS_BOSS = 0.05f;
    static final int SURGERY_LIFE = 30;
    static final String ORGANLESS = "chaos_primogenitor_surgery";

    // Merge with Wood
    static final double MERGE_RANGE = 6, HOP_RANGE = 32;
    /** Wood this near to the one they are in is the same trunk: looking at it steps out. */
    private static final double SAME_WOOD = 2.5;
    /** From inside, a tree with a seed is meant when they look its way within so many degrees. */
    private static final double TREE_AIM = 8;
    static final float MERGE_HEAL = 2;                                  // a second
    static final int SHELL_TICKS = 160;
    static final float SHELL_CUT = 0.4f;
    private static final String SHELL_CLOCK = "chaos_primogenitor_shell";

    // Teem
    static final double TEEM_RANGE = 24;
    static final int TEEM_TICKS = 240;
    static final float TEEM_DAMAGE = 4;                                 // a second
    static final double TEEM_RADIUS = 2.5, TEEM_GROWS = 1, TEEM_MOST = 7.5;
    /** Blocks a tick: a walk keeps ahead of it, standing and fighting does not. */
    static final double TEEM_SPEED = 0.18;
    static final double TEEM_SMELLS = 16;
    private static final int BEAT = 20;

    /** Max health gone for a while. Strength 1 is a fifth of it. */
    static final Traits.Trait MISSING = Traits.trait("chaos_primogenitor_missing", "Something you needed is missing: you have less health.")
            .attribute(Attributes.MAX_HEALTH, -LOSS, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

    private static final HidesIn WOOD = HidesIn.blocks("chaos_primogenitor_wood", PrimogenitorBestow::isWood)
            .castsFromInside("merge_with_wood", "the_cradle")
            .onIn(PrimogenitorFx::mergeIn)
            .everySecond((who, sl, at) -> {
                Healing.apply(who, MERGE_HEAL);
                PrimogenitorFx.merged(who, sl, at);
            })
            .onOut(PrimogenitorBestow::stepsOut);

    private static final PlayerMap<Channel> OPERATIONS = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT);
    /** Until when their skin is a shell. */
    private static final PlayerMap<Long> SHELLS = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    private static final List<Vermin> VERMIN = new ArrayList<>();

    // =========================
    // Bestow Life
    // =========================

    @FunctionalInterface
    interface Meant {
        boolean test(LivingEntity caster, LivingEntity one);
    }

    @FunctionalInterface
    interface Given {
        void run(LivingEntity caster, LivingEntity one, ServerLevel sl);
    }

    /** What Bestow Life does to whom. The first that fits. */
    record Gift(String name, Meant meant, Given given) {}

    static final List<Gift> GIFTS = List.of(
            new Gift("child", (caster, one) -> PrimogenitorChildren.isChildOf(one, caster), PrimogenitorBestow::raise),
            new Gift("undead", (caster, one) -> BodyKind.of(one) == BodyKind.UNDEAD && !Spells.isFriend(caster, one), PrimogenitorBestow::burn),
            new Gift("animals", (caster, one) -> one instanceof Animal animal && (one.getHealth() >= one.getMaxHealth() || !Spells.isFriend(caster, one)) && !hunts(animal),
                    (caster, one, sl) -> haveYoung(caster, (Animal) one, sl)),
            new Gift("friend", (caster, one) -> Spells.isFriend(caster, one) || one instanceof AbstractVillager, PrimogenitorBestow::heal));

    /** A friend is healed, a child grows up, animals have young, the undead burn. With nobody there it is for the caster. Plants around bloom either way. */
    static AbilityWheel.Result bestowLife(ServerPlayer player, ServerLevel sl) {
        LivingEntity one = AimCreature.pick(player, sl, BESTOW_RANGE, BESTOW_SLACK);
        if (one != null && giftFor(player, one) != null) {
            bestowOn(player, one, sl);
            return AbilityWheel.Result.DONE;
        }
        heal(player, player, sl);
        blooms(player, sl, player.position());
        Vec3 aimed = Spells.aimGround(player, sl, BESTOW_RANGE);
        if (aimed.distanceTo(player.position()) > BLOOM_REACH) blooms(player, sl, aimed);
        return AbilityWheel.Result.DONE;
    }

    /** The same on that one, for anyone. False: it has nothing for it (an enemy that is alive). */
    static boolean bestowOn(LivingEntity caster, LivingEntity one, ServerLevel sl) {
        Gift gift = giftFor(caster, one);
        if (gift == null) return false;
        gift.given.run(caster, one, sl);
        blooms(caster, sl, one.position());
        return true;
    }

    static @Nullable Gift giftFor(LivingEntity caster, LivingEntity one) {
        for (Gift gift : GIFTS) if (gift.meant.test(caster, one)) return gift;
        return null;
    }

    private static boolean hunts(Mob mob) {
        return mob.getTarget() != null;
    }

    private static void heal(LivingEntity caster, LivingEntity one, ServerLevel sl) {
        PrimogenitorFx.bestow(caster, one, sl);
        Healing.apply(caster, one, BESTOW_HEAL);
    }

    private static void raise(LivingEntity caster, LivingEntity one, ServerLevel sl) {
        if (one instanceof Mob child) PrimogenitorChildren.growUp(child, sl);
        heal(caster, one, sl);
    }

    private static void burn(LivingEntity caster, LivingEntity one, ServerLevel sl) {
        PrimogenitorFx.bestowBurns(one, sl);
        one.igniteForSeconds(BURNS_FOR);
        ChaosPrimogenitor.strike(caster, one, BESTOW_BURN * ChaosPrimogenitor.might(caster, ChaosPrimogenitor.SOWER));
    }

    /** It and those of its kind around it have young. A young one is grown up at once. */
    private static void haveYoung(LivingEntity caster, Animal animal, ServerLevel sl) {
        PrimogenitorFx.bestow(caster, animal, sl);
        int born = 0;
        for (Animal one : sl.getEntitiesOfClass(Animal.class, animal.getBoundingBox().inflate(YOUNG_REACH), other -> other.isAlive() && other.getType() == animal.getType())) {
            Healing.apply(caster, one, BESTOW_HEAL);
            if (one.isBaby()) one.setAge(0);
            else if (born < YOUNG_MOST && young(one, animal, sl)) born++;
        }
    }

    private static boolean young(Animal mother, Animal father, ServerLevel sl) {
        AgeableMob young = mother.getBreedOffspring(sl, father);
        if (young == null) return false;
        young.setBaby(true);
        young.snapTo(mother.getX(), mother.getY(), mother.getZ(), mother.getYRot(), 0);
        return sl.addFreshEntity(young);
    }

    /** Crops and saplings around grow as if with bone meal, and here and there flowers come up. */
    static int blooms(LivingEntity caster, ServerLevel sl, Vec3 around) {
        ItemStack meal = new ItemStack(Items.BONE_MEAL, 64);
        int grew = 0;
        BlockPos middle = BlockPos.containing(around);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-BLOOM_REACH, -BLOOM_UP, -BLOOM_REACH), middle.offset(BLOOM_REACH, BLOOM_UP, BLOOM_REACH))) {
            if (pos.distSqr(middle) > BLOOM_REACH * BLOOM_REACH || !isPlant(sl.getBlockState(pos))) continue;
            for (int i = 0; i < BLOOM_MEALS && isPlant(sl.getBlockState(pos)); i++) {
                meal.setCount(64);
                if (!BoneMealItem.growCrop(meal, sl, pos.immutable())) break;
                grew++;
            }
        }
        grew += Spells.growPlants(caster, sl, around, BLOOM_REACH, BLOOM_FLOWERS);
        if (grew > 0) PrimogenitorFx.blooms(sl, around, BLOOM_REACH);
        return grew;
    }

    /** Something that stands and grows, not the ground it stands on. */
    private static boolean isPlant(BlockState state) {
        return state.getBlock() instanceof BonemealableBlock && !state.isSolidRender();
    }

    // =========================
    // Surgery
    // =========================

    /** Two seconds with whoever stands before them. Silence, a stun, or either of them walking off ends it, and it is paid all the same. */
    static AbilityWheel.Result surgery(ServerPlayer player, ServerLevel sl) {
        if (OPERATIONS.has(player)) return ChaosPrimogenitor.refuse(player, "Your hands are busy.");
        LivingEntity target = Spells.aimAlly(player, sl, SURGERY_RANGE);
        if (target == null) target = Spells.aimEnemy(player, sl, SURGERY_RANGE);
        if (target == null) return ChaosPrimogenitor.refuse(player, "Nobody lies under your knife: look at somebody within 3 blocks.");
        return operate(player, target, sl) ? AbilityWheel.Result.DONE : AbilityWheel.Result.REFUSED;
    }

    /** The same on that one, for anyone. */
    static boolean operate(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        if (OPERATIONS.has(caster)) return false;
        boolean friend = Spells.isFriend(caster, target);
        PrimogenitorFx.surgery(caster, target, sl, SURGERY_TICKS, friend);
        OPERATIONS.put(caster, new Channel(caster, SURGERY_TICKS + 1, SURGERY_TICKS, SURGERY_TICKS, true,
                () -> target.isAlive() && !target.isRemoved() && target.level() == sl && caster.distanceTo(target) <= SURGERY_SLIPS,
                pulse -> done(caster, target, sl, friend), () -> OPERATIONS.remove(caster)));
        return true;
    }

    private static void done(LivingEntity caster, LivingEntity target, ServerLevel sl, boolean friend) {
        PrimogenitorFx.surgeryDone(target, sl, friend);
        if (friend) makeWhole(caster, target, sl);
        else takeOut(caster, target);
    }

    /** Healed completely, and for a minute they can live without their organs. */
    static void makeWhole(LivingEntity caster, LivingEntity friend, ServerLevel sl) {
        Healing.apply(caster, friend, friend.getMaxHealth());
        StandsOn.lend(friend, ORGANLESS, ORGANLESS_TICKS, STANDS_TICKS)
                .shows("You should be dead", 0xD9EE7A)
                .onStand(one -> {
                    PrimogenitorFx.standsOn(one, (ServerLevel) one.level(), STANDS_TICKS);
                    Spells.tell(one, Component.literal("You live without your organs. For 5 seconds: let somebody heal you."));
                });
        Spells.tell(friend, Component.literal("For a minute you can live without your organs."));
    }

    /** Something it needed is gone for a minute: a fifth of its health. Once at a time. */
    static void takeOut(LivingEntity caster, LivingEntity enemy) {
        Traits.give(enemy, MISSING, ORGANLESS, LOSS_TICKS, Spells.isBoss(enemy) ? LOSS_BOSS / LOSS : 1);
        if (enemy.getHealth() > enemy.getMaxHealth()) enemy.setHealth(enemy.getMaxHealth());
        enemy.setLastHurtByMob(caster);
        Spells.tell(enemy, Component.literal("Something you needed is missing."));
        if (BodyKind.isLiving(enemy)) PrimogenitorLife.give(caster, SURGERY_LIFE);
    }

    // =========================
    // Merge with Wood
    // =========================

    /**
     * Into the wood they look at. Inside, the same press goes over to other wood they look at within 32 blocks, or to a tree that carries a
     * seed of theirs, however far, when they look its way; looking anywhere else it steps out, and so does a jump. Only the way in is paid.
     */
    static AbilityWheel.Result mergeWithWood(ServerPlayer player, ServerLevel sl) {
        BlockPos in = WOOD.where(player);
        if (in == null) return stepsIn(player, sl);
        BlockPos other = WOOD.aimed(player, sl, HOP_RANGE);
        if (other != null && !other.closerThan(in, SAME_WOOD)) return WOOD.enter(player, sl, other) ? AbilityWheel.Result.FREE : noWay(player);
        Hedge hedge = other == null ? hedgeAimed(player, sl, HOP_RANGE) : null;
        if (hedge != null && !hedge.at.closerThan(in, SAME_WOOD)) return enter(player, sl, hedge) ? AbilityWheel.Result.FREE : noWay(player);
        BlockPos tree = other == null ? treeTheirWay(player, sl, in, TREE_AIM) : null;
        if (tree != null) return WOOD.enter(player, sl, tree) ? AbilityWheel.Result.FREE : noWay(player);
        WOOD.leave(player);
        return AbilityWheel.Result.FREE;
    }

    private static AbilityWheel.Result stepsIn(ServerPlayer player, ServerLevel sl) {
        BlockPos near = WOOD.aimed(player, sl, MERGE_RANGE);
        if (near != null) return WOOD.enter(player, sl, near) ? AbilityWheel.Result.DONE : noWay(player);
        Hedge hedge = hedgeAimed(player, sl, MERGE_RANGE);
        if (hedge != null) return enter(player, sl, hedge) ? AbilityWheel.Result.DONE : noWay(player);
        BlockPos tree = treeTheirWay(player, sl, null, 180);
        if (tree != null) return WOOD.enter(player, sl, tree) ? AbilityWheel.Result.DONE : noWay(player);
        return ChaosPrimogenitor.refuse(player, "Look at a trunk, a plank or a hedge within 6 blocks. No tree of yours carries a seed.");
    }

    private static AbilityWheel.Result noWay(ServerPlayer player) {
        return ChaosPrimogenitor.refuse(player, "The wood does not let you in there.");
    }

    static boolean isMerged(LivingEntity one) {
        return WOOD.isIn(one);
    }

    /** Trunks, planks and what is made of them, leaves. */
    static boolean isWood(BlockState state) {
        return state.is(BlockTags.LOGS) || state.is(BlockTags.PLANKS) || state.is(BlockTags.LEAVES) || state.is(BlockTags.WOODEN_STAIRS) || state.is(BlockTags.WOODEN_SLABS)
                || state.is(BlockTags.WOODEN_FENCES) || state.is(BlockTags.WOODEN_DOORS) || state.is(BlockTags.WOODEN_TRAPDOORS) || state.is(BlockTags.BAMBOO_BLOCKS);
    }

    /** The one tree with a seed of theirs nearest to where they look, within so many degrees. */
    private static @Nullable BlockPos treeTheirWay(ServerPlayer player, ServerLevel sl, @Nullable BlockPos but, double degrees) {
        BlockPos best = null;
        double least = Math.cos(Math.toRadians(degrees)) - 1.0E-6;
        for (BlockPos tree : PrimogenitorSeeds.trees(player, sl)) {
            if (but != null && tree.closerThan(but, SAME_WOOD)) continue;
            double way = Vec3.atCenterOf(tree).subtract(player.getEyePosition()).normalize().dot(player.getLookAngle());
            if (way < least) continue;
            least = way;
            best = tree;
        }
        return best;
    }

    /** A Hedge of the Gardener's, which is no block. */
    private record Hedge(BlockPos at, LivingEntity owner, String name) {}

    private static final double HEDGE_STEP = 0.5;

    private static @Nullable Hedge hedgeAimed(ServerPlayer player, ServerLevel sl, double range) {
        Vec3 from = player.getEyePosition(), way = Spells.aimPoint(player, sl, range).subtract(from);
        double far = way.length();
        if (far < HEDGE_STEP) return null;
        way = way.scale(1 / far);
        for (double at = 0; at < far; at += HEDGE_STEP) {
            Vec3 here = from.add(way.scale(at)), next = from.add(way.scale(Math.min(far, at + HEDGE_STEP)));
            for (Wall.Raised wall : Wall.crossedBy(sl, here, next))
                if (wall.name().equals(PrimogenitorGardener.HEDGE) && Spells.isFriend(player, wall.owner())) return new Hedge(BlockPos.containing(next), wall.owner(), wall.name());
        }
        return null;
    }

    private static boolean enter(ServerPlayer player, ServerLevel sl, Hedge hedge) {
        return WOOD.enter(player, sl, hedge.at, () -> Wall.isRaised(hedge.owner, hedge.name));
    }

    /** Their skin is a shell now, unless somebody felled the wood under them. */
    private static void stepsOut(LivingEntity who, ServerLevel sl, BlockPos at, HidesIn.Why why) {
        boolean shell = why != HidesIn.Why.GONE && why != HidesIn.Why.DIED && who.isAlive();
        PrimogenitorFx.mergeOut(who, sl, at, shell ? SHELL_TICKS : 0);
        if (!shell) return;
        SHELLS.put(who, sl.getGameTime() + SHELL_TICKS);
        if (who instanceof Player player) HudTimer.show(player, SHELL_CLOCK, "Shell", SHELL_TICKS, 0xA5673F);
    }

    static boolean hasShell(LivingEntity one) {
        Long until = SHELLS.get(one);
        return until != null && until > one.level().getGameTime();
    }

    @Override
    public void hurt(LivingHurtEvent event) {
        if (hasShell(event.getEntity())) event.setAmount(event.getAmount() * (1 - SHELL_CUT));
    }

    // =========================
    // Teem
    // =========================

    static AbilityWheel.Result teem(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, TEEM_RANGE);
        if (target == null) return ChaosPrimogenitor.refuse(player, "Look at an enemy within 24 blocks.");
        teemUnder(player, target, sl);
        return AbilityWheel.Result.DONE;
    }

    /** The same under that one, for anyone. */
    static void teemUnder(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        VERMIN.add(new Vermin(caster, target, sl));
    }

    /** Where it is, how wide, and whom it goes for: for whoever wants to know (tests). */
    static @Nullable Vermin verminOf(LivingEntity caster) {
        for (Vermin one : VERMIN) if (one.owner == caster) return one;
        return null;
    }

    /** One field of vermin. It is always on its way to somebody. */
    static final class Vermin {
        final LivingEntity owner;
        final ServerLevel sl;
        LivingEntity prey;
        Vec3 at;
        double radius = TEEM_RADIUS;
        private int age;

        private Vermin(LivingEntity owner, LivingEntity prey, ServerLevel sl) {
            this.owner = owner;
            this.prey = prey;
            this.sl = sl;
            this.at = Spells.groundUnder(owner, sl, prey);
        }

        /** False: it is over. */
        private boolean tick() {
            if (age >= TEEM_TICKS || !Spells.casterStillHere(owner, sl)) return false;
            if (!isPrey(prey)) prey = next();
            crawl();
            if (age++ % BEAT == 0) bite();
            return true;
        }

        private boolean isPrey(@Nullable LivingEntity one) {
            return one != null && one.level() == sl && Spells.isEnemy(owner, one) && one.position().distanceTo(at) <= TEEM_SMELLS + radius;
        }

        private @Nullable LivingEntity next() {
            return Spells.nearest(Spells.enemiesAround(owner, sl, at, TEEM_SMELLS).stream().filter(one -> !(one instanceof Animal animal) || hunts(animal)).toList(), at);
        }

        private void crawl() {
            if (prey == null) return;
            Vec3 way = prey.position().subtract(at).multiply(1, 0, 1);
            if (way.length() < TEEM_SPEED) return;
            Vec3 there = Spells.groundNear(owner, sl, at.add(way.normalize().scale(TEEM_SPEED)), 1.5);
            if (there != null) at = there;                               // a wall or a drop stops it
        }

        private void bite() {
            PrimogenitorFx.teem(sl, at, radius);
            for (LivingEntity one : Spells.enemiesAround(owner, sl, at, radius)) {
                NoHeal.apply(one, BEAT + 5);
                ChaosPrimogenitor.strike(owner, one, TEEM_DAMAGE * ChaosPrimogenitor.might(owner, ChaosPrimogenitor.SOWER));
            }
        }

        /** Somebody died in it: more of them, and they are hungry. */
        private void feeds(LivingEntity dead) {
            if (dead == owner || dead.level() != sl || Spells.distanceToBody(dead, at) > radius + 0.5) return;
            radius = Math.min(TEEM_MOST, radius + TEEM_GROWS);
            if (dead == prey) prey = null;
        }
    }

    // =========================
    // Moments
    // =========================

    @Override
    public void serverTick(long time) {
        if (!OPERATIONS.isEmpty()) for (Channel channel : new ArrayList<>(OPERATIONS.values())) channel.tick();
        if (VERMIN.isEmpty()) return;
        for (Vermin one : new ArrayList<>(VERMIN)) if (!one.tick()) VERMIN.remove(one);
    }

    @Override
    public void died(LivingDeathEvent event) {
        if (!VERMIN.isEmpty()) for (Vermin one : new ArrayList<>(VERMIN)) one.feeds(event.getEntity());
    }

    @Override
    public void clearState(Player player) {
        endsAll(player);
        SHELLS.remove(player);
        HudTimer.hide(player, SHELL_CLOCK);
    }

    @Override
    public void leaves(ServerPlayer player) {
        endsAll(player);
    }

    private static void endsAll(Player player) {
        Channel channel = OPERATIONS.get(player);
        if (channel != null) channel.close();
        WOOD.leave(player);
        UUID id = player.getUUID();
        VERMIN.removeIf(one -> one.owner.getUUID().equals(id));
    }

    @Override
    public void stops() {
        OPERATIONS.clear();
        SHELLS.clear();
        VERMIN.clear();
    }
}

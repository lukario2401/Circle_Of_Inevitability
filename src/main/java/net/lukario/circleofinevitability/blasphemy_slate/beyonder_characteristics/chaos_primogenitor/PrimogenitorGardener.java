package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.combat.AimCreature;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Wall;
import net.lukario.circleofinevitability.menu.AbilityMenu;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Corrosion;
import net.lukario.circleofinevitability.status.Decay;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Key 2, Gardener (Sequence 8): Prune, Mow, Garden Bed, Concoct, Hedge. The shears, the scythe and the bed of herbs; what the herbs and the
 * bottles are and do is in Herbs. Rules and numbers: docs/pathways/chaos_primogenitor/CHAOS_PRIMOGENITOR.md.
 */
final class PrimogenitorGardener implements PrimogenitorPart {

    // Prune
    static final double PRUNE_RANGE = 5, PRUNE_ANGLE = 15;
    static final float PRUNE = 7;

    // Mow
    static final double MOW_REACH = 5;
    static final float MOW = 7;
    static final int MOW_WOUND = 80;
    private static final int CROPS_UP = 2;

    // Garden Bed
    static final double BED_RANGE = 8;
    static final int BED_HERBS = 4, BED_RIPENS = 800, BED_LASTS = 12000;
    private static final int BED_LOOKS = 10, BED_SHOWN_EVERY = 100, BED_STEPS = 8;
    private static final double PICKS_WITHIN = 1.3;

    // Concoct
    static final int CONCOCT_TICKS = 20, HERB_IN_LIFE = 10;

    // Hedge
    static final double HEDGE_RANGE = 16, HEDGE_WIDTH = 9, HEDGE_HEIGHT = 3;
    static final int HEDGE_TICKS = 240;
    static final float PRICKS = 2;
    private static final double PRICKS_WITHIN = 0.8;
    /** Its name as a combat/Wall: Wall.crossedBy(sl, from, to) finds it on a line. */
    static final String HEDGE = "chaos_primogenitor_hedge";

    private static final int MENU_RADIUS = 60;

    // =========================
    // Prune
    // =========================

    static AbilityWheel.Result prune(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = AimCreature.pick(player, sl, PRUNE_RANGE, PRUNE_ANGLE);
        if (target == null) return ChaosPrimogenitor.refuse(player, "There is nobody between the blades.");
        return pruneOne(player, target, sl) ? AbilityWheel.Result.DONE : ChaosPrimogenitor.refuse(player, "There is nothing on them to cut off.");
    }

    /** Prune, for anyone: a friend or an enemy of the caster. False: a friend who has nothing foul on them. */
    static boolean pruneOne(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        if (Spells.isEnemy(caster, target)) {
            Concealment.reveal(caster);
            PrimogenitorFx.prune(caster, target, sl, false);
            MobEffectInstance best = strongest(target, true);
            if (best != null) target.removeEffect(best.getEffect());
            ChaosPrimogenitor.strike(caster, target, PRUNE * ChaosPrimogenitor.might(caster, ChaosPrimogenitor.GARDENER));
            return true;
        }
        if (!Spells.isFriend(caster, target) || !cutWorst(target)) return false;
        PrimogenitorFx.prune(caster, target, sl, true);
        return true;
    }

    /** The potion effect of the highest level, and of those the longest. */
    private static @Nullable MobEffectInstance strongest(LivingEntity one, boolean good) {
        Comparator<MobEffectInstance> byLength = Comparator.comparingInt(effect -> effect.isInfiniteDuration() ? Integer.MAX_VALUE : effect.getDuration());
        return one.getActiveEffects().stream().filter(effect -> effect.getEffect().value().isBeneficial() == good)
                .max(Comparator.comparingInt(MobEffectInstance::getAmplifier).thenComparing(byLength)).orElse(null);
    }

    /** What can be foul on a friend, the worst first: each cuts its thing off, if it is there. One line here adds another. */
    private static final List<Predicate<LivingEntity>> FOUL = List.of(
            one -> { if (!Decay.isDecaying(one)) return false; Decay.cure(one); return true; },
            one -> { if (!Corrosion.isCorroding(one)) return false; Corrosion.remove(one); return true; },
            one -> { MobEffectInstance worst = strongest(one, false); return worst != null && one.removeEffect(worst.getEffect()); },
            one -> { if (Misfortune.level(one) <= 0) return false; Misfortune.clear(one); return true; },
            one -> { if (!NoHeal.isApplied(one)) return false; NoHeal.remove(one); return true; },
            one -> { if (Vulnerable.extra(one) <= 0) return false; Vulnerable.remove(one); return true; },
            one -> { if (!Bleeding.isBleeding(one) && !PrimogenitorBlood.isOpen(one)) return false; Bleeding.remove(one); PrimogenitorBlood.close(one); return true; });

    private static boolean cutWorst(LivingEntity friend) {
        for (Predicate<LivingEntity> cut : FOUL) if (cut.test(friend)) return true;
        return false;
    }

    // =========================
    // Mow
    // =========================

    static AbilityWheel.Result mow(ServerPlayer player, ServerLevel sl) {
        return swing(player, sl) ? AbilityWheel.Result.DONE : ChaosPrimogenitor.refuse(player, "There is nothing here to mow.");
    }

    /** Mow, for anyone. False: nobody and nothing ripe in reach. */
    static boolean swing(LivingEntity caster, ServerLevel sl) {
        List<LivingEntity> struck = new ArrayList<>(Spells.enemiesInCone(caster, sl, caster.position().add(0, caster.getBbHeight() / 2, 0), Spells.flatLook(caster), MOW_REACH, 90));
        struck.removeIf(one -> !caster.hasLineOfSight(one));
        List<BlockPos> ripe = caster instanceof Player player ? ripeAround(player, sl) : List.of();
        if (struck.isEmpty() && ripe.isEmpty()) return false;
        Concealment.reveal(caster);
        PrimogenitorFx.mow(caster, sl, MOW_REACH);
        for (LivingEntity one : struck) {
            ChaosPrimogenitor.strike(caster, one, MOW * ChaosPrimogenitor.might(caster, ChaosPrimogenitor.GARDENER));
            if (one.isAlive()) PrimogenitorBlood.open(caster, one, MOW_WOUND);
        }
        for (BlockPos pos : ripe) reap(caster, sl, pos);
        return true;
    }

    /** What a crop is when it has just been sown again, null while it is not ripe (or is no crop). One line here adds another kind. */
    private static final List<Function<BlockState, @Nullable BlockState>> CROPS = List.of(
            state -> state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state) ? crop.getStateForAge(0) : null,
            state -> state.getBlock() instanceof NetherWartBlock && state.getValue(NetherWartBlock.AGE) == NetherWartBlock.MAX_AGE ? state.setValue(NetherWartBlock.AGE, 0) : null,
            state -> state.getBlock() instanceof CocoaBlock && state.getValue(CocoaBlock.AGE) == CocoaBlock.MAX_AGE ? state.setValue(CocoaBlock.AGE, 0) : null,
            state -> state.getBlock() instanceof SweetBerryBushBlock && state.getValue(SweetBerryBushBlock.AGE) == SweetBerryBushBlock.MAX_AGE ? state.setValue(SweetBerryBushBlock.AGE, 1) : null);

    private static @Nullable BlockState sownAgain(BlockState state) {
        for (Function<BlockState, @Nullable BlockState> kind : CROPS) {
            BlockState sown = kind.apply(state);
            if (sown != null) return sown;
        }
        return null;
    }

    private static List<BlockPos> ripeAround(Player player, ServerLevel sl) {
        List<BlockPos> ripe = new ArrayList<>();
        Vec3 look = Spells.flatLook(player);
        int reach = (int) MOW_REACH;
        for (BlockPos pos : BlockPos.betweenClosed(player.blockPosition().offset(-reach, -CROPS_UP, -reach), player.blockPosition().offset(reach, CROPS_UP, reach))) {
            Vec3 way = Vec3.atCenterOf(pos).subtract(player.position()).multiply(1, 0, 1);
            if (way.lengthSqr() > MOW_REACH * MOW_REACH || way.length() > 1 && way.dot(look) < 0) continue;
            if (sownAgain(sl.getBlockState(pos)) != null && sl.mayInteract(player, pos)) ripe.add(pos.immutable());
        }
        return ripe;
    }

    /** Its harvest falls, but for the one seed that goes back into the ground. */
    private static void reap(LivingEntity caster, ServerLevel sl, BlockPos pos) {
        BlockState state = sl.getBlockState(pos), sown = sownAgain(state);
        if (sown == null) return;
        boolean kept = false;
        for (ItemStack drop : Block.getDrops(state, sl, pos, null, caster, ItemStack.EMPTY)) {
            if (!kept && !(state.getBlock() instanceof SweetBerryBushBlock) && drop.is(state.getBlock().asItem())) {
                drop.shrink(1);
                kept = true;
            }
            if (!drop.isEmpty()) Block.popResource(sl, pos, drop);
        }
        sl.setBlockAndUpdate(pos, sown);
        PrimogenitorFx.reaped(sl, pos);
    }

    // =========================
    // Garden Bed
    // =========================

    /** Four herbs in the ground. They stay ripe until somebody picks them; then the next four grow. */
    static final class Bed {
        final UUID id = UUID.randomUUID(), owner;
        final ServerLevel level;
        final Vec3 at;
        final String herb;
        final long ends;
        long sown;
        private int shown = -1;
        private long shownAt;

        private Bed(UUID owner, ServerLevel level, Vec3 at, String herb) {
            this.owner = owner;
            this.level = level;
            this.at = at;
            this.herb = herb;
            this.sown = level.getGameTime();
            this.ends = sown + BED_LASTS;
        }

        float grown() {
            return Math.clamp((level.getGameTime() - sown) / (float) BED_RIPENS, 0, 1);
        }

        boolean isRipe() {
            return level.getGameTime() - sown >= BED_RIPENS;
        }

        /** Drawn when it has grown visibly, and again every few seconds. */
        private void show() {
            int step = (int) (grown() * BED_STEPS);
            long now = level.getGameTime();
            if (step == shown && now - shownAt < BED_SHOWN_EVERY) return;
            shown = step;
            shownAt = now;
            PrimogenitorFx.bed(level, at, herb, step / (float) BED_STEPS, id);
        }

        private boolean isOver() {
            return level.getGameTime() >= ends || level.isLoaded(BlockPos.containing(at)) && level.getBlockState(BlockPos.containing(at.add(0, -0.1, 0))).isAir();
        }
    }

    /** Every bed there is, the oldest first. */
    private static final List<Bed> BEDS = new ArrayList<>();

    /** One, two from Sequence 6, three from 4. */
    static int bedsOf(LivingEntity owner) {
        int sequence = ChaosPrimogenitor.sequenceOf(owner);
        return sequence <= ChaosPrimogenitor.MADAME ? 3 : sequence <= ChaosPrimogenitor.SOWER ? 2 : 1;
    }

    static List<Bed> beds(UUID owner) {
        return BEDS.stream().filter(bed -> bed.owner.equals(owner)).toList();
    }

    /** Asks for the herb; the spirituality is taken when one is chosen. */
    static AbilityWheel.Result gardenBed(ServerPlayer player, ServerLevel sl) {
        Vec3 at = Spells.groundNear(player, sl, Spells.aimGround(player, sl, BED_RANGE), 1);
        if (at == null || at.distanceTo(player.position()) > BED_RANGE + 1) return ChaosPrimogenitor.refuse(player, "Look at the ground before you.");
        if (Beyonder.isCastingUnbound(player)) {
            plant(player, at, Herbs.HERBS.get(player.getRandom().nextInt(Herbs.HERBS.size())).id(), sl);
            return AbilityWheel.Result.DONE;
        }
        AbilityMenu menu = AbilityMenu.create("chaos_primogenitor_bed").title("What do you plant?").ring(MENU_RADIUS);
        for (Herbs.Herb herb : Herbs.HERBS)
            menu.option(PrimogenitorFx.SMALL + "herb_" + herb.id(), herb.name(), 0, 0, (who, level) -> {
                if (level == sl && who.isAlive() && paid(who, "garden_bed")) plant(who, at, herb.id(), sl);
            }).details(who -> "you have " + Herbs.count(who, herb.id())).description(who -> becomes(herb.id()));
        menu.open(player);
        return AbilityWheel.Result.FREE;
    }

    private static String becomes(String herb) {
        for (Herbs.Bottle bottle : Herbs.BOTTLES) if (bottle.herb().equals(herb)) return bottle.name() + ": " + bottle.text();
        return "";
    }

    /** Digs a bed there. The oldest one makes room when they have too many. */
    static Bed plant(LivingEntity owner, Vec3 at, String herb, ServerLevel sl) {
        List<Bed> mine = beds(owner.getUUID());
        for (int one = 0; one <= mine.size() - bedsOf(owner); one++) end(mine.get(one));
        Bed bed = new Bed(owner.getUUID(), sl, at, herb);
        BEDS.add(bed);
        bed.show();
        return bed;
    }

    private static void end(Bed bed) {
        if (BEDS.remove(bed)) PrimogenitorFx.bedEnds(bed.level, bed.at, bed.id);
    }

    @Override public void serverTick(long time) {
        if (BEDS.isEmpty() || time % BED_LOOKS != 0) return;
        for (Bed bed : List.copyOf(BEDS)) tend(bed);
    }

    /** It grows; whoever of its owner's side walks up to it while it is ripe picks it. */
    static void tend(Bed bed) {
        if (bed.isOver()) {
            end(bed);
            return;
        }
        if (bed.isRipe()) for (ServerPlayer one : bed.level.players()) if (mayPick(one, bed)) {
            pick(one, bed);
            break;
        }
        bed.show();
    }

    private static boolean mayPick(ServerPlayer one, Bed bed) {
        if (!one.isAlive() || one.isSpectator() || one.position().distanceToSqr(bed.at) > PICKS_WITHIN * PICKS_WITHIN) return false;
        ServerPlayer owner = bed.level.getServer().getPlayerList().getPlayer(bed.owner);
        return one.getUUID().equals(bed.owner) || owner != null && Spells.isFriend(owner, one);
    }

    private static void pick(ServerPlayer one, Bed bed) {
        PrimogenitorFx.bedPicked(bed.level, bed.at, bed.herb);
        give(one, Herbs.herbOf(bed.herb, BED_HERBS));
        bed.sown = bed.level.getGameTime();
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack) && !stack.isEmpty()) player.drop(stack, false);
        player.inventoryMenu.broadcastChanges();
    }

    /** Takes what this entry of the wheel costs, for a cast that asks something first. */
    private static boolean paid(ServerPlayer player, String entry) {
        return Spells.paySpirituality(player, ChaosPrimogenitor.GARDENER_KEY.entry(entry).cost());
    }

    // =========================
    // Concoct
    // =========================

    /** What they could brew right now stands in a small menu; with only one thing to brew it is brewed at once. */
    static AbilityWheel.Result concoct(ServerPlayer player, ServerLevel sl) {
        List<Herbs.Bottle> can = Herbs.BOTTLES.stream().filter(bottle -> lacksFor(player, bottle).isEmpty()).toList();
        if (can.isEmpty()) return ChaosPrimogenitor.refuse(player, "You do not have the herbs for anything. Plant a Garden Bed.");
        if (can.size() == 1 || Beyonder.isCastingUnbound(player)) {
            brew(player, can.get(player.getRandom().nextInt(can.size())), sl);
            return AbilityWheel.Result.DONE;
        }
        AbilityMenu menu = AbilityMenu.create("chaos_primogenitor_concoct").title("What do you brew?").ring(MENU_RADIUS);
        for (Herbs.Bottle bottle : can)
            menu.option(PrimogenitorFx.SMALL + "bottle_" + bottle.id(), bottle.name(), 0, 0, (who, level) -> {
                String why = lacksFor(who, bottle);
                if (!why.isEmpty()) ChaosPrimogenitor.refuse(who, why);
                else if (who.isAlive() && paid(who, "concoct")) brew(who, bottle, level);
            }).details(who -> madeOf(who, bottle)).description(who -> bottle.text());
        menu.open(player);
        return AbilityWheel.Result.FREE;
    }

    private static int missing(Player player, Herbs.Bottle bottle) {
        return Math.max(0, bottle.needs() - Herbs.count(player, bottle.herb()));
    }

    /** "2 Ironbark", or "1 Ironbark, 10 Life". */
    private static String madeOf(Player player, Herbs.Bottle bottle) {
        int missing = missing(player, bottle), herbs = bottle.needs() - missing;
        String life = missing * HERB_IN_LIFE + " Life";
        return missing == 0 ? herbs + " " + Herbs.nameOf(bottle.herb()) : herbs == 0 ? life : herbs + " " + Herbs.nameOf(bottle.herb()) + ", " + life;
    }

    /** Why they cannot brew it now, or "". From Sequence 7 Life stands in for a herb. Nothing stands in for a nest: it gives more Life than that. */
    static String lacksFor(Player player, Herbs.Bottle bottle) {
        if (bottle.from() < ChaosPrimogenitor.GARDENER && !Beyonder.hasSequence(player, bottle.from())) return "You do not know how to make that yet.";
        int missing = missing(player, bottle);
        if (missing == 0) return "";
        if (Herbs.herb(bottle.herb()) == null || !ChaosPrimogenitor.isPrimogenitor(player, ChaosPrimogenitor.SPELLMASTER))
            return "You need " + bottle.needs() + " " + Herbs.nameOf(bottle.herb()) + " for that.";
        return PrimogenitorLife.lacks(player, missing * HERB_IN_LIFE);
    }

    /** Takes the herbs (and Life for what is missing), and a second later the bottle is there. */
    static void brew(ServerPlayer player, Herbs.Bottle bottle, ServerLevel sl) {
        int missing = missing(player, bottle);
        if (missing > 0) PrimogenitorLife.pay(player, missing * HERB_IN_LIFE);
        Herbs.take(player, bottle.herb(), bottle.needs() - missing);
        PrimogenitorFx.concoct(player, sl, bottle.id());
        Later.run(sl, CONCOCT_TICKS, () -> {
            ItemStack made = Herbs.bottleOf(bottle.id(), 1);
            if (Spells.casterStillHere(player, sl)) give(player, made);
            else Block.popResource(sl, player.blockPosition(), made);              // it falls out of their hands
        });
    }

    // =========================
    // Hedge
    // =========================

    static AbilityWheel.Result hedge(ServerPlayer player, ServerLevel sl) {
        Vec3 at = Spells.groundNear(player, sl, Spells.aimGround(player, sl, HEDGE_RANGE), 2);
        if (at == null) return ChaosPrimogenitor.refuse(player, "There is no ground for it to grow in.");
        return raiseHedge(player, at, player.getYRot(), sl) ? AbilityWheel.Result.DONE : ChaosPrimogenitor.refuse(player, "Nothing grows here.");
    }

    /** Hedge, for anyone: its middle on the ground and the way it faces. One each: a new one lets the old one wither. */
    static boolean raiseHedge(LivingEntity caster, Vec3 at, float yaw, ServerLevel sl) {
        UUID id = UUID.randomUUID();
        boolean[] stands = {true};
        Wall.at(at, yaw, HEDGE_WIDTH, HEDGE_HEIGHT).lasts(HEDGE_TICKS).stopsProjectiles().onEnd(() -> {
            stands[0] = false;
            PrimogenitorFx.hedgeEnds(sl, at, id);
        }).raise(caster, sl, HEDGE);
        PrimogenitorFx.hedge(sl, at, yaw, HEDGE_WIDTH, HEDGE_HEIGHT, HEDGE_TICKS, id);
        Later.repeat(sl, 20, HEDGE_TICKS, tick -> {
            if (stands[0]) prick(caster, at, yaw, sl);
            return stands[0];
        });
        return true;
    }

    /** Every enemy that touches the thorns. */
    private static void prick(LivingEntity caster, Vec3 at, float yaw, ServerLevel sl) {
        Vec3 face = Vec3.directionFromRotation(0, yaw), along = new Vec3(face.z, 0, -face.x);
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, new AABB(at, at.add(0, HEDGE_HEIGHT, 0)).inflate(HEDGE_WIDTH / 2 + 1, 1, HEDGE_WIDTH / 2 + 1), one -> Spells.isEnemy(caster, one))) {
            Vec3 way = one.position().subtract(at);
            double half = one.getBbWidth() / 2;
            if (Math.abs(way.dot(face)) > PRICKS_WITHIN + half || Math.abs(way.dot(along)) > HEDGE_WIDTH / 2 + half || way.y > HEDGE_HEIGHT || way.y + one.getBbHeight() < 0) continue;
            PrimogenitorFx.hedgePricks(one, sl);
            ChaosPrimogenitor.strike(caster, one, PRICKS * ChaosPrimogenitor.might(caster, ChaosPrimogenitor.GARDENER));
        }
    }

    // =========================
    // Moments
    // =========================

    @Override public void leaves(ServerPlayer player) {
        beds(player.getUUID()).forEach(PrimogenitorGardener::end);
    }

    @Override public void stops() {
        BEDS.clear();
    }
}

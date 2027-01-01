package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.minecraft.world.level.block.AbstractCandleBlock;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.HitForecast;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** What a Fool has without doing anything. The larger ones are classes of their own: GoodMemory, Seeing, Prayers, Returns, CarefulWhatYouSay. One more: a line in tick(...) or second(...), and one in FoolGuide. */
final class FoolPassives {

    static final double WARNS = 16, WARNS_GOD = 32, ALWAYS = 24;
    static final int DEEP = 6;
    private static final Identifier ACROBAT = Physique.id("fool_acrobat"), HANDS = Physique.id("fool_quick_hands");
    private static final Map<UUID, Integer> KNOWN = new HashMap<>(), WEB = new HashMap<>(), WARNED = new HashMap<>(), TAUNTED = new HashMap<>();
    private static final Map<UUID, String> EMBLEM = new HashMap<>();
    /** Half a god: what is left of a blow. A weak body: how much more a blast does. */
    static final float HALF_A_GOD = .8f, WEAK_BODY = 1.25f;

    static {
        Information.addMisreading((reader, target) -> {
            if (!(target instanceof ServerPlayer one) || one == reader || !FoolPathway.isFool(one, 8) || reader instanceof LivingEntity who && (Spells.isFriend(one, who) || FoolPathway.sequenceOf(one) > 1 && Beyonder.hasSequence(who, 0))) return false;
            FoolDeeds.misread(one);
            return true;
        });
        Root.addDurationScale((who, restriction) -> !(who instanceof ServerPlayer) || !FoolPathway.isFool(who, 7) ? 1 : (float) holds(FoolPathway.sequenceOf(who)));
    }

    static {                                                                                                // fifty heads
        Fear.addDurationScale(FoolPassives::share);
        Slumber.addDurationScale(FoolPassives::share);
        Fear.addImmunity(FoolPassives::nothingTakesHold);
        Slumber.addImmunity(FoolPassives::nothingTakesHold);
        Madness.addImmunity(FoolPassives::nothingTakesHold);
        Taunt.addImmunity(FoolPassives::nothingTakesHold);
    }

    private FoolPassives() {}

    static void init() {}

    /** Soft bones: which part of a hold is left. */
    static double holds(int sequence) { return sequence > 7 ? 1 : sequence > 5 ? .5 : sequence > 3 ? .25 : .05; }

    static void tick(ServerPlayer you, ServerLevel sl) {
        int sequence = FoolPathway.sequenceOf(you);
        if (you.tickCount % 20 == 0) second(you, sl, sequence);
        if (you.tickCount % 5 == 0) danger(you, sl, sequence);
        GoodMemory.tick(you, sl);
        Seeing.tick(you, sl, sequence);
        if (sequence <= 4) taunted(you, sequence);
        if (sequence <= 7) {
            web(you, sl, sequence);
            if (you.tickCount % 5 == 0 && you.isUnderWater() && you.getAirSupply() < you.getMaxAirSupply() && deep(you, sl) <= pipe(sequence)) you.setAirSupply(you.getMaxAirSupply());
        }
    }

    private static void second(ServerPlayer you, ServerLevel sl, int sequence) {
        KNOWN.put(you.getUUID(), sequence);
        hearts(you, sequence);
        Physique.keep(you, Attributes.MOVEMENT_SPEED, ACROBAT, .25, AttributeModifier.Operation.ADD_MULTIPLIED_BASE, sequence <= 8);
        Physique.keep(you, Attributes.ATTACK_SPEED, HANDS, sequence <= 1 ? .5 : .25, AttributeModifier.Operation.ADD_MULTIPLIED_BASE, sequence <= 7);
        if (sequence <= 8) Deck.shows(you);
        if (sequence <= 7) Figurines.shows(you);
        StringBuilder points = new StringBuilder();
        for (Authority one : Authority.values()) points.append(FoolPermissions.point(you, one).ordinal());
        if (!points.toString().equals(EMBLEM.put(you.getUUID(), points.toString())) || you.tickCount % 400 == 0) FoolHud.emblem(you, one -> FoolPermissions.point(you, one));
        if (sequence <= 2) {
            Returns.shows(you);
            if (you.isAlive() && you.getHealth() < you.getMaxHealth()) Healing.apply(you, you.getMaxHealth() * growsBack(sequence));
        }
        if (sequence <= 4 && sequence > 2 && !FoolForms.is(you) && Madness.get(you) > 0) Madness.reduce(you, sequence == 4 ? 1 : 2);
        if (sequence == 0 && you.tickCount % 40 == 0) for (LivingEntity one : FoolPathway.foes(you, sl, you.position(), ALWAYS)) if (FiveEyes.of(one, you) == 0) FiveEyes.shut(you, one, 1);
    }

    static void hearts(ServerPlayer you, int sequence) { Physique.keep(you, Attributes.MAX_HEALTH, ACROBAT, hearts(sequence), AttributeModifier.Operation.ADD_VALUE, sequence <= 8); }

    /** In health, two to a heart: Acrobat. */
    static int hearts(int sequence) { return sequence > 8 ? 0 : sequence > 6 ? 4 : sequence > 4 ? 6 : sequence == 4 ? 14 : sequence == 3 ? 18 : sequence == 2 ? 22 : 26; }

    // ---------- half a god, fifty heads ----------

    /** What is left of a blow: a fifth does not get through from Sequence 4 on, and a blast does a quarter more to the weak body of a Fool. */
    static float takes(LivingEntity victim, DamageSource source) {
        if (!(victim instanceof ServerPlayer) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !FoolPathway.isFool(victim, 4)) return 1;
        return FoolPathway.sequenceOf(victim) == 0 && hitsEverything(victim, source) ? HALF_A_GOD * WEAK_BODY : HALF_A_GOD;
    }

    /** Blasts and storms: what does not aim at anybody. */
    static boolean hitsEverything(LivingEntity victim, DamageSource source) { return source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.IS_LIGHTNING) || Spells.isStill(victim); }

    /** How much of a fear, a sleep or a charm is left on them. */
    static double share(LivingEntity who) { return !FoolPathway.isFool(who, 4) ? 1 : FoolPathway.isFool(who, 3) ? .1 : .2; }

    /** Five thousand worms: nothing takes hold of all of them. */
    static boolean nothingTakesHold(LivingEntity who) { return FoolPathway.isFool(who, 2); }

    private static void taunted(ServerPlayer you, int sequence) {
        if (!Taunt.isTaunted(you)) TAUNTED.remove(you.getUUID());
        else if (you.tickCount >= TAUNTED.computeIfAbsent(you.getUUID(), id -> you.tickCount + (int) Math.ceil(Taunt.ticksLeft(you) * share(you)))) Taunt.remove(you);
    }

    /** Which part of your health comes back every second. */
    static float growsBack(int sequence) { return sequence > 2 ? 0 : sequence == 2 ? .02f : sequence == 1 ? .03f : .04f; }

    // ---------- feeling for danger ----------

    /** How long before it happens. */
    static int before(LivingEntity you, int sequence) {
        int ticks = sequence == 0 ? 40 : sequence <= 8 ? 20 : 10;
        return Dreams.foresees(you) ? ticks + 10 : ticks;
    }

    private static void danger(ServerPlayer you, ServerLevel sl, int sequence) {
        HitForecast.Blow blow = null;
        int before = before(you, sequence);
        for (HitForecast.Blow one : HitForecast.coming(you, sl, sequence == 0 ? WARNS_GOD : WARNS, before)) if (one.damage() > 0 && !friendly(you, one)) {
            blow = one;
            break;
        }
        if (blow == null && Deck.watched(you) instanceof LivingEntity watched && watched.level() == sl && Intentions.preparing(watched, sl) != null) {
            warns(you, watched.getEyePosition(), watched, 2, 10);
            return;
        }
        if (blow != null) {
            warns(you, blow.from(), blow.by(), sequence, Math.max(8, blow.ticks()));
            FoolDeeds.warned(you, sl, blow.ticks());
        }
        else if (sequence <= 8 && you.tickCount % 10 == 0 && you.onGround() && you.getKnownMovement().horizontalDistanceSqr() > .001 && ahead(you, sl)) FoolHud.danger(you, 12);
    }

    private static boolean friendly(ServerPlayer you, HitForecast.Blow blow) { return blow.by() != null && Spells.isFriend(you, blow.by()); }

    private static void warns(ServerPlayer you, Vec3 from, @Nullable LivingEntity by, int sequence, int ticks) {
        WARNED.put(you.getUUID(), you.tickCount);
        FoolHud.danger(you, from, ticks);
        if (sequence <= 5) {
            FiveEyesFx.danger(you, from, ticks);
            if (by != null) you.sendOverlayMessage(by.getDisplayName().copy().withStyle(ChatFormatting.YELLOW));
        }
        if (sequence <= 2) FiveEyesFx.danger(you, from, you.position().add(0, 1, 0), ticks);
    }

    /** Were they warned a moment ago? For the tests, and for whoever wants to know. */
    static boolean warned(LivingEntity you, int ticks) { return WARNED.containsKey(you.getUUID()) && you.tickCount - WARNED.get(you.getUUID()) <= ticks; }

    /** A trap or a deep fall two steps ahead. */
    static boolean ahead(ServerPlayer you, ServerLevel sl) {
        Vec3 way = you.getKnownMovement().multiply(1, 0, 1).normalize();
        for (int step = 1; step <= 3; step++) {
            BlockPos feet = BlockPos.containing(you.position().add(way.scale(step)));
            if (Coin.trap(sl, feet) != null) return true;
            if (FoolPathway.sequenceOf(you) > 4 && deepFall(sl, feet)) return true;
        }
        return false;
    }

    private static boolean deepFall(ServerLevel sl, BlockPos feet) {
        for (int down = 0; down <= DEEP; down++) if (!sl.getBlockState(feet.below(down)).getCollisionShape(sl, feet.below(down)).isEmpty() || !sl.getFluidState(feet.below(down)).isEmpty()) return false;
        return true;
    }

    // ---------- a spark between two fingers ----------

    /** You look at something within 5 blocks that a spark can light: a candle, a lamp, a campfire. */
    static boolean spark(LivingEntity you) { return you.pick(5, 1, false) instanceof BlockHitResult hit && hit.getType() != HitResult.Type.MISS && canBeLit(you.level().getBlockState(hit.getBlockPos())); }

    private static boolean canBeLit(BlockState state) { return (state.getBlock() instanceof CampfireBlock || state.getBlock() instanceof AbstractCandleBlock) && !state.getValue(BlockStateProperties.LIT) && !state.getOptionalValue(BlockStateProperties.WATERLOGGED).orElse(false); }

    /** An empty hand on a candle or a campfire: it burns. Paper in the hand on the ground: it burns there. */
    static boolean lights(ServerPlayer you, BlockPos pos, ItemStack held) {
        if (!FoolPathway.isFool(you, 9) || !you.isShiftKeyDown() && !held.isEmpty() && !held.is(Items.PAPER)) return false;
        ServerLevel sl = you.level();
        BlockState state = sl.getBlockState(pos);
        if (canBeLit(state)) sl.setBlockAndUpdate(pos, state.setValue(BlockStateProperties.LIT, true));
        else if (held.is(Items.PAPER) && sl.mayInteract(you, pos) && sl.getBlockState(pos.above()).isAir() && BaseFireBlock.canBePlacedAt(sl, pos.above(), Direction.UP)) {
            held.shrink(1);
            sl.setBlockAndUpdate(pos.above(), BaseFireBlock.getState(sl, pos.above()));
            pos = pos.above();
        } else return false;
        GraftFx.flameRises(Eyes.all(sl), Vec3.atCenterOf(pos), .5f, false);
        Flames.lit(you, sl, pos);
        return true;
    }

    // ---------- acrobat, soft bones, the air pipe, quick hands ----------

    /** How far you fall without a scratch. */
    static double falls(int sequence) { return sequence > 8 ? 0 : sequence == 8 ? 8 : sequence > 5 ? 12 : sequence == 5 ? 20 : 100000; }

    /** Blows and shots are a tenth stronger from Sequence 6 on. Abilities have their own numbers. */
    static float strikes(LivingEntity you) { return FoolPathway.striker == null && FoolPathway.isFool(you, 6) && !Spells.isSpellHit(you) ? 1.1f : 1; }

    /** How many blocks of water may stand over you. */
    static int pipe(int sequence) { return sequence > 7 ? 0 : sequence == 7 ? 5 : sequence == 6 ? 20 : sequence == 5 ? 60 : 100000; }

    static int deep(LivingEntity you, ServerLevel sl) {
        BlockPos.MutableBlockPos at = BlockPos.containing(you.getEyePosition()).mutable();
        int deep = 0;
        while (deep < 400 && sl.getFluidState(at).is(FluidTags.WATER)) {
            at.move(Direction.UP);
            deep++;
        }
        return deep;
    }

    /** A web holds you for a second, half of that from Sequence 5 on, and from 3 on not at all: you slip out and it tears. */
    private static void web(ServerPlayer you, ServerLevel sl, int sequence) {
        BlockPos at = sl.getBlockState(you.blockPosition()).is(Blocks.COBWEB) ? you.blockPosition() : sl.getBlockState(you.blockPosition().above()).is(Blocks.COBWEB) ? you.blockPosition().above() : null;
        if (at == null) WEB.remove(you.getUUID());
        else if (WEB.merge(you.getUUID(), 1, Integer::sum) >= (sequence > 5 ? 20 : sequence > 3 ? 10 : 1)) sl.destroyBlock(at, true, you);
    }

    /** Eating, drawing and loading: one tick more every fourth tick, every second one from Sequence 1 on. */
    static int uses(LivingEntity you, int left) { return left > 1 && you instanceof ServerPlayer && FoolPathway.isFool(you, 7) && left % (FoolPathway.sequenceOf(you) <= 1 ? 2 : 4) == 0 ? left - 1 : left; }

    /** Nobody hears your steps: sneaking from Sequence 7 on, walking from 4 on. */
    static boolean silent(LivingEntity you) { return you instanceof ServerPlayer && FoolPathway.isFool(you, 7) && (you.isShiftKeyDown() || FoolPathway.sequenceOf(you) <= 4); }

    // ---------- the end ----------

    static void left(ServerPlayer you) {
        if (KNOWN.remove(you.getUUID()) == null) return;
        hearts(you, 9);
        Physique.remove(you, Attributes.MOVEMENT_SPEED, ACROBAT);
        Physique.remove(you, Attributes.ATTACK_SPEED, HANDS);
        FoolHud.hideCards(you);
        FoolHud.hideSleeve(you);
        FoolHud.hideEmblem(you);
        FoolHud.hideWishes(you);
        FoolHud.hideLives(you);
        FoolHud.hideMiracles(you);
    }

    static void forget(UUID who) {
        KNOWN.remove(who);
        EMBLEM.remove(who);
        TAUNTED.remove(who);
        GoodMemory.forget(who);
        Seeing.forget(who);
        CarefulWhatYouSay.forget(who);
        WEB.remove(who);
        WARNED.remove(who);
    }

    static void stops() {
        KNOWN.clear();
        EMBLEM.clear();
        TAUNTED.clear();
        GoodMemory.stops();
        Seeing.stops();
        CarefulWhatYouSay.stops();
        WEB.clear();
        WARNED.clear();
    }
}

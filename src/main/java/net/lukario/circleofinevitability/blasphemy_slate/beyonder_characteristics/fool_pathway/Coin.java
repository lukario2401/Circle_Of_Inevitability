package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.minecraft.world.level.block.TripWireBlock;
import net.minecraft.world.level.block.BasePressurePlateBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.TrappedChestBlock;
import net.minecraft.world.level.block.TripWireHookBlock;
import net.minecraft.world.level.block.InfestedBlock;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.EatenBlocks;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.StructureFinder;
import net.lukario.circleofinevitability.combat.WhatHappened;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.Breach.Side;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Flip a Coin: a question with a yes or a no. One more question is one ask(...) below: from which Sequence on, its words, how the world answers, and what happens to
 * the world when you turn the coin over (null: it cannot be turned).
 */
final class Coin {

    static final double NEAR = 32, LOOKS = 24;
    static final int TURNS_WITHIN = 160, PEACE = 400, SAFE = 600, DAY = 24000;

    record Answer(FateFx.Side side, String more) {
        static Answer of(boolean yes, String more) { return new Answer(yes ? FateFx.Side.HEADS : FateFx.Side.TAILS, more); }
    }

    interface Ask { @Nullable Answer asks(ServerPlayer you, ServerLevel sl); }
    interface Turn { boolean turns(ServerPlayer you, ServerLevel sl, Answer was); }

    /** 'good': the answer you would rather have, for Sequence 0. */
    record Question(String id, int from, String words, String icon, Ask ask, @Nullable Turn turn, FateFx.@Nullable Side good) {}

    static final Map<String, Question> QUESTIONS = new LinkedHashMap<>();
    private record Fallen(String question, Answer answer, long tick) {}
    private static final Map<UUID, Fallen> LAST = new HashMap<>();
    /** Whom nobody here wants to hurt, and for whom no trap goes off. */
    private static final Until PEACEFUL = new Until(), TRAPLESS = new Until();

    static {
        ask("danger", 9, "Does somebody near me want to hurt me?", "flip_a_coin", (you, sl) -> {
            LivingEntity who = Spells.nearest(hunters(you, sl), you.position());
            return Answer.of(who != null, who == null ? "" : who.getDisplayName().getString() + ", " + StructureFinder.direction(you.position(), who.position()));
        }, (you, sl, was) -> {
            PEACEFUL.set(you, PEACE);
            for (LivingEntity one : hunters(you, sl)) if (one instanceof Mob mob) LoseTrack.forget(mob, you);
            return true;
        }, FateFx.Side.TAILS);
        ask("safe", 9, "Is this block, this door or this chest safe?", "flip_a_coin", (you, sl) -> {
            if (!(you.pick(LOOKS, 1, false) instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) return null;
            String trap = trap(sl, hit.getBlockPos());
            return Answer.of(trap == null, trap == null ? "" : trap);
        }, (you, sl, was) -> {
            TRAPLESS.set(you, SAFE);
            return true;
        }, FateFx.Side.HEADS);
        ask("cave", 9, "Is there a cave under me?", "flip_a_coin", (you, sl) -> {
            int deep = cave(sl, you.blockPosition());
            return Answer.of(deep > 0, deep > 0 ? deep + " blocks down" : "");
        }, (you, sl, was) -> was.side == FateFx.Side.TAILS && EatenBlocks.sphere(you, sl, you.position().add(0, -9, 0), 4, 6000) > 0, null);
        ask("weather", 9, "Will the weather change today?", "flip_a_coin", (you, sl) -> {
            var weather = sl.getWeatherData();
            int next = weather.isRaining() ? weather.getRainTime() : Math.max(weather.getClearWeatherTime(), weather.getRainTime());
            boolean today = next < DAY - Math.floorMod(sl.getOverworldClockTime(), (long) DAY);
            return Answer.of(today, today ? (weather.isRaining() ? "It clears up" : "Rain") + " in " + Math.max(1, next / 1200) + " min" : "");
        }, (you, sl, was) -> {
            boolean rains = sl.getWeatherData().isRaining();
            if (was.side == FateFx.Side.TAILS) rains = !rains;                                                // it changes after all, now
            sl.getServer().setWeatherParameters(rains ? 0 : DAY, rains ? DAY : 0, rains, false);
            return true;
        }, null);
        ask("magical", 7, "Is this thing magical?", "spirit_vision", (you, sl) -> {
            Entity thing = FoolPathway.aimedThing(you, LOOKS);
            if (thing instanceof ItemEntity item) return Answer.of(SpiritVision.isMagical(item.getItem()), item.getItem().getHoverName().getString());
            if (thing instanceof LivingEntity one) return Answer.of(Beyonders.isBeyonder(one), one.getDisplayName().getString());
            if (you.pick(LOOKS, 1, false) instanceof BlockHitResult hit && hit.getType() != HitResult.Type.MISS)
                return Answer.of(sl.getBlockEntity(hit.getBlockPos()) instanceof Container chest && SpiritVision.holdsMagic(chest), sl.getBlockState(hit.getBlockPos()).getBlock().getName().getString());
            return Answer.of(SpiritVision.isMagical(you.getMainHandItem()), you.getMainHandItem().getHoverName().getString());
        }, null, null);
        ask("beyonder", 7, "Is this somebody a Beyonder?", "spirit_vision", (you, sl) -> {
            LivingEntity one = Spells.aimLiving(you, sl, LOOKS, false, who -> true);
            if (one == null || Information.blocked(you, one)) return null;
            boolean is = Beyonders.isBeyonder(one);
            return Answer.of(is, is ? Beyonders.pathwayOf(one) + ", Sequence " + Beyonders.sequenceOf(one) : one.getDisplayName().getString());
        }, null, null);
        ask("win", 5, "Can I win against this one?", "flip_a_coin", (you, sl) -> {
            LivingEntity one = Spells.aimLiving(you, sl, LOOKS * 2, false, who -> true);
            if (one == null || Information.blocked(you, one)) return null;
            double mine = strength(you), theirs = strength(one);
            String who = one.getDisplayName().getString();
            return mine > theirs * 1.4 ? Answer.of(true, who) : theirs > mine * 1.4 ? Answer.of(false, who) : new Answer(FateFx.Side.EDGE, "It will be close");
        }, (you, sl, was) -> {
            LivingEntity one = Spells.aimLiving(you, sl, LOOKS * 2, false, who -> true);
            if (one == null) return false;
            if (was.side == FateFx.Side.HEADS) Vulnerable.add(you, .25f, .25f, PEACE);
            else Vulnerable.add(one, .25f, .25f, PEACE);
            return true;
        }, FateFx.Side.HEADS);
        ask("today", 3, "Has anybody been here today?", "dream_divination", (you, sl) -> {
            var deed = WhatHappened.near(sl, you.position(), NEAR, DAY).stream().filter(one -> !one.name().equals(you.getName().getString())).findFirst();
            return Answer.of(deed.isPresent(), deed.map(one -> one.says() + ", " + one.ago(sl)).orElse(""));
        }, null, null);
        ask("died", 3, "Did somebody die here?", "dream_divination", (you, sl) -> {
            var deed = WhatHappened.near(sl, you.position(), NEAR, DAY).stream().filter(one -> one.does().startsWith("died") || one.does().startsWith("killed")).findFirst();
            return Answer.of(deed.isPresent(), deed.map(one -> one.says() + ", " + one.ago(sl)).orElse(""));
        }, null, null);
    }

    private Coin() {}

    private static void ask(String id, int from, String words, String icon, Ask ask, @Nullable Turn turn, FateFx.@Nullable Side good) { QUESTIONS.put(id, new Question(id, from, words, icon, ask, turn, good)); }

    static void choose(ServerPlayer player) {
        int sequence = FoolPathway.sequenceOf(player);
        String chosen = Kept.chosen(player, "flip_a_coin", "danger");
        List<Question> all = List.copyOf(QUESTIONS.values());
        AbilityList list = AbilityList.create("fool_coin").title("Ask the coin").hint("Heads is yes. It falls at once");
        for (Question one : all) list.row(FoolPathway.icon(one.icon), one.words, sequence > one.from ? "Sequence " + one.from : sequence <= 2 && one.turn != null && mayTurn(player, one.id) ? "can be turned over" : "").locked(sequence > one.from).marked(one.id.equals(chosen));
        list.onPick((you, picks) -> {
            if (picks.isEmpty() || picks.getFirst() < 0) return;
            Kept.choose(you, "flip_a_coin", all.get(picks.getFirst()).id);
            FoolPathway.fire(you, "flip_a_coin");
        }).open(player);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = FoolPathway.sequenceOf(player);
        Question question = QUESTIONS.getOrDefault(Kept.chosen(player, "flip_a_coin", "danger"), QUESTIONS.get("danger"));
        if (sequence > question.from) question = QUESTIONS.get("danger");
        if (sequence <= 2 && turnsOver(player, sl, question)) return AbilityWheel.Result.DONE;
        Answer answer = question.ask.asks(player, sl);
        if (answer == null) return FoolPathway.refuse(player, "The coin wants to know what you mean: look at it");
        FoolDeeds.asked(player);
        Eyes all = Eyes.all(sl);
        if (sequence <= 8) FateFx.coinAtOnce(all, player, answer.side);
        else FateFx.coin(all, player, answer.side);
        Question asked = question;
        Later.run(sl, sequence <= 8 ? 1 : FateFx.COIN_FALLS, () -> {
            says(player, asked, answer, sequence <= 4);
            LAST.put(player.getUUID(), new Fallen(asked.id, answer, sl.getGameTime()));
            if (sequence == 0 && asked.good != null && answer.side != asked.good) turnsOver(player, sl, asked);
        });
        return AbilityWheel.Result.DONE;
    }

    private static void says(ServerPlayer player, Question question, Answer answer, boolean more) {
        String word = switch (answer.side) { case HEADS -> "Heads: yes"; case TAILS -> "Tails: no"; case EDGE -> "It stays on its edge"; };
        player.sendSystemMessage(Component.literal("§6" + question.words + " §f" + word + (more && !answer.more.isEmpty() ? " §7(" + answer.more + ")" : "")));
    }

    static boolean mayTurn(ServerPlayer player, String question) {
        long day = player.level().getOverworldClockTime() / DAY;
        return FoolPathway.sequenceOf(player) == 0 || Kept.of(player).getLongOr("fool_turned_" + question, -1) != day;
    }

    /** The other side is the right one, and the world has to follow. */
    static boolean turnsOver(ServerPlayer player, ServerLevel sl, Question question) {
        Fallen last = LAST.get(player.getUUID());
        if (last == null || question.turn == null || !last.question.equals(question.id) || sl.getGameTime() - last.tick > TURNS_WITHIN || !mayTurn(player, question.id)) return false;
        LAST.remove(player.getUUID());
        if (!question.turn.turns(player, sl, last.answer)) return false;
        Kept.of(player).putLong("fool_turned_" + question.id, sl.getOverworldClockTime() / DAY);
        FateFx.coinTurned(Eyes.all(sl), player);
        player.sendSystemMessage(Component.literal("§6" + question.words + " §fThe other side is up"));
        return true;
    }

    // ---------- what it knows ----------

    private static List<LivingEntity> hunters(LivingEntity you, ServerLevel sl) {
        List<LivingEntity> all = FoolPathway.foes(you, sl, you.position(), NEAR);
        all.removeIf(one -> one instanceof Mob mob ? mob.getTarget() != you && !(one instanceof Enemy && mob.getTarget() == null && mob.hasLineOfSight(you)) : you.getLastHurtByMob() != one);
        return all;
    }

    /** What is wrong with it, or null. */
    static @Nullable String trap(ServerLevel sl, BlockPos pos) {
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-1, -2, -1), pos.offset(1, 1, 1))) {
            BlockState state = sl.getBlockState(at);
            Block block = state.getBlock();
            if (block instanceof TntBlock || block instanceof TripWireBlock || block instanceof TripWireHookBlock || at.equals(pos) && (block instanceof TrappedChestBlock || block instanceof InfestedBlock) || block instanceof BasePressurePlateBlock || block instanceof DispenserBlock || state.getFluidState().is(FluidTags.LAVA))
                return block.getName().getString();
        }
        return null;
    }

    private static int cave(ServerLevel sl, BlockPos feet) {
        int open = 0;
        for (int down = 3; down < 64 && feet.getY() - down > sl.getMinY(); down++) {
            BlockPos at = feet.below(down);
            open = sl.getBlockState(at).isAir() && !sl.canSeeSky(at) ? open + 1 : 0;
            if (open >= 3) return down;
        }
        return 0;
    }

    static double strength(LivingEntity one) {
        double blow = one.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE) ? one.getAttributeValue(Attributes.ATTACK_DAMAGE) : 1;
        return (one.getHealth() + one.getAbsorptionAmount()) * (1 + one.getArmorValue() / 20.0) * (1 + blow / 4) * (Beyonders.isBeyonder(one) ? Math.pow(1.8, 10 - Beyonders.sequenceOf(one)) : 1);
    }

    /** Nobody here wants to hurt them, unless they begin it. */
    static boolean peaceful(LivingEntity you, LivingEntity attacker) { return PEACEFUL.is(you) && !Provoked.within(attacker, you, PEACE); }

    /** The trap does not go off. */
    static boolean trapless(LivingEntity you, DamageSource source) { return TRAPLESS.is(you) && !(source.getEntity() instanceof LivingEntity) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !source.is(DamageTypeTags.IS_FALL) && !source.is(DamageTypeTags.IS_DROWNING); }

    static void forget(UUID who) {
        LAST.remove(who);
        PEACEFUL.end(who);
        TRAPLESS.end(who);
    }

    static void stops() {
        LAST.clear();
        PEACEFUL.clear();
        TRAPLESS.clear();
    }
}

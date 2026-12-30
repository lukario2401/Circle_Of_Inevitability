package net.lukario.circleofinevitability.blasphemy_slate.beyonder;

import net.lukario.circleofinevitability.advancing.Acting;
import net.lukario.circleofinevitability.advancing.SequencePotion;
import net.lukario.circleofinevitability.item.BeyonderCharacteristic;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * Digestion of the current Sequence (0..100 percent) and advancing to the next one.
 * Gains: time played, spirituality spent, hostile kills, acting (advancing/Acting). Rates: DigestionRates. Stored by SoulCore next to the Sequence.
 */
@Mod.EventBusSubscriber(modid = "circle_of_inevitability")
public final class Digestion {

    private Digestion() {}

    public static void add(Player player, float percent) {
        if (percent <= 0) return;
        SoulCore.setDigestion(player, SoulCore.getDigestion(player) + percent * DigestionRates.SPEED);
    }

    /** Whole percent, rounded down, for messages and the HUD. */
    public static int percent(Player player) {
        return (int) Math.floor(SoulCore.getDigestion(player));
    }

    /** Called by SoulCore.setSpirituality whenever spirituality goes down. */
    public static void onSpiritualitySpent(Player player, float amount) {
        float max = Beyonder.maxSpirituality(SoulCore.getSequence(player));   // the Sequence's own bar: a max potion must not slow digestion
        if (max <= 0 || amount <= 0) return;
        add(player, Math.min(DigestionRates.MAX_PERCENT_PER_SPEND, DigestionRates.PERCENT_PER_FULL_BAR_SPENT * amount / max));
    }

    @SubscribeEvent
    public static void onDigestionPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player().level().isClientSide()) return;
        Player player = event.player();
        if (player.tickCount % DigestionRates.TIME_STEP_TICKS != 0) return;
        add(player, DigestionRates.PERCENT_PER_MINUTE_PLAYED * DigestionRates.TIME_STEP_TICKS / 1200f);
    }

    @SubscribeEvent
    public static void onDigestionLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!(event.getEntity() instanceof Enemy)) return;
        if (event.getSource().getEntity() instanceof Player killer) {
            add(killer, DigestionRates.PERCENT_PER_HOSTILE_KILL);
        }
    }

    /** Result of an advance attempt, so the potion (and tests) can tell what happened. */
    public enum Result { ADVANCED, AT_STRONGEST, REQUIREMENT_NOT_MET }

    /**
     * Goes one Sequence down (stronger). Drinking the potion calls it (advancing/SequencePotionItem), after making sure that it is
     * the right one. Refused at Sequence 0 and while an AdvancementRequirement is not met; the player is told which.
     */
    public static Result advance(ServerPlayer player) {
        int target = SoulCore.getSequence(player) - 1;
        if (target < Beyonder.STRONGEST_SEQUENCE) {
            player.sendSystemMessage(Component.translatable("message.circle_of_inevitability.sequence.at_strongest"));
            return Result.AT_STRONGEST;
        }
        List<AdvancementRequirement.Check> checks = checks(player, target);
        if (!checks.stream().allMatch(AdvancementRequirement.Check::met)) {
            player.sendSystemMessage(Component.translatable("message.circle_of_inevitability.advancing.refused"));
            checks.forEach(check -> tell(player, check));
            return Result.REQUIREMENT_NOT_MET;
        }
        AdvancementRequirement.ALL.forEach(requirement -> requirement.spend(player, target));
        SoulCore.setSequence(player, target);
        SoulCore.setDigestion(player, 0f);
        player.sendSystemMessage(Component.translatable("message.circle_of_inevitability.sequence.advanced",
                target, SoulCore.getPathway(player)));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, 0.8f);
        for (java.util.function.ObjIntConsumer<ServerPlayer> listener : ADVANCED) listener.accept(player, target);
        return Result.ADVANCED;
    }

    private static final List<java.util.function.ObjIntConsumer<ServerPlayer>> ADVANCED = new java.util.ArrayList<>();

    /** Once, in a static block: told when somebody has advanced, with their new Sequence. Not for /beyonder sequence. */
    public static void addListener(java.util.function.ObjIntConsumer<ServerPlayer> listener) { ADVANCED.add(listener); }

    private static List<AdvancementRequirement.Check> checks(ServerPlayer player, int target) {
        return AdvancementRequirement.ALL.stream().flatMap(requirement -> requirement.checks(player, target).stream()).toList();
    }

    private static void tell(ServerPlayer player, AdvancementRequirement.Check check) {
        player.sendSystemMessage(Component.literal(check.met() ? "✔ " : "✘ ").append(check.text())
                .withStyle(check.met() ? ChatFormatting.GREEN : ChatFormatting.RED));
    }

    /** /beyonder advance: what the next Sequence still needs, its potion's recipe, and how to act. Changes nothing. */
    public static void showChecklist(ServerPlayer player) {
        String pathway = SoulCore.getPathway(player);
        int target = SoulCore.getSequence(player) - 1;
        if (!SequenceCommands.PATHWAYS.contains(pathway)) {
            player.sendSystemMessage(Component.translatable("message.circle_of_inevitability.advancing.no_pathway"));
            return;
        }
        if (target < Beyonder.STRONGEST_SEQUENCE) {
            player.sendSystemMessage(Component.translatable("message.circle_of_inevitability.sequence.at_strongest"));
            return;
        }
        player.sendSystemMessage(Component.translatable("message.circle_of_inevitability.advancing.title", target, pathway));
        SequencePotion recipe = SequencePotion.find(player.level(), pathway, target);
        boolean carried = player.getInventory().contains(stack ->
                new BeyonderCharacteristic(pathway, target).equals(stack.get(ModDataComponents.SEQUENCE_POTION.get())));
        tell(player, new AdvancementRequirement.Check(carried, recipe == null
                ? Component.translatable("message.circle_of_inevitability.brewing.no_recipe", pathway, target)
                : Component.translatable("message.circle_of_inevitability.advancing.potion", target, recipe.ingredientList())));
        checks(player, target).forEach(check -> tell(player, check));
        for (Acting.Rule rule : Acting.rulesOf(player.level(), pathway)) {
            player.sendSystemMessage(Component.translatable("message.circle_of_inevitability.advancing.acting", rule.description())
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}

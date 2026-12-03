package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.MonocleItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Disorder of the mind: about once every jumpSeconds[level] the selected hotbar slot jumps; from swapFrom, about once
 * every swapSeconds[level] two inventory stacks trade places; about once every whisperSeconds[level] a voice offers a
 * deal no one made. (Losing yourself at the top level is LoseYourselfDrawback, declared beside it.)
 */
public final class DisorderOfMindDrawback implements UniquenessDrawback {
    private static final String[] WHISPERS = {
            "...every law has a door. I can show you where.", "...name your price. Everyone has one.",
            "...sign here. No one reads the small print.", "...the crown fits. It always fits.",
            "...order is only a story the strong tell.", "...a little gold, and the judge forgets.",
            "...the throne is empty. Sit.", "...abolish it. Abolish all of it."};

    private final int[] jumpSeconds, swapSeconds, whisperSeconds;
    private final int swapFrom;

    public DisorderOfMindDrawback(int[] jumpSeconds, int swapFrom, int[] swapSeconds, int[] whisperSeconds) {
        this.jumpSeconds = jumpSeconds;
        this.swapFrom = swapFrom;
        this.swapSeconds = swapSeconds;
        this.whisperSeconds = whisperSeconds;
    }

    @Override
    public Component describe() {
        return Component.literal("Disorder of the mind: your hotbar slot jumps, your inventory reorders itself, and voices offer you deals.");
    }

    private static boolean oneIn(Wielder w, int seconds) {
        return seconds > 0 && w.player().getRandom().nextInt(seconds) == 0;
    }

    @Override
    public void second(Wielder w) {
        if (!UniquenessItem.active(this, w)) return;
        if (oneIn(w, w.at(jumpSeconds))) MonocleItem.act(w.level(), w.player(), MonocleItem.Act.SWAP);
        if (w.corruptionLevel() >= swapFrom && oneIn(w, w.at(swapSeconds))) swap(w);
        if (oneIn(w, w.at(whisperSeconds))) whisper(w);
    }

    /** Two stacks of the main inventory (never a uniqueness) trade places. False if there was nothing to swap. */
    public boolean swap(Wielder w) {
        Inventory inventory = w.player().getInventory();
        int a = w.player().getRandom().nextInt(36), b = w.player().getRandom().nextInt(36);
        ItemStack first = inventory.getItem(a), second = inventory.getItem(b);
        if (a == b || first.isEmpty() && second.isEmpty()
                || first.getItem() instanceof UniquenessItem || second.getItem() instanceof UniquenessItem) return false;
        inventory.setItem(a, second.copy());
        inventory.setItem(b, first.copy());
        inventory.setChanged();
        w.player().sendOverlayMessage(Component.literal("Things are not where you left them.").withStyle(ChatFormatting.DARK_PURPLE));
        return true;
    }

    public void whisper(Wielder w) {
        ServerPlayer player = w.player();
        player.sendSystemMessage(Component.literal(WHISPERS[player.getRandom().nextInt(WHISPERS.length)])
                .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
        Spells.sound(w.level(), player.position().add(player.getRandom().nextGaussian() * 3, 1, player.getRandom().nextGaussian() * 3),
                SoundEvents.EVOKER_AMBIENT, .4f, .5f);
    }
}

package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * The Wishes a Fool has earned, saved with them: Wishes.of(player), earns(player, 2), pays(player, 3). They come from Grant a Wish and are spent on Make a Wish,
 * Take a Face (the form of another Pathway) and whatever else costs some. 9 at Sequence 2, 18 at 1, 36 at 0.
 */
final class Wishes {

    private static final String KEPT = "fool_wishes";

    private Wishes() {}

    static int holds(int sequence) { return sequence > 2 ? 0 : sequence == 2 ? 9 : sequence == 1 ? 18 : 36; }

    static int of(Player you) { return Kept.of(you).getIntOr(KEPT, 0); }

    static void set(ServerPlayer you, int many) {
        Kept.of(you).putInt(KEPT, Math.clamp(many, 0, holds(FoolPathway.sequenceOf(you))));
        shows(you);
    }

    static void earns(LivingEntity who, int many) {
        if (!(who instanceof ServerPlayer you) || !FoolPathway.isFool(you, 2)) return;
        int before = of(you), holds = holds(FoolPathway.sequenceOf(you));
        set(you, before + many);
        you.sendOverlayMessage(Component.literal(before >= holds ? "You can hold no more than " + holds + " Wishes" : (many == 1 ? "You have earned a Wish: " : "You have earned " + many + " Wishes: ") + of(you) + " of " + holds));
    }

    /** Creative players wish for nothing. */
    static boolean pays(ServerPlayer you, int many) {
        if (you.isCreative()) return true;
        if (of(you) < many) return false;
        set(you, of(you) - many);
        return true;
    }

    static void shows(ServerPlayer you) {
        int sequence = FoolPathway.sequenceOf(you);
        if (sequence <= 2) FoolHud.wishes(you, of(you), holds(sequence));
        else FoolHud.hideWishes(you);
    }
}

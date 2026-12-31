package net.lukario.circleofinevitability.item.artifacts.uniqueness;

import net.lukario.circleofinevitability.item.artifacts.SealedArtifactItem;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The Uniqueness key (default R) when more than one Uniqueness answers it.
 *
 * Every Uniqueness that answers the key counts: the one worn on the head, one worn on the body that turns by itself and
 * lends abilities (in its own slot), the ones in either hand, and one that answers from anywhere on you
 * (Uniqueness.keyFromInventory). Two copies of the same one count once (the first found, in that order). A passive one
 * (Uniqueness.passive: The Fool's Mask) never counts: it has nothing to cast.
 *
 *   One of them:   R and sneak + R do what they always did (its cast; its own list).
 *   More:          sneak + R opens "which one does R use?". Click a row: R uses it from now on, and its own list
 *                  opens straight after (forms, modes, ability picks). Right-click a row: R uses it, nothing else opens.
 *                  R casts with the chosen one.
 *
 * The choice is kept per player (it survives relog and death). If the chosen one is not on you any more, R falls back
 * to the first one found in the order above (what R did before), and the choice comes back when it does.
 */
public final class UniquenessKey {
    /** Saved state (SealedArtifactItem.state) of the key, and the id of the chosen Uniqueness in it. */
    public static final String STATE = "uniqueness_key", ACTIVE = "active";
    /** The id of the "which one does R use?" list. */
    public static final String LIST_ID = "uniqueness_key_choose";

    private static final EquipmentSlot[] ORDER = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
            EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};

    private UniquenessKey() {}

    /** A Uniqueness the key can reach: its item, the stack it would use, and where it is (for the list). */
    public record Candidate(UniquenessItem item, ItemStack stack, String where) {
        public Uniqueness uniqueness() { return item.uniqueness(); }
    }

    /** Every Uniqueness the key reaches now, one per Uniqueness, in the order R used to look for one. */
    public static List<Candidate> candidates(Player player) {
        List<Candidate> found = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (EquipmentSlot slot : ORDER) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!(stack.getItem() instanceof UniquenessItem item)) continue;
            Uniqueness u = item.uniqueness();
            if (u.isPassive()) continue;                       // nothing to cast (Uniqueness.passive): R passes it by
            // Worn on the body (not the head), only one that turns by itself and lends abilities answers the key.
            boolean body = slot == EquipmentSlot.CHEST || slot == EquipmentSlot.LEGS || slot == EquipmentSlot.FEET;
            if (body && (!u.turnsByItself() || u.powers().isEmpty() || u.wornSlot() != slot)) continue;
            if (seen.add(u.id())) found.add(new Candidate(item, stack, where(slot)));
        }
        // A uniqueness that answers its key from anywhere on you (Uniqueness.keyFromInventory: The Key With No Door).
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem() instanceof UniquenessItem item && item.uniqueness().answersKeyFromInventory()
                    && seen.add(item.uniqueness().id()))
                found.add(new Candidate(item, stack, "carried"));
        }
        return found;
    }

    /** A passive Uniqueness (Uniqueness.passive) worn or held by this player, or null: what R would have found. */
    private static @Nullable Uniqueness passiveOn(ServerPlayer player) {
        for (EquipmentSlot slot : ORDER)
            if (player.getItemBySlot(slot).getItem() instanceof UniquenessItem item && item.uniqueness().isPassive())
                return item.uniqueness();
        return null;
    }

    private static String where(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> "worn on your head";
            case CHEST, LEGS, FEET -> "worn";
            case MAINHAND -> "in your main hand";
            case OFFHAND -> "in your off hand";
            default -> "on you";
        };
    }

    /** The id of the Uniqueness this player chose for R ("" if none yet). */
    public static String chosen(ServerPlayer player) {
        return SealedArtifactItem.state(player, STATE).getStringOr(ACTIVE, "");
    }

    /** Makes 'uniquenessId' the one R uses for this player (kept until they choose another). */
    public static void choose(ServerPlayer player, String uniquenessId) {
        SealedArtifactItem.state(player, STATE).putString(ACTIVE, uniquenessId);
    }

    /** The one R casts with: the chosen one if it is among 'all', else the first. Null if 'all' is empty. */
    public static @Nullable Candidate target(ServerPlayer player, List<Candidate> all) {
        if (all.isEmpty()) return null;
        String id = chosen(player);
        for (Candidate c : all) if (c.uniqueness().id().equals(id)) return c;
        return all.getFirst();
    }

    /** The one R would cast with now (null: none on them). */
    public static @Nullable Candidate target(ServerPlayer player) {
        return target(player, candidates(player));
    }

    /**
     * The key was pressed ('sneak': with sneak held). Returns false if they wear and hold no Uniqueness the key reaches.
     */
    public static boolean press(ServerLevel level, ServerPlayer player, boolean sneak) {
        List<Candidate> all = candidates(player);
        if (all.isEmpty()) {
            Uniqueness passive = passiveOn(player);
            player.sendOverlayMessage(Component.literal(passive != null
                    ? passive.name() + " has nothing to cast: everything it does happens by itself."
                    : "You wear and hold no Uniqueness."));
            return false;
        }
        if (sneak && KeyHold.repeats(player) && target(player, all).uniqueness().isCastInModes()) return true;   // R is held for it, and they only crouched
        if (sneak && all.size() > 1) {
            openChooser(player, all);
            return true;
        }
        Candidate c = target(player, all);
        c.item().useFrom(level, player, c.stack(), sneak);
        return true;
    }

    /** The "which one does R use?" list: one row per Uniqueness the key reaches, the one R uses now marked. */
    public static void openChooser(ServerPlayer player, List<Candidate> all) {
        Candidate current = target(player, all);
        List<String> ids = new ArrayList<>();
        AbilityList list = AbilityList.create(LIST_ID)
                .title("Uniqueness key · pick which one R uses")
                .hint("Click: R uses it, and its own list opens. Right-click: R uses it, nothing else opens.");
        for (Candidate c : all) {
            Uniqueness u = c.uniqueness();
            boolean on = c == current;
            ids.add(u.id());
            list.row(UniquenessItem.icon(u.hudIcon()), u.name(), c.where() + (on ? " · R uses this one" : "")).marked(on);
        }
        list.onPick((picker, picks) -> picked(picker, ids.get(picks.getFirst()), true))
                .onAltPick((picker, index) -> picked(picker, ids.get(index), false))
                .open(player);
    }

    /** A row was picked: R uses that one now; 'openList': its own list opens too, if it has one. */
    private static void picked(ServerPlayer player, String id, boolean openList) {
        Candidate c = null;
        for (Candidate candidate : candidates(player)) if (candidate.uniqueness().id().equals(id)) c = candidate;
        if (c == null) {                                    // dropped or taken off while the list was open
            player.sendOverlayMessage(Component.literal("That Uniqueness is no longer on you."));
            return;
        }
        choose(player, id);
        player.sendOverlayMessage(Component.literal("R now uses " + c.uniqueness().name() + "."));
        if (!openList || !hasOwnList(player, c) || !(player.level() instanceof ServerLevel level)) return;
        if (c.uniqueness().chooserList() != null) c.uniqueness().chooserList().accept(player, c.stack());   // its own (the Mist Sphere's Ledger)
        else c.item().useFrom(level, player, c.stack(), true);
    }

    /**
     * Its sneak + R opens a list of its own (abilities, forms, a worn one's mode picks). One with modes that does not
     * turn by itself steps its mode back instead, and one that turns by itself but is not worn in its slot puts itself
     * on: those are not lists, so picking them in the chooser only makes them the one R uses.
     */
    public static boolean hasOwnList(ServerPlayer player, Candidate c) {
        Uniqueness u = c.uniqueness();
        if (u.turnsByItself()) return !u.powers().isEmpty() && player.getItemBySlot(u.wornSlot()) == c.stack();
        return !u.hasModes() || u.isCastInModes();
    }
}

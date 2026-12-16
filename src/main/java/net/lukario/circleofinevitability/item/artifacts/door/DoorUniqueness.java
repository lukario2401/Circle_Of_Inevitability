package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.Conquered;
import net.lukario.circleofinevitability.item.artifacts.Suppression;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.tooltip.HiddenTooltip;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The Key With No Door: the Uniqueness of the Door Pathway (the Key Of Stars class in code). A key of black iron and
 * starlight whose bow is an eight-pointed star round an open keyhole full of night sky, and whose bit is a tiny door
 * frame. It fits no lock, because every place is a door to it. docs/SEALED_ARTIFACTS.md describes it for players.
 *
 * It answers the Uniqueness key (R) from anywhere on you: in a hand, the hotbar or deep in the inventory. R casts what
 * is picked, sneak + R opens the list (the Unbroken Circle's key, without the phases):
 *   Open a Door      go wherever you want (DoorTeleport, its own task)
 *   Spirit World     step into the spirit world and back out (DoorHidden, its own task): nothing touches you and you
 *                    touch nothing, nobody sees you and you see them; you walk on, and come out where you walked to.
 *                    In it you can still Open a Door (travel unseen); seen abilities wait until you step out.
 *   every ability you have seen cast (DoorSeen, its own task), one row each, cast as you saw it (strength 1). Each
 *                    waits its own recovery, longer the stronger its Sequence (DoorSeen.recovery, the only wait).
 *
 * Its price (each its own task, wired in here): you cannot stand still (DoorStillness: a timer, then the void just
 * under bedrock), Lost Coordinates (DoorLostCoordinates: a door may open off target), Someone Is Watching
 * (DoorWatcher), and the seen abilities go off by themselves (DoorWildCasting: the stronger, the rarer and later).
 * Every price asks exempt() first, so the Unshadowed helmet, creative and the Conquered are spared.
 *
 * It has no meter at all (Uniqueness.noMeter): nothing grows, nothing binds it, there is no "held too long". Its
 * stats are neutral: what it gives is the doors. In survival it drops from a Key Of Stars Beyonder mob of Sequence 1
 * or 0 killed by a player (BeyonderMobRules.UNIQUENESSES). Its look: tools/model_gen/door/models.py.
 */
public final class DoorUniqueness {
    public static final String ID = "door_uniqueness";
    /** Starlight: the key's glow, its messages and its sparks. */
    public static final int STARLIGHT_RGB = 0xA9C4FF, NIGHT_RGB = 0x2A2F6E;

    /** Open a Door adds no wait of its own: DoorTeleport's rest (longer after longer trips) is the only one. */
    public static final int OPEN_A_DOOR_COOLDOWN = 0;
    /** Spirit World adds no wait of its own: DoorHidden.TOGGLE_GAP (1 s, so one press never does both) is the only one. */
    public static final int SPIRIT_WORLD_COOLDOWN = 0;
    /** Seen abilities cast from R go off at this strength (DoorSeen.cast). Wild casts use their own, lower one. */
    public static final float SEEN_STRENGTH = 1f;
    /** Every seen row's id starts with this, then the ability's id. */
    public static final String SEEN_PREFIX = "door/seen/";

    // ---- its two own abilities (UniquePower: id, name, icon, Sequence, own cooldown ticks, words, what it does)
    public static final UniquePower OPEN_A_DOOR = UniquePower.of("door/open_a_door", "Open a Door", "door/open_a_door", 5,
            OPEN_A_DOOR_COOLDOWN,
            "Turn the key in the air and a door of starlight opens onto wherever you look: a spot, a creature, a place you marked. "
                    + "Look straight up for the list of places, or type coordinates.",
            (player, level) -> DoorTeleport.cast(player));
    public static final UniquePower SPIRIT_WORLD = UniquePower.of("door/spirit_world", "Spirit World", "door/spirit_world", 4,
            SPIRIT_WORLD_COOLDOWN,
            "Step into the spirit world: nothing can touch you and you touch nothing, no one sees you and you see them all. "
                    + "Walk where you like; cast it again and you step out where you walked to.",
            (player, level) -> DoorHidden.toggle(player));

    public static final Uniqueness UNIQUENESS = Uniqueness.create(ID, "The Key With No Door")
            .corruption(0, sequence -> 0, 0)                                                  // no meter: nothing grows
            .noMeter("Open a Door, the Spirit World, and every ability you have seen cast. R casts the pick; sneak + R picks.")
            .keyFromInventory()                                                               // R finds it anywhere on you
            .cooldown(4)                                                                      // 0.2 s between any two casts
            .hudIcon("door/key")
            .power(OPEN_A_DOOR)
            .power(SPIRIT_WORLD)
            // ---- unsealed (door-unsealed/CONTRACT.md): each answers only in its form (DoorUnsealed.only)
            .power(DoorUnsealed.only(DoorUnsealed.SEAL_AWAY, DoorUnsealed.Form.KEY, DoorUnsealed.Form.PANTS))
            .power(DoorUnsealed.only(DoorUnsealed.AMBUSH_DOOR, DoorUnsealed.Form.KEY))
            .power(DoorUnsealed.only(DoorUnsealed.SWAP_PLACES, DoorUnsealed.Form.KEY))
            .power(DoorUnsealed.only(DoorRevolving.POWER, DoorUnsealed.Form.KEY))
            .power(DoorUnsealed.only(DoorFracture.POWER, DoorUnsealed.Form.PANTS))
            .playerPowers(DoorUniqueness::seenPowers)                                         // one row per seen ability
            // ---- the price (each built by its own task; each asks exempt() first)
            .drawback(DoorStillness.DRAWBACK)                                                 // stand still: the void
            .drawback(DoorLostCoordinates.DRAWBACK)                                           // doors open off target
            .drawback(DoorWatcher.DRAWBACK)                                                   // someone is watching
            .drawback(DoorWildCasting.DRAWBACK)                                               // seen abilities go off by themselves
            // ---- unsealed (door-unsealed/CONTRACT.md): the form rows head its list; nothing casts while the key turns
            .picker(DoorUnsealed::openList)
            .guard(DoorUnsealed::refusal)
            .effects(new Uniqueness.Effects() {
                @Override
                public void cast(ServerLevel level, ServerPlayer player, UniquePower power) {
                    if (!power.id().startsWith(SEEN_PREFIX)) return;                         // its doors have their own looks
                    // A keyhole of starlight opens in front of you, and what you saw comes out of it.
                    var look = player.getLookAngle();
                    double x = player.getX() + look.x * .9, y = player.getEyeY() - .15 + look.y * .9, z = player.getZ() + look.z * .9;
                    for (int i = 0; i < 16; i++) {
                        double a = Math.PI * 2 * i / 16;
                        level.sendParticles(ParticleTypes.END_ROD, x + Math.cos(a) * .35 * -look.z, y + Math.sin(a) * .35,
                                z + Math.cos(a) * .35 * look.x, 1, 0, 0, 0, 0);
                    }
                    level.sendParticles(ParticleTypes.REVERSE_PORTAL, x, y, z, 10, .1, .1, .1, .02);
                    Spells.sound(level, player.position(), SoundEvents.AMETHYST_BLOCK_CHIME, .8f, 1.6f);
                }
            });

    static {
        UNIQUENESS.tooltip(tooltip());
    }

    private DoorUniqueness() {}

    // ---------- the contract (door/CONTRACT.md)

    /** True while this player carries the key anywhere: a hand, the inventory, a worn slot or the cursor. */
    public static boolean carried(Player player) {
        if (player == null) return false;
        for (EquipmentSlot slot : EquipmentSlot.values()) if (isKey(player.getItemBySlot(slot))) return true;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) if (isKey(inventory.getItem(i))) return true;
        return player.containerMenu != null && isKey(player.containerMenu.getCarried());
    }

    /**
     * True while its downsides leave this player alone: the Unshadowed helmet (Suppression.complete), creative and
     * spectator players, and the Conquered (the same people Wielder.exempt spares).
     */
    public static boolean exempt(Player player) {
        return player == null || player.isCreative() || player.isSpectator() || Conquered.isConquered(player)
                || Suppression.complete(player);
    }

    /** True for a stack of the key. */
    public static boolean isKey(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof UniquenessItem item && item.uniqueness() == UNIQUENESS;
    }

    // ---------- the key's list

    /**
     * Seconds a seen ability of this Sequence waits after a cast from R. The one wait is DoorSeen's own recovery
     * (DoorSeen.recovery, started by DoorSeen.cast); the key's rows add none of their own.
     */
    public static double seenCooldownSeconds(int sequence) {
        return DoorSeen.recovery(sequence) / 20.0;
    }

    /** One row of the key's list for every ability this player has seen cast (DoorSeen), strongest Sequence first. */
    static List<UniquePower> seenPowers(ServerPlayer player) {
        List<DoorSeen.Seen> seen = new ArrayList<>(DoorSeen.seen(player));
        seen.sort(Comparator.comparingInt(DoorSeen.Seen::sequence).thenComparing(s -> s.name().getString()));
        List<UniquePower> rows = new ArrayList<>(seen.size());
        java.util.Set<String> ids = new java.util.HashSet<>();
        for (DoorSeen.Seen each : seen) {
            String id = SEEN_PREFIX + each.abilityId();
            if (!ids.add(id)) continue;                                                      // one row per ability
            rows.add(seenPower(each, id));
        }
        return rows;
    }

    /** The row of one seen ability: cast at SEEN_STRENGTH; its only wait is DoorSeen's recovery, so no ownCooldown. */
    static UniquePower seenPower(DoorSeen.Seen seen, String id) {
        String pathway = seen.pathwayId() == null || seen.pathwayId().isEmpty() ? "an unknown Pathway" : "the " + seen.pathwayId() + " Pathway";
        return UniquePower.of(id, seen.name().getString(), seenIcon(seen), seen.sequence(),
                0,
                "Seen: " + pathway + ", Sequence " + seen.sequence() + ". The key opens onto the moment you saw it and casts it as it was cast. "
                        + seconds(DoorSeen.recovery(seen.sequence())) + " recovery.",
                (player, level) -> DoorSharpenedMemory.cast(player, seen, SEEN_STRENGTH));   // sharpened in the key form
    }

    /** The ability's own picture if the catalog knows it, else the key's keyhole. */
    private static String seenIcon(DoorSeen.Seen seen) {
        try {
            AbilityCatalog.Power power = AbilityCatalog.all().get(seen.abilityId());
            if (power != null && power.icon() != null) return power.icon();
        } catch (RuntimeException ignored) {
            // the catalog is not ready (early in a test): the generic picture will do
        }
        return "door/seen";
    }

    // ---------- tooltip

    /** The tooltip in the Unbroken Circle's layout: lore always, powers behind Shift, the price behind Alt, details behind Ctrl. */
    private static HiddenTooltip tooltip() {
        return HiddenTooltip.create()
                .line(Component.translatable("tooltip.circle_of_inevitability." + ID + ".power").withStyle(ChatFormatting.GRAY))
                .line(Component.literal("Tier VI · Uniqueness · the Door Pathway").withStyle(ChatFormatting.GOLD))
                .line(stack -> Component.literal("Form: ").withStyle(ChatFormatting.GRAY).append(DoorUnsealed.form(stack).label()))
                .line(Component.translatable("tooltip.circle_of_inevitability.door.use").withStyle(ChatFormatting.GRAY))
                .section(HiddenTooltip.Key.SHIFT, "its powers", s -> {
                    for (UniquePower power : UNIQUENESS.powers()) {
                        String only = DoorUnsealed.onlyText(power);
                        s.line(Component.literal("» " + power.name() + (only.isEmpty() ? "" : " (" + only + ")") + ": " + brief(Component.literal(power.description()))
                                + (power.ownCooldown() > 0 ? " (" + seconds(power.ownCooldown()) + ")" : "")).withStyle(ChatFormatting.AQUA));
                    }
                    s.line(Component.translatable("tooltip.circle_of_inevitability.door.seen").withStyle(ChatFormatting.AQUA));
                    s.line(Component.translatable("tooltip.circle_of_inevitability.door.unsealed.key").withStyle(ChatFormatting.WHITE));
                    s.line(Component.translatable("tooltip.circle_of_inevitability.door.unsealed.leggings").withStyle(ChatFormatting.BLUE));
                    for (UniquenessBoon boon : UNIQUENESS.boons())
                        s.line(Component.literal("+ " + brief(boon.describe())).withStyle(ChatFormatting.GOLD));
                })
                .section(HiddenTooltip.Key.ALT, "its price", s -> {
                    for (UniquenessDrawback drawback : UNIQUENESS.drawbacks())
                        s.line(Component.literal("• " + brief(drawback.describe())).withStyle(ChatFormatting.DARK_RED));
                    s.line(Component.literal("• Unsealed, all four bite " + DoorUnsealed.DOWNSIDE_SCALE + " times as hard, and breaking the seal draws the stars' eye.")
                            .withStyle(ChatFormatting.DARK_RED));
                })
                .section(HiddenTooltip.Key.CTRL, "the details", s -> s
                        .line(Component.translatable("tooltip.circle_of_inevitability.door.key").withStyle(ChatFormatting.GRAY))
                        .line(Component.literal("Open a Door reaches " + (int) DoorTeleport.AIM_REACH + " blocks where you aim; after a trip it rests "
                                + seconds(DoorTeleport.REST_MIN) + " to " + seconds(DoorTeleport.REST_MAX) + ", longer the further you went.")
                                .withStyle(ChatFormatting.GRAY))
                        .line(Component.literal("A seen ability waits after each cast: Sequence 0 " + seconds(DoorSeen.recovery(0)) + ", 1 "
                                + seconds(DoorSeen.recovery(1)) + ", 2 " + seconds(DoorSeen.recovery(2)) + ", 3 " + seconds(DoorSeen.recovery(3))
                                + ", 4 " + seconds(DoorSeen.recovery(4)) + ", 5 " + seconds(DoorSeen.recovery(5)) + ", 6-9 "
                                + seconds(DoorSeen.recovery(6)) + " to " + seconds(DoorSeen.recovery(9)) + ".").withStyle(ChatFormatting.GRAY))
                        .line(Component.translatable("tooltip.circle_of_inevitability.door.spirit").withStyle(ChatFormatting.GRAY))
                        .line(Component.literal("Sneak + R: its first rows unseal it into the key or the leggings, change it into its other form, or seal it again. "
                                + "Each change takes " + DoorUnsealed.seconds(DoorUnsealed.SWAP_TICKS) + ", with no attacks, blocking or casts meanwhile. "
                                + "Each form keeps its own pick.").withStyle(ChatFormatting.GRAY))
                        .line(Component.translatable("tooltip.circle_of_inevitability.door.unsealed.worn").withStyle(ChatFormatting.GRAY))
                        .line(Component.translatable("tooltip.circle_of_inevitability.door.meter").withStyle(ChatFormatting.GRAY))
                        .line(Component.literal("The tooltip shows each power and price in short; docs/SEALED_ARTIFACTS.md has them whole.").withStyle(ChatFormatting.DARK_GRAY)))
                .line(Component.translatable("tooltip.circle_of_inevitability." + ID + ".containment").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** "2 s", "0.5 s". */
    private static String seconds(int ticks) {
        return ticks % 20 == 0 ? ticks / 20 + " s" : String.format(java.util.Locale.ROOT, "%.1f s", ticks / 20f);
    }

    /** The first sentence of a description: the tooltip's short form. */
    static String brief(Component description) {
        String text = description.getString();
        int end = text.indexOf(". ");
        return end < 0 ? text : text.substring(0, end + 1);
    }
}

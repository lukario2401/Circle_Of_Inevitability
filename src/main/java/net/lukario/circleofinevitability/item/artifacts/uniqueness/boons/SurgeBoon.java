package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.combat.surge.Surge;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/**
 * A surge (combat/surge/Surge) while the uniqueness is worn: sprint and you speed up, fly where you look, hurt what
 * you pass through and dissolve, one Surge.Profile per mode (the last one given also serves any higher mode).
 * Give it to a worn uniqueness with .boon(surge) and, once, Surge.addSource(surge.whenWorn(UNIQUENESS)).
 */
public final class SurgeBoon implements UniquenessBoon {
    private final String name;
    private final Surge.Profile[] byMode;

    public SurgeBoon(String name, Surge.Profile... byMode) {
        this.name = name;
        this.byMode = byMode;
    }

    public Surge.Profile profile(int mode) {
        return byMode[Math.clamp(mode, 0, byMode.length - 1)];
    }

    @Override
    public Component describe() {
        Surge.Profile first = profile(0), last = profile(byMode.length - 1);
        String whole = first.limit() >= 1 ? "until nothing of you is left" : "though Slumbering it never takes all of you";
        return Component.literal(name + ": sprint and you surge, faster and faster; your feet leave the ground and you fly "
                + "where you look, up to " + blocks(first) + (byMode.length > 1 ? " (Active " + blocks(last) + ")" : "")
                + " blocks/s. You turn to darkness as you go, " + whole + ". What you pass through takes "
                + hearts(first.minHit()) + " to " + hearts(first.maxHit()) + " hearts. Ease off and it ebbs; stop and it is gone. "
                + "The landing never hurts.");
    }

    private static String blocks(Surge.Profile p) {
        return String.valueOf(Math.round(p.speedAt(p.limit()) * 20));
    }

    private static String hearts(float damage) {
        float h = damage / 2;
        return h == Math.round(h) ? String.valueOf(Math.round(h)) : String.valueOf(h);
    }

    /** A Surge source: the profile for the mode the uniqueness is in, while it is worn in its slot (and works). */
    public java.util.function.Function<net.minecraft.server.level.ServerPlayer, Surge.@org.jspecify.annotations.Nullable Profile> whenWorn(Uniqueness uniqueness) {
        return player -> {
            EquipmentSlot slot = uniqueness.wornSlot() == null ? EquipmentSlot.HEAD : uniqueness.wornSlot();
            ItemStack worn = player.getItemBySlot(slot);
            if (!(worn.getItem() instanceof UniquenessItem item) || item.uniqueness() != uniqueness) return null;
            return profile(uniqueness.mode(worn));
        };
    }
}

package net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;

import java.util.UUID;

/**
 * Where the glove's parts are joined: every hook between the soul list (HangedManSouls, part 1) and the servants
 * (HangedManServants, part 3), the soul screen and R (part 3) and the powers (part 4). connect() runs once, from
 * HangedMan's static block, so it is in place as soon as the item is registered.
 *
 * Who owns what:
 *  - HangedManSouls is the one list of souls; it calls Hooks.summon / dismiss / guard to move servants.
 *  - HangedManServants makes, moves and tracks the servant mobs, and tells the list back through ON_LOST (the servant
 *    died: lost, quietly, since the servant already said so) and ON_BACK (gone without dying: back inside).
 */
public final class HangedManWiring {
    private static boolean connected;

    private HangedManWiring() {}

    /** Joins the parts. Safe to call more than once. */
    public static synchronized void connect() {
        if (connected) return;
        connected = true;

        // ---- part 3: servants
        HangedManSouls.Hooks.summon = (player, soul) -> {
            EntityType<?> type = soul.entityType();
            if (type == null) return null;
            return HangedManServants.release(player, soul.id(), type, soul.pathway().isEmpty() ? null : soul.pathway(),
                    soul.sequence(), Component.literal(soul.name()),
                    soul.guard() ? HangedManServants.Mode.GUARD : HangedManServants.Mode.ATTACK);
        };
        HangedManSouls.Hooks.dismiss = (player, servant) -> {
            UUID soul = HangedManServants.soulOf(servant);
            if (soul == null || !HangedManServants.recall(player, soul)) servant.discard();
        };
        HangedManSouls.Hooks.guard = (player, soul) -> HangedManServants.setMode(player, soul.id(),
                soul.guard() ? HangedManServants.Mode.GUARD : HangedManServants.Mode.ATTACK);
        HangedManServants.ON_LOST = (player, soul) -> HangedManSouls.lose(player, soul, false);
        HangedManServants.ON_BACK = HangedManSouls::back;
        HangedManServants.HAS_GLOVE = player -> player instanceof ServerPlayer sp && HangedMan.carries(sp);
        HangedManServants.MAX_OUT = HangedManSouls.MAX_OUT;
        // (end of part 3: servants)

        // ---- part 3: soul screen and R (pressR, openScreen)
        // (end of part 3: screen)

        // ---- part 4: powers (isActive, castActive; the slotted souls come from HangedManSouls.slotted by default)
        HangedManPowers.hookIntoCore();
        // (end of part 4)
    }

    /** True once the parts are joined. For tests. */
    public static boolean connected() {
        return connected;
    }
}

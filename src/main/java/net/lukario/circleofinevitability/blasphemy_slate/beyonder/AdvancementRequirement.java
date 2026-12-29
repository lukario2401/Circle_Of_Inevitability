package net.lukario.circleofinevitability.blasphemy_slate.beyonder;

import net.lukario.circleofinevitability.advancing.AdvancementRitual;
import net.lukario.circleofinevitability.advancing.RitualCondition;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * What must be true when a player drinks the potion of the next Sequence (docs/ADVANCING.md). {@link #ALL} holds every
 * requirement; potions, rituals and acting themselves are data files. A new kind of requirement is one entry in ALL.
 */
public interface AdvancementRequirement {

    /** One line of the list the player sees, and whether it is done. */
    record Check(boolean met, Component text) {}

    /** What this asks of a player who wants to go down to 'target'. Empty when it asks nothing. */
    List<Check> checks(ServerPlayer player, int target);

    /** Takes what it costs. Called once, after every requirement was met. */
    default void spend(ServerPlayer player, int target) {}

    /** Digestion of the current Sequence is at 100 percent. */
    AdvancementRequirement DIGESTED = (player, target) -> List.of(new Check(SoulCore.getDigestion(player) >= 100f,
            Component.translatable("message.circle_of_inevitability.advancing.digested", Digestion.percent(player))));

    /** The potion is drunk at a Ritual Table, under every condition of its ritual (advancing/AdvancementRitual). */
    AdvancementRequirement RITUAL = new AdvancementRequirement() {
        @Override
        public List<Check> checks(ServerPlayer player, int target) {
            List<RitualCondition> conditions = conditions(player, target);
            if (conditions.isEmpty()) return List.of();
            BlockPos table = AdvancementRitual.table(player);
            List<Check> checks = new ArrayList<>();
            checks.add(new Check(table != null, Component.translatable("message.circle_of_inevitability.advancing.table", AdvancementRitual.REACH)));
            for (RitualCondition condition : conditions) checks.add(new Check(condition.isMet(player, table), condition.text()));
            return checks;
        }

        @Override
        public void spend(ServerPlayer player, int target) {
            conditions(player, target).forEach(condition -> condition.spend(player));
        }

        private List<RitualCondition> conditions(ServerPlayer player, int target) {
            AdvancementRitual ritual = AdvancementRitual.find(player.level(), SoulCore.getPathway(player), target);
            return ritual == null ? List.of() : ritual.conditions();
        }
    };

    /** Everything that is checked, in the order the player reads it. */
    List<AdvancementRequirement> ALL = List.of(DIGESTED, RITUAL);
}

package net.lukario.circleofinevitability.combat;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * Nemesis: the kind of creature that has killed a player most often in this world. The game keeps count of it by itself (its statistics), so it holds for
 * old worlds too. For a fear that takes a shape, a ritual that asks them to face it, a trophy, a taunt.
 *
 *   EntityType&lt;?> kind = Nemesis.of(player);          // null: nothing has ever killed them
 *   int deaths = Nemesis.deaths(player, kind);        // how often it did
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
public final class Nemesis {

    private Nemesis() {}

    public static @Nullable EntityType<?> of(ServerPlayer player) {
        EntityType<?> worst = null;
        int most = 0;
        for (EntityType<?> kind : BuiltInRegistries.ENTITY_TYPE) {
            int deaths = deaths(player, kind);
            if (deaths <= most) continue;
            worst = kind;
            most = deaths;
        }
        return worst;
    }

    public static int deaths(ServerPlayer player, EntityType<?> kind) { return player.getStats().getValue(Stats.ENTITY_KILLED_BY, kind); }
}

package net.lukario.circleofinevitability.item.spirit_forge;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Beyonder mobs killed by a player rarely drop a spirit shard of their Sequence, beside their characteristic. How
 * rarely: SpiritMaterials.ROWS. Nothing falls from summons, projections or a mob whose characteristic was taken.
 */
public final class SpiritShardDrops {

    private SpiritShardDrops() {}

    /** Whether a kill at this Sequence gives a shard. */
    @FunctionalInterface
    interface Roll {
        boolean hits(int sequence, RandomSource random);
    }

    /** What decides it: roll, unless a game test puts its own here (and roll back, within the same tick). */
    static Roll decides = SpiritShardDrops::roll;

    /** Once, from the mod's common setup. */
    public static void init() {
        BeyonderMobs.addDrop(SpiritShardDrops::drop);
    }

    /** One roll at the chance of that Sequence. */
    static boolean roll(int sequence, RandomSource random) {
        return random.nextDouble() < SpiritMaterials.dropChance(sequence);
    }

    private static void drop(ServerLevel sl, String pathway, int sequence, Vec3 at, Entity killer, LivingEntity body) {
        if (!(killer instanceof Player) && !(body.getKillCredit() instanceof Player)) return;
        // (a summon's strings are off by the time it is dead, and a released soul does drop its characteristic)
        if (Marionette.isSummoned(body) || Marionette.diedSummoned(body)) return;
        if (!decides.hits(sequence, sl.getRandom())) return;
        ItemEntity item = new ItemEntity(sl, at.x, at.y, at.z, SpiritMaterials.shard(sequence));
        item.setPickUpDelay(10);
        sl.addFreshEntity(item);
    }
}

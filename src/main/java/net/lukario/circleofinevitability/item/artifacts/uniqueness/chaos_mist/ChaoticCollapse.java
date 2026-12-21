package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.status.Disordered;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Chaotic Collapse (round 2 part B, the Chaos aspect). Order held a creature together; chaos takes it apart. When a foe
 * dies (killed by anyone) while it is in a holder's Disorder or guilty toward a holder, and that holder is within
 * COLLAPSE_RANGE (16 blocks), it bursts into chaos mist: each other enemy of the holder within COLLAPSE_RADIUS (5
 * blocks) of it rolls COLLAPSE_CHANCE (50%) x the Sequence gap's scale x power and falls into a Disorder (any kind) for
 * COLLAPSE_SECONDS (3 s before the gap's scale), at most COLLAPSE_MAX (4). It chains: one of those dying in turn bursts
 * again. Pays GRAY_PER_COLLAPSE for a burst that disordered anyone.
 *
 *   ChaoticCollapse.holderFor(dead)              // the holder its death would burst for (null: none)
 *   ChaoticCollapse.burst(player, dead, at)      // the burst itself; returns how many fell into Disorder
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class ChaoticCollapse implements UniquenessBoon {

    public static final ChaoticCollapse BOON = new ChaoticCollapse();

    private ChaoticCollapse() {}

    @Override
    public Component describe() {
        return Component.literal("Chaotic Collapse: a foe that dies in Disorder or guilty toward you bursts into chaos mist; enemies within "
                + (int) ChaosMistTuning.COLLAPSE_RADIUS + " blocks may fall into Disorder, and it can chain.");
    }

    /** The holder a death of 'dead' bursts for: its Disorder's sower, else the one it is most guilty toward, in range. */
    public static @Nullable ServerPlayer holderFor(LivingEntity dead) {
        if (!(dead.level() instanceof ServerLevel sl)) return null;
        double r2 = ChaosMistTuning.COLLAPSE_RANGE * ChaosMistTuning.COLLAPSE_RANGE;
        List<UUID> ids = new ArrayList<>();
        UUID sower = Disordered.sower(dead);
        if (sower != null) ids.add(sower);
        List<UUID> accusers = new ArrayList<>(Guilt.accusers(dead));
        accusers.sort(Comparator.comparingInt(id -> -Guilt.stacks(dead, id)));
        ids.addAll(accusers);
        for (UUID id : ids) {
            ServerPlayer p = sl.getServer().getPlayerList().getPlayer(id);
            if (p != null && p.level() == sl && p != dead && p.isAlive() && p.distanceToSqr(dead) <= r2 && MistOdds.holds(p)) return p;
        }
        return null;
    }

    /** The burst round 'at'. Returns how many fell into Disorder. */
    public static int burst(ServerPlayer player, LivingEntity dead, Vec3 at) {
        if (!(player.level() instanceof ServerLevel sl)) return 0;
        double r = ChaosMistTuning.COLLAPSE_RADIUS;
        List<LivingEntity> near = new ArrayList<>(ChaosMistKeys.enemies(player, ChaosMistTuning.COLLAPSE_RANGE + r));
        near.removeIf(e -> e == dead || !e.isAlive() || e.distanceToSqr(at) > r * r);
        near.sort(Comparator.comparingDouble(e -> e.distanceToSqr(at)));
        ChaosAspectFx.collapse(sl, at, r);
        DisorderAura.Kind[] kinds = DisorderAura.Kind.values();
        int sown = 0;
        for (LivingEntity e : near) {
            if (sown >= Math.max(0, ChaosMistTuning.COLLAPSE_MAX)) break;
            if (Disordered.isDisordered(e)) continue;
            if (!MistOdds.roll(MistOdds.chance(ChaosMistTuning.COLLAPSE_CHANCE, player, e))) continue;
            DisorderAura.Kind kind = kinds[ThreadLocalRandom.current().nextInt(kinds.length)];
            if (DisorderAura.sow(player, e, kind, ChaosMistTuning.COLLAPSE_SECONDS)) sown++;
        }
        if (sown > 0) MistOdds.gray(player, ChaosMistTuning.GRAY_PER_COLLAPSE);
        return sown;
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onChaosMistCollapse(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide() || dead instanceof ServerPlayer) return;
        if (!Disordered.isDisordered(dead) && !Guilt.isGuilty(dead)) return;
        ServerPlayer player = holderFor(dead);
        if (player != null) burst(player, dead, dead.position().add(0, dead.getBbHeight() * .5, 0));
    }
}

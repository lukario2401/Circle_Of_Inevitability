package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Burial;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.MisfortuneFx.Catastrophe;

/**
 * Catastrophe: all the Misfortune of all your enemies is taken from them, added up, and comes back as one thing. How much is enough for which stands in
 * MisfortuneFx.Catastrophe; one more is one name there and one line in the static block here.
 */
final class AddedUp {

    static final double WIDE = 128, FLOOD_FAR = 96, FLOOD_WIDE = 96, FLOOD_HIGH = 10, MOON = 24, MOON_FAR = 48, LOOKS = 128;
    static final int BOLTS = 5, BOLT_EVERY = 40, BURIED = 80, MOON_STAYS = 600;
    static final float BOLT = 25, QUAKE = 80, FLOOD = 120, FALLS = 250, FALLS_FAR = 120;

    @FunctionalInterface
    interface Comes {
        /** 'from' are the ones it was taken from. */
        void comes(LivingEntity you, ServerLevel sl, List<LivingEntity> from);
    }

    static final Map<Catastrophe, Comes> ALL = new EnumMap<>(Catastrophe.class);

    static {
        ALL.put(Catastrophe.THE_STORM, AddedUp::storm);
        ALL.put(Catastrophe.THE_QUAKE, AddedUp::quake);
        ALL.put(Catastrophe.THE_FLOOD, AddedUp::flood);
        ALL.put(Catastrophe.THE_FALLING_MOON, AddedUp::moon);
    }

    private AddedUp() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        Catastrophe comes = adds(player, sl, WIDE);
        if (comes == null) return DarknessPathway.refuse(player, "Nobody here has any Misfortune.");
        player.sendOverlayMessage(net.minecraft.network.chat.Component.literal(comes.title));
        return AbilityWheel.Result.DONE;
    }

    /** What it adds up to within 'radius': it comes a moment later. Null: there is none. */
    static @org.jetbrains.annotations.Nullable Catastrophe adds(LivingEntity you, ServerLevel sl, double radius) {
        List<LivingEntity> from = new ArrayList<>();
        double sum = 0;
        for (LivingEntity one : Spells.enemiesAround(you, sl, you.position(), radius)) {
            double had = Misfortune.takeAll(one);
            if (had <= 0) continue;
            sum += had;
            from.add(one);
            Curse.ends(one);
        }
        if (from.isEmpty()) return null;
        Catastrophe comes = sum < 1 ? Catastrophe.THE_STORM : Catastrophe.of(sum);
        MisfortuneFx.addsUp(Eyes.all(sl), you, from);
        Later.run(sl, MisfortuneFx.ADDED_UP, () -> { if (you.isAlive() && you.level() == sl) ALL.get(comes).comes(you, sl, from); });
        return comes;
    }

    private static boolean isThere(LivingEntity one, ServerLevel sl) { return one.isAlive() && one.level() == sl; }

    private static void storm(LivingEntity you, ServerLevel sl, List<LivingEntity> from) {
        MisfortuneFx.stormCloud(Eyes.all(sl), you.position(), 24, BOLTS * BOLT_EVERY, DarknessPathway.tag("catastrophe", you));
        Later.times(sl, 0, BOLT_EVERY, BOLTS, i -> {
            for (LivingEntity one : from) if (isThere(one, sl)) {
                MisfortuneFx.bolt(Eyes.all(sl), one.position());
                DarknessPathway.strikeFlat(you, one, BOLT, DarknessPathway.How.PLAIN);
            }
        });
    }

    private static void quake(LivingEntity you, ServerLevel sl, List<LivingEntity> from) {
        for (LivingEntity one : from) {
            if (!isThere(one, sl)) continue;
            int ticks = DarknessPathway.great(one) ? BURIED / 2 : BURIED;
            MisfortuneFx.maw(Eyes.all(sl), one, ticks, DarknessPathway.tag("maw", one));
            Later.run(sl, MisfortuneFx.MAW_SHUTS, () -> {
                if (!isThere(one, sl)) return;
                DarknessPathway.strikeFlat(you, one, QUAKE, DarknessPathway.How.PLAIN);
                if (one.isAlive()) Burial.buryTo(one, 3, ticks, one.getEyeHeight() * .85, RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.TELEPORT);
            });
        }
    }

    /** From behind you, and over everybody in front. */
    private static void flood(LivingEntity you, ServerLevel sl, List<LivingEntity> victims) {
        Vec3 way = Spells.flatLook(you), from = you.position().subtract(way.scale(FLOOD_FAR / 4)), right = new Vec3(-way.z, 0, way.x);
        MisfortuneFx.blackFlood(Eyes.all(sl), from, Spells.yawOf(way), FLOOD_WIDE, FLOOD_FAR);
        Set<UUID> met = new HashSet<>();
        Later.repeat(sl, 4, (int) Math.ceil(FLOOD_FAR / MisfortuneFx.FLOOD_SPEED) + 4, tick -> {
            if (!you.isAlive() || you.level() != sl) return false;
            double front = Math.min(FLOOD_FAR, MisfortuneFx.floodAt(tick));
            for (LivingEntity one : Spells.enemiesAround(you, sl, from.add(way.scale(front)), FLOOD_WIDE / 2 + 4)) {
                Vec3 to = one.position().subtract(from);
                if (to.dot(way) < 0 || to.dot(way) > front || Math.abs(to.dot(right)) > FLOOD_WIDE / 2 || to.y > FLOOD_HIGH || to.y < -FLOOD_HIGH || !met.add(one.getUUID())) continue;
                DarknessPathway.strikeFlat(you, one, FLOOD, DarknessPathway.How.PLAIN);
                if (!one.isAlive()) continue;
                Spells.push(one, one.position().subtract(way), .9, .35);
                Tide.raise(you, one, 6);
            }
            return true;
        });
    }

    private static void moon(LivingEntity you, ServerLevel sl, List<LivingEntity> from) {
        Vec3 looked = Spells.aimGround(you, sl, LOOKS), at = looked != null ? looked : you.position().add(Spells.flatLook(you).scale(MOON));
        MisfortuneFx.fallingMoon(Eyes.all(sl), at, you.position(), MOON);
        Later.run(sl, MisfortuneFx.MOON_STRIKES, () -> {
            if (!you.isAlive() || you.level() != sl) return;
            for (LivingEntity one : Spells.enemiesAround(you, sl, at, MOON_FAR)) {
                DarknessPathway.strikeFlat(you, one, one.position().distanceTo(at) <= MOON ? FALLS : FALLS_FAR, DarknessPathway.How.PLAIN);
                if (one.isAlive()) Spells.push(one, at, 1.2, .6);
            }
            List<BlockPos> crater = new ArrayList<>();
            BlockPos middle = BlockPos.containing(at);
            for (int x = -9; x <= 9; x++) for (int z = -9; z <= 9; z++) for (int y = -5; y <= 8; y++)
                if (x * x + z * z + (y < 0 ? y * y * 3 : 0) <= 81) crater.add(middle.offset(x, y, z));
            Broken.goes(you, sl, crater, at, MOON_STAYS);
        });
    }
}

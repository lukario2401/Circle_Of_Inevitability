package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Pockets: small places outside of the world that stay for good. A room behind a door, the inside of a bottle, a snow globe. They lie in a
 * world of their own (data/circle_of_inevitability/dimension/pockets.json: nothing but air under a sky of stars, bright enough for crops, no
 * creature spawns), EACH far from the next, and whatever is built or left in one is saved like any other block.
 *
 *   BlockPos middle = Pocket.of(server, "my_room/" + player.getUUID());    // always the same place for that name; made at the first call
 *   ServerLevel pockets = Pocket.level(server);
 *   Pocket.known(server, name)     // the same, or null when nobody has asked for it yet
 *   Pocket.at(level, spot)         // the name of the pocket that spot lies in, or null
 *   Pocket.is(level)
 *
 * It is empty: build its floor yourself, no farther than ROOM blocks from the middle. What to do with whoever falls out is yours as well.
 * A server that does not know that world (the game tests') uses the End, far out.
 * To put a piece of the world into one: combat/Transplant. The guide: docs/SPELL_KIT.md
 */
public final class Pocket {

    public static final ResourceKey<Level> WORLD = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "pockets"));
    /** From one middle to the next, how far from it anything may be built, and how high the middle is. */
    public static final int EACH = 512, ROOM = 128, HIGH = 80;
    private static final int ROW = 64, FAR_OUT = 1_000_000;

    private Pocket() {}

    public static ServerLevel level(MinecraftServer server) {
        ServerLevel own = server.getLevel(WORLD);
        if (own != null) return own;
        ServerLevel end = server.getLevel(Level.END);
        return end == null ? server.overworld() : end;
    }

    private static int offset(MinecraftServer server) { return server.getLevel(WORLD) == null ? FAR_OUT : 0; }

    public static boolean is(Level level) { return level instanceof ServerLevel sl && level(sl.getServer()) == sl && (sl.dimension() == WORLD || sl.getServer().getLevel(WORLD) == null); }

    public static BlockPos of(MinecraftServer server, String name) {
        Names names = Names.of(server);
        Integer index = names.all.get(name);
        if (index == null) {
            index = names.next++;
            names.all.put(name, index);
            names.setDirty();
        }
        return middle(server, index);
    }

    public static @Nullable BlockPos known(MinecraftServer server, String name) {
        Integer index = Names.of(server).all.get(name);
        return index == null ? null : middle(server, index);
    }

    private static BlockPos middle(MinecraftServer server, int index) { return new BlockPos(offset(server) + index % ROW * EACH, HIGH, index / ROW * EACH); }

    public static @Nullable String at(Level level, Vec3 spot) {
        if (!is(level)) return null;
        MinecraftServer server = level.getServer();
        int x = Math.floorDiv((int) Math.floor(spot.x) - offset(server) + EACH / 2, EACH), z = Math.floorDiv((int) Math.floor(spot.z) + EACH / 2, EACH);
        if (x < 0 || x >= ROW || z < 0) return null;
        for (Map.Entry<String, Integer> one : Names.of(server).all.entrySet()) if (one.getValue() == z * ROW + x) return one.getKey();
        return null;
    }

    private static final class Names extends SavedData {
        static final SavedDataType<Names> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "pockets"),
                Names::new, CompoundTag.CODEC.xmap(Names::read, Names::write), DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
        final Map<String, Integer> all = new LinkedHashMap<>();
        int next;

        static Names of(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(TYPE); }

        CompoundTag write() {
            CompoundTag names = new CompoundTag(), out = new CompoundTag();
            all.forEach(names::putInt);
            out.put("names", names);
            out.putInt("next", next);
            return out;
        }

        static Names read(CompoundTag from) {
            Names out = new Names();
            CompoundTag names = from.getCompoundOrEmpty("names");
            for (String name : names.keySet()) out.all.put(name, names.getIntOr(name, 0));
            out.next = Math.max(from.getIntOr("next", 0), out.all.values().stream().mapToInt(one -> one + 1).max().orElse(0));
            return out;
        }
    }
}

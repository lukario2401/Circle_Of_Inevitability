package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * KeptPlaces: a place as it is now, kept under a name with the world, with its blocks and the look of whoever stands in it. Later it can stand somewhere else for
 * a while (combat/BorrowedBlocks), also when the real place has changed or is gone. For a memory, a stage set, a room in a bottle:
 *
 *   KeptPlaces.keep(sl, player.position(), 16, "my_pathway/" + player.getUUID());      // the same name again: the new one replaces the old
 *   KeptPlaces.has(server, name)
 *   KeptPlaces.stands(caster, sl, here, name, 800);        // 40 seconds. How many blocks change; the creatures in it are only looks (combat/Guise)
 *   KeptPlaces.forget(server, name)
 *
 * What holds something (chests, signs) is not in it, nor bosses. As deep and as high as BorrowedBlocks goes. It ends by itself; before its time: BorrowedBlocks.giveBack(sl, here).
 */
public final class KeptPlaces {

    /** No place is kept larger than this, and no more creatures in it. */
    public static final int LARGEST = 24, PEOPLE = 12;

    private KeptPlaces() {}

    public static boolean has(MinecraftServer server, String name) { return Places.of(server).all.containsKey(name); }

    public static void forget(MinecraftServer server, String name) {
        Places places = Places.of(server);
        if (places.all.remove(name) != null) places.setDirty();
    }

    /** How many blocks are in it. */
    public static int keep(ServerLevel sl, Vec3 at, int radius, String name) {
        int far = Math.min(LARGEST, radius), wide = far * 2 + 1, deep = Math.min(far, BorrowedBlocks.DEEP), high = Math.min(far, BorrowedBlocks.HIGH), blocks = 0;
        BlockPos centre = BlockPos.containing(at.add(0, .1, 0));
        Map<BlockState, Integer> kinds = new LinkedHashMap<>();
        int[] all = new int[wide * wide * (deep + high + 1)];
        for (int y = -deep, i = 0; y <= high; y++) for (int z = -far; z <= far; z++) for (int x = -far; x <= far; x++, i++) {
            BlockPos pos = centre.offset(x, y, z);
            BlockState state = sl.isOutsideBuildHeight(pos) ? Blocks.AIR.defaultBlockState() : sl.getBlockState(pos);
            if (state.hasBlockEntity() || state.is(Blocks.NETHER_PORTAL)) state = Blocks.AIR.defaultBlockState();
            if (!state.isAir()) blocks++;
            all[i] = kinds.computeIfAbsent(state, one -> kinds.size());
        }
        ListTag palette = new ListTag(), people = new ListTag();
        for (BlockState state : kinds.keySet()) palette.add(NbtUtils.writeBlockState(state));
        for (Mob mob : sl.getEntitiesOfClass(Mob.class, new AABB(at, at).inflate(far), one -> one.isAlive() && one.position().distanceTo(at) <= far)) {
            Guise.Look look = people.size() >= PEOPLE ? null : Guise.Look.of(mob);
            if (look == null) continue;
            CompoundTag one = look.save();
            one.store("at", Vec3.CODEC, mob.position().subtract(at));
            one.putFloat("yaw", mob.getYRot());
            people.add(one);
        }
        CompoundTag place = new CompoundTag();
        place.putInt("far", far);
        place.putInt("deep", deep);
        place.putInt("high", high);
        place.put("palette", palette);
        place.putIntArray("blocks", all);
        place.put("people", people);
        Places places = Places.of(sl.getServer());
        places.all.put(name, place);
        places.setDirty();
        return blocks;
    }

    public static int stands(@Nullable LivingEntity cause, ServerLevel sl, Vec3 here, String name, int ticks) {
        CompoundTag place = Places.of(sl.getServer()).all.get(name);
        if (place == null) return 0;
        int far = place.getIntOr("far", 0), wide = far * 2 + 1, deep = place.getIntOr("deep", 0), high = place.getIntOr("high", 0);
        int[] all = place.getIntArray("blocks").orElse(new int[0]);
        List<BlockState> palette = new ArrayList<>();
        var blocks = sl.holderLookup(Registries.BLOCK);
        for (var kind : place.getListOrEmpty("palette")) palette.add(kind instanceof CompoundTag tag ? NbtUtils.readBlockState(blocks, tag) : Blocks.AIR.defaultBlockState());
        BlockPos centre = BlockPos.containing(here.add(0, .1, 0));
        for (var person : place.getListOrEmpty("people")) if (person instanceof CompoundTag one && Guise.Look.load(one) instanceof Guise.Look look)
            Guise.figure(sl, here.add(one.read("at", Vec3.CODEC).orElse(Vec3.ZERO)), one.getFloatOr("yaw", 0), look, ticks);
        return BorrowedBlocks.turn(cause, sl, here, far, ticks, (pos, was) -> {
            int x = pos.getX() - centre.getX() + far, y = pos.getY() - centre.getY() + deep, z = pos.getZ() - centre.getZ() + far, i = (y * wide + z) * wide + x;
            return x < 0 || z < 0 || y < 0 || x >= wide || z >= wide || y > deep + high || i >= all.length || all[i] >= palette.size() ? null : palette.get(all[i]);
        });
    }

    private static final class Places extends SavedData {
        static final SavedDataType<Places> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "kept_places"),
                Places::new, CompoundTag.CODEC.xmap(Places::read, Places::write), DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
        final Map<String, CompoundTag> all = new LinkedHashMap<>();

        static Places of(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(TYPE); }

        CompoundTag write() {
            CompoundTag out = new CompoundTag();
            all.forEach(out::put);
            return out;
        }

        static Places read(CompoundTag from) {
            Places out = new Places();
            for (String name : from.keySet()) out.all.put(name, from.getCompoundOrEmpty(name));
            return out;
        }
    }
}

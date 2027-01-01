package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * A good memory (Sequence 9): what lies in which chest, every sign you have read, every place you have been to. The guide shows it, in the section "A good memory".
 * From Sequence 6 on every face, from 3 on every creature you have met (Acquaintances). One more kind of thing to remember: a value in Kind, and GoodMemory.keeps(...).
 */
final class GoodMemory {

    enum Kind {
        CHESTS("Chests", 64, 9), SIGNS("Signs", 32, 9), PLACES("Places", 48, 9), FACES("Faces", 0, 6), CREATURES("Creatures", 0, 3);

        final String title;
        final int keeps, from;

        Kind(String title, int keeps, int from) {
            this.title = title;
            this.keeps = keeps;
            this.from = from;
        }
        String id() { return name().toLowerCase(java.util.Locale.ROOT); }
    }

    static final int SHOWS = 24, LONGEST = 160;
    static final double READS = 8;
    private static final String MEMORY = "fool_memory";
    private static final Map<UUID, BlockPos> OPENED = new HashMap<>();

    private GoodMemory() {}

    static void init() { AbilityGuide.addNotes(FoolPathway.PATHWAY, GoodMemory::notes); }

    // ---------- what is kept ----------

    /** The newest first; the same place only once. */
    static void keeps(Player you, Kind kind, String key, String text) {
        CompoundTag memory = Kept.of(you).getCompoundOrEmpty(MEMORY);
        ListTag all = new ListTag();
        CompoundTag fresh = new CompoundTag();
        fresh.putString("key", key);
        fresh.putString("text", text.length() > LONGEST ? text.substring(0, LONGEST) + "..." : text);
        all.add(fresh);
        for (Tag one : memory.getListOrEmpty(kind.id())) if (one instanceof CompoundTag tag && !tag.getStringOr("key", "").equals(key) && all.size() < kind.keeps) all.add(tag.copy());
        memory.put(kind.id(), all);
        Kept.of(you).put(MEMORY, memory);
    }

    static boolean knows(Player you, Kind kind, String key) {
        for (Tag one : Kept.of(you).getCompoundOrEmpty(MEMORY).getListOrEmpty(kind.id())) if (one instanceof CompoundTag tag && tag.getStringOr("key", "").equals(key)) return true;
        return false;
    }

    static List<String> all(ServerPlayer you, Kind kind) {
        List<String> all = new ArrayList<>();
        switch (kind) {
            case FACES -> Acquaintances.of(you, CallItUp.What.FRIEND).forEach(one -> all.add(one.name()));
            case CREATURES -> {
                Acquaintances.of(you, CallItUp.What.CREATURE).forEach(one -> all.add(one.name()));
                Acquaintances.of(you, CallItUp.What.STRONGER).forEach(one -> all.add(one.name()));
            }
            default -> { }
        }
        if (kind == Kind.FACES) TakeAFace.faces(you).stream().map(look -> look.name()).forEach(name -> { if (!all.contains(name)) all.add(name); });
        for (Tag one : Kept.of(you).getCompoundOrEmpty(MEMORY).getListOrEmpty(kind.id())) if (one instanceof CompoundTag tag) all.add(tag.getStringOr("text", ""));
        return all;
    }

    private static String where(ServerLevel sl, BlockPos pos) {
        String world = sl.dimension().identifier().getPath();
        return pos.getX() + " " + pos.getY() + " " + pos.getZ() + (world.equals("overworld") ? "" : " in " + world.replace('_', ' '));
    }

    private static String key(ServerLevel sl, BlockPos pos) { return sl.dimension().identifier() + "/" + pos.toShortString(); }

    private static String plain(String id) { return id.substring(id.indexOf(':') + 1).replace('_', ' ').replace('/', ' '); }

    // ---------- learning it ----------

    /** You put your hand on something that holds things. */
    static void touches(ServerPlayer you, BlockPos pos) {
        if (!FoolPathway.isFool(you, 9)) return;
        if (HopperBlockEntity.getContainerAt(you.level(), pos) != null) OPENED.put(you.getUUID(), pos.immutable());
        else OPENED.remove(you.getUUID());
    }

    /** You close it again: that is what you remember. */
    static void closes(ServerPlayer you) {
        BlockPos pos = OPENED.remove(you.getUUID());
        if (pos == null || !(you.level() instanceof ServerLevel sl) || !pos.closerToCenterThan(you.position(), 12)) return;
        if (HopperBlockEntity.getContainerAt(sl, pos) instanceof Container chest) remembers(you, sl, pos, chest);
    }

    static void remembers(ServerPlayer you, ServerLevel sl, BlockPos pos, Container chest) {
        Map<String, Integer> what = new LinkedHashMap<>();
        for (int i = 0; i < chest.getContainerSize(); i++) {
            ItemStack stack = chest.getItem(i);
            if (!stack.isEmpty()) what.merge(stack.getHoverName().getString(), stack.getCount(), Integer::sum);
        }
        keeps(you, Kind.CHESTS, key(sl, pos), where(sl, pos) + ": " + (what.isEmpty() ? "nothing" : what.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).map(one -> one.getValue() + " " + one.getKey()).collect(Collectors.joining(", "))));
    }

    static void tick(ServerPlayer you, ServerLevel sl) {
        if (you.tickCount % 20 == 10 && you.pick(READS, 1, false) instanceof BlockHitResult hit && hit.getType() != HitResult.Type.MISS && sl.getBlockEntity(hit.getBlockPos()) instanceof SignBlockEntity sign) reads(you, sl, hit.getBlockPos(), sign);
        if (you.tickCount % 100 != 30) return;
        BlockPos pos = you.blockPosition();
        sl.getBiome(pos).unwrapKey().ifPresent(biome -> place(you, sl, pos, biome.identifier().toString()));
        var registry = sl.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        for (var one : sl.structureManager().getAllStructuresAt(pos).keySet()) if (registry.getKey(one) != null && sl.structureManager().getStructureWithPieceAt(pos, one).isValid()) place(you, sl, pos, registry.getKey(one).toString());
    }

    private static void place(ServerPlayer you, ServerLevel sl, BlockPos pos, String id) { if (!knows(you, Kind.PLACES, id)) keeps(you, Kind.PLACES, id, plain(id) + ": " + where(sl, pos)); }

    static void reads(ServerPlayer you, ServerLevel sl, BlockPos pos, SignBlockEntity sign) {
        String text = Arrays.stream(sign.getText(sign.isFacingFrontText(you)).getMessages(false)).map(Component::getString).filter(line -> !line.isBlank()).collect(Collectors.joining(" / "));
        String key = key(sl, pos);
        if (!text.isEmpty() && !all(you, Kind.SIGNS).contains(where(sl, pos) + ": " + text)) keeps(you, Kind.SIGNS, key, where(sl, pos) + ": " + text);
    }

    // ---------- the guide ----------

    static AbilityGuide.Notes notes(ServerPlayer you) {
        AbilityGuide.Notes notes = new AbilityGuide.Notes();
        if (!FoolPathway.isFool(you, 9)) return notes;
        for (Kind kind : Kind.values()) {
            if (FoolPathway.sequenceOf(you) > kind.from) continue;
            List<String> all = all(you, kind);
            if (all.isEmpty()) notes.missing(kind.title, "Nothing yet.");
            else notes.card(kind.title, String.join("\n", all.subList(0, Math.min(SHOWS, all.size()))) + (all.size() > SHOWS ? "\nand " + (all.size() - SHOWS) + " more" : ""));
        }
        return notes;
    }

    static void forget(UUID who) { OPENED.remove(who); }

    static void stops() { OPENED.clear(); }
}

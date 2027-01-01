package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.Guise;
import net.lukario.circleofinevitability.combat.Likeness;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Parasite;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiFunction;

/**
 * Who is behind the door (Sequence 8) and You know everybody (Sequence 6). What no disguise can hide from a Fool is a list: TRUTHS. One more: a line there,
 * with the Sequence it starts at and what it says about them (null: nothing).
 */
final class Seeing {

    static final double STANDS = 3, WIDE = 2.5, KNOWS = 32;
    static final int SHOWN = 15, CELLS = 20000, CELL = 2;

    record Truth(int from, BiFunction<ServerPlayer, LivingEntity, @Nullable String> says) {}
    static final List<Truth> TRUTHS = new ArrayList<>(List.of(
            new Truth(6, (you, one) -> one instanceof Mob mob && Likeness.faceOf(mob) != null || Guise.of(one) != null ? "That is " + name(one) : null),
            new Truth(5, (you, one) -> one instanceof Mob mob && Puppets.is(mob) ? "A puppet" + (Puppets.master(mob) instanceof LivingEntity master ? master == you ? " of yours" : " of " + name(master) : "") : null),
            new Truth(5, (you, one) -> one instanceof Mob mob && Marionette.isMarionette(mob) ? "A puppet: somebody holds its threads" : null),
            new Truth(5, (you, one) -> Parasite.parasiteIn(one) instanceof ServerPlayer in && in != you ? "Somebody else sits in it: " + name(in) : null),
            new Truth(2, (you, one) -> Lies.is(one) instanceof Lies.Lie lie && lie.you != you ? "That is not real" : null),
            new Truth(2, (you, one) -> CallItUp.is(one) && !CallItUp.isOf(one, you) ? "It is long gone: somebody has called it up" : null)));

    /** Who was last in a small piece of the world, and when. */
    record Last(UUID who, String name, long when) {}
    private static final Map<GlobalPos, Last> LAST = new LinkedHashMap<>(256, .75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<GlobalPos, Last> eldest) { return size() > CELLS; }
    };
    private static final Map<UUID, String> SAID = new HashMap<>();

    private Seeing() {}

    /** The name they were born with, whatever they wear. */
    private static String name(LivingEntity one) { return one instanceof ServerPlayer player ? player.getGameProfile().name() : one.hasCustomName() ? one.getCustomName().getString() : one.getType().getDescription().getString(); }

    // ---------- behind the door ----------

    static double deep(int sequence) { return sequence > 8 ? 0 : sequence > 5 ? 4 : 16; }

    private static GlobalPos cell(ServerLevel sl, BlockPos pos) { return GlobalPos.of(sl.dimension(), new BlockPos(pos.getX() >> CELL, pos.getY() >> CELL, pos.getZ() >> CELL)); }

    /** Somebody is here: a player, a villager, anybody with a name. Asked every two seconds at most. */
    static void wasHere(LivingEntity one, ServerLevel sl) { if (one instanceof ServerPlayer player ? !player.isSpectator() : one instanceof AbstractVillager || one.hasCustomName()) LAST.put(cell(sl, one.blockPosition()), new Last(one.getUUID(), name(one), sl.getGameTime())); }

    /** Everybody who stands behind what you look at. */
    static List<LivingEntity> behind(ServerPlayer you, ServerLevel sl) {
        double deep = deep(FoolPathway.sequenceOf(you));
        if (deep <= 0 || !(you.pick(STANDS, 1, false) instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) return List.of();
        Vec3 from = hit.getLocation(), way = you.getLookAngle();
        List<LivingEntity> all = new ArrayList<>();
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, new AABB(from, from.add(way.scale(deep))).inflate(WIDE), one -> one != you && one.isAlive() && !one.isSpectator())) {
            Vec3 to = one.getBoundingBox().getCenter().subtract(from);
            double along = to.dot(way);
            if (along > 0 && along <= deep && to.subtract(way.scale(along)).length() <= WIDE && !you.hasLineOfSight(one)) all.add(one);
        }
        return all;
    }

    /** Who was last behind it, when nobody is there any more. */
    static @Nullable Last last(ServerPlayer you, ServerLevel sl) {
        if (!(you.pick(STANDS, 1, false) instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) return null;
        Last newest = null;
        for (double far = 1; far <= deep(FoolPathway.sequenceOf(you)); far += 2) {
            BlockPos at = BlockPos.containing(hit.getLocation().add(you.getLookAngle().scale(far)));
            for (int side = 0; side < 7; side++) {
                BlockPos near = side == 0 ? at : at.relative(net.minecraft.core.Direction.values()[side - 1], 1 << CELL);
                if (LAST.get(cell(sl, near)) instanceof Last one && !one.who.equals(you.getUUID()) && (newest == null || one.when > newest.when)) newest = one;
            }
        }
        return newest;
    }

    // ---------- you know everybody ----------

    /** What a Fool knows about somebody at a glance, or null. */
    static @Nullable String truth(ServerPlayer you, @Nullable LivingEntity one) {
        if (one == null) return null;
        int sequence = FoolPathway.sequenceOf(you);
        for (Truth truth : TRUTHS) if (sequence <= truth.from && truth.says.apply(you, one) instanceof String says) return says;
        return null;
    }

    private static @Nullable LivingEntity looked(ServerPlayer you) {
        Entity one = FoolPathway.aimedThing(you, KNOWS);
        LivingEntity body = Guise.bodyOf(one);
        if (body == null) body = Likeness.bodyOf(one);
        return body != null ? body : one instanceof LivingEntity living ? living : null;
    }

    static void tick(ServerPlayer you, ServerLevel sl, int sequence) {
        if (you.tickCount % 10 != 5 || sequence > 8) return;
        List<LivingEntity> behind = behind(you, sl);
        for (LivingEntity one : behind) EntitySight.show(you, one, SHOWN);
        String says = null;
        if (sequence <= 6) {
            LivingEntity one = looked(you);
            says = truth(you, one);
            if (says != null && one != you) you.sendOverlayMessage(Component.literal(says).withStyle(ChatFormatting.YELLOW));
        }
        if (says == null && sequence <= 3 && behind.isEmpty() && you.getKnownMovement().horizontalDistanceSqr() < .001 && last(you, sl) instanceof Last last) {
            long ago = (sl.getGameTime() - last.when) / 20;
            says = last.name + " was the last one there, " + (ago < 60 ? ago + " seconds ago" : ago < 3600 ? ago / 60 + " minutes ago" : ago / 3600 + " hours ago");
            if (!last.name.equals(SAID.put(you.getUUID(), last.name)) || you.tickCount % 100 == 5) you.sendOverlayMessage(Component.literal(says));
        } else if (says == null) SAID.remove(you.getUUID());
    }

    static void forget(UUID who) { SAID.remove(who); }

    static void stops() {
        LAST.clear();
        SAID.clear();
    }
}

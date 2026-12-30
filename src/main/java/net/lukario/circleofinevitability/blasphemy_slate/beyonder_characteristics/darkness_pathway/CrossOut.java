package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.EatenBlocks;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Stroke;
import net.lukario.circleofinevitability.combat.Works;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Cross Out: for one second a pencil follows your eyes, and everything the line has crossed is crossed out (combat/Stroke). What they wear does not help and
 * does not protect afterwards either, blocks on the line are gone for a while, and from Sequence 1 on wards on it are gone and cannot be put up again.
 */
final class CrossOut {

    static final double REACH = 24;
    static final int DRAWS = 20, BARE = 100, GONE = 100, SHUT = 600, TWICE = 60, BLOCKS = 48;
    private static final Identifier BARED = Physique.id("darkness_crossed_out");
    private static final List<Holder<Attribute>> PROTECTS = List.of(Attributes.ARMOR, Attributes.ARMOR_TOUGHNESS);

    private record Bared(LivingEntity who, long until) {}
    private static final Map<UUID, Bared> BARES = new HashMap<>();
    private record First(Set<UUID> crossed, long until) {}
    private static final Map<UUID, First> FIRSTS = new HashMap<>();
    private record Shut(ServerLevel level, LivingEntity owner, String kind, String name, long until) {}
    private static final List<Shut> SHUTS = new ArrayList<>();

    private CrossOut() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        draws(player, sl);
        return AbilityWheel.Result.DONE;
    }

    static void draws(LivingEntity you, ServerLevel sl) {
        String tag = DarknessPathway.tag("pencil", you);
        Stroke.draws(you, sl, DRAWS, REACH).each((last, now) -> ConcealmentFx.draws(Eyes.all(sl), last, now, tag)).done(line -> crosses(you, sl, line));
    }

    static void crosses(LivingEntity you, ServerLevel sl, Stroke.Line line) {
        int sequence = DarknessPathway.sequenceOf(you);
        Eyes eyes = Eyes.all(sl);
        if (sequence <= 1) wards(you, sl, line);
        First first = sequence == 0 ? FIRSTS.remove(you.getUUID()) : null;
        if (first != null && first.until < sl.getGameTime()) first = null;
        Set<UUID> crossed = new HashSet<>();
        for (LivingEntity one : Spells.enemiesAround(you, sl, you.position(), REACH)) {
            if (!line.crosses(one) || !you.hasLineOfSight(one)) continue;
            crossed.add(one.getUUID());
            boolean twice = first != null && first.crossed.contains(one.getUUID());
            if (twice) ConcealmentFx.crossedTwice(eyes, one, you);
            else ConcealmentFx.crossedOut(eyes, one, you);
            int pieces = 0;
            for (int i = 0; i < 4; i++) if (line.crossesPart(one, i / 4.0, (i + 1) / 4.0)) pieces++;
            bares(one, Math.max(1, pieces) / 4f, BARE);
            DarknessPathway.strike(you, one, DarknessGrowth.CROSS.floatAt(sequence) * (twice ? 3 : 1), DarknessPathway.How.TRUE);
        }
        if (sequence == 0 && first == null) FIRSTS.put(you.getUUID(), new First(crossed, sl.getGameTime() + TWICE));
        if (!Config.darknessErasesBlocks) return;
        int left = BLOCKS;
        for (BlockPos pos : line.blocks()) {
            if (left <= 0) break;
            if (!EatenBlocks.eat(you, sl, pos, GONE)) continue;
            if (left-- % 6 == 0) ConcealmentFx.crossedOut(eyes, Vec3.atCenterOf(pos), you.getYRot() + 180, 1);
        }
    }

    /** Wards, barriers and domes on the line. Whoever puts one of them up again within half a minute finds that it is not there. */
    private static void wards(LivingEntity you, ServerLevel sl, Stroke.Line line) {
        for (Works.Work work : Works.near(sl, you.position(), REACH, owner -> Spells.isEnemy(you, owner))) {
            double radius = Math.max(.5, work.radius());
            if (!line.crosses(new AABB(work.center(), work.center()).inflate(radius, Math.max(2, radius), radius))) continue;
            ConcealmentFx.crossedOut(Eyes.all(sl), work.center().add(0, 1.5, 0), you.getYRot() + 180, 3);
            SHUTS.add(new Shut(sl, work.owner(), work.kind(), work.name(), sl.getGameTime() + SHUT));
            work.endWork();
        }
    }

    /** What they wear does not protect them: this share of it, for so long. */
    static void bares(LivingEntity one, float share, int ticks) {
        for (Holder<Attribute> attribute : PROTECTS) Physique.keep(one, attribute, BARED, -Math.min(1, share), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, true);
        BARES.put(one.getUUID(), new Bared(one, one.level().getGameTime() + ticks));
    }

    static void tick() {
        if (!BARES.isEmpty()) BARES.values().removeIf(one -> {
            if (one.who.isAlive() && one.until > one.who.level().getGameTime()) return false;
            covers(one.who);
            return true;
        });
        if (SHUTS.isEmpty()) return;
        SHUTS.removeIf(one -> one.until <= one.level.getGameTime() || one.owner.isRemoved());
        for (Shut one : List.copyOf(SHUTS)) for (Works.Work work : Works.all(one.level, owner -> owner == one.owner)) if (work.kind().equals(one.kind) && work.name().equals(one.name)) work.endWork();
    }

    private static void covers(LivingEntity one) { for (Holder<Attribute> attribute : PROTECTS) Physique.remove(one, attribute, BARED); }

    static void forget(LivingEntity who) {
        if (BARES.remove(who.getUUID()) != null) covers(who);
        FIRSTS.remove(who.getUUID());
    }

    static void stops() {
        BARES.clear();
        FIRSTS.clear();
        SHUTS.clear();
    }
}

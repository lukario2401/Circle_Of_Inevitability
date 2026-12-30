package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.combat.EatenBlocks;
import net.lukario.circleofinevitability.combat.HiddenBlocks;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Deafened;
import net.lukario.circleofinevitability.status.EffectBan;
import net.lukario.circleofinevitability.status.Forgotten;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.ConcealmentFx.Part;

/**
 * Erase a Part: only what you are aiming at is rubbed out. A head, arms, legs or a body; a shot in the air; the ground; a chest, a door or a wall. At
 * Sequence 0 an effect as well. One more part of a body: a constant in ConcealmentFx.Part and one line in 'gone'. One more effect: one line in EFFECTS.
 */
final class ErasePart {

    static final double REACH = 24, NOBODY = 24;
    static final int GONE = 160, WAITS = 200, WIDE = 8, WIDE_ZERO = 32, DEEP = 12, BLOCKS = 32, BLOCKS_ONE = 128, HOUSE = 4096, BANNED = 1200;

    /** What can be crossed out by name. */
    static final Map<String, Holder<MobEffect>> EFFECTS = new LinkedHashMap<>();
    static {
        EFFECTS.put("Regeneration", MobEffects.REGENERATION);
        EFFECTS.put("Resistance", MobEffects.RESISTANCE);
        EFFECTS.put("Absorption", MobEffects.ABSORPTION);
        EFFECTS.put("Strength", MobEffects.STRENGTH);
        EFFECTS.put("Speed", MobEffects.SPEED);
        EFFECTS.put("Fire Resistance", MobEffects.FIRE_RESISTANCE);
        EFFECTS.put("Invisibility", MobEffects.INVISIBILITY);
        EFFECTS.put("Night Vision", MobEffects.NIGHT_VISION);
        EFFECTS.put("Poison", MobEffects.POISON);
        EFFECTS.put("Wither", MobEffects.WITHER);
        EFFECTS.put("Slowness", MobEffects.SLOWNESS);
        EFFECTS.put("Weakness", MobEffects.WEAKNESS);
    }

    /** The next shot at them never existed, until then. */
    private static final Map<UUID, Long> WAITING = new HashMap<>();

    private ErasePart() {}

    static void choose(ServerPlayer player) {
        if (DarknessPathway.sequenceOf(player) > 0) return;
        String chosen = Kept.chosen(player, "erase_a_part", "");
        List<String> names = List.copyOf(EFFECTS.keySet());
        AbilityList list = AbilityList.create("darkness_erase_a_part").title("What shall not exist?").hint("An effect is gone for a minute, within " + (int) NOBODY + " blocks of you")
                .row(DarknessPathway.icon("erase_a_part"), "What I look at", "").description("A part of a body, a shot, the ground, or a house.").marked(chosen.isEmpty());
        for (String name : names) list.row(DarknessPathway.icon("cross_out"), "The word \"" + name + "\"", "effect").description("Nobody near you has " + name + " for a minute, you neither.").marked(chosen.equals(name));
        list.onPick((you, picks) -> { if (!picks.isEmpty()) Kept.choose(you, "erase_a_part", picks.getFirst() <= 0 ? "" : names.get(Math.min(picks.getFirst(), names.size()) - 1)); }).open(player);
    }

    /** Looking at what you have hidden takes it back for nothing. */
    static boolean takesBack(ServerPlayer player) {
        return aims(player) instanceof BlockHitResult hit && Spells.aimEnemy(player, player.level(), REACH) == null && HiddenBlocks.isHidden(player.level(), hit.getBlockPos()) && HiddenBlocks.of(player).contains(hit.getBlockPos());
    }

    static void waits(ServerPlayer player, ServerLevel sl) {
        WAITING.put(player.getUUID(), sl.getGameTime() + WAITS);
        player.sendOverlayMessage(Component.literal("The next shot at you never existed."));
    }

    private static BlockHitResult aims(ServerPlayer player) { return player.pick(REACH, 1, false) instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK ? hit : null; }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = DarknessPathway.sequenceOf(player);
        Holder<MobEffect> effect = sequence == 0 ? EFFECTS.get(Kept.chosen(player, "erase_a_part", "")) : null;
        if (effect != null) {
            EffectBan.round(player, NOBODY, effect, BANNED);
            ConcealmentFx.crossedOut(Eyes.all(sl), player.getEyePosition().add(player.getLookAngle().scale(2)), player.getYRot() + 180, 1.5f);
            player.sendOverlayMessage(Component.literal(Kept.chosen(player, "erase_a_part", "") + " does not exist here any more."));
            return AbilityWheel.Result.DONE;
        }
        Projectile shot = shot(player, sl);
        if (shot != null) {
            never(sl, shot);
            return AbilityWheel.Result.DONE;
        }
        LivingEntity target = Spells.aimEnemy(player, sl, DarknessPathway.grownReach(player, 2, REACH));
        if (target != null) {
            List<Part> parts = parts(player, target, sequence);
            boolean any = false;
            for (Part part : parts) any |= gone(player, sl, target, part);
            return any ? AbilityWheel.Result.DONE : DarknessPathway.refuse(player, "That has only just come back.");
        }
        BlockHitResult hit = aims(player);
        if (hit == null) {
            waits(player, sl);
            return AbilityWheel.Result.DONE;
        }
        if (takesBack(player)) {
            HiddenBlocks.show(player);
            Eyes.all(sl).clear(player.position(), DarknessPathway.tag("hidden", player));
            return AbilityWheel.Result.FREE;
        }
        BlockState state = sl.getBlockState(hit.getBlockPos());
        boolean thing = state.hasBlockEntity() || state.is(BlockTags.DOORS) || state.is(BlockTags.TRAPDOORS) || state.is(BlockTags.FENCE_GATES);
        if (hit.getDirection() == Direction.UP && !thing) return hole(player, sl, hit.getBlockPos(), sequence);
        return hides(player, sl, hit.getBlockPos(), sequence);
    }

    // ---------- a body ----------

    /** What you aim at; from Sequence 1 on the part next to it as well. */
    private static List<Part> parts(ServerPlayer player, LivingEntity target, int sequence) {
        AABB box = target.getBoundingBox().inflate(.3);
        Vec3 eye = player.getEyePosition(), hit = box.clip(eye, eye.add(player.getLookAngle().scale(REACH * 2))).orElse(box.getCenter());
        double height = Math.clamp((hit.y - target.getY()) / target.getBbHeight(), 0, 1), aside = Math.abs(hit.subtract(target.position()).dot(Spells.rightOf(target))) / Math.max(.1, target.getBbWidth() / 2);
        Part first = Part.at(height, aside);
        if (sequence > 1) return List.of(first);
        return List.of(first, switch (first) {
            case HEAD, LEGS -> Part.ARMS;
            case ARMS, BODY -> Part.LEGS;
        });
    }

    static boolean gone(LivingEntity you, ServerLevel sl, LivingEntity target, Part part) {
        int ticks = DarknessPathway.holdFor(target, "erase_" + part.name(), DarknessPathway.grownTime(you, 2, DarknessPathway.great(target) ? GONE / 2 : GONE));
        if (ticks == 0) return false;
        ConcealmentFx.erasePart(Eyes.all(sl), target, part, ticks, DarknessPathway.tag("part_" + part.name(), target));
        Tide.touched(you, target);
        switch (part) {
            case HEAD -> {
                Blind.apply(target, ticks);
                Deafened.apply(target, ticks);
                if (target instanceof ServerPlayer player) DarknessHud.unseeing(player, ticks);
                if (target instanceof Mob mob) {
                    if (mob.getTarget() != null) LoseTrack.forget(mob, mob.getTarget());
                    mob.setTarget(null);
                    if (!DarknessPathway.great(mob)) Forgotten.apply(mob, you, ticks);
                }
            }
            case ARMS -> {
                target.stopUsingItem();
                Root.applyOwned(target, "darkness_arms", ticks, Set.of(RootRestriction.ATTACK, RootRestriction.USE_ITEMS));
            }
            case LEGS -> Root.applyOwned(target, "darkness_legs", ticks, Set.of(RootRestriction.MOVE, RootRestriction.JUMP));
            case BODY -> CrossOut.bares(target, 1, ticks);
        }
        return true;
    }

    // ---------- a shot ----------

    private static Projectile shot(ServerPlayer player, ServerLevel sl) {
        Projectile best = null;
        double nearest = .97;
        for (Projectile one : Spells.hostileShotsAround(player, sl, player.position(), REACH)) {
            double off = one.position().subtract(player.getEyePosition()).normalize().dot(player.getLookAngle());
            if (off > nearest) {
                nearest = off;
                best = one;
            }
        }
        return best;
    }

    private static void never(ServerLevel sl, Projectile shot) {
        ConcealmentFx.eraseShot(Eyes.all(sl), shot.position(), shot.getDeltaMovement());
        shot.discard();
    }

    /** You looked at nothing: the next shot at you within 10 seconds never existed. */
    static void tick(ServerPlayer player, ServerLevel sl) {
        if (WAITING.isEmpty()) return;
        Long until = WAITING.get(player.getUUID());
        if (until == null) return;
        if (until <= sl.getGameTime()) {
            WAITING.remove(player.getUUID());
            return;
        }
        for (Projectile one : Spells.hostileShotsAround(player, sl, player.position(), 8)) {
            Vec3 way = player.getBoundingBox().getCenter().subtract(one.position());
            if (one.getDeltaMovement().lengthSqr() < .01 || way.length() > 2 && one.getDeltaMovement().normalize().dot(way.normalize()) < .9) continue;
            never(sl, one);
            WAITING.remove(player.getUUID());
            return;
        }
    }

    // ---------- the ground ----------

    private static AbilityWheel.Result hole(ServerPlayer player, ServerLevel sl, BlockPos at, int sequence) {
        if (!Config.darknessErasesBlocks) return DarknessPathway.refuse(player, "On this server the ground stays where it is.");
        int wide = sequence == 0 ? WIDE_ZERO : WIDE, ticks = DarknessPathway.grownTime(player, 2, GONE);
        List<BlockPos> blocks = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-wide / 2, 1 - DEEP, -wide / 2), at.offset(wide / 2 - 1, 1, wide / 2 - 1))) blocks.add(pos.immutable());
        Vec3 middle = Vec3.atLowerCornerOf(at).add(0, 1, 0);
        if (EatenBlocks.these(player, sl, blocks, middle, ticks) == 0) return DarknessPathway.refuse(player, "This ground does not let itself be rubbed out.");
        Eyes eyes = Eyes.all(sl);
        for (int x = -wide / 2 + WIDE / 2; x < wide / 2; x += WIDE) for (int z = -wide / 2 + WIDE / 2; z < wide / 2; z += WIDE) {
            Vec3 part = middle.add(x, 0, z);
            String tag = DarknessPathway.tag("hole_" + x + "_" + z, player);
            ConcealmentFx.eraseGround(eyes, part, ticks, tag);
            Later.run(sl, ticks, () -> ConcealmentFx.groundBack(eyes, part, tag));
        }
        return AbilityWheel.Result.DONE;
    }

    // ---------- a chest, a door, a wall ----------

    private static AbilityWheel.Result hides(ServerPlayer player, ServerLevel sl, BlockPos at, int sequence) {
        var kind = sl.getBlockState(at).getBlock();
        Set<BlockPos> blocks = sequence == 0
                ? HiddenBlocks.connected(sl, at, HOUSE, pos -> pos.distManhattan(at) < 64 && built(sl.getBlockState(pos)))
                : HiddenBlocks.connected(sl, at, sequence == 1 ? BLOCKS_ONE : BLOCKS, pos -> sl.getBlockState(pos).is(kind));
        int many = HiddenBlocks.hide(player, sl, blocks, one -> one == player || Spells.isFriend(player, one));
        if (many == 0) return DarknessPathway.refuse(player, "There is nothing to hide.");
        outlines(player);
        player.sendOverlayMessage(Component.literal(many == 1 ? "Nobody else sees it any more." : "Nobody else sees these " + many + " blocks any more."));
        return AbilityWheel.Result.DONE;
    }

    /** Somebody has built it: it is no ground, no stone of the hills and no tree. */
    private static boolean built(BlockState state) {
        return !state.is(BlockTags.DIRT) && !state.is(BlockTags.BASE_STONE_OVERWORLD) && !state.is(BlockTags.BASE_STONE_NETHER) && !state.is(BlockTags.SAND) && !state.is(BlockTags.LEAVES) && state.getFluidState().isEmpty()
                && !state.canBeReplaced() && state.getDestroySpeed(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO) >= 0;
    }

    /** You and your friends see a dashed line round what is hidden. */
    static void outlines(ServerPlayer player) {
        List<BlockPos> all = HiddenBlocks.of(player);
        if (all.isEmpty()) return;
        List<ServerPlayer> seers = player.level().players().stream().filter(one -> one == player || Spells.isFriend(player, one)).toList();
        ConcealmentFx.hiddenBlocks(Eyes.only(player.level(), seers), all.size() > 64 ? all.subList(0, 64) : all, 110, DarknessPathway.tag("hidden", player));
    }

    static void forget(UUID who) { WAITING.remove(who); }

    static void stops() { WAITING.clear(); }
}

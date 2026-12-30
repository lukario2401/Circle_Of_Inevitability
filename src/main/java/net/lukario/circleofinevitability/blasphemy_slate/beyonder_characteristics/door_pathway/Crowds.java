package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.Confiscated;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityTextPrompt;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.menu.GrowthList;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Make Them Wander: whoever the starlight falls on walks to where you point. */
final class Crowds {

    static final GrowthList.Numbers WIDE = GrowthList.from(2, 24, 48);
    static final double AWAY = 96, KIND = 128, PACE = .24;
    static final int WALKS = 240, PLAYERS = 80, WITHOUT = 200;
    private static final String CHOSEN = "crowd";

    private Crowds() {}

    static void choose(ServerPlayer player) {
        if (!DoorPathway.isDoor(player, 0)) return;
        String now = Kept.chosen(player, CHOSEN);
        AbilityList.create("door_crowd").title("Who sets out?").row(DoorPathway.icon("make_them_wander"), "Everybody the starlight falls on", "").marked(now.isEmpty())
                .row(DoorPathway.icon("star_key"), "A kind of creature", now.isEmpty() ? "all of it within 128 blocks" : now).marked(!now.isEmpty()).onPick((you, picks) -> {
                    if (picks.isEmpty()) return;
                    if (picks.getFirst() == 0) Kept.choose(you, CHOSEN, "");
                    else AbilityTextPrompt.create("door_crowd_kind").title("Which creatures?").hint("zombie, cow...").otherwise((one, level, text) -> {
                        EntityType<?> type = kind(text);
                        if (type == null) Spells.tell(one, Component.literal("There is no such creature."));
                        else Kept.choose(one, CHOSEN, BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
                    }).open(you);
                }).open(player);
    }

    static @Nullable EntityType<?> kind(String text) {
        Identifier id = Identifier.tryParse(text.strip().toLowerCase(Locale.ROOT).replace(' ', '_'));
        return id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel level) {
        Eye eye = Eye.of(player);
        ServerLevel sl = eye.level();
        int sequence = DoorPathway.sequenceOf(player);
        Vec3 aimed = eye.ground(player, AWAY), centre = aimed == null ? eye.point(player, AWAY) : aimed;
        EntityType<?> kind = sequence == 0 ? kind(Kept.chosen(player, CHOSEN)) : null;
        double radius = WIDE.at(sequence);
        List<LivingEntity> all = kind == null ? Spells.enemiesAround(player, sl, centre, radius) : new ArrayList<>(sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(KIND), one -> one.getType() == kind && one != player && one.isAlive() && !Spells.isFriend(player, one)));
        Map<LivingEntity, Integer> walk = new HashMap<>();
        for (LivingEntity one : all) {
            if (Spells.cannotBeMoved(one)) continue;
            int ticks = DoorPathway.holdFor(player, one, "crowd", DoorPathway.grownTime(player, 2, one instanceof Player ? PLAYERS : WALKS));
            if (ticks > 0) walk.put(one, ticks);
        }
        if (walk.isEmpty()) return DoorPathway.refuse(player, "The starlight falls on nobody.");
        Eyes eyes = Eyes.all(sl);
        SpaceFx.starlightFalls(eyes, centre, kind == null ? radius : 24);
        String tag = Space.tag("crowd", player);
        for (LivingEntity one : walk.keySet()) {
            DoorLocks.open(player, one, Authority.SPACE);
            if (sequence <= 1) Confiscated.take(one, Confiscated.HANDS, WITHOUT, player.position());
        }
        Vec3[] gate = {null};
        Later.repeat(sl, 1, DoorPathway.grownTime(player, 2, WALKS), tick -> {
            if (!Spells.casterStillHere(player, player.level()) || Eye.of(player).level() != sl) return false;
            Vec3 to = Eye.of(player).point(player, AWAY);
            if (tick % 20 == 0 && (gate[0] == null || gate[0].distanceTo(to) > 3)) {
                gate[0] = to;
                SpaceFx.crowdGate(eyes, to, player.getYRot() + 180, 40, tag);
            }
            walk.forEach((one, ticks) -> { if (tick < ticks && one.isAlive() && one.level() == sl) walks(one, to); });
            return true;
        });
        return AbilityWheel.Result.DONE;
    }

    /** Straight there, also over an edge; it climbs what is one block high. */
    private static void walks(LivingEntity one, Vec3 to) {
        Vec3 way = to.subtract(one.position()).multiply(1, 0, 1);
        if (way.length() < 1) return;
        Vec3 step = way.normalize().scale(PACE), now = one.getDeltaMovement();
        if (one instanceof Mob mob) mob.getNavigation().stop();
        one.setDeltaMovement(step.x, one.horizontalCollision && one.onGround() ? .45 : now.y, step.z);
        if (one instanceof Player) one.hurtMarked = true;
        else one.needsSync = true;
    }
}

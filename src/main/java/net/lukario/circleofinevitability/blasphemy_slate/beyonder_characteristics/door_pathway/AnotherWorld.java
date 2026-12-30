package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.SpaceFx.Rule;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.combat.Echo;
import net.lukario.circleofinevitability.combat.AirSwings;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Enclosure;
import net.lukario.circleofinevitability.combat.HeldActions;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SightLimit;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Tempo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Another World: your Divine Kingdom, and three rules of your own. One more rule: a constant in SpaceFx.Rule, a line in says(...), and what it does in beat(...). */
final class AnotherWorld {

    static final int LASTS = 1200, RULES = 3;
    static final double WIDE = 48, HIGH = 64, LIGHT = 4;
    private static final String CHOSEN = "rules", ROOM = "world_room";

    static final class Kingdom {
        final ServerPlayer owner;
        final ServerLevel level;
        final Vec3 centre, out;
        final Set<Rule> rules;
        final long until;
        final Set<UUID> left = new HashSet<>();
        /** What each has used in here already. */
        final Map<UUID, Set<String>> used = new HashMap<>();

        Kingdom(ServerPlayer owner, ServerLevel level, Vec3 centre, Vec3 out, Set<Rule> rules) {
            this.owner = owner;
            this.level = level;
            this.centre = centre;
            this.out = out;
            this.rules = rules;
            this.until = level.getGameTime() + LASTS;
        }

        boolean holds(Entity one) { return one.level() == level && level.getGameTime() < until && !left.contains(one.getUUID()) && one.position().subtract(centre).horizontalDistance() <= WIDE + 1 && Math.abs(one.getY() - centre.y) <= HIGH; }
        boolean binds(LivingEntity one, Rule rule) { return rules.contains(rule) && one != owner && holds(one) && Spells.isEnemy(owner, one); }
    }

    private static final Map<UUID, Kingdom> STANDING = new HashMap<>();

    private AnotherWorld() {}

    static void init() {
        HeldActions.addRule(one -> bound(one, Rule.NO_HURRY) ? 20 : 0);
        AbilityWheel.addRefusal((player, entry) -> isSpent(player, entry.key()) ? "Nothing happens twice in this world." : null);
        MobCasting.addBlocker((mob, ability) -> isSpent(mob, ability.name()));
        Casts.addAnyCasterListener((caster, sl, cast) -> {
            Kingdom kingdom = kingdom(caster, Rule.NO_SECOND_TIME);
            if (kingdom != null) kingdom.used.computeIfAbsent(caster.getUUID(), id -> new HashSet<>()).add(cast.entry() != null ? cast.entry().key() : cast.name());
        });
        Casts.addListener((caster, sl, cast) -> {
            Kingdom own = STANDING.isEmpty() ? null : STANDING.get(caster.getUUID());
            if (own != null && own.rules.contains(Rule.NO_END) && own.holds(caster) && cast.copyable() && !Echo.isSkipped(cast)) Later.run(sl, 10, () -> { if (Spells.casterStillHere(caster, sl)) Casts.recast(caster, cast); });
        });
        AirSwings.on(player -> {
            LivingEntity one = reaches(player);
            if (one != null) DoorPathway.strike(player, one, (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE), false);
        });
    }

    static String says(Rule rule) {
        return switch (rule) {
            case NO_WAY_OUT -> "Whoever crosses the edge comes in on the other side.";
            case NO_DISTANCE -> "Your blows and rays reach everybody, wherever they stand.";
            case NO_NAMES -> "Enemies cannot tell each other from you and strike whoever is nearest.";
            case NO_GROUND -> "Every 10 seconds everybody but your side falls upward and comes down again.";
            case NO_HEALING -> "Nobody heals, except your side.";
            case NO_SECOND_TIME -> "Nobody but you can use the same ability twice.";
            case NO_LIGHT -> "Enemies see 4 blocks far.";
            case NO_WEAPON -> "What enemies hold in their hands is not there.";
            case NO_HURRY -> "Enemies move and cast at half speed.";
            case NO_END -> "What you do happens twice.";
        };
    }

    static Set<Rule> chosen(ServerPlayer player) {
        Set<Rule> out = EnumSet.noneOf(Rule.class);
        for (String id : Kept.chosenAll(player, CHOSEN)) for (Rule rule : Rule.values()) if (rule.id.equals(id) && out.size() < RULES) out.add(rule);
        return out;
    }

    static void choose(ServerPlayer player) {
        Set<Rule> now = chosen(player);
        AbilityList list = AbilityList.create("door_rules").title("Three rules of your own").maxPicks(RULES).confirmLabel("So be it").hint("The Door out stands where you look when you cast it.");
        for (Rule rule : Rule.values()) list.row(DoorPathway.icon("rule_" + rule.id), rule.title, "").description(says(rule)).marked(now.contains(rule));
        if (Rooms.has(player) && net.lukario.circleofinevitability.Config.doorScenesMoveBlocks) {
            boolean out = Kept.chosen(player, ROOM).equals("yes");
            list.side("Your Concealed Room").sideRow(DoorPathway.icon("concealed_room"), out ? "It comes out around you" : "It stays where it is", "").sideMarked(out).onSidePick((you, which) -> {
                Kept.choose(you, ROOM, out ? "" : "yes");
                choose(you);
            });
        }
        list.onPick((you, picks) -> { if (!picks.isEmpty()) Kept.chooseAll(you, CHOSEN, picks.stream().map(i -> Rule.values()[i].id).toList()); }).open(player);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        Set<Rule> rules = chosen(player);
        if (rules.isEmpty()) {
            choose(player);
            return AbilityWheel.Result.FREE;
        }
        ends(player.getUUID());
        Vec3 centre = player.position(), aimed = Eye.of(player).ground(player, WIDE - 4);
        Vec3 out = aimed == null || aimed.distanceTo(centre) < 3 ? centre.add(Spells.flatLook(player).scale(20)) : aimed;
        SpaceFx.anotherWorld(Eyes.all(sl), centre, WIDE, List.copyOf(rules), out, LASTS, tag(player));
        Kingdom kingdom = new Kingdom(player, sl, centre, out, rules);
        Later.run(sl, SpaceFx.WORLD_STANDS, () -> {
            if (!Spells.casterStillHere(player, sl)) return;
            STANDING.put(player.getUUID(), kingdom);
            if (Kept.chosen(player, ROOM).equals("yes") && Rooms.has(player) && net.lukario.circleofinevitability.Config.doorScenesMoveBlocks) Rooms.comesOut(player, sl, centre, WIDE, LASTS);
            for (LivingEntity one : inside(kingdom)) DoorLocks.open(player, one, Authority.SPACE);
            if (rules.contains(Rule.NO_WAY_OUT)) Enclosure.at(centre, WIDE).height(HIGH).lasts(LASTS).keeps(one -> kingdom.binds(one, Rule.NO_WAY_OUT)).open(player, sl, "door_another_world");
            Later.repeat(sl, 2, LASTS - SpaceFx.WORLD_STANDS, tick -> {
                if (STANDING.get(player.getUUID()) != kingdom) return false;
                if (!player.isAlive() || player.isRemoved()) {
                    ends(player.getUUID());
                    return false;
                }
                beat(kingdom, tick);
                return true;
            }, () -> { if (STANDING.get(player.getUUID()) == kingdom) ends(player.getUUID()); });
        });
        return AbilityWheel.Result.DONE;
    }

    private static String tag(ServerPlayer player) { return Space.tag("world", player); }

    private static List<LivingEntity> inside(Kingdom kingdom) {
        List<LivingEntity> all = Spells.enemiesAround(kingdom.owner, kingdom.level, kingdom.centre, WIDE + 2);
        all.removeIf(one -> !kingdom.holds(one));
        return all;
    }

    private static void beat(Kingdom kingdom, int tick) {
        List<LivingEntity> all = inside(kingdom);
        // whoever finds the Door out may leave
        for (LivingEntity one : List.copyOf(all)) if (one.position().distanceTo(kingdom.out) < 1.6 && one instanceof Player || one.position().distanceTo(kingdom.out) < .9) {
            Vec3 way = kingdom.out.subtract(kingdom.centre).multiply(1, 0, 1).normalize(), beyond = kingdom.centre.add(way.scale(WIDE + 4)), spot = Teleport.standNear(one, kingdom.level, beyond, 8);
            kingdom.left.add(one.getUUID());
            all.remove(one);
            SpaceFx.worldDoorOpens(Eyes.all(kingdom.level), kingdom.out, Spells.yawOf(way.scale(-1)));
            DoorLocks.takes(one, kingdom.level, spot == null ? beyond : spot, 100);
        }
        if (tick % 200 == 0 && tick > 0 && kingdom.rules.contains(Rule.NO_GROUND)) for (LivingEntity one : all) if (!Spells.cannotBeMoved(one)) {
            one.setDeltaMovement(one.getDeltaMovement().x, 1.7, one.getDeltaMovement().z);
            one.hurtMarked = true;
        }
        if (tick % 20 != 0) return;
        if (kingdom.rules.contains(Rule.NO_NAMES) && tick % 60 == 0) {
            List<Mob> mobs = new ArrayList<>();
            for (LivingEntity one : all) if (one instanceof Mob mob) mobs.add(mob);
            for (Mob mob : mobs) {
                LivingEntity nearest = null;
                for (LivingEntity other : all) if (other != mob && (nearest == null || other.distanceToSqr(mob) < nearest.distanceToSqr(mob))) nearest = other;
                if (nearest != null) Taunt.apply(mob, nearest, 80);
            }
        }
        for (LivingEntity one : all) {
            if (kingdom.rules.contains(Rule.NO_HEALING)) NoHeal.apply(one, 30);
            if (kingdom.rules.contains(Rule.NO_HURRY)) Tempo.apply(one, "door_world", .5, 30);
            if (kingdom.rules.contains(Rule.NO_LIGHT)) {
                if (one instanceof ServerPlayer seen) SightLimit.set(seen, "door_world", LIGHT, 0x05060F, 30);
                else Blind.apply(one, 30, LIGHT);
            }
        }
    }

    // ---------- asked by others ----------

    private static @Nullable Kingdom kingdom(LivingEntity one, Rule rule) {
        if (!STANDING.isEmpty()) for (Kingdom kingdom : STANDING.values()) if (kingdom.binds(one, rule)) return kingdom;
        return null;
    }

    static boolean bound(LivingEntity one, Rule rule) { return kingdom(one, rule) != null; }

    private static boolean isSpent(LivingEntity one, String what) {
        Kingdom kingdom = kingdom(one, Rule.NO_SECOND_TIME);
        return kingdom != null && kingdom.used.getOrDefault(one.getUUID(), Set.of()).contains(what);
    }

    /** No weapon: a shot does not come, a blow is that of a bare hand. Less than 0: nothing changes. */
    static float unarmed(LivingEntity attacker, DamageSource source, float amount) {
        if (attacker.getMainHandItem().isEmpty() || STANDING.isEmpty() || !bound(attacker, Rule.NO_WEAPON)) return amount;
        if (source.is(DamageTypeTags.IS_PROJECTILE)) return 0;
        if (source.getDirectEntity() != attacker || !source.is(DamageTypes.PLAYER_ATTACK) && !source.is(DamageTypes.MOB_ATTACK)) return amount;
        return Math.min(amount, attacker instanceof Player ? 1 : (float) attacker.getAttributeBaseValue(Attributes.ATTACK_DAMAGE));
    }

    /** No distance: whom this player reaches from where they stand. */
    static @Nullable LivingEntity reaches(LivingEntity you) {
        Kingdom own = STANDING.isEmpty() ? null : STANDING.get(you.getUUID());
        if (own == null || !own.rules.contains(Rule.NO_DISTANCE) || !own.holds(you)) return null;
        LivingEntity best = null;
        double least = Double.MAX_VALUE;
        Vec3 eye = you.getEyePosition(), look = you.getLookAngle();
        for (LivingEntity one : inside(own)) {
            double off = -one.getBoundingBox().getCenter().subtract(eye).normalize().dot(look);
            if (off < least && Spells.canBeChosen(you, one)) {
                least = off;
                best = one;
            }
        }
        return best;
    }

    static boolean stands(LivingEntity owner) { return STANDING.containsKey(owner.getUUID()); }

    static void ends(UUID who) {
        Kingdom kingdom = STANDING.remove(who);
        if (kingdom == null) return;
        SpaceFx.worldEnds(Eyes.all(kingdom.level), kingdom.centre, WIDE, tag(kingdom.owner));
        if (Enclosure.isOpen(kingdom.owner, "door_another_world")) Enclosure.close(kingdom.owner, "door_another_world");
    }

    static void stops() { STANDING.clear(); }
}

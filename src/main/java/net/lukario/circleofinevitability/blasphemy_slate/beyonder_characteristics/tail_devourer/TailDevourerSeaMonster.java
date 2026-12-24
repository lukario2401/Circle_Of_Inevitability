package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraft.world.level.portal.TeleportTransition;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.PlayerSet;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Stomach;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.FallGuard;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.WallWalk;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Key 6, the Sea Monster half (Sequence 4): solid ground is water, creatures are swallowed whole.
 * Rules and numbers: docs/pathways/tail_devourer/TAIL_DEVOURER.md.
 *
 * For the forms and the mobs of the Pathway: swim(player, sl) every tick and stopSwimming(player) for someone who lives in the ground;
 * breach(caster, sl, to) for one dive; swallowWhole(caster, target, sl); maelstrom(caster, sl); isUnder(one).
 */
final class TailDevourerSeaMonster implements TailDevourerPart {

    static final int MAELSTROM_COST = 11000;
    static final int WHOLE_COST = 9000;
    static final int BREACH_COST = 8000;

    // Maelstrom: half of 16 blocks wide, half of 24 in the sea
    static final double MAELSTROM_RADIUS = 8, MAELSTROM_IN_SEA = 12, AT_THE_MOUTH = 2.5;
    static final int MAELSTROM_TICKS = 160, MAELSTROM_PULLS = 4;
    static final float MAELSTROM = 6, MAELSTROM_MOUTH = 20, MAELSTROM_FOOD = 2, MAELSTROM_HEALS = 2;
    private static final double DRAG = 0.42;
    private static final String MAELSTROM_ZONE = "tail_devourer_maelstrom";

    // Swallow Whole
    static final double WHOLE_RANGE = 8;
    static final float DISSOLVES = 8, DISSOLVES_SHARE = 0.02f;
    /** A player is out after so long, or after so much damage from inside. */
    static final int PLAYER_INSIDE = 100;
    static final float CUTS_FREE = 30;
    /** Thrown out again: blocks a tick, and how near it must pass someone to hit them. */
    private static final double THROW_SPEED = 1.6, THROW_GROW = 0.5;
    private static final int KEPT_OUT = 100, BENEATH = 6;
    private static final String INSIDE = "tail_devourer_inside";

    // Breach
    static final double BREACH_RANGE = 40, BREACH_RADIUS = 5;
    static final float BREACH = 24;
    /** Blocks a tick, how deep the feet are (the eyes stay just above the ground), and what throws a body 4 blocks high. */
    private static final double SWIM_SPEED = 1.5, DEPTH = 1.3, FOUR_HIGH = 0.92, POP = 0.65;
    private static final int LEAST_SWIM = 10, GROUND_BELOW = 6;
    private static final String DIVE = "tail_devourer_breach";

    // Swimming (the Sea Monster form)
    private static final String SWIM = "tail_devourer_swim";
    private static final float SWIM_FLIGHT = 0.11f, PLAIN_FLIGHT = 0.05f;

    /** Who is in the ground on their way somewhere, and until when nothing can reach them. */
    private static final Map<UUID, Long> DIVING = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);

    /** Players who live in the ground for now, and fly faster there. */
    private static final Set<UUID> SWIMMERS = PlayerSet.untilLogout();

    /** A player in someone's Stomach. */
    private static final class Prisoner {
        final LivingEntity owner;
        final ServerPlayer player;
        final Stomach.Morsel morsel;
        final long until;
        float cut;

        Prisoner(LivingEntity owner, ServerPlayer player, Stomach.Morsel morsel, long until) {
            this.owner = owner;
            this.player = player;
            this.morsel = morsel;
            this.until = until;
        }
    }

    private static final Map<UUID, Prisoner> PRISONERS = new HashMap<>();
    /** The Stomach itself is hurting them right now: nothing else can. */
    private static boolean dissolving;

    // =========================
    // Maelstrom
    // =========================

    static AbilityWheel.Result maelstrom(ServerPlayer player, ServerLevel sl) {
        if (groundUnder(player, sl) == null && !player.isInWater()) return TailDevourer.refuse(player, "There is no ground under you to turn into a sea.");
        maelstrom((LivingEntity) player, sl);
        return AbilityWheel.Result.DONE;
    }

    /** The ground round the caster turns like water and drags every enemy to its mouth. */
    static void maelstrom(LivingEntity caster, ServerLevel sl) {
        Vec3 ground = groundUnder(caster, sl);
        Vec3 at = ground == null || caster.isInWater() ? caster.position() : ground;
        double radius = TailDevourer.reach(caster, caster.isInWater() ? MAELSTROM_IN_SEA : MAELSTROM_RADIUS);
        Zone.at(at, radius).height(5).lasts(MAELSTROM_TICKS).every(MAELSTROM_PULLS)
                .onInside((enemy, ticks) -> dragsDown(caster, enemy, sl, at, radius, ticks))
                .onEnd(() -> TailDevourerFxHigher.maelstromEnds(caster, sl))
                .open(caster, sl, MAELSTROM_ZONE);
        TailDevourerFxHigher.maelstrom(caster, sl, at, radius, MAELSTROM_TICKS);
    }

    /** One pull of the current; every second it grinds too. */
    static void dragsDown(LivingEntity caster, LivingEntity enemy, ServerLevel sl, Vec3 at, double radius, int ticks) {
        Vec3 mouth = caster.position().distanceToSqr(at) <= radius * radius ? caster.position() : at;
        boolean reached = Spells.distanceToBody(enemy, mouth) <= AT_THE_MOUTH;
        if (reached && isOrdinary(caster, enemy) && enemy.getHealth() < enemy.getMaxHealth() / 2) {
            digestAtOnce(caster, enemy, sl);
            return;
        }
        Spells.pull(enemy, mouth, DRAG, enemy.onGround() ? 0.02 : -0.05);
        if (ticks / MAELSTROM_PULLS % (20 / MAELSTROM_PULLS) != 0) return;
        Spells.strike(caster, enemy, (reached ? MAELSTROM_MOUTH : MAELSTROM) * TailDevourer.might(caster, TailDevourer.SEA_MONSTER));
    }

    private static void digestAtOnce(LivingEntity caster, LivingEntity enemy, ServerLevel sl) {
        TailDevourerFxHigher.maelstromEats(caster, enemy, sl);
        Spells.execute(caster, enemy);
        vanishes(enemy, sl);
        TailDevourerHunger.feed(caster, MAELSTROM_FOOD);
        caster.heal(MAELSTROM_HEALS);
    }

    /** No player, no boss and nobody stronger: a mouthful. */
    static boolean isOrdinary(LivingEntity eater, LivingEntity one) {
        return !(one instanceof Player) && !Spells.isBoss(one) && !SequenceGap.stronger(one, eater);
    }

    /** Whatever died in the dark leaves no body lying about. */
    private static void vanishes(LivingEntity one, ServerLevel sl) {
        if (one instanceof Mob mob && !mob.isAlive()) Later.run(sl, 3, () -> {
            if (mob.isDeadOrDying()) mob.discard();
        });
    }

    // =========================
    // Swallow Whole
    // =========================

    static AbilityWheel.Result swallowWhole(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, TailDevourer.reach(player, WHOLE_RANGE));
        if (target == null) return TailDevourer.refuse(player, "Nobody is close enough to swallow.");
        if (Spells.isBoss(target)) return TailDevourer.refuse(player, "That is more than one mouthful.");
        if (SequenceGap.stronger(target, player)) return TailDevourer.refuse(player, "It is stronger than you. It would eat its way out.");
        if (!swallowWhole(player, target, sl)) return TailDevourer.refuse(player, "There is no room left in you for something that is still alive.");
        return AbilityWheel.Result.DONE;
    }

    /** Down it goes, alive. False when it cannot be: a boss, stronger, or no room. */
    static boolean swallowWhole(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        if (Spells.isBoss(target) || SequenceGap.stronger(target, caster) || !target.isAlive() || Exile.isExiled(target) || PRISONERS.containsKey(target.getUUID())) return false;
        if (target instanceof Player other && other.getAbilities().instabuild) return false;
        Stomach.Morsel morsel = Morsels.creature(target, target.getHealth(), new Swallowed(target));
        if (!Stomach.swallow(caster, morsel)) return false;
        TailDevourerFxHigher.swallowWhole(caster, target, sl);
        if (!caster.isAlive() || !Stomach.of(caster).contains(morsel)) return true;         // it was one too many for them
        target.stopRiding();
        if (target instanceof ServerPlayer player) lockUp(caster, player, sl, morsel);
        else {
            Exile.banish(target, KEPT_OUT);
            carry(caster, target, sl);
        }
        return true;
    }

    /** One creature in there: it dissolves, is thrown at somebody, or gets out. */
    record Swallowed(LivingEntity one) implements Morsels.Life {

        @Override public void second(LivingEntity owner, ServerLevel sl, Stomach.Morsel morsel) {
            if (one.level() != sl) {
                follow(owner, sl, morsel);
                return;
            }
            if (!one.isAlive() || one.isRemoved()) {
                Stomach.remove(owner, morsel);
                return;
            }
            float loses = (DISSOLVES + DISSOLVES_SHARE * one.getMaxHealth()) * TailDevourer.growth(owner, TailDevourer.SEA_MONSTER);
            if (one instanceof ServerPlayer player) {
                dissolves(owner, player, loses);
                morsel.power = player.getHealth();
                return;
            }
            morsel.power -= loses;
            Exile.banish(one, KEPT_OUT);
            carry(owner, one, sl);
            if (morsel.power > 0) return;
            comesOut(owner, one, sl, owner.position(), 1);
            HiddenBody.hide(one, 40);
            Spells.execute(owner, one);
            vanishes(one, sl);
            Stomach.digest(owner, sl, morsel);
        }

        @Override public boolean spit(LivingEntity owner, ServerLevel sl, Stomach.Morsel morsel, @Nullable LivingEntity target, Vec3 at, float strength) {
            if (!one.isAlive() || one.isRemoved()) return true;
            if (one.level() != sl) {
                follow(owner, sl, morsel);
                return false;
            }
            Vec3 aim = target == null ? at : target.getBoundingBox().getCenter();
            Vec3 way = aim.subtract(owner.getEyePosition());
            way = way.lengthSqr() < 1.0E-4 ? owner.getLookAngle() : way.normalize();
            comesOut(owner, one, sl, owner.getEyePosition().add(way.scale(0.8)).subtract(0, one.getBbHeight() / 2, 0), morsel.power);
            throwIt(owner, one, sl, way, Math.min(Morsels.THROWN_MOST, morsel.power), strength);
            return true;
        }

        @Override public void released(LivingEntity owner, ServerLevel sl, Stomach.Morsel morsel) {
            if (one.isAlive() && !one.isRemoved() && one.level() instanceof ServerLevel its) comesOut(owner, one, its, wayOut(owner, one, its), morsel.power);
        }

        /** Its eater is in another dimension now: a creature comes along, with a new body, and a player gets out where they are. */
        private void follow(LivingEntity owner, ServerLevel sl, Stomach.Morsel morsel) {
            if (one instanceof ServerPlayer || !one.isAlive() || one.isRemoved()) return;               // serverTick lets the player out
            if (!(one.teleport(new TeleportTransition(sl, owner.position(), Vec3.ZERO, one.getYRot(), one.getXRot(), TeleportTransition.DO_NOTHING)) instanceof LivingEntity there)) return;
            morsel.thing = new Swallowed(there);
            Exile.banish(there, KEPT_OUT);
            carry(owner, there, sl);
        }
    }

    /** Whoever changes the dimension takes along what is alive in them, before the place it was in is unloaded. */
    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class Journeys {
        private Journeys() {}

        @SubscribeEvent
        public static void onSeaMonsterChangesDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
            if (!(event.getEntity() instanceof ServerPlayer player)) return;
            for (Stomach.Morsel morsel : Stomach.of(player))
                if (morsel.thing instanceof Swallowed swallowed && swallowed.one.level() != player.level()) swallowed.follow(player, player.level(), morsel);
        }
    }

    /** It is where its eater is, deep down, so that it neither unloads nor pushes anyone. */
    private static void carry(LivingEntity owner, LivingEntity one, ServerLevel sl) {
        one.setPos(owner.getX(), Math.max(sl.getMinY() + 1, owner.getY() - BENEATH), owner.getZ());
    }

    /** Beside its eater, or where it is itself when that one has gone to another dimension. */
    private static Vec3 wayOut(LivingEntity owner, LivingEntity one, ServerLevel sl) {
        Vec3 from = owner.level() == sl ? owner.position() : one instanceof Player ? one.position() : one.position().add(0, BENEATH, 0);
        Vec3 spot = Spells.freeSpotNear(one, sl, from, Spells.flatLook(owner), 2);
        return spot == null ? from : spot;
    }

    /** Back in the world with the health that is left of it. */
    private static void comesOut(LivingEntity owner, LivingEntity one, ServerLevel sl, Vec3 at, float health) {
        PRISONERS.remove(one.getUUID());
        Root.removeOwned(one, INSIDE);
        if (one instanceof Player) HiddenBody.show(one);
        else {
            Exile.bringBack(one);
            one.setHealth(Math.clamp(health, 1, one.getMaxHealth()));
        }
        one.teleportTo(at.x, at.y, at.z);
        one.setDeltaMovement(Vec3.ZERO);
        FallGuard.protect(one, 100);
        TailDevourerFxHigher.spatOut(owner, one, sl);
    }

    /** It flies until it hits a wall or somebody: then both take what was left of it. */
    private static void throwIt(LivingEntity owner, LivingEntity thrown, ServerLevel sl, Vec3 way, float damage, float strength) {
        Vec3 step = way.scale(THROW_SPEED);
        Later.repeat(sl, 1, (int) Math.ceil(Morsels.THROWN / THROW_SPEED), tick -> {
            if (!thrown.isAlive() || thrown.isRemoved() || thrown.level() != sl) return false;
            LivingEntity hit = Spells.nearest(sl.getEntitiesOfClass(LivingEntity.class, thrown.getBoundingBox().expandTowards(step).inflate(THROW_GROW),
                    one -> one != thrown && one != owner && one.isAlive() && Spells.isEnemy(owner, one)), thrown);
            boolean wall = !sl.noCollision(thrown, thrown.getBoundingBox().move(step).deflate(0.1));
            if (hit == null && !wall) {
                if (!(thrown instanceof Player)) thrown.setPos(thrown.position().add(step));
                thrown.setDeltaMovement(step);
                thrown.hurtMarked = true;
                return true;
            }
            thrown.setDeltaMovement(Vec3.ZERO);
            thrown.hurtMarked = true;
            if (hit != null) Spells.strike(owner, hit, damage * strength);
            Spells.strike(owner, thrown, damage);
            return false;
        });
    }

    // =========================
    // A swallowed player
    // =========================

    private static void lockUp(LivingEntity owner, ServerPlayer player, ServerLevel sl, Stomach.Morsel morsel) {
        PRISONERS.put(player.getUUID(), new Prisoner(owner, player, morsel, sl.getGameTime() + PLAYER_INSIDE));
        HiddenBody.hide(player, PLAYER_INSIDE + 5);
        Root.applyOwned(player, INSIDE, PLAYER_INSIDE + 5, Set.of(RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.TELEPORT));
        Spells.tell(player, Component.literal("You have been swallowed whole. Strike: " + (int) CUTS_FREE + " damage from inside cuts you free."));
        holdInside(owner, player);
    }

    /** Eyes inside their eater, so every swing finds it. */
    private static void holdInside(LivingEntity owner, ServerPlayer player) {
        double y = Math.min(owner.getY(), owner.getY() + owner.getBbHeight() - 0.2 - player.getEyeHeight());
        if (player.distanceToSqr(owner.getX(), y, owner.getZ()) < 0.04) return;
        player.teleportTo(owner.getX(), y, owner.getZ());
        player.fallDistance = 0;
    }

    private static void dissolves(LivingEntity owner, ServerPlayer player, float amount) {
        dissolving = true;
        try {
            Spells.strikeTrue(owner, player, amount);
        } finally {
            dissolving = false;
        }
    }

    private static void letOut(Prisoner one, String why) {
        PRISONERS.remove(one.player.getUUID());
        Stomach.remove(one.owner, one.morsel);
        ServerLevel sl = one.player.level();
        if (!one.player.isAlive()) return;
        comesOut(one.owner, one.player, sl, wayOut(one.owner, one.player, sl), one.player.getHealth());
        if (one.owner.level() == sl) Spells.push(one.player, one.owner.position(), 0.7, 0.3);
        Spells.tell(one.player, Component.literal(why));
    }

    static boolean isSwallowed(LivingEntity one) {
        return PRISONERS.containsKey(one.getUUID());
    }

    // =========================
    // Breach
    // =========================

    static AbilityWheel.Result breach(ServerPlayer player, ServerLevel sl) {
        if (Root.has(player, RootRestriction.MOVE)) return TailDevourer.refuse(player, "Something holds you where you are.");
        if (groundUnder(player, sl) == null) return TailDevourer.refuse(player, "There is no ground under you to dive into.");
        Vec3 to = Spells.aimGround(player, sl, TailDevourer.reach(player, BREACH_RANGE));
        if (Spells.groundNear(player, sl, to, 3) == null) return TailDevourer.refuse(player, "There is no ground there to come up through.");
        if (!breach(player, sl, to)) return TailDevourer.refuse(player, "You are in the ground already.");
        return AbilityWheel.Result.DONE;
    }

    /** Into the ground here, up through it there, mouth first. On the way only a fin shows and nothing reaches it. False: already under. */
    static boolean breach(LivingEntity caster, ServerLevel sl, Vec3 to) {
        if (isUnder(caster)) return false;
        Vec3 from = groundUnder(caster, sl);
        Vec3 start = from == null ? caster.position() : from;
        int ticks = Math.max(LEAST_SWIM, (int) Math.ceil(start.distanceTo(to) / SWIM_SPEED));
        DIVING.put(caster.getUUID(), sl.getGameTime() + ticks + 5);
        TailDevourerFxHigher.breachDives(caster, sl);
        caster.stopRiding();
        HiddenBody.hide(caster, ticks + 2);
        Root.applyOwned(caster, DIVE, ticks + 2, Set.of(RootRestriction.ATTACK, RootRestriction.ABILITIES, RootRestriction.USE_ITEMS));
        boolean walks = caster instanceof Player player && WallWalk.isOn(player);
        if (caster instanceof ServerPlayer player && !walks) WallWalk.start(player, DIVE);
        double[] height = {start.y};
        Later.repeat(sl, 1, ticks, tick -> {
            if (!caster.isAlive() || caster.isRemoved() || caster.level() != sl) return false;
            swimTo(caster, sl, pathAt(caster, sl, start, to, (double) tick / ticks, height), start.distanceTo(to) < 0.1 ? Vec3.ZERO : to.subtract(start).scale(1.0 / ticks), tick == 0);
            return true;
        }, () -> comesUp(caster, sl, to, walks));
        return true;
    }

    /** Where the fin is by now: straight ahead, over hills and through valleys. */
    private static Vec3 pathAt(LivingEntity caster, ServerLevel sl, Vec3 from, Vec3 to, double share, double[] height) {
        Vec3 line = from.lerp(to, share);
        Vec3 ground = Spells.groundNear(caster, sl, new Vec3(line.x, height[0], line.z), 3);
        height[0] = ground == null ? height[0] + (line.y - height[0]) * 0.2 : ground.y;
        return new Vec3(line.x, height[0], line.z);
    }

    private static void swimTo(LivingEntity caster, ServerLevel sl, Vec3 surface, Vec3 along, boolean dives) {
        Vec3 spot = surface.subtract(0, DEPTH, 0), off = spot.subtract(caster.position());
        caster.fallDistance = 0;
        if (!(caster instanceof Player)) {
            caster.noPhysics = true;
            caster.setPos(spot);
            caster.setDeltaMovement(Vec3.ZERO);
        } else if (dives || off.lengthSqr() > 6) {                       // fallen behind: put back on the way
            caster.teleportTo(spot.x, spot.y, spot.z);
        } else {
            caster.setDeltaMovement(new Vec3(along.x, 0, along.z).add(off.scale(0.2)));
            caster.hurtMarked = true;
        }
        TailDevourerFxHigher.breachSwims(caster, sl, surface, along);
    }

    private static void comesUp(LivingEntity caster, ServerLevel sl, Vec3 to, boolean walks) {
        DIVING.remove(caster.getUUID());
        Root.removeOwned(caster, DIVE);
        HiddenBody.show(caster);
        if (!(caster instanceof Player)) caster.noPhysics = false;
        if (caster.isAlive() && caster.level() == sl) {
            caster.teleportTo(to.x, to.y, to.z);
            caster.setDeltaMovement(0, POP, 0);
            caster.hurtMarked = true;
            FallGuard.protect(caster, 60);
            breachUp(caster, sl, to);
        }
        if (caster instanceof ServerPlayer player && !walks) WallWalk.stop(player, DIVE);
    }

    /** Mouth first out of the ground: everything there is bitten and thrown into the air. How many. */
    static int breachUp(LivingEntity caster, ServerLevel sl, Vec3 at) {
        TailDevourerFxHigher.breachUp(caster, sl, at, BREACH_RADIUS);
        List<LivingEntity> all = Spells.enemiesAround(caster, sl, at, BREACH_RADIUS);
        for (LivingEntity one : all) {
            Spells.strike(caster, one, BREACH * TailDevourer.might(caster, TailDevourer.SEA_MONSTER));
            if (one.isAlive()) Spells.push(one, at, 0.15, FOUR_HIGH);
        }
        return all.size();
    }

    private static @Nullable Vec3 groundUnder(LivingEntity caster, ServerLevel sl) {
        Vec3 ground = Spells.groundAt(caster, sl, caster.position().add(0, 0.5, 0));
        return ground.y > caster.getY() + 0.4 || caster.getY() - ground.y > GROUND_BELOW ? null : ground;
    }

    // =========================
    // Swimming through the ground (the Sea Monster form)
    // =========================

    /**
     * Every tick that this player may swim through the ground as if it were water. They sink into it when they sneak on it, and then
     * swim where they look; stopSwimming ends it and puts them out. Only a fin
     * shows of them (a model worn on them still does). Biting on the way is the form's.
     */
    static void swim(ServerPlayer player, ServerLevel sl) {
        if (DIVING.containsKey(player.getUUID())) return;
        if (!WallWalk.isOn(player)) {
            WallWalk.start(player, SWIM);
        }
        if (SWIMMERS.add(player.getUUID())) {
            player.getAbilities().setFlyingSpeed(SWIM_FLIGHT);
            player.onUpdateAbilities();
        }
        if (isInGround(player)) {
            player.fallDistance = 0;
            HiddenBody.hide(player, 5);
            if (player.tickCount % 2 == 0) TailDevourerFxHigher.breachSwims(player, sl, surfaceOver(player, sl), player.getLookAngle());
        } else if (player.isShiftKeyDown() && player.onGround()) {
            TailDevourerFxHigher.breachDives(player, sl);
            player.teleportTo(player.getX(), player.getY() - DEPTH, player.getZ());
        }
    }

    static void stopSwimming(ServerPlayer player) {
        if (!SWIMMERS.remove(player.getUUID())) return;
        WallWalk.stop(player, SWIM);
        player.getAbilities().setFlyingSpeed(PLAIN_FLIGHT);
        player.onUpdateAbilities();
        HiddenBody.show(player);
    }

    /** More than its toes are in solid ground. */
    static boolean isInGround(LivingEntity one) {
        return !one.level().noCollision(one, one.getBoundingBox().deflate(0.05, 0.1, 0.05));
    }

    private static Vec3 surfaceOver(LivingEntity one, ServerLevel sl) {
        Vec3 ground = Spells.groundNear(one, sl, one.position().add(0, 2, 0), 4);
        return ground == null ? one.position() : ground;
    }

    /** In the ground, on its way: nothing reaches it. */
    static boolean isUnder(LivingEntity one) {
        Long until = DIVING.get(one.getUUID());
        return until != null && one.level().getGameTime() <= until;
    }

    // =========================
    // Moments
    // =========================

    /** Nothing reaches who is under the ground, or in someone's belly, but the belly itself. */
    @Override public boolean attacked(LivingAttackEvent event) {
        if (DIVING.isEmpty() && PRISONERS.isEmpty()) return false;
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        LivingEntity one = event.getEntity();
        return isUnder(one) || !dissolving && isSwallowed(one);
    }

    /** What a swallowed player does to their eater cuts a way out. */
    @Override public void damaged(LivingDamageEvent event) {
        if (PRISONERS.isEmpty() || !(event.getSource().getEntity() instanceof ServerPlayer by)) return;
        Prisoner one = PRISONERS.get(by.getUUID());
        if (one != null && one.owner == event.getEntity()) one.cut += event.getAmount();
    }

    @Override public void serverTick(long time) {
        if (PRISONERS.isEmpty()) return;
        for (Prisoner one : List.copyOf(PRISONERS.values())) {
            boolean gone = !one.player.isAlive() || one.player.isRemoved() || !one.owner.isAlive() || one.owner.isRemoved() || one.player.level() != one.owner.level();
            if (one.cut >= CUTS_FREE) letOut(one, "You cut yourself free.");
            else if (gone || one.player.level().getGameTime() >= one.until) letOut(one, "It cannot keep you down.");
            else holdInside(one.owner, one.player);
        }
    }

    /** Someone died in there: that is a meal. */
    @Override public void died(LivingDeathEvent event) {
        Prisoner one = PRISONERS.remove(event.getEntity().getUUID());
        if (one == null || !(one.owner.level() instanceof ServerLevel sl)) return;
        HiddenBody.show(one.player);
        Root.removeOwned(one.player, INSIDE);
        if (one.owner.isAlive()) Stomach.digest(one.owner, sl, one.morsel);
    }

    @Override public void clearState(Player player) {
        DIVING.remove(player.getUUID());
        Prisoner one = PRISONERS.get(player.getUUID());
        if (one != null) letOut(one, "");
        if (player instanceof ServerPlayer sp) stopSwimming(sp);
    }

    /** A player who leaves the game out of someone's belly is simply gone from it; whom they had swallowed, the Stomach lets out. */
    @Override public void leaves(ServerPlayer player) {
        clearState(player);
        Zone.close(player, MAELSTROM_ZONE);
    }

    @Override public void stops() {
        DIVING.clear();
        PRISONERS.clear();
        SWIMMERS.clear();
    }
}

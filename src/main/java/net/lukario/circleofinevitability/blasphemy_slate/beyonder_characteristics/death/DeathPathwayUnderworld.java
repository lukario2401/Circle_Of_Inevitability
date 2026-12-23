package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.death;

import net.lukario.circleofinevitability.combat.Gate;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Ray;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Legion;
import net.lukario.circleofinevitability.status.Seal;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Key 4, the Underworld wheel (docs/pathways/death/DEATH.md, "Key 4 wheel"): Door to the Underworld,
 * Internal Underworld and Death Envoy (Gatekeeper 5), Sealing and Spirit Step (Undying 4).
 */
final class DeathPathwayUnderworld {

    private DeathPathwayUnderworld() {}

    // =========================
    // Door to the Underworld (Gatekeeper 5): slammed down where you aim (DOOR_RANGE), open DOOR_TICKS, pulling
    // (DOOR_PULL a tick) everything within DOOR_RADIUS. Taken behind it for DOOR_BEHIND: a non-boss mob with up to
    // DOOR_KEEPS max health dies there; anything else is spat out with DOOR_TOLL of its max health gone (a boss
    // DOOR_BOSS_TOLL). Potion clouds round it are drunk. From Undying (4) a battlefield: BATTLE_RADIUS, BATTLE_TICKS,
    // each second every enemy inside may be Afraid (BATTLE_FEAR_CHANCE, BATTLE_FEAR), and a Death Knight climbs out.
    // =========================
    static final int DOOR_SEQUENCE = DeathPathway.GATEKEEPER;
    static final int DOOR_COST = 3500;
    static final double DOOR_RANGE = 20.0;
    static final double DOOR_RADIUS = 10.0;
    static final int DOOR_TICKS = 80;
    static final double DOOR_PULL = 0.9;
    static final int DOOR_BEHIND = 60;
    static final float DOOR_KEEPS = 60f;
    static final float DOOR_TOLL = 0.35f;
    static final float DOOR_BOSS_TOLL = 0.10f;
    static final double BATTLE_RADIUS = 16.0;
    static final int BATTLE_TICKS = 240;
    static final double BATTLE_FEAR_CHANCE = 0.3;
    static final int BATTLE_FEAR = 20;

    // the Death Knight (a Construct: a wither skeleton's body under its own look)
    static final float KNIGHT_HEALTH = 80f;
    static final float KNIGHT_DAMAGE = 12f;
    static final int KNIGHT_SLOTS = 2;
    static final String KNIGHT = "pale_emperor_death_knight";

    // the Styx Servant (Ferryman 3 answers the Door with it instead): a bigger Construct whose gaze withers its target
    static final float STYX_HEALTH = 150f;
    static final float STYX_DAMAGE = 20f;
    static final int STYX_SLOTS = 3;
    static final float STYX_ROT = 0.05f;
    static final String STYX = "pale_emperor_styx_servant";

    // =========================
    // Internal Underworld (Gatekeeper 5): servants within INTERNAL_RANGE stowed in your brow (status/Legion.stow),
    // up to INTERNAL_TIMES the Legion cap (INTERNAL_TIMES_UNDYING from 4). Unleash the Dead, its own wheel entry
    // (free): out where you aim, as many as the Legion has room for.
    // =========================
    static final int INTERNAL_SEQUENCE = DeathPathway.GATEKEEPER;
    static final int INTERNAL_COST = 2500;
    static final double INTERNAL_RANGE = 16.0;
    static final int INTERNAL_TIMES = 2;
    static final int INTERNAL_TIMES_UNDYING = 3;
    static final int INTERNAL_TIMES_CONSUL = 4;
    static final double UNLEASH_RANGE = 16.0;

    // =========================
    // Death Envoy (Gatekeeper 5): a Ray ENVOY_RANGE long with a warning of DeathPathwayFx.ENVOY_REACHES; the target is
    // numbed (Slowness IV, Weakness, ENVOY_NUMB), struck ENVOY_DAMAGE (ENVOY_SQUASH under half health) and held ENVOY_HOLD
    // =========================
    static final int ENVOY_SEQUENCE = DeathPathway.GATEKEEPER;
    static final int ENVOY_COST = 3000;
    static final double ENVOY_RANGE = 16.0;
    static final int ENVOY_NUMB = 60;
    static final float ENVOY_DAMAGE = 40f;
    static final float ENVOY_SQUASH = 70f;
    static final int ENVOY_HOLD = 40;

    // =========================
    // Sealing (Undying 4): the enemy you look at (SEAL_RANGE) is Sealed SEAL_TICKS
    // =========================
    static final int SEAL_SEQUENCE = DeathPathway.UNDYING;
    static final int SEAL_COST = 4000;
    static final double SEAL_RANGE = 24.0;
    static final int SEAL_TICKS = 160;
    static final double SEAL_AREA_CONSUL = 4.0;            // Death Consul (2): everything this close to the target too...
    static final int SEAL_TICKS_CONSUL = 300;              // ...for this long

    // =========================
    // Spirit Step (Undying 4): through the wall in front (STEP_WALL thick at most), else a blink to where you aim
    // (STEP_RANGE); hidden STEP_HIDDEN on the far side. Obeys Teleport roots.
    // =========================
    static final int STEP_SEQUENCE = DeathPathway.UNDYING;
    static final int STEP_COST = 5000;
    static final double STEP_RANGE = 24.0;
    static final double STEP_WALL = 8.0;
    static final int STEP_HIDDEN = 30;

    static void rules() {
        // a stowed Death Knight comes back as one
        Legion.addRestorer(KNIGHT, (owner, sl, feet, yaw, health, ticks) -> {
            Mob knight = deathKnight(owner, sl, feet, yaw, ticks);
            if (knight != null) knight.setHealth(Math.min(knight.getMaxHealth(), health));
            return knight;
        });
        Legion.addRestorer(STYX, (owner, sl, feet, yaw, health, ticks) -> {
            Mob servant = styxServant(owner, sl, feet, yaw, ticks);
            if (servant != null) servant.setHealth(Math.min(servant.getMaxHealth(), health));
            return servant;
        });
    }

    // =========================
    // Door to the Underworld
    // =========================

    static AbilityWheel.Result doorToTheUnderworld(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, DOOR_RANGE);
        Vec3 ground = target != null ? Spells.groundUnder(player, sl, target) : Spells.aimGround(player, sl, DOOR_RANGE);
        boolean battlefield = DeathPathway.grown(player, DeathPathway.UNDYING);
        double radius = battlefield ? BATTLE_RADIUS : DOOR_RADIUS;
        int ticks = battlefield ? BATTLE_TICKS : DOOR_TICKS;
        float yaw = player.getYRot();
        String tag = DeathPathwayFx.tagFor("door");
        DeathPathwayFx.doorMark(sl, player);
        Later.run(sl, DeathPathwayFx.DOOR_MARK_SLAMS, () -> {
            if (!Spells.casterStillHere(player, sl)) return;
            DeathPathwayFx.doorToTheUnderworld(sl, ground, yaw, ticks + DeathPathwayFx.DOOR_OPEN, battlefield, tag);
            Gate.at(ground, radius)
                    .opensAfter(DeathPathwayFx.DOOR_OPEN).lasts(ticks)
                    .pulls(DOOR_PULL).behind(DOOR_BEHIND)
                    .toll(DOOR_TOLL).bossToll(DOOR_BOSS_TOLL).keeps(DOOR_KEEPS)
                    .drinksClouds()
                    .onPulse(left -> {
                        DeathPathwayFx.doorPull(sl, ground, radius);
                        if (battlefield && left % 20 == 0) raving(player, sl, ground, radius);
                    })
                    .onTaken(victim -> DeathPathwayFx.pulledIn(sl, victim, ground, DOOR_BEHIND))
                    .onBack(victim -> DeathPathwayFx.spatOut(sl, victim))
                    .onKept(victim -> {
                        DeathPathwayFx.spatOut(sl, victim);
                        DeathPathwayFx.crumble(sl, victim);
                    })
                    .open(player, sl);
            if (battlefield) {
                Vec3 knightAt = ground.add(Spells.flatLook(player).scale(-2.5));
                boolean styx = DeathPathway.grown(player, DeathPathway.FERRYMAN);       // Ferryman (3): a Styx Servant answers
                if (styx) DeathPathwayFx.styxServantRises(sl, knightAt, yaw + 180f, DeathPathwayFx.tagFor("styx_rise"));
                else DeathPathwayFx.deathKnightRises(sl, knightAt, yaw + 180f);
                Later.run(sl, DeathPathwayFx.KNIGHT_RISES, () -> {
                    if (!Spells.casterStillHere(player, sl) || Legion.cap(player) <= 0) return;
                    int serves = DeathPathway.servantTicks(player);
                    Mob servant = styx ? styxServant(player, sl, knightAt, yaw + 180f, serves) : deathKnight(player, sl, knightAt, yaw + 180f, serves);
                    if (servant != null) Legion.join(player, servant, styx ? STYX_SLOTS : KNIGHT_SLOTS, styx ? STYX : KNIGHT);
                });
            }
        });
        return AbilityWheel.Result.DONE;
    }

    /** The battlefield raves: each second every enemy on it may be Afraid for a moment. */
    private static void raving(ServerPlayer player, ServerLevel sl, Vec3 ground, double radius) {
        for (LivingEntity enemy : Spells.enemiesAround(player, sl, ground, radius)) {
            if (sl.getRandom().nextDouble() < BATTLE_FEAR_CHANCE) Fear.apply(enemy, player, BATTLE_FEAR);
        }
    }

    /** A Death Knight for 'owner': a wither skeleton's body, its own health and blow, wearing the knight's look. */
    static Mob deathKnight(LivingEntity owner, ServerLevel sl, Vec3 feet, float yaw, int ticks) {
        String tag = DeathPathwayFx.tagFor("knight");
        Mob knight = Construct.of(EntityTypes.WITHER_SKELETON)
                .health(KNIGHT_HEALTH).damage(KNIGHT_DAMAGE).steady()
                .lasts(ticks)
                .onEnd((made, why) -> {
                    if (made.level() instanceof ServerLevel level) DeathPathwayFx.spiritFade(level, made.position());
                })
                .build(owner, sl, feet, yaw);
        if (knight != null) DeathPathwayFx.deathKnight(sl, knight, ticks, tag);
        return knight;
    }

    /** A Styx Servant for 'owner': a bigger, harder body; each second what it hunts and sees withers. */
    static Mob styxServant(LivingEntity owner, ServerLevel sl, Vec3 feet, float yaw, int ticks) {
        String tag = DeathPathwayFx.tagFor("styx_servant");
        Mob servant = Construct.of(EntityTypes.WITHER_SKELETON)
                .health(STYX_HEALTH).damage(STYX_DAMAGE).steady().scale(1.3f)
                .lasts(ticks)
                .onEnd((made, why) -> {
                    if (made.level() instanceof ServerLevel level) DeathPathwayFx.spiritFade(level, made.position());
                })
                .build(owner, sl, feet, yaw);
        if (servant == null) return null;
        DeathPathwayFx.styxServant(sl, servant, ticks, tag);
        styxGaze(sl, servant);
        return servant;
    }

    private static void styxGaze(ServerLevel sl, Mob servant) {
        if (!servant.isAlive()) return;
        LivingEntity target = servant.getTarget();
        if (target != null && target.isAlive() && servant.hasLineOfSight(target) && servant.distanceTo(target) <= 16) {
            net.lukario.circleofinevitability.status.Decay.apply(target, 60,
                    Math.min(net.lukario.circleofinevitability.status.Decay.MAX_DEPTH, net.lukario.circleofinevitability.status.Decay.depth(target) + STYX_ROT));
            DeathPathwayFx.styxServantGaze(sl, servant, target);
        }
        Later.run(sl, 20, () -> styxGaze(sl, servant));
    }

    // =========================
    // Internal Underworld
    // =========================

    static boolean hasStowed(ServerPlayer player) {
        return !Legion.stowed(player).isEmpty();
    }

    static int capacity(Player player) {
        if (DeathPathwayDeath.isKing(player)) return 1000;                       // King of the Dead: any number
        int times = DeathPathway.grown(player, DeathPathway.DEATH_CONSUL) ? INTERNAL_TIMES_CONSUL
                : DeathPathway.grown(player, DeathPathway.UNDYING) ? INTERNAL_TIMES_UNDYING : INTERNAL_TIMES;
        return Math.max(1, Legion.cap(player)) * times;
    }

    /** Internal Underworld: seals the servants near you inside you. Letting them out is unleashTheDead. */
    static AbilityWheel.Result internalUnderworld(ServerPlayer player, ServerLevel sl) {
        if (stowAll(player, sl, INTERNAL_RANGE) > 0) return AbilityWheel.Result.DONE;
        Spells.tell(player, Component.literal(Legion.stowedSlots(player) >= capacity(player)
                ? "Your Internal Underworld is full: let some out first."
                : "No servant of yours is near enough to draw inside."));
        return AbilityWheel.Result.REFUSED;
    }

    /** Unleash the Dead: the servants sealed inside you step out where you aim, as many as the Legion has room for. */
    static AbilityWheel.Result unleashTheDead(ServerPlayer player, ServerLevel sl) {
        if (!hasStowed(player)) {
            Spells.tell(player, Component.literal("No one waits inside you."));
            return AbilityWheel.Result.REFUSED;
        }
        if (Legion.free(player) <= 0) {
            Spells.tell(player, Component.literal("Your Legion is full: there is no room for them to step out."));
            return AbilityWheel.Result.REFUSED;
        }
        Vec3 spot = Spells.aimGround(player, sl, UNLEASH_RANGE);
        DeathPathwayFx.internalUnleash(sl, player, spot);
        List<Mob> out = Legion.unleash(player, sl, spot, Legion.free(player));
        for (Mob servant : out) DeathPathwayFx.rise(sl, servant);
        DeathPathwayFx.internalUnderworld(player, Legion.stowedSlots(player), capacity(player));
        return AbilityWheel.Result.FREE;
    }

    /** Draws the servants within 'range' into the caster's brow, while there is room. Returns how many went in. */
    static int stowAll(Player player, ServerLevel sl, double range) {
        int room = capacity(player) - Legion.stowedSlots(player);
        int stowed = 0;
        for (Mob servant : Legion.members(player)) {
            if (servant.distanceTo(player) > range) continue;
            int slots = Legion.slotsOf(servant);
            if (slots > room) continue;
            DeathPathwayFx.internalStow(sl, player, servant);
            if (Legion.stow(player, servant)) {
                room -= slots;
                stowed++;
            }
        }
        if (stowed > 0) DeathPathwayFx.internalUnderworld(player, Legion.stowedSlots(player), capacity(player));
        return stowed;
    }

    // =========================
    // Death Envoy
    // =========================

    static AbilityWheel.Result deathEnvoy(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, ENVOY_RANGE);
        if (target == null) {
            Spells.tell(player, Component.literal("Your arm finds no one to reach."));
            return AbilityWheel.Result.REFUSED;
        }
        DeathPathwayFx.deathEnvoy(sl, player, target);
        Vec3 from = player.getEyePosition();
        Ray.from(from, target.getBoundingBox().getCenter().subtract(from).normalize())
                .range(ENVOY_RANGE + 1).width(0.6)
                .warning(DeathPathwayFx.ENVOY_REACHES)
                .onHit((hit, at) -> extract(player, sl, hit))
                .fire(player, sl);
        return AbilityWheel.Result.DONE;
    }

    private static void extract(ServerPlayer player, ServerLevel sl, LivingEntity target) {
        boolean squashed = target.getHealth() < target.getMaxHealth() / 2f;
        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ENVOY_NUMB, 3));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ENVOY_NUMB, 0));
        DeathPathwayFx.envoyExtract(sl, player, target, squashed);
        DeathPathway.hit(player, target, squashed ? ENVOY_SQUASH : ENVOY_DAMAGE);
        if (target.isAlive()) Root.apply(target, Spells.holdLength(target, ENVOY_HOLD), RootRestriction.MOVE, RootRestriction.JUMP);
    }

    // =========================
    // Sealing
    // =========================

    static AbilityWheel.Result sealing(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, SEAL_RANGE);
        if (target == null) {
            Spells.tell(player, Component.literal("There is nothing in front of you to seal."));
            return AbilityWheel.Result.REFUSED;
        }
        boolean consul = DeathPathway.grown(player, DeathPathway.DEATH_CONSUL);
        int ticks = consul ? SEAL_TICKS_CONSUL : SEAL_TICKS;
        List<LivingEntity> sealed = consul ? Spells.enemiesAround(player, sl, target.position(), SEAL_AREA_CONSUL) : List.of(target);
        if (!sealed.contains(target)) sealed = new java.util.ArrayList<>(sealed);
        if (!sealed.contains(target)) sealed.add(target);
        for (LivingEntity one : sealed) {
            String tag = DeathPathwayFx.tagFor("sealing");
            Seal.apply(one, ticks);
            DeathPathwayFx.sealing(sl, one, ticks, tag);
            Later.run(sl, ticks, () -> DeathPathwayFx.sealingEnd(sl, one, tag));
        }
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Spirit Step
    // =========================

    static AbilityWheel.Result spiritStep(ServerPlayer player, ServerLevel sl) {
        if (!Teleport.canGo(player)) {
            Spells.tell(player, Component.literal("You cannot leave this place."));
            return AbilityWheel.Result.REFUSED;
        }
        Teleport.WallPass pass = Teleport.throughWall(player, sl, STEP_WALL);
        Vec3 to = pass != null ? pass.exit() : Spells.blinkSpot(player, sl, STEP_RANGE);
        if (to == null) {
            Spells.tell(player, Component.literal("The Spirit World shows you no way through."));
            return AbilityWheel.Result.REFUSED;
        }
        Vec3 from = player.position();
        if (!Teleport.of(player).fallGuard(40).go(sl, to)) return AbilityWheel.Result.REFUSED;
        DeathPathwayFx.spiritStep(sl, player, from, to);
        Concealment.hide(player, STEP_HIDDEN);
        return AbilityWheel.Result.DONE;
    }
}

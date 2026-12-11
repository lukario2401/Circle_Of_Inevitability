package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.bestiary.Bestiary;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.bestiary.Creature;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.bestiary.SideEffect;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.camera.DetachedCamera;
import net.lukario.circleofinevitability.combat.Countdown;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.Fallen;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.ritual.Worship;
import net.lukario.circleofinevitability.status.Dispel;
import net.lukario.circleofinevitability.status.FallGuard;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Invulnerable;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.UUID;

/**
 * Key 1, Dance (Dancer 9): Summoning Dance (dance again to expel the spirit), Borrowed Power, Enigmatic Dance, Wall of Spirituality, Memory Dance, Rhythm Step.
 * While you dance you see living things through walls (Rhythm Master).
 */
final class AngelOfRedemptionDance {

    private AngelOfRedemptionDance() {}

    // Summoning Dance: a spirit of the Bestiary possesses you and lends its power
    static final int SUMMON_SEQUENCE = AngelOfRedemption.DANCER;
    static final int SUMMON_COST = 10;                       // Sequence 9 holds 20
    static final int SUMMON_BLOOD = 2;                       // and 2 hearts of blood
    static final int SUMMON_DANCE = 3;                       // seconds of dancing
    static final double SUMMON_RANGE = 12, SUMMON_RANGE_CONTRACTEE = 16, SUMMON_RANGE_APPROPRIATOR = 24;
    static final int POSSESSION_SECONDS = 60;                // a spirit stays 60 s at Sequence 9...
    static final int POSSESSION_SECONDS_PER_SEQUENCE = 20;   // ...and 20 s more for every Sequence above (4 minutes at 0)
    static final float LINGER_CHANCE = 0.15f;                // a spirit lingers past its time
    static final int LINGER_TICKS = 200;
    static final float GUEST_CHANCE = 0.10f;                 // outside a Wall of Spirituality an unwanted guest answers too
    static final double DANCE_SIGHT = 16;                    // dancing, you see the living through walls

    // Enigmatic Dance
    static final int ENIGMA_SEQUENCE = AngelOfRedemption.DANCER;
    static final int ENIGMA_COST = 15;
    static final int ENIGMA_DANCE = 2;
    static final double ENIGMA_RADIUS = 8, ENIGMA_RADIUS_APPROPRIATOR = 12;
    static final int ENIGMA_TICKS = 200;
    static final int ENIGMA_FORGET = 40;
    static final int ALTAR_REACH = 6;                        // a Ritual Table this close makes it a prayer
    static final String CIRCLE_DEITY = "circle_of_inevitability:circle_of_inevitability";

    // Wall of Spirituality
    static final int WALL_SEQUENCE = AngelOfRedemption.DANCER;
    static final int WALL_COST = 5;
    static final double WALL_RADIUS = 3;
    static final int WALL_TICKS = 1200;
    static final String WALL = "eternal_aeon_spirit_wall";

    // Memory Dance
    static final int MEMORY_SEQUENCE = AngelOfRedemption.DANCER;
    static final double MEMORY_RANGE = 6;
    static final int MEMORY_AGE = 1200;                      // died in the last minute
    static final int MEMORY_DANCE = 2;
    static final double KILLER_RANGE = 48;
    static final int KILLER_GLOW = 200;

    // Rhythm Step
    static final int STEP_SEQUENCE = AngelOfRedemption.DANCER;
    static final int STEP_COST = 5;
    static final double STEP_BLOCKS = 4, STEP_BLOCKS_APPROPRIATOR = 6;
    static final int STEP_UNTOUCHABLE = 6;
    static final double STEP_SCARES = 8;                     // Fate Appropriator: villagers this close flee your shadow

    // Saved on the player
    static final String POSSESSED = "eternal_aeon_possessed";               // the creature's key
    static final String POSSESSED_NAME = "eternal_aeon_possessed_name";
    static final String POSSESSED_UNTIL = "eternal_aeon_possessed_until";
    static final String POSSESSED_FROM = "eternal_aeon_possessed_from";     // the mob it came out of (a Beyonder's)
    static final String LINGERED = "eternal_aeon_possessed_lingered";
    static final String DANCING = "eternal_aeon_dancing_until";
    static final String SPIRIT_TAG = "eternal_aeon_spirit";

    static {
        Fallen.KEEP_TICKS = Math.max(Fallen.KEEP_TICKS, MEMORY_AGE);
    }

    // =========================
    // Summoning Dance
    // =========================

    static AbilityWheel.Result summoningDance(ServerPlayer player, ServerLevel sl) {
        if (possessing(player) != null) {                                    // dance again: the spirit is expelled
            expel(player, sl);
            return AbilityWheel.Result.FREE;
        }
        if (Countdown.isRunning(player)) return busy(player);
        if (!Spells.payBlood(player, SUMMON_BLOOD * 2f, 0f)) {
            Spells.tell(player, Component.literal("You have no blood to spare for the dance."));
            return AbilityWheel.Result.REFUSED;
        }
        dance(player, sl, SUMMON_DANCE, "summoning_dance", () -> {
            Answer answered = answer(player, sl);
            if (answered == null) {
                AngelOfRedemptionFx.spiritSwirl(sl, player.position().add(0, 1, 0), 4, 2.5, false);
                Spells.tell(player, Component.literal("No spirit answers your dance."));
                return;
            }
            possess(player, sl, answered.creature(), answered.from());
            if (!Zone.covers(player, WALL, player.position()) && player.getRandom().nextFloat() < GUEST_CHANCE) unwantedGuest(player, sl);
        });
        return AbilityWheel.Result.DONE;
    }

    /** What answers: the creature and the body its spirit came out of (null for a wandering spirit). */
    record Answer(Creature creature, LivingEntity from) {}

    /** The nearest creature within reach whose spirit can come; if none, a wandering spirit of your reach. */
    static Answer answer(ServerPlayer player, ServerLevel sl) {
        int own = AngelOfRedemption.sequenceOf(player);
        double range = Beyonder.hasSequence(player, AngelOfRedemption.FATE_APPROPRIATOR) ? SUMMON_RANGE_APPROPRIATOR
                : Beyonder.hasSequence(player, AngelOfRedemption.CONTRACTEE) ? SUMMON_RANGE_CONTRACTEE : SUMMON_RANGE;
        List<LivingEntity> near = sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range),
                e -> e != player && e.isAlive() && !(e instanceof Player) && e.distanceTo(player) <= range);
        near.sort(java.util.Comparator.comparingDouble(player::distanceToSqr));
        for (LivingEntity body : near) {
            if (BeyonderMobs.isBeyonder(body) && !willAnswer(player, body)) continue;
            Creature creature = Bestiary.of(body, player.getRandom());
            if (creature != null && reaches(own, creature.status())) return new Answer(creature, body);
        }
        List<Creature> wandering = new ArrayList<>();
        for (Creature creature : Bestiary.all()) if (reaches(own, creature.status())) wandering.add(creature);
        return wandering.isEmpty() ? null : new Answer(wandering.get(player.getRandom().nextInt(wandering.size())), null);
    }

    /** A creature at most one Sequence stronger than you answers. */
    static boolean reaches(int ownSequence, int status) {
        return status >= ownSequence - 1;
    }

    /** A Beyonder mob answers only below half health, or when it is not fighting you. */
    static boolean willAnswer(Player player, LivingEntity mob) {
        return mob.getHealth() < mob.getMaxHealth() / 2 || !(mob instanceof Mob m) || m.getTarget() != player;
    }

    /** The spirit comes in: its power and its side effect are yours for a while. */
    static void possess(ServerPlayer player, ServerLevel sl, Creature creature, LivingEntity from) {
        endPossession(player, sl, false);
        var data = player.getPersistentData();
        int ticks = possessionTicks(player);
        data.putString(POSSESSED, creature.key());
        data.putString(POSSESSED_NAME, creature.name());
        data.putLong(POSSESSED_UNTIL, sl.getGameTime() + ticks);
        data.remove(LINGERED);
        if (from != null) data.putString(POSSESSED_FROM, from.getStringUUID());
        else data.remove(POSSESSED_FROM);
        creature.possession().start(player, sl);
        Vec3 source = from != null ? from.position().add(0, from.getBbHeight() / 2, 0) : player.position().add(Spells.flatLook(player).scale(3)).add(0, 1, 0);
        AngelOfRedemptionFx.flash(sl, AngelOfRedemptionFx.THORN_SIGIL, source, player.getYRot(), AngelOfRedemptionFx.SLATE_LIGHT, 0.6f, 16);
        AngelOfRedemptionFx.wear(sl, player, AngelOfRedemptionFx.DANCE_SPIRIT.scale(0.9f).fade(8, 10), new Vec3(0, 0.1, 0), ticks, SPIRIT_TAG);
        possessionLook(sl, player, source);
        Spells.tell(player, Component.literal("The spirit of " + article(creature.name()) + " possesses you: " + creature.power().name()
                + " for " + ticks / 20 + " seconds. Side effect: " + creature.possession().words() + "."));
    }

    /** How long a summoned spirit stays in this player: longer the higher their Sequence. */
    static int possessionTicks(Player player) {
        int above = Beyonder.WEAKEST_SEQUENCE - AngelOfRedemption.sequenceOf(player);
        return 20 * (POSSESSION_SECONDS + POSSESSION_SECONDS_PER_SEQUENCE * Math.max(0, above));
    }

    /** Dancing again drives the spirit out, even one that would not leave. */
    static void expel(ServerPlayer player, ServerLevel sl) {
        AngelOfRedemptionFx.flash(sl, AngelOfRedemptionFx.THORN_SIGIL, player.position().add(0, player.getBbHeight() / 2, 0),
                player.getYRot(), AngelOfRedemptionFx.SLATE_LIGHT, 0.6f, 16);
        leavingLook(sl, player, 1f);
        String name = player.getPersistentData().getStringOr(POSSESSED_NAME, "the spirit");
        endPossession(player, sl, false);
        Spells.tell(player, Component.literal("You dance the spirit of " + article(name) + " out of you."));
    }

    /** Borrowed Power: casts the power of the spirit in you (it has its own cost). */
    static AbilityWheel.Result borrowedPower(ServerPlayer player, ServerLevel sl) {
        Creature spirit = possessing(player);
        if (spirit == null) {
            Spells.tell(player, Component.literal("No spirit is in you. Summon one with the Summoning Dance first."));
            return AbilityWheel.Result.REFUSED;
        }
        return castBorrowed(player, sl, spirit);
    }

    /** The creature possessing this player now, or null. */
    static Creature possessing(Player player) {
        String key = player.getPersistentData().getStringOr(POSSESSED, "");
        if (key.isEmpty() || player.getPersistentData().getLongOr(POSSESSED_UNTIL, 0L) <= player.level().getGameTime()) return null;
        return Bestiary.byKey(key);
    }

    static boolean possessed(ServerPlayer player) {
        return possessing(player) != null;
    }

    /** The name of the spirit in you ("Enderman"), or "". */
    static String possessedName(Player player) {
        return possessing(player) == null ? "" : player.getPersistentData().getStringOr(POSSESSED_NAME, "");
    }

    /** The mob a Beyonder spirit came out of, if it is still around. */
    static LivingEntity possessedFrom(ServerPlayer player, ServerLevel sl) {
        String id = player.getPersistentData().getStringOr(POSSESSED_FROM, "");
        if (id.isEmpty()) return null;
        try {
            return sl.getEntity(UUID.fromString(id)) instanceof LivingEntity living ? living : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** While possessed, Borrowed Power casts the spirit's power at its own cost. */
    static AbilityWheel.Result castBorrowed(ServerPlayer player, ServerLevel sl, Creature spirit) {
        if (!AngelOfRedemptionContracts.castPower(player, sl, spirit.power(), spirit.status(), spirit.name()))
            return AbilityWheel.Result.REFUSED;
        borrowedLook(sl, player);
        return AbilityWheel.Result.DONE;                                    // DONE: free (.free), but it counts as a bead
    }

    /** The spirit leaves (time, a death, signing it). */
    static void endPossession(ServerPlayer player, ServerLevel sl, boolean tell) {
        var data = player.getPersistentData();
        String key = data.getStringOr(POSSESSED, "");
        if (key.isEmpty()) return;
        Creature creature = Bestiary.byKey(key);
        if (creature != null) creature.possession().end(player, sl);
        String name = data.getStringOr(POSSESSED_NAME, "the spirit");
        data.remove(POSSESSED);
        data.remove(POSSESSED_NAME);
        data.remove(POSSESSED_UNTIL);
        data.remove(POSSESSED_FROM);
        data.remove(LINGERED);
        AngelOfRedemptionFx.wear(sl, player, AngelOfRedemptionFx.DANCE_SPIRIT, Vec3.ZERO, 0, SPIRIT_TAG);
        if (tell) {
            leavingLook(sl, player, 0.6f);
            Spells.tell(player, Component.literal("The spirit of " + article(name) + " leaves you."));
        }
    }

    /** Danced outside a Wall of Spirituality, something unwanted answers too. */
    static void unwantedGuest(ServerPlayer player, ServerLevel sl) {
        var vex = EntityTypes.VEX.create(sl, EntitySpawnReason.MOB_SUMMONED);
        if (vex == null) return;
        Vec3 at = player.position().add(Spells.rightOf(player).scale(2)).add(0, 1.5, 0);
        vex.snapTo(at.x, at.y, at.z, player.getYRot(), 0f);
        vex.setLimitedLife(600);
        sl.addFreshEntity(vex);
        vex.setTarget(player);
        guestLook(sl, at);
        Spells.tell(player, Component.literal("Something else answered your dance."));
    }

    // =========================
    // Enigmatic Dance
    // =========================

    static AbilityWheel.Result enigmaticDance(ServerPlayer player, ServerLevel sl) {
        if (Countdown.isRunning(player)) return busy(player);
        float power = AngelOfRedemption.power(player, ENIGMA_SEQUENCE);
        dance(player, sl, ENIGMA_DANCE, null, () -> {
            double radius = Beyonder.hasSequence(player, AngelOfRedemption.FATE_APPROPRIATOR) ? ENIGMA_RADIUS_APPROPRIATOR : ENIGMA_RADIUS;
            int ticks = Math.round(ENIGMA_TICKS * power);
            AngelOfRedemptionFx.sigilOnChest(sl, player, 40, AngelOfRedemptionFx.tagFor("enigma"));
            AngelOfRedemptionFx.floor(sl, AngelOfRedemptionFx.DANCE_RING, player.position(), radius, AngelOfRedemptionFx.THORN_BLACK, 40, 2f, null);
            enigmaLook(sl, player, radius);
            for (LivingEntity enemy : Spells.enemiesAround(player, sl, player.position(), radius)) {
                if (!(enemy instanceof Mob mob) || !(mob instanceof net.minecraft.world.entity.monster.Enemy) && !spiritLike(mob)) continue;
                boolean unseen = mob.is(EntityTypeTags.UNDEAD) || spiritLike(mob);
                weakenedLook(sl, mob);
                mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, unseen ? 1 : 0));
                mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 0));
                Forgotten.apply(mob, player, ENIGMA_FORGET);
            }
            Altar.prayAtAltar(player);
        });
        return AbilityWheel.Result.DONE;
    }

    /** At a Ritual Table of the Circle of Inevitability, the dance is a prayer (friendship, as praying there). */
    private static final class Altar {
        static void prayAtAltar(ServerPlayer player) {
            if (!CIRCLE_DEITY.equals(Worship.deityOf(player))) return;
            var table = Worship.tableNear(player, ALTAR_REACH);
            if (table == null) return;
            boolean heard = Worship.prayFree(player, table);
            if (heard) prayerLook((ServerLevel) player.level(), player);
            Spells.tell(player, Component.literal(heard
                    ? "The Circle of Inevitability accepts your dance as a prayer."
                    : "The Circle has heard you already. Dance for it again later."));
        }
    }

    // =========================
    // Wall of Spirituality
    // =========================

    static AbilityWheel.Result wallOfSpirituality(ServerPlayer player, ServerLevel sl) {
        if (Zone.isOpen(player, WALL)) {
            Zone.close(player, WALL);
            return AbilityWheel.Result.FREE;
        }
        Vec3 ground = Spells.groundUnder(player, sl, player);
        if (ground == null) ground = player.position();
        int ticks = Math.round(WALL_TICKS * AngelOfRedemption.power(player, WALL_SEQUENCE));
        String tag = AngelOfRedemptionFx.tagFor("spirit_wall");
        Vec3 center = ground;
        AngelOfRedemptionFx.floor(sl, AngelOfRedemptionFx.SPIRIT_WALL_FLOOR, center, WALL_RADIUS, AngelOfRedemptionFx.SLATE_LIGHT, ticks, 0.5f, tag);
        net.lukario.circleofinevitability.particles.fx.ParticleShapes.model(sl, AngelOfRedemptionFx.SPIRIT_WALL
                .scale((float) (WALL_RADIUS * 2), 2f, (float) (WALL_RADIUS * 2)).lifetime(ticks).fade(10, 10).tag(tag), center, 0f, 0f, 0f);
        Zone.at(center, WALL_RADIUS).height(3).lasts(ticks).every(2)
                .affects(e -> e != player && spiritLike(e) && !Marionette.isMarionetteOf(e, player))
                .onInside((entity, inside) -> {
                    Spells.push(entity, center, 0.6, 0.1);
                    repelledLook(sl, entity);
                })
                .onEnd(() -> {
                    net.lukario.circleofinevitability.particles.fx.ParticleShapes.clearModels(sl, center, tag);
                    wallLook(sl, center, false);
                })
                .open(player, sl, WALL);
        wallLook(sl, center, true);
        return AbilityWheel.Result.DONE;
    }

    static boolean wallUp(ServerPlayer player) {
        return Zone.isOpen(player, WALL);
    }

    /** Spirits and summoned things: what a Wall of Spirituality keeps out and an Exorcism unmakes. */
    static boolean spiritLike(Entity entity) {
        return entity.getType() == EntityTypes.VEX || entity.getType() == EntityTypes.PHANTOM || entity.getType() == EntityTypes.ALLAY
                || Marionette.isSummoned(entity) || Dispel.isConjured(entity);
    }

    // =========================
    // Memory Dance
    // =========================

    /** One death a Memory Dance can read: a mob's from Fallen, or a player's (kept here). */
    record Memory(UUID id, String name, ResourceKey<Level> dimension, Vec3 where, long tick, UUID killer, String killerName,
                  Vec3 killedFrom, String cause, float eyeHeight) {}

    private static final LinkedList<Memory> PLAYER_DEATHS = new LinkedList<>();

    static AbilityWheel.Result memoryDance(ServerPlayer player, ServerLevel sl) {
        if (Countdown.isRunning(player)) return busy(player);
        Memory memory = memoryNear(player, sl);
        if (memory == null) {
            Spells.tell(player, Component.literal("Nothing has died here in the last minute."));
            return AbilityWheel.Result.REFUSED;
        }
        dance(player, sl, MEMORY_DANCE, "memory_dance", () -> remember(player, sl, memory));
        return AbilityWheel.Result.DONE;
    }

    static Memory memoryNear(ServerPlayer player, ServerLevel sl) {
        Memory best = null;
        for (Fallen.Body body : Fallen.near(sl, player.position(), MEMORY_RANGE, MEMORY_AGE)) {
            best = new Memory(body.id(), body.type().getDescription().getString(), body.dimension(), body.where(), body.tick(),
                    body.killer(), body.killerName(), body.killedFrom(), body.cause(), body.baby() ? 0.8f : 1.6f);
            break;
        }
        for (Memory death : PLAYER_DEATHS) {
            if (death.dimension() != sl.dimension() || sl.getGameTime() - death.tick() > MEMORY_AGE) continue;
            if (death.where().distanceTo(player.position()) > MEMORY_RANGE) continue;
            if (best == null || death.where().distanceTo(player.position()) < best.where().distanceTo(player.position())) best = death;
        }
        return best;
    }

    /** One memory at random: who killed it, what killed it, or its last sight. */
    static void remember(ServerPlayer player, ServerLevel sl, Memory memory) {
        AngelOfRedemptionFx.flash(sl, AngelOfRedemptionFx.MEMORY_GLIMPSE, memory.where().add(0, 1.2, 0), player.getYRot(), AngelOfRedemptionFx.SEPIA, 1.2f, 50);
        glimpseLook(sl, memory.where());
        int roll = player.getRandom().nextInt(memory.killer() != null ? 3 : 2);
        switch (roll) {
            case 0 -> {                                                     // what killed it
                Spells.tell(player, Component.literal("A memory of " + article(memory.name()) + ": " + memory.cause()));
            }
            case 1 -> {                                                     // its last sight
                Vec3 eye = memory.where().add(0, memory.eyeHeight(), 0);
                if (!DetachedCamera.active(player) && DetachedCamera.at(player, "eternal_aeon_memory", eye))
                    Spells.tell(player, Component.literal("You see through the eyes of " + article(memory.name()) + ", one last time."));
                else Spells.tell(player, Component.literal("A memory of " + article(memory.name()) + ": " + memory.cause()));
            }
            default -> {                                                    // who killed it
                Spells.tell(player, Component.literal("A memory of " + article(memory.name()) + ": " + memory.killerName() + " did this."));
                Entity killer = sl.getEntity(memory.killer());
                if (killer == null) killer = sl.getServer().getPlayerList().getPlayer(memory.killer());
                if (killer instanceof LivingEntity living && living.level() == sl && living.distanceTo(player) <= KILLER_RANGE)
                    living.addEffect(new MobEffectInstance(MobEffects.GLOWING, KILLER_GLOW, 0));
                if (memory.killedFrom() != null)
                    AngelOfRedemptionFx.fateLine(sl, memory.where().add(0, 0.8, 0), memory.killedFrom().add(0, 0.8, 0), 0.25f, AngelOfRedemptionFx.SEPIA, 100);
            }
        }
    }

    /** A player died: kept for a minute for the Memory Dance (Fallen leaves players out). */
    static void died(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer dead) || !(dead.level() instanceof ServerLevel sl)) return;
        Entity killer = event.getSource().getEntity();
        PLAYER_DEATHS.add(new Memory(dead.getUUID(), dead.getName().getString(), sl.dimension(), dead.position(), sl.getGameTime(),
                killer == null ? null : killer.getUUID(), killer == null ? "" : killer.getName().getString(),
                killer == null ? null : killer.position(), event.getSource().getLocalizedDeathMessage(dead).getString(), dead.getEyeHeight()));
        while (PLAYER_DEATHS.size() > 64 || (!PLAYER_DEATHS.isEmpty() && sl.getGameTime() - PLAYER_DEATHS.getFirst().tick() > MEMORY_AGE))
            PLAYER_DEATHS.removeFirst();
        if (possessing(dead) != null) endPossession(dead, sl, false);
    }

    // =========================
    // Rhythm Step
    // =========================

    static AbilityWheel.Result rhythmStep(ServerPlayer player, ServerLevel sl) {
        var input = player.getLastClientInput();
        Vec3 forward = Spells.flatLook(player), right = Spells.rightOf(player);
        Vec3 way = Vec3.ZERO;
        if (input.forward()) way = way.add(forward);
        if (input.backward()) way = way.subtract(forward);
        if (input.right()) way = way.add(right);
        if (input.left()) way = way.subtract(right);
        if (way.lengthSqr() < 1e-4) way = forward.scale(-1);
        way = way.normalize();
        boolean far = Beyonder.hasSequence(player, AngelOfRedemption.FATE_APPROPRIATOR);
        double blocks = far ? STEP_BLOCKS_APPROPRIATOR : STEP_BLOCKS;
        Vec3 from = player.position(), landing = null;
        for (double d = blocks; d >= 1; d -= 0.5) {
            Vec3 spot = from.add(way.scale(d));
            if (Spells.fits(player, sl, spot) && Spells.clearLine(player, sl, from.add(0, 0.5, 0), spot.add(0, 0.5, 0))) {
                landing = spot;
                break;
            }
        }
        if (landing == null) {
            Spells.tell(player, Component.literal("No room to step."));
            return AbilityWheel.Result.REFUSED;
        }
        player.teleportTo(landing.x, landing.y, landing.z);
        Invulnerable.grant(player, STEP_UNTOUCHABLE);
        FallGuard.protect(player, 60);
        AngelOfRedemptionFx.flash(sl, AngelOfRedemptionFx.THORN_SIGIL, from.add(0, 1, 0), player.getYRot(), AngelOfRedemptionFx.THORN_BLACK, 0.5f, 10);
        stepLook(sl, from, landing);
        if (far)                                                           // your shadow twists: villagers flee it
            for (AbstractVillager villager : sl.getEntitiesOfClass(AbstractVillager.class, player.getBoundingBox().inflate(STEP_SCARES)))
                Fear.apply(villager, player, 80);
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Dancing
    // =========================

    /** A dance: 'seconds' of it (the dance ring, the sigil, the living seen through walls), then 'done'. */
    static void dance(ServerPlayer player, ServerLevel sl, int seconds, Runnable done) {
        dance(player, sl, seconds, null, done);
    }

    /** The same, opening with one of the pathway's sounds ('song', or null for only the beat). */
    static void dance(ServerPlayer player, ServerLevel sl, int seconds, String song, Runnable done) {
        int ticks = seconds * 20;
        if (song != null) AngelOfRedemptionFx.sound(sl, player.position(), song, 1f, 1f);
        String tag = AngelOfRedemptionFx.tagFor("dance");
        Vec3 spot = player.position();
        player.getPersistentData().putLong(DANCING, sl.getGameTime() + ticks);
        AngelOfRedemptionFx.floor(sl, AngelOfRedemptionFx.DANCE_RING, spot, 1.6, AngelOfRedemptionFx.PATHWAY_COLOR, ticks + 10, 6f, tag);
        AngelOfRedemptionFx.sigilOnChest(sl, player, ticks + 10, tag + "_sigil");
        for (LivingEntity near : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(DANCE_SIGHT), e -> e != player && e.isAlive()))
            EntitySight.show(player, near, ticks + 20);
        Countdown.seconds(seconds).silent()
                .onTick(left -> beatLook(sl, player, left, ticks))
                .keepWhile(player::isAlive)
                .onFinish(() -> {
                    player.getPersistentData().remove(DANCING);
                    done.run();
                })
                .onCancel(() -> {
                    player.getPersistentData().remove(DANCING);
                    net.lukario.circleofinevitability.particles.fx.ParticleShapes.clearModels(sl, spot, tag);
                    Spells.tell(player, Component.literal("Your dance was broken."));
                })
                .start(player);
    }

    static boolean dancing(Player player) {
        return player.getPersistentData().getLongOr(DANCING, 0L) > player.level().getGameTime();
    }

    private static AbilityWheel.Result busy(ServerPlayer player) {
        Spells.tell(player, Component.literal("You are already in the middle of a rite."));
        return AbilityWheel.Result.REFUSED;
    }

    // =========================
    // Ticks and events
    // =========================

    static void tick(ServerPlayer player, ServerLevel sl) {}

    /** Once a second: the possessing spirit's side effect, and its leaving. */
    static void secondTick(ServerPlayer player, ServerLevel sl) {
        var data = player.getPersistentData();
        String key = data.getStringOr(POSSESSED, "");
        if (key.isEmpty()) return;
        Creature creature = Bestiary.byKey(key);
        if (creature == null) {
            endPossession(player, sl, false);
            return;
        }
        if (data.getLongOr(POSSESSED_UNTIL, 0L) > sl.getGameTime()) {
            creature.possession().second(player, sl);
            return;
        }
        if (!data.getBooleanOr(LINGERED, false) && player.getRandom().nextFloat() < LINGER_CHANCE) {
            data.putBoolean(LINGERED, true);
            data.putLong(POSSESSED_UNTIL, sl.getGameTime() + LINGER_TICKS);
            Spells.tell(player, Component.literal("The spirit of " + article(creature.name()) + " will not leave yet."));
            return;
        }
        endPossession(player, sl, true);
    }

    static void hurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Creature spirit = possessing(player);
        if (spirit != null && spirit.possession() == SideEffect.SLOW_WHEN_HIT)
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0));
    }

    /** "an Enderman", "a Bat". */
    static String article(String name) {
        if (name.isEmpty()) return name;
        return ("AEIOU".indexOf(Character.toUpperCase(name.charAt(0))) >= 0 ? "an " : "a ") + name;
    }

    static String summonDescription(ServerPlayer player) {
        int seconds = (player == null ? 20 * POSSESSION_SECONDS : possessionTicks(player)) / 20;
        String base = "Dance for 3 seconds (and 2 hearts of blood) and let a nearby creature's spirit possess you: you gain its power for "
                + seconds + " seconds (longer the higher your Sequence). Cast it with Borrowed Power. "
                + "Some spirits bring side effects, and some will not leave on their own. Dance again to expel the spirit.";
        if (player == null) return base;
        Creature spirit = possessing(player);
        if (spirit == null) return base;
        return "The spirit of " + article(player.getPersistentData().getStringOr(POSSESSED_NAME, spirit.name()))
                + " is in you: picking this dances it out of you.";
    }

    static String borrowedDescription(ServerPlayer player) {
        Creature spirit = player == null ? null : possessing(player);
        if (spirit == null) return "Cast the power of the spirit your Summoning Dance put in you. No spirit is in you now.";
        return "Cast " + spirit.power().name() + ", the power of the spirit of "
                + article(player.getPersistentData().getStringOr(POSSESSED_NAME, spirit.name())) + " in you. " + spirit.power().description();
    }

    static void clearState(Player player) {
        if (player instanceof ServerPlayer serverPlayer && player.level() instanceof ServerLevel sl) endPossession(serverPlayer, sl, false);
        player.getPersistentData().remove(DANCING);
    }
    // =========================
    // Looks and sounds (particles in AngelOfRedemptionFx, sounds in sounds/eternal_aeon/)
    // =========================

    /** One tick of a dance: ankle bells and motes on the beat, a drum every half second that quickens to the end. */
    static void beatLook(ServerLevel sl, ServerPlayer player, int left, int ticks) {
        if (left % 5 == 0) {
            AngelOfRedemptionFx.bells(sl, player.position().add(0, 0.2, 0), 2, 0.35);
            double a = left * 0.7;
            ParticleShapes.spawn(sl, AngelOfRedemptionFx.MOTE, player.position().add(Math.cos(a) * 0.9, 0.3, Math.sin(a) * 0.9),
                    new Vec3(-Math.sin(a) * 0.05, 0.06, Math.cos(a) * 0.05));
        }
        if (left % 10 == 0)
            AngelOfRedemptionFx.sound(sl, player.position(), "dance_beat", 0.6f, 0.9f + 0.25f * (1f - left / (float) ticks));
    }

    /** A spirit drawn out of where it was and into the dancer. */
    static void possessionLook(ServerLevel sl, ServerPlayer player, Vec3 source) {
        Vec3 chest = AngelOfRedemption.chest(player);
        AngelOfRedemptionFx.fateStream(sl, source, chest, AngelOfRedemptionFx.SLATE_LIGHT, 5);
        AngelOfRedemptionFx.spiritSwirl(sl, chest, 8, 2.2, true);
        AngelOfRedemptionFx.sound(sl, player.position(), "possession", 1f, 1f);
    }

    /** The spirit going out of the dancer (expelled, or leaving by itself, quieter). */
    static void leavingLook(ServerLevel sl, ServerPlayer player, float volume) {
        AngelOfRedemptionFx.spiritSwirl(sl, AngelOfRedemption.chest(player), 6, 2.5, false);
        AngelOfRedemptionFx.sound(sl, player.position(), "expel", volume, 1f);
    }

    /** A borrowed power flaring through the body (the creature's own sound plays too). */
    static void borrowedLook(ServerLevel sl, ServerPlayer player) {
        Vec3 chest = AngelOfRedemption.chest(player);
        ParticleShapes.burst(sl, AngelOfRedemptionFx.SPIRIT, chest, 4, 0.04, 0.1);
        AngelOfRedemptionFx.motes(sl, AngelOfRedemptionFx.MOTE, chest, 8, 0.4, 0.06);
        AngelOfRedemptionFx.sound(sl, player.position(), "borrowed_power", 0.7f, 1f);
    }

    /** Something unwanted came with the dance. */
    static void guestLook(ServerLevel sl, Vec3 at) {
        AngelOfRedemptionFx.cracks(sl, at, AngelOfRedemptionFx.MISFORTUNE_RED, 5, 0.6);
        AngelOfRedemptionFx.motes(sl, AngelOfRedemptionFx.ASH, at, 12, 0.5, 0.03);
        AngelOfRedemptionFx.sound(sl, at, "unwanted_guest", 1f, 1f);
    }

    /** The Enigmatic Dance lands: thorns thrown out over the whole ring. */
    static void enigmaLook(ServerLevel sl, ServerPlayer player, double radius) {
        Vec3 ground = player.position().add(0, 0.3, 0);
        ParticleShapes.ring(sl, AngelOfRedemptionFx.THORN.gravity(0.05f).lifetime(Math.max(14, (int) (radius * 3))), ground, 0.8,
                28, radius / Math.max(14, radius * 3));
        AngelOfRedemptionFx.thornBurst(sl, AngelOfRedemption.chest(player), 10, 0.25);
        AngelOfRedemptionFx.sound(sl, player.position(), "enigmatic_dance", 1f, 1f);
    }

    /** A hostile creature the Enigmatic Dance weakens. */
    static void weakenedLook(ServerLevel sl, LivingEntity mob) {
        ParticleShapes.spawn(sl, AngelOfRedemptionFx.SIGIL.color(AngelOfRedemptionFx.PATHWAY_COLOR), AngelOfRedemption.chest(mob));
        AngelOfRedemptionFx.motes(sl, AngelOfRedemptionFx.THORN, mob.position().add(0, mob.getBbHeight() * 0.8, 0), 3, 0.3, 0.05);
    }

    /** The dance accepted as a prayer at a Circle altar. */
    static void prayerLook(ServerLevel sl, ServerPlayer player) {
        AngelOfRedemptionFx.holyColumn(sl, player.position(), 0.8, 3, 14);
        AngelOfRedemptionFx.petals(sl, player.position(), 1.5, 2.5, 10);
        AngelOfRedemptionFx.sound(sl, player.position(), "altar_prayer", 1f, 1f);
    }

    /** The Spirit Wall rising (or falling), a ring of spirit light round its edge. */
    static void wallLook(ServerLevel sl, Vec3 center, boolean rising) {
        for (int i = 0; i < 32; i++) {
            double a = Math.PI * 2 * i / 32;
            Vec3 at = center.add(Math.cos(a) * WALL_RADIUS, rising ? 0.2 : 1.6, Math.sin(a) * WALL_RADIUS);
            ParticleShapes.spawn(sl, i % 4 == 0 ? AngelOfRedemptionFx.SPIRIT : AngelOfRedemptionFx.MOTE, at,
                    new Vec3(0, rising ? 0.09 : -0.05, 0));
        }
        AngelOfRedemptionFx.sound(sl, center, rising ? "spirit_wall" : "spirit_wall_end", 0.9f, 1f);
    }

    private static final String REPELLED_AT = "eternal_aeon_repelled_at";

    /** A spirit turned back at the Spirit Wall (at most once a second each). */
    static void repelledLook(ServerLevel sl, Entity entity) {
        long now = sl.getGameTime();
        if (now - entity.getPersistentData().getLongOr(REPELLED_AT, 0L) < 20) return;
        entity.getPersistentData().putLong(REPELLED_AT, now);
        Vec3 at = entity.position().add(0, entity.getBbHeight() * 0.5, 0);
        ParticleShapes.spawn(sl, AngelOfRedemptionFx.RIPPLE, at);
        AngelOfRedemptionFx.motes(sl, AngelOfRedemptionFx.MOTE, at, 6, 0.3, 0.06);
        AngelOfRedemptionFx.sound(sl, at, "spirit_repelled", 0.8f, 1f);
    }

    /** The memory shows itself where the creature died. */
    static void glimpseLook(ServerLevel sl, Vec3 where) {
        AngelOfRedemptionFx.memories(sl, where.add(0, 1, 0), 10, 0.6);
        AngelOfRedemptionFx.sound(sl, where, "memory_glimpse", 1f, 1f);
    }

    /** Rhythm Step: the dancer's afterimage left behind, bells where they land. */
    static void stepLook(ServerLevel sl, Vec3 from, Vec3 landing) {
        AngelOfRedemptionFx.motes(sl, AngelOfRedemptionFx.MOTE.color(AngelOfRedemptionFx.PATHWAY_COLOR), from.add(0, 1, 0), 12, 0.35, 0.03);
        AngelOfRedemptionFx.fateStream(sl, from.add(0, 0.3, 0), landing.add(0, 0.3, 0), AngelOfRedemptionFx.SLATE_LIGHT, 3);
        AngelOfRedemptionFx.bells(sl, landing.add(0, 0.2, 0), 4, 0.3);
        ParticleShapes.spawn(sl, AngelOfRedemptionFx.RIPPLE.color(AngelOfRedemptionFx.PATHWAY_COLOR), landing.add(0, 0.1, 0));
        AngelOfRedemptionFx.sound(sl, landing, "rhythm_step", 1f, 1f);
    }
}

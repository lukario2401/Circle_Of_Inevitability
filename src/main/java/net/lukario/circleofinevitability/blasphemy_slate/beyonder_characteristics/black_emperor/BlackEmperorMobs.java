package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Enclosure;
import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PassedOn;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Construct;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Beyonder mobs of the Black Emperor Pathway. All of them have one habit: they say the rule out loud before they use it, on a slip of
 * paper over their head, and the rule always has a gap. The gap is how you beat them.
 *
 *   9  "After you."                   waits for your blow and hands it back        strike right after it has objected
 *   8  "Let us settle this."          a Trial by Combat                            do more damage than it does
 *   7  "A small gift."                an emerald at your feet, your blows are weak throw something better back
 *   6  "The door is closed."          nobody leaves, and your attacks go wrong     stay close to it: it knows the way out
 *   5  "Nothing is wrong with you."   your Disorder climbs                         step out of its reach
 *   4  "One blow."                    1.5 seconds, then a magnified blow           step aside
 *   3  "Have a seat first."           whoever is weaker sits, then a Frenzy        strike it by hand
 *   2  "I have time."                 Entropy, and it is slow                      be quick, or leave
 *   1  "That one is me."              a pig with a tiny crown takes its place      find the pig
 *   0  "The Emperor does not die."    rises from a sarcophagus, laws in pairs      break the sarcophagus first
 *
 * One more: a says(...) line with its own rule and its own gap. The slip is the model "say_<slip>" (none is needed).
 */
public final class BlackEmperorMobs {

    static final int SPEAKS = 40, WAITS = 100, OPEN = 60, LIFTS = 30, PIG = 600, RISES = 40, BESIDE = 4;
    static final double DOOR = 9, AFFECTS = 16, BLOW_REACH = 7;
    static final float OPENING = 1.5f, THROUGH_PIG = .1f, PIG_SHARE = .3f, RISEN = .5f, STONE = .06f;
    private static final String ENCLOSURE = "black_emperor_mob_door", PIG_TAG = "black_emperor_pig", TOMB = "black_emperor_mob_tomb", BROKEN = "black_emperor_tomb_broken";
    /** Those who wait for your blow, and those who have just objected: until when. */
    private static final Map<UUID, Long> WAITING = new HashMap<>(), OPENED = new HashMap<>();
    /** The pig that is somebody (pig to mob). */
    private static final Map<UUID, Mob> PIGS = new HashMap<>();

    private BlackEmperorMobs() {}

    /** Says its rule first, and does it half a second later. */
    private static MobAbility says(int key, boolean sneak, String entry, String name, int sequence, int cooldown, double range, String slip, MobAbility.Cast cast) {
        return MobKit.ability(BlackEmperorPathway.PATHWAY, key, sneak, name, sequence, cooldown, range).entry(entry).sight().cast((mob, target, sl) -> {
            MobSpells.face(mob, target);
            if (BlackEmperorModels.entry("say_" + slip) != null)
                BlackEmperorFx.on(sl, BlackEmperorModels.of("say_" + slip).glow().lifetime(SPEAKS).fade(3, 8), mob, .5, target);
            BlackEmperorSounds.play(sl, mob.position(), BlackEmperorSounds.THROAT, 1f, 1f);
            Later.run(sl, 10, () -> { if (MobSpells.casterStillHere(mob, sl) && target.isAlive() && target.level() == sl) cast.run(mob, target, sl); });
            return true;
        });
    }

    /** MobAbilities calls this once. */
    public static void register() {
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAutoKit.handMadeOnly(BlackEmperorPathway.PATHWAY);
        MobAbilities.register(says(1, false, "", "After You", 9, 240, 12, "after_you", BlackEmperorMobs::afterYou).when((mob, target, sl) -> !isWaiting(mob)));
        MobAbilities.register(says(2, false, "", "Trial by Combat", 8, 700, 10, "settle", BlackEmperorMobs::settles)
                .when((mob, target, sl) -> Trial.of(mob) == null && Trial.of(target) == null));
        MobAbilities.register(says(3, false, "", "A Small Gift", 7, 500, 14, "gift", BlackEmperorMobs::gives)
                .when((mob, target, sl) -> !Bribes.has(target, mob, null)));
        MobAbilities.register(says(4, false, "", "Distort", 6, 200, 16, "door", (mob, target, sl) -> {
            Distortions.begin(mob, target, sl);
            return true;
        }).when((mob, target, sl) -> Distortions.of(target) == null && !OnGuard.against(target, "distort")));
        MobAbilities.register(says(4, true, "", "Closed Door", 6, 700, 8, "door", BlackEmperorMobs::closes).when((mob, target, sl) -> !Enclosure.holds(target)));
        MobAbilities.register(says(5, false, "", "Nothing Is Wrong With You", 5, 400, AFFECTS, "nothing_wrong", BlackEmperorMobs::nothingIsWrong));
        MobAbilities.register(MobKit.ability(BlackEmperorPathway.PATHWAY, 5, true, "A Few Steps", 5, 100, 40).sight()
                .when((mob, target, sl) -> mob.distanceTo(target) > 9).cast(BlackEmperorMobs::steps));
        MobAbilities.register(says(6, false, "", "Magnified Blow", 4, 200, 6, "one_blow", BlackEmperorMobs::oneBlow));
        MobAbilities.register(says(6, true, "", "Have a Seat", 3, 600, 16, "seat", BlackEmperorMobs::haveASeat));
        MobAbilities.register(says(7, false, "time", "I Have Time", 2, 500, 24, "time", BlackEmperorMobs::hasTime));
        MobAbilities.register(says(7, false, "me", "That One Is Me", 1, 1400, 32, "me", BlackEmperorMobs::isAPig).when((mob, target, sl) -> !PIGS.containsValue(mob)));
        MobAbilities.register(says(7, false, "emperor", "The Emperor Does Not Die", 0, 200, 0, "emperor", BlackEmperorMobs::buries)
                .when((mob, target, sl) -> tomb(mob) == null && !mob.getPersistentData().getBooleanOr(BROKEN, false)).weight(40));
        MobAbilities.register(says(7, false, "laws", "Order Hell", 0, 900, 12, "nothing", (mob, target, sl) -> {
            LawPairs.opens(mob, sl, 12, 480);
            return true;
        }).when((mob, target, sl) -> mob.getHealth() < mob.getMaxHealth() / 2 && !LawPairs.isOpen(mob)).weight(20));
    }

    // ---------- 9: after you ----------

    static boolean isWaiting(LivingEntity mob) { return !WAITING.isEmpty() && WAITING.getOrDefault(mob.getUUID(), 0L) > mob.level().getGameTime(); }

    static boolean afterYou(Mob mob, LivingEntity target, ServerLevel sl) {
        WAITING.put(mob.getUUID(), sl.getGameTime() + WAITS);
        BlackEmperorFx.on(sl, BlackEmperorFx.run("after_you", 24), mob, -mob.getBbHeight() * .6, target);
        Later.repeat(sl, 1, WAITS, tick -> {
            if (!isWaiting(mob) || !mob.isAlive() || !target.isAlive()) return false;
            mob.getNavigation().stop();
            mob.getLookControl().setLookAt(target);
            return true;
        });
        return true;
    }

    /** It objects, and the blow comes back. True: it did not land. */
    private static boolean objects(Mob mob, LivingEntity attacker, float amount, ServerLevel sl) {
        if (!isWaiting(mob)) return false;
        WAITING.remove(mob.getUUID());
        BlackEmperorFx.on(sl, BlackEmperorFx.still("objection", 0, 20), mob, .5, attacker);
        Spells.sound(sl, mob.position(), SoundEvents.BELL_BLOCK, 1f, 1.5f);
        float back = Math.min(amount, MobKit.damage(Math.max(0, BlackEmperorPathway.sequenceOf(mob))) * 2);
        Later.run(sl, 8, () -> {
            if (!MobSpells.casterStillHere(mob, sl) || !attacker.isAlive() || attacker.level() != sl) return;
            BlackEmperorFx.on(sl, BlackEmperorFx.run("paper_fist", 14), attacker, -attacker.getBbHeight() * .5, mob);
            PassedOn.run(() -> MobSpells.strike(mob, attacker, back));
        });
        OPENED.put(mob.getUUID(), sl.getGameTime() + OPEN);
        return true;
    }

    // ---------- 8: let us settle this ----------

    static boolean settles(Mob mob, LivingEntity target, ServerLevel sl) {
        if (Trial.of(mob) != null || Trial.of(target) != null) return false;
        Trial.begins(mob, target, sl);
        mob.setTarget(target);
        MobKit.effect(mob, MobEffects.SPEED, Trial.LASTS, 0);
        return true;
    }

    // ---------- 7: a small gift ----------

    static boolean gives(Mob mob, LivingEntity target, ServerLevel sl) {
        ItemEntity emerald = new ItemEntity(sl, mob.getX(), mob.getEyeY(), mob.getZ(), new ItemStack(Items.EMERALD));
        emerald.setDeltaMovement(target.position().subtract(emerald.position()).scale(.09).add(0, .22, 0));
        emerald.setPickUpDelay(20);
        sl.addFreshEntity(emerald);
        BlackEmperorSounds.play(sl, mob.position(), BlackEmperorSounds.COIN, 1f, 1f);
        Later.run(sl, 14, () -> {
            if (!MobSpells.casterStillHere(mob, sl) || !target.isAlive() || target.level() != sl) return;
            BlackEmperorFx.at(sl, BlackEmperorFx.run("gift_lands", 16), target.position(), mob.getYRot());
            Bribes.take(mob, target, Bribes.WEAKEN, 300, net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ItemWorth.worth(new ItemStack(Items.EMERALD)), sl);
            if (target instanceof ServerPlayer player) player.sendOverlayMessage(Component.literal("You took it. Throw something better at its feet to be free of it."));
            Later.repeat(sl, 20, 300, tick -> {
                if (!mob.isAlive() || !target.isAlive() || !Bribes.has(target, mob, Bribes.WEAKEN)) return false;
                DisorderMeter.add(mob, target, 1);
                return true;
            });
        });
        return true;
    }

    // ---------- 6: the door is closed ----------

    /** Whoever keeps close to it walks out with it. */
    static boolean closes(Mob mob, LivingEntity target, ServerLevel sl) {
        Vec3 middle = Spells.groundAt(mob, sl, mob.position().add(target.position()).scale(.5));
        BlackEmperorSounds.play(sl, middle, BlackEmperorSounds.DOOR, 1.4f, .9f);
        Enclosure.at(middle, DOOR).lasts(200).every(40).keeps(one -> Spells.isEnemy(mob, one) && one.distanceTo(mob) > BESIDE)
                .onPulse(left -> {
                    for (int k = 0; k < 10; k++) {
                        double turn = Math.PI * 2 * k / 10;
                        Vec3 at = middle.add(Math.cos(turn) * DOOR, 0, Math.sin(turn) * DOOR);
                        BlackEmperorFx.at(sl, BlackEmperorModels.of("door_wall").glow().seeThrough().lifetime(41).fade(3, 3).key(0, ModelFx.pose().frame(2)), at, (float) Math.toDegrees(turn) + 90);
                    }
                })
                .onLoop((one, from, to) -> { if (one instanceof ServerPlayer player) player.sendOverlayMessage(Component.literal("The door is closed. It knows the way out.")); })
                .open(mob, sl, ENCLOSURE);
        // after four seconds it goes for a walk, and comes back
        Vec3 out = middle.add(mob.position().subtract(target.position()).multiply(1, 0, 1).normalize().scale(DOOR + 5));
        Later.repeat(sl, 5, 70, tick -> {
            if (!MobSpells.casterStillHere(mob, sl) || !Enclosure.isOpen(mob, ENCLOSURE)) return false;
            if (tick > 15) mob.getNavigation().moveTo(out.x, out.y, out.z, 1.1);
            return true;
        });
        return true;
    }

    // ---------- 5: nothing is wrong with you ----------

    static boolean nothingIsWrong(Mob mob, LivingEntity target, ServerLevel sl) {
        Later.repeat(sl, 20, 200, tick -> {
            if (!MobSpells.casterStillHere(mob, sl) || !target.isAlive() || target.level() != sl) return false;
            if (mob.distanceTo(target) > AFFECTS) return true;                 // out of its reach: nothing climbs
            DisorderMeter.add(mob, target, 2);
            BlackEmperorFx.on(sl, BlackEmperorModels.of("disorder_seed").glow().lifetime(20).fade(2, 4).key(0, ModelFx.pose().frame(tick / 20 % 3)), target, .3, mob);
            return true;
        });
        return true;
    }

    static boolean steps(Mob mob, LivingEntity target, ServerLevel sl) {
        Vec3 to = Teleport.standNear(mob, sl, target.position().subtract(Spells.flatLook(target).scale(2.5)), 3), from = mob.position();
        if (to == null) return false;
        for (int k = 1; k <= 3; k++) {
            Vec3 at = from.lerp(to, k / 4.0);
            Later.run(sl, k * 2, () -> BlackEmperorFx.at(sl, BlackEmperorFx.run("step_stone", 20), Spells.groundAt(mob, sl, at), mob.getYRot()));
        }
        return MobSpells.stepTo(mob, sl, to);
    }

    // ---------- 4: one blow ----------

    /** It strikes where you stood when it lifted its arm. */
    static boolean oneBlow(Mob mob, LivingEntity target, ServerLevel sl) {
        Vec3 from = mob.position(), way = target.position().subtract(from).multiply(1, 0, 1).normalize();
        Root.applyOwned(mob, "black_emperor_one_blow", LIFTS + 5, EnumSet.of(RootRestriction.MOVE, RootRestriction.ATTACK));
        BlackEmperorFx.on(sl, BlackEmperorModels.of("magnifier").glow().lifetime(LIFTS).fade(4, 2), mob, .3, target);
        BlackEmperorFx.at(sl, BlackEmperorModels.of("grip").glow().lifetime(LIFTS).fade(4, 4).key(0, ModelFx.pose().frame(0)), from.add(way.scale(4)), Spells.yawOf(way));
        Spells.sound(sl, from, SoundEvents.BEACON_POWER_SELECT, 1.2f, .5f);
        boolean floats = !mob.isNoGravity();
        if (floats) mob.setNoGravity(true);
        Later.repeat(sl, 1, LIFTS, tick -> {
            if (!mob.isAlive()) return false;
            mob.setDeltaMovement(0, tick < 12 ? .1 : 0, 0);
            mob.setYRot(Spells.yawOf(way));
            return true;
        }, () -> {
            if (floats) mob.setNoGravity(false);
            Root.removeOwned(mob, "black_emperor_one_blow");
            if (!MobSpells.casterStillHere(mob, sl) || Root.has(mob, RootRestriction.ATTACK)) return;
            BlackEmperorFx.at(sl, BlackEmperorFx.run("impact", 16), from.add(way.scale(4)), Spells.yawOf(way));
            Spells.sound(sl, from, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.4f, .6f);
            float damage = MobKit.damage(Math.max(0, BlackEmperorPathway.sequenceOf(mob))) * 2.5f;
            for (LivingEntity one : MobSpells.enemiesOnLine(mob, sl, from.add(0, 1, 0), from.add(way.scale(BLOW_REACH)).add(0, 1, 0), 1.2)) {
                MobSpells.strike(mob, one, damage);
                Spells.push(one, from, 1.4, .5);
            }
        });
        return true;
    }

    // ---------- 3: have a seat first ----------

    static boolean haveASeat(Mob mob, LivingEntity target, ServerLevel sl) {
        if (!Forms.wears(mob)) Forms.growsAsMob(mob, sl);
        int sequence = Math.max(0, BlackEmperorPathway.sequenceOf(mob));
        BlackEmperorSounds.play(sl, mob.position(), BlackEmperorSounds.KNEEL, 1.4f, 1f);
        for (LivingEntity one : Spells.enemiesAround(mob, sl, mob.position(), AFFECTS)) {
            if (Standing.weight(mob, one) <= 0 || OnGuard.against(one, "seat")) continue;
            int ticks = one instanceof Player ? Rank.SITS_PLAYER : Rank.SITS;
            OnGuard.fooled(one, "seat", ticks);
            Intentions.breakOff(one, sl, ticks);
            Rank.Seats.sit(one, mob, sl, ticks);
        }
        // then the die is thrown four times
        Later.repeat(sl, 20, 90, tick -> {
            if (!MobSpells.casterStillHere(mob, sl) || !target.isAlive() || target.level() != sl) return false;
            if (tick < 40) return true;
            int side = sl.getRandom().nextInt(8);
            BlackEmperorFx.on(sl, BlackEmperorFx.still("frenzy_die", side, 18), mob, .5, target);
            float times = side < 2 ? 0 : side == 6 ? 2 : 1;
            if (times > 0 && Strata.reaches(target, mob) > 0) MobKit.bolt(mob, target, sl, MobKit.damage(sequence) * .7f * times, BlackEmperorPathway.GOLD, SoundEvents.FIREWORK_ROCKET_BLAST);
            return true;
        });
        return true;
    }

    // ---------- 2: I have time ----------

    static boolean hasTime(Mob mob, LivingEntity target, ServerLevel sl) {
        MobKit.effect(mob, MobEffects.SLOWNESS, 200, 0);
        Later.repeat(sl, 20, 200, tick -> {
            if (!MobSpells.casterStillHere(mob, sl)) return false;
            for (LivingEntity one : Spells.enemiesAround(mob, sl, mob.position(), 24)) {
                EntropyMeter.add(mob, one, 2);
                BlackEmperorFx.on(sl, BlackEmperorModels.of("entropy_meter").glow().lifetime(20).fade(1, 2).key(0, ModelFx.pose().frame(Math.min(10, (EntropyMeter.of(one) + 9) / 10))), one, .8, mob);
            }
            return true;
        });
        return true;
    }

    // ---------- 1: that one is me ----------

    static boolean isAPig(Mob mob, LivingEntity target, ServerLevel sl) {
        double turn = sl.getRandom().nextDouble() * Math.PI * 2;
        Vec3 at = Teleport.standNear(mob, sl, mob.position().add(Math.cos(turn) * 11, 0, Math.sin(turn) * 11), 7);
        Entity made = at == null ? null : EntityTypes.PIG.create(sl, EntitySpawnReason.TRIGGERED);
        if (!(made instanceof Mob pig)) return false;
        pig.addTag(PIG_TAG);
        pig.snapTo(at.x, at.y, at.z, sl.getRandom().nextFloat() * 360, 0);
        sl.addFreshEntity(pig);
        PIGS.put(pig.getUUID(), mob);
        Later.repeat(sl, 1, PIG, tick -> {
            if (!pig.isAlive() || !mob.isAlive()) return false;
            if (tick % 20 == 0 || tick == 1) BlackEmperorFx.on(sl, BlackEmperorModels.of("tiny_crown").lifetime(21).fade(0, 1), pig, 0, null);
            return true;
        }, () -> {
            PIGS.remove(pig.getUUID());
            if (pig.isAlive()) pig.discard();
        });
        return true;
    }

    private static void pigDies(Mob mob, LivingEntity pig, LivingEntity by) {
        PIGS.remove(pig.getUUID());
        if (!mob.isAlive() || !(mob.level() instanceof ServerLevel sl)) return;
        BlackEmperorSounds.play(sl, mob.position(), BlackEmperorSounds.OUT_OF_TUNE, 1.6f, .8f);
        mob.setHealth(Math.max(1, mob.getHealth() - mob.getMaxHealth() * PIG_SHARE));           // it is him, so nothing of his stops it
        mob.hurtMarked = true;
        if (by instanceof ServerPlayer player) player.sendOverlayMessage(Component.literal("That one was him."));
    }

    // ---------- 0: the Emperor does not die ----------

    static Mob tomb(Mob mob) {
        List<Mob> own = Construct.ofOwner(mob, TOMB);
        return own.isEmpty() ? null : own.getFirst();
    }

    static boolean buries(Mob mob, LivingEntity target, ServerLevel sl) {
        double turn = sl.getRandom().nextDouble() * Math.PI * 2;
        Vec3 at = Teleport.standNear(mob, sl, mob.position().add(Math.cos(turn) * 8, 0, Math.sin(turn) * 8), 6);
        if (at == null) at = mob.position();
        Vec3 spot = at;
        Mob stone = Construct.of(EntityTypes.ALLAY).health(Math.max(40, mob.getMaxHealth() * STONE)).damage(0).scale(4).lasts(0).steady().limit(TOMB, 1)
                .onEnd((made, why) -> { if (why == Construct.End.DIED) opened(mob, sl, spot); }).build(mob, sl, spot, 0);
        if (stone == null) return false;
        stone.setNoAi(true);
        stone.setNoGravity(true);
        stone.noPhysics = true;                                                      // it is larger than it looks: no wall smothers it
        BlackEmperorSounds.play(sl, spot, BlackEmperorSounds.STONE, 2f, .6f);
        Later.repeat(sl, 1, 72000, tick -> {
            if (!stone.isAlive() || !mob.isAlive()) return false;
            if (tick % 40 == 1) {
                BlackEmperorFx.at(sl, BlackEmperorModels.of("sarcophagus").lifetime(41).fade(tick == 1 ? 8 : 0, 1).key(0, ModelFx.pose().frame(0)), spot, 0);
                BlackEmperorFx.at(sl, BlackEmperorModels.of("small_pyramid").lifetime(41).fade(tick == 1 ? 8 : 0, 1).key(0, ModelFx.pose().frame(2)), spot.add(0, 0, 4.5), 0);
            }
            return true;
        }, () -> { if (stone.isAlive()) Construct.end(stone); });
        return true;
    }

    private static void opened(Mob mob, ServerLevel sl, Vec3 at) {
        mob.getPersistentData().putBoolean(BROKEN, true);
        BlackEmperorFx.at(sl, BlackEmperorFx.still("sarcophagus_broken", 0, 200), at, 0);
        BlackEmperorSounds.play(sl, at, BlackEmperorSounds.STONE, 3f, .4f);
        for (ServerPlayer player : sl.players()) if (player.position().distanceTo(at) < 48) player.sendOverlayMessage(Component.literal("The sarcophagus is broken. Now he can die."));
    }

    /** True: he does not. */
    private static boolean risesAgain(Mob mob, ServerLevel sl) {
        Mob stone = tomb(mob);
        if (stone == null || !stone.isAlive() || stone.level() != sl) return false;
        BlackEmperorFx.at(sl, BlackEmperorFx.run("falls_to_shadow", 20), mob.position(), mob.getYRot());
        mob.setHealth(mob.getMaxHealth() * RISEN);
        Spells.harmfulEffects(mob).forEach(effect -> mob.removeEffect(effect.getEffect()));
        DisorderMeter.clear(mob);
        Vec3 at = Teleport.standNear(mob, sl, stone.position().add(0, 0, -2.5), 3);
        if (at != null) mob.teleportTo(at.x, at.y, at.z);
        Root.applyOwned(mob, "black_emperor_rises", RISES, EnumSet.allOf(RootRestriction.class));
        mob.invulnerableTime = RISES;
        BlackEmperorFx.at(sl, BlackEmperorFx.run("emperor_rises", RISES), stone.position(), 0);
        BlackEmperorSounds.play(sl, stone.position(), BlackEmperorSounds.VOICE, 2.5f, 1f);
        for (ServerPlayer player : sl.players()) if (player.distanceTo(mob) < 48) player.sendOverlayMessage(Component.literal("He rises from his sarcophagus. Break it."));
        return true;
    }

    // ---------- what they listen to ----------

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    static final class Events {

        private Events() {}

        @SubscribeEvent(priority = Priority.HIGH)
        public static boolean onEmperorMobAttacked(LivingAttackEvent event) {
            return event.getEntity() instanceof Mob mob && !WAITING.isEmpty() && mob.level() instanceof ServerLevel sl && !PassedOn.now()
                    && event.getSource().getEntity() instanceof LivingEntity attacker && attacker != mob && objects(mob, attacker, event.getAmount(), sl);
        }

        @SubscribeEvent
        public static void onEmperorMobHurt(LivingHurtEvent event) {
            if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()) return;
            if (!OPENED.isEmpty() && OPENED.getOrDefault(mob.getUUID(), 0L) > mob.level().getGameTime()) event.setAmount(event.getAmount() * OPENING);
            if (!PIGS.isEmpty() && PIGS.containsValue(mob)) event.setAmount(event.getAmount() * THROUGH_PIG);
        }

        /** HIGH: before anything of it drops (BeyonderMobs lets go of its characteristic at LOW). */
        @SubscribeEvent(priority = Priority.HIGH)
        public static boolean onEmperorMobDies(LivingDeathEvent event) {
            return event.getEntity() instanceof Mob mob && mob.level() instanceof ServerLevel sl && BlackEmperorPathway.isBlackEmperor(mob, BlackEmperorPathway.EMPEROR) && risesAgain(mob, sl);
        }

        @SubscribeEvent(priority = Priority.MONITOR)
        public static void onEmperorPigDies(LivingDeathEvent event, boolean wasCancelled) {
            if (wasCancelled || event.getEntity().level().isClientSide()) return;
            Mob mob = PIGS.isEmpty() ? null : PIGS.get(event.getEntity().getUUID());
            if (mob != null) pigDies(mob, event.getEntity(), event.getSource().getEntity() instanceof LivingEntity by ? by : null);
        }

        /** What a Black Emperor carries about with it, a mob has too: whoever fights it falls apart. */
        @SubscribeEvent
        public static void onEmperorMobTick(LivingEvent.LivingTickEvent event) {
            if (!(event.getEntity() instanceof Mob mob) || mob.tickCount % 20 != 5 || !(mob.level() instanceof ServerLevel sl) || !BeyonderMobs.isBeyonder(mob)) return;
            if (BlackEmperorPathway.isBlackEmperor(mob, BlackEmperorPathway.DUKE)) BlackEmperorPassives.entropy(mob, sl);
        }

        /** A pig that was saved with the world is nobody any more. */
        @SubscribeEvent
        public static boolean onEmperorOldPig(EntityJoinLevelEvent event) {
            return event.loadedFromDisk() && !event.getLevel().isClientSide() && event.getEntity().entityTags().contains(PIG_TAG);
        }

        @SubscribeEvent
        public static void onEmperorMobsStop(ServerStoppingEvent event) {
            WAITING.clear();
            OPENED.clear();
            PIGS.clear();
        }
    }
}

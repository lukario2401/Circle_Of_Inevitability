package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Illusions;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Organisations;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Support;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.AttackTempo;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.KeySeal;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.MaxHealthDrain;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundRotateHeadPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The symptoms a Strain can be given as its owner advances (the rare ones, found as samples, are in RareSymptoms). One
 * chain each: what it says in My Strain, and what it does and when (Trait). Everything counts double in Crisis, and
 * grows with the owner's Sequence (Case.strength, might); the numbers here and in the descriptions are those of Sequence 9.
 */
final class Symptoms {

    /** Fever: damage each second, or this share of max health if that is more, up to the last number. */
    static final float FEVER = 1f, FEVER_SHARE = 0.01f, FEVER_MOST = 5f;
    /** Sores: every blow does this much more, and infects this far round it. */
    static final float SORES = 0.1f;
    static final double SORES_REACH = 2;
    /** Cough: every so many seconds it stops for so long (ticks). */
    static final int COUGH_EVERY = 4, COUGH_TICKS = 10;
    /** Fatigue: this much slower blows, down to this share. */
    static final double FATIGUE = 0.25, FATIGUE_LEAST = 0.2;
    /** Delirium: how far off it finds the wrong target, and how often it finds another (seconds). */
    static final double DELIRIUM_REACH = 10;
    static final int DELIRIUM_EVERY = 4;
    /** Delirium: an enemy that is not there stands so far away, comes on at this speed (blocks a tick) and lasts so long (ticks). */
    static final double PHANTOM_NEAR = 6, PHANTOM_FAR = 12, PHANTOM_SPEED = 0.14;
    static final int PHANTOM_TICKS = 70;
    /** Laziness: every so many seconds it stands still for so long (ticks). */
    static final int LAZY_EVERY = 6, LAZY_TICKS = 30;
    /** Obesity: slower, jumps less than a block, bigger (a player only as much as still fits under a door), and falls hurt this much more. */
    static final double OBESE_SLOW = -0.25, OBESE_JUMP = -0.2, OBESE_SIZE = 0.25, OBESE_PLAYER_SIZE = 0.1, OBESE_MOST = -0.8;
    static final float OBESE_FALL = 2f;
    /** Degeneracy: how often it forgets whom it was hunting (seconds), for how long (ticks), and how far off it sees things to grab. */
    static final int DEGENERATE_EVERY = 4, DEGENERATE_FORGETS = 40;
    static final double GRAB_REACH = 8, LEAVES_REACH = 16;
    /** Necrosis: this share of any healing becomes damage. */
    static final float NECROSIS = 0.5f;
    /** Tumours: this share of max health each second, and what the growth does when it bursts. */
    static final float TUMOUR_SHARE = 0.01f, TUMOUR_MOST = 40f;
    static final double TUMOUR_REACH = 4;
    /** Brittle Blood: a torn vessel costs this share of max health, once in so many ticks. */
    static final float BRITTLE_SHARE = 0.08f;
    static final int BRITTLE_REST = 40;
    /** Short Course: how much faster the disease runs. */
    static final int SHORT_COURSE_PACE = 3;
    /** Senescence: this share of max health is gone each second, for good. */
    static final float SENESCENCE_SHARE = 0.01f;

    /** What has to be renewed lasts this long (ticks). It is taken off at the end, so this only matters if nothing ends it. */
    static final int LEASE = 100;
    /** The same for what somebody else may be using too: too short to need taking off. */
    static final int SHORT_LEASE = 25, RENEW = 10;

    private static final String NAME = "second_law_", GROWTH = "growth", TORN = "torn", LOOTER = "looter", ASKED = "asked";
    private static final Identifier OBESE_SPEED_ID = Physique.id(NAME + "obesity_speed"), OBESE_JUMP_ID = Physique.id(NAME + "obesity_jump"),
            OBESE_SIZE_ID = Physique.id(NAME + "obesity_size");
    /** Senescence: saved with the creature and never taken off, so it outlives the disease until death. */
    static final Identifier AGE_ID = Physique.id(NAME + "senescence");

    /** Failing Mind: the ability a Beyonder mob has forgotten. Delirium: which taunt was ours. */
    private static final Map<Case, String> FORGOT = new HashMap<>(), DELUDED = new HashMap<>();
    /** The last critical hit by hand, on its way to land. */
    private record Critical(UUID by, UUID on, long time) {}
    private static @Nullable Critical critical;

    static {
        Trait.symptom("fever", "Fever", 9, "It burns up: 1 damage a second, or 1% of its max health if that is more (5 at most).")
                .second(c -> {
                    c.hurt(Math.clamp(c.victim.getMaxHealth() * FEVER_SHARE, FEVER, FEVER_MOST) * c.strength());
                    SecondLawFx.symptom(c, "fever");
                });

        Trait.symptom("sores", "Sores", 9, "Every blow it takes does 10% more and infects whatever stands within 2 blocks.")
                .struck((c, blow) -> {
                    if (!isBlow(c, blow)) return;
                    blow.setAmount(blow.getAmount() * (1f + SORES * c.might()));
                    if (c.owner() != null) Cases.infectAround(c.owner(), c.level(), c.victim.position(), SORES_REACH, false);
                    SecondLawFx.symptom(c, "sores");
                });

        Trait.symptom("cough", "Cough", 9, "Every 4 seconds it stops for half a second, which breaks a drawn bow or a cast.")
                .second(c -> { if (c.count("cough") % COUGH_EVERY == 0) cough(c); })
                .ends(c -> Root.removeOwned(c.victim, NAME + "cough"));

        Trait.symptom("fatigue", "Fatigue", 8, "It attacks 25% slower and cannot sprint.")
                .starts(Symptoms::tire)
                .second(Symptoms::tire)
                .tick(c -> { if (c.victim.isSprinting()) c.victim.setSprinting(false); })
                .ends(c -> AttackTempo.remove(c.victim, NAME + "fatigue"));

        Trait.symptom("delirium", "Delirium", 7, "Mobs swing at the wrong target. A player's view sways and shows enemies that are not there.")
                .second(c -> { if ((c.count("delirium") - 1) % DELIRIUM_EVERY == 0) rave(c); })
                .ends(Symptoms::comeToItself);

        Trait.symptom("laziness", "Laziness", 6, "Every 6 seconds it stands still for 1.5 seconds and cannot be bothered to use abilities. Hitting it wakes it.")
                .second(c -> { if (c.count("laziness") % LAZY_EVERY == 0) laze(c); })
                .struck((c, blow) -> { if (isBlow(c, blow)) Root.removeOwned(c.victim, NAME + "laziness"); })
                .ends(c -> Root.removeOwned(c.victim, NAME + "laziness"));

        Trait.symptom("obesity", "Obesity", 6, "It swells: 25% slower, too heavy to jump a full block, easier to hit, and falls hurt it three times as much.")
                .starts(c -> swell(c, true))
                .second(c -> swell(c, true))
                .struck((c, blow) -> { if (blow.getSource().is(DamageTypeTags.IS_FALL)) blow.setAmount(blow.getAmount() * (1f + OBESE_FALL * c.power())); })
                .ends(c -> swell(c, false));

        Trait.symptom("degeneracy", "Degeneracy", 6, "It forgets its cause, leaves its pack or master and grabs for items. A player's heals and buffs stop reaching their friends.")
                .starts(Symptoms::leaveMaster)
                .second(Symptoms::degenerate)
                .ends(c -> { if (c.victim instanceof Mob mob && c.number(LOOTER) > 0) mob.setCanPickUpLoot(false); c.number(LOOTER, 0); });

        Trait.symptom("necrosis", "Necrosis", 5, "Half of any healing it receives becomes damage.");          // Events.onSickHealed

        Trait.symptom("tumours", "Tumours", 5, "Each second 1% of its max health goes into a growth. When the disease ends the growth bursts for what it ate (40 at most) within 4 blocks.")
                .second(Symptoms::feedGrowth);                                                               // it bursts in 'ended' below

        Trait.symptom("brittle_blood", "Brittle Blood", 4, "Critical hits and falls tear a vessel for 8% of its max health, once every 2 seconds at most.")
                .struck((c, blow) -> { if (blow.getSource().is(DamageTypeTags.IS_FALL) || isCritical(blow)) tear(c); });

        Trait.symptom("failing_mind", "Failing Mind", 4, "It forgets one of its abilities until the disease ends.")
                .starts(Symptoms::forgetOne)
                .tick(c -> { if (c.count("forgotten") % RENEW == 0) keepForgotten(c); })
                .ends(FORGOT::remove);

        Trait.symptom("short_course", "Short Course", 2, "The disease runs three times as fast and takes the same toll.");   // SecondLawCore's pace

        Trait.symptom("senescence", "Senescence", 1, "It ages: each second 1% of its max health is gone, and no cure brings that back.")
                .second(c -> {
                    float whole = c.victim.getMaxHealth() + (float) MaxHealthDrain.drained(c.victim, AGE_ID);
                    MaxHealthDrain.drain(c.victim, AGE_ID, whole * SENESCENCE_SHARE * c.strength());
                    SecondLawFx.symptom(c, "senescence");
                });

        Support.addBlocker((provider, receiver) -> shows(provider, "degeneracy"));
        MobCasting.addBlocker((mob, ability) -> {
            for (Case c : Cases.of(mob)) if (ability.id().equals(FORGOT.get(c))) return true;
            return false;
        });
        Cases.addListener(new Cases.Listener() {
            // not in the chain's .ends: a Mutate is not the end of the disease
            @Override public void ended(Case c, Cases.End why) {
                if (why != Cases.End.GONE) burstGrowth(c);
            }
        });
    }

    private Symptoms() {}

    static void init() {}

    // =========================
    // Shared
    // =========================

    /** Someone struck it: not a fall, a fire or the disease itself. */
    static boolean isBlow(Case c, LivingHurtEvent event) {
        return event.getSource().getEntity() instanceof LivingEntity attacker && attacker != c.victim;
    }

    /** Whether any Strain shows this symptom in it now. */
    static boolean shows(LivingEntity victim, String id) {
        for (Case c : Cases.of(victim)) if (c.showing && c.has(id)) return true;
        return false;
    }

    /** Whoever a disease may harm round its victim: the owner's enemies, without the harmless if the Strain spares them. */
    static List<LivingEntity> foesAround(LivingEntity owner, ServerLevel sl, Vec3 at, double radius) {
        List<LivingEntity> foes = Spells.enemiesAround(owner, sl, at, radius);
        boolean harmless = Strain.of(owner).sparesHarmless;
        foes.removeIf(one -> !Cases.isIll(one) && (harmless && Cases.isHarmless(one, owner) || Strain.spares(owner, one)));
        return foes;
    }

    // =========================
    // One by one
    // =========================

    private static void cough(Case c) {
        LivingEntity victim = c.victim;
        victim.stopUsingItem();
        if (victim instanceof Mob mob) mob.getNavigation().stop();
        Root.applyOwned(victim, NAME + "cough", c.hold(COUGH_TICKS, COUGH_EVERY),
                EnumSet.of(RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK, RootRestriction.ABILITIES, RootRestriction.USE_ITEMS));
        SecondLawFx.symptom(c, "cough");
    }

    private static void tire(Case c) {
        AttackTempo.apply(c.victim, NAME + "fatigue", Math.max(FATIGUE_LEAST, 1 - FATIGUE * c.might()), LEASE);
    }

    /** A mob goes for whoever stands near, the wrong one. A player's view sways, and something comes for them. */
    private static void rave(Case c) {
        SecondLawFx.symptom(c, "delirium");
        if (c.victim instanceof ServerPlayer player) {
            Spells.keepEffect(player, MobEffects.NAUSEA, 0, LEASE);
            for (int i = 0; i < c.power(); i++) phantom(player, c.level());
            Illusions.footsteps(player, 3);
            return;
        }
        if (!(c.victim instanceof Mob mob)) return;
        LivingEntity owner = c.owner(), wrong = mob.getTarget();
        List<LivingEntity> near = c.level().getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(DELIRIUM_REACH),
                one -> one != mob && one != wrong && one.isAlive() && one instanceof Mob && (owner == null || !Spells.isFriend(owner, one)));
        LivingEntity other = Spells.nearest(near, mob);
        if (other != null && Taunt.apply(mob, other, LEASE)) DELUDED.put(c, Taunt.snapshot(mob));
    }

    private static void comeToItself(Case c) {
        Taunt.removeIf(c.victim, DELUDED.remove(c));
        MobEffectInstance sway = c.victim.getEffect(MobEffects.NAUSEA);
        if (c.victim instanceof Player && sway != null && sway.getDuration() <= LEASE) c.victim.removeEffect(MobEffects.NAUSEA);
    }

    /** An enemy only this player sees walks up to them, and is gone when it gets there. It is never in the world. */
    private static void phantom(ServerPlayer player, ServerLevel sl) {
        Vec3 from = SafeSpots.randomStandSpot(sl, player.position(), PHANTOM_NEAR, PHANTOM_FAR, player.getRandom());
        List<EntityType<? extends Mob>> kinds = List.of(EntityTypes.ZOMBIE, EntityTypes.SKELETON, EntityTypes.SPIDER, EntityTypes.CREEPER);
        Mob seen = from == null ? null : kinds.get(player.getRandom().nextInt(kinds.size())).create(sl, EntitySpawnReason.TRIGGERED);
        if (seen == null) return;
        seen.setPos(from);
        face(seen, player);
        player.connection.send(new ClientboundAddEntityPacket(seen, 0, seen.blockPosition()));
        Later.repeat(sl, 2, PHANTOM_TICKS, tick -> {
            if (player.level() != sl || player.isRemoved() || seen.distanceToSqr(player) < 2) return false;
            Vec3 step = player.position().subtract(seen.position()).normalize().scale(PHANTOM_SPEED * 2);
            seen.setPos(seen.position().add(step));
            face(seen, player);
            player.connection.send(ClientboundEntityPositionSyncPacket.of(seen));
            player.connection.send(new ClientboundRotateHeadPacket(seen, (byte) Mth.floor(seen.getYRot() * 256f / 360f)));
            return true;
        }, () -> { if (!player.isRemoved()) player.connection.send(new ClientboundRemoveEntitiesPacket(seen.getId())); });
    }

    private static void face(Mob seen, ServerPlayer player) {
        seen.setYRot(Spells.yawOf(player.position().subtract(seen.position())));
        seen.setYHeadRot(seen.getYRot());
    }

    private static void laze(Case c) {
        if (c.victim instanceof Mob mob) mob.getNavigation().stop();
        Root.applyOwned(c.victim, NAME + "laziness", c.hold(LAZY_TICKS, LAZY_EVERY),
                EnumSet.of(RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ABILITIES));
        SecondLawFx.symptom(c, "laziness");
    }

    private static void swell(Case c, boolean on) {
        LivingEntity victim = c.victim;
        AttributeModifier.Operation share = AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
        int power = Math.max(1, c.power());
        double might = Math.max(1, c.might());
        double size = victim instanceof Player ? OBESE_PLAYER_SIZE : OBESE_SIZE * power;
        Physique.keep(victim, Attributes.MOVEMENT_SPEED, OBESE_SPEED_ID, Math.max(OBESE_MOST, OBESE_SLOW * might), share, on);
        Physique.keep(victim, Attributes.JUMP_STRENGTH, OBESE_JUMP_ID, Math.max(OBESE_MOST, OBESE_JUMP * might), share, on);
        Physique.keep(victim, Attributes.SCALE, OBESE_SIZE_ID, size, share, on);
    }

    private static void leaveMaster(Case c) {
        if (!(c.victim instanceof Mob mob)) return;
        if (!mob.canPickUpLoot()) {
            mob.setCanPickUpLoot(true);
            c.number(LOOTER, 1);
        }
        if (Marionette.isMarionette(mob) && !Marionette.isSummoned(mob)) Marionette.release(mob);
    }

    /** It goes for what lies about; with nothing to grab it walks away from its master. Now and then it forgets whom it was hunting. */
    private static void degenerate(Case c) {
        if (!(c.victim instanceof Mob mob)) return;
        if (c.count("degeneracy") % DEGENERATE_EVERY == 0) {
            LivingEntity cause = mob.getTarget();
            if (cause != null) Forgotten.apply(mob, cause, DEGENERATE_FORGETS * c.power());
            mob.setTarget(null);
            if (mob.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET)) mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
            SecondLawFx.symptom(c, "degeneracy");
        }
        ItemEntity loot = Spells.nearest(c.level().getEntitiesOfClass(ItemEntity.class, mob.getBoundingBox().inflate(GRAB_REACH)), mob);
        if (loot != null) {
            mob.getNavigation().moveTo(loot, 1.2);
            return;
        }
        LivingEntity master = Organisations.masterOf(mob);
        if (master == null || mob.distanceTo(master) > LEAVES_REACH) return;
        Vec3 away = mob.position().add(mob.position().subtract(master.position()).multiply(1, 0, 1).normalize().scale(6));
        mob.getNavigation().moveTo(away.x, away.y, away.z, 1.0);
    }

    private static void feedGrowth(Case c) {
        float bite = c.victim.getMaxHealth() * TUMOUR_SHARE * c.strength();
        c.number(GROWTH, Math.min(TUMOUR_MOST * c.scale(), c.number(GROWTH) + Math.min(bite, c.victim.getHealth())));
        c.drain(bite);
        SecondLawFx.symptom(c, "tumours");
    }

    /** A tick later: the disease has to be over before its last blow can kill. */
    private static void burstGrowth(Case c) {
        float ate = c.number(GROWTH);
        LivingEntity owner = c.owner();
        if (ate <= 0f || owner == null) return;
        c.number(GROWTH, 0);
        ServerLevel sl = c.level();
        Vec3 at = c.victim.position().add(0, c.victim.getBbHeight() / 2, 0);
        Later.run(sl, 1, () -> {
            SecondLawFx.burst(sl, at, TUMOUR_REACH);
            for (LivingEntity foe : foesAround(owner, sl, at, TUMOUR_REACH)) Cases.strike(owner, foe, ate);
        });
    }

    private static boolean isCritical(LivingHurtEvent blow) {
        if (blow.getSource().getDirectEntity() instanceof AbstractArrow arrow) return arrow.isCritArrow();
        Critical last = critical;
        return last != null && blow.getSource().getDirectEntity() instanceof Player by && last.by.equals(by.getUUID())
                && last.on.equals(blow.getEntity().getUUID()) && last.time == by.level().getGameTime();
    }

    private static void tear(Case c) {
        long now = c.level().getGameTime() % 1_000_000;                          // a float holds this exactly
        float ready = c.number(TORN);
        if (ready > now && ready - now <= BRITTLE_REST) return;
        c.number(TORN, now + BRITTLE_REST);
        c.drain(c.victim.getMaxHealth() * BRITTLE_SHARE * c.might());
        SecondLawFx.symptom(c, "brittle_blood");
    }

    /** A player: the key they used last. A Beyonder mob: the ability it cast last, or any. Any other creature: the one trick it has. */
    private static void forgetOne(Case c) {
        if (c.victim instanceof Player player) c.number(ASKED, Math.max(1, KeySeal.lastUsed(player)));
        else if (BeyonderMobs.isBeyonder(c.victim)) {
            MobAbility last = MobAbilities.forCast(Casts.last(c.victim));
            List<MobAbility> known = MobAbilities.knownBy(c.victim);
            if (last == null && !known.isEmpty()) last = known.get(c.victim.getRandom().nextInt(known.size()));
            if (last != null) FORGOT.put(c, last.id());
        }
        keepForgotten(c);
        SecondLawFx.symptom(c, "failing_mind");
    }

    private static void keepForgotten(Case c) {
        if (c.victim instanceof Player player) KeySeal.seal(player, Math.round(c.number(ASKED)), SHORT_LEASE);
        else if (!BeyonderMobs.isBeyonder(c.victim)) AbilityLock.apply(c.victim, SHORT_LEASE);
    }

    /** For the tests: the id of the ability this Beyonder mob has forgotten, or null. */
    static @Nullable String forgotten(Case c) {
        return FORGOT.get(c);
    }

    // =========================
    // Events (the moments a Trait has no word for)
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class Events {
        private Events() {}

        /** Necrosis, after everything else has had its say about the healing. */
        @SubscribeEvent(priority = Priority.LOWEST)
        public static void onSickHealed(LivingHealEvent event) {
            LivingEntity victim = event.getEntity();
            if (victim.level().isClientSide() || event.getAmount() <= 0f || !Cases.isIll(victim)) return;
            for (Case c : List.copyOf(Cases.of(victim))) {
                if (!c.showing || !c.has("necrosis")) continue;
                float spoiled = event.getAmount() * Math.min(1f, NECROSIS * c.power());
                event.setAmount(event.getAmount() - spoiled);
                c.hurt(spoiled);
                SecondLawFx.symptom(c, "necrosis");
            }
        }

        @SubscribeEvent(priority = Priority.LOWEST)
        public static void onSickCriticalHit(CriticalHitEvent event) {
            if (event.getEntity().level().isClientSide() || !(event.getTarget() instanceof LivingEntity target)) return;
            boolean lands = event.getResult().isAllowed() || event.getResult().isDefault() && event.isVanillaCritical();
            if (lands) critical = new Critical(event.getEntity().getUUID(), target.getUUID(), target.level().getGameTime());
        }
    }
}

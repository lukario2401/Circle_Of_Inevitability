package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.*;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.status.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.Identifier;

import java.util.*;

/** Key 3, Actor (Sequence 7): you are always playing somebody, and you can perform what you have seen. */
final class PatriarchActor {

    static final AbilityStudy ROLES = new AbilityStudy("patriarch_roles");
    /** Abilities seen: 5 a sighting, so 20 sightings make one real. */
    static final AbilityStudy SEEN = new AbilityStudy("patriarch_imitate");
    static final int KEPT = 8, SHADOW_TICKS = 200;
    private static final String PHASE = "patriarch_shadow", SOMEONE = "patriarch_someone", TAG = "patriarch_role";
    private static final Identifier SMALL = Identifier.fromNamespaceAndPath("circle_of_inevitability", "patriarch_serpent");

    /** Where a spotlight fell, for Applause. */
    static final Map<UUID, Vec3> SPOTS = new HashMap<>();
    private static final Map<UUID, UUID> SHADOWS = new HashMap<>();
    /** Cat: the next blow misses. Nobody: the next blow is sure and double. Someone: their pets believe it. */
    static final Map<UUID, Long> EVADE = new HashMap<>(), SURE = new HashMap<>(), FOOLED = new HashMap<>();
    private static final Map<UUID, UUID> WATCHING = new HashMap<>();
    private static final Map<UUID, Integer> WATCHED = new HashMap<>();

    static {
        Spells.addMoveImmunity(one -> playing(one, "goat"));
        NoPush.addRule(one -> playing(one, "goat"));
        Healing.addScale((source, target) -> source != null && source != target && playing(source, "doctor") ? 1.5 : 1.0);
        Phase.addCastException(cast -> cast.entry() != null && cast.entry().key().equals("anothers_shadow"));
        Casts.addAnyCasterListener((caster, sl, cast) -> saw(caster, sl, cast));
    }

    private PatriarchActor() {}

    static void init() {}

    // =========================
    // Roles
    // =========================

    /** The role this one plays now, or "" when not an Actor. */
    static String role(Player player) {
        return Patriarch.isPatriarch(player, Patriarch.ACTOR) ? current(player) : "";
    }

    private static String current(Player player) {
        String id = ROLES.selected(player);
        return id.isEmpty() ? "nobody" : id;
    }

    static boolean playing(LivingEntity one, String role) {
        return one instanceof Player player && role(player).equals(role);
    }

    static boolean knows(Player player, Role role) {
        return role.known() || ROLES.complete(player, role.id()) || player.getAbilities().instabuild;
    }

    /** 'percent' of the way to a role. Only an Actor learns. */
    static void learn(Player player, String id, double percent) {
        if (!Patriarch.isPatriarch(player, Patriarch.ACTOR) || ROLES.complete(player, id)) return;
        if (ROLES.add(player, id, percent) >= 100) {
            Spells.tell(player, Component.literal("You can play it now: " + Role.of(id).name() + "."));
            if (player.level() instanceof ServerLevel sl) Spells.sound(sl, player.position(), net.lukario.circleofinevitability.sounds.ModSounds.patriarch("applause"), 0.6f, 1.6f);
        }
    }

    /** Healing others, 20 hearts of it, teaches the doctor. */
    static void healedSomebody(Player player, float health) {
        learn(player, "doctor", health / 40.0 * 100);
    }

    static AbilityWheel.Result openRoles(ServerPlayer player, ServerLevel sl) {
        Patriarch.ROLE_KEY.open(player);
        return AbilityWheel.Result.FREE;
    }

    static AbilityWheel.Result take(ServerPlayer player, ServerLevel sl, Role role) {
        if (!knows(player, role)) return Patriarch.refuse(player, role.learn());
        if (role.id().equals("someone") && player.getPersistentData().getStringOr(SOMEONE, "").isEmpty())
            return Patriarch.refuse(player, role.learn());
        // Changing roles is free once you have moved on
        if (Patriarch.sequenceOf(player) >= Patriarch.ACTOR && !player.getAbilities().instabuild && !Spells.paySpirituality(player, 200f))
            return Patriarch.refuse(player, "You do not have the spirituality.");
        drop(player, sl);
        ROLES.data(player).putString("selected", role.id());
        wear(player, sl);
        PatriarchFx.at(sl, "curtain", player.position(), player.getYRot(), 14);
        Spells.sound(sl, player.position(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1f, 1.2f);
        return AbilityWheel.Result.FREE;
    }

    /** Takes off what the role lends. */
    static void drop(ServerPlayer player, ServerLevel sl) {
        ParticleShapes.clearModels(sl, player, TAG);
        AttributeInstance size = player.getAttribute(Attributes.SCALE);
        if (size != null) size.removeModifier(SMALL);
        FalseName.clear(player);
        player.setSilent(false);
        EVADE.remove(player.getUUID());
        SURE.remove(player.getUUID());
    }

    /** What is worn over the body, renewed every second. */
    private static void wear(ServerPlayer player, ServerLevel sl) {
        if (player.isInvisible() || player.isSpectator()) return;
        String id = current(player);
        PatriarchModels.Entry head = PatriarchModels.entry("role_" + id + "_head"), body = PatriarchModels.entry("role_" + id + "_body");
        if (head != null) ParticleShapes.modelOnHead(sl, head.fx().scale(0.9375f).lifetime(22).tag(TAG), player, 0, 0f, 0f, 0f);
        if (body != null) ParticleShapes.modelOnTurning(sl, body.fx().scale(0.9375f).lifetime(22).tag(TAG), player, Vec3.ZERO, 0f, 0f, 0f);
    }

    /** Every tick for an Actor: the walls, the shadow. */
    static void tick(ServerPlayer player, ServerLevel sl) {
        shadowTick(player, sl);
        String id = role(player);
        if (id.equals("spider") && !player.isShiftKeyDown() && !player.onClimbable() && !player.getAbilities().flying) {
            var keys = player.getLastClientInput();
            Vec3 way = Spells.flatLook(player).scale((keys.forward() ? 1 : 0) - (keys.backward() ? 1 : 0))
                    .add(Spells.rightOf(player).scale((keys.right() ? 1 : 0) - (keys.left() ? 1 : 0)));
            if (way.lengthSqr() > 1.0E-4 && !sl.noBlockCollision(player, player.getBoundingBox().deflate(0.01).move(way.normalize().scale(0.2)))) {
                player.setDeltaMovement(way.normalize().x * 0.1, 0.22, way.normalize().z * 0.1);
                player.hurtMarked = true;
                player.fallDistance = 0;
            }
        }
        if (id.equals("cat")) player.fallDistance = 0;
        if (player.tickCount % 20 == 0) second(player, sl, id);
    }

    private static void second(ServerPlayer player, ServerLevel sl, String id) {
        wear(player, sl);
        AttributeInstance size = player.getAttribute(Attributes.SCALE);
        if (size != null) {
            if (id.equals("serpent")) size.addOrUpdateTransientModifier(new AttributeModifier(SMALL, -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            else size.removeModifier(SMALL);
        }
        player.setSilent(id.equals("cat"));
        if (id.equals("dolphin")) {
            Spells.keepEffect(player, MobEffects.DOLPHINS_GRACE, 0, 60);
            Spells.keepEffect(player, MobEffects.WATER_BREATHING, 0, 60);
        }
        if (id.equals("someone")) FalseName.show(player, player.getPersistentData().getStringOr(SOMEONE, ""), 40);
        if (id.equals("wolf") && player.tickCount % 60 == 0) {
            for (LivingEntity one : Spells.livingAround(player, sl, player.position(), 32))
                if (one != player) ParticleShapes.modelFor(player, PatriarchModels.of("glint").glow().seeThrough().lifetime(30).fade(4, 8),
                        one.position().add(0, one.getBbHeight() / 2, 0), 0f, 0f, 0f);
        }
        watch(player, sl);
    }

    /** Looking at a creature long enough teaches its role. */
    private static void watch(ServerPlayer player, ServerLevel sl) {
        LivingEntity seen = AimCreature.pick(player, sl, 16, 6);
        if (seen == null) {
            WATCHING.remove(player.getUUID());
            WATCHED.remove(player.getUUID());
            return;
        }
        int seconds = seen.getUUID().equals(WATCHING.put(player.getUUID(), seen.getUUID())) ? WATCHED.merge(player.getUUID(), 1, Integer::sum) : 1;
        WATCHED.put(player.getUUID(), seconds);
        String type = seen.getType().toShortString();
        if (type.equals("silverfish") || type.equals("endermite")) learn(player, "serpent", 10);
        else if (type.equals("wolf") || type.equals("cat") || type.equals("goat") || type.equals("dolphin")) learn(player, type, 25);
        else if (type.equals("spider") || type.equals("cave_spider")) learn(player, "spider", 25);
        if ((seen instanceof Player || seen instanceof Villager) && seconds >= 10) {
            String name = seen.getName().getString();
            if (!player.getPersistentData().getStringOr(SOMEONE, "").equals(name)) {
                player.getPersistentData().putString(SOMEONE, name);
                Spells.tell(player, Component.literal("You could pass for " + name + " now."));
            }
            learn(player, "someone", 100);
        }
    }

    static AbilityWheel.Result inCharacter(ServerPlayer player, ServerLevel sl) {
        Role role = Role.of(current(player));
        if (!role.act().perform(player, sl)) return Patriarch.refuse(player, "There is nothing to play that to.");
        // playing before three or more is applause
        if (Spells.livingAround(player, sl, player.position(), 16).stream().filter(one -> one != player).count() >= 3)
            OwnDesire.feed(player, Patriarch.ACTOR, 20);
        return AbilityWheel.Result.DONE;
    }

    // ---- the acts

    static boolean nobody(ServerPlayer player, ServerLevel sl) {
        SURE.put(player.getUUID(), sl.getGameTime() + 200);
        PatriarchFx.on(sl, "theatre_mask", player, 0.8, 20);
        Spells.sound(sl, player.position(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), 0.7f, 1.6f);
        return true;
    }

    static boolean dead(ServerPlayer player, ServerLevel sl) {
        for (Mob mob : LoseTrack.chasing(player, 48)) {
            LoseTrack.forget(mob, player);
            LoseTrack.ignore(mob, player, 100, 2);
        }
        Unnoticed.hide(player, 100);
        FalseBody.leave(player).lasts(100).draws(0).at(sl, player.position());
        Spells.sound(sl, player.position(), SoundEvents.PLAYER_DEATH, 1f, 1f);
        return true;
    }

    static boolean serpent(ServerPlayer player, ServerLevel sl) {
        Vec3 spot = player.position();
        ParticleShapes.model(sl, PatriarchModels.of("act_slick").lifetime(120), spot, player.getYRot(), 0f, 0f);
        Later.times(sl, 0, 10, 12, step -> {
            if (player.level() != sl) return;
            for (LivingEntity one : Spells.enemiesAround(player, sl, spot, 5))
                one.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 3), player);
        });
        Spells.sound(sl, spot, SoundEvents.SLIME_SQUISH, 1f, 0.8f);
        return true;
    }

    static boolean wolf(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, 8);
        if (target == null) return false;
        Vec3 way = target.position().subtract(player.position());
        player.setDeltaMovement(way.x * 0.22, 0.35, way.z * 0.22);
        player.hurtMarked = true;
        Spells.strike(player, target, 14f * Patriarch.growth(player, Patriarch.ACTOR));
        PatriarchFx.on(sl, "act_jaws", target, 0.6, 10);
        Spells.sound(sl, player.position(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 1f, 1.5f);
        return true;
    }

    static boolean cat(ServerPlayer player, ServerLevel sl) {
        EVADE.put(player.getUUID(), sl.getGameTime() + 60);
        PatriarchFx.on(sl, "glint", player, 0.6, 20);
        Spells.sound(sl, player.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1.8f);
        return true;
    }

    static boolean goat(ServerPlayer player, ServerLevel sl) {
        Vec3 way = Spells.flatLook(player), from = player.position();
        player.setDeltaMovement(way.scale(1.8).add(0, 0.2, 0));
        player.hurtMarked = true;
        for (LivingEntity one : Spells.enemiesOnLine(player, sl, from.add(0, 1, 0), from.add(way.scale(12)).add(0, 1, 0), 1.0)) {
            Spells.strike(player, one, 10f * Patriarch.growth(player, Patriarch.ACTOR));
            Spells.push(one, from, 1.6, 0.5);
        }
        PatriarchFx.at(sl, "act_ram", from.add(way).add(0, 1, 0), player.getYRot(), 14);
        Spells.sound(sl, from, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1f, 0.6f);
        return true;
    }

    static boolean spider(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, 16);
        if (target == null) return false;
        Vec3 held = target.position();
        int ticks = Spells.holdLength(target, 60);
        Later.times(sl, 0, 1, ticks, step -> {
            if (!target.isAlive() || target.level() != sl || Spells.cannotBeMoved(target)) return;
            Spells.pull(target, held, 0.5, 0);
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 5, 6, false, false), player);
        });
        PatriarchFx.on(sl, "act_web", target, 0.5, ticks);
        Spells.sound(sl, target.position(), SoundEvents.SPIDER_AMBIENT, 1f, 1f);
        return true;
    }

    static boolean dolphin(ServerPlayer player, ServerLevel sl) {
        if (player.isInWater()) {
            player.setDeltaMovement(player.getLookAngle().scale(1.6).add(0, 0.6, 0));
            player.hurtMarked = true;
        } else {
            for (LivingEntity one : Spells.enemiesAround(player, sl, player.position(), 5)) Spells.push(one, player.position(), 1.4, 0.4);
            PatriarchFx.at(sl, "act_wave", player.position(), player.getYRot(), 20);
        }
        Spells.sound(sl, player.position(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1f, 1.1f);
        return true;
    }

    static boolean soldier(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, 32);
        if (target == null) return false;
        Later.times(sl, 0, 8, 3, step -> {
            if (!player.isAlive() || !target.isAlive() || target.level() != sl) return;
            Vec3 from = player.getEyePosition(), to = target.position().add(0, target.getBbHeight() * 0.6, 0);
            if (!Spells.clearLine(player, sl, from, to)) return;
            ParticleShapes.modelAlong(sl, PatriarchModels.of("act_bolt").glow().lifetime(6), from.lerp(to, 0.5), to.subtract(from));
            target.invulnerableTime = 0;
            Spells.strike(player, target, 7f * Patriarch.growth(player, Patriarch.ACTOR));
            Spells.sound(sl, from, net.lukario.circleofinevitability.sounds.ModSounds.patriarch("bowstring"), 1f, 1.2f);
        });
        return true;
    }

    static boolean doctor(ServerPlayer player, ServerLevel sl) {
        LivingEntity patient = Spells.aimAlly(player, sl, 6);
        if (patient == null) patient = player;
        Healing.apply(player, patient, 10f);
        Bleeding.remove(patient);
        patient.removeEffect(MobEffects.POISON);
        if (patient != player) healedSomebody(player, 10f);
        PatriarchFx.on(sl, "act_bandage", patient, 0.6, 20);
        Spells.sound(sl, patient.position(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1f, 0.8f);
        return true;
    }

    static boolean merchant(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, 6);
        ItemStack held = player.getMainHandItem();
        if (!(target instanceof Mob mob) || held.isEmpty() || Spells.isBoss(mob)) return false;
        if (!held.is(Wants.of(mob)) && Bait.value(held) < 70) return false;
        if (!player.getAbilities().instabuild) held.shrink(1);
        LoseTrack.forget(mob, player);
        LoseTrack.ignore(mob, player, 1200, 0);
        Vec3 away = mob.position().add(mob.position().subtract(player.position()).normalize().scale(24));
        mob.getNavigation().moveTo(away.x, away.y, away.z, 1.1);
        PatriarchFx.on(sl, "purse", mob, 1.1, 30);
        Spells.sound(sl, mob.position(), SoundEvents.VILLAGER_TRADE, 1f, 1f);
        return true;
    }

    static boolean someone(ServerPlayer player, ServerLevel sl) {
        FOOLED.put(player.getUUID(), sl.getGameTime() + 200);
        for (TamableAnimal pet : sl.getEntitiesOfClass(TamableAnimal.class, player.getBoundingBox().inflate(16), one -> one.getTarget() == player)) pet.setTarget(null);
        PatriarchFx.on(sl, "understudy", player, 1.1, 30);
        Spells.sound(sl, player.position(), SoundEvents.ALLAY_ITEM_GIVEN, 1f, 0.8f);
        return true;
    }

    // =========================
    // Spotlight, Imitate
    // =========================

    static AbilityWheel.Result spotlight(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, 24);
        if (target == null) return Patriarch.refuse(player, "There is nobody to light.");
        Vec3 spot = Spells.groundUnder(player, sl, target);
        SPOTS.put(target.getUUID(), spot);
        if (Craving.add(player, target, Desire.APPLAUSE, 50, Patriarch.ACTOR) <= 0) return Patriarch.refuse(player, "It does not care who is watching.");
        PatriarchFx.at(sl, "spotlight", spot, 0f, 60);
        LivingEntity crowd = Spells.nearest(sl.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(12),
                one -> one != target && one != player && one.isAlive()), target);
        if (crowd != null) Spells.face(target, crowd.getEyePosition());
        Spells.sound(sl, spot, SoundEvents.FLINTANDSTEEL_USE, 1f, 0.6f);
        return AbilityWheel.Result.DONE;
    }

    /** An Actor who sees a Beyonder cast remembers it. */
    private static void saw(net.minecraft.world.entity.Entity caster, ServerLevel sl, Casts.Cast cast) {
        if (!cast.copyable()) return;
        String id = AbilityCatalog.id(cast);
        for (ServerPlayer player : sl.players()) {
            if (player == caster || player.distanceToSqr(caster) > 32 * 32 || !Patriarch.isPatriarch(player, Patriarch.ACTOR)
                    || !player.hasLineOfSight(caster)) continue;
            see(player, id);
        }
    }

    static void see(Player player, String id) {
        var library = SEEN.data(player);
        List<String> known = library.keySet().stream().filter(key -> !key.equals("selected")).toList();
        if (SEEN.progress(player, id) == 0 && known.size() >= KEPT)                     // the least seen is forgotten
            known.stream().min(Comparator.comparingDouble(key -> SEEN.progress(player, key))).ifPresent(library::remove);
        SEEN.add(player, id, 5);
        library.putString("selected", id);                                              // the last one seen is what is performed
    }

    /** What is in the book: each ability watched, and how often. */
    static List<AbilityWheel.Entry> book(Player player) {
        List<AbilityWheel.Entry> pages = new ArrayList<>();
        for (String id : SEEN.data(player).keySet()) {
            if (id.equals("selected")) continue;
            AbilityCatalog.Power power = AbilityCatalog.all().get(id);
            if (power == null) continue;
            int sightings = (int) (SEEN.progress(player, id) / 5);
            pages.add(AbilityWheel.guest("page_" + id.replace(':', '_').replace('/', '_'), "ability_menus/patriarch/imitate", power.name(), 9, 0,
                    sightings >= 20 ? "Real now." : "Theatre: seen " + sightings + " of 20 times.", "", (one, sl) -> {
                        SEEN.data(one).putString("selected", id);
                        Spells.tell(one, Component.literal("Imitate performs " + power.name() + "."));
                        return AbilityWheel.Result.FREE;
                    }));
        }
        return pages;
    }

    static AbilityWheel.Result imitate(ServerPlayer player, ServerLevel sl) {
        String id = SEEN.selected(player);
        AbilityCatalog.Power power = id.isEmpty() ? null : AbilityCatalog.all().get(id);
        if (power == null) return Patriarch.refuse(player, "You have not watched anyone yet.");
        double seen = SEEN.progress(player, id);
        if (seen >= 100) {
            float strength = Patriarch.sequenceOf(player) <= 2 ? 0.5f : 0.3f;
            if (!Echo.weaker(player, strength, () -> Casts.recast(player, power.cast()))) return Patriarch.refuse(player, "The part will not come.");
            Spells.tell(player, Component.literal("You perform " + power.name() + "."));
            return AbilityWheel.Result.DONE;
        }
        // only theatre: it looks and sounds real, and enemies jump aside
        for (LivingEntity one : Spells.enemiesInCone(player, sl, player.getEyePosition(), player.getLookAngle(), 12, 30))
            if (one instanceof Mob mob) Dodge.leap(mob, sl, Spells.rightOf(player).scale(one.getRandom().nextBoolean() ? 1 : -1), 3, 0.4);
        Vec3 ahead = player.getEyePosition().add(player.getLookAngle().scale(3));
        PatriarchFx.at(sl, "flower_burst", ahead, player.getYRot(), 20);
        Spells.sound(sl, ahead, SoundEvents.EVOKER_CAST_SPELL, 1f, 1f);
        Spells.tell(player, Component.literal("Theatre: " + power.name() + " (seen " + (int) (seen / 5) + " of 20)."));
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Another's Shadow, Final Bow
    // =========================

    static boolean inShadow(Player player) {
        return SHADOWS.containsKey(player.getUUID());
    }

    static AbilityWheel.Result anothersShadow(ServerPlayer player, ServerLevel sl) {
        if (inShadow(player)) {
            standUp(player, sl);
            return AbilityWheel.Result.DONE;
        }
        LivingEntity target = AimCreature.pick(player, sl, 16, 8);
        if (target == null) return Patriarch.refuse(player, "There is no shadow to lie in.");
        if (!Phase.enter(player, SHADOW_TICKS, PHASE)) return Patriarch.refuse(player, "You cannot hide here.");
        ParticleShapes.clearModels(sl, player, TAG);
        SHADOWS.put(player.getUUID(), target.getUUID());
        PatriarchFx.on(sl, "shadow_flat", target, 0.02, SHADOW_TICKS);
        Spells.sound(sl, player.position(), SoundEvents.ENDERMAN_TELEPORT, 0.5f, 0.6f);
        return AbilityWheel.Result.DONE;
    }

    private static void shadowTick(ServerPlayer player, ServerLevel sl) {
        UUID id = SHADOWS.get(player.getUUID());
        if (id == null) return;
        if (!(sl.getEntity(id) instanceof LivingEntity host) || !host.isAlive() || !Phase.isPhased(player) || Phase.ticksLeft(player) <= 1) {
            SHADOWS.remove(player.getUUID());
            Phase.leave(player);
            return;
        }
        if (player.distanceToSqr(host) > 0.04) player.teleportTo(host.getX(), host.getY(), host.getZ());
    }

    private static void standUp(ServerPlayer player, ServerLevel sl) {
        UUID id = SHADOWS.remove(player.getUUID());
        Phase.leave(player);
        if (id == null || !(sl.getEntity(id) instanceof LivingEntity host) || Spells.isFriend(player, host)) return;
        Vec3 behind = Spells.freeSpotNear(player, sl, host.position(), Spells.flatLook(host).scale(-1), 1.5);
        if (behind != null) player.teleportTo(behind.x, behind.y, behind.z);
        Spells.faceNow(player, host.getEyePosition());
        Spells.strike(player, host, 16f * Patriarch.growth(player, Patriarch.ACTOR));
        Spells.sound(sl, host.position(), SoundEvents.PLAYER_ATTACK_CRIT, 1f, 0.8f);
    }

    static AbilityWheel.Result finalBow(ServerPlayer player, ServerLevel sl) {
        Vec3 spot = player.position();
        LivingEntity left = FalseBody.leave(player).lasts(120).health(20).draws(24)
                .onDestroyed(killer -> {
                    PatriarchFx.at(sl, "flower_burst", spot, 0f, 20);
                    for (LivingEntity one : Spells.enemiesAround(player, sl, spot, 4)) {
                        Spells.strike(player, one, 8f * Patriarch.growth(player, Patriarch.ACTOR));
                        SPOTS.put(one.getUUID(), spot);
                        Craving.add(player, one, Desire.APPLAUSE, 20, Patriarch.ACTOR);
                    }
                })
                .at(sl, spot);
        if (left == null) return Patriarch.refuse(player, "There is no room to take a bow.");
        drop(player, sl);
        ROLES.data(player).putString("selected", "nobody");
        Unnoticed.hide(player, 60);
        Spells.sound(sl, spot, net.lukario.circleofinevitability.sounds.ModSounds.patriarch("applause"), 0.4f, 0.7f);
        return AbilityWheel.Result.DONE;
    }

    static void clear(LivingEntity one) {
        SHADOWS.remove(one.getUUID());
        EVADE.remove(one.getUUID());
        SURE.remove(one.getUUID());
        FOOLED.remove(one.getUUID());
        SPOTS.remove(one.getUUID());
        WATCHING.remove(one.getUUID());
        WATCHED.remove(one.getUUID());
    }

    static void stops() {
        SHADOWS.clear();
        EVADE.clear();
        SURE.clear();
        FOOLED.clear();
        SPOTS.clear();
        WATCHING.clear();
        WATCHED.clear();
    }
}

package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobFriends;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Echo;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The Fool's Mask unsealed (luka 2026-12-17). Sneak + right-click the mask in your hand: Sealed -> Unsealed (its two
 * modes, Fool.UNIQUENESS .mode(...)); the same again seals it, but only after SEAL_CALM_SECONDS out of a fight
 * (SealHold). Everything sealed still works; unsealed adds, each a boon or downside with minLevel UNSEALED:
 *
 *  Powers
 *   Host of marionettes  FoolMarionettes: MAX_UNSEALED held, a marionette's hits take a mob at SPREAD_AT_UNSEALED stacks,
 *                        new ones get +HOST_HEALTH max health.
 *   Creeping threads     every mob within CREEP_RANGE that is targeting you gains a thread stack each second.
 *   Gray Fog Domain      within FOG_RADIUS, mobs lose track of anything further than FOG_SIGHT from them; you see
 *                        every one of them outlined.
 *   Grafted blows        BLOW_BACK of the hand-to-hand damage you take also lands on whoever struck.
 *   Death burst          a marionette that dies throws DEATH_DAGGERS paper daggers out in every direction.
 *   Echo                 every ability you use (your pathway's, a sealed artifact's, the Fool's own) goes off again
 *                        ECHO_DELAY ticks later at ECHO_STRENGTH. An echo never echoes.
 *   Decoy puppets        a mob that picks you as its target picks one of your marionettes instead, DECOY_CHANCE.
 *   Puppet swap          one hit worth more than SWAP_SHARE of your max health: you trade places with your nearest
 *                        marionette and it takes the hit (every SWAP_COOLDOWN_SECONDS).
 *   Air Bullet chains    each air bullet that hits jumps to one more foe nearby (FoolAirBullet).
 *   Grafted wounds       WOUND_GRAFT of what your marionettes take lands on the nearest enemy instead.
 *   Grafted together     now and then two foes near you are grafted together for LINK_SECONDS: whatever hurts
 *                        one hurts the other just as much.
 *  Prices
 *   Shorter fuse         Losing Control's countdown is FoolDownsides.CONTROL_SECONDS_UNSEALED (FoolDownsides).
 *   Strings both ways    TRAITOR_SECONDS without a kill and one of your marionettes cuts its thread and turns on you.
 *   Something above      THIN_BLOOD less max health while it is unsealed.
 *
 * The look: the worn mask cracks with lilac light in its eye slits (equipment asset fool_unsealed, set by
 * onModeSet), threads hang onto its wearer from above, and the fog round them is thicker (client/fool/FoolLook).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FoolUnsealed {
    public static final int SEALED = 0, UNSEALED = 1;
    /** The modes' colours: the mask's white, and the lilac that leaks out once it is unsealed. */
    public static final int SEALED_RGB = 0xD8D8D8, UNSEALED_RGB = 0xA58FD0;

    // ---- sealing
    /** Seconds without a blow given or taken before it can be sealed again. */
    public static final int SEAL_CALM_SECONDS = 30;

    // ---- host of marionettes
    public static final int MAX_UNSEALED = 8, SPREAD_AT_UNSEALED = 2;
    /** Extra max health of a marionette taken while unsealed: this share of its own. */
    public static final double HOST_HEALTH = .5;

    // ---- creeping threads, fog domain
    public static final double CREEP_RANGE = 12;
    public static final double FOG_RADIUS = 16, FOG_SIGHT = 4;

    // ---- grafted blows, wounds, links
    public static final float BLOW_BACK = .25f, WOUND_GRAFT = .3f;
    public static final double WOUND_RANGE = 12;
    /** Every LINK_EVERY_SECONDS a roll of LINK_CHANCE: two foes within LINK_RANGE are grafted together for LINK_SECONDS. */
    public static final int LINK_EVERY_SECONDS = 6, LINK_SECONDS = 12;
    public static final float LINK_CHANCE = .5f;
    public static final double LINK_RANGE = 16;

    // ---- death burst, echo
    public static final int DEATH_DAGGERS = 10;
    public static final float DEATH_DAGGER_DAMAGE = 6f;
    public static final double DEATH_DAGGER_RANGE = 10;
    public static final int ECHO_DELAY = 10;
    public static final float ECHO_STRENGTH = .5f;

    // ---- decoys, swap
    public static final float DECOY_CHANCE = .4f;
    public static final double DECOY_RANGE = 16;
    public static final float SWAP_SHARE = .3f;
    public static final int SWAP_COOLDOWN_SECONDS = 20;
    public static final double SWAP_RANGE = 16;

    // ---- prices
    public static final int TRAITOR_SECONDS = 60;
    public static final double THIN_BLOOD = 6;

    /** The worn look while unsealed (assets/.../equipment/fool_unsealed.json). */
    public static final ResourceKey<EquipmentAsset> UNSEALED_ASSET = ResourceKey.create(EquipmentAssets.ROOT_ID,
            Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "fool_unsealed"));
    static final ResourceKey<EquipmentAsset> SEALED_ASSET = ResourceKey.create(EquipmentAssets.ROOT_ID,
            Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, Fool.ID));
    static final Identifier THIN_BLOOD_ID = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "fool_thin_blood");
    static final Identifier HOST_HEALTH_ID = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "fool_host_health");

    static final String LAST_FIGHT = "fool_last_fight", LAST_KILL = "fool_last_kill", SWAP_READY = "fool_swap_ready", LINK_EVERY = "fool_link_every";
    static final String LINK_PARTNER = "circle_of_inevitability_fool_link", LINK_UNTIL = "circle_of_inevitability_fool_link_until";

    private static final DustParticleOptions LILAC = new DustParticleOptions(UNSEALED_RGB, 1.1f);
    /** Mobs whose grafted twin is being hurt right now (so the pain does not bounce back and forth). */
    private static final Set<UUID> SHARING = new HashSet<>();
    private static final Set<UUID> GRAFTING = new HashSet<>();

    static {
        // Echo: every ability the player uses goes off again, weaker. Copies (Casts.recast) are never told: no echo of an echo.
        Casts.addListener((caster, sl, cast) -> echoCast(caster, sl, cast));
        Casts.addLentListener((caster, sl, cast) -> echoCast(caster, sl, cast));
    }

    private FoolUnsealed() {}

    // =========================
    // Reading
    // =========================

    /** The mask works for this wielder and is unsealed. */
    public static boolean unsealed(Wielder w) {
        return w.empowered() && w.corruptionLevel() == UNSEALED;
    }

    /** The player wears the mask and it is unsealed. */
    public static boolean unsealed(@Nullable ServerPlayer player) {
        return player != null && unsealed(Fool.wielder(player));
    }

    /** The stack is the mask in its unsealed mode (client and server: the look reads it). */
    public static boolean unsealed(ItemStack stack) {
        return Fool.UNIQUENESS.is(stack) && Fool.UNIQUENESS.mode(stack) == UNSEALED;
    }

    /** The worn look follows the mode (Uniqueness.onModeSet). */
    static void look(ItemStack stack, int mode) {
        stack.set(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD)
                .setAsset(mode == UNSEALED ? UNSEALED_ASSET : SEALED_ASSET)
                .setEquipSound(SoundEvents.ARMOR_EQUIP_GOLD).build());
    }

    /** Runs 'again' ECHO_DELAY ticks later at ECHO_STRENGTH if the player is unsealed and this is not itself an echo. */
    public static void echo(ServerPlayer player, ServerLevel sl, Runnable again) {
        if (Echo.strength(player) < 1f || Casts.isCopying(player) || !unsealed(player)) return;
        Later.run(sl, ECHO_DELAY, () -> {
            if (!Spells.casterStillHere(player, sl) || !unsealed(player)) return;
            echoFx(sl, player);
            Echo.weaker(player, ECHO_STRENGTH, () -> {
                again.run();
                return true;
            });
        });
    }

    private static void echoCast(ServerPlayer player, ServerLevel sl, Casts.Cast cast) {
        if (cast == null || !cast.copyable() || Echo.isSkipped(cast) || !unsealed(player)) return;
        Later.run(sl, ECHO_DELAY, () -> {
            if (!Spells.casterStillHere(player, sl) || !unsealed(player)) return;
            if (Echo.repeat(player, cast, List.of(player.position()), ECHO_STRENGTH, null) > 0) echoFx(sl, player);
        });
    }

    static void echoFx(ServerLevel sl, ServerPlayer player) {
        Vec3 at = player.position().add(0, player.getBbHeight() * .6, 0);
        sl.sendParticles(LILAC, at.x, at.y, at.z, 12, .35, .5, .35, 0);
        sl.sendParticles(ParticleTypes.WHITE_ASH, at.x, at.y, at.z, 16, .4, .6, .4, .02);
        Spells.sound(sl, at, SoundEvents.ILLUSIONER_CAST_SPELL, .5f, 1.6f);
    }

    /** Enemies of the player near 'at', nearest first, that are not their marionettes or friends. */
    static List<Mob> foesNear(ServerPlayer player, ServerLevel sl, Vec3 at, double range, @Nullable Entity except) {
        List<Mob> foes = sl.getEntitiesOfClass(Mob.class, new AABB(at, at).inflate(range),
                mob -> mob != except && mob.isAlive() && Spells.isEnemy(player, mob) && !MobFriends.isFriendMob(mob)
                        && mob.position().distanceToSqr(at) <= range * range);
        foes.sort(Comparator.comparingDouble(mob -> mob.position().distanceToSqr(at)));
        return foes;
    }

    // =========================
    // Powers (boons, unsealed only)
    // =========================

    /** The unsealed powers that tick or answer blows: creeping threads, the fog, grafted blows, links, the swap. */
    public static final class Powers implements UniquenessBoon {
        @Override
        public int minLevel() { return UNSEALED; }

        @Override
        public Component describe() {
            return Component.literal("Unsealed: up to " + MAX_UNSEALED + " marionettes; threads creep onto everything hunting you; "
                    + "a gray fog " + (int) FOG_RADIUS + " blocks round you blinds mobs past " + (int) FOG_SIGHT + " blocks while you "
                    + "see them all; " + Math.round(BLOW_BACK * 100) + "% of every blow comes back on whoever struck; dying "
                    + "marionettes burst into paper daggers; every ability you use echoes at " + Math.round(ECHO_STRENGTH * 100)
                    + "%; mobs pick your marionettes instead of you; a heavy blow is swapped onto a marionette; air bullets chain; "
                    + "your marionettes' wounds are grafted onto your foes; foes are grafted together and share their pain.");
        }

        @Override
        public void second(Wielder w) {
            ServerPlayer player = w.player();
            ServerLevel sl = w.level();
            // creeping threads
            for (Mob mob : LoseTrack.chasing(player, CREEP_RANGE))
                if (FoolMarionettes.canTake(player, mob)) FoolMarionettes.THREAD_HOLD.tighten(player, mob);
            // the fog domain
            Vec3 at = player.position();
            for (Mob mob : sl.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(FOG_RADIUS),
                    m -> m.isAlive() && m.distanceToSqr(player) <= FOG_RADIUS * FOG_RADIUS)) {
                if (Spells.isFriend(player, mob) || MobFriends.isFriendMob(mob)) continue;
                mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, false, false));
                LivingEntity target = mob.getTarget();
                if (target != null && target.distanceToSqr(mob) > FOG_SIGHT * FOG_SIGHT) {
                    LoseTrack.forget(mob, target);
                    LoseTrack.ignore(mob, target, 30, FOG_SIGHT);
                }
            }
            fogWall(sl, at);
            // grafted together
            if (w.every(LINK_EVERY, LINK_EVERY_SECONDS) && w.roll(LINK_CHANCE)) {
                List<Mob> foes = foesNear(player, sl, at, LINK_RANGE, null);
                foes.removeIf(FoolUnsealed::linked);
                if (foes.size() >= 2) link(sl, foes.get(0), foes.get(1 + player.getRandom().nextInt(foes.size() - 1)));
            }
            // the look: threads hang onto them from above, light leaks from the eye slits
            FoolThreadsFx.hang(sl, player, 3, FoolThreadsFx.HELD_TICKS);
            Vec3 eyes = player.getEyePosition().add(player.getLookAngle().scale(.3));
            sl.sendParticles(LILAC, eyes.x, eyes.y, eyes.z, 3, .12, .04, .12, 0);
        }

        @Override
        public float taken(Wielder w, DamageSource source, float amount) {
            ServerPlayer player = w.player();
            if (amount <= 0 || !(source.getEntity() instanceof LivingEntity attacker) || attacker == player) return amount;
            ServerLevel sl = w.level();
            w.state().putLong(LAST_FIGHT, sl.getGameTime());
            // puppet swap: a heavy blow lands on the nearest marionette instead
            if (amount > player.getMaxHealth() * SWAP_SHARE && w.isReady(SWAP_READY)) {
                Mob puppet = FoolMarionettes.nearest(player, SWAP_RANGE);
                if (puppet != null) {
                    w.cooldown(SWAP_READY, SWAP_COOLDOWN_SECONDS * 20);
                    swap(sl, player, puppet);
                    float hit = amount;
                    Later.run(sl, 1, () -> {
                        if (!puppet.isAlive()) return;
                        puppet.invulnerableTime = 0;
                        puppet.hurt(sl.damageSources().mobAttack(attacker), hit);
                    });
                    player.sendOverlayMessage(Component.literal("A marionette takes your place, and the blow.").withStyle(ChatFormatting.GRAY));
                    return 0;
                }
            }
            // grafted blows: a share of a hand-to-hand blow also lands on whoever struck
            if (Spells.isMelee(source, player) && Spells.isEnemy(player, attacker) && GRAFTING.add(attacker.getUUID())) {
                try {
                    Spells.strike(player, attacker, amount * BLOW_BACK);
                    SpellFx.tether(sl, FoolThreadsFx.TAUT_THREAD, player, attacker, 8);
                } finally {
                    GRAFTING.remove(attacker.getUUID());
                }
            }
            return amount;
        }

        @Override
        public void struck(Wielder w, LivingEntity victim) {
            w.state().putLong(LAST_FIGHT, w.level().getGameTime());
        }

        @Override
        public void killed(Wielder w, LivingEntity victim) {
            w.state().putLong(LAST_KILL, w.level().getGameTime());
        }
    }

    /** Swap the player and their marionette. */
    static void swap(ServerLevel sl, ServerPlayer player, Mob puppet) {
        Vec3 mine = player.position(), theirs = puppet.position();
        FoolThreadsFx.released(sl, puppet);
        player.teleportTo(theirs.x, theirs.y, theirs.z);
        puppet.teleportTo(mine.x, mine.y, mine.z);
        SpellFx.tether(sl, FoolThreadsFx.TAUT_THREAD, player, puppet, 12);
        Spells.sound(sl, mine, SoundEvents.ILLUSIONER_MIRROR_MOVE, .8f, 1.2f);
    }

    /** A gray wall of fog at the domain's edge (a few puffs a second). */
    static void fogWall(ServerLevel sl, Vec3 at) {
        var random = sl.getRandom();
        for (int i = 0; i < 14; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            double x = at.x + Math.cos(a) * FOG_RADIUS, z = at.z + Math.sin(a) * FOG_RADIUS;
            sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, at.y + random.nextDouble() * 2.5, z, 1, .2, .2, .2, .003);
        }
    }

    // =========================
    // Grafted together
    // =========================

    /** 'a' and 'b' share their pain for LINK_SECONDS. */
    public static void link(ServerLevel sl, Mob a, Mob b) {
        long until = sl.getGameTime() + LINK_SECONDS * 20L;
        a.getPersistentData().putString(LINK_PARTNER, b.getStringUUID());
        a.getPersistentData().putLong(LINK_UNTIL, until);
        b.getPersistentData().putString(LINK_PARTNER, a.getStringUUID());
        b.getPersistentData().putLong(LINK_UNTIL, until);
        SpellFx.tether(sl, FoolThreadsFx.TAUT_THREAD, a, b, LINK_SECONDS * 20);
        Spells.sound(sl, a.position(), SoundEvents.CHAIN_PLACE, .8f, .7f);
    }

    /** The mob grafted to this one, or null. */
    public static @Nullable LivingEntity partner(LivingEntity mob) {
        if (!(mob.level() instanceof ServerLevel sl)) return null;
        var data = mob.getPersistentData();
        if (data.getLongOr(LINK_UNTIL, 0L) < sl.getGameTime()) return null;
        String id = data.getStringOr(LINK_PARTNER, "");
        if (id.isEmpty()) return null;
        try {
            return sl.getEntity(UUID.fromString(id)) instanceof LivingEntity other && other.isAlive() ? other : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public static boolean linked(LivingEntity mob) {
        return partner(mob) != null;
    }

    // =========================
    // Prices (downsides, unsealed only)
    // =========================

    /** Sealing it again: only after SEAL_CALM_SECONDS out of a fight. */
    public static final class SealHold implements UniquenessDrawback {
        @Override
        public Component describe() {
            return Component.literal("Unsealed, it can only be sealed again after " + SEAL_CALM_SECONDS + " s out of a fight.");
        }

        @Override
        public Component refusesModeSwitch(Wielder w, int to) {
            if (to != SEALED) return null;
            int left = SEAL_CALM_SECONDS - sinceFight(w.player());
            if (left <= 0) return null;
            return Component.literal("The fog will not close in a fight. " + left + " s more.").withStyle(ChatFormatting.LIGHT_PURPLE);
        }

        @Override
        public void modeSwitched(Wielder w, int to) {
            ServerPlayer player = w.player();
            ServerLevel sl = w.level();
            Vec3 at = player.position().add(0, 1.2, 0);
            if (to == UNSEALED) {
                w.state().putLong(LAST_KILL, sl.getGameTime());
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 40, .8, 1, .8, .02);
                sl.sendParticles(LILAC, at.x, at.y + .5, at.z, 30, .5, .5, .5, 0);
                Spells.sound(sl, at, SoundEvents.GLASS_BREAK, .8f, .6f);
                Spells.sound(sl, at, SoundEvents.ILLUSIONER_PREPARE_MIRROR, 1f, .7f);
                player.sendSystemMessage(Component.literal("The mask cracks. Gray fog pours out of it.").withStyle(ChatFormatting.LIGHT_PURPLE));
            } else {
                FoolMarionettes.trimTo(sl, player, FoolMarionettes.MAX);
                sl.sendParticles(ParticleTypes.WHITE_ASH, at.x, at.y, at.z, 30, .5, .7, .5, .02);
                Spells.sound(sl, at, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1f, .6f);
            }
        }
    }

    /** Seconds since the player last gave or took a blow while unsealed (Powers keeps LAST_FIGHT). */
    static int sinceFight(ServerPlayer player) {
        var state = Fool.UNIQUENESS.state(player);
        if (!state.contains(LAST_FIGHT)) return Integer.MAX_VALUE;
        return (int) ((player.level().getGameTime() - state.getLongOr(LAST_FIGHT, 0L)) / 20);
    }

    /** Strings go both ways: TRAITOR_SECONDS without a kill and a marionette turns on you. */
    public static final class Traitor implements UniquenessDrawback {
        @Override
        public int minLevel() { return UNSEALED; }

        @Override
        public Component describe() {
            return Component.literal("Unsealed: go " + TRAITOR_SECONDS + " s without a kill and one of your marionettes cuts its thread and turns on you.");
        }

        @Override
        public void second(Wielder w) {
            long now = w.level().getGameTime();
            long last = w.state().getLongOr(LAST_KILL, now);
            if (!w.state().contains(LAST_KILL)) w.state().putLong(LAST_KILL, now);
            if (now - last < TRAITOR_SECONDS * 20L) return;
            w.state().putLong(LAST_KILL, now);
            List<Mob> held = FoolMarionettes.of(w.player());
            if (held.isEmpty()) return;
            Mob traitor = held.get(w.player().getRandom().nextInt(held.size()));
            FoolThreadsFx.slipped(w.level(), traitor.position().add(0, traitor.getBbHeight() + .4, 0));
            Marionette.release(traitor);
            traitor.setTarget(w.player());
            w.reveal(this);
            w.player().sendSystemMessage(Component.literal(traitor.getDisplayName().getString() + " cut its thread. It remembers what you did.")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }

        @Override
        public void killed(Wielder w, LivingEntity victim) {
            w.state().putLong(LAST_KILL, w.level().getGameTime());
        }
    }

    /** Something above the fog: THIN_BLOOD less max health while unsealed (kept up to date by onFoolThinBlood). */
    public static final class ThinBlood implements UniquenessDrawback {
        @Override
        public int minLevel() { return UNSEALED; }

        @Override
        public Component describe() {
            return Component.literal("Unsealed: something above the fog drinks from you: " + (int) (THIN_BLOOD / 2) + " hearts less max health.");
        }
    }

    /** A kill by one of their marionettes counts as theirs for Strings both ways. */
    static void marionetteKilled(ServerPlayer player) {
        Fool.UNIQUENESS.state(player).putLong(LAST_KILL, player.level().getGameTime());
    }

    // =========================
    // Events
    // =========================

    /** Twice a second: the max health price on while unsealed (and not exempt), off otherwise. */
    @SubscribeEvent
    public static void onFoolThinBlood(TickEvent.PlayerTickEvent.Post event) {
        if (event.player() instanceof ServerPlayer player && player.tickCount % 10 == 0) thinBlood(player);
    }

    /** Puts the max health price on or takes it off, as the mask's mode and place say. */
    static void thinBlood(ServerPlayer player) {
        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) return;
        Wielder w = Fool.wielder(player);
        boolean wanted = w.carried() && w.suffering() && w.corruptionLevel() == UNSEALED;
        boolean has = health.getModifier(THIN_BLOOD_ID) != null;
        if (wanted && !has) {
            health.addTransientModifier(new AttributeModifier(THIN_BLOOD_ID, -THIN_BLOOD, AttributeModifier.Operation.ADD_VALUE));
            if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
        } else if (!wanted && has) health.removeModifier(THIN_BLOOD_ID);
    }

    /** Decoy puppets: a mob that picks an unsealed wearer sometimes picks one of their marionettes instead. */
    @SubscribeEvent
    public static void onFoolDecoy(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel sl)) return;
        if (!(event.getNewTarget() instanceof ServerPlayer player) || !unsealed(player)) return;
        if (mob.getRandom().nextFloat() >= DECOY_CHANCE) return;
        Mob decoy = FoolMarionettes.nearestTo(player, mob.position(), DECOY_RANGE);
        if (decoy == null || decoy == mob) return;
        event.setNewTarget(decoy);
        SpellFx.tether(sl, FoolThreadsFx.LINK_THREAD, mob, decoy, 10);
    }

    /** Pain shared: grafted foes hurt together; marionettes' wounds grafted onto foes. */
    @SubscribeEvent
    public static void onFoolGraftedPain(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel sl) || event.getAmount() <= 0) return;
        // grafted together
        LivingEntity twin = partner(victim);
        if (twin != null && !SHARING.contains(victim.getUUID()) && SHARING.add(twin.getUUID())) {
            float amount = event.getAmount();
            try {
                twin.invulnerableTime = 0;
                twin.hurt(event.getSource(), amount);
            } finally {
                SHARING.remove(twin.getUUID());
            }
            SpellFx.tether(sl, FoolThreadsFx.TAUT_THREAD, victim, twin, 6);
        }
        // grafted wounds
        if (victim instanceof Mob puppet && FoolMarionettes.GROUP.isMember(puppet)) {
            ServerPlayer owner = FoolMarionettes.ownerOf(sl, puppet);
            if (owner == null || !unsealed(owner)) return;
            List<Mob> foes = foesNear(owner, sl, puppet.position(), WOUND_RANGE, puppet);
            if (foes.isEmpty()) return;
            float moved = event.getAmount() * WOUND_GRAFT;
            event.setAmount(event.getAmount() - moved);
            Mob foe = foes.get(0);
            Later.run(sl, 1, () -> {
                if (foe.isAlive()) Spells.strike(owner, foe, moved);
            });
            SpellFx.tether(sl, FoolThreadsFx.THREAD, puppet, foe, 8);
        }
    }

    /** A marionette of an unsealed wearer died: paper daggers fly out of it in every direction. */
    static void deathBurst(ServerLevel sl, ServerPlayer owner, Mob dead) {
        Vec3 from = dead.position().add(0, dead.getBbHeight() * .6, 0);
        FoolFightFx.paperRises(sl, from, DEATH_DAGGERS);
        double turn = sl.getRandom().nextDouble() * Math.PI * 2;
        for (int i = 0; i < DEATH_DAGGERS; i++) {
            double a = turn + Math.PI * 2 * i / DEATH_DAGGERS;
            Vec3 direction = new Vec3(Math.cos(a), (sl.getRandom().nextDouble() - .4) * .25, Math.sin(a)).normalize();
            FoolFightFx.DAGGER_SHOT.range(DEATH_DAGGER_RANGE).windup(2)
                    .onHit((hit, at) -> {
                        Spells.strike(owner, hit, DEATH_DAGGER_DAMAGE);
                        FoolFightFx.daggerHit(sl, at);
                    })
                    .onEnd((at, hitBlock) -> {
                        if (hitBlock) FoolFightFx.daggerStuck(sl, at);
                    })
                    .fire(owner, sl, from, direction);
        }
        Spells.sound(sl, from, SoundEvents.BOOK_PAGE_TURN, 1.2f, .7f);
    }

    /** A marionette taken while unsealed: HOST_HEALTH more max health, healed to full. */
    static void strengthen(Mob mob) {
        AttributeInstance health = mob.getAttribute(Attributes.MAX_HEALTH);
        if (health == null || health.getModifier(HOST_HEALTH_ID) != null) return;
        health.addPermanentModifier(new AttributeModifier(HOST_HEALTH_ID, HOST_HEALTH, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        mob.setHealth(mob.getMaxHealth());
    }

    /** For tests: forget the shared bookkeeping. */
    static void reset() {
        SHARING.clear();
        GRAFTING.clear();
    }
}

package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.screen.ScreenImages;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Someone Is Watching, a downside of the Door Uniqueness. Every door you open and every step through the spirit world
 * is a light among the stars, and something that lives up there (the Door pathway's beings beyond the starry sky)
 * starts to look your way.
 *
 * Attention (0..100, kept with the Door's per-player state) grows: DOOR for each door it opens (more for long doors),
 * HIDDEN_PER_SECOND every second in the spirit world, CAST for every power cast through it. Under the open night sky
 * it grows NIGHT times as fast; under a roof or underground (where the stars cannot see you) only COVERED as fast.
 * After QUIET_SECONDS without a door it fades by DECAY a second (DECAY_COVERED out of sight of the sky), and by
 * DECAY_PUT_AWAY a second while you do not carry the Door. Death wipes it out. The Unshadowed helmet freezes it.
 *
 * It climbs through five stages (STAGE_AT): Unnoticed, Noticed (whispers only you hear, a feeling of eyes on your
 * neck), Watched (stars at the edges of your sight, glints around you), Seen (its Watcher may come: a door of
 * starlight with an eye in it, DoorWatcherEntity) and Beheld (it comes at once and close, and acts more often). From
 * Noticed on, any door may let something out of the stars (WORM_CHANCE): Worms of Star, or at Seen the Watcher itself.
 *
 * The Watcher hangs in the air, turned to you, and acts every few seconds: its Gaze (darkness, slowness, a hurt you
 * cannot armour against), its Reach (it drags you towards its door), Worms of Star crawling out of its door, it
 * Scrambles your stars (your next SCRAMBLE_DOORS doors always miss: Lost Coordinates) or Starlight clings to you
 * (glowing, so everyone sees you). In the spirit world nothing can touch you, but it can still see you, and its one
 * act there is to reach in and drag you out (DoorHidden.forceExit).
 *
 * How it ends: it watches for WATCH_SECONDS and closes its door (attention eases by LEAVE_ATTENTION); hide from the sky
 * out of its sight for HIDE_SECONDS and it loses you; strike it for BANISH_DAMAGE and you drive it back through its
 * door (attention down to BANISHED_ATTENTION, and it stays away for BANISH_COOLDOWN_SECONDS, but it may strike back);
 * meet its eye for MEET_SECONDS and it is gone at once, at a price (MEET_DAMAGE, nausea, darkness); put the Door away,
 * put on the Unshadowed helmet, die, or change worlds, and it leaves.
 *
 * Unsealed (DoorUnsealed: the key form or the leggings), every one of the Door's downsides hits harder by
 * DoorUnsealed.downsideScale (unsealedScale here, 1 while sealed, clamped to SCALE_MAX). Here: every gain of
 * attention (doors, the spirit world, casts) is that many times bigger, and the odds that a door lets something out
 * (WORM_CHANCE, up to WORM_CHANCE_CAP) and that the Watcher comes (MANIFEST_PER_SECOND) rise with it. Fading, the
 * stages, the Watcher's acts and every way to end it stay the same. The Unshadowed helmet still turns it all off.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class DoorWatcher {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "door_watcher");
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, CircleOfInevitability.MOD_ID);
    public static final RegistryObject<EntityType<DoorWatcherEntity>> WATCHER = ENTITIES.register("door_watcher",
            () -> EntityType.Builder.of(DoorWatcherEntity::new, MobCategory.MISC).sized(1.4f, 3.2f).eyeHeight(1.8f)
                    .fireImmune().clientTrackingRange(10).build(ResourceKey.create(Registries.ENTITY_TYPE, ID)));

    // ---- attention
    public static final float MAX = 100;
    public static final float DOOR = 6, DOOR_PER_BLOCK = 1 / 16f, DOOR_DISTANCE_CAP = 4, HIDDEN_PER_SECOND = 1.5f, CAST = 2;
    public static final float NIGHT = 1.5f, COVERED = .5f;
    public static final float DECAY = .5f, DECAY_COVERED = 1.5f, DECAY_PUT_AWAY = 3f;
    public static final int QUIET_SECONDS = 30;
    // ---- stages: Unnoticed, Noticed, Watched, Seen, Beheld
    public static final int NOTICED = 1, WATCHED = 2, SEEN = 3, BEHELD = 4;
    public static final float[] STAGE_AT = {0, 20, 45, 70, 95};
    public static final String[] STAGE_NAMES = {"Unnoticed", "Noticed", "Watched", "Seen", "Beheld"};
    /** Seconds between whispers, per stage (0: none). */
    public static final int[] WHISPER_SECONDS = {0, 45, 30, 20, 12};
    // ---- what comes out of the doors
    public static final float[] WORM_CHANCE = {0, .04f, .08f, .14f, .2f};
    public static final float WATCHER_OUT_OF_DOOR = .25f;
    public static final int WORMS_MIN = 2, WORMS_MAX = 4, WORM_TICKS = 20 * 30;
    public static final String WORM_TAG = "coi_worm_of_star";
    // ---- the Watcher
    public static final float MANIFEST_PER_SECOND = .03f;
    public static final int WATCH_SECONDS = 40, BEHELD_WATCH_SECONDS = 60, COOLDOWN_SECONDS = 60, BANISH_COOLDOWN_SECONDS = 180;
    public static final double SPAWN_MIN = 10, SPAWN_MAX = 16, BEHELD_DISTANCE = 6, FOLLOW = 32;
    /** Seconds between its acts: Seen min..max, Beheld min..max. */
    public static final int SEEN_ACT_MIN = 8, SEEN_ACT_MAX = 14, BEHELD_ACT_MIN = 5, BEHELD_ACT_MAX = 9;
    public static final float GAZE_DAMAGE = 6, BEHELD_GAZE_DAMAGE = 10;
    public static final int GAZE_DARKNESS = 20 * 4, GAZE_SLOW = 20 * 3;
    public static final double REACH_PULL = 5;
    public static final int SCRAMBLE_DOORS = 2, STARLIGHT_TICKS = 20 * 20, DRAG_SLOW = 20 * 2;
    public static final float BANISH_DAMAGE = 30, BANISHED_ATTENTION = 25, RETALIATE = .3f;
    public static final int HIDE_SECONDS = 10;
    public static final float HIDE_ATTENTION = 20, LEAVE_ATTENTION = 15;
    public static final int MEET_SECONDS = 3, MEET_NAUSEA = 20 * 8, MEET_DARKNESS = 20 * 5;
    public static final float MEET_DAMAGE = 12, MEET_ATTENTION = 40;
    // ---- unsealed (DoorUnsealed.downsideScale)
    /** The most an unsealed Door may make its downsides worse (a guard against a bad scale). */
    public static final float SCALE_MAX = 3f;
    /** A door never lets something out of the stars more often than this, however unsealed. */
    public static final float WORM_CHANCE_CAP = .3f;

    // ---- saved with the Door's per-player state
    static final String ATTENTION = "door_watch_attention", QUIET = "door_watch_quiet", COOLDOWN = "door_watch_cooldown",
            STAGE = "door_watch_stage", SCRAMBLED = "door_watch_scrambled", WHISPER = "door_watch_whisper";

    /** One Watcher out for one bearer. Server only, never saved: a Watcher loaded from disk finds no claim and goes. */
    static final class Watch {
        final UUID entity;
        int secondsLeft, nextAct, hidden, meeting;
        float damageTaken;
        boolean beheld;

        Watch(UUID entity, int secondsLeft, int nextAct) {
            this.entity = entity;
            this.secondsLeft = secondsLeft;
            this.nextAct = nextAct;
        }
    }

    private static final Map<UUID, Watch> WATCHES = new HashMap<>();
    /** The latest Wielder each bearer was seen with (refreshed every second by both downsides). */
    private static final Map<UUID, Wielder> WIELDERS = new HashMap<>();
    /** The screen picture each bearer is shown now (stage), so it is put back after a relog. */
    private static final Map<UUID, Integer> VEIL = new HashMap<>();
    /** Bearers whose last door let the Watcher out: it comes next second, whatever the odds. */
    private static final Map<UUID, Boolean> CALLED = new HashMap<>();

    /** Where the unsealed scale comes from. A seam for the game tests (they swap it and put it back). */
    static java.util.function.ToDoubleFunction<Player> scaleSource = DoorUnsealed::downsideScale;

    public static final UniquenessDrawback DRAWBACK = new Drawback();

    private static final List<String> WHISPERS = List.of(
            "You feel eyes on the back of your neck.",
            "Something far above has turned its head.",
            "A star you were not looking at blinks.",
            "The sky is very quiet. Too quiet, as if it is listening.",
            "You hear a key turning somewhere behind the stars.",
            "Someone is counting your doors.");

    private DoorWatcher() {}

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(WATCHER.get(), DoorWatcherEntity.createAttributes().build());
    }

    // =========================
    // What the rest of the Door asks
    // =========================

    /** True when the Door's downsides reach 'p': they carry it, are not exempt (Unshadowed helmet), not creative. */
    public static boolean suffers(Player p) {
        return !p.isCreative() && !p.isSpectator() && DoorUniqueness.carried(p) && !DoorUniqueness.exempt(p);
    }

    /**
     * How much harder the Door's downsides hit 'p' now: 1 while the Door is sealed, DoorUnsealed.downsideScale once it
     * is unsealed (never below 1, never above SCALE_MAX). 1 for anyone the downsides spare (DoorUniqueness.exempt:
     * the Unshadowed helmet, creative...). Every Door downside (Someone Is Watching, Lost Coordinates, the Wild Door,
     * standing still) reads its scale here.
     */
    public static float unsealedScale(@Nullable Player p) {
        if (p == null || DoorUniqueness.exempt(p)) return 1f;
        double scale = scaleSource.applyAsDouble(p);
        if (!(scale > 1)) return 1f;                                // NaN, sealed, or a scale that would soften it
        return (float) Math.min(SCALE_MAX, scale);
    }

    /** The bearer's latest Wielder (null before the Door's first second with them). */
    public static @Nullable Wielder wielder(Player p) {
        return WIELDERS.get(p.getUUID());
    }

    static void remember(Wielder w) {
        WIELDERS.put(w.player().getUUID(), w);
    }

    /** How hard it watches 'p' now (0..100). */
    public static float attention(Player p) {
        Wielder w = wielder(p);
        return w == null ? 0f : attention(w.state());
    }

    public static float attention(CompoundTag state) {
        return state.getFloatOr(ATTENTION, 0f);
    }

    /** The stage for an attention (0 Unnoticed .. 4 Beheld). */
    public static int stage(float attention) {
        for (int i = STAGE_AT.length - 1; i > 0; i--) if (attention >= STAGE_AT[i]) return i;
        return 0;
    }

    /** True while its Watcher is out for 'p'. */
    public static boolean watcherOut(Player p) {
        Watch watch = WATCHES.get(p.getUUID());
        return watch != null && p.level() instanceof ServerLevel sl && sl.getEntity(watch.entity) instanceof DoorWatcherEntity e && e.isAlive();
    }

    /** The Watcher out for 'p', or null. */
    public static @Nullable DoorWatcherEntity watcher(Player p) {
        Watch watch = WATCHES.get(p.getUUID());
        if (watch == null || !(p.level() instanceof ServerLevel sl)) return null;
        return sl.getEntity(watch.entity) instanceof DoorWatcherEntity e && e.isAlive() ? e : null;
    }

    /** Uses up one scrambled door: true when this door must miss (the Watcher moved your stars). */
    public static boolean takeScrambled(Player p) {
        Wielder w = wielder(p);
        if (w == null) return false;
        int left = w.state().getIntOr(SCRAMBLED, 0);
        if (left <= 0) return false;
        w.state().putInt(SCRAMBLED, left - 1);
        return true;
    }

    /**
     * A door was opened (DoorLostCoordinates.skew: every door of DoorTeleport.to that may go astray). It draws
     * attention, and from Noticed on it may let something out of the stars where it opens.
     */
    public static void doorOpened(ServerPlayer p, ServerLevel sl, Vec3 at, double distance) {
        Wielder w = wielder(p);
        if (w == null || !suffers(p)) return;
        float scale = unsealedScale(p);
        gain(w.state(), doorAttention(distance) * sky(sl, p) * scale);
        int stage = stage(attention(w.state()));
        if (stage < NOTICED || !UniquenessItem.bites(DRAWBACK, w)) return;
        if (p.getRandom().nextFloat() >= wormChance(stage, w.strength(), scale)) return;
        w.reveal(DRAWBACK);
        if (stage >= SEEN && !watcherOut(p) && p.getRandom().nextFloat() < WATCHER_OUT_OF_DOOR) {
            CALLED.put(p.getUUID(), true);
            p.sendOverlayMessage(Component.literal("Something followed you out of that door.").withStyle(ChatFormatting.DARK_PURPLE));
        } else {
            letOutWorms(sl, p, at, WORMS_MIN + p.getRandom().nextInt(WORMS_MAX - WORMS_MIN + 1));
            p.sendOverlayMessage(Component.literal("Your door let something out of the stars.").withStyle(ChatFormatting.DARK_PURPLE));
        }
    }

    /** The attention one door aimed 'distance' blocks away draws, before the sky and the unsealed scale. */
    public static float doorAttention(double distance) {
        return DOOR + (float) Math.min(DOOR_DISTANCE_CAP, distance * DOOR_PER_BLOCK);
    }

    /** The chance a door lets something out of the stars at 'stage', for a Door at 'strength' and unsealed 'scale'. */
    public static float wormChance(int stage, float strength, float scale) {
        float chance = WORM_CHANCE[Math.clamp(stage, 0, WORM_CHANCE.length - 1)] * strength;
        return scale > 1f ? Math.min(WORM_CHANCE_CAP, chance * scale) : chance;
    }

    /** The chance each second that the Watcher comes at Seen, for a Door at 'strength' and unsealed 'scale'. */
    public static float manifestChance(float strength, float scale) {
        return MANIFEST_PER_SECOND * Math.max(.25f, strength) * Math.max(1f, scale);
    }

    /** Adds attention (clamped to 0..MAX) and resets the quiet count when it grows. */
    public static void gain(CompoundTag state, float amount) {
        float now = Math.clamp(attention(state) + amount, 0f, MAX);
        state.putFloat(ATTENTION, now);
        if (amount > 0) state.putInt(QUIET, 0);
    }

    /** How easily the stars see 'p' where they stand: NIGHT under the open night sky, COVERED out of sight of it. */
    public static float sky(ServerLevel sl, Player p) {
        if (covered(sl, p)) return COVERED;
        return openSky(sl) && sl.isDarkOutside() ? NIGHT : 1f;
    }

    private static boolean openSky(ServerLevel sl) {
        return sl.dimensionType().hasSkyLight() && !sl.dimensionType().hasCeiling();
    }

    /** True when 'p' is out of sight of the sky (under a roof, in a cave), in a world that has one. */
    public static boolean covered(ServerLevel sl, Player p) {
        return openSky(sl) && !sl.canSeeSky(p.blockPosition().above());
    }

    /** Sends a sound to 'p' alone (what only they hear), as Wielder.hear does. */
    static void hear(ServerPlayer p, SoundEvent sound, float volume, float pitch) {
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(
                net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), net.minecraft.sounds.SoundSource.HOSTILE,
                p.getX(), p.getEyeY(), p.getZ(), volume, pitch, p.getRandom().nextLong()));
    }

    // =========================
    // Every second
    // =========================

    private static void second(UniquenessDrawback self, Wielder w) {
        remember(w);
        ServerPlayer p = w.player();
        ServerLevel sl = w.level();
        CompoundTag state = w.state();
        int cooldown = state.getIntOr(COOLDOWN, 0);
        if (cooldown > 0) state.putInt(COOLDOWN, cooldown - 1);
        boolean active = UniquenessItem.active(self, w) && !DoorUniqueness.exempt(p);
        if (!active) {
            dismiss(p, false);
            veil(p, 0);
            // put away it fades; under the Unshadowed helmet (or creative) it only waits
            if (!w.carried() && !w.bound()) {
                gain(state, -DECAY_PUT_AWAY);
                state.putInt(STAGE, stage(attention(state)));
            }
            return;
        }
        float scale = unsealedScale(p);
        if (DoorHidden.isHidden(p)) gain(state, HIDDEN_PER_SECOND * sky(sl, p) * scale);
        int quiet = state.getIntOr(QUIET, 0) + 1;
        state.putInt(QUIET, quiet);
        if (quiet > QUIET_SECONDS && !watcherOut(p)) gain(state, -(covered(sl, p) ? DECAY_COVERED : DECAY));

        float attention = attention(state);
        int stage = stage(attention);
        int was = state.getIntOr(STAGE, 0);
        if (stage != was) {
            state.putInt(STAGE, stage);
            announce(w, was, stage);
        }
        veil(p, stage);
        if (stage >= NOTICED) whisper(w, stage);
        if (stage >= WATCHED && p.getRandom().nextInt(4) == 0) glints(sl, p, stage);

        Watch watch = WATCHES.get(p.getUUID());
        if (watch != null) {
            tickWatch(w, watch);
        } else if (CALLED.remove(p.getUUID()) != null
                || stage >= SEEN && state.getIntOr(COOLDOWN, 0) <= 0
                && (stage >= BEHELD || p.getRandom().nextFloat() < manifestChance(w.strength(), scale))) {
            if (UniquenessItem.bites(self, w)) manifest(w, stage >= BEHELD);
        }
    }

    private static void announce(Wielder w, int was, int stage) {
        ServerPlayer p = w.player();
        if (stage > was) {
            w.reveal(DRAWBACK);
            String line = switch (stage) {
                case NOTICED -> "Far above, among the stars, something has noticed you.";
                case WATCHED -> "You are being watched. The stars have eyes tonight.";
                case SEEN -> "It sees you now. It is looking for a door to come closer.";
                default -> "Beheld. It is right on the other side of the door.";
            };
            p.sendSystemMessage(Component.literal(line).withStyle(stage >= SEEN ? ChatFormatting.DARK_RED : ChatFormatting.DARK_PURPLE));
            hear(p, stage >= SEEN ? SoundEvents.ELDER_GUARDIAN_CURSE : SoundEvents.AMETHYST_BLOCK_RESONATE, .6f, .5f);
        } else if (stage == 0) {
            p.sendOverlayMessage(Component.literal("The feeling of being watched fades.").withStyle(ChatFormatting.GRAY));
        }
    }

    /** The edges of their sight fill with stars (and, from Seen, with eyes). Hidden below Watched. */
    private static void veil(ServerPlayer p, int stage) {
        int picture = stage >= BEHELD ? 3 : stage >= SEEN ? 2 : stage >= WATCHED ? 1 : 0;
        Integer shown = VEIL.get(p.getUUID());
        if (shown != null && shown == picture) return;
        if (picture == 0) {
            if (shown != null) ScreenImages.hide(p, "door_watched", 40);
            VEIL.remove(p.getUUID());
            return;
        }
        ScreenImages.showFullScreen(p, "door_watched", "door/watched_" + picture, ScreenImages.FOREVER);
        VEIL.put(p.getUUID(), picture);
    }

    private static void whisper(Wielder w, int stage) {
        CompoundTag state = w.state();
        int count = state.getIntOr(WHISPER, 0) + 1;
        if (count < WHISPER_SECONDS[stage]) {
            state.putInt(WHISPER, count);
            return;
        }
        state.putInt(WHISPER, 0);
        if (!UniquenessItem.bites(DRAWBACK, w) || !w.roll(.6f)) return;
        ServerPlayer p = w.player();
        RandomSource random = p.getRandom();
        SoundEvent[] sounds = {SoundEvents.AMETHYST_BLOCK_CHIME, SoundEvents.BELL_RESONATE, SoundEvents.SCULK_CLICKING,
                SoundEvents.AMBIENT_CAVE.value(), SoundEvents.WARDEN_HEARTBEAT};
        hear(p, sounds[random.nextInt(stage >= SEEN ? sounds.length : 3)], .5f + .1f * stage, .4f + random.nextFloat() * .3f);
        p.sendOverlayMessage(Component.literal(WHISPERS.get(random.nextInt(WHISPERS.size()))).withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
    }

    /** A few stars wink around them (anyone near can see these). */
    private static void glints(ServerLevel sl, ServerPlayer p, int stage) {
        RandomSource random = p.getRandom();
        for (int i = 0; i < stage; i++) {
            double angle = random.nextDouble() * Math.PI * 2, r = 1.5 + random.nextDouble() * 1.5;
            sl.sendParticles(ParticleTypes.END_ROD, p.getX() + Math.cos(angle) * r, p.getEyeY() + random.nextDouble() * 1.5,
                    p.getZ() + Math.sin(angle) * r, 1, 0, 0, 0, 0);
        }
    }

    // =========================
    // The Watcher comes, watches, acts, and goes
    // =========================

    /** Opens its door somewhere near 'w''s bearer, in the open and in sight of them. False when there is no such place. */
    static boolean manifest(Wielder w, boolean beheld) {
        ServerPlayer p = w.player();
        ServerLevel sl = w.level();
        if (watcherOut(p)) return false;
        Vec3 at = spawnSpot(sl, p, beheld);
        if (at == null) return false;
        DoorWatcherEntity watcher = WATCHER.get().create(sl, EntitySpawnReason.MOB_SUMMONED);
        if (watcher == null) return false;
        watcher.setPos(at.x, at.y, at.z);
        watcher.claim(p, at);
        if (!sl.addFreshEntity(watcher)) return false;
        Watch watch = new Watch(watcher.getUUID(), beheld ? BEHELD_WATCH_SECONDS : WATCH_SECONDS, actGap(p.getRandom(), beheld));
        watch.beheld = beheld;
        WATCHES.put(p.getUUID(), watch);
        w.reveal(DRAWBACK);
        sl.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + 1.5, at.z, 60, .4, 1.2, .4, .05);
        Spells.sound(sl, at, SoundEvents.END_PORTAL_SPAWN, .5f, 1.6f);
        hear(p, SoundEvents.ELDER_GUARDIAN_CURSE, .7f, .6f);
        p.sendSystemMessage(Component.literal(beheld ? "A door of stars opens right beside you. The eye in it does not blink."
                : "A door of starlight has opened in the air. Something in it is watching you.").withStyle(ChatFormatting.DARK_RED));
        return true;
    }

    /** Where its door opens: SPAWN_MIN..SPAWN_MAX away (BEHELD_DISTANCE when Beheld), in the air, in sight of 'p'. */
    static @Nullable Vec3 spawnSpot(ServerLevel sl, ServerPlayer p, boolean beheld) {
        RandomSource random = p.getRandom();
        Vec3 eye = p.getEyePosition();
        float look = p.getYRot();
        for (int attempt = 0; attempt < 24; attempt++) {
            // half the time ahead of them, where they will notice it; else anywhere around
            float yaw = attempt % 2 == 0 ? look + (random.nextFloat() - .5f) * 120f : random.nextFloat() * 360f;
            double distance = beheld ? BEHELD_DISTANCE + random.nextDouble() * 2 : SPAWN_MIN + random.nextDouble() * (SPAWN_MAX - SPAWN_MIN);
            if (attempt >= 16) distance *= .5;                  // in tight places, nearer
            Vec3 feet = Spells.spotAround(p.position(), yaw, distance).add(0, 1.5 + random.nextDouble() * 3, 0);
            AABB box = WATCHER.get().getDimensions().makeBoundingBox(feet);
            if (!sl.noCollision(box) || !sl.hasChunkAt(net.minecraft.core.BlockPos.containing(feet))) continue;
            if (!Spells.clearLine(p, sl, feet.add(0, 1.8, 0), eye)) continue;
            return feet;
        }
        return null;
    }

    private static int actGap(RandomSource random, boolean beheld) {
        return beheld ? BEHELD_ACT_MIN + random.nextInt(BEHELD_ACT_MAX - BEHELD_ACT_MIN + 1)
                : SEEN_ACT_MIN + random.nextInt(SEEN_ACT_MAX - SEEN_ACT_MIN + 1);
    }

    private static void tickWatch(Wielder w, Watch watch) {
        ServerPlayer p = w.player();
        ServerLevel sl = w.level();
        CompoundTag state = w.state();
        DoorWatcherEntity e = sl.getEntity(watch.entity) instanceof DoorWatcherEntity found && found.isAlive() ? found : null;
        if (e == null) {                                           // gone some other way: a quiet end
            WATCHES.remove(p.getUUID());
            state.putInt(COOLDOWN, Math.max(state.getIntOr(COOLDOWN, 0), COOLDOWN_SECONDS));
            return;
        }
        int stage = stage(attention(state));
        if (stage >= BEHELD && !watch.beheld) {                   // it comes closer
            watch.beheld = true;
            watch.secondsLeft = Math.max(watch.secondsLeft, BEHELD_WATCH_SECONDS / 2);
            Vec3 near = spawnSpot(sl, p, true);
            if (near != null) e.floatTo(near);
        }
        if (--watch.secondsLeft <= 0 || attention(state) < STAGE_AT[SEEN] - 10) {
            leave(w, e, LEAVE_ATTENTION, COOLDOWN_SECONDS, "The door of stars closes. For now, it has seen enough.");
            return;
        }
        // too far: it opens its door again nearer
        if (e.distanceToSqr(p) > FOLLOW * FOLLOW) {
            Vec3 near = spawnSpot(sl, p, watch.beheld);
            if (near == null) {
                leave(w, e, 0, COOLDOWN_SECONDS, "The door of stars falls behind you and closes.");
                return;
            }
            e.blinkTo(near);
        } else if (watch.beheld && e.distanceToSqr(p) > (BEHELD_DISTANCE + 3) * (BEHELD_DISTANCE + 3) && p.getRandom().nextInt(3) == 0) {
            Vec3 near = spawnSpot(sl, p, true);
            if (near != null) e.floatTo(near);
        }
        boolean seesThem = Spells.clearLine(p, sl, e.getEyePosition(), p.getEyePosition());
        // hiding from the sky, out of its sight
        if (covered(sl, p) && !seesThem) {
            if (++watch.hidden >= HIDE_SECONDS) {
                leave(w, e, HIDE_ATTENTION, COOLDOWN_SECONDS, "Under the stone, the stars cannot find you. The door closes.");
                return;
            }
        } else watch.hidden = 0;
        // meeting its eye
        if (seesThem && looksAt(p, e)) {
            watch.meeting++;
            if (watch.meeting == 1)
                p.sendOverlayMessage(Component.literal("Its eye fills your sight. You could look away.").withStyle(ChatFormatting.RED));
            if (watch.meeting >= MEET_SECONDS) {
                meetGaze(w, e);
                return;
            }
        } else watch.meeting = 0;
        // its acts
        if (--watch.nextAct <= 0) {
            watch.nextAct = actGap(p.getRandom(), watch.beheld);
            if (UniquenessItem.bites(DRAWBACK, w)) act(w, e, watch, seesThem);
        }
    }

    /** True when 'p' looks straight at its eye. */
    static boolean looksAt(Player p, Entity e) {
        Vec3 to = e.getEyePosition().subtract(p.getEyePosition());
        if (to.lengthSqr() < 1e-4) return true;
        return p.getLookAngle().normalize().dot(to.normalize()) > .985;
    }

    /** One act of the Watcher (public for game tests). */
    public enum Act { GAZE, REACH, WORMS, SCRAMBLE, STARLIGHT, DRAG_OUT }

    private static void act(Wielder w, DoorWatcherEntity e, Watch watch, boolean seesThem) {
        ServerPlayer p = w.player();
        Act act;
        if (DoorHidden.isHidden(p)) act = Act.DRAG_OUT;             // nothing can touch you there; it can still pull you out
        else {
            int roll = p.getRandom().nextInt(100);
            act = roll < 35 ? Act.GAZE : roll < 55 ? Act.REACH : roll < 70 ? Act.WORMS : roll < 85 ? Act.SCRAMBLE : Act.STARLIGHT;
            if (act == Act.GAZE && !seesThem) act = Act.SCRAMBLE;    // its gaze needs a clear line
        }
        perform(w, e, act, watch.beheld);
    }

    /** Does 'act' to 'w''s bearer from Watcher 'e' (public for game tests). */
    public static void perform(Wielder w, DoorWatcherEntity e, Act act, boolean beheld) {
        ServerPlayer p = w.player();
        ServerLevel sl = w.level();
        w.reveal(DRAWBACK);
        e.showAct(act == Act.GAZE ? 30 : 16);
        switch (act) {
            case GAZE -> {
                Vec3 from = e.getEyePosition(), to = p.getEyePosition();
                for (int i = 0; i <= 24; i++) {
                    Vec3 at = from.lerp(to, i / 24.0);
                    sl.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 1, .02, .02, .02, 0);
                }
                p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, GAZE_DARKNESS, 0, true, true));
                p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, GAZE_SLOW, 1, true, true));
                hurt(w, (beheld ? BEHELD_GAZE_DAMAGE : GAZE_DAMAGE) * Math.max(.5f, w.strength()));
                hear(p, SoundEvents.ELDER_GUARDIAN_CURSE, .8f, .8f);
                p.sendOverlayMessage(Component.literal("It looks at you. Really looks.").withStyle(ChatFormatting.DARK_RED));
            }
            case REACH -> {
                Vec3 toward = e.position().subtract(p.position());
                Vec3 flat = new Vec3(toward.x, 0, toward.z);
                if (flat.lengthSqr() > 1e-4) {
                    Vec3 wanted = p.position().add(flat.normalize().scale(Math.min(REACH_PULL, flat.length() - 1.5)));
                    Vec3 spot = DoorLostCoordinates.safeSpotNear(p, sl, wanted, 2, DoorLostCoordinates.grounded(sl, p.position()));
                    if (spot != null && Teleport.of(p).fallGuard(40).go(sl, spot)) {
                        sl.sendParticles(ParticleTypes.REVERSE_PORTAL, spot.x, spot.y + 1, spot.z, 30, .3, .8, .3, .05);
                        Spells.sound(sl, spot, SoundEvents.ENDERMAN_TELEPORT, .7f, .5f);
                    }
                }
                p.sendOverlayMessage(Component.literal("Something reached out of its door and pulled you closer.").withStyle(ChatFormatting.DARK_RED));
            }
            case WORMS -> {
                letOutWorms(sl, p, p.position(), WORMS_MIN + p.getRandom().nextInt(WORMS_MAX - WORMS_MIN + 1));
                p.sendOverlayMessage(Component.literal("Worms of Star spill out of its door.").withStyle(ChatFormatting.DARK_PURPLE));
            }
            case SCRAMBLE -> {
                w.state().putInt(SCRAMBLED, SCRAMBLE_DOORS);
                hear(p, SoundEvents.ILLUSIONER_MIRROR_MOVE, .8f, .5f);
                p.sendOverlayMessage(Component.literal("It moved your stars. Your next " + SCRAMBLE_DOORS + " doors will open wrong.")
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            case STARLIGHT -> {
                p.addEffect(new MobEffectInstance(MobEffects.GLOWING, STARLIGHT_TICKS, 0, true, true));
                sl.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 20, .4, .8, .4, .02);
                p.sendOverlayMessage(Component.literal("Starlight clings to you. Everything can see you now.").withStyle(ChatFormatting.AQUA));
            }
            case DRAG_OUT -> {
                DoorHidden.forceExit(p);
                p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, DRAG_SLOW, 1, true, true));
                sl.sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY() + 1, p.getZ(), 40, .3, .8, .3, .05);
                hear(p, SoundEvents.ELDER_GUARDIAN_CURSE, .8f, .6f);
                p.sendOverlayMessage(Component.literal("Something among the stars reached into the spirit world and dragged you out.")
                        .withStyle(ChatFormatting.DARK_RED));
            }
        }
    }

    /**
     * A hurt from the Door itself (no armour helps against what looks at you from the stars). It never takes them below
     * one heart: it wants to watch them, not to end them.
     */
    private static void hurt(Wielder w, float amount) {
        ServerPlayer p = w.player();
        amount = Math.min(amount, p.getHealth() - 2f);
        if (amount <= 0) return;
        DamageSource source = w.uniqueness() != null ? w.uniqueness().damage(w.level()) : p.damageSources().magic();
        p.invulnerableTime = 0;
        p.hurtServer(w.level(), source, amount);
    }

    /** They looked it in the eye long enough: it goes at once, and it costs them. */
    private static void meetGaze(Wielder w, DoorWatcherEntity e) {
        ServerPlayer p = w.player();
        p.addEffect(new MobEffectInstance(MobEffects.NAUSEA, MEET_NAUSEA, 0, true, true));
        p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, MEET_DARKNESS, 0, true, true));
        hurt(w, MEET_DAMAGE * Math.max(.5f, w.strength()));
        leave(w, e, MEET_ATTENTION, COOLDOWN_SECONDS * 2,
                "You met its eye, and held it. Something vast looks away first. Your head is ringing.");
    }

    /** It closes its door: attention eases by 'ease', and it stays away 'cooldown' seconds. */
    private static void leave(Wielder w, DoorWatcherEntity e, float ease, int cooldown, String line) {
        ServerPlayer p = w.player();
        WATCHES.remove(p.getUUID());
        gain(w.state(), -ease);
        w.state().putInt(COOLDOWN, Math.max(w.state().getIntOr(COOLDOWN, 0), cooldown));
        e.closeDoor();
        p.sendOverlayMessage(Component.literal(line).withStyle(ChatFormatting.GRAY));
    }

    /** Its Watcher goes without a word (the Door was put away, the bearer died, left or changed worlds). */
    static void dismiss(Player p, boolean resetCooldown) {
        Watch watch = WATCHES.remove(p.getUUID());
        CALLED.remove(p.getUUID());
        if (watch == null) return;
        if (p.level() instanceof ServerLevel sl && sl.getEntity(watch.entity) instanceof DoorWatcherEntity e) e.closeDoor();
        else {
            // in another world now: find it through the server
            var server = p.level().getServer();
            if (server != null) for (ServerLevel level : server.getAllLevels())
                if (level.getEntity(watch.entity) instanceof DoorWatcherEntity e) e.closeDoor();
        }
    }

    /** True while 'e' is the Watcher out for its bearer (an old one, or a stray, is not, and goes). */
    static boolean claims(DoorWatcherEntity e) {
        UUID owner = e.ownerId();
        if (owner == null) return false;
        Watch watch = WATCHES.get(owner);
        return watch != null && watch.entity.equals(e.getUUID());
    }

    /** Something struck its Watcher: enough and it is driven back through its door. The bearer may get its glare. */
    static void struck(DoorWatcherEntity e, DamageSource source, float damage) {
        UUID owner = e.ownerId();
        Watch watch = owner == null ? null : WATCHES.get(owner);
        if (watch == null || !(e.level() instanceof ServerLevel sl) || !(sl.getPlayerByUUID(owner) instanceof ServerPlayer p)) return;
        Wielder w = wielder(p);
        if (w == null) return;
        watch.damageTaken += damage;
        if (watch.damageTaken >= BANISH_DAMAGE) {
            banish(w, e);
            return;
        }
        if (source.getEntity() == p && p.getRandom().nextFloat() < RETALIATE && UniquenessItem.bites(DRAWBACK, w)
                && Spells.clearLine(p, sl, e.getEyePosition(), p.getEyePosition())) {
            perform(w, e, DoorHidden.isHidden(p) ? Act.DRAG_OUT : Act.GAZE, watch.beheld);
            watch.nextAct = actGap(p.getRandom(), watch.beheld);
        }
    }

    /** Driven back through its door (struck hard enough, or killed). */
    static void banish(Wielder w, DoorWatcherEntity e) {
        ServerPlayer p = w.player();
        WATCHES.remove(p.getUUID());
        CompoundTag state = w.state();
        state.putFloat(ATTENTION, Math.min(attention(state), BANISHED_ATTENTION));
        state.putInt(STAGE, stage(attention(state)));
        state.putInt(COOLDOWN, Math.max(state.getIntOr(COOLDOWN, 0), BANISH_COOLDOWN_SECONDS));
        e.closeDoor();
        if (e.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.END_ROD, e.getX(), e.getY() + 1.5, e.getZ(), 40, .4, 1, .4, .1);
            Spells.sound(sl, e.position(), SoundEvents.BEACON_DEACTIVATE, 1f, .6f);
        }
        p.sendSystemMessage(Component.literal("You drove it back through its door. It will remember you.").withStyle(ChatFormatting.GOLD));
    }

    /** Its Watcher died (more damage at once than banishing takes): the same as banishing it. */
    static void died(DoorWatcherEntity e) {
        UUID owner = e.ownerId();
        if (owner == null || !WATCHES.containsKey(owner) || !(e.level() instanceof ServerLevel sl)) return;
        if (sl.getPlayerByUUID(owner) instanceof ServerPlayer p && wielder(p) != null) banish(wielder(p), e);
        else WATCHES.remove(owner);
    }

    // =========================
    // Worms of Star
    // =========================

    /** True for a Worm of Star (marked in the entity's own saved data, so it is still one after a reload). */
    public static boolean isWorm(net.minecraft.world.entity.Entity entity) {
        return entity.getPersistentData().getBooleanOr(WORM_TAG, false);
    }

    /**
     * 'count' Worms of Star (small glowing star-worms: endermites under another name) crawl out near 'at' and go for
     * 'p'. They crumble back into starlight after WORM_TICKS. Not in Peaceful.
     */
    public static int letOutWorms(ServerLevel sl, ServerPlayer p, Vec3 at, int count) {
        if (sl.getDifficulty() == Difficulty.PEACEFUL) return 0;
        int made = 0;
        for (int i = 0; i < count; i++) {
            Entity worm = EntityTypes.ENDERMITE.create(sl, EntitySpawnReason.MOB_SUMMONED);
            if (!(worm instanceof Mob mob)) continue;
            double angle = p.getRandom().nextDouble() * Math.PI * 2, r = 1.5 + p.getRandom().nextDouble() * 1.5;
            Vec3 wanted = at.add(Math.cos(angle) * r, 0, Math.sin(angle) * r);
            mob.setPos(wanted.x, wanted.y, wanted.z);
            Vec3 spot = DoorLostCoordinates.safeSpotNear(mob, sl, wanted, 2, true);
            if (spot == null) continue;
            mob.setPos(spot.x, spot.y, spot.z);
            mob.setCustomName(Component.literal("Worm of Star").withStyle(ChatFormatting.AQUA));
            mob.getPersistentData().putBoolean(WORM_TAG, true);
            mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, WORM_TICKS + 40, 0, true, false));
            mob.setTarget(p);
            if (!sl.addFreshEntity(mob)) continue;
            sl.sendParticles(ParticleTypes.REVERSE_PORTAL, spot.x, spot.y + .2, spot.z, 8, .2, .1, .2, .03);
            made++;
        }
        if (made > 0) Spells.sound(sl, at, SoundEvents.SCULK_CLICKING, .8f, 1.6f);
        return made;
    }

    @SubscribeEvent
    public static void onWormTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity instanceof Mob) || entity instanceof Player || entity.tickCount % 20 != 0 || entity.level().isClientSide()
                || entity.tickCount < WORM_TICKS || !isWorm(entity)) return;
        if (entity.level() instanceof ServerLevel sl)
            sl.sendParticles(ParticleTypes.END_ROD, entity.getX(), entity.getY() + .2, entity.getZ(), 6, .2, .1, .2, .02);
        entity.discard();
    }

    // =========================
    // Leaving the world
    // =========================

    @SubscribeEvent
    public static void onWatcherLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Player p = event.getEntity();
        dismiss(p, false);
        WIELDERS.remove(p.getUUID());
        VEIL.remove(p.getUUID());
    }

    @SubscribeEvent
    public static void onWatcherDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        dismiss(event.getEntity(), false);
    }

    @SubscribeEvent
    public static void onWatcherRespawn(PlayerEvent.PlayerRespawnEvent event) {
        VEIL.remove(event.getEntity().getUUID());       // the screen was cleared; put the picture back next second
    }

    /** Keeps the Watcher's anchor fresh every tick (it floats after the bearer while they move about). */
    @SubscribeEvent
    public static void onWatcherPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (WATCHES.isEmpty() || event.player().level().isClientSide()) return;
        if (!WATCHES.containsKey(event.player().getUUID())) return;
        DoorWatcherEntity e = watcher(event.player());
        if (e != null) e.watch(event.player());
    }

    // =========================
    // The downside as the Uniqueness lists it
    // =========================

    private static final class Drawback implements UniquenessDrawback {
        @Override
        public Component describe() {
            return Component.literal("Someone is watching: every door and every step through the spirit world draws the eye of something "
                    + "among the stars. It whispers, then watches, then opens a door of its own: its gaze hurts, its reach drags you, "
                    + "it scrambles your doors and lets Worms of Star out. Hide from the sky, strike it, or meet its eye to end it. "
                    + "Unsealed, the stars notice you faster.");
        }

        @Override
        public void second(Wielder w) {
            DoorWatcher.second(this, w);
        }

        @Override
        public void cast(Wielder w, UniquePower power) {
            if (UniquenessItem.active(this, w) && !DoorUniqueness.exempt(w.player()))
                gain(w.state(), CAST * sky(w.level(), w.player()) * unsealedScale(w.player()));
        }

        @Override
        public void died(Wielder w) {
            dismiss(w.player(), true);
            CompoundTag state = w.state();
            state.putFloat(ATTENTION, 0f);
            state.putInt(STAGE, 0);
            state.putInt(COOLDOWN, 0);
            state.putInt(SCRAMBLED, 0);
            state.putInt(QUIET, 0);
            veil(w.player(), 0);
        }
    }
}

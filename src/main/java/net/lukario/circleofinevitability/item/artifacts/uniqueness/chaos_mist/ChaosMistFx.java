package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.lukario.circleofinevitability.status.DamageWeb;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

/**
 * Everything the Chaos Mist looks and sounds like in the world (part 9). Server side: every call here sends particles,
 * models, lines and sounds that every nearby player sees and hears (a few only the holder: noted). Nothing here hurts,
 * moves or changes anyone: it is all looks.
 *
 * Two halves:
 *
 * 1. EVENTS: what happens gets its look and its sound in one line. connect() (from ChaosMistWiring) listens to the parts
 *    that tell of their moments (Contracts, Guilt, GuiltBackfire, Uncertainty, CritFizzle, VortexWeb, DamageWeb,
 *    MistForm, GrayBar); the rest call these themselves:
 *
 *      ChaosMistFx.offer(player, mob, stack);              // Under the Table: the offer floats over (part 2)
 *      ChaosMistFx.deal(player, mob, ChaosMistFx.Deal.HIRE);  // ... and is struck: a seal over the mob
 *      ChaosMistFx.refused(player, mob);   ChaosMistFx.kept(player, mob);   ChaosMistFx.breach(player, mob);
 *      ChaosMistFx.swindled(player, mob);  ChaosMistFx.ledger(player);      ChaosMistFx.favour(player, helper);  (7)
 *      ChaosMistFx.bounce(player, attacker);  ChaosMistFx.barrier(player, attacker);  ChaosMistFx.pacified(mob);  (3)
 *      ChaosMistFx.accused(target, stacks);  ChaosMistFx.blameShifted(player, onto);  ChaosMistFx.backfire(caster);  (4)
 *      ChaosMistFx.uncertain(player);  ChaosMistFx.arrowBent(arrow);  ChaosMistFx.fizzle(player, target);  (5)
 *      ChaosMistFx.blink(player, from, to);  ChaosMistFx.shared(from, targets);  (6)
 *      ChaosMistFx.brokerMarked(player, a);  ChaosMistFx.brokered(player, a, b, ticks);  (8)
 *
 * 2. STATES, watched every few ticks for every player who carries the sphere, through Hooks (which read the parts):
 *      - white mist form (MistForm): the holder's body is hidden on every client (client/chaos_mist/ClientMistForms,
 *        from MistForm's own sync) and drawn as a cloud of white mist instead; going in and coming out make a rush of
 *        mist and a sound where it happened (MistForm's listener; MistForm.SERVER_PARTICLES is switched off);
 *      - the Vortex (Hooks.VORTEX, Hooks.VORTEX_MEMBERS): pale threads join every creature in the web to its two
 *        nearest, mist spirals round the middle of the web, a sound when it is woven and when it unravels;
 *      - guilt (Hooks.GUILT): a small gray sigil over the head of every guilty creature near a holder, one for each
 *        stack (up to 3), turning red at 3 (SpellFx.overHead, everyone sees them);
 *      - contracts (Hooks.BOUND): a slow pale shimmer on every creature the holder has a deal with (only the holder
 *        sees it: a contract is theirs).
 *
 * Sounds: ModSounds.CHAOS_MIST ("chaos_mist.<name>", made by tools/model_gen/chaos_mist/sounds.py). Models:
 * models/model_fx/chaos_mist/ (tools/model_gen/chaos_mist/fx.py). Documented in docs/SEALED_ARTIFACTS.md (The Chaos
 * Mist, "Looks and sounds").
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ChaosMistFx {

    private ChaosMistFx() {}

    // =========================
    // Hooks: what the other parts tell the looks (set in ChaosMistWiring)
    // =========================

    /**
     * How the looks read the other parts' state. The defaults read the parts themselves (GrayBar, MistForm, VortexWeb,
     * Guilt, Contracts); a test may swap one, and part 8 sets BROKERED in ChaosMistWiring:
     *
     *   ChaosMistFx.Hooks.BROKERED = Brokering::fighting;      // the two still fight each other
     *
     * A hook that throws is treated as "nothing to show" (and logged once), so a broken part never breaks the looks.
     */
    public static final class Hooks {
        /** The holder's Gray bar, 0..100. */
        public static ToDoubleFunction<Player> GRAY = player -> player instanceof ServerPlayer sp ? GrayBar.get(sp) : 0;
        /** True while the player is white mist (part 5's MistForm; the Vortex's mist look counts). */
        public static Predicate<Player> MIST = MistForm::isMist;
        /** True while the player's Vortex is woven (part 6's VortexWeb). */
        public static Predicate<Player> VORTEX = VortexWeb::active;
        /** The creatures in the player's web, while it is woven (part 6). */
        public static Function<Player, List<? extends LivingEntity>> VORTEX_MEMBERS = VortexWeb::members;
        /** How many guilty stacks a creature carries (the most any accuser holds; part 4's Guilt). */
        public static ToIntFunction<LivingEntity> GUILT = Guilt::stacks;
        /** True if the player has a deal with this creature (part 2's Contracts). */
        public static BiPredicate<Player, LivingEntity> BOUND = Contracts::isBound;
        /** True while two brokered creatures still fight each other (part 8). By default: until the line's time is up. */
        public static BiPredicate<LivingEntity, LivingEntity> BROKERED = (a, b) -> true;

        private static boolean warned;

        private Hooks() {}

        public static double gray(Player player) {
            try {
                double gray = GRAY.applyAsDouble(player);
                return Double.isNaN(gray) ? 0 : Math.max(0, Math.min(ChaosMistLook.FULL, gray));
            } catch (RuntimeException e) {
                warn(e);
                return 0;
            }
        }

        public static boolean isMist(Player player) {
            return test(MIST, player);
        }

        public static boolean inVortex(Player player) {
            return test(VORTEX, player);
        }

        public static List<? extends LivingEntity> members(Player player) {
            try {
                List<? extends LivingEntity> members = VORTEX_MEMBERS.apply(player);
                return members == null ? List.of() : members;
            } catch (RuntimeException e) {
                warn(e);
                return List.of();
            }
        }

        public static int guilt(LivingEntity entity) {
            try {
                return Math.max(0, Math.min(GUILT_SHOWN_MAX, GUILT.applyAsInt(entity)));
            } catch (RuntimeException e) {
                warn(e);
                return 0;
            }
        }

        public static boolean bound(Player player, LivingEntity mob) {
            try {
                return BOUND.test(player, mob);
            } catch (RuntimeException e) {
                warn(e);
                return false;
            }
        }

        public static boolean brokered(LivingEntity a, LivingEntity b) {
            try {
                return BROKERED.test(a, b);
            } catch (RuntimeException e) {
                warn(e);
                return false;
            }
        }

        private static <T> boolean test(Predicate<T> hook, T value) {
            try {
                return hook.test(value);
            } catch (RuntimeException e) {
                warn(e);
                return false;
            }
        }

        private static void warn(RuntimeException e) {
            if (warned) return;
            warned = true;
            CircleOfInevitability.LOGGER.warn("Chaos Mist looks: a hook failed, showing nothing for it", e);
        }
    }

    // =========================
    // Numbers (visual only; the balance numbers live in ChaosMistTuning)
    // =========================

    /** How far round a holder guilty marks and contract shimmers are shown (blocks). */
    public static final double WATCH_RANGE = 24;
    /** How often the states are looked at (ticks); threads and mist are drawn every DRAW_EVERY. */
    public static final int WATCH_EVERY = 10, DRAW_EVERY = 2;
    /** Guilty marks shown over a head at most (stacks past this show as this many). */
    public static final int GUILT_SHOWN_MAX = 3;
    /** How long a guilty mark lasts before it is drawn again (ticks); it is redrawn sooner when the stacks change. */
    public static final int GUILT_MARK_TICKS = 400;
    /** The guilty marks' colours, one stack to three (ARGB). */
    public static final int[] GUILT_COLOURS = {0xE0D8DCE6, 0xF0EEF0F6, 0xFFFF7A7A};
    /** Each Vortex member is tied to this many of its nearest fellows. */
    public static final int WEB_NEIGHBOURS = 2;
    /** A brokered fight's line: how long by default if the caller gives no time (ticks). */
    public static final int BROKER_TICKS = 400;

    private static final String GUILT_TAG = "chaos_mist_guilt", BROKER_MARK_TAG = "chaos_mist_broker_mark";

    // =========================
    // Particles, lines and models
    // =========================

    /** Pale white mist: the soft blobs the mod's mists are made of, tinted white. */
    public static final ParticleFx WHITE_MIST = ParticleFx.of("fx/dark_mist_0", "fx/dark_mist_1", "fx/dark_mist_2")
            .color(0xC8F2F4FA).endColor(0x00F2F4FA).size(.28f).endSize(.6f).sizeRandom(.4f)
            .lifetime(24, 14).friction(.9f).gravity(-.004f).randomRotation().spin(2f);
    /** A thin wisp of it. */
    public static final ParticleFx WISP = ParticleFx.of("fx/wisp", "fx/dark_mist_1")
            .color(0xA0F4F6FC).endColor(0x00F4F6FC).size(.14f).endSize(.32f).sizeRandom(.35f)
            .lifetime(18, 10).friction(.88f).gravity(-.012f).randomRotation().spin(-3f);
    /** A pale glint (contracts, the barrier). */
    public static final ParticleFx GLINT = ParticleFx.of("fx/sparkle")
            .color(0xF0F4EEDC).endColor(0x00FFF6DC).size(.09f).endSize(.02f).sizeRandom(.4f)
            .lifetime(16, 8).friction(.92f).gravity(-.01f).glow();
    /** A coin, paid over or vanishing. */
    public static final ParticleFx COIN = ParticleFx.of("fx/coin")
            .color(0xFFF2E2B0).endColor(0x40F2E2B0).size(.1f).endSize(.08f).lifetime(18, 6)
            .friction(.94f).gravity(.02f).randomRotation().spin(12f).glow();
    /** A scrap of a deal's paper. */
    public static final ParticleFx PAPER = ParticleFx.of("fx/paper")
            .color(0xF0EEEAE0).endColor(0x00EEEAE0).size(.11f).endSize(.08f).sizeRandom(.3f).lifetime(22, 10)
            .friction(.9f).gravity(.008f).randomRotation().spin(8f);
    /** The scales of judgement (Accusation). */
    public static final ParticleFx SCALE = ParticleFx.of("fx/scale")
            .color(0xF0E6E8F0).endColor(0x00E6E8F0).size(.16f).endSize(.1f).lifetime(20, 6)
            .friction(.9f).gravity(-.02f).glow();
    /** A verdict (an Accusation lands). */
    public static final ParticleFx VERDICT = ParticleFx.of("fx/verdict")
            .color(0xF0D8DCE8).endColor(0x00D8DCE8).size(.13f).endSize(.18f).lifetime(14, 4).friction(.85f).glow();
    /** The shadows that come to collect when a deal is broken. */
    public static final ParticleFx SHADOW = ParticleFx.of("fx/dark_mist_0", "fx/dark_mist_1", "fx/dark_mist_2")
            .color(0xE0101014).endColor(0x00101014).size(.3f).endSize(.55f).sizeRandom(.4f).lifetime(26, 12)
            .friction(.88f).gravity(-.006f).randomRotation().spin(-2f);
    /** A broken shackle (breach). */
    public static final ParticleFx SHACKLE = ParticleFx.of("fx/shackle")
            .color(0xF0303038).endColor(0x00303038).size(.14f).endSize(.12f).lifetime(20, 6).friction(.9f).gravity(.03f)
            .randomRotation().spin(10f);
    /** Glass splinters (Overseer's Protection hits back). */
    public static final ParticleFx SHARD = ParticleFx.of("fx/sliver")
            .color(0xE0E2ECF8).endColor(0x00E2ECF8).size(.08f).endSize(.03f).sizeRandom(.5f).lifetime(12, 6)
            .friction(.86f).gravity(.04f).randomRotation().spin(20f).glow();
    /** Dull smoke (a refusal, a crit that fizzles). */
    public static final ParticleFx FIZZ = ParticleFx.of("fx/smoke")
            .color(0x90A8A8B0).endColor(0x00A8A8B0).size(.12f).endSize(.26f).lifetime(14, 8).friction(.88f).gravity(-.01f)
            .randomRotation();
    /** A ripple of uncertainty (a hit that never happened). */
    public static final ParticleFx RIPPLE = ParticleFx.of("fx/twist")
            .color(0xD0E8ECF8).endColor(0x00E8ECF8).size(.2f).endSize(.5f).lifetime(12, 4).friction(.8f).glow()
            .randomRotation().spin(14f);

    /** A Vortex thread: a fine dashed pale line with a bright middle. */
    public static final SlashFx WEB_THREAD = SlashFx.line("slash/dashed_fine")
            .color(0xA0DDE2EE).core(0xE0FFFFFF).width(.035f).taper(SlashFx.Taper.UNIFORM);
    /** A pulse running along a thread when the web shares a hit. */
    public static final SlashFx WEB_PULSE = SlashFx.line("slash/smooth")
            .color(0xC0F0F4FF).core(0xF0FFFFFF).width(.07f).taper(SlashFx.Taper.COMET);
    /** The line between two brokered creatures: gray with a faint red heart, stitched. */
    public static final SlashFx BROKER_LINE = SlashFx.line("slash/dashed")
            .color(0xB0A8AEBC).core(0xD0FFC8C8).width(.05f).taper(SlashFx.Taper.UNIFORM);
    /** A favour called in: a soft pale line from the helper to who called it. */
    public static final SlashFx FAVOUR_LINE = SlashFx.line("slash/smooth")
            .color(0x80F0EAD8).core(0xC0FFFFFF).width(.04f).taper(SlashFx.Taper.UNIFORM);
    /** Blame shifted: a smear of mist from you to the one who takes the hit. */
    public static final SlashFx BLAME_LINE = SlashFx.line("slash/streaks")
            .color(0xB0D8DCE6).core(0xE0FFFFFF).width(.12f).taper(SlashFx.Taper.COMET);

    /** The guilty sigil over a head (models/model_fx/chaos_mist/guilt_mark.json). */
    public static final ModelFx GUILT_MARK = ModelFx.of("chaos_mist/guilt_mark").pivot(8, 0, 8).scale(.5f)
            .glow().unshaded().fade(4, 10).spin(3f);
    /** A deal's seal, rising over the mob it was struck with (models/model_fx/chaos_mist/contract_seal.json). */
    public static final ModelFx SEAL = ModelFx.of("chaos_mist/contract_seal").pivot(8, 8, 8).scale(.7f)
            .glow().unshaded().lifetime(36).fade(4, 14).spin(6f)
            .during(0, 36, ModelFx.pose().up(.6f), ModelFx.Ease.OUT);
    /** A deal broken: the seal cracks and falls. */
    public static final ModelFx SEAL_BROKEN = ModelFx.of("chaos_mist/contract_seal").pivot(8, 8, 8).scale(.7f)
            .glow().unshaded().color(0xFF404048).lifetime(24).fade(0, 12).spin(-12f)
            .during(0, 24, ModelFx.pose().up(-.7f), ModelFx.Ease.IN);

    /** A deal's kind, by its outcome (part 2): each has its seal's colour. */
    public enum Deal {
        /** It stops fighting you for a while. */
        TRUCE(0xFFF4F6FA),
        /** It fights for you. */
        HIRE(0xFFB8CCF0),
        /** It walks away. */
        BRIBE(0xFFF0D890);

        public final int colour;

        Deal(int colour) {
            this.colour = colour;
        }

        /** The look for a contract's kind. */
        public static Deal of(Contract.Kind kind) {
            if (kind == null) return TRUCE;
            return switch (kind) {
                case HIRE -> HIRE;
                case BRIBE -> BRIBE;
                default -> TRUCE;
            };
        }
    }

    // =========================
    // Sounds
    // =========================

    /** Plays the Chaos Mist sound "name" at 'at' for everyone near. Unknown names play nothing. */
    public static void sound(ServerLevel sl, Vec3 at, String name, float volume, float pitch) {
        SoundEvent event = soundEvent(name);
        if (sl != null && at != null && event != null) Spells.sound(sl, at, event, volume, SpellFx.wobble(pitch));
    }

    /** Plays it so that only 'player' hears it. */
    public static void soundFor(ServerPlayer player, String name, float volume, float pitch) {
        SoundEvent event = soundEvent(name);
        if (player != null && event != null) SpellFx.soundFor(player, player.getEyePosition(), event, volume, SpellFx.wobble(pitch));
    }

    /** The sound event "chaos_mist.<name>", or null. */
    public static SoundEvent soundEvent(String name) {
        RegistryObject<SoundEvent> sound = ModSounds.CHAOS_MIST.get(name);
        if (sound == null || !sound.isPresent()) return null;
        return sound.get();
    }

    // =========================
    // Events: contracts and the ledger (parts 2 and 7)
    // =========================

    /** Under the Table: the offer floats from your hand to the mob (coins for a valuable item, paper otherwise). */
    public static void offer(Player player, LivingEntity mob, ItemStack stack) {
        ServerLevel sl = level(player);
        if (sl == null || mob == null) return;
        Vec3 from = SpellFx.handOf(player, sl), to = SpellFx.middleOf(mob, sl);
        if (from == null || to == null) return;
        boolean rich = stack != null && !stack.isEmpty() && (stack.getRarity().ordinal() > 0 || stack.isEnchanted());
        ParticleShapes.line(sl, rich ? COIN : PAPER, from, to, 3);
        ParticleShapes.burst(sl, WISP, from, 4, .01, .04);
        sound(sl, to, "offer", .8f, 1f);
    }

    /** The deal is struck: its seal rises over the mob, coloured by kind, with a puff of mist round them both. */
    public static void deal(Player player, LivingEntity mob, Deal kind) {
        ServerLevel sl = level(player);
        if (sl == null || mob == null) return;
        Deal deal = kind == null ? Deal.TRUCE : kind;
        ParticleShapes.modelOnHead(sl, SEAL.color(deal.colour), mob, .35, 0f, 0f, 0f);
        Vec3 at = SpellFx.middleOf(mob, sl);
        if (at != null) {
            ParticleShapes.ring(sl, WISP, at, Math.max(.5, mob.getBbWidth()), 14, .03);
            ParticleShapes.burst(sl, GLINT, at, 8, .02, .06);
        }
        sound(sl, mob.position(), "deal", 1f, deal == Deal.BRIBE ? 1.15f : deal == Deal.HIRE ? .9f : 1f);
    }

    /** The mob turns the offer down: a dull puff of smoke. */
    public static void refused(Player player, LivingEntity mob) {
        ServerLevel sl = level(player);
        if (sl == null || mob == null) return;
        Vec3 top = SpellFx.topOf(mob, sl);
        if (top != null) ParticleShapes.burst(sl, FIZZ, top, 6, .01, .04);
        sound(sl, mob.position(), "refused", .9f, 1f);
    }

    /** A deal kept to its term: warm glints rise off the mob and a little gray mist drifts to the holder. */
    public static void kept(Player player, LivingEntity mob) {
        ServerLevel sl = level(player);
        if (sl == null || mob == null) return;
        Vec3 at = SpellFx.middleOf(mob, sl), hand = SpellFx.handOf(player, sl);
        if (at != null) ParticleShapes.burst(sl, GLINT, at, 12, .02, .08);
        if (at != null && hand != null) ParticleShapes.line(sl, WISP, at, hand, 2);
        sound(sl, mob.position(), "kept", .9f, 1f);
    }

    /** Breach: the shadows come for the holder (dark mist boiling up round them, a shackle snapping), the seal cracks. */
    public static void breach(Player player, LivingEntity mob) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        Vec3 at = player.position().add(0, player.getBbHeight() * .5, 0);
        ParticleShapes.sphere(sl, SHADOW, at, 1.1, 26);
        ParticleShapes.spiral(sl, SHADOW, player.position(), 3, 24, .3, 1.4, 1.5, .08);
        ParticleShapes.burst(sl, SHACKLE, at, 3, .05, .12);
        if (mob != null && SpellFx.middleOf(mob, sl) != null) ParticleShapes.modelOnHead(sl, SEAL_BROKEN, mob, .35, 0f, 0f, 0f);
        sound(sl, player.position(), "breach", 1.1f, 1f);
    }

    /** Swindled: the coins vanish into nothing over the mob, a sly little sound. */
    public static void swindled(Player player, LivingEntity mob) {
        ServerLevel sl = level(player);
        if (sl == null || mob == null) return;
        Vec3 top = SpellFx.topOf(mob, sl);
        if (top != null) {
            ParticleShapes.burst(sl, COIN.lifetime(8, 4), top, 5, .03, .08);
            ParticleShapes.burst(sl, FIZZ, top, 4, .01, .03);
        }
        sound(sl, mob.position(), "swindled", .9f, 1f);
    }

    /** The Gray Ledger opens: only the holder hears it. */
    public static void ledger(Player player) {
        if (player instanceof ServerPlayer sp) soundFor(sp, "ledger", .7f, 1f);
    }

    /** A favour called in: a soft line from the helper to the one it owes, for a second and a half. */
    public static void favour(Player player, LivingEntity helper) {
        ServerLevel sl = level(player);
        if (sl == null || helper == null) return;
        SpellFx.tether(sl, FAVOUR_LINE, helper, player, 30);
        Vec3 at = SpellFx.middleOf(helper, sl);
        if (at != null) ParticleShapes.burst(sl, GLINT, at, 8, .02, .06);
        sound(sl, helper.position(), "favour", 1f, 1f);
    }

    // =========================
    // Events: Overseer's Protection and the Pacifying Aura (part 3)
    // =========================

    /** A normal mob's hit bounces back: glass splinters fly off at it. */
    public static void bounce(Player player, Entity attacker) {
        ServerLevel sl = level(player);
        if (sl == null || attacker == null) return;
        Vec3 at = attacker.getBoundingBox().getCenter();
        ParticleShapes.burst(sl, SHARD, at, 6, .05, .12);
        sound(sl, at, "bounce", .7f, 1f);
    }

    /** The barrier stops a Beyonder's hit: a shell of white flashes round the holder, splinters fly at the attacker. */
    public static void barrier(Player player, Entity attacker) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        Vec3 at = player.position().add(0, player.getBbHeight() * .5, 0);
        ParticleShapes.sphere(sl, GLINT, at, 1.2, 24);
        ParticleShapes.sphere(sl, WISP, at, 1.1, 10);
        if (attacker != null) ParticleShapes.burst(sl, SHARD, attacker.getBoundingBox().getCenter(), 8, .05, .14);
        sound(sl, at, "barrier", 1f, 1f);
    }

    /** A weak mob near the holder calms: a faint white puff over it. Call it only when it calms, not every tick. */
    public static void pacified(LivingEntity mob) {
        if (mob == null || !(mob.level() instanceof ServerLevel sl)) return;
        Vec3 top = SpellFx.topOf(mob, sl);
        if (top == null) return;
        ParticleShapes.burst(sl, WISP, top, 3, .005, .02);
        sound(sl, top, "pacify", .4f, 1f);
    }

    // =========================
    // Events: Accusation, Shifting Blame, backfires (part 4)
    // =========================

    /**
     * Something was marked guilty (now 'stacks' stacks): the scales and a verdict flash over it; the sigil itself is
     * drawn by the watch (Hooks.GUILT), so it shows however the stacks change.
     */
    public static void accused(LivingEntity target, int stacks) {
        if (target == null || !(target.level() instanceof ServerLevel sl)) return;
        Vec3 top = SpellFx.topOf(target, sl);
        if (top == null) return;
        ParticleShapes.burst(sl, VERDICT, top.add(0, .3, 0), 2, .01, .02);
        ParticleShapes.burst(sl, SCALE, top, 1, .01, .02);
        sound(sl, top, "accuse", .8f, 1f + .12f * Math.max(0, Math.min(3, stacks) - 1));
        showGuilt(sl, target, Hooks.guilt(target));
    }

    /** Shifting Blame: a hit meant for the holder slides onto 'onto' along a smear of mist. */
    public static void blameShifted(Player player, LivingEntity onto) {
        ServerLevel sl = level(player);
        if (sl == null || onto == null) return;
        Vec3 from = SpellFx.middleOf(player, sl), to = SpellFx.middleOf(onto, sl);
        if (from == null || to == null) return;
        ParticleShapes.slashBetween(sl, BLAME_LINE.lifetime(8), from, to);
        ParticleShapes.burst(sl, WHITE_MIST, from, 6, .02, .05);
        sound(sl, to, "blame", 1f, 1f);
    }

    /** A guilty Beyonder's ability turns back on itself: mist folds in on the caster. */
    public static void backfire(LivingEntity caster) {
        if (caster == null || !(caster.level() instanceof ServerLevel sl)) return;
        Vec3 at = SpellFx.middleOf(caster, sl);
        if (at == null) return;
        ParticleShapes.ring(sl, WHITE_MIST, at, 1.6, 18, -.12);          // drawn inward
        ParticleShapes.burst(sl, RIPPLE, at, 3, .01, .03);
        sound(sl, at, "backfire", 1f, 1f);
    }

    // =========================
    // Events: Uncertainty and the crit that fizzles (part 5); mist form is a state, watched below
    // =========================

    /** A hit that never happened: ripples round the holder, a sound, and their own view flickers. */
    public static void uncertain(Player player) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        Vec3 at = player.position().add(0, player.getBbHeight() * .5, 0);
        ParticleShapes.sphere(sl, RIPPLE, at, .8, 6);
        ParticleShapes.burst(sl, WISP, at, 8, .02, .05);
        sound(sl, at, "uncertain", 1f, 1f);
        ChaosMistFxPacket.send(player, ChaosMistFxPacket.Kind.UNCERTAIN, 0);
    }

    /** An arrow at the holder takes an uncertain path: a puff of mist round them and a whistle. */
    public static void arrowBent(Player player) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        Vec3 at = player.position().add(0, player.getBbHeight() * .6, 0);
        ParticleShapes.burst(sl, WISP, at, 5, .02, .05);
        sound(sl, at, "arrow_bend", .7f, 1f);
    }

    /** An arrow takes an uncertain path: a puff of mist where it turned. */
    public static void arrowBent(Entity arrow) {
        if (arrow == null || !(arrow.level() instanceof ServerLevel sl)) return;
        ParticleShapes.burst(sl, WISP, arrow.position(), 5, .01, .03);
        sound(sl, arrow.position(), "arrow_bend", .7f, 1f);
    }

    /** One of the holder's crits fizzles to a normal hit: dull smoke where it landed. */
    public static void fizzle(Player player, Entity target) {
        ServerLevel sl = level(player);
        if (sl == null || target == null) return;
        Vec3 at = target.getBoundingBox().getCenter();
        ParticleShapes.burst(sl, FIZZ, at, 6, .01, .04);
        sound(sl, at, "fizzle", .7f, 1f);
    }

    // =========================
    // Events: the Vortex (part 6); the web itself is a state, watched below
    // =========================

    /** R inside the web: the holder blinks from 'from' to 'to', mist bursting at both ends. */
    public static void blink(Player player, Vec3 from, Vec3 to) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        if (from != null) {
            ParticleShapes.sphere(sl, WHITE_MIST, from.add(0, .9, 0), .7, 14);
            sound(sl, from, "vortex_blink", .9f, 1.1f);
        }
        if (to != null) {
            ParticleShapes.sphere(sl, WHITE_MIST, to.add(0, .9, 0), .7, 14);
            sound(sl, to, "vortex_blink", .9f, .9f);
        }
        ChaosMistFxPacket.send(player, ChaosMistFxPacket.Kind.BLINK, 0);
    }

    // the last time a share pulse was drawn from each creature, so a flurry of hits draws one, not twenty
    private static final Map<Entity, Long> LAST_SHARE = Collections.synchronizedMap(new WeakHashMap<>());

    /** The web shares a hit: a bright pulse runs from the one hit to every other member. At most every 5 ticks per creature. */
    public static void shared(LivingEntity from, List<? extends LivingEntity> targets) {
        if (from == null || targets == null || !(from.level() instanceof ServerLevel sl)) return;
        long now = sl.getGameTime();
        Long last = LAST_SHARE.get(from);
        if (last != null && now - last < 5) return;
        LAST_SHARE.put(from, now);
        Vec3 a = SpellFx.middleOf(from, sl);
        if (a == null) return;
        for (LivingEntity target : targets) {
            Vec3 b = target == from ? null : SpellFx.middleOf(target, sl);
            if (b != null) ParticleShapes.slashBetween(sl, WEB_PULSE.lifetime(6), a, b);
        }
        sound(sl, a, "vortex_share", .8f, 1f);
    }

    // =========================
    // Events: brokering (part 8)
    // =========================

    /** The first double-tap of a broker: a small gray ring under 'a' for 5 seconds (until the second pick or the time's up). */
    public static void brokerMarked(Player player, LivingEntity a) {
        ServerLevel sl = level(player);
        if (sl == null || a == null) return;
        SpellFx.circleUnder(sl, a, Math.max(.6, a.getBbWidth() * .9), 0xC0C8CCD8, 100, BROKER_MARK_TAG);
        sound(sl, a.position(), "broker_mark", .8f, 1f);
    }

    /**
     * Two creatures brokered into a fight: a stitched line joins them for 'ticks' (or until Hooks.BROKERED says the fight
     * is over, or either dies), a puff of mist at its middle like a handshake, and the pick ring goes.
     */
    public static void brokered(Player player, LivingEntity a, LivingEntity b, int ticks) {
        ServerLevel sl = level(player);
        if (sl == null || a == null || b == null) return;
        ParticleShapes.clearModels(sl, a, BROKER_MARK_TAG);
        int time = ticks > 0 ? ticks : BROKER_TICKS;
        SpellFx.tether(sl, BROKER_LINE,
                () -> Hooks.brokered(a, b) ? SpellFx.middleOf(a, sl) : null,
                () -> SpellFx.middleOf(b, sl), time);
        Vec3 ma = SpellFx.middleOf(a, sl), mb = SpellFx.middleOf(b, sl);
        if (ma != null && mb != null) {
            Vec3 middle = ma.add(mb).scale(.5);
            ParticleShapes.burst(sl, WHITE_MIST, middle, 10, .02, .06);
            ParticleShapes.burst(sl, PAPER, middle, 3, .02, .05);
            sound(sl, middle, "broker", 1f, 1f);
        }
    }

    // =========================
    // States: watched for every holder
    // =========================

    private static final Map<UUID, Watch> WATCHES = new HashMap<>();
    /** Where each holder's mist began (for the trail when they reform). */
    private static final Map<UUID, Vec3> MIST_FROM = new HashMap<>();
    /** The guilty stacks shown over each creature, and when they were last drawn. */
    private static final Map<Entity, long[]> SHOWN_GUILT = Collections.synchronizedMap(new WeakHashMap<>());

    /** What the looks last saw of one holder. */
    private static final class Watch {
        boolean mist, vortex;
    }

    /** True if 'player' has the sphere anywhere on them (hands or inventory). */
    public static boolean carries(Player player) {
        if (player == null) return false;
        if (ChaosMistLook.isSphere(player.getMainHandItem()) || ChaosMistLook.isSphere(player.getOffhandItem())) return true;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) if (ChaosMistLook.isSphere(inventory.getItem(i))) return true;
        return false;
    }

    @SubscribeEvent
    public static void onChaosMistFxTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
        long time = sl.getGameTime() + player.getId();
        if (time % DRAW_EVERY != 0) return;
        Watch watch = WATCHES.get(player.getUUID());
        boolean carries = carries(player);
        if (!carries && watch == null) return;
        if (watch == null) WATCHES.put(player.getUUID(), watch = new Watch());

        boolean mist = Hooks.isMist(player);
        boolean vortex = carries && Hooks.inVortex(player);
        watch.mist = mist;
        watch.vortex = vortex;
        if (mist) drawMist(sl, player);
        if (vortex) drawWeb(sl, player);
        if (!carries) {
            if (!mist && !vortex) WATCHES.remove(player.getUUID());
            return;
        }
        if (time % WATCH_EVERY == 0) {
            watchGuilt(sl, player);
            shimmerContracts(sl, player);
        }
    }

    @SubscribeEvent
    public static void onChaosMistFxLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        WATCHES.remove(event.getEntity().getUUID());
        MIST_FROM.remove(event.getEntity().getUUID());
    }

    // ---- listeners (connect)

    private static boolean connected;

    /**
     * Listens to the parts that tell of their own moments, so each gets its look and sound without calling this class.
     * Once, from ChaosMistWiring (part 9's section); safe to call again.
     */
    public static synchronized void connect() {
        if (connected) return;
        connected = true;
        MistForm.SERVER_PARTICLES = false;                       // the white cloud is drawn here (drawMist)
        MistForm.addListener(new MistForm.Listener() {
            @Override
            public void entered(ServerPlayer player, String source, int ticks) {
                mistEntered(player, source);
            }

            @Override
            public void left(ServerPlayer player, String source, MistForm.End why, Vec3 at) {
                mistLeft(player, source, why, at);
            }
        });
        VortexWeb.onWoven((owner, woven) -> vortexWoven(owner, woven.center()));
        VortexWeb.onEnded((owner, woven, why) -> vortexEnded(owner, woven.center()));
        VortexWeb.onBlink(ChaosMistFx::blink);
        DamageWeb.addSpreadListener((victim, web, hit, share, receivers) -> shared(victim, receivers));
        Contracts.onMade((player, contract) -> {
            LivingEntity mob = mobOf(player, contract);
            if (mob != null) deal(player, mob, Deal.of(contract.kind()));
        });
        Contracts.onKept((player, contract) -> {
            LivingEntity mob = mobOf(player, contract);
            if (mob != null) kept(player, mob);
        });
        Contracts.onBroken((player, contract) -> breach(player, mobOf(player, contract)));
        Contracts.onSwindled((player, mob, all) -> swindled(player, mob));
        Guilt.onChange((target, accuser, before, after) -> {
            if (after > before) accused(target, Hooks.guilt(target));
            else if (target.level() instanceof ServerLevel sl) showGuilt(sl, target, Hooks.guilt(target));
        });
        GuiltBackfire.onBackfire((mob, accuser, ability) -> backfire(mob));
        Uncertainty.onOutcome((player, outcome, source, amount) -> {
            if (outcome == Uncertainty.Outcome.NEVER_HAPPENED) uncertain(player);
            else if (outcome == Uncertainty.Outcome.ARROW_TURNED) arrowBent(player);
        });
        CritFizzle.onFizzle(ChaosMistFx::fizzle);
        GrayBar.onReach(ChaosMistLook.FULL, ChaosMistFx::grayFull);
    }

    /** The mob a contract is with, if it is still in the player's world. */
    private static LivingEntity mobOf(ServerPlayer player, Contract contract) {
        if (contract == null || !(player.level() instanceof ServerLevel sl)) return null;
        return sl.getEntity(contract.mob()) instanceof LivingEntity mob && mob.isAlive() ? mob : null;
    }

    /** Into mist: a rush of it where they stood and a sound (the Vortex's own mist is announced by the Vortex). */
    private static void mistEntered(ServerPlayer player, String source) {
        if (!(player.level() instanceof ServerLevel sl)) return;
        MIST_FROM.put(player.getUUID(), player.position());
        Vec3 middle = player.position().add(0, player.getBbHeight() * .5, 0);
        ParticleShapes.sphere(sl, WHITE_MIST, middle, .9, 28);
        ParticleShapes.burst(sl, WISP, middle, 12, .03, .09);
        if (!MistForm.VORTEX.equals(source)) sound(sl, middle, "mist_form", 1f, 1f);
        ChaosMistLook.paintAll(player);
    }

    /** Out of mist: they gather again where they stand, a trail from where the mist began if they moved. */
    private static void mistLeft(ServerPlayer player, String source, MistForm.End why, Vec3 at) {
        if (!(player.level() instanceof ServerLevel sl) || at == null) return;
        if (why == MistForm.End.DIED || why == MistForm.End.LOGOUT || why == MistForm.End.DIMENSION) return;
        Vec3 middle = at.add(0, player.getBbHeight() * .5, 0);
        ParticleShapes.sphere(sl, WHITE_MIST, middle, .8, 22);
        ParticleShapes.burst(sl, WISP, middle, 10, .02, .07);
        Vec3 origin = MIST_FROM.remove(player.getUUID());
        if (origin != null && origin.distanceToSqr(at) > 1) ParticleShapes.line(sl, WISP, origin.add(0, .9, 0), middle, 2.5);
        if (!MistForm.VORTEX.equals(source)) sound(sl, middle, "mist_reform", 1f, 1f);
        ChaosMistLook.paintAll(player);
    }

    /** The web woven: mist spirals out over it, a ring races across it, and the sphere's fog starts racing. */
    private static void vortexWoven(Player owner, Vec3 centre) {
        ServerLevel sl = level(owner);
        if (sl == null) return;
        Vec3 at = centre == null ? owner.position() : centre;
        ParticleShapes.spiral(sl, WHITE_MIST, at, 4, 48, .5, 4, 2, .12);
        SpellFx.shockRing(sl, at, 8, 0xC0E8ECF4, 14, 0);
        sound(sl, at, "vortex_weave", 1.2f, 1f);
        ChaosMistLook.paintAll(owner);
    }

    /** The web unravels: the mist scatters. */
    private static void vortexEnded(Player owner, Vec3 centre) {
        ServerLevel sl = level(owner);
        if (sl == null) return;
        Vec3 at = centre == null ? owner.position() : centre;
        ParticleShapes.burst(sl, WISP, at.add(0, 1, 0), 16, .03, .1);
        sound(sl, at, "vortex_end", 1f, 1f);
        ChaosMistLook.paintAll(owner);
    }

    /** The Gray bar reaches the top: a soft chime only the holder hears, and the sphere's heart flares. */
    public static void grayFull(ServerPlayer player) {
        if (player == null) return;
        soundFor(player, "gray_full", .6f, 1f);
        ChaosMistLook.paintAll(player);
    }

    /** A holder in mist: a cloud the shape of a body, thickest round the middle, drifting with them. */
    private static void drawMist(ServerLevel sl, ServerPlayer player) {
        var random = sl.getRandom();
        double h = player.getBbHeight(), w = player.getBbWidth();
        for (int i = 0; i < 4; i++) {
            double y = h * (.15 + .75 * random.nextDouble() * random.nextDouble() + .1 * random.nextDouble());
            Vec3 at = player.position().add((random.nextDouble() - .5) * w * 1.4, y, (random.nextDouble() - .5) * w * 1.4);
            ParticleShapes.spawn(sl, i == 0 ? WISP : WHITE_MIST, at, new Vec3((random.nextDouble() - .5) * .02, .006,
                    (random.nextDouble() - .5) * .02));
        }
    }

    /** The web: every member tied to its nearest fellows, mist turning round the middle of it. */
    private static void drawWeb(ServerLevel sl, ServerPlayer player) {
        List<LivingEntity> members = new ArrayList<>();
        for (LivingEntity member : Hooks.members(player)) if (SpellFx.middleOf(member, sl) != null) members.add(member);
        if (members.isEmpty()) return;
        Vec3 centre = Vec3.ZERO;
        for (LivingEntity member : members) centre = centre.add(member.getBoundingBox().getCenter());
        centre = centre.scale(1.0 / members.size());
        for (int[] edge : webEdges(members)) {
            ParticleShapes.slashBetween(sl, WEB_THREAD.lifetime(DRAW_EVERY * 3).sweep(1),
                    members.get(edge[0]).getBoundingBox().getCenter(), members.get(edge[1]).getBoundingBox().getCenter());
        }
        // and the holder, mist inside it, tied to its middle by a single faint thread
        ParticleShapes.slashBetween(sl, WEB_THREAD.color(0x60DDE2EE).lifetime(DRAW_EVERY * 3).sweep(1),
                player.getBoundingBox().getCenter(), centre);
        if (sl.getGameTime() % 6 == 0) ParticleShapes.spiral(sl, WISP, centre, 3, 9, .3, 1.8, 1, .08);
    }

    /**
     * The threads of a web: each member to its WEB_NEIGHBOURS nearest, every pair once (plain maths on their middles,
     * public for the game tests).
     */
    public static List<int[]> webEdges(List<? extends Entity> members) {
        List<Vec3> points = new ArrayList<>();
        for (Entity member : members) points.add(member.getBoundingBox().getCenter());
        return webEdgesOf(points);
    }

    /** The same on bare points. */
    public static List<int[]> webEdgesOf(List<Vec3> points) {
        List<int[]> edges = new ArrayList<>();
        int n = points.size();
        boolean[][] joined = new boolean[n][n];
        for (int i = 0; i < n; i++) {
            Integer[] order = new Integer[n];
            for (int k = 0; k < n; k++) order[k] = k;
            final int from = i;
            java.util.Arrays.sort(order, (x, y) -> Double.compare(points.get(from).distanceToSqr(points.get(x)),
                    points.get(from).distanceToSqr(points.get(y))));
            int tied = 0;
            for (int k = 0; k < n && tied < WEB_NEIGHBOURS; k++) {
                int j = order[k];
                if (j == i) continue;
                tied++;
                int a = Math.min(i, j), b = Math.max(i, j);
                if (joined[a][b]) continue;
                joined[a][b] = true;
                edges.add(new int[]{a, b});
            }
        }
        return edges;
    }

    /** Guilty sigils over every guilty creature near the holder, drawn again when their stacks change. */
    private static void watchGuilt(ServerLevel sl, ServerPlayer player) {
        AABB box = player.getBoundingBox().inflate(WATCH_RANGE);
        for (LivingEntity entity : sl.getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive())) {
            int stacks = Hooks.guilt(entity);
            if (stacks == 0 && !SHOWN_GUILT.containsKey(entity)) continue;
            showGuilt(sl, entity, stacks);
        }
    }

    /** Draws 'stacks' sigils over 'entity' unless that is what it shows already (and they are not about to fade). */
    private static void showGuilt(ServerLevel sl, LivingEntity entity, int stacks) {
        long now = sl.getGameTime();
        long[] shown = SHOWN_GUILT.get(entity);
        if (stacks <= 0) {
            if (shown != null) ParticleShapes.clearModels(sl, entity, GUILT_TAG);
            SHOWN_GUILT.remove(entity);
            return;
        }
        if (shown != null && shown[0] == stacks && now - shown[1] < GUILT_MARK_TICKS - 40) return;
        int shownStacks = Math.min(GUILT_SHOWN_MAX, stacks);
        ModelFx mark = GUILT_MARK.color(GUILT_COLOURS[shownStacks - 1]).lifetime(GUILT_MARK_TICKS);
        SpellFx.overHead(sl, entity, mark, shownStacks, GUILT_TAG);
        SHOWN_GUILT.put(entity, new long[]{stacks, now});
    }

    /** A slow pale shimmer on every creature the holder has a deal with. Only the holder sees it. */
    private static void shimmerContracts(ServerLevel sl, ServerPlayer player) {
        AABB box = player.getBoundingBox().inflate(WATCH_RANGE);
        var random = sl.getRandom();
        for (LivingEntity mob : sl.getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive())) {
            if (!Hooks.bound(player, mob)) continue;
            AABB body = mob.getBoundingBox();
            for (int i = 0; i < 2; i++) {
                Vec3 at = new Vec3(body.minX + random.nextDouble() * body.getXsize(), body.minY + random.nextDouble() * body.getYsize(),
                        body.minZ + random.nextDouble() * body.getZsize());
                ParticleShapes.spawnFor(player, GLINT, at, new Vec3(0, .01, 0));
            }
            if (random.nextFloat() < .15f) ParticleShapes.spawnFor(player, PAPER.lifetime(16, 6),
                    mob.position().add(0, mob.getBbHeight() + .2, 0), new Vec3(0, .02, 0));
        }
    }

    private static ServerLevel level(Entity entity) {
        return entity != null && entity.level() instanceof ServerLevel sl ? sl : null;
    }
}

package net.lukario.circleofinevitability.item.artifacts.death;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pale_emperor.PaleEmperor;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.MeterTooltip;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.LoseYourselfDrawback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The Death Lantern: the Uniqueness of the Death Pathway (the Pale Emperor class in code), a soul lantern whose pale
 * flame is a sliver of Death's authority. Every number lives here; the boons are in DeathLanternBoons, the prices in
 * DeathLanternDrawbacks. docs/SEALED_ARTIFACTS.md describes it for players.
 *
 * Its state (state / power, read by the Death servant):
 *  AWAKE   in the off hand: everything at full strength.
 *  SEALED  anywhere else in the inventory (the main hand too): its might, protection, kill healing, boons, flame
 *          growth and most prices at half (Uniqueness.potency), casts half as fast, and the flame gutters.
 *  NONE    not on them.
 *
 * Carried, it lends every Pale Emperor ability (keys 2-7 are wheels), cast every 0.2 s awake (0.4 s sealed) for no
 * spirituality. Awake you take 80% less damage, deal x1.75 and each kill heals 30% of the victim's maximum health
 * (sealed: 40% less, x1.375, 15%). A Death servant rises at your side while you carry it (the servant is its own task:
 * DeathServant reads state and power).
 *
 * Its meter is the Flame, 1 point every 8 s carried awake (every 16 s sealed), and a little per cast. Its bearer never
 * sees it as a number or a level (Uniqueness.hiddenMeter): the flame on the HUD and the lantern's own flame and glass
 * take the colour of colour(flame), from bone white through teal and grave green to underworld violet:
 *  Flicker            0+  Sequence 3-9. Cold of the grave (fewer hearts), the living recoil, the flame gutters (sealed).
 *  Pale Flame        25+  + death calls (less healing), no sleep; the Withering Touch wakes.
 *  Ferryman's Light  50+  Sequence 1-2. + the underworld reaches for you; Undying wakes.
 *  Eternal Sleep     75+  Sequence 0. Bound for good. You lose yourself. At 100: eternal sleep in 3 minutes.
 * Put away before Eternal Sleep, the flame pales 0.5 a second.
 */
public final class DeathLantern {
    public static final String ID = "death_lantern";
    public static final int FLICKER = 0, PALE_FLAME = 1, FERRYMANS_LIGHT = 2, ETERNAL_SLEEP = 3;
    static final String[] LEVELS = {"Flicker", "Pale Flame", "Ferryman's Light", "Eternal Sleep"};

    /** Where the lantern is: AWAKE in the off hand, SEALED anywhere else on the player, NONE not on them. */
    public enum State { NONE, SEALED, AWAKE }

    public static final float AWAKE_POWER = 1f, SEALED_POWER = .5f;

    /** The flame's colour at 0, 25, 50, 75 and 100: the levels start at the first four. Read only by colour. */
    static final int[] FLAME_COLOURS = {0xE8F0FF, 0x8FE3C8, 0x4FC86A, 0x8A4CD0, 0x3A1466};
    /** The colour moves in steps of this much flame (so the item is not re-sent every second). */
    static final double FLAME_COLOUR_STEP = 5;

    // ---------- boons (awake numbers; sealed they are multiplied by SEALED_POWER unless said otherwise)
    public static final int SOULS_MAX_AWAKE = 24, SOULS_MAX_SEALED = 12;     // souls the lantern holds
    public static final int SOULS_PER_KILL = 1, SOULS_PER_GREAT_KILL = 5;     // a player or a boss gives more
    public static final int LAST_LIGHT_SOULS_AWAKE = 6, LAST_LIGHT_SOULS_SEALED = 12;
    public static final float LAST_LIGHT_HEALTH = .4f;                         // of max health (x power)
    public static final int LAST_LIGHT_COOLDOWN = 20 * 120;
    public static final double PALE_LIGHT_SEALED_REACH = 8;                   // sealed: the dead still notice you this close
    public static final int PALE_LIGHT_GRUDGE = 20 * 10;                      // struck undead hold a grudge this long
    public static final double SPIRIT_SIGHT_RADIUS = 32;                      // sealed: 16
    public static final float WITHERING_UNDEAD_BONUS = .6f;                   // +60% on undead (sealed +30%)
    public static final int WITHERING_TICKS = 60;                             // Wither II awake, I sealed
    public static final float UNDYING_BELOW = .3f;                            // of max health
    public static final int UNDYING_TICKS = 20 * 6, UNDYING_COOLDOWN = 20 * 40;

    // ---------- prices
    public static final float COLD_HEARTS = 3;                               // max health lost, in hearts (x strength)
    public static final int GUTTER_SECONDS = 30;                              // sealed: the flame feeds this often
    public static final float GUTTER_DAMAGE = 3f;                             //   on you, when no soul is left to feed it
    public static final float DEATH_CALLS_HEALING = .4f;                      // healing lost (x strength)
    public static final int[] HANDS_SECONDS = {0, 0, 40, 25};                 // the underworld reaches, by level
    public static final float HANDS_DAMAGE = 4f;
    public static final int HANDS_SLOW_TICKS = 60;
    public static final int ETERNAL_SLEEP_SECONDS = 180, ETERNAL_SLEEP_KILL_BUYS = 10;

    public static final DeathLanternBoons.Seal SEAL = new DeathLanternBoons.Seal();
    public static final DeathLanternBoons.Servant SERVANT = new DeathLanternBoons.Servant();
    public static final DeathLanternBoons.PaleLight PALE_LIGHT = new DeathLanternBoons.PaleLight();
    public static final DeathLanternBoons.SoulHarvest SOUL_HARVEST = new DeathLanternBoons.SoulHarvest();
    public static final DeathLanternBoons.LastLight LAST_LIGHT = new DeathLanternBoons.LastLight();
    public static final DeathLanternBoons.SpiritSight SPIRIT_SIGHT = new DeathLanternBoons.SpiritSight();
    public static final DeathLanternBoons.WitheringTouch WITHERING_TOUCH = new DeathLanternBoons.WitheringTouch(PALE_FLAME);
    public static final DeathLanternBoons.Undying UNDYING = new DeathLanternBoons.Undying(FERRYMANS_LIGHT);

    public static final DeathLanternDrawbacks.ColdOfTheGrave COLD = new DeathLanternDrawbacks.ColdOfTheGrave();
    public static final DeathLanternDrawbacks.LivingRecoil LIVING_RECOIL = new DeathLanternDrawbacks.LivingRecoil();
    public static final DeathLanternDrawbacks.FlameGutters GUTTERS = new DeathLanternDrawbacks.FlameGutters();
    public static final DeathLanternDrawbacks.DeathCalls DEATH_CALLS = new DeathLanternDrawbacks.DeathCalls(PALE_FLAME);
    public static final DeathLanternDrawbacks.NoWaking NO_WAKING = new DeathLanternDrawbacks.NoWaking(PALE_FLAME);
    public static final DeathLanternDrawbacks.UnderworldReaches UNDERWORLD = new DeathLanternDrawbacks.UnderworldReaches(FERRYMANS_LIGHT);
    public static final DeathLanternDrawbacks.EternalSleep ETERNAL = new DeathLanternDrawbacks.EternalSleep();

    public static final Uniqueness UNIQUENESS = Uniqueness.create(ID, "The Death Lantern")
            .pathway(PaleEmperor.PATHWAY, 2, 3, 4, 5, 6, 7)                                  // keys 2-7 are wheels
            .meter("Flame")
            .hiddenMeter(DeathLantern::colour)                                                // no number: judge it by colour
            .level(LEVELS[FLICKER], 0, FLAME_COLOURS[0])
            .level(LEVELS[PALE_FLAME], 25, FLAME_COLOURS[1])
            .level(LEVELS[FERRYMANS_LIGHT], 50, FLAME_COLOURS[2])
            .level(LEVELS[ETERNAL_SLEEP], 75, FLAME_COLOURS[3])
            .gate(sequence -> sequence == 0 ? ETERNAL_SLEEP : sequence <= 2 ? FERRYMANS_LIGHT : FLICKER)
            .noReturnFrom(ETERNAL_SLEEP)
            .corruption(1 / 8.0,                                                              // per second carried (awake)
                    sequence -> sequence == 0 ? .5 : sequence <= 2 ? .25 : sequence <= 4 ? .1 : .05,  // per cast
                    .5)                                                                       // faded per second put away
            .cooldown(4)                                                                      // 0.2 s awake, 0.4 s sealed
            .damageTaken(.2f)                                                                 // 80% less awake
            .damageDealt(1.75f)
            .killHeal(.3f)
            .potency(DeathLantern::power)                                                     // sealed: half of everything
            .hudIcon("death_lantern/flame")
            .boon(SEAL)
            .boon(SERVANT)
            .boon(PALE_LIGHT)
            .boon(SOUL_HARVEST)
            .boon(LAST_LIGHT)
            .boon(SPIRIT_SIGHT)
            .boon(WITHERING_TOUCH)
            .boon(UNDYING)
            .drawback(COLD)
            .drawback(LIVING_RECOIL)
            .drawback(GUTTERS)
            .drawback(DEATH_CALLS)
            .drawback(NO_WAKING)
            .drawback(UNDERWORLD)
            .drawback(new LoseYourselfDrawback(ETERNAL_SLEEP, 20, 6, .1f, .3f).levelName(LEVELS[ETERNAL_SLEEP])
                    .cry(" speaks softly to someone who died long ago."))
            .drawback(ETERNAL)
            .effects(new Uniqueness.Effects() {
                @Override
                public void cast(ServerLevel level, ServerPlayer player, UniquePower power) {
                    Vec3 at = lanternPos(player);
                    level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y, at.z, 8, .1, .15, .1, .01);
                    level.sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z, 2, .1, .1, .1, .02);
                }

                @Override
                public void levelReached(ServerLevel level, ServerPlayer player, Uniqueness.Level reached) {
                    Vec3 at = player.position();
                    level.sendParticles(ParticleTypes.SOUL, at.x, at.y + 1, at.z, 30, .6, .9, .6, .02);
                    level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y + 1, at.z, 30, .5, .8, .5, .01);
                    Spells.sound(level, at, SoundEvents.SOUL_ESCAPE.value(), 1.2f, .6f);
                }
            });

    static {
        UNIQUENESS.tooltip(MeterTooltip.of(UNIQUENESS, "the Death Pathway"));
    }

    private DeathLantern() {}

    // ---------- the state (contract with the Death servant)

    /** True if this stack is the Death Lantern. */
    public static boolean isLantern(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof UniquenessItem item && item.uniqueness() == UNIQUENESS;
    }

    /** AWAKE in the off hand, SEALED anywhere else on the player, NONE when they do not carry it. Client and server. */
    public static State state(Player player) {
        if (player == null) return State.NONE;
        if (isLantern(player.getOffhandItem())) return State.AWAKE;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++)
            if (isLantern(inventory.getItem(i))) return State.SEALED;
        if (isLantern(player.containerMenu.getCarried())) return State.SEALED;
        return State.NONE;
    }

    /** 1.0 awake, 0.5 sealed, 0 when not carried. */
    public static float power(Player player) {
        return switch (state(player)) {
            case AWAKE -> AWAKE_POWER;
            case SEALED -> SEALED_POWER;
            case NONE -> 0f;
        };
    }

    /** The flame's colour for this much flame (0..100): a blend between FLAME_COLOURS, in steps of FLAME_COLOUR_STEP. */
    public static int colour(double flame) {
        double stepped = Math.floor(Math.clamp(flame, 0, 100) / FLAME_COLOUR_STEP) * FLAME_COLOUR_STEP;
        double at = stepped / 25;
        int from = Math.min((int) at, FLAME_COLOURS.length - 2);
        double t = at - from;
        int a = FLAME_COLOURS[from], b = FLAME_COLOURS[from + 1], rgb = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int ca = a >> shift & 0xFF, cb = b >> shift & 0xFF;
            rgb |= (int) Math.round(ca + (cb - ca) * t) << shift;
        }
        return rgb;
    }

    /** The flame's colour for this player. */
    public static int colour(ServerPlayer player) {
        return colour(UNIQUENESS.corruption(player));
    }

    /**
     * Dresses the stack: the sealed model (chains, padlock, paper seal, a dim ember) or the burning one, its flame and
     * glass tinted with the flame's colour. items/death_lantern.json picks the model by custom_model_data flag 0 and
     * tints by colour 0. Only touches the stack when its look changes.
     */
    public static void appearance(ItemStack stack, boolean sealed, int rgb) {
        if (!isLantern(stack)) return;
        CustomModelData now = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        if (now != null && now.flags().equals(List.of(sealed)) && now.colors().equals(List.of(rgb))) return;
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(sealed), List.of(), List.of(rgb)));
    }

    /** True if the stack shows the sealed model. */
    public static boolean looksSealed(ItemStack stack) {
        CustomModelData data = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        return data != null && !data.flags().isEmpty() && data.flags().getFirst();
    }

    /** The colour the stack's flame is tinted with (the first colour when it was never set). */
    public static int shownColour(ItemStack stack) {
        CustomModelData data = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        return data == null || data.colors().isEmpty() ? FLAME_COLOURS[0] : data.colors().getFirst();
    }

    /** The flame's level index (0 Flicker .. 3 Eternal Sleep) of this player (never shown to them as such). */
    public static int level(ServerPlayer player) {
        return UNIQUENESS.levelAt(UNIQUENESS.corruption(player));
    }

    /** The souls the lantern holds for this player (Soul Harvest). */
    public static int souls(ServerPlayer player) {
        return UNIQUENESS.state(player).getIntOr(DeathLanternBoons.SOULS, 0);
    }

    /** Takes up to 'count' souls; returns how many were there to take. */
    public static int takeSouls(ServerPlayer player, int count) {
        int have = souls(player);
        int taken = Math.min(have, Math.max(0, count));
        UNIQUENESS.state(player).putInt(DeathLanternBoons.SOULS, have - taken);
        return taken;
    }

    /** Where the flame hangs: the off hand awake, the hip sealed. */
    static Vec3 lanternPos(Player player) {
        double yaw = Math.toRadians(player.getYRot());
        boolean awake = state(player) == State.AWAKE;
        double left = awake ? .4 : .3, forward = awake ? .3 : .05;            // facing (-sin, cos); left is (cos, sin)
        return player.position().add(Math.cos(yaw) * left - Math.sin(yaw) * forward, awake ? .9 : .7,
                Math.sin(yaw) * left + Math.cos(yaw) * forward);
    }
}

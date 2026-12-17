package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.StandBack;
import net.lukario.circleofinevitability.combat.Weighted;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.BiConsumer;

/**
 * Miracle (the Fool, Sequence 2, Miracle Invoker): the people's wishes, turned into a miracle when you need one.
 *
 * Each hostile you kill near villagers (one within WISH_RADIUS blocks of the kill) adds a Wish, up to WISHES_MAX. With
 * WISHES_NEEDED Wishes, the next blow that would kill you becomes a miracle instead: you stand up at full health
 * (StandBack), foes within THROW_RADIUS are thrown away, and the Wishes are spent. Wishes come out a little distorted,
 * so a random harmless oddity happens too (ODDITIES: flowers burst from the grass, a cake falls at your feet, bells
 * ring out of nowhere, the thrown foes glow, you drift up like a feather, paper snows down). Each Miracle fills the
 * Bizarreness meter (the uniqueness's corruption) by MIRACLE_BIZARRENESS.
 *
 * A death save: it asks FoolDeaths.allowed first (no /kill, nothing that strikes through every protection, never the mask's own price),
 * and part 1 orders it after the Paper Figurine and Marionette Interchange and before Resurrection. It works from the
 * corruption level the mask's gate gives Sequence 2 (SEQUENCE), like every Fool power.
 */
public final class FoolMiracle implements UniquenessBoon {
    /** Miracle Invoker. */
    public static final int SEQUENCE = 2;
    /** A villager this close (blocks) to a hostile's death turns the kill into a Wish. */
    public static final double WISH_RADIUS = 32;
    /** Wishes it takes to turn a death into a miracle. */
    public static final int WISHES_NEEDED = 5;
    /** Wishes kept at most (the rest are lost). */
    public static final int WISHES_MAX = 9;
    /** Health share (0..1) you stand up with after a miracle. */
    public static final float MIRACLE_HEALTH = 1f;
    /** Ticks of grace (Resistance V) after a miracle. */
    public static final int MIRACLE_GRACE = 60;
    /** Foes this close (blocks) are thrown away. */
    public static final double THROW_RADIUS = 8;
    /** How hard (blocks per tick sideways) and how high they are thrown. */
    public static final double THROW_STRENGTH = 1.8, THROW_LIFT = .7;
    /** What one Miracle adds to the Bizarreness meter (corruption, 0..100). */
    public static final double MIRACLE_BIZARRENESS = 12;
    /** Seconds the oddities that last (glow, drift, snow) go on. */
    public static final int ODDITY_SECONDS = 8;

    /** Wielder.state keys. */
    public static final String WISHES = "fool_wishes", MIRACLES = "fool_miracles";

    public static final FoolMiracle BOON = new FoolMiracle();

    private FoolMiracle() {}

    // ---------- the gate and the tooltip

    @Override
    public int minLevel() {
        return net.lukario.circleofinevitability.item.artifacts.uniqueness.StandardMeter.gate(SEQUENCE);
    }

    @Override
    public boolean worksFor(Wielder w) {
        return w.empowered() && w.corruptionLevel() >= w.uniqueness().requiredLevel(SEQUENCE) && w.uniqueness().inForm(this, w);
    }

    @Override
    public Component describe() {
        return Component.literal("Miracle (Sequence " + SEQUENCE + "): each hostile you kill near villagers adds a Wish (at most "
                + WISHES_MAX + "). With " + WISHES_NEEDED + ", the next blow that would kill you becomes a miracle: full health, the foes "
                + "around you thrown away, and something odd but harmless happens. Fills the Bizarreness meter.");
    }

    // ---------- Wishes

    /** The Wishes saved up now. */
    public static int wishes(Wielder w) {
        return Math.clamp(w.state().getIntOr(WISHES, 0), 0, WISHES_MAX);
    }

    /** Sets the Wishes (0..WISHES_MAX). */
    public static void setWishes(Wielder w, int wishes) {
        w.state().putInt(WISHES, Math.clamp(wishes, 0, WISHES_MAX));
    }

    /** True when the next death would be a miracle (enough Wishes). */
    public static boolean ready(Wielder w) {
        return wishes(w) >= WISHES_NEEDED;
    }

    /** How many miracles this wielder has had (for the tooltip and the downsides). */
    public static int miracles(Wielder w) {
        return w.state().getIntOr(MIRACLES, 0);
    }

    /** True when 'victim' counts for a Wish: a hostile thing (Spells.isEvil), not a player, killed with a villager near. */
    public static boolean wishFor(ServerLevel level, LivingEntity victim) {
        if (victim instanceof net.minecraft.world.entity.player.Player || !Spells.isEvil(victim)) return false;
        return !level.getEntitiesOfClass(AbstractVillager.class, victim.getBoundingBox().inflate(WISH_RADIUS),
                v -> v.isAlive() && v.distanceToSqr(victim) <= WISH_RADIUS * WISH_RADIUS).isEmpty();
    }

    @Override
    public void killed(Wielder w, LivingEntity victim) {
        if (!wishFor(w.level(), victim)) return;
        int before = wishes(w);
        if (before >= WISHES_MAX) return;
        setWishes(w, before + 1);
        int now = before + 1;
        FoolMiracleFx.wished(w.level(), victim.position(), w.player(), now >= WISHES_NEEDED);
        w.player().sendOverlayMessage(Component.literal("A villager's wish reaches you. Wishes: " + now + "/" + WISHES_NEEDED)
                .withStyle(now >= WISHES_NEEDED ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        if (before < WISHES_NEEDED && now >= WISHES_NEEDED) w.reveal(this);
    }

    // ---------- the miracle

    @Override
    public boolean savesFromDeath(Wielder w, DamageSource source) {
        ServerPlayer player = w.player();
        if (!ready(w) || !FoolDeaths.allowed(w, source)) return false;
        setWishes(w, wishes(w) - WISHES_NEEDED);
        w.state().putInt(MIRACLES, miracles(w) + 1);

        ServerLevel level = w.level();
        Vec3 at = player.position();
        if (!StandBack.safeHere(player)) {                                    // the void, lava: the miracle sets you down
            Vec3 spot = StandBack.spotNear(player, at);
            if (spot != null) StandBack.place(player, spot);
        }
        StandBack.up(player, MIRACLE_HEALTH, MIRACLE_GRACE);
        List<LivingEntity> thrown = Spells.foesAround(player, level, player.position(), THROW_RADIUS).stream()
                .filter(foe -> !Spells.isFriend(player, foe)).toList();
        for (LivingEntity foe : thrown) Spells.push(foe, player.position(), THROW_STRENGTH, THROW_LIFT);
        w.uniqueness().addCorruption(player, MIRACLE_BIZARRENESS);

        FoolMiracleFx.miracle(level, player);
        Oddity oddity = oddity(player.getRandom()::nextInt);
        oddity.happen().accept(player, thrown);
        player.sendSystemMessage(Component.literal("A miracle. " + oddity.words()).withStyle(ChatFormatting.GOLD));
        w.reveal(this);
        return true;
    }

    // ---------- the oddities (harmless, a little distorted)

    /** One harmless oddity: its weight, what the player is told, what happens (the player, the foes thrown). */
    public record Oddity(String id, int weight, String words, BiConsumer<ServerPlayer, List<LivingEntity>> happen) {}

    /** Every oddity a miracle may bring. */
    public static final List<Oddity> ODDITIES = List.of(
            new Oddity("flowers", 3, "Flowers burst from the ground around you.", (p, thrown) -> {
                if (p.level() instanceof ServerLevel level) {
                    Spells.growPlants(p, level, p.position(), 6, 24);
                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + .5, p.getZ(), 30, 3, .5, 3, 0);
                }
            }),
            new Oddity("cake", 2, "A cake falls out of the sky at your feet.", (p, thrown) -> {
                if (!(p.level() instanceof ServerLevel level)) return;
                ItemEntity cake = new ItemEntity(level, p.getX(), p.getY() + 3, p.getZ(), new ItemStack(Items.CAKE));
                cake.setDefaultPickUpDelay();
                level.addFreshEntity(cake);
            }),
            new Oddity("bells", 3, "Somewhere, bells ring for no one.", (p, thrown) -> {
                if (!(p.level() instanceof ServerLevel level)) return;
                Later.times(level, 0, 6, 6, i -> {
                    Vec3 at = p.position();
                    Spells.sound(level, at, SoundEvents.NOTE_BLOCK_BELL.value(), 1f, .7f + i * .15f);
                    level.sendParticles(ParticleTypes.NOTE, at.x, at.y + 2.2, at.z, 1, .3, .2, .3, 1);
                });
            }),
            new Oddity("glow", 2, "Everything you threw away is glowing.", (p, thrown) -> {
                for (LivingEntity foe : thrown)
                    if (foe.isAlive()) foe.addEffect(new MobEffectInstance(MobEffects.GLOWING, ODDITY_SECONDS * 20, 0, true, false), p);
            }),
            new Oddity("feather", 2, "For a moment you weigh no more than a feather.", (p, thrown) -> {
                p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 25, 0, true, false));
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, ODDITY_SECONDS * 20, 0, true, false));
            }),
            new Oddity("paper", 2, "Paper snows down out of a clear sky.", (p, thrown) -> {
                if (!(p.level() instanceof ServerLevel level)) return;
                Later.repeat(level, 5, ODDITY_SECONDS * 20, tick -> {
                    if (!p.isAlive() || p.level() != level) return false;
                    level.sendParticles(ParticleTypes.WHITE_ASH, p.getX(), p.getY() + 4, p.getZ(), 20, 4, .5, 4, 0);
                    return true;
                });
            }));

    /** A random oddity by weight. */
    public static Oddity oddity(java.util.function.IntUnaryOperator nextInt) {
        Oddity picked = Weighted.pick(ODDITIES, Oddity::weight, nextInt);
        return picked != null ? picked : ODDITIES.getFirst();
    }

    /** The oddity with this id (tests), or null. */
    public static Oddity oddity(String id) {
        for (Oddity each : ODDITIES) if (each.id().equals(id)) return each;
        return null;
    }
}

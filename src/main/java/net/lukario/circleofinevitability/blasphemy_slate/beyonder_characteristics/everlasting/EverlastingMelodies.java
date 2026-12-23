package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.combat.HeldActions;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AttackTempo;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.ConjuredArmor;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Tempo;
import net.lukario.circleofinevitability.status.Weight;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * The melodies of key 4, one for each gate: what every bar does, what the climax does, what is sung. EverlastingSongs sings them.
 *
 * To add a melody, or to change one: one chain below.
 *
 *   melody(Heaven.LEAD).describes("Hover text.")
 *           .verse("First bar,", "second,", "third,", "fourth,", "and the climax.")      // as many verses as you like
 *           .resonance(6)                                  // what a bar leaves in every enemy that hears it (the default)
 *           .bar(song -> song.enemies(one -> song.hurt(one, 2)))        // bars 1 to 4: song.bar is 0 to 3
 *           .climax(song -> song.enemies(one -> song.hurt(one, 10)))    // the fifth
 *
 * 'song' is a Sung: who hears it, and its strength (which hurt, heal and hold already count in).
 */
final class EverlastingMelodies {

    /** A bar, and how long what it brings lasts: a little longer, so that nothing flickers between two bars (ticks). */
    static final int BAR = 40, LASTS = BAR + 15;
    /** What one bar leaves in every enemy that hears it. */
    static final float RESONANCE = 6, UNSUNG_RESONANCE = 12;

    // Dirge
    static final float DIRGE = 2, DIRGE_CLIMAX = 10;
    static final int DIRGE_HOLD = 40;
    static final double SINKS = 0.6, PRESSED = 1.6;
    // Serenade
    static final float SERENADE = 2, SERENADE_CLIMAX = 8, SERENADE_WEAK = 0.2f;
    static final int SERENADE_LIMP = 60;
    // Anthem
    static final float ANTHEM_SHIELD = 6, ANTHEM_CLIMAX = 14;
    static final int ANTHEM_SHIELD_TICKS = 400;
    static final double ANTHEM_THROW = 1.3;
    // Capriccio
    static final float CAPRICCIO_MISS = 0.25f, CAPRICCIO_DIZZY = 0.5f, CAPRICCIO_BACK = 0.05f;
    static final int CAPRICCIO_DIZZY_TICKS = 60;
    static final double CAPRICCIO_SPIN = 6;
    // War Song
    static final float WAR_MIGHT = 0.15f, WAR_TURN = 0.2f, WAR_TURN_DEEPER = 0.25f;
    static final double WAR_NEIGHBOUR = 6;
    static final int WAR_BRAWL = 100;
    // Lullaby
    static final double LULLABY_SLOW = 0.12, LULLABY_SLOWEST = 0.35;
    static final int LULLABY_SLEEP = 100, LULLABY_LOST = 100;
    // Aria of the Rising Sun
    static final float ARIA = 2, ARIA_CLIMAX = 16;
    static final double ARIA_SLOW = 0.1;
    static final int ARIA_THOUGHT = 5, ARIA_BLIND = 60, ARIA_BURN = 100, ARIA_LOST = 60;
    // The Unsung
    static final float UNSUNG = 10, UNSUNG_CLIMAX = 60;

    /** How much later whoever has the sun in their mind casts (ticks), and until when. */
    private record Dazzled(int late, long until) {}
    private static final Map<UUID, Dazzled> DAZZLED = new HashMap<>();
    /** Whoever does more harm because of a War Song: how much more, and until when. */
    private record Roused(float more, long until) {}
    private static final Map<UUID, Roused> ROUSED = new HashMap<>();

    private EverlastingMelodies() {}

    /** One melody. */
    static final class Melody {
        final Heaven heaven;
        String description = "";
        float resonance = RESONANCE;
        /** Nobody sees who sings, and the words come out of somebody else's mouth. */
        boolean silent;
        List<String[]> verses = List.of();
        Consumer<Sung> bar = song -> {}, climax = song -> {};

        private Melody(Heaven heaven) { this.heaven = heaven; }

        private Melody describes(String text) { description = text; return this; }
        private Melody resonance(float each) { resonance = each; return this; }
        private Melody silent() { silent = true; return this; }
        private Melody bar(Consumer<Sung> action) { bar = action; return this; }
        private Melody climax(Consumer<Sung> action) { climax = action; return this; }
        private Melody verse(String... lines) {
            verses = new ArrayList<>(verses);
            verses.add(lines);
            return this;
        }

        /** The line for this bar of this round. */
        String line(int round, int bar) {
            if (verses.isEmpty()) return "";
            String[] verse = verses.get(round % verses.size());
            return bar < verse.length ? verse[bar] : "";
        }
    }

    private static final Map<Heaven, Melody> ALL = new LinkedHashMap<>();

    private static Melody melody(Heaven heaven) {
        Melody melody = new Melody(heaven);
        ALL.put(heaven, melody);
        return melody;
    }

    static Melody of(Heaven heaven) {
        return ALL.get(heaven);
    }

    // =========================
    // The melodies
    // =========================

    static {
        melody(Heaven.LEAD)
                .describes("Every bar wears enemies down and weighs on them: slow, no jumping, and what flies sinks. Climax: all of them are pressed to the ground and held for 2 seconds.")
                .verse("Put it down, put it down,", "whatever you were carrying.", "The ground has room,", "the ground has time,", "and it was always going to be you.")
                .verse("One bell for the morning,", "one bell for the door,", "one for the name", "they do not say any more,", "and one that is still falling.")
                .bar(song -> song.enemies(one -> {
                    song.hurt(one, DIRGE);
                    Weight.put(one, 1, LASTS);
                    sink(one, SINKS);
                }))
                .climax(song -> song.enemies(one -> {
                    sink(one, PRESSED);
                    song.root(one, DIRGE_HOLD, RootRestriction.MOVE, RootRestriction.JUMP);
                    Weight.put(one, 2, LASTS);
                    song.hurt(one, DIRGE_CLIMAX);
                }));

        melody(Heaven.TIN)
                .describes("Every bar heals you and your friends, and enemies hit 20% weaker. Climax: a great healing that also cleanses, and whoever is Moved (50 Resonance) lays down its arms for 3 seconds.")
                .verse("I kept you a chair,", "I kept you some bread,", "I kept every word", "that you wish you had said,", "so come in, it is late.")
                .verse("There is dust on the sword", "and a leaf in the hall.", "You can stay for the evening.", "You can stay for it all.", "Nobody is counting.")
                .bar(song -> {
                    song.friends(friend -> song.heal(friend, SERENADE));
                    song.enemies(one -> Enfeebled.apply(one, "everlasting_serenade", Math.min(0.6f, SERENADE_WEAK * song.strength()), LASTS));
                })
                .climax(song -> {
                    song.friends(friend -> {
                        song.heal(friend, SERENADE_CLIMAX);
                        Spells.cleanse(friend);
                    });
                    song.enemies(one -> {
                        int ticks = song.isMoved(one) ? song.hold(one, SERENADE_LIMP) : 0;
                        if (ticks > 0 && Slumber.put(one, ticks, Slumber.Kind.LIMP)) EverlastingFx.laysDownArms(song.sl, one, ticks);
                    });
                });

        melody(Heaven.BRONZE)
                .describes("You and your friends have Strength and Resistance for as long as you sing. Climax: 3 hearts of absorption for each of you, and enemies are thrown back.")
                .verse("Stand up, stand straight,", "the hill is ours,", "and if it is not", "we will not say so,", "and nobody will ask!")
                .verse("We came on foot,", "we came in rain,", "we came with half", "of what we needed,", "and look who is running!")
                .bar(song -> song.friends(friend -> {
                    Spells.keepEffect(friend, MobEffects.STRENGTH, 0, LASTS * 2);
                    Spells.keepEffect(friend, MobEffects.RESISTANCE, 0, LASTS * 2);
                }))
                .climax(song -> {
                    song.friends(friend -> ConjuredArmor.of("everlasting_anthem").lasts(ANTHEM_SHIELD_TICKS).absorption(ANTHEM_SHIELD * song.strength()).wear(friend));
                    song.enemies(one -> {
                        song.hurt(one, ANTHEM_CLIMAX);
                        if (one.isAlive()) Spells.push(one, song.mouthNear(one).position(), ANTHEM_THROW, 0.4);
                    });
                });

        melody(Heaven.IRON)
                .describes("You and your friends run and work faster, and a quarter of all enemy blows miss. Climax: every enemy is spun off to somewhere within 6 blocks and is dizzy, and a little spirituality comes back to you.")
                .verse("Left foot, right hat,", "who has got my other shoe,", "it was here, it was there,", "it was dancing with you,", "round you go!")
                .verse("The letter came late", "and the postman came twice,", "the second was wearing", "the first one's advice,", "catch him if you can!")
                .bar(song -> {
                    song.friends(friend -> {
                        Spells.keepEffect(friend, MobEffects.SPEED, 1, LASTS * 2);
                        Spells.keepEffect(friend, MobEffects.HASTE, 0, LASTS * 2);
                    });
                    song.enemies(one -> Falter.apply(one, "everlasting_capriccio", CAPRICCIO_MISS * song.strength(), LASTS));
                })
                .climax(song -> {
                    song.enemies(one -> {
                        Vec3 spot = SafeSpots.randomStandSpot(song.sl, one.position(), 2, CAPRICCIO_SPIN, song.singer.getRandom());
                        if (spot != null) Teleport.of(one).fallGuard(20).go(song.sl, spot);
                        int dizzy = song.hold(one, CAPRICCIO_DIZZY_TICKS);
                        Falter.apply(one, "everlasting_dizzy", CAPRICCIO_DIZZY, dizzy);
                        Spells.keepEffect(one, MobEffects.NAUSEA, 0, dizzy);
                        Spells.keepEffect(one, MobEffects.SLOWNESS, 1, dizzy);
                    });
                    Spells.giveSpirituality(song.singer, Spells.maxSpiritualityOf(song.singer) * CAPRICCIO_BACK * song.strength());
                });

        melody(Heaven.MIXED)
                .describes("You and your friends do 15% more harm. Every bar each enemy may lose its temper and strike its nearest neighbour, more likely the deeper your voice sits in it. Climax: all of them turn on each other for 5 seconds.")
                .verse("Beat it, beat it,", "the drum is a door,", "and what is behind it", "has been here before,", "let it in!")
                .verse("Who pushed you? He did.", "Who laughed at you? He.", "Who sold you for silver", "to somebody like me?", "Him!")
                .bar(song -> {
                    song.friends(friend -> ROUSED.put(friend.getUUID(), new Roused(WAR_MIGHT * song.strength(), song.sl.getGameTime() + LASTS)));
                    song.enemies(one -> {
                        float chance = (WAR_TURN + WAR_TURN_DEEPER * Resonance.of(song.singer, one) / Resonance.MAX) * song.strength();
                        if (song.singer.getRandom().nextFloat() < chance) strikeNeighbour(song, one);
                    });
                })
                .climax(song -> {
                    Taunt.brawl(song.enemies, Math.round(WAR_BRAWL * Math.min(1, song.strength())), song.singer.getRandom());
                    song.enemies(one -> strikeNeighbour(song, one));
                });

        melody(Heaven.SILVER)
                .describes("It does no harm: every bar enemies grow drowsier and slower. Climax: whoever is Moved (50 Resonance) falls asleep for 5 seconds, deeply if it is Enthralled, and the others forget whom they were after.")
                .verse("Hush, the lamp is low,", "hush, the road is long,", "somebody will watch it", "for the length of a song,", "and it will not be you.")
                .verse("The sea has gone home,", "the wind took its hat,", "whatever you were angry at,", "you can finish that", "tomorrow.")
                .bar(song -> song.enemies(one -> Tempo.apply(one, "everlasting_lullaby", Math.max(LULLABY_SLOWEST, 1 - LULLABY_SLOW * (song.bar + 1) * song.strength()), LASTS)))
                .climax(song -> song.enemies(one -> {
                    if (song.isMoved(one)) Slumber.put(one, song.hold(one, LULLABY_SLEEP), song.isEnthralled(one) ? Slumber.Kind.DEEP : Slumber.Kind.SLEEP);
                    else loseThePrey(one, LULLABY_LOST);
                }));

        melody(Heaven.GOLD)
                .describes("A sun rises in their minds: every bar hurts a little, and enemies strike and cast slower the higher it stands. Climax: noon. It burns and blinds for 3 seconds, sets the undead on fire, and creatures forget whom they were after.")
                .verse("There is a line", "at the edge of the dark,", "and it is getting wider,", "and it knows where you are,", "good morning!")
                .verse("Pull the curtain,", "bolt the door,", "it comes up through the ceiling", "and it comes up through the floor,", "noon!")
                .bar(song -> song.enemies(one -> {
                    song.hurt(one, ARIA);
                    AttackTempo.apply(one, "everlasting_aria", Math.max(0.3, 1 - ARIA_SLOW * (song.bar + 1) * song.strength()), LASTS);
                    DAZZLED.put(one.getUUID(), new Dazzled(Math.round(ARIA_THOUGHT * (song.bar + 1) * song.strength()), song.sl.getGameTime() + LASTS));
                }))
                .climax(song -> song.enemies(one -> {
                    Blind.apply(one, song.hold(one, ARIA_BLIND));
                    if (BodyKind.of(one) == BodyKind.UNDEAD) one.setRemainingFireTicks(Math.max(one.getRemainingFireTicks(), ARIA_BURN));
                    song.hurt(one, ARIA_CLIMAX);
                    loseThePrey(one, ARIA_LOST);
                }));

        // no words of its own: whoever hears it says something, and does not know why
        melody(Heaven.FORMLESS).silent().resonance(UNSUNG_RESONANCE)
                .describes("Nobody hears that anyone sings, and nobody notices you. Every bar goes past all armour and sinks twice as deep. Climax: every Secret of yours in whoever hears wakes at once, whatever its gate, and it strikes for 60.")
                .verse("Did you hear something?", "No.", "Neither did I.", "Then why are we whispering?", "...")
                .verse("Who left the door open?", "What door?", "That one.", "There is no door there.", "...")
                .bar(song -> song.enemies(one -> song.pierce(one, UNSUNG)))
                .climax(song -> song.enemies(one -> song.hurt(one, UNSUNG_CLIMAX)));
    }

    // =========================
    // What they are made of
    // =========================

    /** Down with it, if it is in the air. */
    private static void sink(LivingEntity one, double speed) {
        if (one.onGround() || one.isInWater() || Spells.cannotBeMoved(one)) return;
        Vec3 now = one.getDeltaMovement();
        one.setDeltaMovement(now.x * 0.5, Math.min(now.y, -speed), now.z * 0.5);
        one.hurtMarked = true;
    }

    private static void loseThePrey(LivingEntity one, int ticks) {
        if (!(one instanceof Mob mob)) return;
        LivingEntity prey = mob.getTarget();
        if (prey == null) return;
        LoseTrack.forget(mob, prey);
        LoseTrack.ignore(mob, prey, ticks, 0);
    }

    /** It turns round and hits whoever stands next to it: one blow, with what it has in its hand. */
    private static void strikeNeighbour(Sung song, LivingEntity one) {
        LivingEntity other = song.enemies.stream().filter(it -> it != one && it.isAlive() && it.distanceTo(one) <= WAR_NEIGHBOUR)
                .min(Comparator.comparingDouble(one::distanceToSqr)).orElse(null);
        if (other == null || Root.has(one, RootRestriction.ATTACK)) return;
        double blow = one.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE) ? one.getAttributeValue(Attributes.ATTACK_DAMAGE) : 1;
        Spells.faceNow(one, other.getEyePosition());
        one.swing(InteractionHand.MAIN_HAND, true);
        Spells.strike(one, other, (float) Math.max(1, blow));
    }

    /** How much more harm this one does because of a War Song (0: none). */
    static float roused(LivingEntity one) {
        Roused roused = ROUSED.get(one.getUUID());
        return roused == null || roused.until <= one.level().getGameTime() ? 0 : roused.more;
    }

    /** How much later this one casts: the sun is in its mind. */
    private static int late(LivingEntity one) {
        Dazzled dazzled = DAZZLED.isEmpty() || one.level().isClientSide() ? null : DAZZLED.get(one.getUUID());
        return dazzled == null || dazzled.until <= one.level().getGameTime() ? 0 : dazzled.late;
    }

    static void setUp() {
        HeldActions.addRule(EverlastingMelodies::late);
    }

    static void sweep(long time) {
        ROUSED.values().removeIf(roused -> roused.until <= time);
        DAZZLED.values().removeIf(dazzled -> dazzled.until <= time);
    }

    static void forget(Player player) {
        ROUSED.remove(player.getUUID());
        DAZZLED.remove(player.getUUID());
    }

    static void stops() {
        ROUSED.clear();
        DAZZLED.clear();
    }
}

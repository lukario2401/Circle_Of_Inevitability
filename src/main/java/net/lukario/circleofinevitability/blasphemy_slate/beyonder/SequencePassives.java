package net.lukario.circleofinevitability.blasphemy_slate.beyonder;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.moon.Moon;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chained.Chained;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.twilight_giant.TwilightGiant;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.paragon.Paragon;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.servant_of_concealment.ServantOfConcealment;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar.JusticiarPathway;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hermit.Hermit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.duke_of_entropy.DukeOfEntropy;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.condenser.Condenser;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Passives: what a Beyonder always has from a Sequence on (that Sequence and every stronger one),
 * with no key press and no spirituality cost. See docs/SEQUENCES.md, "Passives".
 *
 * To add one, add a line to the list right below. The forms:
 *   effect(4, MobEffects.SATURATION);                           // every Pathway, from Sequence 4, level I
 *   effect(6, MobEffects.NIGHT_VISION, 1);                      // the last number is the level: 0 = I, 1 = II
 *   effect("Death", 5, MobEffects.FIRE_RESISTANCE, 0);   // one Pathway only (the exact Pathway name)
 *   custom(3, player -> player.clearFire());                    // anything that is not a potion effect
 *   custom("Wanderer", 2, player -> { ... });               // the same for one Pathway
 *
 * Every passive is checked once a second (CHECK_EVERY_TICKS), on the server, for every living player.
 * An effect is put back by the next check after milk, death or an ability removes it, and it runs out
 * on its own (at most EFFECT_TICKS later) when the player no longer has the Sequence or the Pathway.
 */
@Mod.EventBusSubscriber(modid = "circle_of_inevitability")
public final class SequencePassives {

    private static final List<Passive> PASSIVES = new ArrayList<>();

    // =========================
    // The passives: one line each
    // =========================
    static {
        effect("Abyss",9,MobEffects.STRENGTH,0);
        effect("Abyss",6,MobEffects.RESISTANCE,0);
        effect("Abyss",6,MobEffects.SPEED,0);
        custom("Abyss",6,p->p.removeEffect(MobEffects.POISON));

        effect("Sun",8,MobEffects.NIGHT_VISION,0);
        effect("Sun",7,MobEffects.FIRE_RESISTANCE,0);
        effect("Sun",6,MobEffects.HERO_OF_THE_VILLAGE,0);
        effect("Tyrant", 9, MobEffects.STRENGTH, 0);
        effect("Tyrant", 9, MobEffects.WATER_BREATHING, 0);
        effect("Tyrant", 6, MobEffects.NIGHT_VISION, 0);
        custom("Tyrant", 9, net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tyrant.TyrantEvents::seaFavor);
        effect(4, MobEffects.SATURATION); // Sequence 4 and stronger: never hungry

        // ---- Moon (docs/pathways/MOON.md). Also in Moon itself: afterimages when you sprint
        // (Sequence 5), your potions and medicine last longer (Sequence 6).
        custom("Moon", 9, player -> player.removeEffect(MobEffects.POISON));          // Apothecary: poison does not take
        effect("Moon", 8, MobEffects.STRENGTH, 0);                                    // Beast Tamer: Strength I
        effect("Moon", 7, MobEffects.NIGHT_VISION, 0);                                // Vampire: Night Vision...
        custom("Moon", 7, player -> {                                                 // ...and wounds close faster
            if (player.getHealth() < player.getMaxHealth()) player.heal(0.5f);
        });
        custom("Moon", 5, player -> {                                                 // Scarlet Scholar: Speed II at night
            if (net.lukario.circleofinevitability.status.Nocturnality.isNight(player)) keepEffect(player, MobEffects.SPEED, 1);
        });
        effect("Moon", 4, MobEffects.REGENERATION, 0);                                // Shaman King: strong regeneration
        custom("Moon", 1, Moon::hesitate);                                   // Beauty Goddess: mobs hesitate to hunt you

        effect("Left Hand Of Decay", 5, MobEffects.REGENERATION, 0);

        // ---- Twilight Giant (docs/pathways/TWILIGHT_GIANT.md). Also in TwilightGiant itself: Weapon Mastery (Sequence 7), Giant's
        // Physique (6), half knockback (5), Tracking and Spiritual Intuition (4), wither does not take (2), Divine Touch (1).
        effect("Twilight Giant", 9, MobEffects.STRENGTH, 0);                                       // Warrior: Strength I (Divine Blood)
        custom("Twilight Giant", 8, TwilightGiant::innateResistance);                                  // Pugilist: Supernatural Resistance
        effect("Twilight Giant", 5, MobEffects.RESISTANCE, 0);                                     // Guardian: Resistance I
        custom("Twilight Giant", 3, TwilightGiant::dawnAura);                                          // Silver Knight: Dawn Aura burns evil
        custom("Twilight Giant", 2, TwilightGiant::twilightResistance);                                // Glory: nothing stops your healing
        custom("Twilight Giant", 0, TwilightGiant::twilightAura);                                      // Twilight Giant: Twilight Aura

        // ---- Servant Of Concealment, the first Darkness Pathway (docs/pathways/SERVANT_OF_CONCEALMENT.md). Also in ServantOfConcealment itself: the sense of hidden
        // danger (Sequence 9), Steady Hand's falls and bow (8), Spirit Teeth (5, in ServantOfConcealmentSpirits), Presence of
        // Concealment (2), the Archangel's hearts and Ill Omen (1), what does not take on Darkness (0).
        effect("Servant Of Concealment", 9, MobEffects.NIGHT_VISION, 0);                          // Sleepless: sees in the dark...
        custom("Servant Of Concealment", 9, ServantOfConcealment::nocturnality);                    // ...and is stronger in it
        custom("Servant Of Concealment", 7, ServantOfConcealment::resonance);                       // Nightmare: spirituality back faster
        custom("Servant Of Concealment", 6, ServantOfConcealment::spiritSight);                     // Soul Assurer: spirits are seen
        custom("Servant Of Concealment", 4, ServantOfConcealment::deepNight);                       // Nightwatcher: the sun weakens, the dark veils
        custom("Servant Of Concealment", 3, ServantOfConcealment::horrorAura);                      // Horror Bishop: the weak tremble
        custom("Servant Of Concealment", 2, ServantOfConcealment::requiemPresence);                 // Servant of Concealment: extreme peace
        effect("Servant Of Concealment", 1, MobEffects.STRENGTH, 0);                              // Knight of Misfortune: the Archangel's
        effect("Servant Of Concealment", 1, MobEffects.SPEED, 0);                                 // body (and its hearts, in ServantOfConcealment)
        custom("Servant Of Concealment", 0, ServantOfConcealment::eternalSlumber);                  // Darkness: Eternal Slumber, Horror

        // ---- Chained (docs/pathways/CHAINED.md). Also in Chained itself: Lunatic Mind and the Full Moon (Sequence 8),
        // Keen Senses' warning (7), Unliving Body's immunities and projectile cut (6), Weightless (5), Puppeteer (4, in
        // the summons' times), Whispering Curse (3), the Bane's immunities (2), Collection of Curses (1), Chained's thorns (0).
        effect("Chained", 9, MobEffects.STRENGTH, 0);                                       // Prisoner: Strength I
        effect("Chained", 7, MobEffects.SPEED, 0);                                          // Werewolf: Keen Senses, Speed I...
        effect("Chained", 7, MobEffects.NIGHT_VISION, 0);                                   // ...and Night Vision
        effect("Chained", 6, MobEffects.REGENERATION, 0);                                   // Zombie: Unliving Body, Regeneration I
        custom("Chained", 2, Chained::baneAura);                                        // Ancient Bane: enemies near you lose their luck
        custom("Chained", 0, Chained::chainedAura);                                     // Chained: enemies near you are slowed and held to the ground

        // ---- Duke Of Entropy (docs/pathways/DUKE_OF_ENTROPY.md). Also in DukeOfEntropy itself: Sequence Might and Law &
        // Order (Sequence 9), Physical Enhancement's hearts and Mental Resistance (8), Everyone Has A Price (7), Weakness
        // Detection (6), Presence's hesitation (5); the mausoleums' Sanctuary (7) in DukeOfEntropyMausoleums.
        effect("Duke Of Entropy", 9, MobEffects.HERO_OF_THE_VILLAGE, 0);                     // Lawyer: Silver Tongue, better prices
        effect("Duke Of Entropy", 8, MobEffects.STRENGTH, 0);                                // Barbarian: Physical Enhancement, Strength I
        custom("Duke Of Entropy", 5, DukeOfEntropy::presence);                           // Mentor of Disorder: weak hostile mobs hesitate

        // ---- Justiciar (docs/pathways/JUSTICIAR.md). Also in JusticiarPathway itself: Weapon Proficiency's speed and reach and
        // Sheriff's Intuition (Sequence 8), Demolition Proficiency (7), Judge's Aura (6), Self-Restraint's shorter mind
        // effects (5). Law of Order (0) and the rest of Sense of Order (1) come with the Decrees.
        effect("Justiciar", 9, MobEffects.STRENGTH, 0);                                      // Arbiter: Order, Strength I...
        custom("Justiciar", 9, JusticiarPathway::order);                                          // ...and weak mobs keep their distance
        effect("Justiciar", 5, MobEffects.RESISTANCE, 0);                                    // Disciplinary Paladin: Self-Restraint, Resistance I
        custom("Justiciar", 4, JusticiarPathway::beyonderSense);                                  // Imperative Mage: Beyonders are marked
        custom("Justiciar", 3, JusticiarPathway::disorderSense);                                  // Chaos Hunter: the disorderly smoulder
        custom("Justiciar", 2, JusticiarPathway::senseImbalance);                                 // Balancer: the concealed cannot hide
        custom("Justiciar", 1, JusticiarPathway::senseOfOrder);                                   // Hand of Order: casts near chime

        // ---- Hermit (docs/pathways/HERMIT.md). Also in Hermit itself: Spiritual Intuition's chime
        // (Sequence 9), Fighting Knowledge's reach, speed and Study on every hit (8), Warlock's Mind (7), Information
        // Skin's footing (4), Clairaudience on a blow (3), Sage's Mind (2), Law of Three (1), the Hermit's slow fading (0).
        custom("Hermit", 9, Hermit::mysteryPryerSenses);                    // Mystery Pryer: hidden things show faintly; the Whisper
        custom("Hermit", 5, Hermit::starlight);                             // Constellations Master: Starlight
        custom("Hermit", 4, Hermit::informationSkin);                       // Mysticologist: Information Skin
        custom("Hermit", 3, Hermit::clairaudience);                         // Clairvoyant: Clairaudience
        custom("Hermit", 0, Hermit::hermitPresence);                        // Hermit: enemies near come to be known
        custom("Hermit", 9, Hermit::enlightenment);                         // an Indoctrination's blessing

        // ---- Paragon (docs/pathways/PARAGON.md). Also in Paragon itself: Quick Study's cheaper recasts (Sequence 9,
        // in costFor), Field Physique's hearts and lighter falls (8), Appraiser's Eye by the hotbar (7), Craftsman's
        // Hands in the Workshop wheel (6), the Enlightenment Aura's cheaper casts and shorter confusion for allies (1,
        // Paragon.auraCost and its effect event), Reality Knowledge's marks twice as long and nothing reads it (0).
        custom("Paragon", 5, Paragon::starlight);                                        // Astronomer: Starlight
        custom("Paragon", 4, Paragon::constructorsBond);                                 // Alchemist: Constructor's Bond
        custom("Paragon", 3, Paragon::absorption);                                       // Arcane Scholar: Absorption
        custom("Paragon", 2, Paragon::analysis);                                         // Knowledge Magister: Analysis
        custom("Paragon", 1, Paragon::enlightenmentAura);                                // Illuminator: Enlightenment Aura

        // ---- Condenser (docs/pathways/condenser/CONDENSER.md). Also in Condenser itself: Spiritual Intuition's chime (Sequence 8), Star's
        // Embrace's hearts and half falls (7), Starlight Scales' footing (5), Dense Body's footing, no falls and nothing
        // moving it (4), Fission Touch on a blow (3), Gravity Authority's lightness and slowed projectiles (1), Weight and
        // Density's steps and nothing rooting or freezing it (0).
        effect("Condenser", 9, MobEffects.STRENGTH, 0);                                       // Astronomy Aficionado: Physical Enhancement
        custom("Condenser", 9, Condenser::stargazing);                                       // ...and Stargazing
        custom("Condenser", 6, Condenser::senseOfPassages);                                  // Navigator: Sense of Passages
        effect("Condenser", 5, MobEffects.RESISTANCE, 0);                                     // Tidal Scholar: Starlight Scales, Resistance I...
        custom("Condenser", 5, Condenser::starlightScales);                                  // ...and fast swimming
        custom("Condenser", 2, Condenser::radiance);                                         // Radiant Angel: Radiance

        // ---- Sublunary Eye (docs/pathways/sublunary_eye/SUBLUNARY_EYE.md). Also in SublunaryEye itself: Spirit Sense's chime (Sequence 9),
        // Reporter's Hands' faster attacks (8), Fiction and Reality's shorter illusions (6, an EffectDuration rule),
        // Featherfall (5), Demigod Body (4), Shadow Body (2), Eyes Everywhere (1) and Sublunary Sight (0).
        custom("Sublunary Eye", 9, net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sublunary_eye.SublunaryEye::spiritSense);                                                  // Shaman: Spirit Sense
        effect("Sublunary Eye", 8, MobEffects.SPEED, 0);                                             // Reporter: Reporter's Hands
        custom("Sublunary Eye", 7, net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sublunary_eye.SublunaryEye::paintersEye);                                                  // Painter: Painter's Eye
        custom("Sublunary Eye", 3, net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sublunary_eye.SublunaryEye::prayersHeard);                                                // String Player: Prayers Heard

        // ---- Death (docs/pathways/death/DEATH.md). Also in DeathPathway itself: Gloom and Knowledge
        // (Sequence 9), Aversion to Light (9, a cost scale and an evil check), the Legion (6, status/Legion), the
        // Gatekeeper's chime and half knockback (5) and Undying (4).
        effect("Death", 8, MobEffects.STRENGTH, 0);                                      // Gravedigger: Strong Body...
        effect("Death", 8, MobEffects.SPEED, 0);                                         // ...Strength I and Speed I
        custom("Death", 7, net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.death.DeathPathway::spiritPerception);                            // Spirit Medium: Spirit Perception
        effect("Death", 5, MobEffects.RESISTANCE, 0);                                    // Gatekeeper: Gatekeeper's Senses

        // ---- Chaos Mist (docs/pathways/chaos_mist/CHAOS_MIST.md, "Passives"). Also in ChaosMistPathway itself: who leaves you alone (9, 8), prices
        // by Shade and by what a creature wants (9), the Case Book (7). A Cut of
        // Everything (2) is in ChaosMistPathwayTable, The Gray Is the Truth (1) in ChaosMistPathway, Uncertain Existence (0) in ChaosMistPathwayUncertain.
        custom("Chaos Mist", 9, net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathway::grayPerception);                    // Broker: Eloquence's moods, Gray Perception
        effect("Chaos Mist", 9, MobEffects.HERO_OF_THE_VILLAGE, 0);                                  // Broker: Eloquence, cheaper trades
        custom("Chaos Mist", 8, net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathway::shadowSense);                       // Shadow Merchant: Pacifying Aura, Shadow Sense
        effect("Chaos Mist", 6, MobEffects.STRENGTH, 0);                                             // Ambitionist: Ambitious Drive...
        custom("Chaos Mist", 6, net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathwayAmbition::ambitiousDrive);            // ...no phantoms, no need for sleep
        custom("Chaos Mist", 4, net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathwayOverseer::partialGodhood);            // Overseer: Partial Godhood

        // ---- Eternal Edict (docs/pathways/eternal_edict/ETERNAL_EDICT.md). Also in EternalEdictPassives itself: no power of dreams
        // takes a Dreamless and the threads they hold show (9), Danger Premonition (7), nobody hears a Mute (6), what
        // kills only the living does not hurt a Deceased (5), Misfortune and holds count half for a Fatebender (4), prayers to
        // the Goddess of Fate are heard (3), nothing blinds the Eyeless (2), Severing Blows (1). Eternal Life (0) is in EternalEdictJudgement.
        custom("Eternal Edict", 9, "Dreamless", net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictPassives::dreamless);                                // Dreamless: no phantoms, no need for sleep...
        effect("Eternal Edict", 9, MobEffects.LUCK, 0);                                         // ...and fate is kind in small things
        custom("Eternal Edict", 8, "Hears the hidden", net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictPassives::hearHidden);                        // Musician: hears what hides
        effect("Eternal Edict", 7, MobEffects.SPEED, 0);                                        // Fate Pryer: always a step ahead, Speed I
        custom("Eternal Edict", 5, "Deceased", net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictPassives::deceased);                                  // Deceased: the undead leave them alone, no need for air...
        custom("Eternal Edict", 4, "Partial Godhood", net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictPassives::partialGodhood);                     // Fatebender: Partial Godhood, more health...
        effect("Eternal Edict", 4, MobEffects.RESISTANCE, 0);                                   // ...and Resistance I
        effect("Eternal Edict", 3, MobEffects.REGENERATION, 0);                                 // Fate's Attendant: what is frayed mends itself, Regeneration I
        custom("Eternal Edict", 2, "Eyeless", net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictPassives::eyeless);                                    // Web Weaver: sees by the threads, through walls...
        effect("Eternal Edict", 2, MobEffects.NIGHT_VISION, 0);                                 // ...and the dark is no different from the day
        effect("Eternal Edict", 1, MobEffects.STRENGTH, 1);                                     // Blade of Fate: Strength II
        effect("Eternal Edict", 0, MobEffects.RESISTANCE, 1);                                   // Eternal Edict: Resistance II

        // ---- Second Law (docs/pathways/second_law/SECOND_LAW.md). Everything that is not a plain effect is in SecondLawPassives.
        effect("Second Law", 8, MobEffects.HERO_OF_THE_VILLAGE, 0);                              // Secretary: Eloquence, cheaper trades
        effect("Second Law", 4, MobEffects.RESISTANCE, 0);                                       // Doomed One: Partial Godhood

        // ---- Everlasting (docs/pathways/everlasting/EVERLASTING.md). Everything that is not a plain effect is in EverlastingPassives.
        effect("Everlasting", 7, MobEffects.HERO_OF_THE_VILLAGE, 0);                             // Orator: Carrying Voice, cheaper trades
        effect("Everlasting", 4, MobEffects.RESISTANCE, 0);                                      // Philosopher: Partial Godhood

        // ---- Tail Devourer (docs/pathways/tail_devourer/TAIL_DEVOURER.md). Everything that is not a plain effect is in TailDevourerPassives.
        without("Tail Devourer", MobEffects.SATURATION);                                         // the one Pathway that never stops being hungry
        effect("Tail Devourer", 4, MobEffects.RESISTANCE, 0);                                    // Sea Monster: Partial Godhood

        // ---- Chaos Primogenitor (docs/pathways/chaos_primogenitor/CHAOS_PRIMOGENITOR.md). Everything that is not a plain effect is in PrimogenitorPassives.
        effect("Chaos Primogenitor", 4, MobEffects.RESISTANCE, 0);                               // Madame: Partial Godhood

        // ---- Eternal Aeon (docs/pathways/eternal_aeon/ETERNAL_AEON.md, "Passives by Sequence"). Also in EternalAeon itself:
        // Beginning, Process, End (every Sequence), Rhythm Master's speed and soft landings (9), Humility (8), the
        // Contractee's speed (7); in EternalAeonDance: seeing the living through walls while you dance (9).
        custom("Eternal Aeon", 8, net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_aeon.EternalAeon::endurance);       // Alms Monk: Endurance
        custom("Eternal Aeon", 8, net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_aeon.EternalAeon::luckIntuition);   // Alms Monk: Luck Intuition
    }

    // =========================
    // Tuning
    // =========================

    /** How often the passives are checked, in ticks (20 = once a second). Custom passives run this often. */
    public static final int CHECK_EVERY_TICKS = 20;

    /**
     * How long an effect is given for, in ticks. It is given again when half of it is left, so the player never
     * runs out. Keep it at 600 or more: night vision flickers when it has under 200 ticks (10 seconds) left.
     */
    public static final int EFFECT_TICKS = 600;

    /** True: the effect's icon shows on the screen and in the inventory. The effects never show particles. */
    public static final boolean SHOW_ICON = true;

    private SequencePassives() {}

    // =========================
    // Adding passives
    // =========================

    /** A potion effect (level I) for every Pathway, from this Sequence on. */
    public static void effect(int sequence, Holder<MobEffect> effect) {
        effect(null, sequence, effect, 0);
    }

    /** A potion effect for every Pathway, from this Sequence on. amplifier: 0 = level I, 1 = level II... */
    public static void effect(int sequence, Holder<MobEffect> effect, int amplifier) {
        effect(null, sequence, effect, amplifier);
    }

    /** A potion effect for one Pathway (its exact name, as in SequenceCommands.PATHWAYS), from this Sequence on. */
    public static void effect(String pathway, int sequence, Holder<MobEffect> effect, int amplifier) {
        add(pathway, sequence, player -> {
            if (pathway != null || !goesWithout(player, effect)) keepEffect(player, effect, amplifier);
        }, effectName(effect, amplifier));
    }

    /** This Pathway does not get an effect that every Pathway gets (one given by effect(sequence, ...)). */
    public static void without(String pathway, Holder<MobEffect> effect) {
        Without.MAP.computeIfAbsent(effect.unwrapKey().orElseThrow().identifier().toString(), id -> new java.util.HashSet<>()).add(pathway);
    }

    /** Effect id -> the Pathways that go without it. In a class of its own, so that it is there when the static block above fills it. */
    private static final class Without {
        static final java.util.Map<String, java.util.Set<String>> MAP = new java.util.HashMap<>();
    }

    private static boolean goesWithout(Player player, Holder<MobEffect> effect) {
        java.util.Set<String> pathways = Without.MAP.get(effect.unwrapKey().orElseThrow().identifier().toString());
        return pathways != null && pathways.contains(SoulCore.getPathway(player));
    }

    /** Anything else, for every Pathway: the action runs every CHECK_EVERY_TICKS while the player has the Sequence. */
    public static void custom(int sequence, Consumer<Player> action) {
        custom(null, sequence, action);
    }

    /** Anything else, for one Pathway: the action runs every CHECK_EVERY_TICKS while the player has the Sequence. */
    public static void custom(String pathway, int sequence, Consumer<Player> action) {
        add(pathway, sequence, action, null);
    }

    /** The same, with the name players see when it is grazed (Profane Presbyter's Grazing). */
    public static void custom(String pathway, int sequence, String name, Consumer<Player> action) {
        add(pathway, sequence, action, name);
    }

    private static void add(String pathway, int sequence, Consumer<Player> action, String name) {
        if (pathway != null && !SequenceCommands.PATHWAYS.contains(pathway)) {
            // a misspelt name would never match any player, so say it at once instead of doing nothing
            throw new IllegalArgumentException("SequencePassives: unknown Pathway \"" + pathway
                    + "\". Use one of " + SequenceCommands.PATHWAYS);
        }
        int index = (int) PASSIVES.stream().filter(p -> java.util.Objects.equals(p.pathway(), pathway)).count();
        String id = "passive/" + (pathway == null ? "all" : pathway) + "/" + index;
        if (name == null) name = (pathway == null ? "Beyonder" : pathway) + " gift of Sequence " + sequence;
        PASSIVES.add(new Passive(pathway, sequence, action, id, name));
    }

    // =========================
    // How they run
    // =========================

    /** pathway: null = every Pathway. sequence: the weakest Sequence that has it. */
    public record Passive(String pathway, int sequence, Consumer<Player> action, String id, String name) {

        boolean appliesTo(Player player) {
            return Beyonder.hasSequence(player, sequence)
                    && (pathway == null || pathway.equals(SoulCore.getPathway(player)));
        }
    }

    @SubscribeEvent
    public static void onSequencePassivesPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player().level().isClientSide()) return;
        Player player = event.player();
        if (player.tickCount % CHECK_EVERY_TICKS != 0 || !player.isAlive()) return;

        for (Passive passive : PASSIVES) {
            if (passive.appliesTo(player)) passive.action().accept(player);
        }
    }

    // =========================
    // For abilities that take passives (Profane Presbyter's Grazing)
    // =========================

    /** The passives a Beyonder of this Pathway has at this Sequence (its Pathway's own, not the ones every Pathway has). */
    public static List<Passive> of(String pathway, int sequence) {
        return PASSIVES.stream().filter(p -> pathway.equals(p.pathway()) && sequence <= p.sequence()).toList();
    }

    /** The passive with this id ("passive/Pathway/n"), or null. */
    public static Passive byId(String id) {
        return PASSIVES.stream().filter(p -> p.id().equals(id)).findFirst().orElse(null);
    }

    /** Runs a passive for someone who does not have it on their own: call it every CHECK_EVERY_TICKS. */
    public static void runFor(Player player, Passive passive) {
        passive.action().accept(player);
    }

    private static String effectName(Holder<MobEffect> effect, int amplifier) {
        String path = effect.unwrapKey().map(key -> key.identifier().getPath()).orElse("effect");
        StringBuilder name = new StringBuilder();
        for (String word : path.split("_")) {
            if (word.isEmpty()) continue;
            if (!name.isEmpty()) name.append(' ');
            name.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        String[] levels = {"I", "II", "III", "IV", "V"};
        return name + " " + (amplifier >= 0 && amplifier < levels.length ? levels[amplifier] : String.valueOf(amplifier + 1));
    }

    /**
     * Gives the effect for EFFECT_TICKS, without particles. Leaves it alone while the player still has it at this
     * level or a stronger one with more than half of the time left, so it is sent to the client only now and then.
     */
    private static void keepEffect(Player player, Holder<MobEffect> effect, int amplifier) {
        MobEffectInstance has = player.getEffect(effect);
        if (has != null && has.getAmplifier() >= amplifier
                && (has.getDuration() > EFFECT_TICKS / 2 || has.isInfiniteDuration())) return;
        player.addEffect(new MobEffectInstance(effect, EFFECT_TICKS, amplifier, true, false, SHOW_ICON));
    }
}

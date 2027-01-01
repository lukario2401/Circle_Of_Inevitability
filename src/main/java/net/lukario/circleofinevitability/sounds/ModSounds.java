package net.lukario.circleofinevitability.sounds;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * The mod's own sounds. Each one is an event in assets/circle_of_inevitability/sounds.json, whose files are in
 * assets/circle_of_inevitability/sounds/. Play one from server code like any vanilla sound:
 *
 *   Spells.sound(sl, at, ModSounds.BEAUTY_MOONRISE.get(), 1.0f, 1.0f);
 *
 * A new sound: its .ogg (mono, so it is placed in the world) in sounds/, an event in sounds.json with the same name
 * as here, a subtitle in lang/en_us.json, and a line below. The Moon ones are made by
 * tools/model_gen/beauty_goddess/sounds.py, the Twilight Giant ones by tools/model_gen/hand_of_god/sounds.py, the Chained ones by
 * tools/model_gen/abomination/sounds.py, the Duke Of Entropy ones by tools/model_gen/prince_of_abolition/sounds.py, the
 * Hermit ones by tools/model_gen/knowledge_emperor/sounds.py, the Paragon ones by
 * tools/model_gen/illuminator/sounds.py, the Condenser ones by tools/model_gen/star_dragon/sounds.py, the Sublunary Eye ones by
 * tools/model_gen/observer/sounds.py (the OBSERVER map), the Death ones by tools/model_gen/pale_emperor/sounds.py
 * (the PALE_EMPEROR map), the Eternal Aeon ones by tools/model_gen/eternal_aeon/sounds.py (the ANGEL_OF_REDEMPTION
 * map), the Chaos Mist ones by tools/model_gen/truth/sounds.py (the TRUTH map), the Eternal Edict ones by
 * tools/model_gen/blade_of_fate/sounds.py (the BLADE_OF_FATE map) and the Door Pathway
 * ones by tools/model_gen/key_of_stars/sounds.py, which write
 * the .ogg files, sounds.json and the subtitles' names.
 */
public final class ModSounds {

    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, CircleOfInevitability.MOD_ID);

    private ModSounds() {}

    /** The revolvers, tier 1 first (item/revolver/RevolverItem). */
    public static final java.util.List<RegistryObject<SoundEvent>> REVOLVER_FIRE = java.util.List.of(
            sound("revolver.fire_1"), sound("revolver.fire_2"), sound("revolver.fire_3"));
    public static final RegistryObject<SoundEvent> REVOLVER_EMPTY = sound("revolver.empty");
    public static final RegistryObject<SoundEvent> REVOLVER_RELOAD_OPEN = sound("revolver.reload_open");
    public static final RegistryObject<SoundEvent> REVOLVER_RELOAD_ROUND = sound("revolver.reload_round");
    public static final RegistryObject<SoundEvent> REVOLVER_RELOAD_CLOSE = sound("revolver.reload_close");
    public static final RegistryObject<SoundEvent> REVOLVER_SPIN = sound("revolver.spin");
    public static final RegistryObject<SoundEvent> REVOLVER_HIT = sound("revolver.hit");
    /** The backpacks, and the gold ring of the inventory (client/accessory/AccessoryPanel). */
    public static final RegistryObject<SoundEvent> BACKPACK_OPEN = sound("backpack.open");
    public static final RegistryObject<SoundEvent> BACKPACK_CLOSE = sound("backpack.close");
    public static final RegistryObject<SoundEvent> BACKPACK_EQUIP = sound("backpack.equip");
    public static final RegistryObject<SoundEvent> ACCESSORIES_OPEN = sound("accessories.open");
    public static final RegistryObject<SoundEvent> ACCESSORIES_CLOSE = sound("accessories.close");

    /** Abyss presentation cues; no gameplay registration implied. */
    public static final java.util.Map<String, RegistryObject<SoundEvent>> FILTHY_MONARCH = java.util.Map.ofEntries(
            java.util.Map.entry("lawless_lunge", sound("filthy_monarch.lawless_lunge")),
            java.util.Map.entry("dirty_trick", sound("filthy_monarch.dirty_trick")),
            java.util.Map.entry("sulfur_flame", sound("filthy_monarch.sulfur_flame")),
            java.util.Map.entry("sink", sound("filthy_monarch.sink")),
            java.util.Map.entry("killing_spree", sound("filthy_monarch.killing_spree")),
            java.util.Map.entry("devil_worship", sound("filthy_monarch.devil_worship")),
            java.util.Map.entry("sulfur_fireball", sound("filthy_monarch.sulfur_fireball")),
            java.util.Map.entry("devil_form", sound("filthy_monarch.devil_form")),
            java.util.Map.entry("sword_of_lava", sound("filthy_monarch.sword_of_lava")),
            java.util.Map.entry("flame_cage", sound("filthy_monarch.flame_cage")),
            java.util.Map.entry("volcanic_eruption", sound("filthy_monarch.volcanic_eruption")),
            java.util.Map.entry("toxic_vapor", sound("filthy_monarch.toxic_vapor")),
            java.util.Map.entry("hellfire", sound("filthy_monarch.hellfire")),
            java.util.Map.entry("flames_of_the_abyss", sound("filthy_monarch.flames_of_the_abyss")),
            java.util.Map.entry("shadow_shift", sound("filthy_monarch.shadow_shift")),
            java.util.Map.entry("desire_control", sound("filthy_monarch.desire_control")),
            java.util.Map.entry("mental_shock", sound("filthy_monarch.mental_shock")),
            java.util.Map.entry("desire_incarnation", sound("filthy_monarch.desire_incarnation")),
            java.util.Map.entry("desire_symbiosis", sound("filthy_monarch.desire_symbiosis")),
            java.util.Map.entry("filthy_illusion", sound("filthy_monarch.filthy_illusion")),
            java.util.Map.entry("seed_of_malice", sound("filthy_monarch.seed_of_malice")),
            java.util.Map.entry("slow", sound("filthy_monarch.slow")),
            java.util.Map.entry("die", sound("filthy_monarch.die")),
            java.util.Map.entry("corruption", sound("filthy_monarch.corruption")),
            java.util.Map.entry("confusion", sound("filthy_monarch.confusion")),
            java.util.Map.entry("sloth", sound("filthy_monarch.sloth")),
            java.util.Map.entry("blasphemy", sound("filthy_monarch.blasphemy")),
            java.util.Map.entry("blather", sound("filthy_monarch.blather")),
            java.util.Map.entry("acid_swamp", sound("filthy_monarch.acid_swamp")),
            java.util.Map.entry("blood_ignition", sound("filthy_monarch.blood_ignition")),
            java.util.Map.entry("blood_burst", sound("filthy_monarch.blood_burst")),
            java.util.Map.entry("tide_of_filth", sound("filthy_monarch.tide_of_filth")),
            java.util.Map.entry("the_corroder", sound("filthy_monarch.the_corroder")),
            java.util.Map.entry("abyssal_sea", sound("filthy_monarch.abyssal_sea")),
            java.util.Map.entry("the_abyss", sound("filthy_monarch.the_abyss")),
            java.util.Map.entry("demon_form", sound("filthy_monarch.demon_form")),
            java.util.Map.entry("corrosive_fog", sound("filthy_monarch.corrosive_fog")),
            java.util.Map.entry("seed_plant", sound("filthy_monarch.seed_plant")),
            java.util.Map.entry("seed_spend", sound("filthy_monarch.seed_spend")),
            java.util.Map.entry("offering_gain", sound("filthy_monarch.offering_gain")),
            java.util.Map.entry("instinct", sound("filthy_monarch.instinct")),
            java.util.Map.entry("danger_premonition", sound("filthy_monarch.danger_premonition")),
            java.util.Map.entry("wingbeat", sound("filthy_monarch.wingbeat")),
            java.util.Map.entry("projection_swipe", sound("filthy_monarch.projection_swipe")),
            java.util.Map.entry("fireball_impact", sound("filthy_monarch.fireball_impact")),
            java.util.Map.entry("cage_close", sound("filthy_monarch.cage_close")),
            java.util.Map.entry("eruption_warning", sound("filthy_monarch.eruption_warning")),
            java.util.Map.entry("illusion_burst", sound("filthy_monarch.illusion_burst")),
            java.util.Map.entry("link_break", sound("filthy_monarch.link_break")),
            java.util.Map.entry("malice_rebirth", sound("filthy_monarch.malice_rebirth")),
            java.util.Map.entry("single_drop", sound("filthy_monarch.single_drop")),
            java.util.Map.entry("dissolve", sound("filthy_monarch.dissolve")),
            java.util.Map.entry("reform", sound("filthy_monarch.reform")),
            java.util.Map.entry("barrier_crack", sound("filthy_monarch.barrier_crack")),
            java.util.Map.entry("kingdom_close", sound("filthy_monarch.kingdom_close")),
            java.util.Map.entry("form_end", sound("filthy_monarch.form_end")),
            java.util.Map.entry("field_end", sound("filthy_monarch.field_end")),
            java.util.Map.entry("melee_swing", sound("filthy_monarch.melee_swing")),
            java.util.Map.entry("melee_impact", sound("filthy_monarch.melee_impact")));

    /** Visionary (Spectator) asset cues; gameplay is designed in docs/pathways/visionary/VISIONARY.md. */
    public static final java.util.Map<String, RegistryObject<SoundEvent>> AUTHOR = java.util.Map.ofEntries(
            java.util.Map.entry("observe", sound("author.observe")),
            java.util.Map.entry("spectator_state", sound("author.spectator_state")),
            java.util.Map.entry("awe", sound("author.awe")),
            java.util.Map.entry("frenzy", sound("author.frenzy")),
            java.util.Map.entry("psychoanalysis", sound("author.psychoanalysis")),
            java.util.Map.entry("placate", sound("author.placate")),
            java.util.Map.entry("suggestion", sound("author.suggestion")),
            java.util.Map.entry("sleep", sound("author.sleep")),
            java.util.Map.entry("psychological_invisibility", sound("author.psychological_invisibility")),
            java.util.Map.entry("battle_hypnosis", sound("author.battle_hypnosis")),
            java.util.Map.entry("dream_entry", sound("author.dream_entry")),
            java.util.Map.entry("nightmare", sound("author.nightmare")),
            java.util.Map.entry("dream_maze", sound("author.dream_maze")),
            java.util.Map.entry("dream_anchor", sound("author.dream_anchor")),
            java.util.Map.entry("dragon_form", sound("author.dragon_form")),
            java.util.Map.entry("mind_storm", sound("author.mind_storm")),
            java.util.Map.entry("manipulate", sound("author.manipulate")),
            java.util.Map.entry("virtual_persona", sound("author.virtual_persona")),
            java.util.Map.entry("mind_walk", sound("author.mind_walk")),
            java.util.Map.entry("discern", sound("author.discern")),
            java.util.Map.entry("foreshadow", sound("author.foreshadow")),
            java.util.Map.entry("plot_twist", sound("author.plot_twist")),
            java.util.Map.entry("fate_script", sound("author.fate_script")),
            java.util.Map.entry("envision", sound("author.envision")),
            java.util.Map.entry("life_creation", sound("author.life_creation")),
            java.util.Map.entry("sea_of_minds", sound("author.sea_of_minds")),
            java.util.Map.entry("insight_gain", sound("author.insight_gain")),
            java.util.Map.entry("insight_spent", sound("author.insight_spent")),
            java.util.Map.entry("resist", sound("author.resist")),
            java.util.Map.entry("wake", sound("author.wake")),
            java.util.Map.entry("warning", sound("author.warning")),
            java.util.Map.entry("wingbeat", sound("author.wingbeat")),
            java.util.Map.entry("script_trigger", sound("author.script_trigger")),
            java.util.Map.entry("field_end", sound("author.field_end")));

    /** Sun asset cues. Ability wiring can select a cue by its stable draft ID. */
    public static final java.util.Map<String, RegistryObject<SoundEvent>> WHITE_ANGEL = java.util.Map.ofEntries(
            java.util.Map.entry("hymn_of_valor", sound("white_angel.hymn_of_valor")),
            java.util.Map.entry("hymn_of_renewal", sound("white_angel.hymn_of_renewal")),
            java.util.Map.entry("sunshine", sound("white_angel.sunshine")),
            java.util.Map.entry("daytime", sound("white_angel.daytime")),
            java.util.Map.entry("holy_light", sound("white_angel.holy_light")),
            java.util.Map.entry("sun_halo", sound("white_angel.sun_halo")),
            java.util.Map.entry("holy_oath", sound("white_angel.holy_oath")),
            java.util.Map.entry("cleave", sound("white_angel.cleave")),
            java.util.Map.entry("fire_of_light", sound("white_angel.fire_of_light")),
            java.util.Map.entry("contract", sound("white_angel.contract")),
            java.util.Map.entry("authenticate", sound("white_angel.authenticate")),
            java.util.Map.entry("amplify", sound("white_angel.amplify")),
            java.util.Map.entry("nullify", sound("white_angel.nullify")),
            java.util.Map.entry("purification", sound("white_angel.purification")),
            java.util.Map.entry("domain", sound("white_angel.domain")),
            java.util.Map.entry("flaring_sun", sound("white_angel.flaring_sun")),
            java.util.Map.entry("spear", sound("white_angel.spear")),
            java.util.Map.entry("white_ray", sound("white_angel.white_ray")),
            java.util.Map.entry("holy_equipment", sound("white_angel.holy_equipment")),
            java.util.Map.entry("define_justice", sound("white_angel.define_justice")),
            java.util.Map.entry("justice_halo", sound("white_angel.justice_halo")),
            java.util.Map.entry("judgment", sound("white_angel.judgment")),
            java.util.Map.entry("faith_appraisal", sound("white_angel.faith_appraisal")),
            java.util.Map.entry("solar_envoy", sound("white_angel.solar_envoy")),
            java.util.Map.entry("praise_the_sun", sound("white_angel.praise_the_sun")),
            java.util.Map.entry("holy_kingdom", sound("white_angel.holy_kingdom")),
            java.util.Map.entry("servant_of_faith", sound("white_angel.servant_of_faith")),
            java.util.Map.entry("pure_white_light", sound("white_angel.pure_white_light")),
            java.util.Map.entry("sun", sound("white_angel.sun")),
            java.util.Map.entry("warning", sound("white_angel.warning")),
            java.util.Map.entry("countdown", sound("white_angel.countdown")),
            java.util.Map.entry("pact_breach", sound("white_angel.pact_breach")),
            java.util.Map.entry("believer_convert", sound("white_angel.believer_convert")),
            java.util.Map.entry("intuition", sound("white_angel.intuition")),
            java.util.Map.entry("wingbeat", sound("white_angel.wingbeat")),
            java.util.Map.entry("field_end", sound("white_angel.field_end")),
            java.util.Map.entry("inextinguishable_light", sound("white_angel.inextinguishable_light")),
            java.util.Map.entry("melee_swing", sound("white_angel.melee_swing")),
            java.util.Map.entry("melee_impact", sound("white_angel.melee_impact")));

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, name)));
    }

    // ---------- Moon (tools/model_gen/beauty_goddess/sounds.py) ----------

    /** Flask thrown. */
    public static final RegistryObject<SoundEvent> BEAUTY_FLASK_THROW = sound("beauty_goddess.flask_throw");
    /** Flask shatters. */
    public static final RegistryObject<SoundEvent> BEAUTY_FLASK_SHATTER = sound("beauty_goddess.flask_shatter");
    /** Potion bubbles. */
    public static final RegistryObject<SoundEvent> BEAUTY_POTION_BUBBLE = sound("beauty_goddess.potion_bubble");
    /** Potion drunk. */
    public static final RegistryObject<SoundEvent> BEAUTY_POTION_DRINK = sound("beauty_goddess.potion_drink");
    /** Healing chimes. */
    public static final RegistryObject<SoundEvent> BEAUTY_HEAL_CHIME = sound("beauty_goddess.heal_chime");
    /** Spirit Vision opens. */
    public static final RegistryObject<SoundEvent> BEAUTY_SPIRIT_VISION = sound("beauty_goddess.spirit_vision");
    /** Blood pact sealed. */
    public static final RegistryObject<SoundEvent> BEAUTY_BLOOD_PACT = sound("beauty_goddess.blood_pact");
    /** Wings of darkness unfurl. */
    public static final RegistryObject<SoundEvent> BEAUTY_WINGS_UNFURL = sound("beauty_goddess.wings_unfurl");
    /** Wings beat. */
    public static final RegistryObject<SoundEvent> BEAUTY_WING_FLAP = sound("beauty_goddess.wing_flap");
    /** Bats swarm. */
    public static final RegistryObject<SoundEvent> BEAUTY_BAT_SWARM = sound("beauty_goddess.bat_swarm");
    /** Abyss shackles bind. */
    public static final RegistryObject<SoundEvent> BEAUTY_SHACKLES = sound("beauty_goddess.shackles");
    /** Life is drained. */
    public static final RegistryObject<SoundEvent> BEAUTY_DRAIN = sound("beauty_goddess.drain");
    /** Someone fades from sight. */
    public static final RegistryObject<SoundEvent> BEAUTY_INVISIBILITY = sound("beauty_goddess.invisibility");
    /** Fire is breathed. */
    public static final RegistryObject<SoundEvent> BEAUTY_FIRE_BREATH = sound("beauty_goddess.fire_breath");
    /** Sun Water bursts. */
    public static final RegistryObject<SoundEvent> BEAUTY_SUN_WATER = sound("beauty_goddess.sun_water");
    /** Someone melts into shadow. */
    public static final RegistryObject<SoundEvent> BEAUTY_SHADOW_MELT = sound("beauty_goddess.shadow_melt");
    /** A full moon rises. */
    public static final RegistryObject<SoundEvent> BEAUTY_MOONRISE = sound("beauty_goddess.moonrise");
    /** Moonlight flashes. */
    public static final RegistryObject<SoundEvent> BEAUTY_MOON_BLINK = sound("beauty_goddess.moon_blink");
    /** Body turns to moonlight. */
    public static final RegistryObject<SoundEvent> BEAUTY_MOONLIGHT_FORM = sound("beauty_goddess.moonlight_form");
    /** Moonlight re-forms. */
    public static final RegistryObject<SoundEvent> BEAUTY_MOONLIGHT_REFORM = sound("beauty_goddess.moonlight_reform");
    /** A dark gaze holds. */
    public static final RegistryObject<SoundEvent> BEAUTY_GAZE = sound("beauty_goddess.gaze");
    /** An eye is crushed. */
    public static final RegistryObject<SoundEvent> BEAUTY_EYE_CRUSH = sound("beauty_goddess.eye_crush");
    /** Darkness hardens. */
    public static final RegistryObject<SoundEvent> BEAUTY_DARKNESS_CLOSE = sound("beauty_goddess.darkness_close");
    /** The Door of Summoning opens. */
    public static final RegistryObject<SoundEvent> BEAUTY_DOOR_OPEN = sound("beauty_goddess.door_open");
    /** Something comes through. */
    public static final RegistryObject<SoundEvent> BEAUTY_SUMMON_ARRIVAL = sound("beauty_goddess.summon_arrival");
    /** Life blooms. */
    public static final RegistryObject<SoundEvent> BEAUTY_CREATION = sound("beauty_goddess.creation");
    /** Divine beauty. */
    public static final RegistryObject<SoundEvent> BEAUTY_BEAUTY = sound("beauty_goddess.beauty");
    /** The Blood Moon rises. */
    public static final RegistryObject<SoundEvent> BEAUTY_BLOOD_MOON = sound("beauty_goddess.blood_moon");

    // ---------- Twilight Giant (tools/model_gen/hand_of_god/sounds.py) ----------

    /** A warrior charges. */
    public static final RegistryObject<SoundEvent> HAND_CHARGE = sound("hand_of_god.charge");
    /** A heavy blow lands. */
    public static final RegistryObject<SoundEvent> HAND_IMPACT = sound("hand_of_god.impact");
    /** Divine blood surges. */
    public static final RegistryObject<SoundEvent> HAND_DIVINE_BLOOD = sound("hand_of_god.divine_blood");
    /** A flurry of blows. */
    public static final RegistryObject<SoundEvent> HAND_FLURRY = sound("hand_of_god.flurry");
    /** Supernatural power is shrugged off. */
    public static final RegistryObject<SoundEvent> HAND_RESIST = sound("hand_of_god.resist");
    /** A blade sweeps. */
    public static final RegistryObject<SoundEvent> HAND_EDGE_SWING = sound("hand_of_god.edge_swing");
    /** A finishing cut. */
    public static final RegistryObject<SoundEvent> HAND_FINISHER = sound("hand_of_god.finisher");
    /** A blow is parried. */
    public static final RegistryObject<SoundEvent> HAND_PARRY = sound("hand_of_god.parry");
    /** The light of dawn breaks. */
    public static final RegistryObject<SoundEvent> HAND_DAWN_LIGHT = sound("hand_of_god.dawn_light");
    /** Armor of light forms. */
    public static final RegistryObject<SoundEvent> HAND_DAWN_ARMOR = sound("hand_of_god.dawn_armor");
    /** The Sword of Dawn forms. */
    public static final RegistryObject<SoundEvent> HAND_DAWN_SWORD = sound("hand_of_god.dawn_sword");
    /** A Hurricane of Light roars. */
    public static final RegistryObject<SoundEvent> HAND_HURRICANE = sound("hand_of_god.hurricane");
    /** A wall of dawn rises. */
    public static final RegistryObject<SoundEvent> HAND_PROTECTION = sound("hand_of_god.protection");
    /** Protection holds. */
    public static final RegistryObject<SoundEvent> HAND_DOME_HIT = sound("hand_of_god.dome_hit");
    /** Wounds are taken on. */
    public static final RegistryObject<SoundEvent> HAND_TRANSFERENCE = sound("hand_of_god.transference");
    /** The Eye of Demon Hunting opens. */
    public static final RegistryObject<SoundEvent> HAND_EYE = sound("hand_of_god.eye");
    /** A concoction is brewed. */
    public static final RegistryObject<SoundEvent> HAND_ALCHEMY = sound("hand_of_god.alchemy");
    /** A coated blade sizzles. */
    public static final RegistryObject<SoundEvent> HAND_COAT_HIT = sound("hand_of_god.coat_hit");
    /** A mind is hidden. */
    public static final RegistryObject<SoundEvent> HAND_CONCEAL = sound("hand_of_god.conceal");
    /** A Giant awakens. */
    public static final RegistryObject<SoundEvent> HAND_GIANT_FORM = sound("hand_of_god.giant_form");
    /** A Giant's step. */
    public static final RegistryObject<SoundEvent> HAND_GIANT_STEP = sound("hand_of_god.giant_step");
    /** Liquid silver flows. */
    public static final RegistryObject<SoundEvent> HAND_MERCURY = sound("hand_of_god.mercury");
    /** Silver rapiers strike. */
    public static final RegistryObject<SoundEvent> HAND_RAPIER = sound("hand_of_god.rapier");
    /** Someone steps through light. */
    public static final RegistryObject<SoundEvent> HAND_LIGHT_STEP = sound("hand_of_god.light_step");
    /** The Twilight Sword tears through. */
    public static final RegistryObject<SoundEvent> HAND_TWILIGHT_SWORD = sound("hand_of_god.twilight_sword");
    /** The Divine Right Hand grips. */
    public static final RegistryObject<SoundEvent> HAND_DIVINE_HAND = sound("hand_of_god.divine_hand");
    /** Time stands still. */
    public static final RegistryObject<SoundEvent> HAND_TIME_STOP = sound("hand_of_god.time_stop");
    /** Time resumes. */
    public static final RegistryObject<SoundEvent> HAND_TIME_RESUME = sound("hand_of_god.time_resume");
    /** Everything decays. */
    public static final RegistryObject<SoundEvent> HAND_DECAY = sound("hand_of_god.decay");
    /** A Divine Kingdom descends. */
    public static final RegistryObject<SoundEvent> HAND_KINGDOM = sound("hand_of_god.kingdom");
    /** A cage of light closes. */
    public static final RegistryObject<SoundEvent> HAND_CAGE = sound("hand_of_god.cage");

    // ---------- Darkness (tools/model_gen/knight_of_misfortune/sounds.py) ----------

    /** Spirit Vision opens. */
    public static final RegistryObject<SoundEvent> KNIGHT_SPIRIT_VISION = sound("knight_of_misfortune.spirit_vision");
    /** A pendulum swings. */
    public static final RegistryObject<SoundEvent> KNIGHT_DOWSING = sound("knight_of_misfortune.dowsing");
    /** A Midnight Poem is whispered. */
    public static final RegistryObject<SoundEvent> KNIGHT_POEM = sound("knight_of_misfortune.poem");
    /** All goes still. */
    public static final RegistryObject<SoundEvent> KNIGHT_TRANQUILIZE = sound("knight_of_misfortune.tranquilize");
    /** A lullaby plays. */
    public static final RegistryObject<SoundEvent> KNIGHT_LULLABY = sound("knight_of_misfortune.lullaby");
    /** The will to live fades. */
    public static final RegistryObject<SoundEvent> KNIGHT_PACIFY = sound("knight_of_misfortune.pacify");
    /** Fear takes hold. */
    public static final RegistryObject<SoundEvent> KNIGHT_FEAR = sound("knight_of_misfortune.fear");
    /** Fury is stirred. */
    public static final RegistryObject<SoundEvent> KNIGHT_AGITATE = sound("knight_of_misfortune.agitate");
    /** Nightmare limbs tear free. */
    public static final RegistryObject<SoundEvent> KNIGHT_LIMBS = sound("knight_of_misfortune.limbs");
    /** A limb lashes. */
    public static final RegistryObject<SoundEvent> KNIGHT_LASH = sound("knight_of_misfortune.lash");
    /** A limb is torn off. */
    public static final RegistryObject<SoundEvent> KNIGHT_LIMBS_TEAR = sound("knight_of_misfortune.limbs_tear");
    /** A soul leaves its body. */
    public static final RegistryObject<SoundEvent> KNIGHT_SOUL_OUT = sound("knight_of_misfortune.soul_out");
    /** A soul returns. */
    public static final RegistryObject<SoundEvent> KNIGHT_SOUL_RETURN = sound("knight_of_misfortune.soul_return");
    /** A dream is entered. */
    public static final RegistryObject<SoundEvent> KNIGHT_DREAM_ENTER = sound("knight_of_misfortune.dream_enter");
    /** A dream bends. */
    public static final RegistryObject<SoundEvent> KNIGHT_DREAM_SHAPE = sound("knight_of_misfortune.dream_shape");
    /** A Requiem is sung. */
    public static final RegistryObject<SoundEvent> KNIGHT_REQUIEM = sound("knight_of_misfortune.requiem");
    /** Souls are soothed. */
    public static final RegistryObject<SoundEvent> KNIGHT_SOOTHE = sound("knight_of_misfortune.soothe");
    /** A spirit leaves the teeth. */
    public static final RegistryObject<SoundEvent> KNIGHT_TEETH = sound("knight_of_misfortune.teeth");
    /** A banshee wails. */
    public static final RegistryObject<SoundEvent> KNIGHT_BANSHEE = sound("knight_of_misfortune.banshee");
    /** Something moves through the earth. */
    public static final RegistryObject<SoundEvent> KNIGHT_EARTH = sound("knight_of_misfortune.earth");
    /** A gale spirit lifts. */
    public static final RegistryObject<SoundEvent> KNIGHT_GALE = sound("knight_of_misfortune.gale");
    /** The spirits answer. */
    public static final RegistryObject<SoundEvent> KNIGHT_COMMAND_SPIRITS = sound("knight_of_misfortune.command_spirits");
    /** The night spreads. */
    public static final RegistryObject<SoundEvent> KNIGHT_NIGHT_DOMAIN = sound("knight_of_misfortune.night_domain");
    /** Hair lashes out. */
    public static final RegistryObject<SoundEvent> KNIGHT_HAIR = sound("knight_of_misfortune.hair");
    /** Misfortune is bestowed. */
    public static final RegistryObject<SoundEvent> KNIGHT_CURSE = sound("knight_of_misfortune.curse");
    /** Something goes wrong. */
    public static final RegistryObject<SoundEvent> KNIGHT_MISHAP = sound("knight_of_misfortune.mishap");
    /** Catastrophe strikes. */
    public static final RegistryObject<SoundEvent> KNIGHT_CATASTROPHE = sound("knight_of_misfortune.catastrophe");
    /** A demonic wolf awakens. */
    public static final RegistryObject<SoundEvent> KNIGHT_WOLF_FORM = sound("knight_of_misfortune.wolf_form");
    /** A demonic wolf howls. */
    public static final RegistryObject<SoundEvent> KNIGHT_WOLF_HOWL = sound("knight_of_misfortune.wolf_howl");
    /** A wolf bites. */
    public static final RegistryObject<SoundEvent> KNIGHT_WOLF_BITE = sound("knight_of_misfortune.wolf_bite");
    /** A wolf's step. */
    public static final RegistryObject<SoundEvent> KNIGHT_WOLF_STEP = sound("knight_of_misfortune.wolf_step");
    /** The Sword of Darkness forms. */
    public static final RegistryObject<SoundEvent> KNIGHT_DARK_SWORD = sound("knight_of_misfortune.dark_sword");
    /** A tide of Darkness surges. */
    public static final RegistryObject<SoundEvent> KNIGHT_DARK_TIDE = sound("knight_of_misfortune.dark_tide");
    /** Eternal Sleep. */
    public static final RegistryObject<SoundEvent> KNIGHT_EDICT_SLEEP = sound("knight_of_misfortune.edict_sleep");
    /** Despair. */
    public static final RegistryObject<SoundEvent> KNIGHT_EDICT_DESPAIR = sound("knight_of_misfortune.edict_despair");
    /** Destruction. */
    public static final RegistryObject<SoundEvent> KNIGHT_EDICT_DESTRUCTION = sound("knight_of_misfortune.edict_destruction");
    /** A Nightmare World opens. */
    public static final RegistryObject<SoundEvent> KNIGHT_NIGHTMARE_WORLD = sound("knight_of_misfortune.nightmare_world");
    /** Horror. */
    public static final RegistryObject<SoundEvent> KNIGHT_HORROR = sound("knight_of_misfortune.horror");
    /** Something is concealed. */
    public static final RegistryObject<SoundEvent> KNIGHT_CONCEAL = sound("knight_of_misfortune.conceal");
    /** Something is revealed. */
    public static final RegistryObject<SoundEvent> KNIGHT_REVEAL = sound("knight_of_misfortune.reveal");
    /** A secret is hidden. */
    public static final RegistryObject<SoundEvent> KNIGHT_SECRET = sound("knight_of_misfortune.secret");
    /** A Concealed World closes. */
    public static final RegistryObject<SoundEvent> KNIGHT_CONCEALED_WORLD = sound("knight_of_misfortune.concealed_world");
    /** Darkness gathers. */
    public static final RegistryObject<SoundEvent> KNIGHT_MANTLE = sound("knight_of_misfortune.mantle");
    /** Shadows strike. */
    public static final RegistryObject<SoundEvent> KNIGHT_SHADOW_SWING = sound("knight_of_misfortune.shadow_swing");
    /** Eternal Rest. */
    public static final RegistryObject<SoundEvent> KNIGHT_ETERNAL_REST = sound("knight_of_misfortune.eternal_rest");
    /** The Destination of All Things opens. */
    public static final RegistryObject<SoundEvent> KNIGHT_DESTINATION = sound("knight_of_misfortune.destination");
    /** Something dissolves into darkness. */
    public static final RegistryObject<SoundEvent> KNIGHT_DISSOLVE = sound("knight_of_misfortune.dissolve");

    // ---- Chained (made by tools/model_gen/abomination/sounds.py, played by ChainedFx)
    /** A chain of blood lashes out. */
    public static final RegistryObject<SoundEvent> ABOMINATION_CHAIN_WHIP = sound("abomination.chain_whip");
    /** Chains bind tight. */
    public static final RegistryObject<SoundEvent> ABOMINATION_CHAIN_BIND = sound("abomination.chain_bind");
    /** Blood drips. */
    public static final RegistryObject<SoundEvent> ABOMINATION_BLEED = sound("abomination.bleed");
    /** Chains lock round a body. */
    public static final RegistryObject<SoundEvent> ABOMINATION_RESTRAINT = sound("abomination.restraint");
    /** Chains fall away. */
    public static final RegistryObject<SoundEvent> ABOMINATION_UNCHAIN = sound("abomination.unchain");
    /** A false moon stares. */
    public static final RegistryObject<SoundEvent> ABOMINATION_MOONSTRUCK = sound("abomination.moonstruck");
    /** Mad laughter. */
    public static final RegistryObject<SoundEvent> ABOMINATION_MADNESS = sound("abomination.madness");
    /** A heart races in frenzy. */
    public static final RegistryObject<SoundEvent> ABOMINATION_FRENZY = sound("abomination.frenzy");
    /** The frenzy fades. */
    public static final RegistryObject<SoundEvent> ABOMINATION_FRENZY_CRASH = sound("abomination.frenzy_crash");
    /** A werewolf pounces. */
    public static final RegistryObject<SoundEvent> ABOMINATION_POUNCE = sound("abomination.pounce");
    /** Claws rend. */
    public static final RegistryObject<SoundEvent> ABOMINATION_CLAW = sound("abomination.claw");
    /** Bones twist into a wolf. */
    public static final RegistryObject<SoundEvent> ABOMINATION_WEREWOLF_FORM = sound("abomination.werewolf_form");
    /** A werewolf howls. */
    public static final RegistryObject<SoundEvent> ABOMINATION_HOWL = sound("abomination.howl");
    /** The dead claw out of the ground. */
    public static final RegistryObject<SoundEvent> ABOMINATION_RAISE_DEAD = sound("abomination.raise_dead");
    /** A zombie groans. */
    public static final RegistryObject<SoundEvent> ABOMINATION_GROAN = sound("abomination.groan");
    /** A grave chill spreads. */
    public static final RegistryObject<SoundEvent> ABOMINATION_GRAVE_CHILL = sound("abomination.grave_chill");
    /** Ice locks a body. */
    public static final RegistryObject<SoundEvent> ABOMINATION_FREEZE = sound("abomination.freeze");
    /** A heart stops, yet goes on. */
    public static final RegistryObject<SoundEvent> ABOMINATION_UNDYING = sound("abomination.undying");
    /** A death knell tolls. */
    public static final RegistryObject<SoundEvent> ABOMINATION_SENTENCE = sound("abomination.sentence");
    /** The sentence counts down. */
    public static final RegistryObject<SoundEvent> ABOMINATION_SENTENCE_TICK = sound("abomination.sentence_tick");
    /** A death sentence falls. */
    public static final RegistryObject<SoundEvent> ABOMINATION_SENTENCE_FALL = sound("abomination.sentence_fall");
    /** Someone steps into a reflection. */
    public static final RegistryObject<SoundEvent> ABOMINATION_MIRROR_ENTER = sound("abomination.mirror_enter");
    /** Someone steps out of a reflection. */
    public static final RegistryObject<SoundEvent> ABOMINATION_MIRROR_EXIT = sound("abomination.mirror_exit");
    /** A spirit takes a body. */
    public static final RegistryObject<SoundEvent> ABOMINATION_POSSESSION = sound("abomination.possession");
    /** A spirit leaves a body. */
    public static final RegistryObject<SoundEvent> ABOMINATION_POSSESSION_EXIT = sound("abomination.possession_exit");
    /** Ghosts rise. */
    public static final RegistryObject<SoundEvent> ABOMINATION_GHOST_HOST = sound("abomination.ghost_host");
    /** A ghost wails. */
    public static final RegistryObject<SoundEvent> ABOMINATION_GHOST_WAIL = sound("abomination.ghost_wail");
    /** Objects rise on strings. */
    public static final RegistryObject<SoundEvent> ABOMINATION_ANIMATE = sound("abomination.animate");
    /** Something is hurled. */
    public static final RegistryObject<SoundEvent> ABOMINATION_HURL = sound("abomination.hurl");
    /** Grave shackles close. */
    public static final RegistryObject<SoundEvent> ABOMINATION_SHACKLES = sound("abomination.shackles");
    /** Shared pain. */
    public static final RegistryObject<SoundEvent> ABOMINATION_PAIN_LINK = sound("abomination.pain_link");
    /** A curse is laid. */
    public static final RegistryObject<SoundEvent> ABOMINATION_CURSE = sound("abomination.curse");
    /** A cursed relic is placed. */
    public static final RegistryObject<SoundEvent> ABOMINATION_RELIC_SET = sound("abomination.relic_set");
    /** A cursed relic wakes. */
    public static final RegistryObject<SoundEvent> ABOMINATION_RELIC_TRIGGER = sound("abomination.relic_trigger");
    /** A hush falls. */
    public static final RegistryObject<SoundEvent> ABOMINATION_SILENCE = sound("abomination.silence");
    /** A baneful mist rolls in. */
    public static final RegistryObject<SoundEvent> ABOMINATION_BANE_MIST = sound("abomination.bane_mist");
    /** A blight spreads. */
    public static final RegistryObject<SoundEvent> ABOMINATION_BLIGHT_JUMP = sound("abomination.blight_jump");
    /** An abomination takes form. */
    public static final RegistryObject<SoundEvent> ABOMINATION_ABOMINATION_FORM = sound("abomination.abomination_form");
    /** Calamity strikes. */
    public static final RegistryObject<SoundEvent> ABOMINATION_CALAMITY = sound("abomination.calamity");
    /** Thorns burst from the ground. */
    public static final RegistryObject<SoundEvent> ABOMINATION_THORN_BURST = sound("abomination.thorn_burst");
    /** Thorns pierce. */
    public static final RegistryObject<SoundEvent> ABOMINATION_THORN_HIT = sound("abomination.thorn_hit");
    /** A thorned mausoleum seals. */
    public static final RegistryObject<SoundEvent> ABOMINATION_MAUSOLEUM = sound("abomination.mausoleum");
    /** A coffin is sealed. */
    public static final RegistryObject<SoundEvent> ABOMINATION_COFFIN_CLOSE = sound("abomination.coffin_close");
    /** A coffin opens. */
    public static final RegistryObject<SoundEvent> ABOMINATION_COFFIN_OPEN = sound("abomination.coffin_open");
    /** A garden of thorns grows. */
    public static final RegistryObject<SoundEvent> ABOMINATION_THORN_GARDEN = sound("abomination.thorn_garden");
    /** Roses heal. */
    public static final RegistryObject<SoundEvent> ABOMINATION_ROSE_HEAL = sound("abomination.rose_heal");

    // ---------- Duke Of Entropy (tools/model_gen/prince_of_abolition/sounds.py) ----------

    /** A gavel falls. */
    public static final RegistryObject<SoundEvent> ABOLITION_VERDICT = sound("prince_of_abolition.verdict");
    /** Quiet words are spoken. */
    public static final RegistryObject<SoundEvent> ABOLITION_BRAINWASH = sound("prince_of_abolition.brainwash");
    /** A crushing blow. */
    public static final RegistryObject<SoundEvent> ABOLITION_BRUTE_FORCE = sound("prince_of_abolition.brute_force");
    /** A will hardens. */
    public static final RegistryObject<SoundEvent> ABOLITION_IRON_WILL = sound("prince_of_abolition.iron_will");
    /** Coins change hands. */
    public static final RegistryObject<SoundEvent> ABOLITION_BRIBE = sound("prince_of_abolition.bribe");
    /** Strength drains away. */
    public static final RegistryObject<SoundEvent> ABOLITION_WEAKEN = sound("prince_of_abolition.weaken");
    /** Someone is won over. */
    public static final RegistryObject<SoundEvent> ABOLITION_CHARM = sound("prince_of_abolition.charm");
    /** Pride swells. */
    public static final RegistryObject<SoundEvent> ABOLITION_ARROGANCE = sound("prince_of_abolition.arrogance");
    /** A thread pulls taut. */
    public static final RegistryObject<SoundEvent> ABOLITION_CONNECT = sound("prince_of_abolition.connect");
    /** A coin is flicked. */
    public static final RegistryObject<SoundEvent> ABOLITION_COIN_SHOT = sound("prince_of_abolition.coin_shot");
    /** A coin ricochets. */
    public static final RegistryObject<SoundEvent> ABOLITION_RICOCHET = sound("prince_of_abolition.ricochet");
    /** Something is distorted. */
    public static final RegistryObject<SoundEvent> ABOLITION_DISTORT = sound("prince_of_abolition.distort");
    /** A shot is turned back. */
    public static final RegistryObject<SoundEvent> ABOLITION_REFLECT = sound("prince_of_abolition.reflect");
    /** An illusory door appears. */
    public static final RegistryObject<SoundEvent> ABOLITION_DOOR_RISE = sound("prince_of_abolition.door_rise");
    /** A door slams shut. */
    public static final RegistryObject<SoundEvent> ABOLITION_SEAL = sound("prince_of_abolition.seal");
    /** A Seal breaks. */
    public static final RegistryObject<SoundEvent> ABOLITION_SEAL_BREAK = sound("prince_of_abolition.seal_break");
    /** Greed spreads. */
    public static final RegistryObject<SoundEvent> ABOLITION_CORROSION = sound("prince_of_abolition.corrosion");
    /** A beam of ruin. */
    public static final RegistryObject<SoundEvent> ABOLITION_RUIN = sound("prince_of_abolition.ruin");
    /** Someone steps through a mausoleum. */
    public static final RegistryObject<SoundEvent> ABOLITION_STEP = sound("prince_of_abolition.step");
    /** Order comes apart. */
    public static final RegistryObject<SoundEvent> ABOLITION_DISORDER = sound("prince_of_abolition.disorder");
    /** Distance is disordered. */
    public static final RegistryObject<SoundEvent> ABOLITION_PACES = sound("prince_of_abolition.paces");
    /** A false self bursts. */
    public static final RegistryObject<SoundEvent> ABOLITION_DECOY_BURST = sound("prince_of_abolition.decoy_burst");
    /** Majesty presses down. */
    public static final RegistryObject<SoundEvent> ABOLITION_MAJESTY = sound("prince_of_abolition.majesty");
    /** A feeling is bestowed. */
    public static final RegistryObject<SoundEvent> ABOLITION_BESTOWMENT = sound("prince_of_abolition.bestowment");
    /** A rule gives way. */
    public static final RegistryObject<SoundEvent> ABOLITION_EXPLOIT = sound("prince_of_abolition.exploit");
    /** Something is magnified. */
    public static final RegistryObject<SoundEvent> ABOLITION_MAGNIFY = sound("prince_of_abolition.magnify");
    /** The ground quakes. */
    public static final RegistryObject<SoundEvent> ABOLITION_QUAKE = sound("prince_of_abolition.quake");
    /** A mausoleum rises. */
    public static final RegistryObject<SoundEvent> ABOLITION_MAUSOLEUM_RAISE = sound("prince_of_abolition.mausoleum_raise");
    /** A mausoleum crumbles. */
    public static final RegistryObject<SoundEvent> ABOLITION_MAUSOLEUM_CRUMBLE = sound("prince_of_abolition.mausoleum_crumble");
    /** A mausoleum fires. */
    public static final RegistryObject<SoundEvent> ABOLITION_SALVO = sound("prince_of_abolition.salvo");
    /** A sanctuary hums. */
    public static final RegistryObject<SoundEvent> ABOLITION_SANCTUARY = sound("prince_of_abolition.sanctuary");
    /** The Emperor rises again. */
    public static final RegistryObject<SoundEvent> ABOLITION_REBIRTH = sound("prince_of_abolition.rebirth");
    /** Black bolts burst out. */
    public static final RegistryObject<SoundEvent> ABOLITION_FRENZY = sound("prince_of_abolition.frenzy");
    /** Order unravels. */
    public static final RegistryObject<SoundEvent> ABOLITION_ENTROPY = sound("prince_of_abolition.entropy");
    /** The world falls silent. */
    public static final RegistryObject<SoundEvent> ABOLITION_ABOLITION = sound("prince_of_abolition.abolition");
    /** Something is abolished. */
    public static final RegistryObject<SoundEvent> ABOLITION_EXILE = sound("prince_of_abolition.exile");
    /** Something returns. */
    public static final RegistryObject<SoundEvent> ABOLITION_EXILE_RETURN = sound("prince_of_abolition.exile_return");
    /** Everything turns over. */
    public static final RegistryObject<SoundEvent> ABOLITION_INVERSION = sound("prince_of_abolition.inversion");
    /** A coronation. */
    public static final RegistryObject<SoundEvent> ABOLITION_CORONATION = sound("prince_of_abolition.coronation");
    /** A Decree is spoken. */
    public static final RegistryObject<SoundEvent> ABOLITION_DECREE = sound("prince_of_abolition.decree");
    /** An order stands. */
    public static final RegistryObject<SoundEvent> ABOLITION_ORDER = sound("prince_of_abolition.order");

    // ---------- Hermit (tools/model_gen/knowledge_emperor/sounds.py) ----------

    /** Hidden things are pried open. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_PRY = sound("knowledge_emperor.pry");
    /** A pendulum swings. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_DOWSE = sound("knowledge_emperor.dowse");
    /** The Hidden Sage whispers. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_WHISPER = sound("knowledge_emperor.whisper");
    /** Something stirs out of sight. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_CHIME = sound("knowledge_emperor.chime");
    /** A weak point is struck. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_WEAK_POINT = sound("knowledge_emperor.weak_point");
    /** Someone slips aside. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_SIDESTEP = sound("knowledge_emperor.sidestep");
    /** Glyphs sweep the air. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_GLYPH_SWING = sound("knowledge_emperor.glyph_swing");
    /** A hex is laid. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_HEX = sound("knowledge_emperor.hex");
    /** A hex passes on. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_HEX_JUMP = sound("knowledge_emperor.hex_jump");
    /** A frost bolt flies. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_BOLT_FROST = sound("knowledge_emperor.bolt_frost");
    /** A lightning bolt crackles. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_BOLT_LIGHTNING = sound("knowledge_emperor.bolt_lightning");
    /** A fire bolt roars. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_BOLT_FIRE = sound("knowledge_emperor.bolt_fire");
    /** A scroll is read. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_SCROLL_READ = sound("knowledge_emperor.scroll_read");
    /** A scroll is inscribed. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_SCROLL_INSCRIBE = sound("knowledge_emperor.scroll_inscribe");
    /** A scroll is ready. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_SCROLL_READY = sound("knowledge_emperor.scroll_ready");
    /** A freezing ray falls. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_FREEZE_RAY = sound("knowledge_emperor.freeze_ray");
    /** A paralysing ray strikes. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_PARALYSIS_RAY = sound("knowledge_emperor.paralysis_ray");
    /** Starlight gathers. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_STARLIGHT_GATHER = sound("knowledge_emperor.starlight_gather");
    /** Amber sets. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_AMBER_SET = sound("knowledge_emperor.amber_set");
    /** Amber shatters. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_AMBER_BREAK = sound("knowledge_emperor.amber_break");
    /** A body flows as starlight. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_STELLAR_SELF = sound("knowledge_emperor.stellar_self");
    /** A star falls. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_STAR_FALL = sound("knowledge_emperor.star_fall");
    /** A star bursts. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_STAR_BURST = sound("knowledge_emperor.star_burst");
    /** Stars take their places. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_STAR_GUARD = sound("knowledge_emperor.star_guard");
    /** A star turns a shot aside. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_STAR_BLOCK = sound("knowledge_emperor.star_block");
    /** A tale is told. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_TALE = sound("knowledge_emperor.tale");
    /** A lullaby plays. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_SLEEPING_BEAUTY = sound("knowledge_emperor.sleeping_beauty");
    /** A sleeper wakes. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_AWAKEN = sound("knowledge_emperor.awaken");
    /** Avalon rises from the mist. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_AVALON = sound("knowledge_emperor.avalon");
    /** A weak spot is laid bare. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_ACHILLES = sound("knowledge_emperor.achilles");
    /** Pandora's box opens. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_PANDORA = sound("knowledge_emperor.pandora");
    /** The future is glimpsed. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_FORESIGHT = sound("knowledge_emperor.foresight");
    /** A blow is foreseen and dodged. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_DODGE = sound("knowledge_emperor.dodge");
    /** A fate is pronounced. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_PROPHECY = sound("knowledge_emperor.prophecy");
    /** Fate draws nearer. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_PROPHECY_TICK = sound("knowledge_emperor.prophecy_tick");
    /** The prophecy comes true. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_RUIN = sound("knowledge_emperor.ruin");
    /** A body becomes information. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_INFORMATIZE = sound("knowledge_emperor.informatize");
    /** Information takes shape again. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_REFORM = sound("knowledge_emperor.reform");
    /** A false copy bursts into text. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_DECOY_BURST = sound("knowledge_emperor.decoy_burst");
    /** Something is erased. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_ERASE = sound("knowledge_emperor.erase");
    /** Knowledge floods a mind. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_OVERLOAD = sound("knowledge_emperor.overload");
    /** A mind bursts. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_MIND_BURST = sound("knowledge_emperor.mind_burst");
    /** A Lance of Knowledge forms. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_LANCE_FORM = sound("knowledge_emperor.lance_form");
    /** A Lance of Knowledge strikes. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_LANCE_IMPACT = sound("knowledge_emperor.lance_impact");
    /** Knowledge is condensed. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_CONDENSE = sound("knowledge_emperor.condense");
    /** Someone vanishes into knowledge. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_EMBODIMENT = sound("knowledge_emperor.embodiment");
    /** A pulse of knowledge. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_INDOCTRINATION = sound("knowledge_emperor.indoctrination");
    /** The Knowledge Moor opens. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_KINGDOM = sound("knowledge_emperor.kingdom");
    /** The Law of Three. */
    public static final RegistryObject<SoundEvent> KNOWLEDGE_LAW_OF_THREE = sound("knowledge_emperor.law_of_three");

    // ---------- Paragon (tools/model_gen/illuminator/sounds.py) ----------

    /** A flask is thrown. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_FLASK_THROW = sound("illuminator.flask_throw");
    /** A flask bursts. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_FLASK_BURST = sound("illuminator.flask_burst");
    /** Acid hisses. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_ACID_HISS = sound("illuminator.acid_hiss");
    /** Someone steps back in time. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_RECALL = sound("illuminator.recall");
    /** A survey pulse spreads. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_SURVEY = sound("illuminator.survey");
    /** A chalk circle is drawn. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_RITUAL_CIRCLE = sound("illuminator.ritual_circle");
    /** The ritual circle hums. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_RITUAL_PULSE = sound("illuminator.ritual_pulse");
    /** Something is appraised. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_APPRAISE = sound("illuminator.appraise");
    /** A flaw is struck. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_EXPLOIT_FLAW = sound("illuminator.exploit_flaw");
    /** A construct falls apart. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_CONSTRUCT_BREAK = sound("illuminator.construct_break");
    /** Clockwork winds. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_RIFLE_WIND = sound("illuminator.rifle_wind");
    /** A clockwork rifle fires. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_RIFLE_SHOT = sound("illuminator.rifle_shot");
    /** A cannon unfolds. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_CANNON_UNFOLD = sound("illuminator.cannon_unfold");
    /** A spirit cannon fires. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_CANNON_FIRE = sound("illuminator.cannon_fire");
    /** A cannonball bursts. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_CANNON_BLAST = sound("illuminator.cannon_blast");
    /** A brooch is pinned. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_BROOCH_PIN = sound("illuminator.brooch_pin");
    /** A brooch shatters. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_BROOCH_BURST = sound("illuminator.brooch_burst");
    /** A ray of cursed starlight. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_STAR_CURSE = sound("illuminator.star_curse");
    /** A curse deepens. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_CURSE_STEP = sound("illuminator.curse_step");
    /** Starlight presses down. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_BLESSING_STARS = sound("illuminator.blessing_stars");
    /** A false sky opens. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_FALSE_CONSTELLATIONS = sound("illuminator.false_constellations");
    /** A meteor falls. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_METEOR_FALL = sound("illuminator.meteor_fall");
    /** A meteor strikes. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_METEOR_IMPACT = sound("illuminator.meteor_impact");
    /** A doll rises from the ground. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_DOLL_RISE = sound("illuminator.doll_rise");
    /** A doll crumbles. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_DOLL_FALL = sound("illuminator.doll_fall");
    /** A golem assembles. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_GOLEM_ASSEMBLE = sound("illuminator.golem_assemble");
    /** A golem strikes. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_GOLEM_STRIKE = sound("illuminator.golem_strike");
    /** A golem calls out. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_GOLEM_TAUNT = sound("illuminator.golem_taunt");
    /** Mechanical plates clamp on. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_MECH_ON = sound("illuminator.mech_on");
    /** A jetpack roars. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_JETPACK = sound("illuminator.jetpack");
    /** Mechanical plates come away. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_MECH_OFF = sound("illuminator.mech_off");
    /** Dissociation beams out. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_DISSOCIATION = sound("illuminator.dissociation");
    /** Someone turns into pages. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_KNOWLEDGE_SPIRIT = sound("illuminator.knowledge_spirit");
    /** A mind is entered. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_MIND_ENTER = sound("illuminator.mind_enter");
    /** Life is absorbed. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_ABSORPTION = sound("illuminator.absorption");
    /** The laws are rewritten. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_REWRITE_PRINCIPLES = sound("illuminator.rewrite_principles");
    /** A colossus assembles. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_COLOSSUS_ASSEMBLE = sound("illuminator.colossus_assemble");
    /** A colossus steps. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_COLOSSUS_STEP = sound("illuminator.colossus_step");
    /** A fusion beam charges. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_FUSION_CHARGE = sound("illuminator.fusion_charge");
    /** A fusion beam fires. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_FUSION_BEAM = sound("illuminator.fusion_beam");
    /** Someone dissolves into steam. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_STEAM_FORM = sound("illuminator.steam_form");
    /** Steam takes shape again. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_STEAM_REFORM = sound("illuminator.steam_reform");
    /** Something is seen through. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_ANALYSIS = sound("illuminator.analysis");
    /** Scrolls of civilization unfold. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_SCROLLS_UNFOLD = sound("illuminator.scrolls_unfold");
    /** Scrolls fly outward. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_SCROLLS_RELEASE = sound("illuminator.scrolls_release");
    /** A vision of a lost age. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_IMMERSION = sound("illuminator.immersion");
    /** A lattice of equations closes. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_MAZE_CLOSE = sound("illuminator.maze_close");
    /** Enlightenment. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_ENLIGHTENMENT = sound("illuminator.enlightenment");
    /** A symphony plays. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_MASTERWORK = sound("illuminator.masterwork");
    /** Knowledge is rejected. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_REALITY_KNOWLEDGE = sound("illuminator.reality_knowledge");
    /** Someone is written into a book. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_BOOK_WRITE = sound("illuminator.book_write");
    /** Someone steps out of a book. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_BOOK_RELEASE = sound("illuminator.book_release");
    /** Mechanical Heaven descends. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_MECHANICAL_HEAVEN = sound("illuminator.mechanical_heaven");
    /** Gears sweep the air. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_GEAR_SWING = sound("illuminator.gear_swing");
    /** Pages sweep the air. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_PAGE_SWING = sound("illuminator.page_swing");
    /** A blueprint strike. */
    public static final RegistryObject<SoundEvent> ILLUMINATOR_BLUEPRINT_STRIKE = sound("illuminator.blueprint_strike");

    // ---------- Condenser (tools/model_gen/star_dragon/sounds.py) ----------

    /** The stars are charted. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_STAR_CHART = sound("star_dragon.star_chart");
    /** Fate is glimpsed. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_FATE_GLIMPSE = sound("star_dragon.fate_glimpse");
    /** Someone slips aside. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_GLIMPSE_DODGE = sound("star_dragon.glimpse_dodge");
    /** Gravity presses down. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_GRAVITY_PRESS = sound("star_dragon.gravity_press");
    /** Gravity lets go. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_GRAVITY_LIFT = sound("star_dragon.gravity_lift");
    /** Someone is slammed down. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_GRAVITY_SLAM = sound("star_dragon.gravity_slam");
    /** A magnetic pull. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_MAGNET_PULL = sound("star_dragon.magnet_pull");
    /** Bodies collide. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_MAGNET_COLLIDE = sound("star_dragon.magnet_collide");
    /** A void opens. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_VOID_OPEN = sound("star_dragon.void_open");
    /** A void closes. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_VOID_CLOSE = sound("star_dragon.void_close");
    /** The void freezes. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_VOID_FREEZE = sound("star_dragon.void_freeze");
    /** A ray takes aim. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_RAY_WARN = sound("star_dragon.ray_warn");
    /** A weakening ray fires. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_RAY_WEAKENING = sound("star_dragon.ray_weakening");
    /** Piercing rays fire. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_RAY_PIERCING = sound("star_dragon.ray_piercing");
    /** Flesh melts. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_WEAKENED_MELT = sound("star_dragon.weakened_melt");
    /** Someone passes through the void. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_VOID_PASSAGE = sound("star_dragon.void_passage");
    /** A wave surges. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_TIDAL_SURGE = sound("star_dragon.tidal_surge");
    /** A blow is parried. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_SURGE_PARRY = sound("star_dragon.surge_parry");
    /** Scales spread. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_SCALES_ON = sound("star_dragon.scales_on");
    /** Scales fall away. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_SCALES_OFF = sound("star_dragon.scales_off");
    /** Sunlight gathers. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_SUNLIGHT_CHARGE = sound("star_dragon.sunlight_charge");
    /** A ray of sunlight fires. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_SUNLIGHT_RAY = sound("star_dragon.sunlight_ray");
    /** Gravity gathers. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_HEAVYBRINGING = sound("star_dragon.heavybringing");
    /** Fate converges. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_FATE_CONVERGENCE = sound("star_dragon.fate_convergence");
    /** Misfortune strikes. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_MISFORTUNE = sound("star_dragon.misfortune");
    /** The air turns dense. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_HEAVY_SPHERE = sound("star_dragon.heavy_sphere");
    /** Something stops at a shell. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_SPHERE_BLOCK = sound("star_dragon.sphere_block");
    /** A series of rays fires. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_SERIES_OF_RAYS = sound("star_dragon.series_of_rays");
    /** Sight reaches far. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_REMOTE_SIGHT = sound("star_dragon.remote_sight");
    /** An asteroid falls. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_ASTEROID_FALL = sound("star_dragon.asteroid_fall");
    /** An asteroid strikes. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_ASTEROID_IMPACT = sound("star_dragon.asteroid_impact");
    /** A grazed star hums. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_GRAZED_STAR = sound("star_dragon.grazed_star");
    /** Nuclei loosen. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_FISSION_GLOW = sound("star_dragon.fission_glow");
    /** Fission bursts. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_FISSION_BURST = sound("star_dragon.fission_burst");
    /** Radiation crackles. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_RADIATION = sound("star_dragon.radiation");
    /** An electric arc. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_ARC = sound("star_dragon.arc");
    /** Fusion clusters condense. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_FUSION_CONDENSE = sound("star_dragon.fusion_condense");
    /** A fusion cluster flies. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_FUSION_LAUNCH = sound("star_dragon.fusion_launch");
    /** A fusion cluster bursts. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_FUSION_BURST = sound("star_dragon.fusion_burst");
    /** A Radiant Angel unfolds. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_RADIANT_ANGEL = sound("star_dragon.radiant_angel");
    /** Radiance burns. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_RADIANCE = sound("star_dragon.radiance");
    /** A form fades. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_FORM_END = sound("star_dragon.form_end");
    /** Time slows. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_TIME_DILATION = sound("star_dragon.time_dilation");
    /** Something hangs in time. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_TIME_HANG = sound("star_dragon.time_hang");
    /** Something vast descends. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_PLANET_DESCEND = sound("star_dragon.planet_descend");
    /** Planetfall. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_PLANET_IMPACT = sound("star_dragon.planet_impact");
    /** Cracks of light burn. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_LIGHT_CRACKS = sound("star_dragon.light_cracks");
    /** A Condenser roars. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_STAR_DRAGON = sound("star_dragon.star_dragon");
    /** Vast wings beat. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_DRAGON_WING = sound("star_dragon.dragon_wing");
    /** An asteroid is launched. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_DRAGON_SHOT = sound("star_dragon.dragon_shot");
    /** A body grows impossibly dense. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_NEUTRON_STAR = sound("star_dragon.neutron_star");
    /** Crushing weight. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_NEUTRON_CRUSH = sound("star_dragon.neutron_crush");
    /** Light drains away. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_SINGULARITY_GATHER = sound("star_dragon.singularity_gather");
    /** A black hole opens. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_SINGULARITY_OPEN = sound("star_dragon.singularity_open");
    /** A black hole closes. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_SINGULARITY_COLLAPSE = sound("star_dragon.singularity_collapse");
    /** Certainty dissolves. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_QUANTUM = sound("star_dragon.quantum");
    /** Something slips. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_QUANTUM_SLIP = sound("star_dragon.quantum_slip");
    /** A warning chime. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_INTUITION = sound("star_dragon.intuition");
    /** Starlight answers. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_STARGAZING = sound("star_dragon.stargazing");
    /** A heavy step. */
    public static final RegistryObject<SoundEvent> STAR_DRAGON_DENSE_STEP = sound("star_dragon.dense_step");

    // ---------- Sublunary Eye (tools/model_gen/observer/sounds.py writes the files, sounds.json and the subtitles)

    /**
     * The Sublunary Eye Pathway's sounds by name: event "observer.<name>". Play one with ModSounds.observer("bloom"). A new sound:
     * its function in tools/model_gen/observer/sounds.py, run it, and its name in this list.
     */
    public static final java.util.Map<String, RegistryObject<SoundEvent>> OBSERVER = group("observer",
            "totem_ritual", "totem_rise", "territory_chime", "territory_end", "borrow", "gale", "earth_spike",
            "water_lash", "thorn_snare", "beast_call", "ink_servants", "servant_strike", "painting_world_open",
            "painting_world_close", "world_barrier", "true_sight", "many_angles", "read_intent", "observed",
            "seen_through", "painting", "painting_quick", "canvas_hang", "painting_seen", "painting_fade", "riot",
            "madness_collapse", "itching", "golden_sun", "sun_burn", "exorcise", "boat_storm", "wave",
            "self_portrait", "portrait_echo", "giant_fall", "giant_impact", "painted_mark", "mark_drive",
            "hide_enter", "hide_exit", "painted_face", "manifest", "manifest_fade", "knight_strike", "archer_shot",
            "fantasy_double", "phase_in", "phase_out", "wings_unfold", "wings_buzz", "wings_fold",
            "painted_lightning", "passage", "hostel_lodge", "hostel_release", "shadow_form", "shadow_form_end",
            "ascension", "string_pluck", "taut_chord_draw", "taut_chord_play", "resonance", "resonance_add",
            "resonance_burst", "harmony", "dissonance", "shadow_blade", "shadow_rise", "fold_space",
            "foregone_write", "foregone_fall", "foregone_survival", "ward_spent", "revival_ritual", "higher_revival",
            "bloom", "bloom_flower", "fall_silent", "silenced", "wake", "erase", "erase_return", "unmade",
            "spirit_chime", "prayer");

    /** One of the Sublunary Eye Pathway's sounds (see OBSERVER). A name that is not there is a mistake in the code: it throws. */
    public static SoundEvent observer(String name) {
        RegistryObject<SoundEvent> sound = OBSERVER.get(name);
        if (sound == null) throw new IllegalArgumentException("No Observer sound called " + name);
        return sound.get();
    }

    // ---------- Death (tools/model_gen/pale_emperor/sounds.py writes the files, sounds.json and the subtitles)

    /**
     * The Death Pathway's (Death pathway) sounds by name: event "pale_emperor.<name>". Play one with
     * ModSounds.paleEmperor("door_slam"), or through DeathPathwayFx, which plays them with every look. A new sound: its
     * function in tools/model_gen/pale_emperor/sounds.py, run it, and its name in this list.
     */
    public static final java.util.Map<String, RegistryObject<SoundEvent>> PALE_EMPEROR = group("pale_emperor",
            "spirit_vision", "spirit_vision_end", "eye_of_death", "death_read", "spirits_answer", "spirit_grasp",
            "spirit_fade", "illusory_eye", "eye_chime", "frost_shadow", "frost_scythe", "frost_end", "earth_spirit",
            "swamp_drag", "lake", "lake_ripple", "pale_girl", "pale_girl_end", "resurrection", "rise", "chant",
            "spirit_pulled", "spirit_swap", "withering_wind", "crumble", "door_mark", "door_slam", "door_suction",
            "arms_reach", "pulled_in", "spat_out", "door_close", "internal_stow", "internal_unleash", "death_envoy",
            "envoy_extract", "sealing", "spirit_step", "zombie_disguise", "spirit_body", "spirit_body_end",
            "reincarnation", "die_and_rise", "serpent_form", "serpent_hiss", "serpent_end", "ferrymans_gaze",
            "gaze_met", "hand_left", "hand_right", "claimed", "styx_boat", "styx_crossing", "styx_pool",
            "absolute_death", "nation_of_the_dead", "nation_end", "pale_flame", "pale_fire", "king_of_the_dead",
            "death_knight", "styx_servant", "decree_warn", "decree", "pale_world", "pale_world_end", "soul_control",
            "feather_seal_draw", "feather_seal_fuse", "pale_death", "eternal_sleep", "endpoint", "endpoint_rise",
            "cycle", "cycle_return", "pallor", "pallor_dead", "legion_join", "legion_rebel", "hunted_chime",
            "undying");

    /** One of the Death Pathway's sounds (see PALE_EMPEROR). A name that is not there is a mistake in the code: it throws. */
    public static SoundEvent deathPathway(String name) {
        RegistryObject<SoundEvent> sound = PALE_EMPEROR.get(name);
        if (sound == null) throw new IllegalArgumentException("No Death sound called " + name);
        return sound.get();
    }

    // ---------- Red Priest (tools/model_gen/conqueror/sounds.py writes the files, sounds.json and the subtitles)

    /**
     * The Red Priest's (Red Priest pathway) sounds by name: event "conqueror.<name>". Play one with
     * ModSounds.conqueror("heavy_blast"). A new sound: its function in tools/model_gen/conqueror/sounds.py, run it, and
     * its name in this list.
     */
    public static final java.util.Map<String, RegistryObject<SoundEvent>> CONQUEROR = group("conqueror",
            "poison_coat", "poison_hit", "dressing", "compress_start", "compress_full", "compress_throw",
            "heavy_blast", "infuse_hit", "infuse_detonate", "serpent_slither", "wall_rise", "spear_throw",
            "spear_nail", "inner_burn", "giant_launch", "enchant", "bomb_stick", "bomb_tick", "parry_guard", "parry",
            "investigate", "weak_point", "split", "bombard_call", "bombard_fall", "sword_plunge", "pale_ring",
            "sacrifice", "lightning_tree", "meteor_call", "meteor_fall", "meteor_impact", "hurricane", "puppets_rise",
            "destruction_throw", "destruction_blast", "vortex", "heaven_sword", "self_sacrifice", "burned_out",
            "conquer_sealed");

    /** One of the Red Priest's sounds (see CONQUEROR). A name that is not there is a mistake in the code: it throws. */
    public static SoundEvent conqueror(String name) {
        RegistryObject<SoundEvent> sound = CONQUEROR.get(name);
        if (sound == null) throw new IllegalArgumentException("No Conqueror sound called " + name);
        return sound.get();
    }

    // ---------- Eternal Aeon (tools/model_gen/eternal_aeon/sounds.py writes the files, sounds.json and the
    // subtitles; keys 4-7 are drawn in sounds_fate.py next to it). Asset names keep the pathway's old name, eternal_aeon.

    /**
     * The Eternal Aeon Pathway's (Circle of Inevitability pathway) sounds by name: event "eternal_aeon.<name>". Play one
     * with EternalAeonFx.sound(sl, at, "loop", 1f, 1f) or ModSounds.angelOfRedemption("loop"). A new sound: its
     * s_ function and subtitle in tools/model_gen/eternal_aeon/sounds.py (or sounds_fate.py), run it, and its name here.
     */
    public static final java.util.Map<String, RegistryObject<SoundEvent>> ANGEL_OF_REDEMPTION = group("eternal_aeon",
            // Beginning, Process, End; key 1 Dance
            "bead", "the_end", "summoning_dance", "possession", "expel", "borrowed_power", "unwanted_guest",
            "enigmatic_dance", "altar_prayer", "spirit_wall", "spirit_wall_end", "spirit_repelled", "memory_dance",
            "memory_glimpse", "rhythm_step", "dance_beat",
            // key 2 Ritual Spells
            "read_luck", "prophecy_spell", "prophecy_answer", "misfortune_gift", "misfortune_taken", "animal_hide",
            "animal_hide_end", "substitution", "rite_chant", "exorcism", "banish",
            // key 3 Contract Book, the mob kit
            "contract_book", "contract_sign", "contract_annul", "contract_call", "burden", "mob_bolt",
            // key 4 Endurance and the Mythical Form
            "endure", "absorb", "mental_compression", "mental_release", "strength_compression", "giant_swell",
            "giant_shrink", "erupt", "snap", "mythical_form", "mythical_form_end", "second_body",
            // key 5 River of Fate
            "fate_observation", "fate_pull", "fate_fragment", "fate_exchange", "death_coming", "magnified_fate",
            "fate_bent",
            // key 6 The Circle
            "circle_drawn", "loop", "destined_fate", "circle_closed", "present_state",
            // key 7 Past, Present, Future
            "reenactment", "return_to_the_past", "past_self", "sins_come_due", "false_cause", "fixed_fate",
            "a_new_possibility", "river_dive", "river_rise", "it_is_inevitable", "inevitable_end", "great_cycle",
            "every_suffering", "redemption", "inevitability");

    /** One of the Eternal Aeon Pathway's sounds (see ANGEL_OF_REDEMPTION). A name that is not there is a mistake in the code: it throws. */
    public static SoundEvent eternalAeon(String name) {
        RegistryObject<SoundEvent> sound = ANGEL_OF_REDEMPTION.get(name);
        if (sound == null) throw new IllegalArgumentException("No Eternal Aeon sound called " + name);
        return sound.get();
    }

    /** The Chaos Mist Pathway's (tools/model_gen/truth/sounds.py): play one with ChaosMistPathwayFx.play(sl, at, "gavel", 1f, 1f). */
    public static final java.util.Map<String, RegistryObject<SoundEvent>> TRUTH = group("truth",
            "coins", "stamp", "gavel", "deal", "whispers", "deconstruct", "profane", "truth_written", "flaw", "uncertain",
            "chaos_mist", "settled", "fog_form");

    /** The Eternal Edict Pathway's (tools/model_gen/blade_of_fate/sounds.py): play one with EternalEdictFx.play(sl, at, "pluck", 1f, 1f). */
    public static final java.util.Map<String, RegistryObject<SoundEvent>> BLADE_OF_FATE = group("blade_of_fate",
            "movement_1", "movement_2", "movement_3", "crescendo", "phrase", "gentle", "tuning", "sour", "score_written",
            "pluck", "snap", "thread", "ripple", "pry", "read", "premonition", "foretell_true", "word", "vow", "fall_here",
            "lived", "trauma",
            "body_falls", "cloth", "death_arranged", "rise", "bend_wrong", "bend_right", "knot", "meeting", "form", "form_ends",
            "loom", "judge_cut", "destiny",
            "shuttle", "weave", "backlash", "sky_falls", "heart_stops", "web", "past", "new_fate", "blade_drawn", "blade_cut", "sever",
            "judgement_begins", "judgement_falls", "river", "edict", "edict_comes", "into_river", "out_of_river", "prayer");

    /** The Second Law Pathway's (tools/model_gen/second_law/sounds.py): secondLaw("cough"). "flies" loops without a seam (3 seconds). */
    public static final java.util.Map<String, RegistryObject<SoundEvent>> SECOND_LAW = group("second_law",
            "cough", "sneeze_spit", "ulcer_burst", "flies", "bed_creak", "stamp", "paper", "denied", "hollow", "collapse",
            "sick", "crisis", "cured", "sample", "rot", "dissolve", "divide", "light_burst", "decline", "certain_death",
            "sure_hit", "heartbeat", "hand_opens", "wither", "grave_dirt", "water_drop", "time_shift", "time_cut",
            "old_age", "obsolete", "arrow", "equilibrium", "one_virus", "horn", "ragnarok_end", "giant_step");

    /** One of the Second Law Pathway's sounds (see SECOND_LAW). A name that is not there is a mistake in the code: it throws. */
    public static SoundEvent secondLaw(String name) {
        RegistryObject<SoundEvent> sound = SECOND_LAW.get(name);
        if (sound == null) throw new IllegalArgumentException("No Second Law sound called " + name);
        return sound.get();
    }

    /**
     * The Last Hourglass's, the Uniqueness of the Second Law (tools/model_gen/last_hourglass/sounds.py): lastHourglass("sand_catch").
     * "ragnarok_wind" loops without a seam (6 seconds).
     */
    public static final java.util.Map<String, RegistryObject<SoundEvent>> LAST_HOURGLASS = group("last_hourglass",
            "glass_cracks", "glass_mends", "mending", "mending_breaks", "hour_noon", "hour_dusk", "hour_midnight", "hours_end",
            "sand_catch", "sand_wind", "sand_changes", "outbreak", "collapse", "hollowed", "husk_rises", "husk_crumbles",
            "long_slow", "long_rust", "long_age", "no_outcome", "river_jump", "shot_sinks", "obsolete",
            "one_way", "ash_step", "ash_fire_out", "ash_crumble",
            "filed", "filed_lands", "filed_dropped", "passed_down", "equilibrium", "great_equilibrium",
            "one_virus", "self_rises", "self_blow", "self_crumbles", "heart_lost",
            "ragnarok_small", "horn_begin", "horn_middle", "horn_end", "ragnarok_wind", "ragnarok_ends", "ragnarok_takes", "ragnarok_stops",
            "certain_ready", "certain_death",
            "slow_start", "slow_over", "ages", "no_healing", "spoils", "rested");

    /** One of The Last Hourglass's sounds (see LAST_HOURGLASS). A name that is not there is a mistake in the code: it throws. */
    public static SoundEvent lastHourglass(String name) {
        RegistryObject<SoundEvent> sound = LAST_HOURGLASS.get(name);
        if (sound == null) throw new IllegalArgumentException("No Last Hourglass sound called " + name);
        return sound.get();
    }

    /**
     * The Fate Spindle's, the Uniqueness of the Eternal Edict (tools/model_gen/fate_spindle/sounds.py, which also says in ticks when each
     * of them strikes): fateSpindle("web"). "river_flows" loops without a seam (4 seconds). The Grand Symphony's movements are 100
     * ticks each: play them one after another at pitch 1, never at a random one, and "symphony_rises" too (it is 60 ticks long).
     */
    public static final java.util.Map<String, RegistryObject<SoundEvent>> FATE_SPINDLE = group("fate_spindle",
            "unsealed", "sealing", "sealing_broken", "sealed", "picked", "fails",
            // threads and sight
            "thread_gathered", "threads_spent", "prying", "sensation", "premonition", "read_ahead", "fated_meeting",
            // weaving
            "weaving", "weave_laid", "weave_true", "weave_true_good", "sky_warning", "sky_falls", "catches_fire", "lightning_fate",
            "web", "web_shares", "tangled", "tangle_tells", "tangled_to_death", "tangled_death", "tangle_ends", "scarred", "scar_struck",
            // the Turning
            "ladies_stand", "ladies_leave", "gatherer_leads", "weaver_leads", "judge_leads", "lady_works", "round_turns",
            "river_begins", "river_flows", "river_takes", "river_heals", "river_ends", "blow_sews",
            // the Edicts
            "edict_opens", "edict_spoken", "edict_everyone", "edict_struck", "edict_punishes", "edict_ends", "edict_binds",
            // escaping death
            "false_death", "false_death_ends", "prepared_death", "fork_marked", "fork_taken", "fork_fades", "anchor_set",
            "eternal_life", "eternal_return",
            // music and bending
            "symphony_rises", "symphony_plays", "symphony_broken", "grand_begins", "grand_movement_1", "grand_movement_2",
            "grand_movement_3", "grand_crescendo", "grand_ends", "word_of_fate", "silenced", "silence_ends", "fates_swapped",
            "three_fates", "new_fate", "new_fate_ends",
            // judgement
            "blade_of_fate", "blessing_cut", "no_healing", "blade_drawn", "blade_swing", "blade_away", "judged", "judged_end",
            "last_edict_named", "last_edict_dies", "last_edict_sleeps", "last_edict_leaves", "last_edict_serves", "last_edict_forgiven",
            "last_edict_undone",
            // prices
            "debt_grows", "debt_paid", "debt_calls", "debt_tick", "debt_collected", "backlash", "heart_torn", "hearts_mended",
            "dreamless", "blind", "eyeless", "hunter_comes", "hunter_leaves");

    /** One of The Fate Spindle's sounds (see FATE_SPINDLE). A name that is not there is a mistake in the code: it throws. */
    public static SoundEvent fateSpindle(String name) {
        RegistryObject<SoundEvent> sound = FATE_SPINDLE.get(name);
        if (sound == null) throw new IllegalArgumentException("No Fate Spindle sound called " + name);
        return sound.get();
    }

    /**
     * How far the loudest of the Everlasting Pathway are sent, in blocks; 0: 16 for every point of volume, like any other sound. How
     * they fade on the way is attenuation_distance in sounds.json (FAR in tools/model_gen/everlasting/sounds.py).
     */
    private static float everlastingCarries(String name) {
        return switch (name) {
            case "name" -> 64;
            case "creed" -> 96;
            case "heart" -> 128;
            case "sky_door", "ravings_1", "ravings_2", "ravings_3", "ravings_4", "ravings_5", "ravings_ends" -> 192;
            default -> name.matches("song_[a-z]+_[1-5]") ? 112 : 0;                             // a bar is played at up to 2.6 times 40 blocks
        };
    }

    /**
     * The Everlasting Pathway's (tools/model_gen/everlasting/sounds.py): everlasting("gate_opens"). Songs: song_GATE_1 to 5, one bar of
     * 40 ticks each, the fifth is the climax; play them one after another at pitch 1, never at a random one (they would drift apart).
     */
    public static final java.util.Map<String, RegistryObject<SoundEvent>> EVERLASTING = group("everlasting", ModSounds::everlastingCarries,
            // passives, keys 1 to 3
            "resonance_stage", "mouth_opens", "mouth_shuts", "whispers", "ravings_burst", "worship", "gate_opens",
            "gate_closes", "insight", "word_lead", "word_tin", "word_bronze", "word_iron", "word_mixed",
            "word_silver", "word_gold", "word_formless", "quill", "praise", "critique", "review_stamp", "murmur",
            "warned", "address_1", "address_2", "address_3", "hand_raised", "cut_off", "eyes_open", "persuade",
            "doubt",
            // key 4: the songs
            "song_starts", "song_ends", "song_breaks",
            "song_lead_1", "song_lead_2", "song_lead_3", "song_lead_4", "song_lead_5",
            "song_tin_1", "song_tin_2", "song_tin_3", "song_tin_4", "song_tin_5",
            "song_bronze_1", "song_bronze_2", "song_bronze_3", "song_bronze_4", "song_bronze_5",
            "song_iron_1", "song_iron_2", "song_iron_3", "song_iron_4", "song_iron_5",
            "song_mixed_1", "song_mixed_2", "song_mixed_3", "song_mixed_4", "song_mixed_5",
            "song_silver_1", "song_silver_2", "song_silver_3", "song_silver_4", "song_silver_5",
            "song_gold_1", "song_gold_2", "song_gold_3", "song_gold_4", "song_gold_5",
            "song_formless_1", "song_formless_2", "song_formless_3", "song_formless_4", "song_formless_5",
            // key 5: living Secrets
            "secret_planted", "secret_lives", "secret_ripe", "secret_acts", "wakes_lead", "wakes_tin", "wakes_bronze",
            "wakes_iron", "wakes_mixed", "wakes_silver", "wakes_gold", "wakes_formless", "secret_leaps",
            "secret_gone", "share", "black_book", "open_secret",
            // key 6: Philosophy and the Mythical Forms
            "question", "question_moves", "question_stone", "question_mad", "question_lost", "thought_body",
            "trade_places", "only_a_thought", "never_there", "materialism", "fizzle", "expelled", "zeno",
            "zeno_holds", "stoicism", "stoicism_due", "nihilism",
            "form_4", "form_3", "form_2", "form_1", "form_0", "form_ends", "form_voice", "tentacle",
            // key 7: letters, the Voice, bodies, creeds, the Ravings
            "letter_folds", "letter_flies", "letter_opens", "letter_1", "letter_2", "letter_3", "letter_4",
            "letter_5", "letter_6", "letter_7", "letter_8", "letter_9", "letter_10", "aspect",
            "name_gathers", "name", "name_echo", "listens", "heart", "heart_mouth", "out_of_heart", "body_taken",
            "body_left",
            "creed", "creed_ends", "sky_door", "ravings_1", "ravings_2", "ravings_3", "ravings_4", "ravings_5",
            "ravings_takes", "ravings_ends", "remains", "returns");

    /** One of the Everlasting Pathway's sounds (see EVERLASTING). A name that is not there is a mistake in the code: it throws. */
    public static SoundEvent everlasting(String name) {
        RegistryObject<SoundEvent> sound = EVERLASTING.get(name);
        if (sound == null) throw new IllegalArgumentException("No Everlasting sound called " + name);
        return sound.get();
    }

    /**
     * How far the loudest of the Tail Devourer Pathway are sent, in blocks; 0: 16 for every point of volume, like any other sound. How
     * they fade on the way is attenuation_distance in sounds.json (FAR in tools/model_gen/tail_devourer_sounds/*.py), which must not be more.
     */
    private static float tailDevourerCarries(String name) {
        return switch (name) {
            case "maelstrom", "juices_pour" -> 48;
            case "breach_up", "nine_strikes", "form_4", "form_1", "ring_closes", "vortex_opens", "vortex",
                    "vortex_shuts" -> 60;
            case "form_3", "form_2", "rule_eaten", "rule_served", "rule_returns", "own_tail", "anew" -> 72;
            case "form_0", "teeth_close" -> 96;
            case "place_gone", "convergence", "hunger_falls" -> 144;
            case "layer_opens", "course_next", "layer_shuts", "course_1", "course_2", "course_3", "course_4",
                    "course_5", "course_6" -> 192;
            default -> name.startsWith("rule_") && !name.equals("rule_taken") && !name.equals("rule_missing") ? 72 : 0;       // rule_ID
        };
    }

    /**
     * The Tail Devourer Pathway's (tools/model_gen/tail_devourer_sounds/sounds.py). TailDevourerFx.play(sl, at, "bite", 1f, 1f) plays them by
     * name; TailDevourerSoundGameTests finds a name that is missing here. stove_works, form_beats_0 to 4, vortex and juices run on without
     * a seam when played every 40 ticks, breach_swims every 10.
     */
    public static final java.util.Map<String, RegistryObject<SoundEvent>> TAIL_DEVOURER = group("tail_devourer", ModSounds::tailDevourerCarries,
            // hunger, key 1
            "hunger_state_sated", "hunger_state_hungry", "hunger_state_ravenous", "hunger_state_starving",
            "starving_bite", "loses_itself", "taste", "dirty_blow_0", "dirty_blow_1", "dirty_blow_2", "hungry_look",
            "adapt", "adapted", "scrounge", "scrounge_ingredient", "gnaw",
            // key 2
            "bite", "crunch", "crunch_block", "finish_the_plate", "clean_plate", "binge", "belch", "belch_foul",
            // key 3
            "read_the_menu", "memory", "season_salt", "season_pepper", "season_ice", "season_chili", "season_vinegar",
            "seasoned_pepper", "pairing_steam", "pairing_fumes", "pairing_bleed", "pairing_sleep", "pairing_turn",
            "pairing_plain", "pairing_friend", "send_it_back", "send_it_back_opens",
            // key 4
            "stove_begins", "stove_works", "stove_ends", "cooked", "cooked_for_good", "carve", "carve_last",
            "carve_shot", "flambe", "dish_eaten", "dish_eaten_for_good", "serve", "cocktail_flies", "cocktail_breaks",
            "bait", "bait_gone", "dark_bolt",
            // key 5
            "maw", "maw_shuts", "swallowed", "spit", "digested", "overeats", "creeper_burst", "ender_blink",
            "deprive", "deprived", "ability_eaten", "ability_returns", "eat_corruption",
            // key 6, characteristics and heads
            "maelstrom", "maelstrom_eats", "maelstrom_ends", "swallow_whole", "spat_out", "breach_dives",
            "breach_swims", "breach_up", "seal_eaten", "eats_characteristic", "head_grows", "head_falls", "heads",
            "nine_strikes", "head_strikes", "head_strikes_own",
            // the Mythical Forms
            "form_4", "form_3", "form_2", "form_1", "form_0", "form_beats_4", "form_beats_3", "form_beats_2",
            "form_beats_1", "form_beats_0", "form_ends", "ring_closes",
            // key 7: rules and concepts (rule_ID: what each of them sounds like)
            "rule_eaten", "rule_taken", "rule_missing", "rule_returns", "rule_served", "rule_light", "rule_fire",
            "rule_gravity", "rule_healing", "rule_edges", "rule_armour", "rule_shots", "rule_passage",
            "rule_emotions", "rule_memories", "rule_spirit", "rule_consciousness", "rule_day_night", "rule_good_evil",
            "rule_order", "rule_disaster",
            // key 7: the rest of it, Sequence 0
            "vortex_opens", "vortex", "vortex_shuts", "teeth_close", "place_gone", "juices_pour", "juices",
            "dissolved", "own_mind", "convergence", "drawn", "hunger_falls", "starves", "own_tail", "own_tail_bursts",
            "anew", "layer_opens", "course_next", "course_1", "course_2", "course_3", "course_4", "course_5",
            "course_6", "layer_shuts");

    /** One of the Tail Devourer Pathway's sounds (see TAIL_DEVOURER). A name that is not there is a mistake in the code: it throws. */
    public static SoundEvent tailDevourer(String name) {
        RegistryObject<SoundEvent> sound = TAIL_DEVOURER.get(name);
        if (sound == null) throw new IllegalArgumentException("No Tail Devourer sound called " + name);
        return sound.get();
    }

    /**
     * How far the loudest of the Chaos Primogenitor Pathway are sent, in blocks; 0: 16 for every point of volume, like any other sound. How
     * they fade on the way is attenuation_distance in sounds.json (FAR in tools/model_gen/chaos_primogenitor_sounds/*.py), which must not be more.
     */
    private static float chaosPrimogenitorCarries(String name) {
        return switch (name) {
            case "shriek", "oak_crown" -> 96;
            case "pillar_falls", "universe_born" -> 128;
            case "original_sin", "pillar_ends", "universe", "universe_hurt", "universe_dies" -> 80;
            case "unfolds", "folds", "supreme_lifts", "oak_rustles", "shell_closes", "shell_cracks", "sleeper_turns" -> 72;
            case "lands_wake", "lands_end", "evil_word", "harvest", "supreme_step", "breathes_in", "carriage_comes", "hatches", "raven",
                    "wing_beat", "form_hums", "supreme_strains", "oak_creaks", "sleeper_breathes", "sleeper_heart", "pillar_stands",
                    "proliferates", "attacks_live" -> 48;
            default -> name.matches("(form_(ends_)?[0-4]|first_cry_.+)") ? 72 : name.matches("(summoned|paramita|giant)_.+") ? 40 : 0;
        };
    }

    /**
     * The Chaos Primogenitor Pathway's (tools/model_gen/chaos_primogenitor_sounds/sounds.py). PrimogenitorFx.play(sl, at, "born", 1f, 1f) plays
     * them by name; PrimogenitorSoundGameTests finds a name that is missing here. teem, carriage, pomelo_rain and universe run on without a
     * seam when played every 20 ticks, paramita_LAND every 80.
     */
    public static final java.util.Map<String, RegistryObject<SoundEvent>> CHAOS_PRIMOGENITOR = group("chaos_primogenitor", ModSounds::chaosPrimogenitorCarries,
            // Life, key 1
            "life_drawn", "blood_pays", "intimidate", "cowed", "merciless_0", "merciless_1", "shield_held",
            "shield_takes", "shield_thrown", "shield_lands", "shakedown", "exit_0", "exit_1",
            // key 2
            "prune_0", "prune_1", "mow", "reaped", "bed", "bed_picked", "bed_ends", "concoct", "bottle_drunk",
            "bottle_breaks", "breath_stops", "hedge", "hedge_pricks", "hedge_ends",
            // key 3
            "circle_drawn", "circle_lights", "circle_keeps", "circle_ends", "lands_wake", "captive_gives",
            "lands_end", "soul_gone", "soul_comes", "blood_rises", "blood_strikes", "corpse_rises", "blood_falls",
            "armour", "armour_bursts", "life_burning", "burns_itself", "evil_word", "word_racing_heart",
            "word_headache", "word_blurred_eyes", "word_nosebleed", "word_spinning_head", "black_flame",
            "black_flame_leaps", "statue", "reborn_0", "reborn_1", "command",
            // key 4
            "seed_flies", "seed_dies", "seed_leaps", "born", "grown_up", "child_falls", "second_heart",
            "heart_takes", "tree_hears", "nest", "nest_ready", "harvest", "torn_out_0", "torn_out_1", "bestow",
            "bestow_burns", "blooms", "surgery", "surgery_done_0", "surgery_done_1", "stands_on", "merge_in",
            "merge_out", "teem", "supreme_step",
            // key 5
            "breathes_in", "shriek", "shriek_hits", "shriek_cracks", "curse_laid", "wings_open", "wings_beat",
            "wings_fold", "feathers", "feather_hits", "summoned_devil", "summoned_evil_spirit", "summoned_wraith",
            "summoned_star_spawn", "summoned_demons", "summon_strikes_devil", "summon_strikes_evil_spirit",
            "summon_strikes_wraith", "summon_strikes_star_spawn", "summon_strikes_demons", "possessed",
            "star_lifts", "summon_leaves_devil", "summon_leaves_evil_spirit", "summon_leaves_wraith",
            "summon_leaves_star_spawn", "summon_leaves_demons", "egg_laid", "egg_struck", "egg_breaks", "egg_stirs",
            "hatches",
            // key 6: Madame
            "unfolds_hand", "unfolds", "folds", "pulled_in", "paramita_wilderness", "paramita_orchard",
            "paramita_underworld", "paramita_black_lake", "paramita_eyrie", "raven", "dead_rise", "death_knight",
            "orchard_egg", "underworld_takes", "dragged", "eyrie_feather", "carriage_comes", "carriage",
            "carriage_runs_over", "carriage_leaves", "pomelo", "pomelo_rain", "dew", "graves_open", "friend_rises",
            // key 6: Divine Mother (NATURE: what each of the nine gods sounds like), two passives
            "conceives", "eats", "goes_out", "little_god_sun", "little_god_storm", "little_god_winter",
            "little_god_night", "little_god_grave", "little_god_war", "little_god_stars", "little_god_fate",
            "little_god_mind", "nature_sun", "nature_storm", "nature_winter", "nature_night", "nature_grave",
            "nature_war", "nature_stars", "nature_fate", "nature_mind", "first_cry_sun", "first_cry_storm",
            "first_cry_winter", "first_cry_night", "first_cry_grave", "first_cry_war", "first_cry_stars",
            "first_cry_fate", "first_cry_mind", "cry_takes_sun", "cry_takes_storm", "cry_takes_winter",
            "cry_takes_night", "cry_takes_grave", "cry_takes_war", "cry_takes_stars", "cry_takes_fate",
            "cry_takes_mind", "shed", "carried_on",
            // the Mythical Forms
            "form_4", "form_3", "form_2", "form_1", "form_0", "form_ends_4", "form_ends_3", "form_ends_2",
            "form_ends_1", "form_ends_0", "wing_beat", "form_rustles", "form_hums", "seed_falls", "seed_lands",
            "supreme_lifts", "supreme_strains", "oak_crown", "oak_creaks", "oak_rustles", "shell_closes",
            "shell_cracks", "sleeper_breathes", "sleeper_heart", "sleeper_turns",
            // key 7: Reality
            "pillar_falls", "pillar_stands", "only_real", "pillar_ends", "spirit_wakes", "giant_stone",
            "giant_earth", "giant_metal", "giant_ice", "giant_wood", "giant_strikes_stone", "giant_strikes_earth",
            "giant_strikes_metal", "giant_strikes_ice", "giant_strikes_wood", "giant_falls_stone",
            "giant_falls_earth", "giant_falls_metal", "giant_falls_ice", "giant_falls_wood", "arms_itself",
            "armour_closes", "weapon_learns", "weapon_strikes", "world_strikes_back_weight",
            "world_strikes_back_ground", "world_strikes_back_distance", "world_strikes_back_air",
            "world_strikes_back_edges", "world_strikes_back_stone",
            // key 7: Life
            "proliferates", "twin", "overgrows", "revokes", "revoked_partly", "truly_rises", "another_self",
            "self_sleeps",
            // key 7: Original Sin
            "attacks_live", "attack_born", "attack_creature_fire", "attack_creature_lightning",
            "attack_creature_frost", "attack_creature_dark", "attack_creature_light", "attack_creature_force",
            "sword_bites", "original_sin", "sins", "sin_takes_body", "sin_takes_mind", "sin_takes_spirit",
            "sin_takes_all", "unborn", "younger", "unborn_egg", "unborn_breaks", "universe", "universe_eats",
            "universe_hurt", "universe_dies", "universe_born", "newborn");

    /** One of the Chaos Primogenitor Pathway's sounds (see CHAOS_PRIMOGENITOR). A name that is not there is a mistake in the code: it throws. */
    public static SoundEvent chaosPrimogenitor(String name) {
        RegistryObject<SoundEvent> sound = CHAOS_PRIMOGENITOR.get(name);
        if (sound == null) throw new IllegalArgumentException("No Chaos Primogenitor sound called " + name);
        return sound.get();
    }

    /** Several sounds of one Pathway at once: prefix.name for every name, in a map by name. */
    private static java.util.Map<String, RegistryObject<SoundEvent>> group(String prefix, String... names) {
        java.util.Map<String, RegistryObject<SoundEvent>> map = new java.util.LinkedHashMap<>();
        for (String name : names) map.put(name, sound(prefix + "." + name));
        return java.util.Collections.unmodifiableMap(map);
    }

    /** The same, but 'carries' says of each how many blocks far it is sent however loud it is played (0: as far as its volume says). */
    private static java.util.Map<String, RegistryObject<SoundEvent>> group(String prefix, java.util.function.Function<String, Float> carries, String... names) {
        java.util.Map<String, RegistryObject<SoundEvent>> map = new java.util.LinkedHashMap<>();
        for (String name : names) {
            float far = carries.apply(name);
            Identifier id = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, prefix + "." + name);
            map.put(name, far <= 0 ? sound(prefix + "." + name) : SOUNDS.register(prefix + "." + name, () -> SoundEvent.createFixedRangeEvent(id, far)));
        }
        return java.util.Collections.unmodifiableMap(map);
    }

    /** The Patriarch Pathway's (tools/model_gen/patriarch_sounds/sounds.py): patriarch("coin"). */
    public static final java.util.Map<String, RegistryObject<SoundEvent>> PATRIARCH = group("patriarch",
            "coin", "cork", "applause", "creak_voice", "heartbeat", "bow_draw", "bowstring", "murmur");

    /** One of the Patriarch Pathway's sounds (see PATRIARCH). A name that is not there is a mistake in the code: it throws. */
    public static SoundEvent patriarch(String name) {
        RegistryObject<SoundEvent> sound = PATRIARCH.get(name);
        if (sound == null) throw new IllegalArgumentException("No Patriarch sound called " + name);
        return sound.get();
    }

    /** The Black Emperor Pathway's (tools/model_gen/black_emperor_sounds/sounds.py): blackEmperorPathway("page"). His voice carries through a whole world. */
    public static final java.util.Map<String, RegistryObject<SoundEvent>> BLACK_EMPEROR_PATHWAY = group("black_emperor_pathway",
            "page", "throat", "coin", "door", "out_of_tune", "kneel", "stone", "voice");

    /** One of the Black Emperor Pathway's sounds (see BLACK_EMPEROR_PATHWAY). A name that is not there is a mistake in the code: it throws. */
    public static SoundEvent blackEmperorPathway(String name) {
        RegistryObject<SoundEvent> sound = BLACK_EMPEROR_PATHWAY.get(name);
        if (sound == null) throw new IllegalArgumentException("No Black Emperor sound called " + name);
        return sound.get();
    }

    /**
     * The Door Pathway's (tools/model_gen/door_pathway/sounds.py): planeswalker("slam"). The first seven are the voices of the authorities. The great ones are
     * sent as far as their entry in sounds.json lets them be heard.
     */
    public static final java.util.Map<String, RegistryObject<SoundEvent>> DOOR_PATHWAY = group("door_pathway", ModSounds::planeswalkerCarries,
            "door", "position", "replication", "space", "concealment", "conceptualization", "seals", "door_opens", "door_shuts", "door_breaks",
            "step_through", "keyhole", "keyhole_hit", "all_open", "locks_shut", "peephole", "wooden_door", "ban", "great_key", "slam_hinge", "slam",
            "slam_stays", "thousand_hinges", "one_lock", "flash", "loud_noise", "curtain", "fog", "gas", "lungs_empty", "strings", "escape",
            "freezing", "frozen_solid", "shatter", "slips", "ground_gives", "wind", "shock", "snap", "ignites", "bill", "encore", "curtain_call",
            "vanishes", "firedamp", "fire_breath", "grapeshot", "ball", "ball_answers", "ball_silent", "interference", "found_out", "veil",
            "star_key", "star_key_strikes", "exchange", "same_place", "lost", "where_was", "where_will_be", "arrival_ticks", "mind", "premonition",
            "book_opens", "pen", "recorded", "record_fails", "page_burns", "state", "person", "scene", "twin", "crown", "blink", "travelers_door",
            "coordinate", "hand", "hand_throws", "exile", "exile_back", "rift_strains", "rift", "wander", "wander_back", "crowd_gate", "planets",
            "planet_falls", "planet_strikes", "collapse", "another_world", "world_ends", "rule", "everywhere", "conceal", "revealed", "secret",
            "name_struck", "transfigure", "layer_breaks", "worms", "worms_gather", "charm", "toy", "toy_winds", "snow_globe", "symbol", "concept",
            "cage", "cage_creeps", "seal_drop", "small_door", "labyrinth", "labyrinth_loops", "sky", "sky_cracks", "sky_tears", "seal_away",
            "law_gone", "law_back", "sphere", "sphere_flies", "sphere_bursts", "form_4", "form_3", "form_2", "form_1", "form_0", "form_ends",
            "ascension", "prayer", "permission", "refused");

    /** How many blocks far (0: as far as it is loud). The third column of SOUNDS in the script. */
    private static float planeswalkerCarries(String name) {
        return switch (name) {
            case "ban", "great_key", "slam_hinge", "shatter", "ground_gives", "curtain_call", "fire_breath", "grapeshot", "same_place", "crown", "worms_gather", "cage", "seal_away", "sphere", "sphere_flies", "form_4", "form_ends", "permission" -> 32f;
            case "all_open", "loud_noise", "exile" -> 40f;
            case "firedamp", "scene", "rift", "planets", "collapse", "rule", "everywhere", "labyrinth", "sky", "law_back", "form_3" -> 48f;
            case "slam", "crowd_gate", "planet_falls", "world_ends", "sky_tears", "law_gone", "form_2" -> 64f;
            case "form_1" -> 80f;
            case "thousand_hinges", "one_lock", "planet_strikes", "another_world", "sphere_bursts" -> 96f;
            case "form_0" -> 128f;
            default -> 0;
        };
    }

    /** One of the Door Pathway's sounds (see DOOR_PATHWAY). A name that is not there is a mistake in the code: it throws. */
    public static SoundEvent planeswalker(String name) {
        RegistryObject<SoundEvent> sound = DOOR_PATHWAY.get(name);
        if (sound == null) throw new IllegalArgumentException("No Door sound called " + name);
        return sound.get();
    }

    /**
     * The new Darkness Pathway's (tools/model_gen/darkness_pathway/sounds.py): darknessPathway("knell"). The first five are the voices of the authorities. The great
     * ones are sent as far as their entry in sounds.json lets them be heard.
     */
    public static final java.util.Map<String, RegistryObject<SoundEvent>> DARKNESS_PATHWAY = group("darkness_pathway", ModSounds::darknessCarries,
            "a_darkness", "a_spirit", "a_concealment", "a_misfortune", "a_horror", "tide_rises", "goes_under", "melts", "wakes", "calm", "horror",
            "crescent", "crescent_hit", "crescent_back", "wound_opens", "lights_out", "light_returns", "ask_the_night", "hair_grows", "hair_holds",
            "jaws_open", "jaws_shut", "jaws_eat", "wolf_howl", "domain_opens", "domain_turns", "domain_ends", "sword_drawn", "sword_wave",
            "sword_ring", "despair", "nightfall", "night_ends", "eternal_rest", "reap_windup", "reap", "destination", "destination_ends", "word",
            "word_hit", "cry_for_all", "verse", "last_line", "single_line", "breaks_off", "resists", "true_shape", "goes_limp", "soul_cracks",
            "quarrel", "elegy", "dead_rise", "evensong", "dusk_shield", "grows_old", "undertow", "undertow_shuts", "limbs_grow", "limb_strikes",
            "limb_tears", "falls_asleep", "dream_begins", "dream_shaped", "chased", "falling", "confesses", "home", "old_friend", "sleepwalks",
            "own_death", "no_morning", "soul_leaves", "soul_returns", "nightmare_world", "world_unfolds", "only_a_dream", "requiem",
            "point_goes_out", "knell", "knell_answers", "spirit_sealed", "tooth_taps", "tooth_breaks", "spirit_fades", "hunt", "rider",
            "severed_hands", "mud_spirit", "feather_spirit", "shapeshifting_spirit", "terror_banshee", "shadow", "wraith", "lamplighter",
            "lamps_thrown", "evil_spirit", "intangible_spirit", "blood", "blood_beam", "blood_bolt", "blood_roots", "commander", "spirit_out",
            "mist", "mist_strikes", "ties_cut", "pencil_line", "crossed_out", "erased", "erased_back", "part_erased", "ground_gone", "unwritten",
            "reveal", "characteristic", "scene", "world_opens", "world_ends", "well", "symbols", "heaven", "curse", "hand_closes", "star_falls",
            "goes_wrong", "ill_ground", "charge_rumble", "charge", "ridden_down", "becomes_misfortune", "steps_out", "nation", "flood", "quake",
            "drought", "winter", "storm", "bolt", "catastrophe", "maw", "black_flood", "moon_falls", "moon_strikes", "aura", "look", "fear_comes",
            "fear_strikes", "seen_through", "unseen_step", "unseen_touch", "carried_off", "heart_stops", "sky_opens", "gaze", "sky_shuts", "change",
            "form_4", "form_3", "form_2", "form_1", "form_0", "form_ends", "paws", "heavy_step", "ascension", "returns", "danger", "prayer",
            "permission", "refused");

    /** How many blocks far (0: as far as it is loud). The third column of SOUNDS in the script. */
    private static float darknessCarries(String name) {
        return switch (name) {
            case "goes_under", "lights_out", "hair_grows", "single_line", "requiem", "lamps_thrown", "spirit_out", "crossed_out", "unwritten", "star_falls", "steps_out", "look", "fear_comes", "fear_strikes", "carried_off" -> 24f;
            case "jaws_shut", "domain_ends", "eternal_rest", "destination_ends", "word", "verse", "last_line", "undertow", "point_goes_out", "tooth_breaks", "terror_banshee", "blood_beam", "blood_bolt", "reveal", "world_opens", "ill_ground", "becomes_misfortune", "drought", "winter", "gaze", "change", "form_4", "form_ends", "heavy_step", "permission" -> 32f;
            case "undertow_shuts", "only_a_dream", "knell", "symbols", "charge_rumble", "form_3" -> 48f;
            case "domain_opens", "sword_drawn", "sword_wave", "reap_windup", "elegy", "evensong", "hunt", "commander", "charge", "flood", "quake", "maw", "form_2" -> 64f;
            case "wolf_howl", "sword_ring", "destination", "cry_for_all", "storm", "bolt", "form_1" -> 96f;
            case "reap", "black_flood", "form_0" -> 128f;
            default -> 0;
        };
    }

    /** One of the new Darkness Pathway's sounds (see DARKNESS_PATHWAY). A name that is not there is a mistake in the code: it throws. */
    public static SoundEvent darknessPathway(String name) {
        RegistryObject<SoundEvent> sound = DARKNESS_PATHWAY.get(name);
        if (sound == null) throw new IllegalArgumentException("No Darkness sound called " + name);
        return sound.get();
    }

    /**
     * Every sound whose entry in sounds.json begins with 'prefix' and a dot, in a map by name, each sent as far as its attenuation_distance there says. A generator
     * that uses tools/model_gen/sound_kit.py writes those entries, so a sound that is added to it is known here without touching Java:
     * <pre>
     * public static final Map&lt;String, RegistryObject&lt;SoundEvent&gt;&gt; MY_PATHWAY = allOf("my_pathway");
     * </pre>
     */
    private static java.util.Map<String, RegistryObject<SoundEvent>> allOf(String prefix) {
        java.util.Map<String, Float> far = new java.util.LinkedHashMap<>();
        try (java.io.InputStream in = ModSounds.class.getResourceAsStream("/assets/" + CircleOfInevitability.MOD_ID + "/sounds.json")) {
            if (in == null) throw new java.io.IOException("not found");
            com.google.gson.JsonObject all = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            for (String key : all.keySet()) {
                if (!key.startsWith(prefix + ".")) continue;
                com.google.gson.JsonObject file = all.getAsJsonObject(key).getAsJsonArray("sounds").get(0).getAsJsonObject();
                far.put(key.substring(prefix.length() + 1), file.has("attenuation_distance") ? file.get("attenuation_distance").getAsFloat() : 0f);
            }
        } catch (java.io.IOException | RuntimeException e) {
            CircleOfInevitability.LOGGER.error("Could not read the sounds of {}: {}", prefix, e.toString());
        }
        return group(prefix, far::get, far.keySet().toArray(String[]::new));
    }

    /** The new Fool Pathway's (tools/model_gen/fool_pathway/sounds.py): foolPathway("reveal"). The first nine are the voices of the authorities. */
    public static final java.util.Map<String, RegistryObject<SoundEvent>> FOOL_PATHWAY = allOf("fool_pathway");

    /** Everything of the Spirit Forge ("spirit_forge." in sounds.json): SPIRIT_FORGE.get("swing_sword"). Swings, blows and moves: tools/model_gen/spirit_forge_moves/sounds.py. */
    public static final java.util.Map<String, RegistryObject<SoundEvent>> SPIRIT_FORGE = allOf("spirit_forge");

    /** One of the new Fool Pathway's sounds (see FOOL_PATHWAY). A name that is not there is a mistake in the code: it throws. */
    public static SoundEvent foolPathway(String name) {
        RegistryObject<SoundEvent> sound = FOOL_PATHWAY.get(name);
        if (sound == null) throw new IllegalArgumentException("No Fool sound called " + name);
        return sound.get();
    }

    // ---------- Justiciar (tools/model_gen/hand_of_order/sounds.py, docs/pathways/JUSTICIAR.md)
    /** A word: Halt. */
    public static final RegistryObject<SoundEvent> ORDER_HALT = sound("hand_of_order.halt");
    /** A wave of Authority. */
    public static final RegistryObject<SoundEvent> ORDER_PRESENCE = sound("hand_of_order.presence");
    /** Ground is claimed. */
    public static final RegistryObject<SoundEvent> ORDER_JURISDICTION = sound("hand_of_order.jurisdiction");
    /** Someone enters the Jurisdiction. */
    public static final RegistryObject<SoundEvent> ORDER_JURISDICTION_ENTER = sound("hand_of_order.jurisdiction_enter");
    /** Someone is memorized. */
    public static final RegistryObject<SoundEvent> ORDER_RECOGNITION = sound("hand_of_order.recognition");
    /** Something hunts from out of sight. */
    public static final RegistryObject<SoundEvent> ORDER_INTUITION = sound("hand_of_order.intuition");
    /** An Illusory Torture Device ignites. */
    public static final RegistryObject<SoundEvent> ORDER_LASHING = sound("hand_of_order.lashing");
    /** Psychic lightning lashes. */
    public static final RegistryObject<SoundEvent> ORDER_LASH_HIT = sound("hand_of_order.lash_hit");
    /** Lightning leaps from the eyes. */
    public static final RegistryObject<SoundEvent> ORDER_PIERCING = sound("hand_of_order.piercing");
    /** A Whip of Pain cracks. */
    public static final RegistryObject<SoundEvent> ORDER_WHIP = sound("hand_of_order.whip");
    /** A Verdict is spoken. */
    public static final RegistryObject<SoundEvent> ORDER_VERDICT = sound("hand_of_order.verdict");
    /** Transparent walls close. */
    public static final RegistryObject<SoundEvent> ORDER_IMPRISON = sound("hand_of_order.imprison");
    /** The walls open. */
    public static final RegistryObject<SoundEvent> ORDER_RELEASE = sound("hand_of_order.release");
    /** Someone is exiled. */
    public static final RegistryObject<SoundEvent> ORDER_EXILE = sound("hand_of_order.exile");
    /** The void swallows someone. */
    public static final RegistryObject<SoundEvent> ORDER_EXILE_VOID = sound("hand_of_order.exile_void");
    /** Death is declared. */
    public static final RegistryObject<SoundEvent> ORDER_DEATH = sound("hand_of_order.death");
    /** Secrecy is imposed. */
    public static final RegistryObject<SoundEvent> ORDER_SECRECY = sound("hand_of_order.secrecy");
    /** A power is taken away. */
    public static final RegistryObject<SoundEvent> ORDER_DEPRIVATION = sound("hand_of_order.deprivation");
    /** A fist is raised. */
    public static final RegistryObject<SoundEvent> ORDER_EXECUTION_RAISE = sound("hand_of_order.execution_raise");
    /** An Execution. */
    public static final RegistryObject<SoundEvent> ORDER_EXECUTION = sound("hand_of_order.execution");
    /** Something is prohibited. */
    public static final RegistryObject<SoundEvent> ORDER_PROHIBITION = sound("hand_of_order.prohibition");
    /** It is not allowed. */
    public static final RegistryObject<SoundEvent> ORDER_REFUSED = sound("hand_of_order.refused");
    /** A Rule is broken. */
    public static final RegistryObject<SoundEvent> ORDER_VIOLATION = sound("hand_of_order.violation");
    /** A Convict is named. */
    public static final RegistryObject<SoundEvent> ORDER_PUNISHMENT = sound("hand_of_order.punishment");
    /** Reality is enhanced. */
    public static final RegistryObject<SoundEvent> ORDER_REALITY = sound("hand_of_order.reality");
    /** A Contract is signed. */
    public static final RegistryObject<SoundEvent> ORDER_CONTRACT = sound("hand_of_order.contract");
    /** A Contract tears. */
    public static final RegistryObject<SoundEvent> ORDER_CONTRACT_TEAR = sound("hand_of_order.contract_tear");
    /** The Brass Pillar rises. */
    public static final RegistryObject<SoundEvent> ORDER_PILLAR = sound("hand_of_order.pillar");
    /** The Sword of Judgment falls. */
    public static final RegistryObject<SoundEvent> ORDER_SWORD_OF_JUDGMENT = sound("hand_of_order.sword_of_judgment");
    /** The scales settle. */
    public static final RegistryObject<SoundEvent> ORDER_BALANCE = sound("hand_of_order.balance");
    /** The battlefield is divided. */
    public static final RegistryObject<SoundEvent> ORDER_DIVIDE = sound("hand_of_order.divide");
    /** The dead shall not return. */
    public static final RegistryObject<SoundEvent> ORDER_NO_RETURN = sound("hand_of_order.no_return");
    /** Order acts through someone. */
    public static final RegistryObject<SoundEvent> ORDER_PROXY = sound("hand_of_order.proxy");
    /** The proxy is spent. */
    public static final RegistryObject<SoundEvent> ORDER_PROXY_END = sound("hand_of_order.proxy_end");
    /** Order is restored. */
    public static final RegistryObject<SoundEvent> ORDER_QUELL = sound("hand_of_order.quell");
    /** An ability is sensed. */
    public static final RegistryObject<SoundEvent> ORDER_SENSE_ORDER = sound("hand_of_order.sense_order");
    /** The Court of Judgment convenes. */
    public static final RegistryObject<SoundEvent> ORDER_COURT = sound("hand_of_order.court");
    /** A clause is written. */
    public static final RegistryObject<SoundEvent> ORDER_CLAUSE = sound("hand_of_order.clause");
    /** A sentence is passed. */
    public static final RegistryObject<SoundEvent> ORDER_SENTENCE = sound("hand_of_order.sentence");
    /** The Court adjourns. */
    public static final RegistryObject<SoundEvent> ORDER_ADJOURN = sound("hand_of_order.adjourn");
    /** Order sweeps the air. */
    public static final RegistryObject<SoundEvent> ORDER_ORDER_SWING = sound("hand_of_order.order_swing");
    /** A gavel slams down. */
    public static final RegistryObject<SoundEvent> ORDER_GAVEL_SLAM = sound("hand_of_order.gavel_slam");

    // ---------- Door (tools/model_gen/key_of_stars/sounds.py, played by PlaneswalkerFx) ----------

    /** An illusory Door opens. */
    public static final RegistryObject<SoundEvent> STARS_DOOR_OPEN = sound("key_of_stars.door_open");
    /** Someone steps through a Door. */
    public static final RegistryObject<SoundEvent> STARS_DOOR_STEP = sound("key_of_stars.door_step");
    /** A lock springs open. */
    public static final RegistryObject<SoundEvent> STARS_SLIP_FREE = sound("key_of_stars.slip_free");
    /** A blinding flash. */
    public static final RegistryObject<SoundEvent> STARS_FLASH = sound("key_of_stars.flash");
    /** A dark curtain falls. */
    public static final RegistryObject<SoundEvent> STARS_BLACK_SCREEN = sound("key_of_stars.black_screen");
    /** A deafening bang. */
    public static final RegistryObject<SoundEvent> STARS_LOUD_NOISE = sound("key_of_stars.loud_noise");
    /** A ray of frost. */
    public static final RegistryObject<SoundEvent> STARS_FROST_RAY = sound("key_of_stars.frost_ray");
    /** A sudden gale. */
    public static final RegistryObject<SoundEvent> STARS_GALE = sound("key_of_stars.gale");
    /** The ground turns slick. */
    public static final RegistryObject<SoundEvent> STARS_TUMBLE = sound("key_of_stars.tumble");
    /** A trickster slips away. */
    public static final RegistryObject<SoundEvent> STARS_ESCAPE_TRICK = sound("key_of_stars.escape_trick");
    /** A crystal ball glows. */
    public static final RegistryObject<SoundEvent> STARS_DIVINATION = sound("key_of_stars.divination");
    /** A star marks someone. */
    public static final RegistryObject<SoundEvent> STARS_STARLIT = sound("key_of_stars.starlit");
    /** Someone becomes unreadable. */
    public static final RegistryObject<SoundEvent> STARS_INTERFERENCE = sound("key_of_stars.interference");
    /** A search is turned back. */
    public static final RegistryObject<SoundEvent> STARS_INTERFERENCE_REFLECT = sound("key_of_stars.interference_reflect");
    /** The Scribe watches. */
    public static final RegistryObject<SoundEvent> STARS_RECORD = sound("key_of_stars.record");
    /** A power is recorded. */
    public static final RegistryObject<SoundEvent> STARS_RECORDED = sound("key_of_stars.recorded");
    /** A recorded power is replayed. */
    public static final RegistryObject<SoundEvent> STARS_REPLAY = sound("key_of_stars.replay");
    /** A power is copied. */
    public static final RegistryObject<SoundEvent> STARS_REPLICATION = sound("key_of_stars.replication");
    /** A Door to the Spirit World opens. */
    public static final RegistryObject<SoundEvent> STARS_TRAVELERS_DOOR = sound("key_of_stars.travelers_door");
    /** A traveler steps out. */
    public static final RegistryObject<SoundEvent> STARS_TRAVELERS_ARRIVE = sound("key_of_stars.travelers_arrive");
    /** Someone blinks away. */
    public static final RegistryObject<SoundEvent> STARS_BLINK = sound("key_of_stars.blink");
    /** An unseen hand grabs. */
    public static final RegistryObject<SoundEvent> STARS_INVISIBLE_HAND = sound("key_of_stars.invisible_hand");
    /** A Star Anchor is planted. */
    public static final RegistryObject<SoundEvent> STARS_STAR_ANCHOR = sound("key_of_stars.star_anchor");
    /** A Star Anchor is lifted. */
    public static final RegistryObject<SoundEvent> STARS_ANCHOR_LIFT = sound("key_of_stars.anchor_lift");
    /** Someone enters the Astral World. */
    public static final RegistryObject<SoundEvent> STARS_WANDERING = sound("key_of_stars.wandering");
    /** Someone steps out of the Astral World. */
    public static final RegistryObject<SoundEvent> STARS_WANDERING_END = sound("key_of_stars.wandering_end");
    /** Space is split off. */
    public static final RegistryObject<SoundEvent> STARS_SPACE_CONCEALMENT = sound("key_of_stars.space_concealment");
    /** The Door in space shuts. */
    public static final RegistryObject<SoundEvent> STARS_CONCEALMENT_SHUT = sound("key_of_stars.concealment_shut");
    /** Layers of Doors unfold. */
    public static final RegistryObject<SoundEvent> STARS_TRANSFIGURATION = sound("key_of_stars.transfiguration");
    /** A layer of Doors tears. */
    public static final RegistryObject<SoundEvent> STARS_LAYER_TEAR = sound("key_of_stars.layer_tear");
    /** Doors swallow someone. */
    public static final RegistryObject<SoundEvent> STARS_EXILE = sound("key_of_stars.exile");
    /** Someone is thrown back out. */
    public static final RegistryObject<SoundEvent> STARS_EXILE_RETURN = sound("key_of_stars.exile_return");
    /** A pocket of space opens. */
    public static final RegistryObject<SoundEvent> STARS_POCKET_SPACE = sound("key_of_stars.pocket_space");
    /** Space strains. */
    public static final RegistryObject<SoundEvent> STARS_TEARING_WARN = sound("key_of_stars.tearing_warn");
    /** Space tears. */
    public static final RegistryObject<SoundEvent> STARS_SPACE_TEARING = sound("key_of_stars.space_tearing");
    /** A Toy Box opens. */
    public static final RegistryObject<SoundEvent> STARS_TOY_BOX = sound("key_of_stars.toy_box");
    /** Clockwork winds. */
    public static final RegistryObject<SoundEvent> STARS_TOY_WIND = sound("key_of_stars.toy_wind");
    /** Planets of starlight gather. */
    public static final RegistryObject<SoundEvent> STARS_FRAGMENTATION = sound("key_of_stars.fragmentation");
    /** The planets collapse. */
    public static final RegistryObject<SoundEvent> STARS_FRAGMENTATION_COLLAPSE = sound("key_of_stars.fragmentation_collapse");
    /** A Starlight Seal closes. */
    public static final RegistryObject<SoundEvent> STARS_STARLIGHT_SEAL = sound("key_of_stars.starlight_seal");
    /** A labyrinth of stars rises. */
    public static final RegistryObject<SoundEvent> STARS_LABYRINTH = sound("key_of_stars.labyrinth");
    /** Someone is turned back into the maze. */
    public static final RegistryObject<SoundEvent> STARS_LABYRINTH_LOOP = sound("key_of_stars.labyrinth_loop");
    /** The Alternate World unfolds. */
    public static final RegistryObject<SoundEvent> STARS_ALTERNATE_WORLD = sound("key_of_stars.alternate_world");
    /** Someone is everywhere at once. */
    public static final RegistryObject<SoundEvent> STARS_OMNIPRESENCE = sound("key_of_stars.omnipresence");
    /** Every Door closes. */
    public static final RegistryObject<SoundEvent> STARS_CLOSE_THE_DOOR = sound("key_of_stars.close_the_door");
    /** Something is aimed this way. */
    public static final RegistryObject<SoundEvent> STARS_INTUITION = sound("key_of_stars.intuition");
    /** A power could be recorded. */
    public static final RegistryObject<SoundEvent> STARS_QUICK_STUDY = sound("key_of_stars.quick_study");
    /** A Key of Stars turns. */
    public static final RegistryObject<SoundEvent> STARS_KEY_TURN = sound("key_of_stars.key_turn");

    /** White Tower resource cues; gameplay can select a cue by its asset-manifest key. */
    public static final java.util.Map<String, RegistryObject<SoundEvent>> OMNISCIENT_EYE = java.util.Map.ofEntries(
            java.util.Map.entry("reading", sound("omniscient_eye.reading")),
            java.util.Map.entry("ritual_circle", sound("omniscient_eye.ritual_circle")),
            java.util.Map.entry("deduction", sound("omniscient_eye.deduction")),
            java.util.Map.entry("keen_eye", sound("omniscient_eye.keen_eye")),
            java.util.Map.entry("reconstruction", sound("omniscient_eye.reconstruction")),
            java.util.Map.entry("deductive_strike", sound("omniscient_eye.deductive_strike")),
            java.util.Map.entry("analyze", sound("omniscient_eye.analyze")),
            java.util.Map.entry("imitate", sound("omniscient_eye.imitate")),
            java.util.Map.entry("mirror_curse", sound("omniscient_eye.mirror_curse")),
            java.util.Map.entry("vile_thoughts", sound("omniscient_eye.vile_thoughts")),
            java.util.Map.entry("improvise", sound("omniscient_eye.improvise")),
            java.util.Map.entry("living_tome", sound("omniscient_eye.living_tome")),
            java.util.Map.entry("golden_armor_art", sound("omniscient_eye.golden_armor_art")),
            java.util.Map.entry("prophecy", sound("omniscient_eye.prophecy")),
            java.util.Map.entry("bookshelf_form", sound("omniscient_eye.bookshelf_form")),
            java.util.Map.entry("cognize", sound("omniscient_eye.cognize")),
            java.util.Map.entry("leverage", sound("omniscient_eye.leverage")),
            java.util.Map.entry("decipher", sound("omniscient_eye.decipher")),
            java.util.Map.entry("evade_disaster", sound("omniscient_eye.evade_disaster")),
            java.util.Map.entry("wise_counsel", sound("omniscient_eye.wise_counsel")),
            java.util.Map.entry("omniscience", sound("omniscient_eye.omniscience")),
            java.util.Map.entry("exploit", sound("omniscient_eye.exploit")),
            java.util.Map.entry("redefine", sound("omniscient_eye.redefine")),
            java.util.Map.entry("calamity_of_knowledge", sound("omniscient_eye.calamity_of_knowledge")),
            java.util.Map.entry("open_source", sound("omniscient_eye.open_source")),
            java.util.Map.entry("tower_of_omniscience", sound("omniscient_eye.tower_of_omniscience")),
            java.util.Map.entry("page_turn", sound("omniscient_eye.page_turn")),
            java.util.Map.entry("codex_learn", sound("omniscient_eye.codex_learn")),
            java.util.Map.entry("tome_break", sound("omniscient_eye.tome_break")),
            java.util.Map.entry("madness_break", sound("omniscient_eye.madness_break")),
            java.util.Map.entry("tower_end", sound("omniscient_eye.tower_end")));

    /** Generated Left Hand Of Decay cues; incubation has no audible cast. */
    public static final java.util.Map<String, RegistryObject<SoundEvent>> GOD_OF_DECAY = java.util.Map.ofEntries(
            java.util.Map.entry("ulcerous_burst", sound("god_of_decay.ulcerous_burst")),
            java.util.Map.entry("carriers_touch", sound("god_of_decay.carriers_touch")),
            java.util.Map.entry("red_tape", sound("god_of_decay.red_tape")),
            java.util.Map.entry("official_capacity", sound("god_of_decay.official_capacity")),
            java.util.Map.entry("corruption", sound("god_of_decay.corruption")),
            java.util.Map.entry("hollow_out", sound("god_of_decay.hollow_out")),
            java.util.Map.entry("laziness", sound("god_of_decay.laziness")),
            java.util.Map.entry("obesity", sound("god_of_decay.obesity")),
            java.util.Map.entry("degeneration", sound("god_of_decay.degeneration")),
            java.util.Map.entry("rot", sound("god_of_decay.rot")),
            java.util.Map.entry("division", sound("god_of_decay.division")),
            java.util.Map.entry("pathogen_form", sound("god_of_decay.pathogen_form")),
            java.util.Map.entry("certain_death", sound("god_of_decay.certain_death")),
            java.util.Map.entry("sure_hit", sound("god_of_decay.sure_hit")),
            java.util.Map.entry("decay", sound("god_of_decay.decay")),
            java.util.Map.entry("swollen_form", sound("god_of_decay.swollen_form")),
            java.util.Map.entry("left_hand_of_decay", sound("god_of_decay.left_hand_of_decay")),
            java.util.Map.entry("withering_palm", sound("god_of_decay.withering_palm")),
            java.util.Map.entry("gravel_shot", sound("god_of_decay.gravel_shot")),
            java.util.Map.entry("slow_time", sound("god_of_decay.slow_time")),
            java.util.Map.entry("segmented_time", sound("god_of_decay.segmented_time")),
            java.util.Map.entry("senescence", sound("god_of_decay.senescence")),
            java.util.Map.entry("entropy", sound("god_of_decay.entropy")),
            java.util.Map.entry("virus_incarnation", sound("god_of_decay.virus_incarnation")),
            java.util.Map.entry("ragnarok", sound("god_of_decay.ragnarok")),
            java.util.Map.entry("outbreak", sound("god_of_decay.outbreak")),
            java.util.Map.entry("contagion", sound("god_of_decay.contagion")),
            java.util.Map.entry("collapse", sound("god_of_decay.collapse")),
            java.util.Map.entry("reform", sound("god_of_decay.reform")),
            java.util.Map.entry("time_giant", sound("god_of_decay.time_giant")),
            java.util.Map.entry("ancient_god", sound("god_of_decay.ancient_god")),
            java.util.Map.entry("pathogen_pool", sound("god_of_decay.pathogen_pool")),
            java.util.Map.entry("weathering", sound("god_of_decay.weathering")));

    /** Original Tyrant cues; disruption and Dance of Thunder are silent. */
    public static final java.util.Map<String, RegistryObject<SoundEvent>> THUNDER_GOD = java.util.Map.ofEntries(
            java.util.Map.entry("harpoon", sound("thunder_god.harpoon")),
            java.util.Map.entry("illusory_scales", sound("thunder_god.illusory_scales")),
            java.util.Map.entry("raging_blow", sound("thunder_god.raging_blow")),
            java.util.Map.entry("wrath", sound("thunder_god.wrath")),
            java.util.Map.entry("water_veil", sound("thunder_god.water_veil")),
            java.util.Map.entry("sweeping_wave", sound("thunder_god.sweeping_wave")),
            java.util.Map.entry("tideheal", sound("thunder_god.tideheal")),
            java.util.Map.entry("water_curtain", sound("thunder_god.water_curtain")),
            java.util.Map.entry("water_sphere", sound("thunder_god.water_sphere")),
            java.util.Map.entry("corrosive_rain", sound("thunder_god.corrosive_rain")),
            java.util.Map.entry("sea_master", sound("thunder_god.sea_master")),
            java.util.Map.entry("maelstrom", sound("thunder_god.maelstrom")),
            java.util.Map.entry("destructive_droplet", sound("thunder_god.destructive_droplet")),
            java.util.Map.entry("windblade", sound("thunder_god.windblade")),
            java.util.Map.entry("gale_burst", sound("thunder_god.gale_burst")),
            java.util.Map.entry("gale_ride", sound("thunder_god.gale_ride")),
            java.util.Map.entry("wind_binding", sound("thunder_god.wind_binding")),
            java.util.Map.entry("windblade_legion", sound("thunder_god.windblade_legion")),
            java.util.Map.entry("sonic_boom", sound("thunder_god.sonic_boom")),
            java.util.Map.entry("cloud_sword", sound("thunder_god.cloud_sword")),
            java.util.Map.entry("incarnation_of_light", sound("thunder_god.incarnation_of_light")),
            java.util.Map.entry("starfall", sound("thunder_god.starfall")),
            java.util.Map.entry("lightning_strike", sound("thunder_god.lightning_strike")),
            java.util.Map.entry("lightning_bolt_arrow", sound("thunder_god.lightning_bolt_arrow")),
            java.util.Map.entry("chain_lightning", sound("thunder_god.chain_lightning")),
            java.util.Map.entry("lightning_storm", sound("thunder_god.lightning_storm")),
            java.util.Map.entry("magnetic_pole_pull", sound("thunder_god.magnetic_pole_pull")),
            java.util.Map.entry("heavenly_punishment", sound("thunder_god.heavenly_punishment")),
            java.util.Map.entry("ocean_of_lightning", sound("thunder_god.ocean_of_lightning")),
            java.util.Map.entry("lightning_forest", sound("thunder_god.lightning_forest")),
            java.util.Map.entry("siren_song", sound("thunder_god.siren_song")),
            java.util.Map.entry("discord", sound("thunder_god.discord")),
            java.util.Map.entry("thunderclap", sound("thunder_god.thunderclap")),
            java.util.Map.entry("roar", sound("thunder_god.roar")),
            java.util.Map.entry("death_dirge", sound("thunder_god.death_dirge")),
            java.util.Map.entry("sound_of_horror", sound("thunder_god.sound_of_horror")),
            java.util.Map.entry("requiem", sound("thunder_god.requiem")),
            java.util.Map.entry("roar_of_the_thunder_god", sound("thunder_god.roar_of_the_thunder_god")),
            java.util.Map.entry("tyrants_presence", sound("thunder_god.tyrants_presence")),
            java.util.Map.entry("hurricane", sound("thunder_god.hurricane")),
            java.util.Map.entry("tsunami", sound("thunder_god.tsunami")),
            java.util.Map.entry("wrath_of_the_sea", sound("thunder_god.wrath_of_the_sea")),
            java.util.Map.entry("storm_incarnation", sound("thunder_god.storm_incarnation")),
            java.util.Map.entry("storm_hell", sound("thunder_god.storm_hell")),
            java.util.Map.entry("chasm_of_storms", sound("thunder_god.chasm_of_storms")),
            java.util.Map.entry("dreadful_heaven", sound("thunder_god.dreadful_heaven")),
            java.util.Map.entry("banish_into_the_storm", sound("thunder_god.banish_into_the_storm")),
            java.util.Map.entry("source_of_wrath", sound("thunder_god.source_of_wrath")),
            java.util.Map.entry("water_wall", sound("thunder_god.water_wall")),
            java.util.Map.entry("torrential_downpour", sound("thunder_god.torrential_downpour")),
            java.util.Map.entry("thunder_strike", sound("thunder_god.thunder_strike")),
            java.util.Map.entry("bolt_crack", sound("thunder_god.bolt_crack")),
            java.util.Map.entry("thunder_roll", sound("thunder_god.thunder_roll")),
            java.util.Map.entry("harpoon_hit", sound("thunder_god.harpoon_hit")),
            java.util.Map.entry("rope_reel", sound("thunder_god.rope_reel")),
            java.util.Map.entry("scales_break", sound("thunder_god.scales_break")),
            java.util.Map.entry("wave_break", sound("thunder_god.wave_break")),
            java.util.Map.entry("rain_loop", sound("thunder_god.rain_loop")),
            java.util.Map.entry("wind_loop", sound("thunder_god.wind_loop")),
            java.util.Map.entry("storm_loop", sound("thunder_god.storm_loop")),
            java.util.Map.entry("rage_gain", sound("thunder_god.rage_gain")),
            java.util.Map.entry("rage_full", sound("thunder_god.rage_full")),
            java.util.Map.entry("wrath_end", sound("thunder_god.wrath_end")),
            java.util.Map.entry("banish_return", sound("thunder_god.banish_return")),
            java.util.Map.entry("kingdom_end", sound("thunder_god.kingdom_end")),
            java.util.Map.entry("melee_swing", sound("thunder_god.melee_swing")));

    /** Mother presentation cues; original mono synthesis. */
    public static final java.util.Map<String, RegistryObject<SoundEvent>> NATURE_WALKER = java.util.Map.ofEntries(
            java.util.Map.entry("thorn_seed", sound("nature_walker.thorn_seed")),
            java.util.Map.entry("heartfruit_seed", sound("nature_walker.heartfruit_seed")),
            java.util.Map.entry("treatment", sound("nature_walker.treatment")),
            java.util.Map.entry("soul_suture", sound("nature_walker.soul_suture")),
            java.util.Map.entry("cross_breed", sound("nature_walker.cross_breed")),
            java.util.Map.entry("toxin_bloom", sound("nature_walker.toxin_bloom")),
            java.util.Map.entry("seed_catalyzation", sound("nature_walker.seed_catalyzation")),
            java.util.Map.entry("quicken_life", sound("nature_walker.quicken_life")),
            java.util.Map.entry("command_flora", sound("nature_walker.command_flora")),
            java.util.Map.entry("weather_ritual", sound("nature_walker.weather_ritual")),
            java.util.Map.entry("reap", sound("nature_walker.reap")),
            java.util.Map.entry("blossoming_land", sound("nature_walker.blossoming_land")),
            java.util.Map.entry("barren_land", sound("nature_walker.barren_land")),
            java.util.Map.entry("great_harvest", sound("nature_walker.great_harvest")),
            java.util.Map.entry("underground_travel", sound("nature_walker.underground_travel")),
            java.util.Map.entry("swamp", sound("nature_walker.swamp")),
            java.util.Map.entry("wrath_of_nature", sound("nature_walker.wrath_of_nature")),
            java.util.Map.entry("child_of_the_oak", sound("nature_walker.child_of_the_oak")),
            java.util.Map.entry("stone_golem", sound("nature_walker.stone_golem")),
            java.util.Map.entry("bear_form", sound("nature_walker.bear_form")),
            java.util.Map.entry("verdant_barrier", sound("nature_walker.verdant_barrier")),
            java.util.Map.entry("world_of_nature", sound("nature_walker.world_of_nature")),
            java.util.Map.entry("earthquake", sound("nature_walker.earthquake")),
            java.util.Map.entry("stone_bird", sound("nature_walker.stone_bird")),
            java.util.Map.entry("mud_golem", sound("nature_walker.mud_golem")),
            java.util.Map.entry("steel_golem", sound("nature_walker.steel_golem")),
            java.util.Map.entry("life_aura", sound("nature_walker.life_aura")),
            java.util.Map.entry("mutate", sound("nature_walker.mutate")),
            java.util.Map.entry("brood_form", sound("nature_walker.brood_form")),
            java.util.Map.entry("seed_of_rebirth", sound("nature_walker.seed_of_rebirth")),
            java.util.Map.entry("awaken", sound("nature_walker.awaken")),
            java.util.Map.entry("evil_spirits", sound("nature_walker.evil_spirits")),
            java.util.Map.entry("descent_of_death", sound("nature_walker.descent_of_death")),
            java.util.Map.entry("return_to_earth", sound("nature_walker.return_to_earth")),
            java.util.Map.entry("maternal_embrace", sound("nature_walker.maternal_embrace")),
            java.util.Map.entry("desolation", sound("nature_walker.desolation")),
            java.util.Map.entry("root_eruption", sound("nature_walker.root_eruption")),
            java.util.Map.entry("embrace_of_the_earth", sound("nature_walker.embrace_of_the_earth")),
            java.util.Map.entry("bountiful_earth", sound("nature_walker.bountiful_earth")),
            java.util.Map.entry("growth_sprout", sound("nature_walker.growth_sprout")),
            java.util.Map.entry("growth_bloom", sound("nature_walker.growth_bloom")),
            java.util.Map.entry("growth_wither", sound("nature_walker.growth_wither")),
            java.util.Map.entry("heartfruit_eat", sound("nature_walker.heartfruit_eat")),
            java.util.Map.entry("cross_pollinate", sound("nature_walker.cross_pollinate")),
            java.util.Map.entry("mutation_roll", sound("nature_walker.mutation_roll")),
            java.util.Map.entry("mutation_bloom", sound("nature_walker.mutation_bloom")),
            java.util.Map.entry("rebirth_trigger", sound("nature_walker.rebirth_trigger")),
            java.util.Map.entry("rebirth_bloom", sound("nature_walker.rebirth_bloom")),
            java.util.Map.entry("warning", sound("nature_walker.warning")),
            java.util.Map.entry("root_impact", sound("nature_walker.root_impact")),
            java.util.Map.entry("construct_step", sound("nature_walker.construct_step")),
            java.util.Map.entry("bird_wingbeat", sound("nature_walker.bird_wingbeat")),
            java.util.Map.entry("melee_swing", sound("nature_walker.melee_swing")),
            java.util.Map.entry("melee_impact", sound("nature_walker.melee_impact")),
            java.util.Map.entry("field_end", sound("nature_walker.field_end")),
            java.util.Map.entry("weather_clear", sound("nature_walker.weather_clear")),
            java.util.Map.entry("weather_storm", sound("nature_walker.weather_storm")),
            java.util.Map.entry("nature_walk", sound("nature_walker.nature_walk")),
            java.util.Map.entry("brood_form_complete", sound("nature_walker.brood_form_complete")));

    /**
     * The Chaos Mist (Mist Sphere) sounds, by name: every event "chaos_mist.<name>", made by
     * tools/model_gen/chaos_mist/sounds.py (its SOUNDS map; a new sound there needs its name here). Played through
     * ChaosMistFx.sound(sl, at, "deal", volume, pitch).
     */
    public static final java.util.Map<String, RegistryObject<SoundEvent>> CHAOS_MIST = java.util.Map.ofEntries(
            java.util.Map.entry("offer", sound("chaos_mist.offer")),
            java.util.Map.entry("deal", sound("chaos_mist.deal")),
            java.util.Map.entry("refused", sound("chaos_mist.refused")),
            java.util.Map.entry("kept", sound("chaos_mist.kept")),
            java.util.Map.entry("breach", sound("chaos_mist.breach")),
            java.util.Map.entry("swindled", sound("chaos_mist.swindled")),
            java.util.Map.entry("ledger", sound("chaos_mist.ledger")),
            java.util.Map.entry("favour", sound("chaos_mist.favour")),
            java.util.Map.entry("gray_full", sound("chaos_mist.gray_full")),
            java.util.Map.entry("bounce", sound("chaos_mist.bounce")),
            java.util.Map.entry("barrier", sound("chaos_mist.barrier")),
            java.util.Map.entry("pacify", sound("chaos_mist.pacify")),
            java.util.Map.entry("accuse", sound("chaos_mist.accuse")),
            java.util.Map.entry("blame", sound("chaos_mist.blame")),
            java.util.Map.entry("backfire", sound("chaos_mist.backfire")),
            java.util.Map.entry("mist_form", sound("chaos_mist.mist_form")),
            java.util.Map.entry("mist_reform", sound("chaos_mist.mist_reform")),
            java.util.Map.entry("uncertain", sound("chaos_mist.uncertain")),
            java.util.Map.entry("arrow_bend", sound("chaos_mist.arrow_bend")),
            java.util.Map.entry("fizzle", sound("chaos_mist.fizzle")),
            java.util.Map.entry("vortex_weave", sound("chaos_mist.vortex_weave")),
            java.util.Map.entry("vortex_blink", sound("chaos_mist.vortex_blink")),
            java.util.Map.entry("vortex_share", sound("chaos_mist.vortex_share")),
            java.util.Map.entry("vortex_end", sound("chaos_mist.vortex_end")),
            java.util.Map.entry("broker_mark", sound("chaos_mist.broker_mark")),
            java.util.Map.entry("broker", sound("chaos_mist.broker")));
}

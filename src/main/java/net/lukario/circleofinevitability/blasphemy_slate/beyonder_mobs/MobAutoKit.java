package net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequenceCommands;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.PathwayAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.profane_presbyter.ProfanePresbyter;
import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.AbilityCombos;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Gives Beyonder mobs every ability of their Pathway that has no hand-made mob version yet (docs/BEYONDER_MOBS.md,
 * "Every ability"). MobAbilities runs fill() once, the first time anything asks it for abilities, after every
 * Pathway's ...Mobs class has registered its own versions. A hand-made version always wins: this only adds what is
 * still missing, and a ...Mobs class that registers one later replaces the filler of the same id.
 *
 * What it fills, per Pathway in SequenceCommands.PATHWAYS:
 *   - every entry of every wheel of that Pathway (AbilityWheel.registered()), with the entry's name and Sequence;
 *   - both forms (normal and sneak) of every key that opens no wheel (PathwayAbilities);
 *   - every two-key combo (AbilityCombos).
 * One is skipped when the Pathway already has a mob ability with the same id, the same wheel entry, or the same
 * name.
 *
 * A filled ability is a short mob version made from MobKit, like the kits written 2026-12-08: what kind of power
 * it is (an attack, an area, a hold, a curse, light, insight, a blessing, a form, a step or a summons) is read from
 * its name, then from its wheel description, and it is drawn in its Pathway's color. Damage and cost go by its
 * Sequence (MobKit.damage, MobKit.cost, never more than the player's own cost). To give one its real behaviour,
 * register a hand-made version in the Pathway's ...Mobs class: same Pathway, key and entry.
 */
public final class MobAutoKit {

    /** Off: mobs keep only the hand-made versions. */
    public static boolean ENABLED = true;

    /** The kinds of power a filled ability can be. */
    public enum Kind { BOLT, AREA, CONTROL, CURSE, LIGHT, INSIGHT, SUPPORT, SELF, MOBILITY, SUMMON }

    private static final Set<String> HAND_MADE = new HashSet<>();

    /** Once, from a Pathway's ...Mobs.register(): its mobs do only what was written for them (each has a rule the player can find out). */
    public static void handMadeOnly(String pathway) { HAND_MADE.add(pathway); }

    private MobAutoKit() {}

    // =========================
    // Filling
    // =========================

    /** Adds what is missing. Returns how many were added. MobAbilities calls this once. */
    static int fill() {
        if (!ENABLED) return 0;
        loadWheels();
        int added = 0;
        for (String pathway : SequenceCommands.PATHWAYS) {
            if (HAND_MADE.contains(pathway)) continue;
            try {
                added += fillPathway(pathway);
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("Could not fill the mob abilities of {}", pathway, e);
            }
        }
        CircleOfInevitability.LOGGER.info("Beyonder mobs: {} more abilities filled in from the player abilities", added);
        return added;
    }

    /** Every wheel is made when its class loads: load the ones the catalog does not load already. */
    private static void loadWheels() {
        try {
            AbilityCatalog.all();
        } catch (RuntimeException e) {
            CircleOfInevitability.LOGGER.error("Could not load the ability catalog for the mob abilities", e);
        }
        String base = "net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.";
        for (String name : new String[]{"tyrant.Tyrant", "mother.Mother",
                "white_tower.WhiteTowerHigher", "sun.SunJustice", "sun.SunSolar"}) {
            try {
                Class.forName(base + name);
            } catch (ClassNotFoundException | RuntimeException | LinkageError e) {
                CircleOfInevitability.LOGGER.debug("No wheel class {}", name);
            }
        }
    }

    private static int fillPathway(String pathway) {
        List<MobAbility> own = MobAbilities.registeredOf(pathway);
        Set<String> ids = new HashSet<>();
        Set<String> entries = new HashSet<>();
        Set<String> names = new HashSet<>();
        for (MobAbility one : own) remember(one, ids, entries, names);

        List<AbilityWheel> wheels = new ArrayList<>();
        for (AbilityWheel wheel : AbilityWheel.registered()) {
            if (pathway.equals(wheel.pathway()) && !wheel.entries().isEmpty() && !madeByATest(wheel)) wheels.add(wheel);
        }
        Map<AbilityWheel, Integer> wheelKeys = wheelKeys(pathway, wheels, own);
        Set<Integer> keysWithWheels = new HashSet<>(wheelKeys.values());
        for (AbilityWheel wheel : wheels) {
            if (isShared(wheel)) {                                      // one wheel for several keys
                for (AbilityWheel.Entry entry : wheel.entries()) keysWithWheels.add(keyForShared(pathway, entry.sequence(), wheelKeys));
            }
        }

        int added = 0;

        // ---- every wheel entry
        for (AbilityWheel wheel : wheels) {
            for (AbilityWheel.Entry entry : wheel.entries()) {
                if (entries.contains(entry.key()) || names.contains(norm(entry.name()))) continue;
                int key = isShared(wheel) ? keyForShared(pathway, entry.sequence(), wheelKeys) : wheelKeys.getOrDefault(wheel, 1);
                String text = entry.name() + " | " + describe(entry) + " | " + wheel.title();
                Kind kind = kindOf(entry.name(), text);
                float cost = MobKit.cost(entry.sequence());
                if (entry.cost() > 0) cost = Math.min(cost, entry.cost());
                MobAbility ability = build(MobAbility.of(pathway, key, MobAbility.NORMAL).entry(entry.key()), pathway,
                        entry.name(), entry.sequence(), cost, entry.cooldown(), kind, text);
                if (add(ability, ids, entries, names)) added++;
            }
        }

        // ---- both forms of every key that opens no wheel
        for (PathwayAbilities.Ability player : PathwayAbilities.of(pathway)) {
            int key = player.key();
            if (keysWithWheels.contains(key)) continue;
            int known = 0;
            boolean normal = false, sneak = false;
            for (MobAbility one : MobAbilities.registeredOf(pathway)) {
                if (one.key() != key) continue;
                known++;
                if (one.sneak()) sneak = true;
                else if (one.entry().isEmpty()) normal = true;
            }
            if (!normal && known == 0) {
                String name = guideName(pathway, key, false, player.name());
                Kind kind = kindOf(name, name);
                MobAbility ability = build(MobAbility.of(pathway, key, MobAbility.NORMAL), pathway, name,
                        player.sequence(), MobKit.cost(player.sequence()), 0, kind, name);
                if (add(ability, ids, entries, names)) { added++; known++; }
            }
            if (player.sneakForm() && !sneak && known < 2) {
                String name = guideName(pathway, key, true, player.name() + " (sneak)");
                Kind kind = variant(kindOf(player.name(), name));
                MobAbility ability = build(MobAbility.of(pathway, key, MobAbility.SNEAK), pathway, name,
                        player.sequence(), MobKit.cost(player.sequence()), 0, kind, name);
                if (add(ability, ids, entries, names)) added++;
            }
        }

        // ---- every combo of two keys
        for (AbilityCombos.Combo combo : AbilityCombos.all()) {
            if (!combo.pathway().equals(pathway)) continue;
            String entry = "combo_" + combo.key();
            if (entries.contains(entry) || names.contains(norm(combo.name()))) continue;
            Kind kind = kindOf(combo.name(), combo.name());
            float cost = MobKit.cost(combo.sequence());
            if (combo.cost() > 0) cost = Math.min(cost, combo.cost());
            MobAbility ability = build(MobAbility.of(pathway, combo.first(), MobAbility.NORMAL).entry(entry), pathway,
                    combo.name(), combo.sequence(), cost, combo.cooldown(), kind, combo.name());
            if (add(ability, ids, entries, names)) added++;
        }
        return added;
    }

    private static void remember(MobAbility one, Set<String> ids, Set<String> entries, Set<String> names) {
        ids.add(one.id());
        ids.add(one.storageId());
        if (!one.entry().isEmpty()) entries.add(one.entry());
        names.add(norm(one.name()));
    }

    private static boolean add(MobAbility ability, Set<String> ids, Set<String> entries, Set<String> names) {
        if (ids.contains(ability.id())) return false;
        MobAbilities.register(ability);
        if (MobAbilities.byId(ability.id()) != ability) return false;
        remember(ability, ids, entries, names);
        return true;
    }

    // =========================
    // Which key a wheel is on
    // =========================

    /** Game tests make wheels of their own while they run (one even for the Wanderer): never mob abilities. */
    private static boolean madeByATest(AbilityWheel wheel) {
        return wheel.id().contains("test") || wheel.id().equals("omniscient_observed_wheel");
    }

    /** A wheel that serves several keys ("Sow, Treatment and Biology"): its entries go to keys by their Sequence. */
    private static boolean isShared(AbilityWheel wheel) {
        return wheel.id().endsWith("_basic");
    }

    /**
     * The key of each wheel: the key a hand-made mob version of one of its entries is on, else the key whose ability
     * has the wheel's title as its name, else a key with no wheel whose name shares a word with the title, else the
     * key whose Sequence is the one of its weakest entry.
     */
    private static Map<AbilityWheel, Integer> wheelKeys(String pathway, List<AbilityWheel> wheels, List<MobAbility> own) {
        Map<AbilityWheel, Integer> keys = new HashMap<>();
        List<PathwayAbilities.Ability> abilities = PathwayAbilities.of(pathway);
        for (AbilityWheel wheel : wheels) {
            if (isShared(wheel)) continue;
            Integer key = null;
            for (MobAbility one : own) {
                if (!one.entry().isEmpty() && wheel.entry(one.entry()) != null) { key = one.key(); break; }
            }
            if (key == null) {
                for (PathwayAbilities.Ability a : abilities) {
                    if (norm(a.name()).equals(norm(wheel.title()))) { key = a.key(); break; }
                }
            }
            if (key == null) {
                for (PathwayAbilities.Ability a : abilities) {
                    if (keys.containsValue(a.key())) continue;
                    String title = norm(wheel.title()), name = norm(a.name());
                    if (title.contains(name) || name.contains(title)) { key = a.key(); break; }
                }
            }
            if (key == null) {
                int weakest = 0;
                for (AbilityWheel.Entry entry : wheel.entries()) weakest = Math.max(weakest, entry.sequence());
                key = keyForShared(pathway, weakest, keys);
            }
            keys.put(wheel, key);
        }
        return keys;
    }

    /** The key with no wheel of its own whose Sequence is 'sequence' (else the nearest weaker one, else key 1). */
    private static int keyForShared(String pathway, int sequence, Map<AbilityWheel, Integer> taken) {
        PathwayAbilities.Ability best = null;
        for (PathwayAbilities.Ability a : PathwayAbilities.of(pathway)) {
            if (taken.containsValue(a.key()) || a.sequence() < sequence) continue;
            if (best == null || a.sequence() < best.sequence()) best = a;
        }
        return best == null ? 1 : best.key();
    }

    // =========================
    // Names and words
    // =========================

    private static String norm(String text) {
        return text == null ? "" : text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
    }

    /** Its wheel description (some are worked out for a player: none then). */
    private static String describe(AbilityWheel.Entry entry) {
        try {
            return entry.description(null);
        } catch (RuntimeException e) {
            return "";
        }
    }

    /** The guide's name for that key's press or sneak press, where the Pathway has a guide. */
    private static String guideName(String pathway, int key, boolean sneak, String otherwise) {
        var guide = AbilityGuide.PATHWAYS.get(pathway);
        if (guide == null) return otherwise;
        try {
            for (AbilityGuide.Card card : guide.get().cards()) {
                if (card.first() != key) continue;
                boolean sneaky = card.gesture() == AbilityGuide.Gesture.SNEAK;
                boolean plain = card.gesture() == AbilityGuide.Gesture.PRESS || card.gesture() == AbilityGuide.Gesture.HOLD_RELEASE;
                if (sneak ? sneaky : plain) return card.name();
            }
        } catch (RuntimeException e) {
            return otherwise;
        }
        return otherwise;
    }

    /** True if a word of 'text' starts with one of 'words' (a trailing space in one asks for the whole word). */
    private static boolean has(String text, String... words) {
        String padded = " " + text + " ";
        for (String word : words) if (padded.contains(" " + word)) return true;
        return false;
    }

    /** What kind of power it is: by its name first, then by all its words. */
    public static Kind kindOf(String name, String text) {
        Kind byName = guess(norm(name));
        return byName != null ? byName : orDefault(guess(norm(text)));
    }

    private static Kind orDefault(Kind kind) {
        return kind == null ? Kind.BOLT : kind;
    }

    private static Kind guess(String t) {
        if (t.isEmpty()) return null;
        if (has(t, "summon", "raise", "servant", "army", "legion", "minion", "familiar", "puppet", "marionette",
                "dependent", "wraith", "swarm", "hound", "clone", "horde", "undead", "zombie", "skeleton", "ghost",
                "specter", "spectre", "follower", "retinue", "soldier", "troop", "the fallen")) return Kind.SUMMON;
        if (has(t, "heal ", "heals", "healing", "healed", "mend", "cure", "restor", "regenerat", "bless", "hymn", "sanctuary", "ward", "protect",
                "shield", "aegis", "barrier", "recover", "reviv", "treatment", "suture", "medicine", "salve", "grace",
                "prayer", "benedict", "fortune", "luck", "inspir", "encourag", "rally", "embolden", "placate")) return Kind.SUPPORT;
        if (has(t, "teleport", "blink", "dash", "step", "leap", "jump", "flight", "fly", "wings", "door", "travel",
                "passage", "transport", "charge", "pounce", "lunge", "escape", "slip", "ride", "glide", "swap", "warp",
                "portal", "stride", "rush", "acrobat", "flash")) return Kind.MOBILITY;
        if (has(t, "form", "incarnat", "rage ", "rages", "frenzy", "berserk", "transform", "empower", "body", "armor", "armour",
                "skin", "unaging", "endurance", "fortif", "harden", "avatar", "aspect", "mantle", "swollen", "giant",
                "embodiment", "ascen", "awaken", "stance", "focus", "conceal", "hide", "hidden", "stealth", "invisib",
                "disguise", "buff", "attribute", "kit", "vigor", "vigour", "might")) return Kind.SELF;
        if (has(t, "bind", "chain", "root", "halt", "seal", "imprison", "prison", "cage", "freez", "frozen", "stop",
                "slow", "sleep", "hypno", "charm", "fear", "horror", "terror", "confus", "paraly", "petrif", "stun",
                "hold", "grasp", "entangl", "web", "silk", "thread", "string", "snare", "trap", "shackle", "restrain",
                "command", "order", "decree", "verdict", "judg", "law", "rule", "forbid", "prohibit", "banish", "exile",
                "dream", "nightmare", "illusion", "madness", "insan", "pacif", "calm", "tame", "taming", "intimidat", "presence",
                "gaze", "mesmer", "emotion", "awe ", "jurisdiction", "interrogat", "punish", "requiem", "poem")) return Kind.CONTROL;
        if (has(t, "curse", "disease", "decay", "poison", "rot ", "rots", "rotting", "rotten", "plague", "wither", "misfortune", "weak", "lazi",
                "obes", "degenerat", "senescen", "aging", "sick", "corrupt", "toxin", "venom", "blight", "hex", "malice",
                "filth", "blood", "bleed", "drain", "steal", "theft", "parasit", "calamit", "doom", "entropy", "erosion",
                "ulcer", "infect", "virus", "pallor", "death", "kill", "sin ", "sins", "profane", "tongue", "red tape", "marauder")) return Kind.CURSE;
        if (has(t, "storm", "rain", "field", "domain", "zone", "wave", "quake", "burst", "explo", "nova", "erupt",
                "hell", "ocean", "sea ", "seas", "forest", "hurricane", "tsunami", "apocalyp", "catastroph", "meteor", "starfall",
                "shower", "around", "ring ", "rings", "roar", "cataclysm", "tide", "flood", "whirl", "vortex", "tempest",
                "blizzard", "inferno", "battlefield", "world", "territory", "realm", "barrage", "volley", "bombard",
                "collapse", "sweep", "orbital", "plague", "cosmos", "heavy", "gravity", "black hole", "surge")) return Kind.AREA;
        if (has(t, "light ", "lights", "sun ", "sunlight", "radian", "dawn", "holy", "purif", "solar", "glare", "divine", "sacred", "justice",
                "notar", "theurgy", "illumin")) return Kind.LIGHT;
        if (has(t, "read ", "reads", "reading", "vision", "sight", "observ", "deduc", "divin", "prophe", "recogni", "sense", "scry",
                "analy", "record", "study", "reconstruct", "replicat", "copy", "know", "apprais", "survey",
                "premonition", "calculat", "chart", "eye", "insight", "secret", "reveal", "mark", "detect", "perceiv",
                "cogniz", "omnisc", "therapy", "pry", "prying", "scroll", "whisper", "mind", "mystic")) return Kind.INSIGHT;
        return null;
    }

    /** The sneak form of a key is another kind of the same power where it can be. */
    private static Kind variant(Kind kind) {
        return switch (kind) {
            case BOLT -> Kind.AREA;
            case AREA, MOBILITY -> Kind.BOLT;
            case CONTROL, CURSE, LIGHT -> Kind.AREA;
            case INSIGHT -> Kind.CURSE;
            case SUPPORT, SUMMON -> Kind.SELF;
            case SELF -> Kind.SUPPORT;
        };
    }

    // =========================
    // The mob versions
    // =========================

    private static MobAbility build(MobAbility base, String pathway, String name, int sequence, float cost,
                                    int playerCooldown, Kind kind, String text) {
        int rgb = ProfanePresbyter.pathwayColor(pathway) & 0xFFFFFF;
        float damage = MobKit.damage(sequence);
        String words = norm(text);
        boolean fiery = has(words, "fire", "flame", "burn", "pyro", "inferno", "blaze", "ember", "lava");
        base.named(name).sequence(sequence).cost(Math.max(0f, cost));
        switch (kind) {
            case BOLT -> base.cooldown(Math.max(playerCooldown, 80)).range(20).sight().weight(12)
                    .cast((mob, target, sl) -> {
                        MobKit.bolt(mob, target, sl, damage, rgb, SoundEvents.ILLUSIONER_CAST_SPELL);
                        if (fiery) target.igniteForSeconds(4f);
                        return true;
                    });
            case AREA -> base.cooldown(Math.max(playerCooldown, 200)).range(20).sight()
                    .cast((mob, target, sl) -> area(mob, target, sl, damage, rgb, fiery));
            case CONTROL -> base.cooldown(Math.max(playerCooldown, 200)).range(16).sight()
                    .when((mob, target, sl) -> !Root.has(target, RootRestriction.MOVE))
                    .cast((mob, target, sl) -> control(mob, target, sl, sequence, damage, rgb));
            case CURSE -> base.cooldown(Math.max(playerCooldown, 200)).range(18).sight()
                    .cast((mob, target, sl) -> curse(mob, target, sl, sequence, damage, rgb));
            case LIGHT -> base.cooldown(Math.max(playerCooldown, 120)).range(20).sight()
                    .cast((mob, target, sl) -> {
                        MobKit.bolt(mob, target, sl, damage, rgb, SoundEvents.BEACON_ACTIVATE);
                        MobKit.effect(target, MobEffects.GLOWING, 120, 0);
                        MobKit.effect(target, MobEffects.BLINDNESS, 40, 0);
                        MobKit.puff(sl, MobSpells.chestOf(target), 0xFFF4B0, 16, 0.5);
                        return true;
                    });
            case INSIGHT -> base.cooldown(Math.max(playerCooldown, 160)).range(24).sight().weight(8)
                    .when((mob, target, sl) -> !target.hasEffect(MobEffects.GLOWING))
                    .cast((mob, target, sl) -> {
                        MobSpells.face(mob, target);
                        MobKit.line(sl, mob.getEyePosition(), MobSpells.chestOf(target), rgb, 0.8f);
                        MobKit.effect(target, MobEffects.GLOWING, 200, 0);
                        MobKit.effect(target, MobEffects.WEAKNESS, 120, sequence <= 4 ? 1 : 0);
                        MobSpells.strike(mob, target, damage * 0.3f);
                        Spells.sound(sl, target.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 0.7f);
                        return true;
                    });
            case SUPPORT -> base.cooldown(Math.max(playerCooldown, 300)).range(16).support()
                    .when((mob, ally, sl) -> ally != null
                            && (ally.getHealth() < ally.getMaxHealth() * 0.9f || !ally.hasEffect(MobEffects.REGENERATION)))
                    .cast((mob, ally, sl) -> support(mob, ally == null ? mob : ally, sl, sequence, rgb));
            case SELF -> base.cooldown(Math.max(playerCooldown, 500)).anyRange()
                    .when((mob, target, sl) -> !mob.hasEffect(MobEffects.STRENGTH))
                    .cast((mob, target, sl) -> self(mob, sl, sequence, rgb, has(words, "conceal", "hide", "hidden",
                            "stealth", "invisib", "disguise", "shadow", "darkness")));
            case MOBILITY -> base.cooldown(Math.max(playerCooldown, 120)).range(24)
                    .when((mob, target, sl) -> mob.distanceTo(target) > 5.0 || MobSpells.hurt(mob, 0.4f))
                    .cast((mob, target, sl) -> move(mob, target, sl, damage, rgb));
            case SUMMON -> base.cooldown(Math.max(playerCooldown, 600)).range(24)
                    .when((mob, target, sl) -> MobKit.canSummon(mob))
                    .cast((mob, target, sl) -> MobKit.summon(mob, sl, servantFor(words), sequence <= 4 ? 3 : 2, 600, rgb,
                            servant -> MobKit.puff(sl, servant.position().add(0, 1, 0), rgb, 16, 0.5)) > 0);
        }
        return base;
    }

    /** Close: a burst round itself. Further: a zone under its target that strikes three times. */
    private static boolean area(Mob mob, LivingEntity target, ServerLevel sl, float damage, int rgb, boolean fiery) {
        MobSpells.face(mob, target);
        if (mob.distanceTo(target) <= 6.0) {
            MobKit.burst(mob, sl, mob.position(), 5.0, damage * 0.8f, rgb, enemy -> { if (fiery) enemy.igniteForSeconds(3f); });
            MobKit.puff(sl, mob.position().add(0, 0.5, 0), rgb, 30, 2.0);
        } else {
            Vec3 ground = MobSpells.groundUnder(mob, sl, target);
            MobKit.line(sl, mob.getEyePosition(), ground.add(0, 0.5, 0), rgb, 1.0f);
            MobKit.zone(mob, sl, ground, 3.5, 60, 20, damage * 0.4f, rgb, enemy -> { if (fiery) enemy.igniteForSeconds(2f); });
        }
        Spells.sound(sl, target.position(), SoundEvents.GENERIC_EXPLODE.value(), 0.8f, 1.2f);
        return true;
    }

    private static boolean control(Mob mob, LivingEntity target, ServerLevel sl, int sequence, float damage, int rgb) {
        MobSpells.face(mob, target);
        MobKit.line(sl, MobSpells.chestOf(mob), MobSpells.chestOf(target), rgb, 1.0f);
        Root.apply(target, Spells.holdLength(target, 30 + (9 - Math.max(0, Math.min(9, sequence))) * 5),
                RootRestriction.MOVE, RootRestriction.JUMP);
        MobKit.effect(target, MobEffects.SLOWNESS, 100, sequence <= 4 ? 2 : 1);
        MobSpells.strike(mob, target, damage * 0.5f);
        MobKit.puff(sl, MobSpells.chestOf(target), rgb, 20, 0.6);
        Spells.sound(sl, target.position(), SoundEvents.CHAIN_PLACE, 1.2f, 0.6f);
        return true;
    }

    private static boolean curse(Mob mob, LivingEntity target, ServerLevel sl, int sequence, float damage, int rgb) {
        MobSpells.face(mob, target);
        MobKit.line(sl, MobSpells.chestOf(mob), MobSpells.chestOf(target), rgb, 0.8f);
        int amplifier = sequence <= 3 ? 2 : sequence <= 6 ? 1 : 0;
        MobKit.effect(target, sequence <= 5 ? MobEffects.WITHER : MobEffects.POISON, 120, amplifier);
        MobKit.effect(target, MobEffects.WEAKNESS, 160, amplifier);
        MobSpells.strike(mob, target, damage * 0.5f);
        MobKit.puff(sl, MobSpells.chestOf(target), rgb, 24, 0.6);
        Spells.sound(sl, target.position(), SoundEvents.EVOKER_CAST_SPELL, 0.9f, 0.7f);
        return true;
    }

    private static boolean support(Mob mob, LivingEntity ally, ServerLevel sl, int sequence, int rgb) {
        int level = 9 - Math.max(0, Math.min(9, sequence));
        ally.heal(4f + level * 2f);
        MobKit.effect(ally, MobEffects.REGENERATION, 120, sequence <= 5 ? 1 : 0);
        MobKit.effect(ally, MobEffects.RESISTANCE, 120, 0);
        if (sequence <= 4) MobKit.effect(ally, MobEffects.ABSORPTION, 300, 1);
        if (ally != mob) MobKit.line(sl, MobSpells.chestOf(mob), MobSpells.chestOf(ally), rgb, 0.8f);
        MobKit.puff(sl, ally.position().add(0, 1, 0), rgb, 20, 0.5);
        Spells.sound(sl, ally.position(), SoundEvents.ZOMBIE_VILLAGER_CURE, 0.6f, 1.6f);
        return true;
    }

    private static boolean self(Mob mob, ServerLevel sl, int sequence, int rgb, boolean hidden) {
        int amplifier = sequence <= 4 ? 1 : 0;
        MobKit.effect(mob, MobEffects.STRENGTH, 240, amplifier);
        MobKit.effect(mob, MobEffects.RESISTANCE, 240, amplifier);
        MobKit.effect(mob, MobEffects.SPEED, 240, 0);
        if (hidden) MobKit.effect(mob, MobEffects.INVISIBILITY, 100, 0);
        MobKit.puff(sl, mob.position().add(0, 1, 0), rgb, 30, 0.7);
        Spells.sound(sl, mob.position(), SoundEvents.BEACON_POWER_SELECT, 0.8f, 1.2f);
        return true;
    }

    /** Far: it steps up to its target and strikes. Close and hurt: it steps away. */
    private static boolean move(Mob mob, LivingEntity target, ServerLevel sl, float damage, int rgb) {
        Vec3 from = mob.position();
        boolean closing = mob.distanceTo(target) > 5.0;
        Vec3 spot = closing ? MobSpells.spotBefore(mob, sl, target)
                : Spells.freeSpotNear(mob, sl, from, from.subtract(target.position()), 8.0);
        if (spot == null || !MobSpells.stepTo(mob, sl, spot)) return false;
        MobKit.puff(sl, from.add(0, 1, 0), rgb, 20, 0.5);
        MobKit.puff(sl, spot.add(0, 1, 0), rgb, 20, 0.5);
        MobSpells.face(mob, target);
        if (closing) MobSpells.strike(mob, target, damage * 0.6f);
        Spells.sound(sl, spot, SoundEvents.ENDERMAN_TELEPORT, 0.7f, 1.1f);
        return true;
    }

    private static EntityType<? extends Mob> servantFor(String words) {
        if (has(words, "spirit", "ghost", "wraith", "specter", "spectre", "phantom", "angel", "soul", "shadow")) return EntityTypes.VEX;
        if (has(words, "skeleton", "bone")) return EntityTypes.SKELETON;
        if (has(words, "spider", "silk", "web")) return EntityTypes.SPIDER;
        return EntityTypes.ZOMBIE;
    }
}

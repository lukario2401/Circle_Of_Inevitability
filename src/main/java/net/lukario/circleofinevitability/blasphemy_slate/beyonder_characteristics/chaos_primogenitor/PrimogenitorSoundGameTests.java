package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.sounds.ModSounds;
import net.lukario.circleofinevitability.sounds.PathwaySounds;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * The sounds of the Chaos Primogenitor Pathway (tools/model_gen/chaos_primogenitor_sounds/sounds.py): each of them is there, has a
 * subtitle and carries far enough, and no name the Fx classes play is missing (PrimogenitorFx.play is silent about those). Run:
 * ./gradlew runGameTestServer -PonlyTests=chaos_primogenitor_sounds
 */
public final class PrimogenitorSoundGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("chaos_primogenitor_sounds", () -> PrimogenitorSoundGameTests::sounds);
    }

    private PrimogenitorSoundGameTests() {}

    private static void sounds(GameTestHelper h) {
        Set<String> names = ModSounds.CHAOS_PRIMOGENITOR.keySet();
        Class<?>[] more = {PrimogenitorForms.class, PrimogenitorFxForms.class, PrimogenitorFxHigher.class, PrimogenitorFxHighest.class};
        List<String> wrong = PathwaySounds.files("chaos_primogenitor", ModSounds.CHAOS_PRIMOGENITOR);
        Map<String, Set<String>> played = PathwaySounds.played(PrimogenitorFx.class, more);
        h.assertTrue(played.size() > 120, "Read what the code plays, found only " + played.keySet());       // or the reading itself is broken
        wrong.addAll(PathwaySounds.unheard(names, PrimogenitorFx.class, more));
        for (String name : putTogether()) if (!names.contains(name)) wrong.add(name + " is not registered");
        h.assertTrue(wrong.isEmpty(), wrong.size() + " sounds are wrong: " + String.join("; ", wrong.subList(0, Math.min(12, wrong.size()))));
        h.succeed();
    }

    /** The names that are put together at run time, for all they can be. */
    private static List<String> putTogether() {
        List<String> all = new ArrayList<>();
        for (int shape = ChaosPrimogenitor.PRIMOGENITOR; shape <= ChaosPrimogenitor.MADAME; shape++) all.addAll(List.of("form_" + shape, "form_ends_" + shape));
        for (String word : List.of("racing_heart", "headache", "blurred_eyes", "nosebleed", "spinning_head")) all.add("word_" + word);
        for (String kind : List.of("devil", "evil_spirit", "wraith", "star_spawn", "demons")) all.addAll(List.of("summoned_" + kind, "summon_strikes_" + kind, "summon_leaves_" + kind));
        for (String land : List.of("wilderness", "orchard", "underworld", "black_lake", "eyrie")) all.add("paramita_" + land);
        for (String nature : List.of("sun", "storm", "winter", "night", "grave", "war", "stars", "fate", "mind")) all.addAll(List.of("little_god_" + nature, "nature_" + nature, "first_cry_" + nature, "cry_takes_" + nature));
        for (String matter : List.of("stone", "earth", "metal", "ice", "wood")) all.addAll(List.of("giant_" + matter, "giant_strikes_" + matter, "giant_falls_" + matter));
        for (String law : List.of("weight", "ground", "distance", "air", "edges", "stone")) all.add("world_strikes_back_" + law);
        for (String element : List.of("fire", "lightning", "frost", "dark", "light", "force")) all.add("attack_creature_" + element);
        for (String part : List.of("body", "mind", "spirit", "all")) all.add("sin_takes_" + part);
        return all;
    }
}

package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.sounds.ModSounds;
import net.lukario.circleofinevitability.sounds.PathwaySounds;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * The sounds of the Tail Devourer Pathway (tools/model_gen/tail_devourer_sounds/sounds.py): each of them is there, has a subtitle and
 * carries far enough, and no name the Fx classes play is missing (TailDevourerFx.play is silent about those). Run: ./gradlew
 * runGameTestServer -PonlyTests=tail_devourer_sounds
 */
public final class TailDevourerSoundGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("tail_devourer_sounds", () -> TailDevourerSoundGameTests::sounds);
    }

    private TailDevourerSoundGameTests() {}

    private static void sounds(GameTestHelper h) {
        Set<String> names = ModSounds.TAIL_DEVOURER.keySet();
        List<String> wrong = PathwaySounds.files("tail_devourer", ModSounds.TAIL_DEVOURER);
        Map<String, Set<String>> played = PathwaySounds.played(TailDevourerFx.class, TailDevourerFxHigher.class, TailDevourerFxHighest.class);
        h.assertTrue(played.size() > 40, "Read what the code plays, found only " + played.keySet());        // or the reading itself is broken
        wrong.addAll(PathwaySounds.unheard(names, TailDevourerFx.class, TailDevourerFxHigher.class, TailDevourerFxHighest.class));
        for (String name : putTogether()) if (!names.contains(name)) wrong.add(name + " is not registered");
        h.assertTrue(wrong.isEmpty(), wrong.size() + " sounds are wrong: " + String.join("; ", wrong.subList(0, Math.min(12, wrong.size()))));
        h.succeed();
    }

    /** The names that are put together at run time, for all they can be. */
    private static List<String> putTogether() {
        List<String> all = new ArrayList<>();
        for (TailDevourerHunger.State state : TailDevourerHunger.State.values()) all.add("hunger_state_" + state.name().toLowerCase(Locale.ROOT));
        for (int trick = 0; trick <= 2; trick++) all.add("dirty_blow_" + trick);
        for (String spice : List.of("salt", "pepper", "ice", "chili", "vinegar")) all.add("season_" + spice);
        for (String what : List.of("steam", "fumes", "bleed", "sleep", "turn", "plain", "friend")) all.add("pairing_" + what);
        for (int sequence = TailDevourer.TAIL_DEVOURER; sequence <= TailDevourer.SEA_MONSTER; sequence++) all.addAll(List.of("form_" + sequence, "form_beats_" + sequence));
        for (int course = 1; course <= 6; course++) all.add("course_" + course);
        for (String rule : List.of("light", "fire", "gravity", "healing", "edges", "armour", "shots", "passage", "emotions", "memories", "spirit", "consciousness", "day_night", "good_evil", "order", "disaster")) all.add("rule_" + rule);
        return all;
    }
}

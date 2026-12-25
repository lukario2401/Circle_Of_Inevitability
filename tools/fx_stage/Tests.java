package stage;

import net.lukario.circleofinevitability.combat.Later;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.Map;
import java.util.function.Consumer;

/** Runs the game tests of a class of looks, each in a new empty world, for at most 200 ticks. Argument: the class. */
public class Tests {
    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception {
        Class.forName(args[0]);
        for (Map.Entry<String, Object> test : DeferredRegister.ALL.entrySet()) {
            GameTestHelper h = new GameTestHelper();
            h.level.time = 5000;
            Stage.clear();
            Stage.foes.clear();
            Stage.bodies.clear();
            Stage.errors = 0;
            Stage.step(h.level.time);
            String end = "never ended";
            try {
                ((Consumer<GameTestHelper>) test.getValue()).accept(h);
                for (int t = 0; t < 200 && !h.succeeded; t++) {
                    h.level.time++;
                    Stage.step(h.level.time);
                    TickEvent.LevelTickEvent.Post post = new TickEvent.LevelTickEvent.Post();
                    post.level = h.level;
                    Later.onLaterLevelTick(post);
                    for (Map.Entry<Long, Runnable> then : new ArrayList<>(h.later))
                        if (then.getKey() <= h.level.time && h.later.remove(then)) then.getValue().run();
                }
                if (h.succeeded) end = Stage.errors == 0 ? "passed" : "passed, with errors";
            } catch (Throwable wrong) {
                end = "FAILED: " + wrong;
                if (!(wrong instanceof AssertionError)) wrong.printStackTrace(System.out);
            }
            System.out.println(test.getKey() + ": " + end);
        }
    }
}

package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.registries.DeferredRegister;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeElement;
import java.lang.classfile.Instruction;
import java.lang.classfile.MethodModel;
import java.lang.classfile.constantpool.ClassEntry;
import java.lang.classfile.constantpool.PoolEntry;
import java.lang.classfile.instruction.BranchInstruction;
import java.lang.classfile.instruction.ConstantInstruction;
import java.lang.classfile.instruction.FieldInstruction;
import java.lang.classfile.instruction.InvokeDynamicInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.classfile.instruction.ReturnInstruction;
import java.lang.classfile.instruction.StackInstruction;
import java.lang.classfile.instruction.StoreInstruction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * The sounds of the Everlasting Pathway (tools/model_gen/everlasting/sounds.py): each of them is there, has a subtitle and carries far
 * enough, and no name the code plays is missing (EverlastingFx.play is silent about those). Run: ./gradlew runGameTestServer
 * -PonlyTests=everlasting_sounds
 */
public final class EverlastingSoundGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("everlasting_sounds", () -> EverlastingSoundGameTests::sounds);
    }

    private static final String ASSETS = "/assets/circle_of_inevitability/", PREFIX = "everlasting.";

    private EverlastingSoundGameTests() {}

    private static void sounds(GameTestHelper h) {
        List<String> wrong = new ArrayList<>();
        Set<String> names = ModSounds.EVERLASTING.keySet();
        files(names, wrong);
        listed(names, wrong);
        Map<String, Set<String>> played = Played.names();
        h.assertTrue(played.size() > 20, "Read what the code plays, found only " + played.keySet());        // or the reading itself is broken
        played.forEach((name, where) -> {
            if (names.stream().noneMatch(Pattern.compile(name).asMatchPredicate())) wrong.add(name + " is played by " + where + " and not registered");
        });
        h.assertTrue(wrong.isEmpty(), wrong.size() + " sounds are wrong: " + String.join("; ", wrong.subList(0, Math.min(12, wrong.size()))));
        h.succeed();
    }

    // =========================
    // Every registered sound
    // =========================

    private static void files(Set<String> names, List<String> wrong) {
        JsonObject sounds = json("sounds.json"), words = json("lang/en_us.json");
        for (String name : names) {
            JsonObject entry = sounds.getAsJsonObject(PREFIX + name);
            if (entry == null) {
                wrong.add(name + " is not in sounds.json");
                continue;
            }
            if (!entry.has("subtitle") || !words.has(entry.get("subtitle").getAsString())) wrong.add(name + " has no subtitle");
            JsonArray files = entry.getAsJsonArray("sounds");
            if (files == null || files.isEmpty()) wrong.add(name + " has no files");
            else for (JsonElement one : files) {
                JsonObject file = one.getAsJsonObject();
                String path = file.get("name").getAsString().replace("circle_of_inevitability:", "");
                if (EverlastingSoundGameTests.class.getResource(ASSETS + "sounds/" + path + ".ogg") == null) wrong.add(name + " has no file " + path);
                float heard = file.has("attenuation_distance") ? file.get("attenuation_distance").getAsFloat() : 16, sent = ModSounds.everlasting(name).getRange(1);
                if (sent < heard) wrong.add(name + " could be heard " + heard + " blocks away, but is sent only " + sent);
            }
        }
        for (String key : sounds.keySet()) if (key.startsWith(PREFIX) && !names.contains(key.substring(PREFIX.length()))) wrong.add(key + " is in sounds.json and not registered");
    }

    /** The names that are put together at run time, for all they can be. */
    private static void listed(Set<String> names, List<String> wrong) {
        List<String> all = new ArrayList<>();
        for (Heaven heaven : Heaven.all()) {
            all.add("word_" + heaven.id);
            all.add("wakes_" + heaven.id);
            for (int bar = 1; bar <= 5; bar++) all.add("song_" + heaven.id + "_" + bar);
        }
        for (int i = 1; i <= GreatOldOnes.all().size(); i++) all.add("letter_" + i);
        for (int i = 1; i <= 5; i++) all.add("ravings_" + i);
        for (int i = 1; i <= 3; i++) all.add("address_" + i);
        for (int shape = 0; shape <= 4; shape++) all.add("form_" + shape);
        for (String name : all) if (!names.contains(name)) wrong.add(name + " is not registered");
    }

    private static JsonObject json(String path) {
        try (InputStream in = EverlastingSoundGameTests.class.getResourceAsStream(ASSETS + path)) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(path, e);
        }
    }

    // =========================
    // Every name the code plays
    // =========================

    /**
     * Reads the compiled classes of the Pathway for calls of EverlastingFx.play and playFor and of ModSounds.everlasting, and what name
     * stands in them. New classes are found by themselves, as long as EverlastingFx or one it calls (or that is called with it) names them.
     */
    static final class Played {
        private static final String PLAYER = EverlastingFx.class.getName().replace('.', '/'), HOME = PLAYER.substring(0, PLAYER.lastIndexOf('/') + 1);
        private static final Set<String> PLAYS = Set.of("play", "playFor", "everlasting");

        private Played() {}

        /** The names as patterns (a piece known only at run time is .+), and the methods that play them. */
        static Map<String, Set<String>> names() {
            Map<String, Set<String>> found = new TreeMap<>();
            Set<String> seen = new TreeSet<>(Set.of(PLAYER, HOME + "Everlasting", HOME + "EverlastingFxHigher", HOME + "EverlastingFxHighest"));
            ArrayDeque<String> left = new ArrayDeque<>(seen);
            while (!left.isEmpty()) {
                String owner = left.poll();
                ClassModel model;
                try (InputStream in = EverlastingSoundGameTests.class.getResourceAsStream("/" + owner + ".class")) {
                    if (in == null) throw new IllegalStateException("No class file " + owner);
                    model = ClassFile.of().parse(in.readAllBytes());
                } catch (IOException e) {
                    throw new IllegalStateException(owner, e);
                }
                for (PoolEntry entry : model.constantPool()) {
                    if (entry instanceof ClassEntry other && other.asInternalName().startsWith(HOME) && !other.asInternalName().contains("GameTests") && seen.add(other.asInternalName())) left.add(other.asInternalName());
                }
                for (MethodModel method : model.methods()) {
                    method.findAttribute(Attributes.code()).ifPresent(code -> read(code.elementList(), owner.substring(HOME.length()) + "." + method.methodName().stringValue(), found));
                }
            }
            return found;
        }

        /** The last text before the call, in the same statement; both of them where it is a choice of two. */
        private static void read(List<CodeElement> code, String where, Map<String, Set<String>> found) {
            List<String> names = new ArrayList<>();
            boolean choice = false;                                                                 // straight after a text came a jump: the next is its other half
            for (CodeElement element : code) {
                String text = null;
                switch (element) {
                    case ConstantInstruction constant when constant.constantValue() instanceof String said -> text = Pattern.quote(said);
                    case InvokeDynamicInstruction call when call.name().equalsString("makeConcatWithConstants") -> {
                        text = joined(String.valueOf(call.bootstrapArgs().getFirst()));
                        names.clear();                                                              // its own pieces
                    }
                    case InvokeInstruction call -> {
                        String owner = call.owner().asInternalName();
                        if (PLAYS.contains(call.name().stringValue()) && (owner.equals(PLAYER) || owner.endsWith("/ModSounds"))) {
                            for (String name : names) found.computeIfAbsent(name, n -> new TreeSet<>()).add(where);
                            names.clear();
                        }
                        if (call.typeSymbol().returnType().descriptorString().equals("V")) names.clear();
                    }
                    case StoreInstruction ignored -> names.clear();
                    case ReturnInstruction ignored -> names.clear();
                    case FieldInstruction field when field.opcode().name().startsWith("PUT") -> names.clear();
                    case StackInstruction stack when stack.opcode().name().startsWith("POP") -> names.clear();
                    default -> {}
                }
                if (text != null) {
                    if (!choice) names.clear();
                    names.add(text);
                    choice = false;
                } else if (element instanceof BranchInstruction jump && jump.opcode().name().startsWith("GOTO")) choice = !names.isEmpty();
                else if (element instanceof Instruction) choice = false;
            }
        }

        /** "song_\1_\1" to song_.+_.+ */
        private static String joined(String recipe) {
            StringBuilder out = new StringBuilder();
            for (String piece : recipe.split("(?<=[\1\2])|(?=[\1\2])")) out.append(piece.equals("\1") || piece.equals("\2") ? ".+" : Pattern.quote(piece));
            return out.toString();
        }
    }
}

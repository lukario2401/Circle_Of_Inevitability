package net.lukario.circleofinevitability.sounds;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.RegistryObject;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeElement;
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
import java.util.regex.Pattern;

/**
 * Finds what was forgotten in a Pathway's sounds, for a game test. Such sounds are played by name ({@code play(sl, at, "bite", 1, 1)}),
 * and a name that does not exist is simply not heard, so nobody notices. This looks at three things:
 * <pre>
 * List&lt;String&gt; wrong = PathwaySounds.files("tail_devourer", ModSounds.TAIL_DEVOURER);           // files, sounds.json, subtitles, how far they carry
 * wrong.addAll(PathwaySounds.unheard(ModSounds.TAIL_DEVOURER.keySet(), TailDevourerFx.class));  // names the code plays that do not exist
 * PathwaySounds.played(TailDevourerFx.class)                                                    // those names themselves, and who plays them
 * </pre>
 * The second reads the compiled classes: every call of {@code play} or {@code playFor} on the class you give it, in that class and all
 * those of its package that it leads to. A name put together at run time ("season_" + spice) counts as found when any registered one
 * fits; name all it can be in your test. It does not see a name that was put into a variable or handed on by another method, and it does
 * not listen: whether a sound is good is for the sound_check.py of its Pathway. Server side only, slow (it reads files): for tests.
 */
public final class PathwaySounds {
    private static final String ASSETS = "/assets/circle_of_inevitability/";
    private static final Set<String> PLAYS = Set.of("play", "playFor");
    /** How far a sound carries whose entry in sounds.json says nothing, in blocks. */
    private static final float USUAL_REACH = 16;

    private PathwaySounds() {}

    // =========================
    // Every registered sound
    // =========================

    /** What is wrong with the registered sounds of 'prefix': no entry, no subtitle, no file, not sent as far as it could be heard, or in sounds.json and not registered. */
    public static List<String> files(String prefix, Map<String, RegistryObject<SoundEvent>> group) {
        List<String> wrong = new ArrayList<>();
        JsonObject sounds = json("sounds.json"), words = json("lang/en_us.json");
        group.forEach((name, sound) -> {
            JsonObject entry = sounds.getAsJsonObject(prefix + "." + name);
            if (entry == null) wrong.add(name + " is not in sounds.json");
            else entry(name, entry, words, sound.get().getRange(1), wrong);
        });
        for (String key : sounds.keySet()) {
            if (key.startsWith(prefix + ".") && !group.containsKey(key.substring(prefix.length() + 1))) wrong.add(key + " is in sounds.json and not registered");
        }
        return wrong;
    }

    private static void entry(String name, JsonObject entry, JsonObject words, float sent, List<String> wrong) {
        if (!entry.has("subtitle") || !words.has(entry.get("subtitle").getAsString())) wrong.add(name + " has no subtitle");
        JsonArray files = entry.getAsJsonArray("sounds");
        if (files == null || files.isEmpty()) {
            wrong.add(name + " has no files");
            return;
        }
        for (JsonElement one : files) {
            JsonObject file = one.getAsJsonObject();
            String path = file.get("name").getAsString().replace("circle_of_inevitability:", "");
            if (PathwaySounds.class.getResource(ASSETS + "sounds/" + path + ".ogg") == null) wrong.add(name + " has no file " + path);
            float heard = file.has("attenuation_distance") ? file.get("attenuation_distance").getAsFloat() : USUAL_REACH;
            if (sent < heard) wrong.add(name + " could be heard " + heard + " blocks away, but is sent only " + sent);
        }
    }

    private static JsonObject json(String path) {
        try (InputStream in = PathwaySounds.class.getResourceAsStream(ASSETS + path)) {
            if (in == null) throw new IllegalStateException("No file " + path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(path, e);
        }
    }

    // =========================
    // Every name the code plays
    // =========================

    /** The names that are played through 'player' and are not among 'names'. */
    public static List<String> unheard(Set<String> names, Class<?> player, Class<?>... more) {
        List<String> wrong = new ArrayList<>();
        played(player, more).forEach((name, where) -> {
            if (names.stream().noneMatch(Pattern.compile(name).asMatchPredicate())) wrong.add(name.replace("\\Q", "").replace("\\E", "") + " is played by " + where + " and not registered");
        });
        return wrong;
    }

    /**
     * Every name that is played through 'player', as a pattern (a piece known only at run time is .+), and the methods that play it. It
     * goes on from 'player' and 'more' to every class of the package that one of them names.
     */
    public static Map<String, Set<String>> played(Class<?> player, Class<?>... more) {
        String owner = player.getName().replace('.', '/'), home = owner.substring(0, owner.lastIndexOf('/') + 1);
        Map<String, Set<String>> found = new TreeMap<>();
        Set<String> seen = new TreeSet<>(Set.of(owner));
        for (Class<?> one : more) seen.add(one.getName().replace('.', '/'));
        ArrayDeque<String> left = new ArrayDeque<>(seen);
        while (!left.isEmpty()) {
            String name = left.poll();
            ClassModel model = read(name);
            for (PoolEntry entry : model.constantPool()) {
                if (entry instanceof ClassEntry other && other.asInternalName().startsWith(home) && !other.asInternalName().contains("GameTests") && seen.add(other.asInternalName())) left.add(other.asInternalName());
            }
            model.methods().forEach(method -> method.findAttribute(Attributes.code())
                    .ifPresent(code -> read(code.elementList(), owner, name.substring(name.lastIndexOf('/') + 1) + "." + method.methodName().stringValue(), found)));
        }
        return found;
    }

    private static ClassModel read(String name) {
        try (InputStream in = PathwaySounds.class.getResourceAsStream("/" + name + ".class")) {
            if (in == null) throw new IllegalStateException("No class file " + name);
            return ClassFile.of().parse(in.readAllBytes());
        } catch (IOException e) {
            throw new IllegalStateException(name, e);
        }
    }

    /** The last text before the call, in the same statement; all of them where it is a choice between several. */
    private static void read(List<CodeElement> code, String player, String where, Map<String, Set<String>> found) {
        List<String> names = new ArrayList<>();
        boolean choice = false;                                                                     // after a text came a jump: the next is another half of the same choice
        for (CodeElement element : code) {
            String text = null;
            switch (element) {
                case ConstantInstruction constant when constant.constantValue() instanceof String said -> text = Pattern.quote(said);
                case InvokeDynamicInstruction call when call.name().equalsString("makeConcatWithConstants") -> {
                    text = joined(String.valueOf(call.bootstrapArgs().getFirst()));
                    names.clear();                                                                  // its own pieces
                }
                case InvokeInstruction call -> {
                    boolean plays = PLAYS.contains(call.name().stringValue()) && call.owner().asInternalName().equals(player);
                    if (plays) for (String name : names) found.computeIfAbsent(name, n -> new TreeSet<>()).add(where);
                    if (plays || call.typeSymbol().returnType().descriptorString().equals("V")) names.clear();
                }
                case StoreInstruction ignored -> names.clear();
                case ReturnInstruction ignored -> names.clear();
                case FieldInstruction field when field.opcode().name().startsWith("PUT") -> names.clear();
                case StackInstruction stack when stack.opcode().name().startsWith("POP") -> names.clear();
                case BranchInstruction jump when jump.opcode().name().startsWith("GOTO") -> choice = !names.isEmpty();
                default -> {}
            }
            if (names.isEmpty()) choice = false;
            if (text == null) continue;
            if (!choice) names.clear();
            names.add(text);
            choice = false;
        }
    }

    /** "season_\1" to season_.+ */
    private static String joined(String recipe) {
        StringBuilder out = new StringBuilder();
        for (String piece : recipe.split("(?<=[\1\2])|(?=[\1\2])")) out.append(piece.equals("\1") || piece.equals("\2") ? ".+" : Pattern.quote(piece));
        return out.toString();
    }
}

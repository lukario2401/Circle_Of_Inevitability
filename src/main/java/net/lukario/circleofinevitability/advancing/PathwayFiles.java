package net.lukario.circleofinevitability.advancing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequenceCommands;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.jspecify.annotations.Nullable;

import java.util.stream.Stream;

/**
 * What the advancement files share (docs/ADVANCING.md): each is for one Pathway, or for every Pathway when it names none.
 * A file that names the Pathway replaces the shared one of that Sequence.
 */
public final class PathwayFiles {
    /** The "pathway" of a file that names none. */
    public static final String EVERY = "";

    /** An exact Pathway name (SequenceCommands.PATHWAYS); a typo stops the world from loading and is named in the log. */
    public static final Codec<String> PATHWAY = Codec.STRING.validate(name -> SequenceCommands.PATHWAYS.contains(name)
            ? DataResult.success(name) : DataResult.error(() -> "No Pathway is called \"" + name + "\""));

    /** The Sequence somebody advances to: 8 down to 0. */
    public static final Codec<Integer> TARGET = Codec.intRange(0, 8);

    public interface ForSequence {
        String pathway();
        int sequence();
    }

    /** The file for that Pathway and Sequence: the Pathway's own, else the shared one, else null. */
    public static <T extends ForSequence> @Nullable T pick(Stream<T> files, String pathway, int sequence) {
        T shared = null;
        for (T file : files.filter(f -> f.sequence() == sequence).toList()) {
            if (file.pathway().equals(pathway)) return file;
            if (file.pathway().equals(EVERY)) shared = file;
        }
        return shared;
    }

    static <T> ResourceKey<Registry<T>> registry(String folder) {
        return ResourceKey.createRegistryKey(Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, folder));
    }

    private PathwayFiles() {}
}

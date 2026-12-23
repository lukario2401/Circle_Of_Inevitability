package net.lukario.circleofinevitability.status;

import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * BodyKind: what a creature is made of, for powers that ask "can this fall ill, rot, bleed, drown?".
 *
 *   switch (BodyKind.of(target)) {
 *       case LIVING    -> ...      // flesh and blood: animals, players, villagers, most monsters
 *       case UNDEAD    -> ...      // dead flesh that walks (the game's own undead tag)
 *       case CONSTRUCT -> ...      // made, not born (status/Construct: golems, dolls, clockwork)
 *       case SPIRIT    -> ...      // no flesh at all: vexes, allays, blazes, breezes, and whatever a rule names
 *   }
 *   BodyKind.addRule(entity -> entity instanceof MyGhost ? BodyKind.SPIRIT : null);   // once, in a static block
 *
 * A rule that returns null leaves the question to the next one. Rules are asked before the built-in answers, the newest
 * first, so a Pathway can also say that one of its forms is a spirit for as long as it lasts.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
public enum BodyKind {
    LIVING, UNDEAD, CONSTRUCT, SPIRIT;

    /** Vanilla creatures with no flesh. */
    private static final Set<EntityType<?>> SPIRITS = Set.of(EntityTypes.VEX, EntityTypes.ALLAY, EntityTypes.BLAZE, EntityTypes.BREEZE);

    private static final List<Function<LivingEntity, @Nullable BodyKind>> RULES = new ArrayList<>();

    public static void addRule(Function<LivingEntity, @Nullable BodyKind> rule) {
        RULES.addFirst(rule);
    }

    public static BodyKind of(LivingEntity entity) {
        for (Function<LivingEntity, @Nullable BodyKind> rule : RULES) {
            BodyKind kind = rule.apply(entity);
            if (kind != null) return kind;
        }
        if (Construct.isConstruct(entity)) return CONSTRUCT;
        if (SPIRITS.contains(entity.getType())) return SPIRIT;
        return entity.is(EntityTypeTags.UNDEAD) ? UNDEAD : LIVING;
    }

    public static boolean isLiving(Entity entity) {
        return entity instanceof LivingEntity living && of(living) == LIVING;
    }
}

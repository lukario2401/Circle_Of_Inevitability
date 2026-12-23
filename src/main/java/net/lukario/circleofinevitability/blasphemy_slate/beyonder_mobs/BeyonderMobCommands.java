package net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequenceCommands;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.PathwayAbilities;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * /beyondermob (op level 2), for testing and for maps (docs/BEYONDER_MOBS.md):
 *
 *   /beyondermob summon <entity> "<Pathway>" <sequence> [pos] [count]
 *                                                        summons new mobs that already are Beyonders of it (any
 *                                                        living mob, any Sequence 9 to 0; at most MAX_SUMMON at once)
 *   /beyondermob set <targets> "<Pathway>" <sequence>   makes them Beyonders of that Pathway and Sequence
 *   /beyondermob clear <targets>                         makes them plain mobs again
 *   /beyondermob reroll <targets>                        clears them and rolls again by their Rule (BeyonderMobRules)
 *   /beyondermob info <target>                           what it is, and which abilities can be taken from it
 *   /beyondermob summon ... [pos] [count] friend|dummy   ...as your friend, or as a dummy (every lock on, facing you)
 *   /beyondermob friend <targets> [player]               they add you (or that player) as a friend (MobFriends)
 *   /beyondermob unfriend <targets>                      they are no one's friend again
 *   /beyondermob lock <targets> movement|attacks|facing|all|free_casts [true|false]   training dummy locks (MobCommand)
 *   /beyondermob unlock <targets>                        every lock off
 *   /beyondermob stats <targets> [true|false]            the live readout over them (MobStats)
 *   /beyondermob menu <mob>                              opens its command menu (also: sneak + right-click, empty hand)
 *   /beyondermob cast <mob> "<ability>" [target]         it casts that ability now (an id such as "Justiciar/1",
 *                                                        or its name), its spirituality and cooldowns aside: for testing
 *
 * Players among the targets are skipped (/sequence is for them). Example:
 * /beyondermob summon zombie "Justiciar" 7 ~ ~ ~ 3
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class BeyonderMobCommands {

    /** The most mobs one /beyondermob summon makes. */
    public static final int MAX_SUMMON = 64;

    private BeyonderMobCommands() {}

    @SubscribeEvent
    public static void onRegisterBeyonderMobCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("beyondermob")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))

                // /beyondermob summon <entity> "<Pathway>" <sequence> [pos] [count]
                .then(Commands.literal("summon")
                        .then(Commands.argument("entity", IdentifierArgument.id())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                        BuiltInRegistries.ENTITY_TYPE.keySet().stream().map(BeyonderMobCommands::shortId), builder))
                                .then(Commands.argument("pathway_name", StringArgumentType.string())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                                SequenceCommands.PATHWAYS.stream().map(name -> "\"" + name + "\""), builder))
                                        .then(Commands.argument("sequence", IntegerArgumentType.integer(Beyonder.STRONGEST_SEQUENCE, Beyonder.WEAKEST_SEQUENCE))
                                                .executes(ctx -> summon(ctx, ctx.getSource().getPosition(), 1))
                                                .then(Commands.argument("pos", Vec3Argument.vec3())
                                                        .executes(ctx -> summon(ctx, Vec3Argument.getVec3(ctx, "pos"), 1))
                                                        .then(Commands.argument("count", IntegerArgumentType.integer(1, MAX_SUMMON))
                                                                .executes(ctx -> summon(ctx, Vec3Argument.getVec3(ctx, "pos"),
                                                                        IntegerArgumentType.getInteger(ctx, "count")))
                                                                .then(Commands.literal("friend")
                                                                        .executes(ctx -> summon(ctx, Vec3Argument.getVec3(ctx, "pos"),
                                                                                IntegerArgumentType.getInteger(ctx, "count"), Extra.FRIEND)))
                                                                .then(Commands.literal("dummy")
                                                                        .executes(ctx -> summon(ctx, Vec3Argument.getVec3(ctx, "pos"),
                                                                                IntegerArgumentType.getInteger(ctx, "count"), Extra.DUMMY)))))))))

                // /beyondermob friend <targets> [player]   /beyondermob unfriend <targets>
                .then(Commands.literal("friend")
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .executes(ctx -> befriend(ctx, ctx.getSource().getPlayerOrException()))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> befriend(ctx, EntityArgument.getPlayer(ctx, "player"))))))
                .then(Commands.literal("unfriend")
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .executes(ctx -> {
                                    int count = 0;
                                    for (LivingEntity living : mobs(ctx)) {
                                        if (living instanceof Mob mob && MobFriends.isFriendMob(mob)) {
                                            MobFriends.unfriend(mob);
                                            count++;
                                        }
                                    }
                                    int finalCount = count;
                                    ctx.getSource().sendSuccess(() -> Component.literal(finalCount + " mob(s) are no longer anyone's friend."), true);
                                    return count;
                                })))

                // /beyondermob lock <targets> movement|attacks|facing|free_casts|unkillable|auto_refill|all [true|false]
                // /beyondermob unlock <targets>
                .then(Commands.literal("lock")
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .then(Commands.argument("what", StringArgumentType.word())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                                java.util.stream.Stream.concat(java.util.Arrays.stream(MobCommand.Lock.values()).map(lock -> lock.word),
                                                        java.util.stream.Stream.of("all")), builder))
                                        .executes(ctx -> lock(ctx, true))
                                        .then(Commands.argument("on", BoolArgumentType.bool())
                                                .executes(ctx -> lock(ctx, BoolArgumentType.getBool(ctx, "on")))))))
                .then(Commands.literal("unlock")
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .executes(ctx -> {
                                    int count = 0;
                                    for (LivingEntity living : mobs(ctx)) {
                                        if (living instanceof Mob mob) {
                                            MobCommand.unlockAll(mob);
                                            count++;
                                        }
                                    }
                                    int finalCount = count;
                                    ctx.getSource().sendSuccess(() -> Component.literal("Unlocked " + finalCount + " mob(s)."), true);
                                    return count;
                                })))

                // /beyondermob stats <targets> [true|false]
                .then(Commands.literal("stats")
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .executes(ctx -> stats(ctx, null))
                                .then(Commands.argument("on", BoolArgumentType.bool())
                                        .executes(ctx -> stats(ctx, BoolArgumentType.getBool(ctx, "on"))))))

                // /beyondermob menu <mob>
                .then(Commands.literal("menu")
                        .then(Commands.argument("mob", EntityArgument.entity())
                                .executes(ctx -> {
                                    if (!(EntityArgument.getEntity(ctx, "mob") instanceof Mob mob)) {
                                        ctx.getSource().sendFailure(Component.literal("Only a mob can be commanded."));
                                        return 0;
                                    }
                                    MobCommand.openMenu(ctx.getSource().getPlayerOrException(), mob);
                                    return 1;
                                })))

                // /beyondermob set <targets> "<Pathway>" <sequence>
                .then(Commands.literal("set")
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .then(Commands.argument("pathway_name", StringArgumentType.string())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                                SequenceCommands.PATHWAYS.stream().map(name -> "\"" + name + "\""), builder))
                                        .then(Commands.argument("sequence", IntegerArgumentType.integer(Beyonder.STRONGEST_SEQUENCE, Beyonder.WEAKEST_SEQUENCE))
                                                .executes(BeyonderMobCommands::set)))))

                // /beyondermob clear <targets>
                .then(Commands.literal("clear")
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .executes(ctx -> {
                                    List<LivingEntity> mobs = mobs(ctx);
                                    for (LivingEntity mob : mobs) BeyonderMobs.clear(mob);
                                    int count = mobs.size();
                                    ctx.getSource().sendSuccess(() -> Component.literal("Cleared " + count + " mob(s)."), true);
                                    return count;
                                })))

                // /beyondermob reroll <targets>
                .then(Commands.literal("reroll")
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .executes(ctx -> {
                                    List<LivingEntity> mobs = mobs(ctx);
                                    int became = 0;
                                    for (LivingEntity mob : mobs) {
                                        if (BeyonderMobs.reroll(mob)) became++;
                                    }
                                    int count = mobs.size();
                                    int finalBecame = became;
                                    ctx.getSource().sendSuccess(() -> Component.literal("Rolled " + count + " mob(s): "
                                            + finalBecame + " became Beyonders."), true);
                                    return became;
                                })))

                // /beyondermob target <mobs> <target>   /beyondermob target <mobs> clear
                .then(Commands.literal("target")
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .then(Commands.literal("clear")
                                        .executes(ctx -> {
                                            int count = 0;
                                            for (LivingEntity living : mobs(ctx)) {
                                                if (living instanceof Mob mob && MobCommand.setTarget(mob, null)) count++;
                                            }
                                            int finalCount = count;
                                            ctx.getSource().sendSuccess(() -> Component.literal("Cleared the target of " + finalCount + " mob(s)."), true);
                                            return count;
                                        }))
                                .then(Commands.argument("target", EntityArgument.entity())
                                        .executes(ctx -> {
                                            if (!(EntityArgument.getEntity(ctx, "target") instanceof LivingEntity target)) {
                                                ctx.getSource().sendFailure(Component.literal("Only a living creature can be a target."));
                                                return 0;
                                            }
                                            int count = 0;
                                            for (LivingEntity living : mobs(ctx)) {
                                                if (living instanceof Mob mob && MobCommand.setTarget(mob, target)) count++;
                                            }
                                            int finalCount = count;
                                            ctx.getSource().sendSuccess(() -> Component.literal(finalCount + " mob(s) now target ")
                                                    .append(target.getDisplayName()), true);
                                            return count;
                                        }))))

                // /beyondermob friends   (the Friends list key opens it too, for anyone)
                .then(Commands.literal("friends")
                        .executes(ctx -> {
                            MobCommand.openFriends(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))

                // /beyondermob friendlimit [n]   (saved in the common config)
                .then(Commands.literal("friendlimit")
                        .executes(ctx -> {
                            ctx.getSource().sendSuccess(() -> Component.literal("A player can have " + MobFriends.MAX_FRIENDS + " friends around at once."), false);
                            return MobFriends.MAX_FRIENDS;
                        })
                        .then(Commands.argument("limit", IntegerArgumentType.integer(1, 100))
                                .executes(ctx -> {
                                    int limit = IntegerArgumentType.getInteger(ctx, "limit");
                                    net.lukario.circleofinevitability.Config.setBeyonderMobFriendLimit(limit);
                                    ctx.getSource().sendSuccess(() -> Component.literal("A player can have " + limit + " friends around at once now."), true);
                                    return limit;
                                })))

                // /beyondermob repeat <mob> "<ability>" [target] [seconds]   /beyondermob repeat <mob> stop
                .then(Commands.literal("repeat")
                        .then(Commands.argument("mob", EntityArgument.entity())
                                .then(Commands.literal("stop")
                                        .executes(ctx -> {
                                            if (EntityArgument.getEntity(ctx, "mob") instanceof Mob mob) MobCommand.stopRepeat(mob);
                                            ctx.getSource().sendSuccess(() -> Component.literal("It repeats nothing now."), true);
                                            return 1;
                                        }))
                                .then(Commands.argument("ability", StringArgumentType.string())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                                MobAbilities.all().stream().map(ability -> "\"" + ability.id() + "\""), builder))
                                        .executes(ctx -> repeat(ctx, null, 0))
                                        .then(Commands.argument("target", EntityArgument.entity())
                                                .executes(ctx -> repeat(ctx, EntityArgument.getEntity(ctx, "target"), 0))
                                                .then(Commands.argument("seconds", com.mojang.brigadier.arguments.FloatArgumentType.floatArg(0.05f, 600f))
                                                        .executes(ctx -> repeat(ctx, EntityArgument.getEntity(ctx, "target"),
                                                                Math.round(com.mojang.brigadier.arguments.FloatArgumentType.getFloat(ctx, "seconds") * 20))))))))

                // /beyondermob cast <mob> "<ability>" [target]
                .then(Commands.literal("cast")
                        .then(Commands.argument("mob", EntityArgument.entity())
                                .then(Commands.argument("ability", StringArgumentType.string())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                                MobAbilities.all().stream().map(ability -> "\"" + ability.id() + "\""), builder))
                                        .executes(ctx -> cast(ctx, null))
                                        .then(Commands.argument("target", EntityArgument.entity())
                                                .executes(ctx -> cast(ctx, EntityArgument.getEntity(ctx, "target")))))))

                // /beyondermob info <target>
                .then(Commands.literal("info")
                        .then(Commands.argument("target", EntityArgument.entity())
                                .executes(ctx -> {
                                    Entity entity = EntityArgument.getEntity(ctx, "target");
                                    if (!(entity instanceof LivingEntity living)) {
                                        ctx.getSource().sendFailure(Component.literal("That is not a living creature."));
                                        return 0;
                                    }
                                    ctx.getSource().sendSuccess(() -> info(living), false);
                                    return 1;
                                })))
        );
    }

    /** What else a summon is: a friend of whoever ran it, or a dummy (every lock on, facing whoever ran it). */
    private enum Extra { NONE, FRIEND, DUMMY }

    private static int summon(CommandContext<CommandSourceStack> ctx, Vec3 at, int count) {
        return summon(ctx, at, count, Extra.NONE);
    }

    private static int summon(CommandContext<CommandSourceStack> ctx, Vec3 at, int count, Extra extra) {
        CommandSourceStack source = ctx.getSource();
        Identifier id = IdentifierArgument.getId(ctx, "entity");
        String pathway = net.lukario.circleofinevitability.blasphemy_slate.beyonder.PathwayNames.current(StringArgumentType.getString(ctx, "pathway_name"));
        int sequence = IntegerArgumentType.getInteger(ctx, "sequence");
        if (!BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {      // getValue would quietly give a pig
            source.sendFailure(Component.literal("No mob is called \"" + id + "\"."));
            return 0;
        }
        if (!SequenceCommands.PATHWAYS.contains(pathway)) {
            source.sendFailure(Component.literal("No Pathway is called \"" + pathway + "\"."));
            return 0;
        }
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(id);
        ServerLevel sl = source.getLevel();
        int made = 0;
        LivingEntity last = null;
        for (int i = 0; i < count; i++) {
            LivingEntity mob = BeyonderMobs.summon(sl, type, at, pathway, sequence);
            if (mob == null) break;                                  // the same type fails the same way every time
            if (mob instanceof Mob summoned && extra == Extra.FRIEND) {
                if (!(source.getEntity() instanceof Player player) || !MobFriends.befriend(summoned, player)) {
                    source.sendFailure(Component.literal("It could not befriend you (run it as a player, with fewer than "
                            + MobFriends.MAX_FRIENDS + " friends around)."));
                }
            }
            if (mob instanceof Mob summoned && extra == Extra.DUMMY) {
                for (MobCommand.Lock lock : MobCommand.Lock.values()) if (lock.dummy) MobCommand.lock(summoned, lock, true, source.getEntity());
                MobStats.show(summoned, true);
            }
            last = mob;
            made++;
        }
        if (made == 0) {
            source.sendFailure(Component.literal("Could not summon \"" + id + "\" as a Beyonder there (it must be a living mob, not a player)."));
            return 0;
        }
        int finalMade = made;
        Component name = last.getDisplayName();
        source.sendSuccess(() -> finalMade == 1
                ? Component.literal("Summoned ").append(name)
                : Component.literal("Summoned " + finalMade + " x ").append(name), true);
        return made;
    }

    /**
     * Makes the mob cast that ability now, whatever its spirituality and cooldowns say (MobCasting.forceCast). Its
     * target: the one given, else what it is fighting, else whoever ran the command.
     */
    /** The ability named by the "ability" argument (its id, or its name among the mob's Pathway), or null (told). */
    private static MobAbility abilityArg(CommandContext<CommandSourceStack> ctx, Mob mob) {
        String id = StringArgumentType.getString(ctx, "ability");
        MobAbility ability = MobAbilities.byId(id);
        if (ability == null) {
            for (MobAbility one : MobAbilities.of(BeyonderMobs.pathway(mob))) {
                if (one.name().equalsIgnoreCase(id)) ability = one;                 // its name will do too
            }
        }
        if (ability == null) {
            ctx.getSource().sendFailure(Component.literal("No mob ability is called \"" + id + "\" (use an id such as \"Justiciar/1\")."));
        }
        return ability;
    }

    /** /beyondermob repeat: target given, else whoever ran it. every: ticks (0 = the mob's current choice). */
    private static int repeat(CommandContext<CommandSourceStack> ctx, Entity given, int every) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        if (!(EntityArgument.getEntity(ctx, "mob") instanceof Mob mob)) {
            source.sendFailure(Component.literal("Only a mob can cast this way."));
            return 0;
        }
        MobAbility ability = abilityArg(ctx, mob);
        if (ability == null) return 0;
        LivingEntity target = given instanceof LivingEntity living ? living
                : source.getEntity() instanceof LivingEntity runner && runner != mob ? runner : null;
        int ticks = every > 0 ? every : MobCommand.repeatEvery(mob);
        MobCommand.repeat(mob, ability, target, ticks);
        source.sendSuccess(() -> Component.literal(mob.getDisplayName().getString() + " casts " + ability.name()
                + " every " + MobStats.secs(ticks) + "."), true);
        return 1;
    }

    private static int cast(CommandContext<CommandSourceStack> ctx, Entity given) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        Entity entity = EntityArgument.getEntity(ctx, "mob");
        if (!(entity instanceof Mob mob)) {
            source.sendFailure(Component.literal("Only a mob can cast this way."));
            return 0;
        }
        MobAbility ability = abilityArg(ctx, mob);
        if (ability == null) return 0;
        LivingEntity target = given instanceof LivingEntity living ? living : MobSpells.fightTarget(mob);
        if (target == null && source.getEntity() instanceof LivingEntity runner && runner != mob) target = runner;
        MobCasting.Refusal why = MobCasting.forceCast(mob, ability, target, source.getLevel());
        if (why != MobCasting.Refusal.NONE) {
            source.sendFailure(Component.literal(ability.name() + " was not cast: "
                    + (why == null ? "it refused (nothing to aim at, no room, or it failed: see the log)" : why.words()) + "."));
            return 0;
        }
        MobAbility cast = ability;
        source.sendSuccess(() -> Component.literal("Cast " + cast.name() + "."), false);
        return 1;
    }

    private static int befriend(CommandContext<CommandSourceStack> ctx, Player player) throws CommandSyntaxException {
        int made = 0, refused = 0;
        for (LivingEntity living : mobs(ctx)) {
            if (living instanceof Mob mob && MobFriends.befriend(mob, player)) made++;
            else refused++;
        }
        int finalMade = made, finalRefused = refused;
        if (made == 0) {
            ctx.getSource().sendFailure(Component.literal("No mob befriended " + player.getName().getString()
                    + " (another player's friend already, or they have " + MobFriends.MAX_FRIENDS + " friends around)."));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.literal(finalMade + " mob(s) added " + player.getName().getString() + " as a friend"
                + (finalRefused > 0 ? " (" + finalRefused + " refused)" : "") + ". Sneak + right-click one with an empty hand to command it."), true);
        return made;
    }

    /** on == null: each one flips. */
    private static int stats(CommandContext<CommandSourceStack> ctx, Boolean on) throws CommandSyntaxException {
        int count = 0;
        for (LivingEntity living : mobs(ctx)) {
            if (!(living instanceof Mob mob)) continue;
            MobStats.show(mob, on == null ? !MobStats.shown(mob) : on);
            count++;
        }
        int finalCount = count;
        ctx.getSource().sendSuccess(() -> Component.literal("Stats " + (on == null ? "flipped" : on ? "shown" : "hidden") + " on " + finalCount + " mob(s)."), true);
        return count;
    }

    private static int lock(CommandContext<CommandSourceStack> ctx, boolean on) throws CommandSyntaxException {
        String what = StringArgumentType.getString(ctx, "what").toLowerCase(java.util.Locale.ROOT);
        List<MobCommand.Lock> locks = new java.util.ArrayList<>();
        if (what.equals("all")) {
            for (MobCommand.Lock lock : MobCommand.Lock.values()) if (lock.dummy) locks.add(lock);
        } else if (MobCommand.Lock.byWord(what) != null) {
            locks.add(MobCommand.Lock.byWord(what));
        } else {
            List<String> words = new java.util.ArrayList<>();
            for (MobCommand.Lock lock : MobCommand.Lock.values()) words.add(lock.word);
            ctx.getSource().sendFailure(Component.literal("Lock " + String.join(", ", words) + " or all."));
            return 0;
        }
        int count = 0;
        for (LivingEntity living : mobs(ctx)) {
            if (!(living instanceof Mob mob)) continue;
            for (MobCommand.Lock lock : locks) MobCommand.lock(mob, lock, on, ctx.getSource().getEntity());
            count++;
        }
        int finalCount = count;
        ctx.getSource().sendSuccess(() -> Component.literal((on ? "Locked " : "Unlocked ") + what + " on " + finalCount + " mob(s)."), true);
        return count;
    }

    /** "zombie" for minecraft:zombie, the full id for any other mod's mob. */
    private static String shortId(Identifier id) {
        return "minecraft".equals(id.getNamespace()) ? id.getPath() : id.toString();
    }

    private static int set(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        String pathway = net.lukario.circleofinevitability.blasphemy_slate.beyonder.PathwayNames.current(StringArgumentType.getString(ctx, "pathway_name"));
        int sequence = IntegerArgumentType.getInteger(ctx, "sequence");
        if (!SequenceCommands.PATHWAYS.contains(pathway)) {
            ctx.getSource().sendFailure(Component.literal("No Pathway is called \"" + pathway + "\"."));
            return 0;
        }
        int made = 0;
        for (LivingEntity mob : mobs(ctx)) {
            if (BeyonderMobs.make(mob, pathway, sequence)) made++;
        }
        int finalMade = made;
        ctx.getSource().sendSuccess(() -> Component.literal("Made " + finalMade + " mob(s) Beyonders of " + pathway
                + " at Sequence " + sequence + "."), true);
        return made;
    }

    /** The living, non-player targets. */
    private static List<LivingEntity> mobs(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        List<LivingEntity> mobs = new ArrayList<>();
        for (Entity entity : EntityArgument.getEntities(ctx, "targets")) {
            if (entity instanceof LivingEntity living && !(entity instanceof Player)) mobs.add(living);
        }
        return mobs;
    }

    private static Component info(LivingEntity entity) {
        String name = entity.getType().getDescription().getString();
        if (!Beyonders.isBeyonder(entity)) return Component.literal(name + " is no Beyonder.");
        List<String> takeable = new ArrayList<>();
        for (PathwayAbilities.Ability ability : Beyonders.takeableFrom(entity)) takeable.add(ability.name());
        StringBuilder text = new StringBuilder(name + ": " + Beyonders.describe(entity) + ". Can be taken: "
                + (takeable.isEmpty() ? "nothing" : String.join(", ", takeable)) + ".");
        if (entity instanceof Mob mob && BeyonderMobs.isBeyonder(mob)) {
            text.append("\nSpirituality: ").append(Math.round(MobSpirituality.get(mob))).append(" / ")
                    .append(Math.round(MobSpirituality.max(mob))).append(". Casts: ");
            List<String> casts = new ArrayList<>();
            for (MobAbility ability : MobAbilities.knownBy(mob)) {
                MobCasting.Refusal why = MobCasting.whyNot(mob, ability);
                casts.add(ability.name() + " (" + Math.round(ability.cost()) + ", " + why.words() + ")");
            }
            text.append(casts.isEmpty() ? "nothing yet for its Pathway and Sequence" : String.join(", ", casts)).append('.');
        }
        return Component.literal(text.toString());
    }
}

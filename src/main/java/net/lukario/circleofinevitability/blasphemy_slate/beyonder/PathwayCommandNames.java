package net.lukario.circleofinevitability.blasphemy_slate.beyonder;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The commands that show a Pathway's looks, under the Pathway's name of today: /sunfx is /whitefx, /planeswalkerfx is /starsfx.
 * The names from before 2026-12-23 (see {@link PathwayNames}) go on working. A new pair is one line in NAMES:
 *
 *   {"the command as its class registers it", "the name to offer beside it"}
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class PathwayCommandNames {

    private static final String[][] NAMES = {
            {"abominationfx", "chainedfx"},
            {"angelofredemptionfx", "eternalaeonfx"},
            {"beautyfx", "moonfx"},
            {"conquerorfx", "redpriestfx"},
            {"filthyfx", "abyssfx"},
            {"decayfx", "lefthandofdecayfx"},
            {"illuminatorfx", "paragonfx"},
            {"knowledgefx", "hermitfx"},
            {"observerfx", "sublunaryfx"},
            {"paleemperorfx", "deathfx"},
            {"abolitionfx", "dukeofentropyfx"},
            {"stardragonfx", "condenserfx"},
            {"stardragonpassive", "condenserpassive"},
            {"thunderfx", "tyrantfx"},
            {"naturefx", "motherfx"},
            {"orderfx", "justiciarfx"},
            {"knightfx", "servantofconcealmentfx"},
            {"whitefx", "sunfx"},
            {"handfx", "twilightgiantfx"},
            {"starsfx", "planeswalkerfx"}
    };

    private PathwayCommandNames() {}

    /** Last, so that every command it points at is there. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        for (String[] name : NAMES) {
            CommandNode<CommandSourceStack> old = dispatcher.getRoot().getChild(name[0]);
            if (old == null || dispatcher.getRoot().getChild(name[1]) != null) continue;
            dispatcher.register(Commands.literal(name[1]).requires(old.getRequirement())
                    .executes(old.getCommand())             // a redirect alone does not run a command that has no arguments
                    .redirect(old));
        }
    }
}

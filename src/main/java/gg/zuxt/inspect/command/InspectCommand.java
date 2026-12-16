
package gg.zuxt.inspect.command;

import gg.zuxt.inspect.config.InspectConfigScreen;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;

public final class InspectCommand {

    private static final Minecraft mc = Minecraft.getInstance();

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(
                        ClientCommands.literal("inspectanimation")
                                .executes(context -> openSettings(context.getSource()))
                )
        );
    }

    private static int openSettings(FabricClientCommandSource source) {
        mc.execute(() -> mc.gui.setScreen(new InspectConfigScreen(null)));
        return 1;
    }
}

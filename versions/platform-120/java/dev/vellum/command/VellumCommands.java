package dev.vellum.command;

import com.mojang.brigadier.CommandDispatcher;
import dev.vellum.VellumConfig;
import dev.vellum.catalog.Catalog;
import dev.vellum.data.DiscoveryStore;
import dev.vellum.ui.BookScreen;
import dev.vellum.ui.model.BookModel;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** {@code /vellum} client command: open, check progress, reset, toggle notifications. */
public final class VellumCommands {

    private VellumCommands() {
    }

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register(VellumCommands::build);
    }

    private static void build(CommandDispatcher<FabricClientCommandSource> dispatcher,
                              net.minecraft.commands.CommandBuildContext context) {
        dispatcher.register(ClientCommandManager.literal("vellum")
                .executes(ctx -> {
                    Minecraft client = Minecraft.getInstance();
                    client.setScreen(new BookScreen());
                    return 1;
                })
                .then(ClientCommandManager.literal("progress").executes(ctx -> {
                    BookModel model = Catalog.model();
                    int found = model.found(DiscoveryStore.get());
                    int total = Math.max(1, model.total());
                    double percent = 100.0 * found / total;
                    ctx.getSource().sendFeedback(Component.literal(String.format(java.util.Locale.ROOT,
                            "Vellum: %d of %d entries recorded (%.1f%%).", found, total, percent)));
                    return found;
                }))
                .then(ClientCommandManager.literal("reset").executes(ctx -> {
                    DiscoveryStore.get().reset();
                    ctx.getSource().sendFeedback(Component.literal("Vellum: the ledger is empty again."));
                    return 1;
                }))
                .then(ClientCommandManager.literal("toast")
                        .then(ClientCommandManager.literal("on").executes(ctx -> toggleToast(ctx.getSource(), true)))
                        .then(ClientCommandManager.literal("off").executes(ctx -> toggleToast(ctx.getSource(), false))))
                .then(ClientCommandManager.literal("sound")
                        .then(ClientCommandManager.literal("on").executes(ctx -> toggleSound(ctx.getSource(), true)))
                        .then(ClientCommandManager.literal("off").executes(ctx -> toggleSound(ctx.getSource(), false)))));
    }

    private static int toggleToast(FabricClientCommandSource source, boolean on) {
        VellumConfig.get().toastEnabled = on;
        VellumConfig.get().save();
        source.sendFeedback(Component.literal("Vellum: discovery toast " + (on ? "on" : "off") + "."));
        return 1;
    }

    private static int toggleSound(FabricClientCommandSource source, boolean on) {
        VellumConfig.get().soundEnabled = on;
        VellumConfig.get().save();
        source.sendFeedback(Component.literal("Vellum: sound " + (on ? "on" : "off") + "."));
        return 1;
    }
}

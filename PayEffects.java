package de.payeffects;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class PayEffects implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Config.load();

        // Nur System-Nachrichten vom Server, kein Spieler-Chat (gegen Fakes).
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !Config.INSTANCE.enabled) return;
            PayParser.Payment p = PayParser.parse(message.getString(), Config.INSTANCE.patterns);
            if (p != null) Animations.start(p.name(), p.amount());
        });

        HudElementRegistry.addLast(Identifier.of("payeffects", "animation"),
            (context, tickCounter) -> Animations.render(context));

        // Testen ohne echtes Geld: /paytest 100b
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
            dispatcher.register(ClientCommandManager.literal("paytest")
                .then(ClientCommandManager.argument("betrag", StringArgumentType.word())
                    .executes(ctx -> {
                        double amount = PayParser.parseAmount(StringArgumentType.getString(ctx, "betrag"));
                        if (Config.INSTANCE.tier(amount) == 0) {
                            ctx.getSource().sendFeedback(Text.literal("Kein Effekt (unter dem Minimum oder ungültig)."));
                        } else {
                            Animations.start("Testspieler", amount);
                        }
                        return 1;
                    }))));
    }
}

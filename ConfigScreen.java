package de.payeffects;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.function.Consumer;
import java.util.function.Supplier;

public class ConfigScreen extends Screen {
    private final Screen parent;

    public ConfigScreen(Screen parent) {
        super(Text.literal("Pay Effects Einstellungen"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        Config c = Config.INSTANCE;
        int left = width / 2 - 155;
        int right = width / 2 + 5;
        toggle(left, 32, "Mod", () -> c.enabled, v -> c.enabled = v);
        toggle(right, 32, "Sounds", () -> c.sounds, v -> c.sounds = v);
        toggle(left, 54, "Blitzlicht", () -> c.flash, v -> c.flash = v);
        toggle(right, 54, "Wackeln", () -> c.shake, v -> c.shake = v);
        amount(left, 80, "Funken ab", () -> c.sparkleFrom, v -> c.sparkleFrom = v, 100e6, 250e6, 500e6);
        amount(right, 80, "Feuerwerk ab", () -> c.fireworkFrom, v -> c.fireworkFrom = v, 1e9, 2e9, 5e9);
        amount(left, 102, "Blitz ab", () -> c.lightningFrom, v -> c.lightningFrom = v, 10e9, 25e9, 50e9);
        amount(right, 102, "Atombombe ab", () -> c.nukeFrom, v -> c.nukeFrom = v, 100e9, 250e9, 500e9);

        String[] names = {"Test Funken", "Test Feuerwerk", "Test Blitz", "Test Bombe"};
        for (int i = 0; i < 4; i++) {
            int tier = i;
            addDrawableChild(ButtonWidget.builder(Text.literal(names[i]), b -> {
                double[] values = {c.sparkleFrom, c.fireworkFrom, c.lightningFrom, c.nukeFrom};
                Config.save();
                client.setScreen(null); // Menue zu, damit man den Effekt sieht
                Animations.start("Testspieler", values[tier]);
            }).dimensions(i % 2 == 0 ? left : right, 128 + (i / 2) * 22, 150, 20).build());
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Fertig"), b -> close())
            .dimensions(width / 2 - 75, 178, 150, 20).build());
    }

    private void toggle(int x, int y, String label, Supplier<Boolean> get, Consumer<Boolean> set) {
        Supplier<Text> text = () -> Text.literal(label + ": " + (get.get() ? "AN" : "AUS"));
        addDrawableChild(ButtonWidget.builder(text.get(), b -> {
            set.accept(!get.get());
            b.setMessage(text.get());
        }).dimensions(x, y, 150, 20).build());
    }

    private void amount(int x, int y, String label, Supplier<Double> get, Consumer<Double> set, double... options) {
        Supplier<Text> text = () -> Text.literal(label + ": " + PayParser.format(get.get()));
        addDrawableChild(ButtonWidget.builder(text.get(), b -> {
            int next = 0;
            for (int i = 0; i < options.length; i++) {
                if (options[i] == get.get()) next = (i + 1) % options.length;
            }
            set.accept(options[next]);
            b.setMessage(text.get());
        }).dimensions(x, y, 150, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 14, 0xFFFFFFFF);
    }

    @Override
    public void close() {
        Config.save();
        client.setScreen(parent);
    }
}

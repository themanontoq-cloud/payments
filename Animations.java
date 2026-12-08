package de.payeffects;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Util;

import java.util.ArrayDeque;
import java.util.Random;

/** Alle Effekte werden direkt auf den Bildschirm gezeichnet (nur du siehst sie). */
public final class Animations {
    private record Effect(String name, double amount, int tier) {}

    private static final ArrayDeque<Effect> QUEUE = new ArrayDeque<>();
    private static Effect current;
    private static long start;
    private static int soundStep;

    public static void start(String name, double amount) {
        int tier = Config.INSTANCE.tier(amount);
        if (tier > 0 && QUEUE.size() < 10) QUEUE.add(new Effect(name, amount, tier));
    }

    public static void render(DrawContext ctx) {
        if (current == null) {
            current = QUEUE.poll();
            if (current == null) return;
            start = Util.getMeasuringTimeMs();
            soundStep = 0;
        }
        float t = (Util.getMeasuringTimeMs() - start) / 1000f;
        float length = switch (current.tier) { case 1 -> 2f; case 2 -> 3.5f; case 3 -> 3.5f; default -> 7f; };
        if (t >= length) { current = null; return; }

        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();
        switch (current.tier) {
            case 1 -> sparkle(ctx, w, h, t);
            case 2 -> firework(ctx, w, h, t);
            case 3 -> lightning(ctx, w, h, t);
            default -> nuke(ctx, w, h, t);
        }
        label(ctx, w, h, t);
    }

    private static void sparkle(DrawContext ctx, int w, int h, float t) {
        if (soundStep == 0) { sound(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.4f); soundStep++; }
        Random r = new Random(1);
        for (int i = 0; i < 40; i++) {
            int x = r.nextInt(w);
            int y = (int) (h - t * h * (0.2f + r.nextFloat() * 0.35f));
            int s = 1 + r.nextInt(2);
            int color = argb(1 - t / 2f, 0xFFD83D);
            ctx.fill(x - s * 2, y, x + s * 2 + 1, y + 1, color);
            ctx.fill(x, y - s * 2, x + 1, y + s * 2 + 1, color);
        }
    }

    private static void firework(DrawContext ctx, int w, int h, float t) {
        int[] colors = {0xFF4D4D, 0x4DFF88, 0x4DB8FF, 0xFFD83D, 0xE066FF};
        if (soundStep < 5 && t > soundStep * 0.5f) { sound(SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, 1f); soundStep++; }
        Random r = new Random(7);
        for (int b = 0; b < 5; b++) {
            int cx = w / 8 + r.nextInt(w * 3 / 4);
            int cy = h / 8 + r.nextInt(h / 2);
            float age = t - b * 0.5f;
            if (age < 0 || age > 1.4f) continue;
            for (int i = 0; i < 50; i++) {
                double angle = i * Math.PI * 2 / 50;
                float speed = (i % 2 == 0 ? 60 : 35) * (1 - (float) Math.exp(-3 * age));
                int x = cx + (int) (Math.cos(angle) * speed);
                int y = cy + (int) (Math.sin(angle) * speed + 20 * age * age);
                ctx.fill(x, y, x + 3, y + 3, argb(1 - age / 1.4f, colors[b]));
            }
        }
    }

    private static void lightning(DrawContext ctx, int w, int h, float t) {
        if (soundStep < 3 && t > soundStep * 0.8f) { sound(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 1f); soundStep++; }
        int strike = (int) (t / 0.8f);
        float age = t - strike * 0.8f;
        if (strike > 2 || age > 0.45f) return;
        float alpha = 1 - age / 0.45f;
        if (Config.INSTANCE.flash) ctx.fill(0, 0, w, h, argb(alpha * 0.35f, 0xBFD9FF));
        Random r = new Random(strike * 31L + 3);
        int x = w / 5 + r.nextInt(w * 3 / 5);
        for (int y = 0; y < h * 3 / 4; y += 6) {
            int next = x + r.nextInt(21) - 10;
            ctx.fill(Math.min(x, next) - 2, y, Math.max(x, next) + 2, y + 6, argb(alpha * 0.5f, 0x66AAFF));
            ctx.fill(Math.min(x, next), y, Math.max(x, next) + 1, y + 6, argb(alpha, 0xFFFFFF));
            x = next;
        }
    }

    private static void nuke(DrawContext ctx, int w, int h, float t) {
        int cx = w / 2;
        int ground = h * 4 / 5;
        if (t < 1.5f) {
            // Bombe faellt
            if (soundStep == 0) { sound(SoundEvents.ENTITY_TNT_PRIMED, 0.6f); soundStep++; }
            int y = (int) (-30 + (ground + 10) * (t / 1.5f) * (t / 1.5f));
            ctx.fill(cx - 10, y - 18, cx + 11, y - 12, 0xFF2B2B2B);
            ctx.fill(cx - 3, y - 16, cx + 4, y - 8, 0xFF3A3A3A);
            circle(ctx, cx, y, 11, 0xFF3A3A3A);
            ctx.fill(cx - 11, y - 2, cx + 12, y + 2, 0xFFFFD83D);
            return;
        }
        if (soundStep == 1) {
            sound(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), 0.5f);
            sound(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 0.6f);
            soundStep++;
        }
        float e = t - 1.5f;
        float fade = Math.min(1f, (5.5f - e) / 1.5f);
        float grow = 1 - (float) Math.exp(-1.2f * e);
        float size = h / 240f;

        ctx.fill(0, 0, w, h, argb(0.3f * fade, 0xFF6A00));

        // Druckwelle am Boden
        int wave = (int) (e * w * 0.45f);
        ctx.fill(cx - wave, ground - 4, cx + wave, ground + 4, argb(Math.max(0, 0.8f - e * 0.35f), 0xFFF2CC));

        // Stamm
        int top = ground - (int) (grow * h * 0.5f);
        Random r = new Random(42);
        for (int y = ground; y > top; y -= 7) {
            int wobble = (int) (Math.sin(y * 0.15 + e * 6) * 3);
            circle(ctx, cx + wobble, y, (int) ((11 + r.nextInt(6)) * size), argb(fade * 0.9f, 0x8A4B2A));
            circle(ctx, cx - wobble, y, (int) (6 * size), argb(fade * 0.9f, 0xFF8C1A));
        }
        // Pilzkopf: aussen Rauch, innen Feuer
        int[] colors = {0x5A4038, 0xB5481F, 0xFF8C1A, 0xFFD83D};
        for (int layer = 0; layer < colors.length; layer++) {
            float spread = (1 - layer * 0.22f) * grow * 60 * size;
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI * 2 / 12 + e * 0.6;
                circle(ctx, cx + (int) (Math.cos(a) * spread), top + (int) (Math.sin(a) * spread * 0.4) - layer * 4,
                    (int) ((24 - layer * 4) * grow * size), argb(fade * 0.9f, colors[layer]));
            }
        }
        circle(ctx, cx, ground, (int) (30 * grow * size), argb(fade * 0.8f, 0xFFD83D));

        if (Config.INSTANCE.flash && e < 1f) ctx.fill(0, 0, w, h, argb(1 - e, 0xFFFFFF));
    }

    private static void label(DrawContext ctx, int w, int h, float t) {
        var font = MinecraftClient.getInstance().textRenderer;
        float scale = current.tier == 4 ? 3f : current.tier >= 2 ? 2f : 1.5f;
        int dx = 0;
        if (Config.INSTANCE.shake && current.tier == 4 && t > 1.5f && t < 3.5f) dx = (int) (Math.sin(t * 70) * 5);
        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(w / 2f + dx, h * 0.12f);
        m.scale(scale, scale);
        ctx.drawCenteredTextWithShadow(font, "+$" + PayParser.format(current.amount), 0, 0, 0xFF55FF55);
        ctx.drawCenteredTextWithShadow(font, "von " + current.name, 0, 11, 0xFFFFFFFF);
        m.popMatrix();
    }

    private static void circle(DrawContext ctx, int cx, int cy, int radius, int color) {
        for (int y = -radius; y <= radius; y += 2) {
            int half = (int) Math.sqrt(radius * radius - y * y);
            ctx.fill(cx - half, cy + y, cx + half, cy + y + 2, color);
        }
    }

    private static int argb(float alpha, int rgb) {
        return ((int) (Math.max(0, Math.min(1, alpha)) * 255) << 24) | rgb;
    }

    private static void sound(SoundEvent event, float pitch) {
        var player = MinecraftClient.getInstance().player;
        if (Config.INSTANCE.sounds && player != null) player.playSound(event, 1f, pitch);
    }
}

package com.enderdevelopment.stalker.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import com.enderdevelopment.stalker.StalkerNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Client: receives glitch packets and renders the glitch overlay with 'DIE'. */
public class StalkerClient implements ClientModInitializer {
    private static int glitchTicks;
    private static int glitchIntensity;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(StalkerNetworking.GlitchPayload.TYPE, (payload, context) -> {
            glitchIntensity = payload.intensity();
            glitchTicks = payload.durationTicks();
        });

        HudRenderCallback.EVENT.register((graphics, tickCounter) -> {
            if (glitchTicks <= 0) return;
            renderGlitch(graphics, glitchIntensity, glitchTicks);
        });
    }

    public static void renderGlitch(GuiGraphics gfx, int intensity, int ticks) {
        Minecraft mc = Minecraft.getInstance();
        int w = gfx.guiWidth();
        int h = gfx.guiHeight();
        long seed = ticks;
        java.util.Random rand = new java.util.Random(seed);

        int strength = Math.min(intensity, 5);
        float progress = Math.min(1.0F, ticks / 30.0F);

        // Red vignette pulses
        int alpha = (int) (90 * strength / 5.0F * (0.6F + 0.4F * (float) Math.sin(seed)));
        gfx.fill(0, 0, w, h, (alpha << 24) | 0x5A0000);

        // Horizontal glitch slices shifting the whole screen look
        for (int i = 0; i < strength * 6; i++) {
            int sliceY = rand.nextInt(h);
            int sliceH = 2 + rand.nextInt(14);
            int offset = rand.nextInt(2 * strength * 8) - strength * 8;
            gfx.fill(0, sliceY, w, sliceY + sliceH,
                    (rand.nextInt(40) << 24) | (rand.nextBoolean() ? 0x101010 : 0x301010));
            if (rand.nextBoolean()) {
                gfx.fill(offset, sliceY, w, sliceY + 1, 0x8800FF00);
                gfx.fill(-offset, sliceY, w, sliceY + 1, 0x88FF0000);
            }
        }

        // Scattered "DIE" text stamps
        for (int i = 0; i < strength; i++) {
            int x = rand.nextInt(Math.max(1, w - 40));
            int y = rand.nextInt(Math.max(1, h - 12));
            gfx.drawString(mc.font, "DIE", x, y, 0x8B0000, true);
        }

        // Big central DIE near the end of the glitch
        if (progress < 0.6F) {
            String text = "DIE";
            int tw = mc.font.width(text);
            int scale = 2 + strength / 2;
            int jx = (w - tw * scale) / 2 + (rand.nextInt(6) - 3);
            int jy = (h - 8 * scale) / 2 + (rand.nextInt(6) - 3);
            int color = 0xAA000000 | (0xFF0000 & (int) (0xFF * progress));
            for (int sy = 0; sy < scale; sy++) {
                for (int sx = 0; sx < scale; sx++) {
                    gfx.drawString(mc.font, text, jx + sx, jy + sy, color, true);
                }
            }
        }
    }
}

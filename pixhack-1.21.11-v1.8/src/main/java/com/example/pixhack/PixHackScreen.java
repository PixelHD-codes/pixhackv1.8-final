package com.example.pixhack;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class PixHackScreen extends Screen {
    public PixHackScreen() {
        super(Text.literal("PIX HACK v1.8"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int top = this.height / 2 - 134;
        int w = 240;
        int half = 118;

        boolean prem = PixHackClient.isPremiumUnlocked;

        // 1. PREMIUM X-RAY & RADAR
        this.addDrawableChild(ButtonWidget.builder(
            Text.literal(getVisualXrayLabel()),
            btn -> {
                PixHackClient.toggleVisualXray();
                btn.setMessage(Text.literal(getVisualXrayLabel()));
            }
        ).dimensions(cx - w / 2, top, w, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal(getRadarLabel()),
            btn -> {
                PixHackClient.toggleRadar();
                btn.setMessage(Text.literal(getRadarLabel()));
            }
        ).dimensions(cx - w / 2, top + 24, half, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal(prem
                ? "OP-Sucht Filter: " + (PixHackClient.opSuchtFilter ? "§bAN" : "§7AUS")
                : "§8[PREMIUM] Filter"),
            btn -> {
                if (!PixHackClient.isPremiumUnlocked) {
                    PixHackClient.notifyPremiumRequired("OP-Sucht Filter");
                    return;
                }
                PixHackClient.opSuchtFilter = !PixHackClient.opSuchtFilter;
                btn.setMessage(Text.literal("OP-Sucht Filter: " + (PixHackClient.opSuchtFilter ? "§bAN" : "§7AUS")));
            }
        ).dimensions(cx + 2, top + 24, half, 20).build());

        // 2. SMART KILLAURA + SHIELD BREAK
        int kaTop = top + 62;

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("KillAura: " + (PixHackClient.killAuraEnabled ? "§cAN" : "§7AUS")),
            btn -> {
                PixHackClient.killAuraEnabled = !PixHackClient.killAuraEnabled;
                btn.setMessage(Text.literal("KillAura: " + (PixHackClient.killAuraEnabled ? "§cAN" : "§7AUS")));
            }
        ).dimensions(cx - w / 2, kaTop, half, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("Smart-Stealth: " + (PixHackClient.smartAntiCheatMode ? "§aAN" : "§7AUS")),
            btn -> {
                PixHackClient.smartAntiCheatMode = !PixHackClient.smartAntiCheatMode;
                btn.setMessage(Text.literal("Smart-Stealth: " + (PixHackClient.smartAntiCheatMode ? "§aAN" : "§7AUS")));
            }
        ).dimensions(cx + 2, kaTop, half, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("ShieldBreak: " + (PixHackClient.autoShieldBreak ? "§6AN" : "§7AUS")),
            btn -> {
                PixHackClient.autoShieldBreak = !PixHackClient.autoShieldBreak;
                btn.setMessage(Text.literal("ShieldBreak: " + (PixHackClient.autoShieldBreak ? "§6AN" : "§7AUS")));
            }
        ).dimensions(cx - w / 2, kaTop + 24, half, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("Crit: §e" + PixHackClient.getCritModeLabel()),
            btn -> {
                PixHackClient.critMode = (PixHackClient.critMode + 1) % 3;
                btn.setMessage(Text.literal("Crit: §e" + PixHackClient.getCritModeLabel()));
            }
        ).dimensions(cx + 2, kaTop + 24, half, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("Reichweite: §a" + PixHackClient.KILLAURA_RANGES[PixHackClient.killAuraRangeIndex] + "m"),
            btn -> {
                PixHackClient.killAuraRangeIndex = (PixHackClient.killAuraRangeIndex + 1) % PixHackClient.KILLAURA_RANGES.length;
                btn.setMessage(Text.literal("Reichweite: §a" + PixHackClient.KILLAURA_RANGES[PixHackClient.killAuraRangeIndex] + "m"));
            }
        ).dimensions(cx - w / 2, kaTop + 48, half, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("Ziel: §b" + PixHackClient.getTargetModeLabel()),
            btn -> {
                PixHackClient.killAuraTargetMode = (PixHackClient.killAuraTargetMode + 1) % 3;
                btn.setMessage(Text.literal("Ziel: §b" + PixHackClient.getTargetModeLabel()));
            }
        ).dimensions(cx + 2, kaTop + 48, half, 20).build());

        // 3. FLIEGEN
        int flyTop = kaTop + 86;

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("Fliegen: " + (PixHackClient.flyEnabled ? "§aAN" : "§7AUS")),
            btn -> {
                PixHackClient.flyEnabled = !PixHackClient.flyEnabled;
                btn.setMessage(Text.literal("Fliegen: " + (PixHackClient.flyEnabled ? "§aAN" : "§7AUS")));
            }
        ).dimensions(cx - w / 2, flyTop, half, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("Modus: §b" + PixHackClient.getFlyModeLabel()),
            btn -> {
                PixHackClient.cycleFlyMode();
                btn.setMessage(Text.literal("Modus: §b" + PixHackClient.getFlyModeLabel()));
            }
        ).dimensions(cx + 2, flyTop, half, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("Tempo: §e" + PixHackClient.getFlySpeedLabel()),
            btn -> {
                PixHackClient.flySpeedIndex = (PixHackClient.flySpeedIndex + 1) % 3;
                btn.setMessage(Text.literal("Tempo: §e" + PixHackClient.getFlySpeedLabel()));
            }
        ).dimensions(cx - w / 2, flyTop + 24, half, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("NoFall: " + (PixHackClient.flyNoFall ? "§aAN" : "§7AUS")),
            btn -> {
                PixHackClient.flyNoFall = !PixHackClient.flyNoFall;
                btn.setMessage(Text.literal("NoFall: " + (PixHackClient.flyNoFall ? "§aAN" : "§7AUS")));
            }
        ).dimensions(cx + 2, flyTop + 24, half, 20).build());
    }

    private static String getVisualXrayLabel() {
        if (!PixHackClient.isPremiumUnlocked) {
            return "§6[PREMIUM] §7Visual X-Ray [X] (Gesperrt)";
        }
        return "Visual X-Ray [X]: " + (PixHackClient.visualXrayEnabled ? "§bAN" : "§7AUS");
    }

    private static String getRadarLabel() {
        if (!PixHackClient.isPremiumUnlocked) {
            return "§6[PREMIUM] §7Radar";
        }
        return "Radar (48m): " + (PixHackClient.radarEnabled ? "§dAN" : "§7AUS");
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0x88000000);
        int cx = this.width / 2;
        int top = this.height / 2 - 156;

        context.fill(cx - 134, top, cx + 134, top + 266, 0xDD12081F);
        context.drawStrokedRectangle(cx - 134, top, 268, 266, PixHackClient.isPremiumUnlocked ? 0xFFFFAA00 : 0xFFB84DFF);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int cx = this.width / 2;
        int top = this.height / 2 - 156;

        String status = PixHackClient.isPremiumUnlocked ? "§6PREMIUM" : "§7FREE";
        context.drawCenteredTextWithShadow(this.textRenderer, "§5§lPIX §d§lHACK §7v1.8 [" + status + "§7]", cx, top + 6, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(this.textRenderer, "§6--- Premium X-Ray & 48m Radar ---", cx, top + 16, 0xFFFFAA00);
        context.drawCenteredTextWithShadow(this.textRenderer, "§c--- Smart KillAura & ShieldBreak ---", cx, top + 72, 0xFFFF5555);
        context.drawCenteredTextWithShadow(this.textRenderer, "§a--- Fliegen (Ultra-Stealth = Premium) ---", cx, top + 158, 0xFF55FF55);

        context.drawCenteredTextWithShadow(this.textRenderer, "§dMinigames: §e/status §7| §e/play swordking", cx, top + 240, 0xFFDDDDDD);
        if (!PixHackClient.isPremiumUnlocked) {
            context.drawCenteredTextWithShadow(this.textRenderer, "§7Premium: §e/code <CODE>", cx, top + 252, 0xFFAAAAAA);
        } else {
            context.drawCenteredTextWithShadow(this.textRenderer, "§aPremium aktiv!", cx, top + 252, 0xFF55FF55);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}

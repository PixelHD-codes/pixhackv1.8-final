package com.example.pixhack;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public class PixHackMinigames {
    private static final String PREFIX = "[PH:";

    // Bekannte PixHack-Spieler auf dem aktuellen Server (kleingeschrieben -> Anzeigename)
    private static final Map<String, String> PIXHACK_USERS = new HashMap<>();
    // Bereitschaft fuer /play: "YES", "NO", "NONE"
    private static final Map<String, String> PLAY_READY = new HashMap<>();

    // Eigenes Ready-Flag
    private static String selfPlayState = "NONE";

    // Timer fuer verzoegete Antworten & Status-Anzeige
    private static int pendingPongTicks = -1;
    private static int pendingStatusPrintTicks = -1;

    // --- SWORDKING 1.21.11 MINIGAME STATE ---
    public static boolean swordKingActive = false;
    private static final Map<String, Integer> SWORDKING_LEVELS = new HashMap<>();
    private static final Set<String> SWORDKING_PARTICIPANTS = new HashSet<>();

    public static final String[] SWORD_TIERS = {
        "§fHolzschwert",
        "§7Steinschwert",
        "§eGoldschwert",
        "§fEisenschwert",
        "§bDiamantschwert",
        "§5Netheritschwert",
        "§8Obsidian Blade",
        "§4Blood Ruby Sword",
        "§cDragonsteel Blade",
        "§dAstral Sword",
        "§6§lKing Blade"
    };

    // Passende /give Befehle (funktionieren automatisch, falls Spieler OP auf privatem Server hat)
    private static final String[] SWORD_GIVE_COMMANDS = {
        "give @s minecraft:wooden_sword 1",
        "give @s minecraft:stone_sword 1",
        "give @s minecraft:golden_sword 1",
        "give @s minecraft:iron_sword 1",
        "give @s minecraft:diamond_sword 1",
        "give @s minecraft:netherite_sword 1",
        "give @s minecraft:netherite_sword[minecraft:custom_name='\"Obsidian Blade\"',minecraft:enchantments={levels:{'minecraft:sharpness':2}}] 1",
        "give @s minecraft:netherite_sword[minecraft:custom_name='\"Blood Ruby Sword\"',minecraft:enchantments={levels:{'minecraft:sharpness':3,'minecraft:fire_aspect':1}}] 1",
        "give @s minecraft:netherite_sword[minecraft:custom_name='\"Dragonsteel Blade\"',minecraft:enchantments={levels:{'minecraft:sharpness':4,'minecraft:knockback':1}}] 1",
        "give @s minecraft:netherite_sword[minecraft:custom_name='\"Astral Sword\"',minecraft:enchantments={levels:{'minecraft:sharpness':5,'minecraft:sweeping_edge':2}}] 1",
        "give @s minecraft:netherite_sword[minecraft:custom_name='\"King Blade\"',minecraft:enchantments={levels:{'minecraft:sharpness':6,'minecraft:fire_aspect':2,'minecraft:unbreaking':3}}] 1"
    };

    public static void init() {
        // 1. Eingehende Spieler-Chatnachrichten pruefen & PixHack-Protokoll verbergen
        ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signedMessage, sender, params, timestamp) -> {
            return handleIncomingText(message.getString());
        });

        // 2. Eingehende Server-/Systemnachrichten pruefen (PaperMC Chat-Plugins + Death Messages fuer SwordKing)
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            if (overlay) return true;
            return handleIncomingText(message.getString());
        });
    }

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null) {
            // Reset bei Server-Wechsel / Disconnect
            PIXHACK_USERS.clear();
            PLAY_READY.clear();
            SWORDKING_LEVELS.clear();
            SWORDKING_PARTICIPANTS.clear();
            swordKingActive = false;
            pendingPongTicks = -1;
            pendingStatusPrintTicks = -1;
            return;
        }

        // Eigene Identitaet immer als PixHack-Nutzer registrieren
        String selfName = player.getName().getString();
        String selfKey = selfName.toLowerCase(Locale.ROOT);
        PIXHACK_USERS.put(selfKey, selfName);
        PLAY_READY.put(selfKey, selfPlayState);

        // Verzoegerte PONG-Antwort (verhindert Spam-Kick auf PaperMC)
        if (pendingPongTicks > 0) {
            pendingPongTicks--;
        } else if (pendingPongTicks == 0) {
            pendingPongTicks = -1;
            sendProtocol(player, "PONG:" + selfName + ":" + selfPlayState);
        }

        // Verzoegerte /status Ausgabe (nachdem Freunde auf PING geantwortet haben)
        if (pendingStatusPrintTicks > 0) {
            pendingStatusPrintTicks--;
        } else if (pendingStatusPrintTicks == 0) {
            pendingStatusPrintTicks = -1;
            printStatusList(client);
        }
    }

    // =====================================================
    // BEFEHLE: /status, /play yes|no|status|swordking|stop
    // =====================================================
    public static void requestStatus() {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null) return;

        String selfName = player.getName().getString();
        PIXHACK_USERS.put(selfName.toLowerCase(Locale.ROOT), selfName);
        PLAY_READY.put(selfName.toLowerCase(Locale.ROOT), selfPlayState);

        sendProtocol(player, "PING:" + selfName + ":" + selfPlayState);
        player.sendMessage(Text.literal("§5[PixHack] §7Pruefe Online-Spieler auf PixHack..."), false);
        pendingStatusPrintTicks = 25; // ~1,25 Sekunden auf PONGs warten
    }

    private static void printStatusList(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        ClientPlayNetworkHandler handler = client.getNetworkHandler();
        if (player == null || handler == null) return;

        List<String> onlineNames = new ArrayList<>();
        for (PlayerListEntry entry : handler.getPlayerList()) {
            String name = entry.getProfile().name();
            if (name != null && !name.isBlank() && !onlineNames.contains(name)) {
                onlineNames.add(name);
            }
        }
        onlineNames.sort(String.CASE_INSENSITIVE_ORDER);

        player.sendMessage(Text.literal("§5§l=== PixHack Spieler-Status ==="), false);
        for (String name : onlineNames) {
            boolean hasPixHack = PIXHACK_USERS.containsKey(name.toLowerCase(Locale.ROOT));
            if (hasPixHack) {
                player.sendMessage(Text.literal("§f• " + name + " §aonline (mit Pix Hack)"), false);
            } else {
                player.sendMessage(Text.literal("§f• " + name + " §7online (ohne Pix Hack)"), false);
            }
        }
    }

    public static void setPlayReady(boolean ready) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null) return;

        String selfName = player.getName().getString();
        selfPlayState = ready ? "YES" : "NO";
        PIXHACK_USERS.put(selfName.toLowerCase(Locale.ROOT), selfName);
        PLAY_READY.put(selfName.toLowerCase(Locale.ROOT), selfPlayState);

        sendProtocol(player, "PLAY:" + selfName + ":" + selfPlayState);
        if (ready) {
            player.sendMessage(Text.literal("§5[PixHack] §aDu bist jetzt fuer Minigames angemeldet! §7(/play status zum Pruefen)"), false);
        } else {
            player.sendMessage(Text.literal("§5[PixHack] §cDu bist fuer Minigames abgemeldet."), false);
        }
    }

    public static void printPlayStatus() {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null) return;

        String selfName = player.getName().getString();
        PIXHACK_USERS.put(selfName.toLowerCase(Locale.ROOT), selfName);
        PLAY_READY.put(selfName.toLowerCase(Locale.ROOT), selfPlayState);

        player.sendMessage(Text.literal("§5§l=== Minigame Lobby (/play status) ==="), false);
        List<String> keys = new ArrayList<>(PIXHACK_USERS.keySet());
        keys.sort(String.CASE_INSENSITIVE_ORDER);

        int readyCount = 0;
        for (String key : keys) {
            String display = PIXHACK_USERS.get(key);
            String state = PLAY_READY.getOrDefault(key, "NONE");
            if ("YES".equals(state)) {
                readyCount++;
                player.sendMessage(Text.literal("§f• " + display + " §a✔ Spielt mit (YES)"), false);
            } else if ("NO".equals(state)) {
                player.sendMessage(Text.literal("§f• " + display + " §c✘ Spielt nicht mit (NO)"), false);
            } else {
                player.sendMessage(Text.literal("§f• " + display + " §7• Offen"), false);
            }
        }
        player.sendMessage(Text.literal("§7Bereite Spieler: §e" + readyCount + " §7| Hosten (§6Premium§7): §b/play swordking"), false);
    }

    public static void startSwordKing() {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null) return;

        if (!PixHackClient.isPremiumUnlocked) {
            PixHackClient.notifyPremiumRequired("Minigames hosten (/play swordking)");
            return;
        }

        String selfName = player.getName().getString();
        if (!"YES".equals(selfPlayState)) {
            selfPlayState = "YES";
            PLAY_READY.put(selfName.toLowerCase(Locale.ROOT), "YES");
        }

        sendProtocol(player, "START:" + selfName + ":SWORDKING");
        activateSwordKingLocally(player, selfName);
    }

    public static void stopMinigame() {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null) return;

        String selfName = player.getName().getString();
        sendProtocol(player, "STOP:" + selfName);
        swordKingActive = false;
        SWORDKING_LEVELS.clear();
        SWORDKING_PARTICIPANTS.clear();
        player.sendMessage(Text.literal("§5[PixHack] §eMinigame wurde beendet."), false);
    }

    private static void activateSwordKingLocally(ClientPlayerEntity player, String hostName) {
        swordKingActive = true;
        SWORDKING_LEVELS.clear();
        SWORDKING_PARTICIPANTS.clear();

        String selfKey = player.getName().getString().toLowerCase(Locale.ROOT);
        for (Map.Entry<String, String> entry : PLAY_READY.entrySet()) {
            if ("YES".equals(entry.getValue())) {
                SWORDKING_PARTICIPANTS.add(entry.getKey());
                SWORDKING_LEVELS.put(entry.getKey(), 0);
            }
        }
        SWORDKING_PARTICIPANTS.add(hostName.toLowerCase(Locale.ROOT));
        SWORDKING_LEVELS.putIfAbsent(hostName.toLowerCase(Locale.ROOT), 0);

        if (SWORDKING_PARTICIPANTS.contains(selfKey)) {
            player.sendMessage(Text.literal("§6§l⚔ SWORDKING 1.21.11 GESTARTET! ⚔"), false);
            player.sendMessage(Text.literal("§eGestartet von §f" + hostName + " §7| Start-Stufe: " + SWORD_TIERS[0]), false);
            player.sendMessage(Text.literal("§7Besiege Spieler, um bis zur §6King Blade §7aufzusteigen! Beenden: §e/play stop"), false);
            tryGiveSwordIfOp(player, 0);
        } else {
            player.sendMessage(Text.literal("§5[PixHack] §e" + hostName + " hat §6SwordKing §egestartet (du bist auf NO)."), false);
        }
    }

    private static void tryGiveSwordIfOp(ClientPlayerEntity player, int level) {
        if (level >= 0 && level < SWORD_GIVE_COMMANDS.length) {
            // Nur ausfuehren, wenn der Client vom Server OP-Rechte (Permission Level >= 2) gemeldet bekommen hat
            // So entstehen auf normalen Servern OHNE OP keine roten Chat-Fehler!
            try {
                // In 1.21.11 haben normale Spieler kein OP; falls Server OP freigibt, kann man /play give nutzen oder automatisch im Singleplayer/LAN
                MinecraftClient client = MinecraftClient.getInstance();
                if (client.isIntegratedServerRunning()) {
                    player.networkHandler.sendChatCommand(SWORD_GIVE_COMMANDS[level]);
                }
            } catch (Exception ignored) {
            }
        }
    }

    // =====================================================
    // EINGEHENDE NACHRICHTEN & PROTOKOLL-PARSER
    // =====================================================
    private static boolean handleIncomingText(String raw) {
        if (raw == null || raw.isEmpty()) return true;

        // 1. Pruefen, ob es eine PixHack Mod-zu-Mod Sync-Nachricht ist
        int idx = raw.indexOf(PREFIX);
        if (idx >= 0) {
            int end = raw.indexOf(']', idx);
            if (end > idx) {
                String payload = raw.substring(idx + PREFIX.length(), end);
                processProtocolPayload(payload);
                // Fuer alle PixHack-Spieler komplett aus dem Chat ausblenden (kein Spam!)
                return false;
            }
        }

        // 2. Falls SwordKing aktiv ist: Kill aus Chat-Todesnachricht erkennen
        if (swordKingActive) {
            checkDeathMessageForSwordKing(raw);
        }
        return true;
    }

    private static void processProtocolPayload(String payload) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null) return;

        String selfName = player.getName().getString();
        String[] parts = payload.split(":");
        if (parts.length < 2) return;

        String type = parts[0];
        String senderName = parts[1];
        String senderKey = senderName.toLowerCase(Locale.ROOT);
        boolean isSelf = senderName.equalsIgnoreCase(selfName);

        PIXHACK_USERS.put(senderKey, senderName);

        switch (type) {
            case "PING" -> {
                if (parts.length >= 3) {
                    PLAY_READY.put(senderKey, parts[2]);
                }
                if (!isSelf) {
                    // Kurze zufaellige Verzoegerung (2-8 Ticks), dann automatisch PONG senden
                    pendingPongTicks = ThreadLocalRandom.current().nextInt(2, 9);
                }
            }
            case "PONG" -> {
                if (parts.length >= 3) {
                    PLAY_READY.put(senderKey, parts[2]);
                }
            }
            case "PLAY" -> {
                if (parts.length >= 3) {
                    String state = parts[2];
                    PLAY_READY.put(senderKey, state);
                    if (!isSelf) {
                        if ("YES".equals(state)) {
                            player.sendMessage(Text.literal("§5[PixHack] §a" + senderName + " spielt beim Minigame mit! (YES)"), false);
                        } else {
                            player.sendMessage(Text.literal("§5[PixHack] §c" + senderName + " spielt nicht mit. (NO)"), false);
                        }
                    }
                }
            }
            case "START" -> {
                if (!isSelf && parts.length >= 3 && "SWORDKING".equals(parts[2])) {
                    activateSwordKingLocally(player, senderName);
                }
            }
            case "SK" -> {
                if (parts.length >= 3) {
                    try {
                        int lvl = Integer.parseInt(parts[2]);
                        SWORDKING_PARTICIPANTS.add(senderKey);
                        SWORDKING_LEVELS.put(senderKey, lvl);
                        if (!isSelf) {
                            if (lvl < SWORD_TIERS.length) {
                                player.sendMessage(
                                    Text.literal("§6[SwordKing] §f" + senderName + " §eist jetzt auf Stufe §f" + (lvl + 1) + ": " + SWORD_TIERS[lvl]),
                                    false
                                );
                            } else {
                                player.sendMessage(
                                    Text.literal("§6§l[SWORDKING SIEG] §e" + senderName + " §fhat alle 11 Schwerter gemeistert!"),
                                    false
                                );
                                swordKingActive = false;
                            }
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            case "STOP" -> {
                if (!isSelf && swordKingActive) {
                    swordKingActive = false;
                    SWORDKING_LEVELS.clear();
                    SWORDKING_PARTICIPANTS.clear();
                    player.sendMessage(Text.literal("§5[PixHack] §e" + senderName + " hat das Minigame beendet."), false);
                }
            }
        }
    }

    private static void checkDeathMessageForSwordKing(String raw) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null) return;

        String selfName = player.getName().getString();
        String selfKey = selfName.toLowerCase(Locale.ROOT);
        if (!SWORDKING_PARTICIPANTS.contains(selfKey)) return;

        // Typische englische & deutsche Minecraft-Todesmeldungen erkennen
        String lower = raw.toLowerCase(Locale.ROOT);
        String selfLower = selfName.toLowerCase(Locale.ROOT);
        boolean killedBySelf =
            lower.contains("by " + selfLower)
            || lower.contains("von " + selfLower)
            || lower.contains("durch " + selfLower);

        if (killedBySelf && !lower.startsWith(selfLower + " ")) {
            int nextLevel = SWORDKING_LEVELS.getOrDefault(selfKey, 0) + 1;
            SWORDKING_LEVELS.put(selfKey, nextLevel);
            sendProtocol(player, "SK:" + selfName + ":" + nextLevel);

            if (nextLevel < SWORD_TIERS.length) {
                player.sendMessage(
                    Text.literal("§6§lLEVEL UP! §eNeues SwordKing-Schwert (" + (nextLevel + 1) + "/11): " + SWORD_TIERS[nextLevel]),
                    true
                );
                tryGiveSwordIfOp(player, nextLevel);
            } else {
                player.sendMessage(
                    Text.literal("§6§l★ DU BIST DER SWORDKING! ★ §eAlle 11 Stufen gemeistert!"),
                    false
                );
                swordKingActive = false;
            }
        }
    }

    public static String getSelfSwordKingHudLine() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return "";
        String selfKey = client.player.getName().getString().toLowerCase(Locale.ROOT);
        int lvl = SWORDKING_LEVELS.getOrDefault(selfKey, 0);
        String sword = lvl < SWORD_TIERS.length ? SWORD_TIERS[lvl] : "§6§lSWORDKING";
        return "§6⚔ SwordKing §7[" + (lvl + 1) + "/11] " + sword;
    }

    public static String getLeaderSwordKingHudLine() {
        if (SWORDKING_LEVELS.isEmpty()) return "";
        Map.Entry<String, Integer> top = SWORDKING_LEVELS.entrySet().stream()
            .max(Comparator.comparingInt(Map.Entry::getValue))
            .orElse(null);
        if (top == null) return "";
        String name = PIXHACK_USERS.getOrDefault(top.getKey(), top.getKey());
        return "§7Leader: §e" + name + " §7(Kills: " + top.getValue() + ")";
    }

    private static void sendProtocol(ClientPlayerEntity player, String payload) {
        if (player.networkHandler != null) {
            player.networkHandler.sendChatMessage(PREFIX + payload + "]");
        }
    }
}

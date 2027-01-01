package net.runelite.client.plugins.microbot.viruzosbot;

import com.google.inject.Provides;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.events.ChatMessage;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.plugins.microbot.util.keyboard.Rs2Keyboard;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.Text;

import javax.inject.Inject;
import java.awt.event.KeyEvent;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

@SuppressWarnings("unused")
@PluginDescriptor(
        name = PluginDescriptor.Default + "ViruzOsBot",
        description = "Viruz OldSchool Runescape Bot",
        tags = {"microbot", "pvp", "clanwars", "minigame", "viruz"},
        enabledByDefault = false,
        authors = {"Viruz Scripts, O12"},
        version = ViruzFFABotScript.VERSION,
        minClientVersion = "2.6.81",
        isExternal = true
)
@Slf4j
public class ViruzFFABotPlugin extends Plugin {
    public enum ReplyChannel {
        PUBLIC,
        PRIVATE,
        CLAN
    }

    @Getter
    private static ViruzFFABotPlugin instance;

    @Getter
    @Inject
    private ViruzFFABotScript script;
    @Inject
    private ViruzBotControl botControl;
    @Inject
    private ViruzFFABotHudOverlay hudOverlay;
    @Inject
    private OverlayManager overlayManager;
    @Inject
    private ViruzFFABotConfig config;
    @Inject
    private Client client;
    @Inject
    private ConfigManager configManager;

    private final GroqChatResponder groqResponder = new GroqChatResponder();
    private final AtomicBoolean requestInFlight = new AtomicBoolean(false);
    private ScheduledExecutorService scheduler;
    private volatile long lastReplyTimestamp = 0L;

    @Provides
    ViruzFFABotConfig provideConfig(ConfigManager configManager) {
        return configManager.getConfig(ViruzFFABotConfig.class);
    }

    @Override
    protected void startUp() throws Exception {
        instance = this;
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "viruz-ai-chat");
            t.setDaemon(true);
            return t;
        });

        script.setConfig(config);
        botControl.setScript(script);
        if (config == null || !config.hideHud()) {
            overlayManager.add(hudOverlay);
        }
        script.run();
        botControl.run();
        log.info("ViruzFFABot started.");
    }

    @Override
    protected void shutDown() throws Exception {
        instance = null;
        overlayManager.remove(hudOverlay);
        hudOverlay.dispose();
        if (botControl != null) botControl.shutdown();
        if (scheduler != null && !scheduler.isShutdown()) {
            scheduler.shutdownNow();
        }
        script.shutdown();
        log.info("ViruzFFABot stopped.");
    }

    @Subscribe
    public void onChatMessage(ChatMessage event) {
        if (script != null) {
            script.handleChatMessage(event);
        }
        handleAiChatMessage(event);
    }

    @Subscribe
    public void onConfigChanged(ConfigChanged event) {
        if (!ViruzFFABotConfig.configGroup.equals(event.getGroup())) {
            return;
        }

        String key = event.getKey();
        if ("resetFatigue".equals(key)) {
            script.resetFatigue();
            return;
        }
        if ("reloadNsList".equals(key)) {
            script.reloadNsList();
            return;
        }
        if ("hideHud".equals(key)) {
            if (config.hideHud()) {
                overlayManager.remove(hudOverlay);
            } else {
                overlayManager.remove(hudOverlay);
                overlayManager.add(hudOverlay);
            }
            return;
        }
        if ("updateTrackers".equals(key)) {
            if (config.updateTrackers()) {
                script.requestTrackerScan();
            }
            return;
        }

        script.applyConfig();
    }

    private void handleAiChatMessage(ChatMessage event) {
        if (config == null || !config.enableAiChat()) {
            return;
        }
        if (scheduler == null || scheduler.isShutdown()) {
            return;
        }

        final boolean loggedIn = Microbot.getClientThread().runOnClientThreadOptional(Microbot::isLoggedIn).orElse(false);
        final String localName = Microbot.getClientThread().runOnClientThreadOptional(() -> {
            if (client.getLocalPlayer() == null || client.getLocalPlayer().getName() == null) {
                return null;
            }
            return Text.standardize(client.getLocalPlayer().getName());
        }).orElse(null);

        if (!loggedIn || localName == null || localName.isEmpty()) {
            return;
        }

        ChatMessageType type = event.getType();
        ReplyChannel channel = classifyChannel(type);
        if (channel == null || !isChannelEnabled(channel)) {
            return;
        }

        String senderName = Text.standardize(event.getName());
        String cleanMessage = Text.removeTags(event.getMessage()).trim();
        if (cleanMessage.isEmpty() || senderName.isEmpty() || senderName.equalsIgnoreCase(localName)) {
            return;
        }

        groqResponder.recordChatMessage(channel.name(), senderName, cleanMessage);

        if (channel != ReplyChannel.PRIVATE && config.onlyOnMentionOrKeyword()) {
            if (!matchesRsnOrKeyword(cleanMessage, localName)) {
                return;
            }
        }

        long now = System.currentTimeMillis();
        long cooldownMs = config.cooldownSeconds() * 1000L;
        if (now - lastReplyTimestamp < cooldownMs || !requestInFlight.compareAndSet(false, true)) {
            return;
        }

        int maxChars = (channel == ReplyChannel.CLAN) ? 75 : 78;
        groqResponder.generateReplyAsync(
                config.groqApiKey(),
                config.groqModel(),
                config.systemPrompt(),
                channel.name(),
                senderName,
                cleanMessage,
                maxChars,
                reply -> scheduleHumanizedReply(channel, senderName, cleanMessage, reply),
                () -> requestInFlight.set(false)
        );
    }

    private ReplyChannel classifyChannel(ChatMessageType type) {
        if (type == ChatMessageType.PUBLICCHAT || type == ChatMessageType.MODCHAT) {
            return ReplyChannel.PUBLIC;
        }
        if (type == ChatMessageType.PRIVATECHAT || type == ChatMessageType.MODPRIVATECHAT) {
            return ReplyChannel.PRIVATE;
        }
        if (type == ChatMessageType.CLAN_CHAT
                || type == ChatMessageType.CLAN_GUEST_CHAT
                || type == ChatMessageType.FRIENDSCHAT) {
            return ReplyChannel.CLAN;
        }
        return null;
    }

    private boolean isChannelEnabled(ReplyChannel channel) {
        switch (channel) {
            case PUBLIC:
                return config.replyPublicChat();
            case PRIVATE:
                return config.replyPrivateChat();
            case CLAN:
                return config.replyClanChat();
            default:
                return false;
        }
    }

    private boolean matchesRsnOrKeyword(String message, String localName) {
        String lowerMsg = message.toLowerCase(Locale.ROOT);
        String lowerRsn = localName.toLowerCase(Locale.ROOT);

        if (!lowerRsn.isEmpty() && lowerMsg.contains(lowerRsn)) {
            return true;
        }

        String strippedRsn = lowerRsn.replaceAll("[^a-z0-9]", "");
        if (strippedRsn.length() >= 4 && lowerMsg.replaceAll("[^a-z0-9]", "").contains(strippedRsn)) {
            return true;
        }

        String rawKeywords = config.triggerKeywords();
        if (rawKeywords != null && !rawKeywords.trim().isEmpty()) {
            String[] tokens = rawKeywords.split(",");
            for (String token : tokens) {
                String kw = token.trim().toLowerCase(Locale.ROOT);
                if (!kw.isEmpty() && lowerMsg.contains(kw)) {
                    return true;
                }
            }
        }

        return false;
    }

    private void scheduleHumanizedReply(ReplyChannel channel, String sender, String incomingMsg, String reply) {
        int minDelay = Math.max(200, config.minDelayMs());
        int maxDelay = Math.max(minDelay + 100, config.maxDelayMs());
        int delayMs = ThreadLocalRandom.current().nextInt(minDelay, maxDelay + 1);

        if (scheduler == null || scheduler.isShutdown()) {
            requestInFlight.set(false);
            return;
        }

        scheduler.schedule(() -> {
            try {
                boolean loggedIn = Microbot.getClientThread().runOnClientThreadOptional(Microbot::isLoggedIn).orElse(false);
                if (loggedIn && config != null && config.enableAiChat()) {
                    sendInGameMessage(channel, reply);
                    lastReplyTimestamp = System.currentTimeMillis();

                    if (botControl != null) {
                        botControl.notifyAiReplySent(channel.name(), sender, incomingMsg, reply);
                    }
                }
            } catch (Exception e) {
                log.warn("Error typing AI chat reply", e);
            } finally {
                requestInFlight.set(false);
            }
        }, delayMs, TimeUnit.MILLISECONDS);
    }

    public void sendInGameMessage(ReplyChannel channel, String text) {
        if (text == null || text.trim().isEmpty()) {
            return;
        }

        switch (channel) {
            case PRIVATE:
                Rs2Keyboard.keyPress(KeyEvent.VK_TAB);
                sleepQuietly();
                Rs2Keyboard.typeString(text);
                Rs2Keyboard.enter();
                break;

            case CLAN:
                Rs2Keyboard.typeString("/" + text);
                Rs2Keyboard.enter();
                break;

            case PUBLIC:
            default:
                Rs2Keyboard.typeString(text);
                Rs2Keyboard.enter();
                break;
        }
    }

    private void sleepQuietly() {
        try {
            Thread.sleep((long) 120);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // =========================================================================
    // Discord Control Bridge Methods (Called by ViruzBotControl.java)
    // =========================================================================

    public void setAiChatEnabled(boolean enabled) {
        configManager.setConfiguration(ViruzFFABotConfig.configGroup, "enableAiChat", enabled);
    }

    public boolean isAiChatEnabled() {
        return config != null && config.enableAiChat();
    }

    public void setSystemPrompt(String prompt) {
        configManager.setConfiguration(ViruzFFABotConfig.configGroup, "systemPrompt", prompt);
    }

    public void setTriggerKeywords(String csvKeywords) {
        configManager.setConfiguration(ViruzFFABotConfig.configGroup, "triggerKeywords", csvKeywords);
    }

    public String getAiStatusSummary() {
        if (config == null) {
            return "Config unavailable";
        }
        return String.format(
                "Enabled: `%s`\nChannels: Public=`%s` | PM=`%s` | Clan=`%s`\nFilter Only Mention/Keyword: `%s`\nKeywords: `%s`\nCooldown: `%ds`",
                config.enableAiChat(),
                config.replyPublicChat(),
                config.replyPrivateChat(),
                config.replyClanChat(),
                config.onlyOnMentionOrKeyword(),
                config.triggerKeywords(),
                config.cooldownSeconds()
        );
    }
}

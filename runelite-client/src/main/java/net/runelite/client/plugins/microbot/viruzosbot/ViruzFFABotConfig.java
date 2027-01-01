package net.runelite.client.plugins.microbot.viruzosbot;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigButton;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;

@ConfigGroup(ViruzFFABotConfig.configGroup)
public interface ViruzFFABotConfig extends Config {
    String configGroup = "viruzosbot";

    @ConfigSection(name = "Bot Toggles", description = "Enable/disable bot features", position = 0)
    String toggles = "toggles";

    enum Location {
        NONE_SELECTED("None selected"),
        PORTAL("Portal"),
        HILLS_SINGLE("Hills single"),
        LAVA_SINGLE("Lava single"),
        POND_SINGLE("Pond single"),
        MIDDLE("Middle"),
        HILLS("Hills"),
        POND("Pond"),
        LAVA("Lava");

        @lombok.Getter
        private final String displayName;

        Location(String displayName) { this.displayName = displayName; }

        @Override
        public String toString() { return displayName; }
    }

    @ConfigItem(keyName = "attack", name = "Attack", description = "Attack targets", position = 0, section = toggles)
    default boolean attack() { return true; }

    @ConfigItem(keyName = "walkToTarget", name = "Walk to target", description = "Walks to target before attacking", position = 1, section = toggles)
    default boolean walkToTarget() { return false; }

    @ConfigItem(keyName = "quickPrayer", name = "Quick prayer", description = "Toggles Quick Prayers before entering FFA", position = 2, section = toggles)
    default boolean quickPrayer() { return false; }

    @ConfigItem(keyName = "prayerOff", name = "NoAggro Toggle Prayers", description = "Turn prayer off if no target", position = 3, section = toggles)
    default boolean prayerOff() { return false; }

    @ConfigItem(keyName = "switchPrayers", name = "Switch prayers", description = "Switch prayers", position = 4, section = toggles)
    default boolean switchPrayers() { return false; }

    @ConfigItem(keyName = "freeRoam", name = "Persistant", description = "Bypass Anti-Drag", position = 5, section = toggles)
    default boolean freeRoam() { return false; }

    @ConfigItem(keyName = "protectBluePhats", name = "Protect BluePhats", description = "Aggros targets who attack names listed in BluePhats", position = 6, section = toggles)
    default boolean protectBluePhats() { return false; }

    @ConfigItem(keyName = "report", name = "Report targets", description = "Report targets", position = 7, section = toggles)
    default boolean report() { return false; }

    @ConfigItem(keyName = "lureMulti", name = "Do not enable", description = "Work in progress", position = 8, section = toggles)
    default boolean lureMulti() { return false; }

    @ConfigItem(keyName = "updateTrackers", name = "Update Trackers", description = "Run a full tracker scan now, then automatically turn this off when complete", position = 9, section = toggles)
    default boolean updateTrackers() { return false; }

    @ConfigItem(keyName = "noDrag", name = "No Drag", description = "Forces No Dragging at all", position = 10, section = toggles)
    default boolean noDrag() { return false; }

    @ConfigItem(keyName = "dragMode", name = "Drag-Mode", description = "Drag targets from your current tile: to Portal then safe zone then back to your area from Hills/Lava/Pond and their single areas (east/west from Portal). Players who attack you first are dragged instantly, and re-attacked until dragged.", position = 11, section = toggles)
    default boolean dragMode() { return false; }

    @ConfigItem(keyName = "hideHud", name = "Toggle HUD", description = "Hide/unhide the HUD overlay", position = 12, section = toggles)
    default boolean hideHud() { return false; }

    @ConfigItem(keyName = "multiDelay", name = "Multi-Delay", description = "When killed and respawned at the lobby, AFK/idle for 5-10 minutes before returning to the selected location", position = 13, section = toggles)
    default boolean multiDelay() { return false; }

    @ConfigSection(name = "Location", description = "Combat area selection", position = 1)
    String locationSection = "locationSection";

    @ConfigItem(keyName = "location", name = "Location", description = "Combat area to fight in", position = 0, section = locationSection)
    default Location location() { return Location.NONE_SELECTED; }

    @ConfigSection(name = "Player Lists", description = "Comma-separated player name lists", position = 2)
    String playerLists = "playerLists";

    @ConfigItem(keyName = "focusPlayers", name = "Focus Players", description = "Prioritizes these players if nearby first (comma-separated)", position = 0, section = playerLists)
    default String focusPlayers() { return ""; }

    @ConfigItem(keyName = "unlist", name = "Unlist", description = "Players to unlist on start (comma-separated)", position = 1, section = playerLists)
    default String unlist() { return ""; }

    @ConfigItem(keyName = "whitelist", name = "Whitelist", description = "Players to whitelist on start (comma-separated)", position = 2, section = playerLists)
    default String whitelist() { return ""; }

    @ConfigSection(name = "Actions", description = "Manual actions", position = 3)
    String actions = "actions";

    @SuppressWarnings("unused")
    @ConfigItem(keyName = "resetFatigue", name = "Reset fatigue", description = "Clear accumulated fatigue and recovery bonuses", position = 0, section = actions)
    default ConfigButton resetFatigue() { return new ConfigButton(); }

    @SuppressWarnings("unused")
    @ConfigItem(keyName = "reloadNsList", name = "Reload nslist", description = "Reload targets from nslist.txt", position = 1, section = actions)
    default ConfigButton reloadNsList() { return new ConfigButton(); }

    @ConfigSection(name = "AI Chat", description = "Groq-powered in-game chat responder", position = 4)
    String aiChat = "aiChat";

    @ConfigItem(
        keyName = "enableAiChat",
        name = "Enable AI Chat Responder",
        description = "Master toggle for AI in-game chat replies",
        position = 0,
        section = aiChat
    )
    default boolean enableAiChat() {
        return false;
    }

    @ConfigItem(
        keyName = "groqApiKey",
        name = "Groq API Key",
        description = "Your free Groq API key (starts with gsk_)",
        secret = true,
        position = 1,
        section = aiChat
    )
    default String groqApiKey() {
        return "";
    }

    @ConfigItem(
        keyName = "groqModel",
        name = "Groq Model",
        description = "Groq chat model ID (e.g. llama-3.1-8b-instant, llama-3.3-70b-versatile). If you get HTTP 404, the model name may be decommissioned.",
        position = 11,
        section = aiChat
    )
    default String groqModel() {
        return "llama-3.1-8b-instant";
    }

    @ConfigItem(
        keyName = "replyPublicChat",
        name = "Reply to Public Chat",
        description = "Respond to nearby public chat messages",
        position = 2,
        section = aiChat
    )
    default boolean replyPublicChat() {
        return true;
    }

    @ConfigItem(
        keyName = "replyPrivateChat",
        name = "Reply to Private Messages",
        description = "Respond to incoming PMs via Tab-reply",
        position = 3,
        section = aiChat
    )
    default boolean replyPrivateChat() {
        return true;
    }

    @ConfigItem(
        keyName = "replyClanChat",
        name = "Reply to Clan / Friends Chat",
        description = "Respond to Clan Chat and Friends Chat using / prefix",
        position = 4,
        section = aiChat
    )
    default boolean replyClanChat() {
        return false;
    }

    @ConfigItem(
        keyName = "onlyOnMentionOrKeyword",
        name = "Only Reply on RSN / Keyword",
        description = "In Public/Clan chat, only reply if your RSN or a trigger keyword is mentioned (PMs always trigger)",
        position = 5,
        section = aiChat
    )
    default boolean onlyOnMentionOrKeyword() {
        return true;
    }

    @ConfigItem(
        keyName = "triggerKeywords",
        name = "Trigger Keywords (CSV)",
        description = "Comma-separated trigger words (e.g. bot, macro, gz, gl, hello, ?). RSN is checked automatically.",
        position = 6,
        section = aiChat
    )
    default String triggerKeywords() {
        return "bot,macro,botting,report,afk,hello,hi,sup,yo,gz,gl,nice,how long,level,kc";
    }

    @ConfigItem(
        keyName = "systemPrompt",
        name = "Bot Persona",
        description = "Instructions for how the AI should act in-game",
        position = 7,
        section = aiChat
    )
    default String systemPrompt() {
        return "You are a chill Old School RuneScape player grinding in-game. Keep replies super short (under 65 characters), casual, lowercase, and use OSRS slang like gz, gl, ty, lol, rng, mb. Never admit to being an AI or bot.";
    }

    @Range(min = 3, max = 300)
    @ConfigItem(
        keyName = "cooldownSeconds",
        name = "Reply Cooldown (sec)",
        description = "Minimum seconds between AI replies",
        position = 8,
        section = aiChat
    )
    default int cooldownSeconds() {
        return 12;
    }

    @Range(min = 500, max = 10000)
    @ConfigItem(
        keyName = "minDelayMs",
        name = "Min Reaction Delay (ms)",
        description = "Minimum simulated reading/reaction delay before typing",
        position = 9,
        section = aiChat
    )
    default int minDelayMs() {
        return 1500;
    }

    @Range(min = 1000, max = 15000)
    @ConfigItem(
        keyName = "maxDelayMs",
        name = "Max Reaction Delay (ms)",
        description = "Maximum simulated reading/reaction delay before typing",
        position = 10,
        section = aiChat
    )
    default int maxDelayMs() {
        return 4000;
    }
}

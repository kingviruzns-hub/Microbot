package net.runelite.client.plugins.microbot.viruzosbot;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigButton;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

@ConfigGroup(ViruzFFABotConfig.configGroup)
public interface ViruzFFABotConfig extends Config {
    String configGroup = "viruz-ffa-bot";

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

    enum HudStyle {
        SIMPLE("Simple"),
        FANCY("Fancy");

        @lombok.Getter
        private final String displayName;

        HudStyle(String displayName) { this.displayName = displayName; }

        @Override
        public String toString() { return displayName; }
    }

    @ConfigItem(keyName = "attack", name = "Attack", description = "Attack targets", position = 0, section = toggles)
    default boolean attack() { return true; }

    @ConfigItem(keyName = "walkToTarget", name = "Walk to target", description = "Walk to target", position = 1, section = toggles)
    default boolean walkToTarget() { return false; }

    @ConfigItem(keyName = "quickPrayer", name = "Quick prayer", description = "Quick prayer", position = 2, section = toggles)
    default boolean quickPrayer() { return false; }

    @ConfigItem(keyName = "prayerOff", name = "Turn prayer off if no target", description = "Turn prayer off if no target", position = 3, section = toggles)
    default boolean prayerOff() { return false; }

    @ConfigItem(keyName = "switchPrayers", name = "Switch prayers", description = "Switch prayers", position = 4, section = toggles)
    default boolean switchPrayers() { return false; }

    @ConfigItem(keyName = "freeRoam", name = "Persistant", description = "Bypass Anti-Drag", position = 5, section = toggles)
    default boolean freeRoam() { return false; }

    @ConfigItem(keyName = "protectBluePhats", name = "Protect BluePhats", description = "Protect BluePhats", position = 6, section = toggles)
    default boolean protectBluePhats() { return false; }

    @ConfigItem(keyName = "report", name = "Report targets", description = "Report targets", position = 7, section = toggles)
    default boolean report() { return false; }

    @ConfigItem(keyName = "lureMulti", name = "Lure Multi", description = "Lure Multi", position = 8, section = toggles)
    default boolean lureMulti() { return false; }

    @ConfigItem(keyName = "updateTrackers", name = "Update Trackers", description = "Run a full tracker scan now, then automatically turn this off when complete", position = 9, section = toggles)
    default boolean updateTrackers() { return false; }

    @ConfigItem(keyName = "noDrag", name = "No Drag", description = "No Drag", position = 10, section = toggles)
    default boolean noDrag() { return false; }

    @ConfigItem(keyName = "dragMode", name = "Drag-Mode", description = "When in the Portal row, attack Portal targets, wait for retaliation, then drag them east or west out of the Portal area", position = 11, section = toggles)
    default boolean dragMode() { return false; }

    @ConfigItem(keyName = "hideHud", name = "Toggle HUD", description = "Hide/unhide the Viruz FFA Bot HUD overlay", position = 12, section = toggles)
    default boolean hideHud() { return false; }

    @ConfigItem(keyName = "hudStyle", name = "HUD Style", description = "Simple draws a lightweight HUD with minimal rendering; Fancy draws the full styled HUD (higher CPU/RAM)", position = 13, section = toggles)
    default HudStyle hudStyle() { return HudStyle.SIMPLE; }

    @ConfigSection(name = "Location", description = "Combat area selection", position = 1)
    String locationSection = "locationSection";

    @ConfigItem(keyName = "location", name = "Location", description = "Combat area to fight in", position = 0, section = locationSection)
    default Location location() { return Location.NONE_SELECTED; }

    @ConfigSection(name = "Player Lists", description = "Comma-separated player name lists", position = 2)
    String playerLists = "playerLists";

    @ConfigItem(keyName = "focusPlayers", name = "Focus Players", description = "Only target these players (comma-separated)", position = 0, section = playerLists)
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
}

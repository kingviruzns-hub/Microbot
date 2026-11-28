package net.runelite.client.plugins.microbot.viruzosbot.tutorialisland;

final class TutorialIslandSettings {
    private static final boolean TOGGLE_MUSIC = true;
    private static final boolean TOGGLE_ROOFS = true;
    private static final boolean TOGGLE_LEVEL_UP = true;
    private static final boolean TOGGLE_SHIFT_DROP = true;

    boolean isToggleMusic() {
        return TOGGLE_MUSIC;
    }

    boolean isToggleRoofs() {
        return TOGGLE_ROOFS;
    }

    boolean isToggleLevelUp() {
        return TOGGLE_LEVEL_UP;
    }

    boolean isToggleShiftDrop() {
        return TOGGLE_SHIFT_DROP;
    }
}

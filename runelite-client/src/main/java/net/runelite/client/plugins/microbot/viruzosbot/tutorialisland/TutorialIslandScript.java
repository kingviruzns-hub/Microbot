package net.runelite.client.plugins.microbot.viruzosbot.tutorialisland;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

import net.runelite.api.Actor;
import net.runelite.api.ObjectComposition;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldArea;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.plugins.microbot.Script;
import net.runelite.client.plugins.microbot.api.npc.models.Rs2NpcModel;
import net.runelite.client.plugins.microbot.api.tileobject.models.Rs2TileObjectModel;
import net.runelite.client.plugins.microbot.globval.enums.InterfaceTab;
import net.runelite.client.plugins.microbot.util.antiban.Rs2Antiban;
import net.runelite.client.plugins.microbot.util.antiban.Rs2AntibanSettings;
import net.runelite.client.plugins.microbot.util.bank.Rs2Bank;
import net.runelite.client.plugins.microbot.util.camera.Rs2Camera;
import net.runelite.client.plugins.microbot.util.dialogues.Rs2Dialogue;
import net.runelite.client.plugins.microbot.util.equipment.Rs2Equipment;
import net.runelite.client.plugins.microbot.util.inventory.Rs2Inventory;
import net.runelite.client.plugins.microbot.util.keyboard.Rs2Keyboard;
import net.runelite.client.plugins.microbot.util.math.Rs2Random;
import net.runelite.client.plugins.microbot.util.player.NameGenerator;
import net.runelite.client.plugins.microbot.util.player.Rs2Player;
import net.runelite.client.plugins.microbot.util.settings.Rs2Settings;
import net.runelite.client.plugins.microbot.util.tabs.Rs2Tab;
import net.runelite.client.plugins.microbot.util.text.Rs2TextSanitizer;
import net.runelite.client.plugins.microbot.util.tile.Rs2Tile;
import net.runelite.client.plugins.microbot.util.walker.Rs2Walker;
import net.runelite.client.plugins.microbot.util.widget.Rs2Widget;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TutorialIslandScript extends Script
{
    private static final Logger log = LoggerFactory.getLogger(TutorialIslandScript.class);

    public static Status status = Status.NAME;

    private static final int NAME_CREATION = 558;
    private static final int CHARACTER_CREATION = 679;
    private static final int[] CHARACTER_CREATION_ARROWS = {13, 17, 21, 25, 29, 33, 37, 44, 48, 52, 56, 60};
    private static final int MIN_RANDOMIZATION_ROUNDS = 8;
    private static final int RAW_SHRIMPS_2514 = 2514;
    private static final int BRONZE_SWORD = 1277;
    private static final int TIN_ORE = 438;
    private static final int COPPER_ORE = 436;
    private static final int BUCKET_OF_WATER_1929 = 1929;
    private static final int POT_OF_FLOUR_1933 = 1933;
    private static final int NEWBIE_POT_FLOUR_2516 = 2516;
    private static final int BREAD_DOUGH_2307 = 2307;
    private static final int BREAD_2309 = 2309;
    private static final int QUEST_SCROLL_INTERFACE = 153;
    private static final int QUEST_SCROLL_CLOSE = 16;
    private static final int NPC_TALK_REACH = 2;
    private static final int GATE_REACH = 3;
    private static final int GATE_WALK_REACH = 2;
    private static final WorldPoint GATE_FALLBACK = new WorldPoint(3111, 9518, 0);
    private static final WorldArea RAT_PEN_AREA = new WorldArea(3102, 9515, 9, 8, 0);
    private static final WorldPoint RAT_PEN_INSIDE_TILE = new WorldPoint(3106, 9518, 0);
    private static final WorldPoint RAT_PEN_OUTSIDE_TILE = new WorldPoint(3112, 9518, 0);
    private static final WorldPoint RANGE_STAND_TILE = new WorldPoint(3105, 9509, 0);
    private static final int RANGE_RAT_REACH = 7;
    private static final int MELEE_ATTACK_REACH = 1;
    private static final int MELEE_SEARCH_REACH = 20;
    private static final int[] GIANT_RAT_IDS = {
            NpcID.NEWBIEGIANTRAT,
            NpcID.NEWBIEGIANTRAT2,
            NpcID.NEWBIEGIANTRAT3
    };
    private static final WorldPoint CHICKEN_STAND = new WorldPoint(3140, 3091, 0);
    private static final int CHICKEN_STAND_REACH = 2;

    private final TutorialIslandSettings settings = new TutorialIslandSettings();
    private final Map<Integer, Long> badTargets = new HashMap<>();
    private boolean toggledSettings;
    private boolean toggledMusic;
    private boolean triedRoofs;
    private boolean triedShiftDrop;
    private boolean triedLevelUp;
    private boolean hasSelectedGender;
    private int randomizationRounds;

    @Override
    public boolean run()
    {
        Microbot.enableAutoRunOn = false;
        Rs2Antiban.resetAntibanSettings();
        Rs2AntibanSettings.naturalMouse = true;
        Rs2AntibanSettings.moveMouseRandomly = true;
        Rs2AntibanSettings.simulateMistakes = true;

        mainScheduledFuture = scheduledExecutorService.scheduleWithFixedDelay(() -> {
            try
            {
                if (!Microbot.isLoggedIn() || !super.run())
                {
                    return;
                }

                calculateStatus();

                if (Rs2Widget.isWidgetVisible(QUEST_SCROLL_INTERFACE, 0))
                {
                    Rs2Widget.clickWidget(QUEST_SCROLL_INTERFACE, QUEST_SCROLL_CLOSE);
                    Rs2Random.waitEx(1200, 300);
                    return;
                }

                if (Rs2Widget.isWidgetVisible(929, 5))
                {
                    Rs2Widget.clickWidget(929, 5);
                    Rs2Random.waitEx(1200, 300);
                    return;
                }

                if (Rs2Widget.isWidgetVisible(310, 0))
                {
                    Rs2Keyboard.keyPress(KeyEvent.VK_ESCAPE);
                    Rs2Random.waitEx(1200, 300);
                    return;
                }

                if (Rs2Dialogue.hasContinue())
                {
                    Rs2Dialogue.clickContinue();
                    return;
                }

                if (Rs2Player.isMoving() || Rs2Player.isAnimating())
                {
                    return;
                }

                switch (status)
                {
                    case NAME:
                        handleNameCreation();
                        break;
                    case CHARACTER:
                        randomizeCharacter();
                        break;
                    case GETTING_STARTED:
                        gettingStarted();
                        break;
                    case SURVIVAL_GUIDE:
                        survivalGuide();
                        break;
                    case COOKING_GUIDE:
                        cookingGuide();
                        break;
                    case QUEST_GUIDE:
                        questGuide();
                        break;
                    case MINING_GUIDE:
                        miningGuide();
                        break;
                    case COMBAT_GUIDE:
                        combatGuide();
                        break;
                    case BANKER_GUIDE:
                        bankerGuide();
                        break;
                    case PRAYER_GUIDE:
                        prayerGuide();
                        break;
                    case MAGE_GUIDE:
                        mageGuide();
                        break;
                    case FINISHED:
                        shutdown();
                        break;
                }
            }
            catch (Exception ex)
            {
                log.debug("Tutorial Island tick failed", ex);
            }
        }, 0, 600, TimeUnit.MILLISECONDS);
        return true;
    }

    @Override
    public void shutdown()
    {
        super.shutdown();
        Rs2Antiban.resetAntibanSettings();
    }

    private static int tutorialProgress()
    {
        return Microbot.getVarbitPlayerValue(VarPlayerID.TUTORIAL);
    }

    private boolean isNameCreationVisible()
    {
        return Rs2Widget.isWidgetVisible(NAME_CREATION, 2);
    }

    private boolean isCharacterCreationVisible()
    {
        return Rs2Widget.isWidgetVisible(CHARACTER_CREATION, 4);
    }

    public void calculateStatus()
    {
        int progress = tutorialProgress();
        if (isNameCreationVisible())
        {
            status = Status.NAME;
        }
        else if (isCharacterCreationVisible())
        {
            status = Status.CHARACTER;
        }
        else if (progress < 10)
        {
            status = Status.GETTING_STARTED;
        }
        else if (progress < 120)
        {
            status = Status.SURVIVAL_GUIDE;
        }
        else if (progress < 200)
        {
            status = Status.COOKING_GUIDE;
        }
        else if (progress <= 250)
        {
            status = Status.QUEST_GUIDE;
        }
        else if (progress >= 260 && progress <= 360)
        {
            status = Status.MINING_GUIDE;
        }
        else if (progress > 360 && progress < 510)
        {
            status = Status.COMBAT_GUIDE;
        }
        else if (progress >= 510 && progress < 540)
        {
            status = Status.BANKER_GUIDE;
        }
        else if (progress >= 540 && progress < 610)
        {
            status = Status.PRAYER_GUIDE;
        }
        else if (progress >= 610 && progress < 1000)
        {
            status = Status.MAGE_GUIDE;
        }
        else if (progress == 1000)
        {
            status = Status.FINISHED;
        }
    }

    private void handleNameCreation()
    {
        Widget nameSearchBar = Rs2Widget.getWidget(NAME_CREATION, 12);
        if (nameSearchBar == null)
        {
            return;
        }

        String nameSearchBarText = nameSearchBar.getText();
        if (nameSearchBarText.endsWith("*"))
        {
            nameSearchBarText = nameSearchBarText.substring(0, nameSearchBarText.length() - 1);
        }

        if (!nameSearchBarText.isEmpty())
        {
            Rs2Widget.clickWidget(NAME_CREATION, 7);
            Rs2Random.waitEx(1200, 300);
            for (int i = 0; i < nameSearchBarText.length(); i++)
            {
                Rs2Keyboard.keyPress(KeyEvent.VK_BACK_SPACE);
                Rs2Random.waitEx(600, 100);
            }
            return;
        }

        String name = new NameGenerator(Rs2Random.between(7, 10)).getName();
        Rs2Widget.clickWidget(NAME_CREATION, 7);
        Rs2Random.waitEx(1200, 300);
        Rs2Keyboard.typeString(name);
        Rs2Random.waitEx(2400, 600);
        Rs2Widget.clickWidget(NAME_CREATION, 18);
        Rs2Random.waitEx(4800, 600);

        Widget responseWidget = Rs2Widget.getWidget(NAME_CREATION, 13);
        if (responseWidget == null)
        {
            return;
        }

        String responseText = Rs2TextSanitizer.stripColorTags(responseWidget.getText());
        String expectedText = "Great! The display name " + name + " is available";
        if (responseText.startsWith(expectedText))
        {
            Rs2Widget.clickWidget(NAME_CREATION, 19);
            Rs2Random.waitEx(4800, 600);
            sleepUntil(() -> !isNameCreationVisible());
        }
    }

    public void randomizeCharacter()
    {
        int randomIndex = (int) Math.floor(Math.random() * CHARACTER_CREATION_ARROWS.length);
        int item = CHARACTER_CREATION_ARROWS[randomIndex];
        item += Math.random() < 0.5 ? 2 : 3;
        Widget arrow = Rs2Widget.getWidget(CHARACTER_CREATION, item);
        if (arrow == null)
        {
            return;
        }

        for (int i = 0; i < Rs2Random.between(1, 6); i++)
        {
            Rs2Widget.clickWidget(arrow.getId());
            Rs2Random.waitEx(300, 50);
        }

        randomizationRounds++;
        if (randomizationRounds < MIN_RANDOMIZATION_ROUNDS || !Rs2Random.diceFractional(0.2))
        {
            return;
        }

        selectGender();
        if (Rs2Random.diceFractional(0.25))
        {
            changePronouns();
        }

        Rs2Widget.clickWidget(CHARACTER_CREATION, 74);
        Rs2Random.waitEx(1200, 300);
        sleepUntil(() -> !isCharacterCreationVisible());
    }

    private void changePronouns()
    {
        log.debug("changing pronouns...");
        Widget pronounWidget = Rs2Widget.getWidget(CHARACTER_CREATION, 72);
        if (pronounWidget == null || pronounWidget.getDynamicChildren() == null)
        {
            return;
        }

        Widget currentPronoun = Arrays.stream(pronounWidget.getDynamicChildren())
                .filter(this::isPronounOption)
                .findFirst()
                .orElse(null);
        Rs2Widget.clickWidget(pronounWidget);
        Rs2Random.waitEx(1200, 300);
        sleepUntil(() -> Rs2Widget.isWidgetVisible(CHARACTER_CREATION, 76));

        Widget dropdown = Rs2Widget.getWidget(CHARACTER_CREATION, 78);
        if (dropdown == null || dropdown.getDynamicChildren() == null)
        {
            return;
        }

        Widget[] options = dropdown.getDynamicChildren();
        Widget selection;
        if (currentPronoun != null)
        {
            if (currentPronoun.getText().toLowerCase().contains("he/him"))
            {
                selection = findPronounOption(options, Rs2Random.diceFractional(0.5) ? "they/them" : "she/her");
            }
            else
            {
                selection = findPronounOption(options, Rs2Random.diceFractional(0.5) ? "they/them" : "he/him");
            }

            if (selection != null)
            {
                Rs2Widget.clickWidget(selection);
                Rs2Random.waitEx(1200, 300);
                sleepUntil(() -> !Rs2Widget.isWidgetVisible(CHARACTER_CREATION, 76));
            }
        }
    }

    private boolean isPronounOption(Widget widget)
    {
        if (widget == null || widget.getText() == null)
        {
            return false;
        }
        String text = widget.getText().toLowerCase();
        return text.contains("he/him") || text.contains("they/them") || text.contains("she/her");
    }

    private Widget findPronounOption(Widget[] options, String pronoun)
    {
        return Arrays.stream(options)
                .filter(option -> option != null && option.getText() != null
                        && option.getText().toLowerCase().contains(pronoun))
                .findFirst()
                .orElse(null);
    }

    private void selectGender()
    {
        if (Rs2Random.diceFractional(0.5) && !hasSelectedGender)
        {
            log.debug("changing gender...");
            Widget maleWidget = Rs2Widget.getWidget(CHARACTER_CREATION, 68);
            Widget femaleWidget = Rs2Widget.getWidget(CHARACTER_CREATION, 69);
            if (maleWidget == null || femaleWidget == null)
            {
                return;
            }

            int selectedColor = 0xAAAAAA;
            boolean hasMaleSelected = isGenderSelected(maleWidget, selectedColor);
            boolean hasFemaleSelected = isGenderSelected(femaleWidget, selectedColor);

            if (hasFemaleSelected)
            {
                Rs2Widget.clickWidget(maleWidget);
                Rs2Random.waitEx(1200, 300);
                sleepUntil(() -> isGenderSelected(maleWidget, selectedColor));
            }
            else if (hasMaleSelected)
            {
                Rs2Widget.clickWidget(femaleWidget);
                Rs2Random.waitEx(1200, 300);
                sleepUntil(() -> isGenderSelected(femaleWidget, selectedColor));
            }
        }
        hasSelectedGender = true;
    }

    private boolean isGenderSelected(Widget widget, int color)
    {
        Widget[] children = widget.getDynamicChildren();
        return children != null && Arrays.stream(children)
                .anyMatch(child -> child != null && child.getTextColor() == color);
    }

    private void walkAndTalk(Rs2NpcModel npc)
    {
        if (npc == null || npc.getWorldLocation() == null)
        {
            return;
        }

        WorldPoint npcLocation = npc.getWorldLocation();
        WorldPoint playerLocation = Rs2Player.getWorldLocation();
        if (playerLocation == null)
        {
            return;
        }

        if (playerLocation.distanceTo(npcLocation) > NPC_TALK_REACH)
        {
            Rs2Walker.walkTo(npcLocation, NPC_TALK_REACH);
            Rs2Player.waitForWalking();
            return;
        }

        if (npc.click("Talk-to") && !sleepUntil(Rs2Dialogue::isInDialogue, 5000))
        {
            log.debug("No dialogue opened after talking to {}", npc.getName());
        }
    }

    private boolean isBad(Rs2NpcModel npc)
    {
        Long expiresAt = badTargets.get(npc.getIndex());
        return expiresAt != null && expiresAt > System.currentTimeMillis();
    }

    private Rs2NpcModel pickNpc(String name)
    {
        return pickNpc(name, Integer.MAX_VALUE);
    }

    private Rs2NpcModel pickNpc(String name, int maxDistance)
    {
        WorldPoint playerLocation = Rs2Player.getWorldLocation();
        if (playerLocation == null)
        {
            return null;
        }

        Rs2NpcModel nearest = null;
        int nearestDistance = Integer.MAX_VALUE;
        for (Rs2NpcModel npc : Microbot.getRs2NpcCache().query().withName(name).toList())
        {
            if (npc == null || npc.getWorldLocation() == null || isBad(npc))
            {
                continue;
            }

            int distance = npc.getWorldLocation().distanceTo2D(playerLocation);
            if (distance > maxDistance)
            {
                continue;
            }
            if (distance < nearestDistance)
            {
                nearestDistance = distance;
                nearest = npc;
            }
        }
        return nearest;
    }

    private Rs2NpcModel nearestGiantRat(int maxDistance)
    {
        WorldPoint playerLocation = Rs2Player.getWorldLocation();
        if (playerLocation == null)
        {
            return null;
        }

        Rs2NpcModel nearest = null;
        int nearestDistance = Integer.MAX_VALUE;
        for (Rs2NpcModel npc : Microbot.getRs2NpcCache().query().withIds(GIANT_RAT_IDS).toList())
        {
            if (npc == null)
            {
                continue;
            }
            WorldPoint location = npc.getWorldLocation();
            if (location == null)
            {
                continue;
            }
            int distance = location.distanceTo2D(playerLocation);
            if (distance <= maxDistance && distance < nearestDistance)
            {
                nearestDistance = distance;
                nearest = npc;
            }
        }
        return nearest;
    }

    private boolean isInteractingWithGiantRat()
    {
        Actor target = Rs2Player.getInteracting();
        if (target == null)
        {
            return false;
        }
        String name = target.getName();
        return "giant rat".equalsIgnoreCase(name);
    }

    private boolean attackNpc(Rs2NpcModel npc, String action)
    {
        if (npc == null)
        {
            return false;
        }

        if (npc.click(action)
                && sleepUntil(() -> Rs2Player.getInteracting() != null || Rs2Player.isMoving() || Rs2Player.isAnimating(), 2500))
        {
            return true;
        }

        badTargets.put(npc.getIndex(), System.currentTimeMillis() + 20000L);
        log.debug("[TutorialFix] could not reach {} idx {}, trying another", npc.getName(), npc.getIndex());
        return false;
    }

    private Rs2TileObjectModel ratGate()
    {
        Rs2TileObjectModel gate = Microbot.getRs2TileObjectCache()
                .query().withIds(ObjectID.NEWBIEDOOR5_L, ObjectID.NEWBIEDOOR5_R).nearest();
        if (gate != null)
        {
            return gate;
        }
        return Microbot.getRs2TileObjectCache().query().withName("Gate")
                .where(g -> {
                    if (g == null) return false;
                    WorldPoint location = g.getWorldLocation();
                    return location.distanceTo(GATE_FALLBACK) <= 6;
                })
                .nearest();
    }

    private WorldPoint gatePos()
    {
        Rs2TileObjectModel gate = ratGate();
        return gate != null ? gate.getWorldLocation() : GATE_FALLBACK;
    }

    private void openRatGate()
    {
        Rs2TileObjectModel gate = ratGate();
        if (gate == null)
        {
            return;
        }
        if (hasAction(gate))
        {
            return;
        }
        gate.click("Open");
        sleepUntil(() -> hasAction(ratGate()), 3000);
    }

    private boolean isInRatPen()
    {
        WorldPoint playerLocation = Rs2Player.getWorldLocation();
        return playerLocation != null && RAT_PEN_AREA.contains(playerLocation);
    }

    private void ensureInRatPen()
    {
        if (isInRatPen())
        {
            return;
        }

        WorldPoint playerLocation = Rs2Player.getWorldLocation();
        if (playerLocation == null)
        {
            return;
        }

        WorldPoint gate = gatePos();
        if (playerLocation.distanceTo2D(gate) > GATE_REACH)
        {
            Rs2Walker.walkTo(gate, GATE_WALK_REACH);
            Rs2Player.waitForWalking();
            isInRatPen();
            return;
        }

        openRatGate();
        Rs2Walker.walkTo(RAT_PEN_INSIDE_TILE, 1);
        Rs2Player.waitForWalking();
        isInRatPen();
    }

    private boolean exitRatPen()
    {
        WorldPoint playerLocation = Rs2Player.getWorldLocation();
        if (playerLocation == null)
        {
            return false;
        }

        WorldPoint gate = gatePos();
        if (playerLocation.distanceTo2D(gate) > GATE_REACH)
        {
            Rs2Walker.walkTo(gate, 1);
            Rs2Player.waitForWalking();
        }

        openRatGate();
        Rs2Walker.walkTo(RAT_PEN_OUTSIDE_TILE, 1);
        Rs2Player.waitForWalking();

        WorldPoint after = Rs2Player.getWorldLocation();
        return after != null && after.distanceTo2D(RAT_PEN_OUTSIDE_TILE) <= 2;
    }

    private static boolean hasAction(Rs2TileObjectModel object)
    {
        if (object == null)
        {
            return true;
        }

        ObjectComposition composition = object.getObjectComposition();
        if (composition == null || composition.getActions() == null)
        {
            return true;
        }

        String needle = "Open".toLowerCase(Locale.ROOT);
        return Arrays.stream(composition.getActions())
                .filter(Objects::nonNull)
                .noneMatch(a -> a.toLowerCase(Locale.ROOT).contains(needle));
    }

    private void wieldMeleeWeapon(Rs2NpcModel npc)
    {
        if (!Rs2Equipment.isWearing(BRONZE_SWORD))
        {
            if (!Rs2Inventory.hasItem(BRONZE_SWORD))
            {
                walkAndTalk(npc);
                return;
            }
            equipBronzeSword();
        }

        equipWoodenShieldIfNeeded();
    }

    private void ensureMeleeWeaponsWorn()
    {
        if (Rs2Equipment.isWearing(BRONZE_SWORD))
        {
            equipWoodenShieldIfNeeded();
            return;
        }

        if (Rs2Inventory.hasItem(BRONZE_SWORD))
        {
            equipBronzeSword();
        }

        equipWoodenShieldIfNeeded();
    }

    private void equipBronzeSword()
    {
        Rs2Tab.switchTo(InterfaceTab.INVENTORY);
        Rs2Random.waitEx(600, 100);
        Rs2Inventory.wield(BRONZE_SWORD);
        Rs2Random.waitEx(600, 100);
    }

    private void equipWoodenShieldIfNeeded()
    {
        if (Rs2Equipment.isWearing("Wooden shield") || !Rs2Inventory.hasItem("Wooden shield"))
        {
            return;
        }
        Rs2Inventory.wield("Wooden shield");
        Rs2Random.waitEx(600, 100);
    }

    private void meleeRat()
    {
        ensureMeleeWeaponsWorn();

        if (isInteractingWithGiantRat())
        {
            return;
        }

        if (!isInRatPen())
        {
            ensureInRatPen();
            return;
        }

        Rs2NpcModel targetNpc = nearestGiantRat(MELEE_SEARCH_REACH);
        if (targetNpc == null)
        {
            return;
        }

        WorldPoint npcLocation = targetNpc.getWorldLocation();
        WorldPoint playerLocation = Rs2Player.getWorldLocation();
        if (npcLocation == null || playerLocation == null)
        {
            return;
        }

        if (playerLocation.distanceTo2D(npcLocation) <= MELEE_ATTACK_REACH)
        {
            attackNpc(targetNpc, "Attack");
            return;
        }

        // Melee cannot hit across the pen; walk adjacent, then swing on the next tick.
        if (!Rs2Walker.walkTo(npcLocation, MELEE_ATTACK_REACH))
        {
            // The walker could not path to the rat's tile. Clicking Attack lets the game walk the
            // player itself, which avoids idling when a single tile is briefly unpatchable.
            attackNpc(targetNpc, "Attack");
        }
    }

    private void rangeRat()
    {

        if (isInRatPen())
        {
            exitRatPen();
            return;
        }

        if (!Rs2Equipment.isWearing("Shortbow") && Rs2Inventory.hasItem("Shortbow"))
        {
            Rs2Tab.switchTo(InterfaceTab.INVENTORY);
            Rs2Random.waitEx(600, 100);
            Rs2Inventory.wield("Shortbow");
            Rs2Random.waitEx(600, 100);
        }
        if (Rs2Inventory.hasItem("Bronze arrow"))
        {
            Rs2Inventory.wield("Bronze arrow");
            Rs2Random.waitEx(600, 100);
        }

        if (isInteractingWithGiantRat())
        {
            return;
        }

        if (attackNpc(nearestGiantRat(RANGE_RAT_REACH), "Attack"))
        {
            return;
        }

        WorldPoint playerLocation = Rs2Player.getWorldLocation();
        if (playerLocation != null && playerLocation.distanceTo2D(RANGE_STAND_TILE) > 2)
        {
            Rs2Walker.walkTo(RANGE_STAND_TILE, 1);
            Rs2Player.waitForWalking();
        }
    }

    public void gettingStarted()
    {
        int progress = tutorialProgress();
        Rs2NpcModel npc = Microbot.getRs2NpcCache().query().withId(NpcID.NEWBIE_BASICS_INSTRUCTOR).nearest();
        if (Rs2Dialogue.hasContinue())
        {
            return;
        }

        if (progress < 3)
        {
            if (Rs2Dialogue.isInDialogue())
            {
                Rs2Keyboard.typeString(Integer.toString(Rs2Random.between(1, 3)));
                return;
            }
            walkAndTalk(npc);
            return;
        }

        if (progress >= 8)
        {
            walkAndTalk(npc);
            return;
        }

        if (!toggledSettings)
        {
            Rs2Widget.clickWidget(164, 41);
            toggledSettings = true;
            Rs2Random.waitEx(1200, 300);
            return;
        }

        if (settings.isToggleMusic() && !toggledMusic)
        {
            toggledMusic = true;
            toggleSetting(Rs2Settings::turnOffMusic);
            return;
        }

        if (settings.isToggleRoofs() && !triedRoofs && !Rs2Settings.isHideRoofsEnabled())
        {
            triedRoofs = true;
            toggleSetting(() -> Rs2Settings.hideRoofs(false));
            return;
        }

        if (settings.isToggleShiftDrop() && !triedShiftDrop && !Rs2Settings.isDropShiftSettingEnabled())
        {
            triedShiftDrop = true;
            toggleSetting(() -> Rs2Settings.enableDropShiftSetting(false));
            return;
        }

        if (settings.isToggleLevelUp() && !triedLevelUp && Rs2Settings.isLevelUpNotificationsEnabled())
        {
            triedLevelUp = true;
            toggleSetting(() -> Rs2Settings.disableLevelUpNotifications(true));
            return;
        }

        Rs2Camera.setZoom(Rs2Random.between(400, 450));
        Rs2Random.waitEx(300, 100);
        Rs2Camera.setPitch(280);
        sleepUntil(() -> Rs2Camera.getPitch() > 250);
        walkAndTalk(npc);
    }

    private void toggleSetting(Runnable action)
    {
        try
        {
            action.run();
        }
        catch (Exception ex)
        {
            log.debug("Failed to apply a Tutorial Island QoL setting", ex);
        }
        Rs2Random.waitEx(1200, 300);
    }

    public void survivalGuide()
    {
        int progress = tutorialProgress();
        Rs2NpcModel npc = Microbot.getRs2NpcCache().query().withId(NpcID.NEWBIE_SURVIVAL_INSTRUCTOR).nearest();
        if (progress == 10 || progress == 20 || progress == 60)
        {
            walkAndTalk(npc);
        }
        else if (progress < 40)
        {
            Rs2Random.waitEx(1200, 300);
            Rs2Widget.clickWidget(Rs2Widget.findWidget("Inventory", true));
            Rs2Random.waitEx(1200, 300);
        }
        else if (progress < 50)
        {
            fishShrimp();
        }
        else if (progress < 70)
        {
            Rs2Widget.clickWidget(Rs2Widget.findWidget("Skills", true));
            Rs2Random.waitEx(1200, 300);
            walkAndTalk(npc);
        }
        else if (progress <= 90)
        {
            if (!Rs2Inventory.hasItem("Bronze Axe") || !Rs2Inventory.hasItem("Tinderbox"))
            {
                walkAndTalk(npc);
                return;
            }

            if (!Rs2Inventory.contains(false, "shrimps"))
            {
                fishShrimp();
                return;
            }

            var fire = Microbot.getRs2TileObjectCache().query().withId(ObjectID.FIRE).nearest();
            if (!Rs2Inventory.contains("Logs") && (fire == null || Rs2Player.getRealSkillLevel(Skill.WOODCUTTING) == 0))
            {
                cutTree();
                return;
            }

            if (fire == null)
            {
                lightFire();
                return;
            }

            Rs2Inventory.useItemOnObject(RAW_SHRIMPS_2514, ObjectID.FIRE);
        }
    }

    public void mageGuide()
    {
        int progress = tutorialProgress();
        Rs2NpcModel npc = Microbot.getRs2NpcCache().query().withId(NpcID.NEWBIE_MAGIC_INSTRUCTOR).nearest();
        if (progress == 610 || progress == 620)
        {
            WorldPoint fallback = new WorldPoint(3141, 3088, 0);
            WorldPoint target = npc == null || npc.getWorldLocation() == null ? fallback : npc.getWorldLocation();
            if (Rs2Player.distanceTo(target) > 8)
            {
                Rs2Walker.walkTo(target, 8);
            }
            else
            {
                walkAndTalk(npc);
            }
        }
        else if (progress == 630)
        {
            Rs2Widget.clickWidget(Rs2Widget.findWidget("Magic", true));
            Rs2Random.waitEx(1200, 300);
        }
        else if (progress == 640)
        {
            walkAndTalk(npc);
        }
        else if (progress == 650)
        {
            widgetCast();
        }
        else if (progress == 680)
        {
            if (Rs2Tab.getCurrentTab() != InterfaceTab.MAGIC)
            {
                Rs2Tab.switchTo(InterfaceTab.MAGIC);
                Rs2Random.waitEx(600, 100);
            }

            Widget homeTeleport = Rs2Widget.findWidget("Lumbridge Home Teleport", true);
            if (homeTeleport != null)
            {
                Rs2Widget.clickWidget(homeTeleport);
                sleepUntil(() -> {
                    WorldPoint location = Rs2Player.getWorldLocation();
                    return location != null && location.getX() >= 3200;
                }, 15000);
            }
        }
        else if (progress >= 660)
        {
            if (Rs2Dialogue.isInDialogue())
            {
                if (Rs2Dialogue.hasSelectAnOption())
                {
                    if (Rs2Dialogue.keyPressForDialogueOption("Yes, I'd like to go to the mainland")) return;
                    if (Rs2Dialogue.keyPressForDialogueOption("Yes, send me to the mainland")) return;
                    if (Rs2Dialogue.keyPressForDialogueOption("No, I'm not planning to do that.")) return;
                    if (Rs2Dialogue.keyPressForDialogueOption("Yes")) return;
                    Rs2Dialogue.keyPressForDialogueOption(1);
                    return;
                }
                Rs2Dialogue.clickContinue();
                return;
            }
            walkAndTalk(npc);
        }
    }

    public void prayerGuide()
    {
        int progress = tutorialProgress();
        Rs2NpcModel npc = Microbot.getRs2NpcCache().query().withId(NpcID.BROTHER_NOOB).nearest();
        if (progress == 640 || progress == 550 || progress == 540)
        {
            Rs2Walker.walkTo(new WorldPoint(3124, 3106, 0));
            walkAndTalk(npc);
        }
        else if (progress == 560)
        {
            Rs2Widget.clickWidget(Rs2Widget.findWidget("Prayer", true));
            Rs2Random.waitEx(1200, 300);
        }
        else if (progress == 570 || progress == 600)
        {
            walkAndTalk(npc);
        }
        else if (progress == 580)
        {
            Rs2Widget.clickWidget(Rs2Widget.findWidget("Friends list", true));
            Rs2Random.waitEx(1200, 300);
        }
    }

    public void bankerGuide()
    {
        int progress = tutorialProgress();
        Rs2NpcModel npc = Microbot.getRs2NpcCache().query().withId(NpcID.NEWBIE_ACCOUNT_INSTRUCTOR).nearest();
        if (progress == 510)
        {
            Microbot.getRs2TileObjectCache().query().interact(ObjectID.NEWBIEBANKBOOTH);
            sleepUntil(() -> tutorialProgress() != 510);
            return;
        }

        if (progress == 520)
        {
            if (Rs2Widget.isWidgetVisible(928, 4))
            {
                Rs2Widget.clickWidget(928, 4);
                Rs2Random.waitEx(1200, 300);
                return;
            }

            if (Rs2Widget.isWidgetVisible(289, 5))
            {
                Widget widgetOptions = Rs2Widget.getWidget(289, 4);
                if (widgetOptions != null && widgetOptions.getDynamicChildren() != null)
                {
                    for (Widget option : widgetOptions.getDynamicChildren())
                    {
                        String text = option.getText();
                        if ("Want more bank space?".equalsIgnoreCase(text))
                        {
                            Rs2Widget.clickWidget(289, 7);
                            Rs2Random.waitEx(1200, 300);
                            break;
                        }
                    }
                }
            }

            Rs2Bank.closeBank();
            sleepUntil(() -> !Rs2Bank.isOpen());
            Microbot.getRs2TileObjectCache().query().interact(ObjectID.POLLBOOTH_GREEN);
            sleepUntil(() -> tutorialProgress() != 520 || Rs2Widget.isWidgetVisible(928, 4));
            return;
        }

        if (progress == 525 || progress == 530)
        {
            if (Rs2Widget.isWidgetVisible(928, 4))
            {
                Rs2Widget.clickWidget(928, 4);
                Rs2Random.waitEx(1200, 300);
                return;
            }

            if (Rs2Widget.isWidgetVisible(310, 2))
            {
                Widget widgetOptions = Rs2Widget.getWidget(310, 2);
                if (widgetOptions != null && widgetOptions.getDynamicChildren() != null)
                {
                    for (Widget option : widgetOptions.getDynamicChildren())
                    {
                        String[] actions = option.getActions();
                        if (actions != null && Arrays.stream(actions).anyMatch("close"::equalsIgnoreCase))
                        {
                            Rs2Widget.clickWidget(option);
                            Rs2Random.waitEx(1200, 300);
                            break;
                        }
                    }
                }
            }

            walkAndTalk(npc);
            return;
        }

        if (progress == 531)
        {
            Rs2Widget.clickWidget(Rs2Widget.findWidget("Account Management", true));
            Rs2Random.waitEx(1200, 300);
            return;
        }

        if (progress == 532)
        {
            if (Rs2Dialogue.isInDialogue())
            {
                Rs2Dialogue.clickContinue();
                return;
            }
            walkAndTalk(npc);
        }
    }

    public void combatGuide()
    {
        int progress = tutorialProgress();
        Rs2NpcModel npc = Microbot.getRs2NpcCache().query().withId(NpcID.NEWBIE_COMBAT_INSTRUCTOR).nearest();
        if (progress <= 370)
        {
            Rs2Walker.walkTo(new WorldPoint(
                    Rs2Random.between(3106, 3108), Rs2Random.between(9508, 9510), 0));
            Rs2Player.waitForWalking();
            walkAndTalk(npc);
        }
        else if (progress <= 410)
        {
            if (Rs2Dialogue.isInDialogue())
            {
                Rs2Dialogue.clickContinue();
                return;
            }

            Rs2Widget.clickWidget(Rs2Widget.findWidget("Worn Equipment", true));
            Rs2Random.waitEx(1200, 300);
            Rs2Widget.clickWidget(387, 1);
            sleepUntil(() -> Rs2Widget.getWidget(84, 1) != null);
            Rs2Random.waitEx(1200, 300);
            Rs2Widget.clickWidget("Bronze dagger");
            Rs2Random.waitEx(2400, 300);

            if (Rs2Widget.isWidgetVisible(84, 3))
            {
                Widget widgetOptions = Rs2Widget.getWidget(84, 3);
                if (widgetOptions != null && widgetOptions.getDynamicChildren() != null)
                {
                    for (Widget option : widgetOptions.getDynamicChildren())
                    {
                        String[] actions = option.getActions();
                        if (actions != null && Arrays.stream(actions).anyMatch("close"::equalsIgnoreCase))
                        {
                            Rs2Widget.clickWidget(option);
                            Rs2Random.waitEx(1200, 300);
                            break;
                        }
                    }
                }
            }

            walkAndTalk(npc);
        }
        else if (progress <= 470 && Rs2Dialogue.isInDialogue())
        {
            Rs2Dialogue.clickContinue();
        }
        else if (progress == 500)
        {
            WorldPoint playerLocation = Rs2Player.getWorldLocation();
            if (playerLocation == null)
            {
                return;
            }
            Rs2Walker.walkTo(new WorldPoint(3111, 9526, playerLocation.getPlane()));
            Rs2Player.waitForWalking();
            Microbot.getClientThread().invoke(() ->
                    Microbot.getRs2TileObjectCache().query().withName("Ladder").interact("Climb-up"));
            sleepUntil(() -> tutorialProgress() != 500);
        }
        else if (progress == 480 || progress == 490)
        {
            rangeRat();
        }
        else if (progress == 470)
        {
            if (exitRatPen())
            {
                walkAndTalk(npc);
            }
        }
        else if (progress >= 440 && progress <= 460)
        {
            meleeRat();
        }
        else if (progress == 430)
        {
            Rs2Widget.clickWidget(Rs2Widget.findWidget("Combat Options", true));
            Rs2Random.waitEx(1200, 300);
        }
        else if (progress == 420)
        {
            wieldMeleeWeapon(npc);
        }
    }

    public void miningGuide()
    {
        int progress = tutorialProgress();
        Rs2NpcModel npc = Microbot.getRs2NpcCache().query().withId(NpcID.NEWBIE_MINING_INSTRUCTOR).nearest();
        if (progress == 260)
        {
            Rs2Walker.walkTo(new WorldPoint(
                    Rs2Random.between(3082, 3085), Rs2Random.between(9502, 9505), 0));
            walkAndTalk(npc);
            return;
        }

        if (Rs2Inventory.contains("Bronze dagger"))
        {
            Microbot.getRs2TileObjectCache().query().interact(ObjectID.NEWBIEDOOR4R, "Open");
            sleepUntil(() -> tutorialProgress() > 360);
            return;
        }

        if (Rs2Inventory.contains("Bronze bar") && Rs2Inventory.contains("Hammer"))
        {
            Microbot.getClientThread().invoke(() ->
                    Microbot.getRs2TileObjectCache().query().withName("Anvil").interact("Smith"));
            sleepUntil(Rs2Widget::isSmithingWidgetOpen);
            Rs2Widget.clickWidget(312, 9);
            Rs2Random.waitEx(1200, 300);
            sleepUntil(() -> Rs2Inventory.contains("Bronze dagger") && !Rs2Player.isAnimating(1800));
            return;
        }

        if (Rs2Inventory.contains("Bronze bar"))
        {
            walkAndTalk(npc);
            return;
        }

        if (Rs2Inventory.contains("Bronze pickaxe")
                && (!Rs2Inventory.contains("Copper ore") || !Rs2Inventory.contains("Tin ore")))
        {
            List<Integer> rockIds = new ArrayList<>();
            if (!Rs2Inventory.contains("Copper ore"))
            {
                rockIds.add(ObjectID.NEWBIECOPPERROCK);
            }
            if (!Rs2Inventory.contains("Tin ore"))
            {
                rockIds.add(ObjectID.NEWBIETINROCK);
            }
            Collections.shuffle(rockIds);
            int rockId = rockIds.get(0);
            Microbot.getRs2TileObjectCache().query().interact(rockId, "Mine");
            sleepUntil(() -> {
                String ore = rockId == ObjectID.NEWBIECOPPERROCK ? "Copper ore" : "Tin ore";
                return Rs2Inventory.contains(ore) && !Rs2Player.isAnimating(1800);
            });
            return;
        }

        if (Rs2Inventory.contains("Copper ore") && Rs2Inventory.contains("Tin ore"))
        {
            List<Integer> ores = new ArrayList<>(Arrays.asList(TIN_ORE, COPPER_ORE));
            Collections.shuffle(ores);
            Rs2Inventory.useItemOnObject(ores.get(0), ObjectID.NEWBIEFURNACE);
            sleepUntil(() -> Rs2Inventory.contains("Bronze bar") && !Rs2Player.isAnimating(1800));
        }
    }

    public void questGuide()
    {
        int progress = tutorialProgress();
        Rs2NpcModel npc = Microbot.getRs2NpcCache().query().withId(NpcID.NEWBIE_QUEST_INSTRUCTOR).nearest();
        if (progress == 200 || progress == 210)
        {
            Rs2Walker.walkTo(new WorldPoint(
                    Rs2Random.between(3083, 3086), Rs2Random.between(3127, 3129), 0));
            Microbot.getRs2TileObjectCache().query().interact(ObjectID.NEWBIE_DOOR4, "Open");
            Rs2Random.waitEx(1200, 300);
        }
        else if (progress == 220 || progress == 240)
        {
            walkAndTalk(npc);
        }
        else if (progress == 230)
        {
            Rs2Widget.clickWidget(Rs2Widget.findWidget("Quest List", true));
            Rs2Random.waitEx(1200, 300);
        }
        else
        {
            Rs2Tab.switchTo(InterfaceTab.INVENTORY);
            Rs2Random.waitEx(600, 100);
            Microbot.getRs2TileObjectCache().query().interact(ObjectID.NEWBIELADDERTOP1, "Climb-down");
            Rs2Random.waitEx(2400, 100);
        }
    }

    public void cookingGuide()
    {
        int progress = tutorialProgress();
        Rs2NpcModel npc = Microbot.getRs2NpcCache().query().withId(NpcID.NEWBIE_COOK_INSTRUCTOR).nearest();
        if (progress == 120)
        {
            Rs2Random.waitEx(1200, 300);
            Rs2Keyboard.keyPress(KeyEvent.VK_ESCAPE);
            Microbot.getRs2TileObjectCache().query().interact(ObjectID.NEWBIEGATECLOSEDL2, "Open");
            sleepUntil(() -> tutorialProgress() != 120);
        }
        else if (progress == 130)
        {
            Microbot.getRs2TileObjectCache().query().interact(ObjectID.NEWBIE_DOOR2, "Open");
            sleepUntil(() -> tutorialProgress() != 130);
        }
        else if (progress == 140)
        {
            walkAndTalk(npc);
        }
        else if (progress >= 150 && progress < 200)
        {
            if (Rs2Inventory.hasItem(BREAD_2309))
            {
                if (Microbot.getRs2TileObjectCache().query().interact(ObjectID.NEWBIE_DOOR3, "Open"))
                {
                    Rs2Random.waitEx(2400, 100);
                }
                return;
            }

            if (Rs2Inventory.hasItem(BREAD_DOUGH_2307))
            {
                if (Rs2Inventory.useItemOnObject(BREAD_DOUGH_2307, ObjectID.NEWBIERANGE)
                        && !sleepUntil(() -> Rs2Inventory.hasItem(BREAD_2309), 5000))
                {
                    Rs2Inventory.deselect();
                }
                return;
            }

            if (Rs2Inventory.hasItem(BUCKET_OF_WATER_1929)
                    && Rs2Inventory.hasItem(POT_OF_FLOUR_1933, NEWBIE_POT_FLOUR_2516))
            {
                if (Rs2Inventory.combine("Bucket of water", "Pot of flour"))
                {
                    sleepUntil(() -> Rs2Inventory.hasItem(BREAD_DOUGH_2307), 2000);
                }
                return;
            }

            walkAndTalk(npc);
        }
    }

    public void lightFire()
    {
        if (Rs2Player.isStandingOnGameObject())
        {
            WorldPoint walkable = Rs2Tile.getNearestWalkableTileWithLineOfSight(Rs2Player.getWorldLocation());
            if (walkable != null)
            {
                Rs2Walker.walkFastCanvas(walkable);
                Rs2Player.waitForWalking();
            }
        }
        Rs2Inventory.combine("Logs", "Tinderbox");
        sleepUntil(() -> !Rs2Inventory.hasItem("Logs") && !Rs2Player.isAnimating(2400));
    }

    public void cutTree()
    {
        Microbot.getClientThread().invoke(() ->
                Microbot.getRs2TileObjectCache().query().withName("Tree").interact("Chop down"));
        sleepUntil(() -> Rs2Inventory.hasItem("Logs") && !Rs2Player.isAnimating(2400));
    }

    public void fishShrimp()
    {
        Microbot.getRs2NpcCache().query().withId(NpcID._0_48_48_NEWBIEFISHING).interact("Net");
        sleepUntil(() -> Rs2Inventory.contains(false, "shrimps"));
    }

    private void widgetCast()
    {
        if (Rs2Player.isAnimating() || Rs2Player.getInteracting() != null || walkToChickenStandIfNeeded())
        {
            return;
        }

        Widget windStrike = Rs2Widget.findWidget("Wind Strike", null, true);
        if (windStrike == null)
        {
            windStrike = Rs2Widget.getWidget(218, 11);
        }
        if (windStrike == null)
        {
            return;
        }

        if (isWidgetHidden(windStrike))
        {
            Widget magicTab = Rs2Widget.findWidget("Magic", true);
            if (magicTab != null)
            {
                Rs2Widget.clickWidget(magicTab);
                Rs2Random.waitEx(200, 50);
            }

            windStrike = Rs2Widget.getWidget(218, 8);
            if (windStrike == null)
            {
                windStrike = Rs2Widget.findWidget("Wind Strike", null, true);
            }
            if (windStrike == null || isWidgetHidden(windStrike))
            {
                return;
            }
        }

        Rs2Widget.clickWidget(windStrike);
        Rs2Random.waitEx(150, 50);

        Rs2NpcModel chicken = pickNpc("chicken");
        if (chicken == null)
        {
            badTargets.clear();
            return;
        }

        if (attackNpc(chicken, "Cast"))
        {
            sleepUntil(() -> Rs2Player.isAnimating() || tutorialProgress() != 650, 2000);
        }
    }

    private boolean walkToChickenStandIfNeeded()
    {
        WorldPoint playerLocation = Rs2Player.getWorldLocation();
        if (playerLocation != null && playerLocation.distanceTo2D(CHICKEN_STAND) <= CHICKEN_STAND_REACH)
        {
            return false;
        }

        Rs2Walker.walkTo(CHICKEN_STAND, CHICKEN_STAND_REACH);
        Rs2Player.waitForWalking();
        return true;
    }

    private boolean isWidgetHidden(Widget widget)
    {
        try
        {
            return Rs2Widget.isHidden(widget.getId());
        }
        catch (Exception ex)
        {
            log.debug("Unable to read widget visibility for {}", widget.getId(), ex);
            return true;
        }
    }

    public enum Status
    {
        NAME,
        CHARACTER,
        GETTING_STARTED,
        SURVIVAL_GUIDE,
        COOKING_GUIDE,
        QUEST_GUIDE,
        MINING_GUIDE,
        COMBAT_GUIDE,
        BANKER_GUIDE,
        PRAYER_GUIDE,
        MAGE_GUIDE,
        FINISHED
    }
}

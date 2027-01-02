package net.runelite.client.plugins.microbot.viruzosbot;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import lombok.Getter;
import net.runelite.api.Actor;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.GrandExchangeOffer;
import net.runelite.api.GrandExchangeOfferState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.MenuAction;
import net.runelite.api.NPC;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldArea;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.plugins.microbot.api.npc.models.Rs2NpcModel;
import net.runelite.client.plugins.microbot.api.tileitem.models.Rs2TileItemModel;
import net.runelite.client.plugins.microbot.globval.enums.InterfaceTab;
import net.runelite.client.plugins.microbot.util.Global;
import net.runelite.client.plugins.microbot.util.bank.Rs2Bank;
import net.runelite.client.plugins.microbot.util.combat.Rs2Combat;
import net.runelite.client.plugins.microbot.util.dialogues.Rs2Dialogue;
import net.runelite.client.plugins.microbot.util.equipment.Rs2Equipment;
import net.runelite.client.plugins.microbot.util.grandexchange.Rs2GrandExchange;
import net.runelite.client.plugins.microbot.util.inventory.Rs2Inventory;
import net.runelite.client.plugins.microbot.util.inventory.Rs2ItemModel;
import net.runelite.client.plugins.microbot.util.magic.Rs2CombatSpells;
import net.runelite.client.plugins.microbot.util.magic.Rs2Magic;
import net.runelite.client.plugins.microbot.util.magic.Rs2Spells;
import net.runelite.client.plugins.microbot.util.menu.NewMenuEntry;
import net.runelite.client.plugins.microbot.util.misc.Rs2UiHelper;
import net.runelite.client.plugins.microbot.util.player.Rs2Player;
import net.runelite.client.plugins.microbot.util.tabs.Rs2Tab;
import net.runelite.client.plugins.microbot.util.walker.Rs2Walker;
import net.runelite.client.plugins.microbot.util.widget.Rs2Widget;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SelfSufficientStartup {
    private static final Logger log = LoggerFactory.getLogger(SelfSufficientStartup.class);

    private static final int DUKE_NPC_ID = 815;

    private static final int AIR_TALISMAN_ID = 1438;

    private static final int AIR_TALISMAN_NOTED = 1439;

    private static final int ONBOARDING_TIP_GROUP = 664;

    private static final int ONBOARDING_TIP_CLOSE_CHILD = 29;

    private static final int BANK_TUTORIAL_GROUP = 12;

    private static final int BANK_TUTORIAL_CONTAINER_CHILD = 108;

    private static final int SCREENHIGHLIGHT_CLOSE_CHILD = 29;

    private static final WorldPoint DUKE_TILE = new WorldPoint(3209, 3225, 1);

    private static final WorldPoint DROP_TILE = new WorldPoint(3210, 3225, 1);

    private static final WorldPoint STAND_TILE = new WorldPoint(3209, 3224, 1);

    private static final String MAGE_HEAD_NAME = "Blue wizard hat";

    private static final int MAGE_HEAD_ID = 579;

    private static final String LEATHER_COWL_NAME = "Leather cowl";

    private static final int LEATHER_COWL_ID = 1167;

    private static final String COIF_NAME = "Coif";

    private static final int COIF_ID = 1169;

    private static final String BLUE_PARTYHAT_NAME = "Blue partyhat";

    private static final int BLUE_PARTYHAT_ID = 1042;

    private static final int RANGED_HEAD_LEVEL = 20;

    private static final int HEAD_GEAR_BUY_PRICE = 1000;

    private static final String[] GEAR_NAMES = new String[]{MAGE_HEAD_NAME, "Staff of air", "Blue wizard robe", "Blue skirt", "Wooden shield", "Amulet of power"};

    private static final int[] GEAR_IDS = new int[]{MAGE_HEAD_ID, 1381, 577, 1011, 1171, 1731};

    private static final int[] GEAR_BUY_PRICE = new int[]{HEAD_GEAR_BUY_PRICE, 1500, 1000, 1000, 500, 3000};

    private static final String[] RANGED_GEAR_NAMES = new String[]{
            LEATHER_COWL_NAME, "Shortbow", "Oak shortbow", "Willow shortbow", "Maple shortbow", "Maple longbow",
            "Leather body", "Studded body", "Leather chaps", "Studded chaps", "Leather vambraces", "Leather boots", "Amulet of power"
    };

    private static final int[] RANGED_GEAR_IDS = new int[]{
            LEATHER_COWL_ID, 841, 843, 849, 853, 851, 1129, 1133, 1095, 1097, 1063, 1061, 1731
    };

    private static final int[] RANGED_GEAR_BUY_PRICE = new int[]{
            HEAD_GEAR_BUY_PRICE, 1000, 200, 600, 1000, 1000, 500, 1000, 500, 1000, 500, 100, 3000
    };

    private static final int IRON_ARROW_ID = 884;
    private static final int MITHRIL_ARROW_ID = 888;
    private static final String IRON_ARROW_NAME = "Iron arrow";
    private static final String MITHRIL_ARROW_NAME = "Mithril arrow";
    private static final int IRON_ARROW_TARGET = 1000;
    private static final int MITHRIL_ARROW_BUY_LIMIT = 1500;
    private static final int CLAN_WARS_MITHRIL_ARROW_BUY_LIMIT = 2000;

    // At Clan Wars with this many mithril arrows (worn + carried) startup can be skipped entirely.
    public static final int CLAN_WARS_FFA_MITHRIL_ARROW_THRESHOLD = 500;
    private static final int IRON_ARROW_BUY_PRICE = 5;
    private static final int MITHRIL_ARROW_BUY_PRICE = 6;
    private static final int AMMO_MAX_BUMP = 2;
    private static final long AMMO_FILL_WAIT_MS = 20000L;
    private static final int OAK_SHORTBOW_LEVEL = 5;
    private static final int WILLOW_SHORTBOW_LEVEL = 20;
    private static final int MAPLE_LONGBOW_LEVEL = 30;
    private static final int WILLOW_SHORTBOW_ID = 849;
    private static final int MAPLE_LONGBOW_ID = 851;
    private static final int MAPLE_SHORTBOW_ID = 853;

    private static final String ADAMANT_CHAINBODY_NAME = "Adamant chainbody";
    private static final int ADAMANT_CHAINBODY_ID = 1111;
    private static final int ADAMANT_CHAINBODY_BUY_PRICE = 3000;
    private static final String RUNE_CHAINBODY_NAME = "Rune chainbody";
    private static final int RUNE_CHAINBODY_ID = 1113;
    private static final int RUNE_CHAINBODY_BUY_PRICE = 30000;
    private static final String GREEN_DHIDE_CHAPS_NAME = "Green d'hide chaps";
    private static final int GREEN_DHIDE_CHAPS_ID = 1099;
    private static final int GREEN_DHIDE_CHAPS_BUY_PRICE = 2000;
    private static final String GREEN_DHIDE_VAMBRACES_NAME = "Green d'hide vambraces";
    private static final int GREEN_DHIDE_VAMBRACES_ID = 1065;
    private static final int GREEN_DHIDE_VAMBRACES_BUY_PRICE = 1500;
    private static final int RANGED_ADAMANT_CHAINBODY_LEVEL = 30;
    private static final int RANGED_RUNE_CHAINBODY_LEVEL = 40;
    private static final int RANGED_GREEN_DHIDE_LEVEL = 40;

    public static final int MELEE_SKILL_THRESHOLD = 40;

    private static final int[][] MELEE_GEAR_SLOT_IDS = new int[][]{
            {1042},             // Blue partyhat
            {1113, 1123},       // Rune chainbody / Adamant platebody
            {1079, 1073},       // Rune platelegs / Adamant platelegs
            {1201, 1185, 1199}, // Rune kiteshield / Rune sq shield / Adamant kiteshield
            {1731},             // Amulet of power
            {4351},             // Team-19 cape
            {2922},             // Yellow gloves
            {2914},             // Yellow boots
            {1333}              // Rune scimitar (the only accepted melee weapon)
    };

    private static final int MIND_RUNE_ID = 558;

    private static final int WATER_RUNE_ID = 555;

    private static final int CHAOS_RUNE_ID = 562;

    private static final int DEATH_RUNE_ID = 560;

    private static final int LAW_RUNE_ID = 563;

    private static final int RUNE_MED_HELM_ID = 1147;

    private static final int TELEGRAB_LOOT_DISTANCE = 10;

    private static final int DEATH_RUNE_TELEGRAB_MIN_QTY = 30;

    private static final long TELEGRAB_FAIL_BACKOFF_MS = 15000L;

    private static final String MIND_RUNE_NAME = "Mind rune";

    private static final String WATER_RUNE_NAME = "Water rune";

    private static final String CHAOS_RUNE_NAME = "Chaos rune";

    private static final String LAW_RUNE_NAME = "Law rune";

    private static final int MIND_RUNE_TARGET = 3000;

    private static final int ENDGAME_MIND_RUNE_TARGET = 6000;

    private static final int ENDGAME_COIN_BUFFER = 1000;

    private static final int WATER_RUNE_TARGET = 2000;

    private static final int CHAOS_RUNE_TARGET = 200;

    private static final int LAW_RUNE_TARGET = 15;

    private static final int MIND_RUNE_BUY_PRICE = 4;

    private static final int WATER_RUNE_BUY_PRICE = 5;

    private static final int RUNE_MAX_BUMP = 3;

    private static final long RUNE_FILL_WAIT_MS = 20000L;

    private static final int GEAR_MAX_BUMP = 2;

    private static final long GEAR_FILL_WAIT_MS = 20000L;

    private static final int MAGIC_TARGET = 40;

    private static final int RANGED_TARGET = 31;

    private static final int RANGED_DEFENCE_TARGET = 20;

    private static final int MAGE_DEFENCE_TARGET = 30;

    public static final int TOTAL_LEVEL_TARGET = 100;

    private static final int WATER_STRIKE_MAGIC_LEVEL = 5;

    private static final int WATER_BOLT_MAGIC_LEVEL = 23;

    private static final int TELEKINETIC_GRAB_MAGIC_LEVEL = 33;

    private static final int DEFENSIVE_CASTING_ON = 1;

    private static final int TALISMAN_SELL_PRICE = 120;

    private static final int TALISMAN_SELL_STEP = 5;

    private static final int TALISMAN_SELL_MIN_PRICE = 80;

    private static final long TALISMAN_SELL_WAIT_MS = 8000L;

    private static final WorldPoint CLAN_WARS_TILE = new WorldPoint(3150, 3635, 0);

    private static final WorldPoint LOBBY_TILE = new WorldPoint(3133, 3630, 0);

    private static final WorldArea LOBBY_AREA = new WorldArea(3128, 3625, 11, 11, 0);

    private static final int CLAN_WARS_ARRIVAL_DISTANCE = 40;

    private static final String CLAN_WARS_MINIGAME = "Clan Wars";

    private static final int GROUPING_BUTTON_COMPONENT_ID = 46333957; // 707.5

    private static final int DROPDOWN_BUTTON_COMPONENT_ID = 4980760; // 76.24

    private static final long MINIGAME_LIST_WAIT_MS = 3000L;

    private static final int CLAN_WARS_LOADOUT_MAX_TRIES = 40;

    // Each cycle deposits + re-withdraws the whole kit, so a piece that can never be worn
    // (wrong variant banked, unmet requirement, untradeable override) must not loop forever.
    private static final int EQUIP_GEAR_MAX_TRIES = 12;

    private static final int MINIGAME_LIST = 4980758; // 76.22

    private static final int SELECTED_MINIGAME = 4980747; // 76.11

    private static final int MINIGAME_TELEPORT_BUTTON = 4980768; // 76.32

    private static final Object[] GROUPING_SELECTED_OP = new Object[]{489, 0, 0};

    private static final int[] MINIGAME_TELEPORT_GRAPHICS = new int[]{800, 802, 803, 804};

    static int TALISMAN_BATCHES = 12;

    static final int RESTOCK_BATCHES = 10;

    private static final int PICKUP_MAX_MISSES_PER_PASS = 5;

    private static final int PICKUP_MAX_FAILED_PASSES = 3;

    // Ground talismans dropped on the same tile merge into one stacked ground item. Count and move
    // them by quantity, never per click, otherwise the pile and the inventory drift apart.
    private static final int GROUND_PICKUP_RADIUS = 3;

    // Safety net only: re-drop the pile well before anything can despawn. Adding to a stack already
    // refreshes it, so this only matters when farming stalls for a while.
    private static final long GROUND_REFRESH_INTERVAL_MS = 90000L;

    private static final long DUKE_DIALOGUE_TIMEOUT_MS = 20000L;

    private static final int[] KEEP_ITEM_IDS = new int[]{
            MIND_RUNE_ID, WATER_RUNE_ID, CHAOS_RUNE_ID, DEATH_RUNE_ID, LAW_RUNE_ID, RUNE_MED_HELM_ID,
            MAGE_HEAD_ID, BLUE_PARTYHAT_ID, 1381, 577, 1011, 2922, 2914, 4351, 1171, 1731
    };

    private static final int[] RANGED_KEEP_ITEM_IDS = new int[]{
            IRON_ARROW_ID, MITHRIL_ARROW_ID,
            LEATHER_COWL_ID, COIF_ID, BLUE_PARTYHAT_ID, 1129, 1133, 1095, 1097, 1063, 1061, 1731,
            ADAMANT_CHAINBODY_ID, RUNE_CHAINBODY_ID, GREEN_DHIDE_CHAPS_ID, GREEN_DHIDE_VAMBRACES_ID,
            841, 843, 849, 853, 851
    };

    private static final WorldPoint LUMBRIDGE = new WorldPoint(3222, 3218, 0);

    private static final WorldPoint COW_CENTER = new WorldPoint(3199, 3291, 0);
    private static final WorldPoint COW_GATE = new WorldPoint(3197, 3282, 0);
    private static final WorldPoint COW_OUTSIDE = new WorldPoint(3196, 3282, 0);

    private static final String COW_NAME = "Cow";

    private static final String HOME_TELEPORT_SPELL = "Lumbridge Home Teleport";
    private static final int HOME_TELEPORT_MAX_TRIES = 3;

    private static final int HP_BREAK_ENTER = 5;
    private static final double HP_BREAK_RESUME_PERCENT = 80.0;

    private static final int RAPID_STYLE_CHILD = 10;   // combat widget 593
    private static final int LONGRANGE_STYLE_CHILD = 18;
    private static final int LONGRANGE_STYLE_VALUE = 3;
    private static final int RAPID_STYLE_VALUE = 1;

    private static final WorldPoint WIZARD_TOWER_BOTTOM = new WorldPoint(3105, 3160, 0);

    private static final WorldPoint WIZARD_TOWER_TOP = new WorldPoint(3109, 3162, 2);

    private static final int WIZARD_TOWER_MIN_X = 3104;

    private static final int WIZARD_TOWER_MAX_X = 3115;

    private static final int WIZARD_TOWER_MIN_Y = 3156;

    private static final int WIZARD_TOWER_MAX_Y = 3168;

    private static final String LESSER_DEMON_NAME = "Lesser demon";

    public enum TrainingStyle {
        MAGE, RANGED
    }

    @Getter
    private TrainingStyle trainingStyle = TrainingStyle.MAGE;

    private int batchesThisRun = 3;

    private int talismanSellPrice = TALISMAN_SELL_PRICE;

    private long talismanSellOfferAt = 0L;

    private int talismanSoldQty = 0;

    private boolean restockFresh = false;

    private boolean returnToClanWarsAfterRestock = false;

    private boolean resumeTrainingAfterRestock = false;

    private boolean bankChecked = false;

    public boolean restock = false;

    public volatile boolean farm = false;

    public boolean endgame = false;

    public enum Phase {
        HOME_TELEPORT, BANK_CHECK, BANK_ITEMS, GO_TO_DUKE, FARM_TALISMANS, BANK_NOTE_BATCH, WALK_TO_GE, SELL_TALISMANS, BUY_GEAR, BUY_RUNES, EQUIP_GEAR, TRAIN_TELEPORT, TRAIN_WALK, TRAIN, FINALIZE, TELEPORT_CLAN_WARS, WALK_TO_LOBBY, DONE
    }

    public Phase phase = Phase.BANK_ITEMS;

    public int talismanBatch = 1;

    private int gearIndex = 0;

    private int groundDropCount = 0;

    private int dropsSinceLastRefresh = 0;

    private int pickupRetryCount = 0;

    private long lastGroundRefreshAt = 0L;

    private int clanWarsTeleportTries = 0;

    private boolean clanWarsLoadoutWithdrawn = false;

    private boolean equipGearWithdrawn = false;

    private int equipGearTries = 0;

    private int clanWarsLoadoutTries = 0;

    private int lobbyWalkTries = 0;

    private final Map<Integer, Integer> runePrice = new HashMap<>();

    private final Map<Integer, Long> runeOfferAt = new HashMap<>();

    private final Map<Integer, Boolean> runeOfferPlaced = new HashMap<>();

    private final Map<Integer, Integer> ammoPrice = new HashMap<>();

    private final Map<Integer, Long> ammoOfferAt = new HashMap<>();

    private final Map<Integer, Boolean> ammoOfferPlaced = new HashMap<>();

    private final Map<String, Integer> gearPriceOverride = new HashMap<>();

    private final Map<String, Long> gearOfferAt = new HashMap<>();

    private final Map<String, Boolean> gearOfferPlaced = new HashMap<>();

    private final Set<String> gearGaveUp = new HashSet<>();

    private int batchTarget() {
        if (this.restock || this.farm || this.endgame) {
            int fit = Rs2Inventory.emptySlotCount() + Rs2Inventory.itemQuantity(AIR_TALISMAN_ID);
            return Math.max(1, Math.min(28, fit));
        }
        return (this.talismanBatch == 1) ? 28 : 27;
    }

    private int coins() {
        return Rs2Inventory.itemQuantity("Coins");
    }

    private int bankedCoins() {
        return Rs2Bank.isOpen() ? Rs2Bank.count("Coins") : 0;
    }

    private int totalCoinPurse() {
        return coins() + bankedCoins();
    }

    private int totalTalismanCount() {
        int total = Rs2Inventory.itemQuantity(AIR_TALISMAN_NOTED) + Rs2Inventory.itemQuantity(AIR_TALISMAN_ID);
        if (Rs2Bank.isOpen()) {
            total += Rs2Bank.count(AIR_TALISMAN_ID) + Rs2Bank.count(AIR_TALISMAN_NOTED);
        }
        return total;
    }

    private int totalTalismanGpValue() {
        return totalTalismanCount() * TALISMAN_SELL_PRICE;
    }

    private int estimatedRequiredStartupCoins() {
        int required = 0;
        String[] names = gearNames();
        for (int i = 0; i < names.length; i++) {
            String name = names[i];
            int id = gearIds()[i];
            if (ownsOrWears(name) || Rs2Equipment.isWearing(id))
                continue;
            if (Rs2Bank.isOpen() && Rs2Bank.hasItem(id))
                continue;
            required += gearPrice(name);
        }
        if (isRanged()) {
            if (!usesMithrilArrowsOnly()) {
                int ironHeld = ironArrows() + (Rs2Bank.isOpen() ? Rs2Bank.count(IRON_ARROW_ID) : 0);
                required += Math.max(0, IRON_ARROW_TARGET - ironHeld) * IRON_ARROW_BUY_PRICE;
            }
            int mithrilHeld = mithrilArrows() + (Rs2Bank.isOpen() ? Rs2Bank.count(MITHRIL_ARROW_ID) : 0);
            required += Math.max(0, mithrilArrowTarget() - mithrilHeld) * MITHRIL_ARROW_BUY_PRICE;
        } else {
            int mindHeld = mindRunes() + (Rs2Bank.isOpen() ? Rs2Bank.count(MIND_RUNE_ID) : 0);
            required += Math.max(0, MIND_RUNE_TARGET - mindHeld) * MIND_RUNE_BUY_PRICE;
            if (!isMageClanWarsEndgame()) {
                int waterHeld = waterRunes() + (Rs2Bank.isOpen() ? Rs2Bank.count(WATER_RUNE_ID) : 0);
                required += Math.max(0, WATER_RUNE_TARGET - waterHeld) * WATER_RUNE_BUY_PRICE;
            }
        }
        return required + 500;
    }

    private boolean hasEnoughTalismansForStartup() {
        return totalCoinPurse() + totalTalismanGpValue() >= estimatedRequiredStartupCoins();
    }

    /** HUD helper: true while the endless air-talisman farm is running. */
    public boolean isFarmingAirTalismans() {
        return this.farm;
    }

    /**
     * HUD helper: snapshot of the air talismans held in the inventory, their gp value, and how
     * many more are needed before {@link #estimatedRequiredStartupCoins()} is covered.
     *
     * <p>Reads the inventory/equipment caches, so callers should throttle this to ~1 Hz.
     */
    public AirTalismanHud airTalismanHud() {
        final int unnoted = Rs2Inventory.itemQuantity(AIR_TALISMAN_ID);
        final int noted = Rs2Inventory.itemQuantity(AIR_TALISMAN_NOTED);
        final int value = (unnoted + noted) * TALISMAN_SELL_PRICE;
        final int target = estimatedRequiredStartupCoins();
        final int missingGp = target - totalCoinPurse() - value;
        final int needed = missingGp <= 0 ? 0 : (int) Math.ceil(missingGp / (double) TALISMAN_SELL_PRICE);
        return new AirTalismanHud(unnoted, noted, value, target, needed);
    }

    /** Immutable HUD snapshot of the air-talisman farming progress. */
    public static final class AirTalismanHud {
        public final int unnoted;
        public final int noted;
        public final int value;
        public final int target;
        public final int needed;

        AirTalismanHud(int unnoted, int noted, int value, int target, int needed) {
            this.unnoted = unnoted;
            this.noted = noted;
            this.value = value;
            this.target = target;
            this.needed = needed;
        }
    }

    private int requiredStartupCoins() {
        // endgameRuneCost() is mage-only; a ranged restock must budget for arrows instead.
        if (isRanged())
            return estimatedRequiredStartupCoins();
        return this.endgame ? endgameRuneCost() : estimatedRequiredStartupCoins();
    }

    private boolean hasEnoughCoinsForStartup() {
        return totalCoinPurse() >= requiredStartupCoins();
    }

    private void withdrawStartupCoins() {
        if (!Rs2Bank.isOpen())
            return;
        int required = requiredStartupCoins();
        if (coins() >= required)
            return;
        int bankCoins = Rs2Bank.count("Coins");
        if (bankCoins <= 0)
            return;
        log.info("[SS] Withdrawing {} banked coin(s) for GE purchases (required ~{})", bankCoins, required);
        Rs2Bank.withdrawAll("Coins");
        Global.sleepUntil(() -> coins() >= required || !Rs2Bank.isOpen(), 3000);
    }

    public void setTrainingStyle(TrainingStyle trainingStyle) {
        this.trainingStyle = trainingStyle == null ? TrainingStyle.MAGE : trainingStyle;
    }

    private boolean isRanged() {
        return trainingStyle == TrainingStyle.RANGED;
    }

    private String[] gearNames() {
        if (shouldUseBluePartyhat()) {
            return isRanged()
                    ? withHead(RANGED_GEAR_NAMES, BLUE_PARTYHAT_NAME)
                    : withHead(GEAR_NAMES, BLUE_PARTYHAT_NAME);
        }
        return isRanged()
                ? withHead(RANGED_GEAR_NAMES, wantsCoif() ? COIF_NAME : LEATHER_COWL_NAME)
                : withHead(GEAR_NAMES, MAGE_HEAD_NAME);
    }

    private int[] gearIds() {
        if (shouldUseBluePartyhat()) {
            return isRanged()
                    ? withHead(RANGED_GEAR_IDS, BLUE_PARTYHAT_ID)
                    : withHead(GEAR_IDS, BLUE_PARTYHAT_ID);
        }
        return isRanged()
                ? withHead(RANGED_GEAR_IDS, wantsCoif() ? COIF_ID : LEATHER_COWL_ID)
                : withHead(GEAR_IDS, MAGE_HEAD_ID);
    }

    private int[] gearPrices() {
        return withHead(isRanged() ? RANGED_GEAR_BUY_PRICE : GEAR_BUY_PRICE, HEAD_GEAR_BUY_PRICE);
    }

    private int defenceTarget() {
        return isRanged() ? RANGED_DEFENCE_TARGET : MAGE_DEFENCE_TARGET;
    }

    private boolean isClanWarsReady() {
        return isAtClanWarsArea()
                || this.phase == Phase.TELEPORT_CLAN_WARS
                || this.phase == Phase.WALK_TO_LOBBY
                || (this.phase == Phase.DONE && !trainNeeded());
    }

    private boolean hasBluePartyhatInBank() {
        return Rs2Bank.count(BLUE_PARTYHAT_ID) > 0 || Rs2Bank.hasItem(BLUE_PARTYHAT_NAME);
    }

    private boolean shouldUseBluePartyhat() {
        // Prefer blue partyhat for all combat styles whenever it is available.
        return Rs2Equipment.isWearing(BLUE_PARTYHAT_ID)
                || Rs2Inventory.hasItem(BLUE_PARTYHAT_ID)
                || hasBluePartyhatInBank();
    }

    private boolean wantsCoif() {
        return rangedLvl() >= RANGED_HEAD_LEVEL && defenceLvl() >= RANGED_HEAD_LEVEL;
    }

    private boolean usesMithrilArrowsOnly() {
        return isRanged()
                && (this.endgame
                || (rangedLvl() >= WILLOW_SHORTBOW_LEVEL && hasMithrilCapableBow()));
    }

    private boolean hasMithrilArrows() {
        // Only demand mithril arrows the account can actually reach; otherwise fall back to iron
        // so an empty mithril supply cannot make the gear check unsatisfiable.
        return Rs2Equipment.isWearing(MITHRIL_ARROW_ID)
                || Rs2Inventory.hasItem(MITHRIL_ARROW_ID)
                || Rs2Bank.count(MITHRIL_ARROW_ID) > 0;
    }

    private boolean hasMithrilCapableBow() {
        if (hasWillowOrBetterBowEquipped())
            return true;
        for (int id : new int[]{WILLOW_SHORTBOW_ID, MAPLE_LONGBOW_ID, MAPLE_SHORTBOW_ID}) {
            if (Rs2Inventory.hasItem(id))
                return true;
            if (Rs2Bank.isOpen() && Rs2Bank.hasItem(id))
                return true;
        }
        return false;
    }

    private int mithrilArrowTarget() {
        if (isRangedClanWarsEndgame())
            return Integer.MAX_VALUE; // end-game: spend all remaining gp on mithril arrows only
        return MITHRIL_ARROW_BUY_LIMIT;
    }

    private boolean isClanWarsEndgame() {
        return this.endgame
                || isAtClanWarsArea()
                || isClanWarsReady()
                || (this.restock && !this.resumeTrainingAfterRestock && !trainNeeded());
    }

    private boolean isRangedClanWarsEndgame() {
        return isRanged() && isClanWarsEndgame();
    }

    private boolean isMageClanWarsEndgame() {
        return !isRanged() && isClanWarsEndgame();
    }

    private boolean wantsAdamantChainbody() {
        return isRanged() && this.restock
                && defenceLvl() >= RANGED_ADAMANT_CHAINBODY_LEVEL
                && defenceLvl() < RANGED_RUNE_CHAINBODY_LEVEL;
    }

    private boolean wantsRuneChainbody() {
        return isRanged() && this.restock && defenceLvl() >= RANGED_RUNE_CHAINBODY_LEVEL;
    }

    private boolean wantsGreenDhides() {
        return isRanged() && this.restock && rangedLvl() >= RANGED_GREEN_DHIDE_LEVEL;
    }

    private boolean equipAdamantChainbody() {
        return canEquipLevelForName(ADAMANT_CHAINBODY_NAME)
                && !equipRuneChainbody()
                && (wantsAdamantChainbody() || Rs2Inventory.hasItem(ADAMANT_CHAINBODY_ID) || Rs2Equipment.isWearing(ADAMANT_CHAINBODY_ID))
                && (Rs2Inventory.hasItem(ADAMANT_CHAINBODY_ID) || Rs2Equipment.isWearing(ADAMANT_CHAINBODY_ID));
    }

    private boolean equipRuneChainbody() {
        return canEquipLevelForName(RUNE_CHAINBODY_NAME)
                && (wantsRuneChainbody() || Rs2Inventory.hasItem(RUNE_CHAINBODY_ID) || Rs2Equipment.isWearing(RUNE_CHAINBODY_ID))
                && (Rs2Inventory.hasItem(RUNE_CHAINBODY_ID) || Rs2Equipment.isWearing(RUNE_CHAINBODY_ID));
    }

    private boolean equipGreenDhideChaps() {
        return canEquipLevelForName(GREEN_DHIDE_CHAPS_NAME)
                && (wantsGreenDhides() || Rs2Inventory.hasItem(GREEN_DHIDE_CHAPS_ID) || Rs2Equipment.isWearing(GREEN_DHIDE_CHAPS_ID))
                && (Rs2Inventory.hasItem(GREEN_DHIDE_CHAPS_ID) || Rs2Equipment.isWearing(GREEN_DHIDE_CHAPS_ID));
    }

    private boolean equipGreenDhideVambraces() {
        return canEquipLevelForName(GREEN_DHIDE_VAMBRACES_NAME)
                && (wantsGreenDhides() || Rs2Inventory.hasItem(GREEN_DHIDE_VAMBRACES_ID) || Rs2Equipment.isWearing(GREEN_DHIDE_VAMBRACES_ID))
                && (Rs2Inventory.hasItem(GREEN_DHIDE_VAMBRACES_ID) || Rs2Equipment.isWearing(GREEN_DHIDE_VAMBRACES_ID));
    }

    private int optionalRangedUpgradeId(String name) {
        if (RUNE_CHAINBODY_NAME.equals(name))
            return RUNE_CHAINBODY_ID;
        if (ADAMANT_CHAINBODY_NAME.equals(name))
            return ADAMANT_CHAINBODY_ID;
        if (GREEN_DHIDE_CHAPS_NAME.equals(name))
            return GREEN_DHIDE_CHAPS_ID;
        if (GREEN_DHIDE_VAMBRACES_NAME.equals(name))
            return GREEN_DHIDE_VAMBRACES_ID;
        return -1;
    }

    private int optionalRangedUpgradePrice(String name) {
        if (RUNE_CHAINBODY_NAME.equals(name))
            return RUNE_CHAINBODY_BUY_PRICE;
        if (ADAMANT_CHAINBODY_NAME.equals(name))
            return ADAMANT_CHAINBODY_BUY_PRICE;
        if (GREEN_DHIDE_CHAPS_NAME.equals(name))
            return GREEN_DHIDE_CHAPS_BUY_PRICE;
        if (GREEN_DHIDE_VAMBRACES_NAME.equals(name))
            return GREEN_DHIDE_VAMBRACES_BUY_PRICE;
        return 1000;
    }

    private List<String> optionalRangedUpgrades() {
        List<String> upgrades = new ArrayList<>();
        if (wantsRuneChainbody())
            upgrades.add(RUNE_CHAINBODY_NAME);
        else if (wantsAdamantChainbody())
            upgrades.add(ADAMANT_CHAINBODY_NAME);
        if (wantsGreenDhides()) {
            upgrades.add(GREEN_DHIDE_CHAPS_NAME);
            upgrades.add(GREEN_DHIDE_VAMBRACES_NAME);
        }
        return upgrades;
    }

    private static String[] withHead(String[] gear, String head) {
        String[] copy = Arrays.copyOf(gear, gear.length);
        copy[0] = head;
        return copy;
    }

    private static int[] withHead(int[] gear, int head) {
        int[] copy = Arrays.copyOf(gear, gear.length);
        copy[0] = head;
        return copy;
    }

    private int magicLvl() {
        return Rs2Player.getRealSkillLevel(Skill.MAGIC);
    }

    private int rangedLvl() {
        return Rs2Player.getRealSkillLevel(Skill.RANGED);
    }

    private int defenceLvl() {
        return Rs2Player.getRealSkillLevel(Skill.DEFENCE);
    }

    public int mindRunes() {
        return qtyOf(MIND_RUNE_ID, MIND_RUNE_NAME);
    }

    private int waterRunes() {
        return qtyOf(WATER_RUNE_ID, WATER_RUNE_NAME);
    }

    public int ironArrows() {
        return qtyOf(IRON_ARROW_ID, IRON_ARROW_NAME);
    }

    public int mithrilArrows() {
        return qtyOf(MITHRIL_ARROW_ID, MITHRIL_ARROW_NAME);
    }

    public boolean hasAmmo() {
        if (usesMithrilArrowsOnly() && hasMithrilArrows())
            return mithrilArrows() > 0;
        return ironArrows() > 0 || mithrilArrows() > 0;
    }

    private boolean hasTrainingSupplies() {
        return isRanged() ? hasAmmo() : hasMageSupplies();
    }

    public boolean hasMageSupplies() {
        return mindRunes() > 0;
    }

    private boolean hasCombatRunes() {
        return Rs2Magic.canCast(Rs2CombatSpells.WATER_BOLT)
                || Rs2Magic.canCast(Rs2CombatSpells.WATER_STRIKE)
                || Rs2Magic.canCast(Rs2CombatSpells.WIND_STRIKE);
    }

    private boolean hasSuppliesInBank() {
        if (!Rs2Bank.isOpen())
            return false;
        if (isRanged())
            return usesMithrilArrowsOnly() && hasMithrilArrows()
                    ? Rs2Bank.count(MITHRIL_ARROW_ID) > 0
                    : Rs2Bank.count(IRON_ARROW_ID) > 0 || Rs2Bank.count(MITHRIL_ARROW_ID) > 0;
        return Rs2Bank.count(MIND_RUNE_ID) > 0;
    }

    private boolean hasMapleShortbow() {
        return Rs2Equipment.isWearing(MAPLE_SHORTBOW_ID)
                || Rs2Inventory.hasItem(MAPLE_SHORTBOW_ID)
                || Rs2Inventory.hasItem("Maple shortbow")
                || Rs2Bank.count(MAPLE_SHORTBOW_ID) > 0
                || Rs2Bank.hasItem("Maple shortbow");
    }

    private int wantBowId() {
        int ranged = rangedLvl();
        boolean clanWars = isClanWarsEndgame() || isAtClanWarsArea();
        if (ranged >= MAPLE_LONGBOW_LEVEL) {
            // Prefer maple shortbow over maple longbow for Clan Wars whenever available.
            if (clanWars && hasMapleShortbow()) {
                return MAPLE_SHORTBOW_ID;
            }
            return MAPLE_LONGBOW_ID;
        }
        if (ranged >= WILLOW_SHORTBOW_LEVEL) return WILLOW_SHORTBOW_ID;
        if (ranged >= OAK_SHORTBOW_LEVEL) return 843;
        return 841;
    }

    private boolean hasWillowOrBetterBowEquipped() {
        return rangedBowTier(Rs2Equipment.get(EquipmentInventorySlot.WEAPON)) >= 3;
    }

    private int rangedBowTier(Rs2ItemModel weapon) {
        return weapon == null ? 0 : rangedBowTierById(weapon.getId());
    }

    private boolean hasAcceptableRangedWeaponEquipped() {
        int want = wantBowId();
        if (Rs2Equipment.isWearing(want)) return false;
        // Endgame/Clan Wars: never downgrade to a lower-level weapon when a better one is equipped.
        if (isClanWarsEndgame() || isAtClanWarsArea()) {
            Rs2ItemModel weapon = Rs2Equipment.get(EquipmentInventorySlot.WEAPON);
            int equippedTier = rangedBowTier(weapon);
            String name = weapon == null ? null : weapon.getName();
            boolean betterThanMaple = weapon != null && equippedTier == 0
                    && name != null && (name.toLowerCase().contains("bow") || name.toLowerCase().contains("crossbow"));
            if (betterThanMaple) return false;
            int wantedTier = rangedBowTierById(want);
            if (equippedTier < wantedTier) return true;
            // Maple shortbow is preferred over maple longbow at Clan Wars when available.
            return want == MAPLE_SHORTBOW_ID && !Rs2Equipment.isWearing(MAPLE_SHORTBOW_ID);
        }
        return true;
    }

    private int rangedBowTierById(int id) {
        switch (id) {
            case MAPLE_SHORTBOW_ID:
            case MAPLE_LONGBOW_ID:
                return 4;
            case WILLOW_SHORTBOW_ID:
                return 3;
            case 843: // Oak shortbow
                return 2;
            case 841: // Shortbow
                return 1;
            default:
                return 0;
        }
    }

    private String ammoToWield() {
        if (usesMithrilArrowsOnly())
            return Rs2Inventory.hasItem(MITHRIL_ARROW_NAME) ? MITHRIL_ARROW_NAME : null;
        if (hasWillowOrBetterBowEquipped() && Rs2Inventory.hasItem(MITHRIL_ARROW_NAME))
            return MITHRIL_ARROW_NAME;
        if (Rs2Inventory.hasItem(IRON_ARROW_NAME))
            return IRON_ARROW_NAME;
        return null;
    }

    private boolean equipAmmoIfNeeded() {
        if (!hasWillowOrBetterBowEquipped() && Rs2Equipment.isWearing(MITHRIL_ARROW_ID)) {
            if (!Rs2Inventory.hasItem(IRON_ARROW_NAME))
                return false;
            Rs2Inventory.interact(IRON_ARROW_NAME, "Wield");
            Global.sleep(400, 700);
            return true;
        }
        if (usesMithrilArrowsOnly()) {
            if (Rs2Equipment.isWearing(MITHRIL_ARROW_ID))
                return false;
            if (!Rs2Inventory.hasItem(MITHRIL_ARROW_NAME))
                return false;
            Rs2Inventory.interact(MITHRIL_ARROW_NAME, "Wield");
            Global.sleep(400, 700);
            return true;
        }
        if (Rs2Equipment.isWearing(IRON_ARROW_ID) || Rs2Equipment.isWearing(MITHRIL_ARROW_ID))
            return false;
        String ammo = ammoToWield();
        if (ammo == null)
            return false;
        Rs2Inventory.interact(ammo, "Wield");
        Global.sleep(400, 700);
        return true;
    }

    private int qtyOf(int id, String name) {
        int q = Rs2Inventory.itemQuantity(name);
        Rs2ItemModel e = Rs2Equipment.get(id);
        if (e != null)
            q += e.getQuantity();
        return q;
    }

    public void reset() {
        this.phase = Phase.BANK_CHECK;
        this.talismanBatch = 1;
        this.gearIndex = 0;
        this.groundDropCount = 0;
        this.dropsSinceLastRefresh = 0;
        this.pickupRetryCount = 0;
        this.lastGroundRefreshAt = 0L;
        this.restock = false;
        this.farm = false;
        this.endgame = false;
        this.returnToClanWarsAfterRestock = false;
        this.resumeTrainingAfterRestock = false;
        this.bankChecked = false;
        this.finalizeTries = 0;
        this.batchesThisRun = TALISMAN_BATCHES;
        this.tpTries = 0;
        this.clanWarsTeleportTries = 0;
        this.clanWarsLoadoutWithdrawn = false;
        this.equipGearWithdrawn = false;
        this.equipGearTries = 0;
        this.clanWarsLoadoutTries = 0;
        this.lobbyWalkTries = 0;
        this.lastTp = 0L;
        this.noRunesSince = 0L;
        this.noAmmoSince = 0L;
        this.lastGateAt = 0L;
        this.lastCowStyleAt = 0L;
        this.hpBreak = false;
        this.hpBreakSince = 0L;
        this.lastAutoCastAt = 0L;
        this.autoCastRejectSpell = null;
        this.autoCastRejectLevel = -1;
        this.telegrabRetryAt = 0L;
        resetMarketState();
    }

    public void beginRestock() {
        beginRestock(false);
    }

    private void beginRestock(boolean resumeTraining) {
        this.resumeTrainingAfterRestock = resumeTraining;
        startRestockPhases(false);
    }

    public void beginRuneRestock() {
        setTrainingStyle(TrainingStyle.MAGE);
        this.restock = true;
        this.farm = false;
        this.endgame = true;
        this.returnToClanWarsAfterRestock = true;
        this.resumeTrainingAfterRestock = false;
        this.restockFresh = true;
        this.batchesThisRun = RESTOCK_BATCHES;
        this.talismanBatch = 1;
        this.gearIndex = 0;
        this.bankChecked = true;
        this.tpTries = 0;
        this.lastTp = 0L;
        resetMarketState();
        this.phase = Phase.HOME_TELEPORT;
        log.info("[SS] Mind rune restock - home teleporting to Lumbridge before farming air talismans");
    }

    /** Ranged counterpart of {@link #beginRuneRestock()}: leave Clan Wars, buy arrows, come back. */
    public void beginAmmoRestock() {
        setTrainingStyle(TrainingStyle.RANGED);
        this.restock = true;
        this.farm = false;
        this.endgame = true;
        this.returnToClanWarsAfterRestock = true;
        this.resumeTrainingAfterRestock = false;
        this.restockFresh = true;
        this.batchesThisRun = RESTOCK_BATCHES;
        this.talismanBatch = 1;
        this.gearIndex = 0;
        this.bankChecked = true;
        this.tpTries = 0;
        this.lastTp = 0L;
        resetMarketState();
        this.phase = Phase.HOME_TELEPORT;
        log.info("[SS] Mithril arrow restock - home teleporting to Lumbridge before restocking arrows");
    }

    private void startRestockPhases(boolean endgameRuneGrind) {
        this.restock = true;
        this.farm = false;
        this.endgame = endgameRuneGrind;
        if (endgameRuneGrind) {
            this.resumeTrainingAfterRestock = false;
        }
        this.returnToClanWarsAfterRestock = true;
        this.restockFresh = true;
        this.batchesThisRun = RESTOCK_BATCHES;
        this.talismanBatch = 1;
        this.gearIndex = 0;
        this.bankChecked = true;
        resetMarketState();
        detectAndSetPhase();
    }

    public void beginFarm() {
        this.farm = true;
        this.restock = false;
        this.endgame = false;
        restartFarmCycle();
        log.info("[SS] FARM mode started - endless talisman batches");
    }

    public void stopFarm() {
        if (!this.farm)
            return;
        this.farm = false;
        this.phase = Phase.DONE;
        log.info("[SS] FARM mode stopped");
    }

    private void restartFarmCycle() {
        this.talismanBatch = 1;
        this.batchesThisRun = TALISMAN_BATCHES;
        this.gearIndex = 0;
        this.groundDropCount = 0;
        this.dropsSinceLastRefresh = 0;
        this.pickupRetryCount = 0;
        this.lastGroundRefreshAt = 0L;
        resetMarketState();
        this.phase = Phase.GO_TO_DUKE;
        log.info("[SS] FARM cycle restarted - moving to GO_TO_DUKE");
    }

    private void resetMarketState() {
        this.runePrice.clear();
        this.runeOfferAt.clear();
        this.runeOfferPlaced.clear();
        this.ammoPrice.clear();
        this.ammoOfferAt.clear();
        this.ammoOfferPlaced.clear();
        this.gearPriceOverride.clear();
        this.gearOfferAt.clear();
        this.gearOfferPlaced.clear();
        this.gearGaveUp.clear();
        this.talismanSellPrice = TALISMAN_SELL_PRICE;
        this.talismanSellOfferAt = 0L;
        this.talismanSoldQty = 0;
    }

    public void detectAndSetPhase() {
        if (!this.bankChecked) {
            this.bankChecked = true;
            this.phase = Phase.BANK_CHECK;
            log.info("[SS] Phase set to BANK_CHECK - banking everything and evaluating startup needs");
            this.groundDropCount = 0;
            this.dropsSinceLastRefresh = 0;
            this.pickupRetryCount = 0;
            this.lastGroundRefreshAt = 0L;
            return;
        }
        int talismans = Rs2Inventory.itemQuantity(AIR_TALISMAN_ID);
        int noted = Rs2Inventory.itemQuantity(AIR_TALISMAN_NOTED);
        int coinsNow = coins();
        boolean allGearOwned = allGearOwnedOrEquipped();
        boolean allGearEquipped = allGearEquipped();
        boolean supplies = hasTrainingSupplies();
        boolean suppliesAvailable = supplies || hasSuppliesInBank();
        if (!this.restock)
            this.restock = (allGearOwned && !suppliesAvailable);
        this.batchesThisRun = this.restock ? RESTOCK_BATCHES : TALISMAN_BATCHES;
        boolean fresh = this.restockFresh;
        this.restockFresh = false;
        log.info("[SS] style={} talismans={} noted={} coins={} allGearOwned={} allGearEquipped={} supplies={} suppliesAvailable={} restock={} talismanGp={} req~{}",
                this.trainingStyle, talismans, noted, coinsNow, allGearOwned, allGearEquipped, supplies, suppliesAvailable,
                this.restock, totalTalismanGpValue(), estimatedRequiredStartupCoins());

        if (fresh) {
            if (!this.farm && hasEnoughCoinsForStartup()) {
                withdrawStartupCoins();
                this.phase = Phase.WALK_TO_GE;
                log.info("[SS] Enough coins ({} >= ~{}) - buying startup gear/supplies at the GE instead of farming talismans",
                        totalCoinPurse(), requiredStartupCoins());
            } else if (noted > 0 && hasEnoughTalismansForStartup()) {
                this.phase = Phase.WALK_TO_GE;
            } else if (noted > 0 || talismans > 0) {
                this.phase = talismans >= batchTarget() ? Phase.BANK_NOTE_BATCH : Phase.FARM_TALISMANS;
            } else {
                this.phase = Phase.GO_TO_DUKE;
            }
        } else if (allGearEquipped) {
            this.phase = (!this.restock && trainNeeded()) ? trainEntryPhase() : Phase.DONE;
        } else if (allGearOwned && suppliesAvailable) {
            this.equipGearWithdrawn = false;
            this.equipGearTries = 0;
            this.phase = Phase.EQUIP_GEAR;
        } else if (!this.farm && hasEnoughCoinsForStartup()) {
            withdrawStartupCoins();
            this.phase = Phase.WALK_TO_GE;
            log.info("[SS] Enough coins ({} >= ~{}) - buying startup gear/supplies at the GE instead of farming talismans",
                    totalCoinPurse(), requiredStartupCoins());
        } else if (allGearOwned && coinsNow >= 40) {
            this.phase = Phase.BUY_RUNES;
        } else if (!allGearOwned && coinsNow > 0) {
            this.phase = Phase.BUY_GEAR;
        } else if (noted > 0 && hasEnoughTalismansForStartup()) {
            this.phase = Phase.WALK_TO_GE;
        } else if (noted > 0 || talismans > 0) {
            this.phase = talismans >= batchTarget() ? Phase.BANK_NOTE_BATCH : Phase.FARM_TALISMANS;
        } else if (!Rs2Inventory.isEmpty() || Rs2Equipment.isWearing()) {
            this.phase = Phase.BANK_ITEMS;
        } else {
            this.phase = Phase.GO_TO_DUKE;
        }
        log.info("[SS] Phase set to {} (batch {}/{})", this.phase, this.talismanBatch, this.batchesThisRun);
        this.groundDropCount = 0;
        this.dropsSinceLastRefresh = 0;
        this.pickupRetryCount = 0;
        this.lastGroundRefreshAt = 0L;
    }

    private boolean ownsOrWears(String name) {
        int id = gearIdForName(name);
        return ownsOrWears(name, id);
    }

    private boolean ownsOrWears(String name, int id) {
        if (Rs2Inventory.hasItem(name) || Rs2Equipment.isWearing(name))
            return true;
        if (id > 0 && (Rs2Inventory.hasItem(id) || Rs2Equipment.isWearing(id)))
            return true;
        return Rs2Bank.hasItem(name) || (id > 0 && Rs2Bank.hasItem(id));
    }

    private boolean hasGearAnywhere(String name, int id) {
        return ownsOrWears(name, id);
    }

    private int gearIdForName(String name) {
        String[] names = gearNames();
        int[] ids = gearIds();
        for (int i = 0; i < names.length; i++) {
            if (names[i].equals(name))
                return ids[i];
        }
        return -1;
    }

    private List<String> kit() {
        return new ArrayList<>(Arrays.asList(gearNames()));
    }

    private int priceOf(String name) {
        String[] names = gearNames();
        int[] prices = gearPrices();
        for (int i = 0; i < names.length; i++) {
            if (names[i].equals(name))
                return prices[i];
        }
        return 1000;
    }

    private int gearPrice(String name) {
        return this.gearPriceOverride.getOrDefault(name, priceOf(name));
    }

    private boolean allGearOwnedOrEquipped() {
        String[] names = gearNames();
        int[] ids = gearIds();
        for (int i = 0; i < names.length; i++) {
            if (!hasGearAnywhere(names[i], ids[i]))
                return false;
        }
        return true;
    }

    private boolean isHeadSlotItem(int id, String name) {
        return id == MAGE_HEAD_ID || id == LEATHER_COWL_ID || id == COIF_ID || id == BLUE_PARTYHAT_ID
                || MAGE_HEAD_NAME.equals(name) || LEATHER_COWL_NAME.equals(name)
                || COIF_NAME.equals(name) || BLUE_PARTYHAT_NAME.equals(name);
    }

    private boolean isHeadGearSatisfied() {
        if (shouldUseBluePartyhat()) {
            return !Rs2Equipment.isWearing(BLUE_PARTYHAT_ID);
        }
        if (isRanged()) {
            return wantsCoif() ? !Rs2Equipment.isWearing(COIF_ID) : !Rs2Equipment.isWearing(LEATHER_COWL_ID);
        }
        return !Rs2Equipment.isWearing(MAGE_HEAD_ID);
    }

    public boolean allGearEquipped() {
        return missingGearNames().isEmpty();
    }

    public boolean isClanWarsFfaReady(boolean atClanWars) {
        return isRanged()
                && atClanWars
                && missingEquippedGearNames().isEmpty()
                && mithrilArrows() > CLAN_WARS_FFA_MITHRIL_ARROW_THRESHOLD;
    }

    public void equipFfaAmmoIfNeeded() {
        if (!isRanged() || Rs2Equipment.isWearing(MITHRIL_ARROW_ID))
            return;
        if (Rs2Inventory.hasItem(MITHRIL_ARROW_ID)) {
            Rs2Inventory.interact(MITHRIL_ARROW_ID, "Wield");
            Global.sleep(400, 700);
        }
    }

    public List<String> missingGearNames() {
        List<String> missing = missingEquippedGearNames();
        if (isRanged() && trainNeeded()) {
            if (usesMithrilArrowsOnly() && hasMithrilArrows()) {
                if (!Rs2Equipment.isWearing(MITHRIL_ARROW_ID))
                    missing.add(MITHRIL_ARROW_NAME);
            } else if (!Rs2Equipment.isWearing(IRON_ARROW_ID)
                    && !(hasWillowOrBetterBowEquipped() && Rs2Equipment.isWearing(MITHRIL_ARROW_ID))) {
                missing.add(IRON_ARROW_NAME);
            }
        }
        return missing;
    }

    public boolean hasUnwornRangedUpgradeAvailable() {
        if (!isRanged()) {
            return false;
        }
        if (canEquipLevelForName(RUNE_CHAINBODY_NAME) && !Rs2Equipment.isWearing(RUNE_CHAINBODY_ID)
                && (Rs2Inventory.hasItem(RUNE_CHAINBODY_ID) || Rs2Bank.hasItem(RUNE_CHAINBODY_ID) || Rs2Bank.hasItem(RUNE_CHAINBODY_NAME))) {
            return true;
        }
        if (canEquipLevelForName(ADAMANT_CHAINBODY_NAME) && !Rs2Equipment.isWearing(ADAMANT_CHAINBODY_ID)
                && (Rs2Inventory.hasItem(ADAMANT_CHAINBODY_ID) || Rs2Bank.hasItem(ADAMANT_CHAINBODY_ID) || Rs2Bank.hasItem(ADAMANT_CHAINBODY_NAME))) {
            return true;
        }
        if (canEquipLevelForName(GREEN_DHIDE_CHAPS_NAME) && !Rs2Equipment.isWearing(GREEN_DHIDE_CHAPS_ID)
                && (Rs2Inventory.hasItem(GREEN_DHIDE_CHAPS_ID) || Rs2Bank.hasItem(GREEN_DHIDE_CHAPS_ID) || Rs2Bank.hasItem(GREEN_DHIDE_CHAPS_NAME))) {
            return true;
        }
        return canEquipLevelForName(GREEN_DHIDE_VAMBRACES_NAME) && !Rs2Equipment.isWearing(GREEN_DHIDE_VAMBRACES_ID)
                && (Rs2Inventory.hasItem(GREEN_DHIDE_VAMBRACES_ID) || Rs2Bank.hasItem(GREEN_DHIDE_VAMBRACES_ID) || Rs2Bank.hasItem(GREEN_DHIDE_VAMBRACES_NAME));
    }

    public boolean equipFfaAmmoIfPresent() {
        equipFfaAmmoIfNeeded();
        return Rs2Equipment.isWearing(MITHRIL_ARROW_ID) || Rs2Equipment.isWearing(IRON_ARROW_ID);
    }

    public void equipOwnedGearFromInventory() {
        for (int i = 0; i < 40; i++) {
            if (!equipTrainingKitStep()) {
                break;
            }
        }
    }

    public void withdrawLoadoutFromBank() {
        if (!Rs2Bank.isOpen()) {
            return;
        }
        Rs2Bank.setWithdrawAsItem();
        Global.sleep(200, 350);

        if (isRanged()) {
            // Always prefer optional upgrades when available in bank (and equipable).
            withdrawOptionalRangedUpgrade(RUNE_CHAINBODY_NAME, RUNE_CHAINBODY_ID,
                    canEquipLevelForName(RUNE_CHAINBODY_NAME) && (Rs2Bank.hasItem(RUNE_CHAINBODY_ID) || Rs2Bank.hasItem(RUNE_CHAINBODY_NAME)));
            withdrawOptionalRangedUpgrade(ADAMANT_CHAINBODY_NAME, ADAMANT_CHAINBODY_ID,
                    canEquipLevelForName(ADAMANT_CHAINBODY_NAME) && (Rs2Bank.hasItem(ADAMANT_CHAINBODY_ID) || Rs2Bank.hasItem(ADAMANT_CHAINBODY_NAME)));
            withdrawOptionalRangedUpgrade(GREEN_DHIDE_CHAPS_NAME, GREEN_DHIDE_CHAPS_ID,
                    canEquipLevelForName(GREEN_DHIDE_CHAPS_NAME) && (Rs2Bank.hasItem(GREEN_DHIDE_CHAPS_ID) || Rs2Bank.hasItem(GREEN_DHIDE_CHAPS_NAME)));
            withdrawOptionalRangedUpgrade(GREEN_DHIDE_VAMBRACES_NAME, GREEN_DHIDE_VAMBRACES_ID,
                    canEquipLevelForName(GREEN_DHIDE_VAMBRACES_NAME) && (Rs2Bank.hasItem(GREEN_DHIDE_VAMBRACES_ID) || Rs2Bank.hasItem(GREEN_DHIDE_VAMBRACES_NAME)));
        }

        int[] ids = gearIds();
        String[] names = gearNames();
        for (int i = 0; i < ids.length; i++) {
            if (Rs2Inventory.isFull()) {
                break;
            }
            int id = ids[i];
            String name = names[i];
            if (!canEquipLevelForName(name)) {
                continue;
            }
            // For ranged startup/training, keep all bows available in inventory.
            // (No bow-skip here: withdrawing every bow avoids a bank trip on level-up.)
            if (Rs2Equipment.isWearing(id) || Rs2Inventory.hasItem(id) || Rs2Inventory.hasItem(name)) {
                continue;
            }
            if (isHeadSlotItem(id, name)) {
                continue;
            }
            if (!Rs2Bank.hasItem(id) && !Rs2Bank.hasItem(name)) {
                continue;
            }
            Rs2Bank.withdrawX(id, 1);
            Global.sleepUntil(() -> Rs2Inventory.hasItem(id) || Rs2Inventory.hasItem(name), 2000);
        }

        if (!Rs2Inventory.isFull()) {
            if (shouldUseBluePartyhat() && !Rs2Equipment.isWearing(BLUE_PARTYHAT_ID)
                    && !Rs2Inventory.hasItem(BLUE_PARTYHAT_ID)
                    && (Rs2Bank.hasItem(BLUE_PARTYHAT_ID) || Rs2Bank.hasItem(BLUE_PARTYHAT_NAME))) {
                Rs2Bank.withdrawX(BLUE_PARTYHAT_ID, 1);
                Global.sleepUntil(() -> Rs2Inventory.hasItem(BLUE_PARTYHAT_ID), 2000);
            } else {
                int headId = isRanged() ? (wantsCoif() ? COIF_ID : LEATHER_COWL_ID) : MAGE_HEAD_ID;
                String headName = isRanged() ? (wantsCoif() ? COIF_NAME : LEATHER_COWL_NAME) : MAGE_HEAD_NAME;
                if (canEquipLevelForName(headName) && !Rs2Equipment.isWearing(headId) && !Rs2Inventory.hasItem(headId) && !Rs2Inventory.isFull()
                        && (Rs2Bank.hasItem(headId) || Rs2Bank.hasItem(headName))) {
                    Rs2Bank.withdrawX(headId, 1);
                    Global.sleepUntil(() -> Rs2Inventory.hasItem(headId), 2000);
                }
            }
        }

        if (isRanged()) {
            // Withdraw both arrow stacks for ranged training/endgame prep.
            withdrawSupplyFromBank(IRON_ARROW_ID, IRON_ARROW_NAME, IRON_ARROW_TARGET);
            withdrawSupplyFromBank(MITHRIL_ARROW_ID, MITHRIL_ARROW_NAME, mithrilArrowTarget());
        }
    }

    public void withdrawMageRunesFromBankIfAvailable() {
        if (!Rs2Bank.isOpen() || isRanged()) {
            return;
        }
        withdrawSupplyFromBank(MIND_RUNE_ID, MIND_RUNE_NAME, MIND_RUNE_TARGET);
        if (!isMageClanWarsEndgame()) {
            withdrawSupplyFromBank(WATER_RUNE_ID, WATER_RUNE_NAME, WATER_RUNE_TARGET);
        }
        if (magicLvl() >= WATER_BOLT_MAGIC_LEVEL) {
            withdrawSupplyFromBank(CHAOS_RUNE_ID, CHAOS_RUNE_NAME, CHAOS_RUNE_TARGET);
        }
        if (magicLvl() >= TELEKINETIC_GRAB_MAGIC_LEVEL) {
            withdrawSupplyFromBank(LAW_RUNE_ID, LAW_RUNE_NAME, LAW_RUNE_TARGET);
        }
    }

    public List<String> missingMeleeEquippedLoadoutNames() {
        List<String> missing = new ArrayList<>();
        for (int[] slotIds : MELEE_GEAR_SLOT_IDS) {
            boolean hasEquipableOption = false;
            boolean ok = false;
            for (int id : slotIds) {
                if (!canEquipMeleeId(id)) continue;
                hasEquipableOption = true;
                if (Rs2Equipment.isWearing(id)) {
                    ok = true;
                    break;
                }
            }
            // Slots with no equipable option at current levels are not required.
            if (hasEquipableOption && !ok) {
                missing.add(String.valueOf(slotIds[0]));
            }
        }
        return missing;
    }

    public void withdrawMeleeLoadoutFromBank() {
        if (!Rs2Bank.isOpen()) {
            return;
        }
        Rs2Bank.setWithdrawAsItem();
        Global.sleep(200, 350);
        for (int[] slotIds : MELEE_GEAR_SLOT_IDS) {
            if (Rs2Inventory.isFull()) {
                break;
            }
            boolean already = false;
            for (int id : slotIds) {
                if (canEquipMeleeId(id) && (Rs2Equipment.isWearing(id) || Rs2Inventory.hasItem(id))) {
                    already = true;
                    break;
                }
            }
            if (already) {
                continue;
            }
            for (int id : slotIds) {
                if (!canEquipMeleeId(id)) continue;
                if (Rs2Bank.count(id) > 0 || Rs2Bank.hasItem(id)) {
                    Rs2Bank.withdrawX(id, 1);
                    final int picked = id;
                    Global.sleepUntil(() -> Rs2Inventory.hasItem(picked), 2000);
                    break;
                }
            }
        }
    }

    public void equipOwnedMeleeGearFromInventory() {
        for (int i = 0; i < 30; i++) {
            boolean equippedAny = false;
            for (int[] slotIds : MELEE_GEAR_SLOT_IDS) {
                int toEquip = -1;
                for (int id : slotIds) {
                    if (canEquipMeleeId(id) && Rs2Inventory.hasItem(id) && !Rs2Equipment.isWearing(id)) {
                        toEquip = id;
                        break;
                    }
                }
                if (toEquip != -1) {
                    Rs2Inventory.wear(toEquip);
                    Global.sleep(300, 600);
                    equippedAny = true;
                    break;
                }
            }
            if (!equippedAny) {
                break;
            }
        }
    }

    private boolean canEquipLevelForName(String name) {
        if (name == null) return true;
        switch (name) {
            case "Studded body":
                return defenceLvl() >= 20;
            case "Studded chaps":
                return rangedLvl() >= 30;
            case COIF_NAME:
                return wantsCoif();
            case ADAMANT_CHAINBODY_NAME:
                return defenceLvl() >= RANGED_ADAMANT_CHAINBODY_LEVEL;
            case RUNE_CHAINBODY_NAME:
                return defenceLvl() >= RANGED_RUNE_CHAINBODY_LEVEL;
            case GREEN_DHIDE_CHAPS_NAME:
            case GREEN_DHIDE_VAMBRACES_NAME:
                return rangedLvl() >= RANGED_GREEN_DHIDE_LEVEL;
            case "Maple longbow":
            case "Maple shortbow":
                return rangedLvl() >= MAPLE_LONGBOW_LEVEL;
            case "Willow shortbow":
                return rangedLvl() >= WILLOW_SHORTBOW_LEVEL;
            case "Oak shortbow":
                return rangedLvl() >= OAK_SHORTBOW_LEVEL;
        }
        return true;
    }

    private boolean canEquipMeleeId(int id) {
        if (id == 1042 || id == 1731 || id == 4351 || id == 2922 || id == 2914) return true;
        // Rune scimitar requires 40 Attack; Rune armour requires 40 Defence; Adamant armour 30 Defence.
        if (id == 1333) return attackLvl() >= 40;
        if (id == 1113 || id == 1079 || id == 1201 || id == 1185) return defenceLvl() >= 40;
        if (id == 1123 || id == 1073 || id == 1199) return defenceLvl() >= 30;
        return true;
    }

    public List<String> missingEquippedGearNames() {
        List<String> missing = new ArrayList<>();
        if (isRanged()) {
            if (hasAcceptableRangedWeaponEquipped()) {
                int want = wantBowId();
                String wantName = gearNameForId(want);
                if (canEquipLevelForName(wantName)) {
                    missing.add(wantName);
                }
            }
            boolean runeChainbody = Rs2Equipment.isWearing(RUNE_CHAINBODY_ID)
                    || ((Rs2Inventory.hasItem(RUNE_CHAINBODY_ID) || Rs2Bank.hasItem(RUNE_CHAINBODY_ID) || Rs2Bank.hasItem(RUNE_CHAINBODY_NAME))
                        && canEquipLevelForName(RUNE_CHAINBODY_NAME));
            boolean adamantChainbody = !runeChainbody && (Rs2Equipment.isWearing(ADAMANT_CHAINBODY_ID)
                    || ((Rs2Inventory.hasItem(ADAMANT_CHAINBODY_ID) || Rs2Bank.hasItem(ADAMANT_CHAINBODY_ID) || Rs2Bank.hasItem(ADAMANT_CHAINBODY_NAME))
                        && canEquipLevelForName(ADAMANT_CHAINBODY_NAME)));
            boolean greenDhideChaps = Rs2Equipment.isWearing(GREEN_DHIDE_CHAPS_ID)
                    || ((Rs2Inventory.hasItem(GREEN_DHIDE_CHAPS_ID) || Rs2Bank.hasItem(GREEN_DHIDE_CHAPS_ID) || Rs2Bank.hasItem(GREEN_DHIDE_CHAPS_NAME))
                        && canEquipLevelForName(GREEN_DHIDE_CHAPS_NAME));
            boolean greenDhideVambraces = Rs2Equipment.isWearing(GREEN_DHIDE_VAMBRACES_ID)
                    || ((Rs2Inventory.hasItem(GREEN_DHIDE_VAMBRACES_ID) || Rs2Bank.hasItem(GREEN_DHIDE_VAMBRACES_ID) || Rs2Bank.hasItem(GREEN_DHIDE_VAMBRACES_NAME))
                        && canEquipLevelForName(GREEN_DHIDE_VAMBRACES_NAME));
            for (String name : kit()) {
                int id = gearIdForName(name);
                if (isBowName(name)) continue;
                if (isHeadSlotItem(id, name)) continue;
                if (!canEquipLevelForName(name)) continue;
                if (name.equals("Studded body") && (adamantChainbody || runeChainbody)) continue;
                if (name.equals("Studded chaps") && greenDhideChaps) continue;
                if (name.equals("Leather body") && (adamantChainbody || runeChainbody
                        || (canEquipLevelForName("Studded body") && hasGearAnywhere("Studded body", 1133)))) continue;
                if (name.equals("Leather chaps") && (greenDhideChaps
                        || (canEquipLevelForName("Studded chaps") && hasGearAnywhere("Studded chaps", 1097)))) continue;
                if (name.equals("Leather vambraces") && greenDhideVambraces) continue;
                if (!Rs2Equipment.isWearing(name))
                    missing.add(name);
            }
            if (runeChainbody && !Rs2Equipment.isWearing(RUNE_CHAINBODY_ID) && canEquipLevelForName(RUNE_CHAINBODY_NAME))
                missing.add(RUNE_CHAINBODY_NAME);
            if (adamantChainbody && !Rs2Equipment.isWearing(ADAMANT_CHAINBODY_ID) && canEquipLevelForName(ADAMANT_CHAINBODY_NAME))
                missing.add(ADAMANT_CHAINBODY_NAME);
            if (greenDhideChaps && !Rs2Equipment.isWearing(GREEN_DHIDE_CHAPS_ID) && canEquipLevelForName(GREEN_DHIDE_CHAPS_NAME))
                missing.add(GREEN_DHIDE_CHAPS_NAME);
            if (greenDhideVambraces && !Rs2Equipment.isWearing(GREEN_DHIDE_VAMBRACES_ID) && canEquipLevelForName(GREEN_DHIDE_VAMBRACES_NAME))
                missing.add(GREEN_DHIDE_VAMBRACES_NAME);
            if (isHeadGearSatisfied() && canEquipLevelForName(currentHeadGearName()))
                missing.add(currentHeadGearName());
            return dedup(missing);
        }
        for (String name : kit()) {
            int id = gearIdForName(name);
            if (isHeadSlotItem(id, name)) continue;
            if (!canEquipLevelForName(name)) continue;
            if (!Rs2Equipment.isWearing(name))
                missing.add(name);
        }
        if (isHeadGearSatisfied() && canEquipLevelForName(currentHeadGearName()))
            missing.add(currentHeadGearName());
        return dedup(missing);
    }

    private List<String> dedup(List<String> names) {
        List<String> out = new ArrayList<>();
        for (String name : names) {
            if (name != null && !name.isEmpty() && !out.contains(name)) out.add(name);
        }
        return out;
    }

    private String currentHeadGearName() {
        if (shouldUseBluePartyhat())
            return BLUE_PARTYHAT_NAME;
        if (isRanged()) {
            if (wantsCoif()) {
                if (hasGearAnywhere(COIF_NAME, COIF_ID))
                    return COIF_NAME;
                if (hasGearAnywhere(LEATHER_COWL_NAME, LEATHER_COWL_ID))
                    return LEATHER_COWL_NAME;
                return COIF_NAME;
            }
            return LEATHER_COWL_NAME;
        }
        return MAGE_HEAD_NAME;
    }

    private String gearNameForId(int id) {
        String[] names = gearNames();
        int[] ids = gearIds();
        for (int i = 0; i < ids.length; i++) {
            if (ids[i] == id)
                return names[i];
        }
        return String.valueOf(id);
    }

    private boolean isBowName(String name) {
        return name.contains("bow");
    }

    private int attackLvl() {
        return Rs2Player.getRealSkillLevel(Skill.ATTACK);
    }

    private int strengthLvl() {
        return Rs2Player.getRealSkillLevel(Skill.STRENGTH);
    }

    public boolean isMeleeReadyForFfa() {
        return attackLvl() >= MELEE_SKILL_THRESHOLD
                && strengthLvl() >= MELEE_SKILL_THRESHOLD
                && defenceLvl() >= MELEE_SKILL_THRESHOLD
                && hasMeleeGearEquippedOrInBank();
    }

    public boolean hasMeleeGearEquippedOrInBank() {
        for (int[] slotIds : MELEE_GEAR_SLOT_IDS) {
            if (!isMeleeSlotReady(slotIds)) {
                return false;
            }
        }
        return true;
    }

    private boolean isMeleeSlotReady(int[] slotIds) {
        if (Rs2Equipment.isWearing(slotIds) || Rs2Inventory.hasItem(slotIds)) {
            return true;
        }
        for (int id : slotIds) {
            if (Rs2Bank.count(id) > 0) {
                return true;
            }
        }
        return false;
    }

    private void dismissOnboardingTipIfPresent() {
        Widget closeButton = Rs2Widget.getWidget(ONBOARDING_TIP_GROUP, ONBOARDING_TIP_CLOSE_CHILD);
        if (closeButton != null) {
            log.info("[SS] Dismissing onboarding tip popup");
            Rs2Widget.clickWidget(closeButton);
            Global.sleep(300, 500);
        }
    }

    private Widget findBankTutorialCloseButton() {
        return Microbot.getClientThread().runOnClientThreadOptional(() -> {
            Widget container = Rs2Widget.getWidget(BANK_TUTORIAL_GROUP, BANK_TUTORIAL_CONTAINER_CHILD);
            if (container == null || container.isHidden())
                return null;
            Widget closeContainer = Rs2Widget.getWidget(ONBOARDING_TIP_GROUP, SCREENHIGHLIGHT_CLOSE_CHILD);
            if (closeContainer == null || closeContainer.isHidden())
                return null;
            Widget[] children = closeContainer.getDynamicChildren();
            if (children != null)
                for (Widget child : children) {
                    if (child != null && !child.isHidden())
                        return child;
                }
            return closeContainer;
        }).orElse(null);
    }

    private void dismissBankTutorialIfPresent() {
        Widget closeButton = findBankTutorialCloseButton();
        if (closeButton == null)
            return;
        log.info("[SS] Dismissing first-time bank tutorial popup");
        Rs2Widget.clickWidget(closeButton);
        boolean closed = Global.sleepUntil(() -> (findBankTutorialCloseButton() == null), 2000);
        if (!closed) {
            Widget fallback = Rs2Widget.getWidget(ONBOARDING_TIP_GROUP, ONBOARDING_TIP_CLOSE_CHILD);
            if (fallback != null && !fallback.isHidden()) {
                log.info("[SS] Retrying bank tutorial dismiss on container widget");
                Rs2Widget.clickWidget(fallback);
                Global.sleepUntil(() -> (findBankTutorialCloseButton() == null), 2000);
            }
        }
        Global.sleep(300, 500);
    }

    public void tick() {
        dismissOnboardingTipIfPresent();
        dismissBankTutorialIfPresent();
        switch (this.phase) {
            case HOME_TELEPORT:
                doHomeTeleport();
                break;
            case BANK_CHECK:
                doBankCheck();
                break;
            case BANK_ITEMS:
                doBankItems();
                break;
            case GO_TO_DUKE:
                doGoToDuke();
                break;
            case FARM_TALISMANS:
                doFarmTalismans();
                break;
            case BANK_NOTE_BATCH:
                doBankNoteBatch();
                break;
            case WALK_TO_GE:
                doWalkToGe();
                break;
            case SELL_TALISMANS:
                doSellTalismans();
                break;
            case BUY_GEAR:
                doBuyGear();
                break;
            case BUY_RUNES:
                doBuyRunes();
                break;
            case EQUIP_GEAR:
                doEquipGear();
                break;
            case TRAIN_TELEPORT:
                doTrainTeleport();
                break;
            case TRAIN_WALK:
                doTrainWalk();
                break;
            case TRAIN:
                doTrain();
                break;
            case FINALIZE:
                doFinalize();
                break;
            case TELEPORT_CLAN_WARS:
                doTeleportClanWars();
                break;
            case WALK_TO_LOBBY:
                doWalkToLobby();
                break;
        }
    }

    private void doBankCheck() {
        log.info("[SS] BANK_CHECK: checking bank and depositing everything for clean startup state");
        if (!Rs2Bank.isOpen()) {
            Rs2Bank.walkToBankAndUseBank();
            if (!Global.sleepUntil(Rs2Bank::isOpen, 8000)) {
                log.warn("[SS] BANK_CHECK: bank did not open, retrying next tick");
                return;
            }
        }
        dismissBankTutorialIfPresent();
        if (isMeleeReadyForFfa()) {
            log.info("[SS] BANK_CHECK: account is melee-ready (Attack/Strength/Defence {}+, melee gear equipped or banked) - skipping self-sufficient startup", MELEE_SKILL_THRESHOLD);
            Rs2Bank.closeBank();
            Global.sleepUntil(() -> !Rs2Bank.isOpen(), 3000);
            this.phase = Phase.DONE;
            return;
        }
        depositEverythingToBank();
        log.info("[SS] BANK_CHECK complete: style={} coins={} talismanGp={} required~{}",
                this.trainingStyle, totalCoinPurse(), totalTalismanGpValue(), estimatedRequiredStartupCoins());
        detectAndSetPhase();
        if (this.phase == Phase.GO_TO_DUKE && Rs2Bank.isOpen()) {
            withdrawBankedTalismansAsNoted();
        }
        if (Rs2Bank.isOpen() && this.phase != Phase.BANK_ITEMS && this.phase != Phase.BANK_NOTE_BATCH
                && this.phase != Phase.EQUIP_GEAR) {
            Rs2Bank.closeBank();
            Global.sleepUntil(() -> !Rs2Bank.isOpen(), 3000);
        }
    }

    private void depositEverythingToBank() {
        if (!Rs2Bank.isOpen())
            return;
        Rs2Bank.setWithdrawAsItem();
        Global.sleep(200, 350);
        if (Rs2Equipment.isWearing()) {
            Rs2Bank.depositEquipment();
            Global.sleepUntil(() -> !Rs2Equipment.isWearing(), 3000);
        }
        if (!Rs2Inventory.isEmpty()) {
            Rs2Bank.depositAll();
            Global.sleepUntil(Rs2Inventory::isEmpty, 3000);
        }
        log.info("[SS] BANK: deposited inventory and equipped gear");
    }

    private void withdrawTrainingKit() {
        if (!Rs2Bank.isOpen()) {
            Rs2Bank.walkToBankAndUseBank();
            if (!Global.sleepUntil(Rs2Bank::isOpen, 8000))
                return;
        }
        dismissBankTutorialIfPresent();
        Rs2Bank.setWithdrawAsItem();
        Global.sleep(200, 350);
        if (Rs2Equipment.isWearing()) {
            Rs2Bank.depositEquipment();
            Global.sleepUntil(() -> !Rs2Equipment.isWearing(), 2500);
        }
        if (!Rs2Inventory.isEmpty()) {
            Rs2Bank.depositAll();
            Global.sleepUntil(Rs2Inventory::isEmpty, 3000);
        }

        int[] ids = gearIds();
        String[] names = gearNames();
        boolean bankRuneChainbody = wantsRuneChainbody()
                && (Rs2Bank.hasItem(RUNE_CHAINBODY_ID) || Rs2Bank.hasItem(RUNE_CHAINBODY_NAME));
        boolean bankAdamantChainbody = !bankRuneChainbody && wantsAdamantChainbody()
                && (Rs2Bank.hasItem(ADAMANT_CHAINBODY_ID) || Rs2Bank.hasItem(ADAMANT_CHAINBODY_NAME));
        boolean bankGreenDhideChaps = wantsGreenDhides()
                && (Rs2Bank.hasItem(GREEN_DHIDE_CHAPS_ID) || Rs2Bank.hasItem(GREEN_DHIDE_CHAPS_NAME));
        boolean bankGreenDhideVambraces = wantsGreenDhides()
                && (Rs2Bank.hasItem(GREEN_DHIDE_VAMBRACES_ID) || Rs2Bank.hasItem(GREEN_DHIDE_VAMBRACES_NAME));
        boolean keepRangedUpgradeBows = isRanged() && !isRangedClanWarsEndgame();
        for (int i = 0; i < ids.length; i++) {
            int id = ids[i];
            String name = names[i];
            if (!canEquipLevelForName(name)) continue;
            if (Rs2Equipment.isWearing(id) || Rs2Inventory.hasItem(id))
                continue;
            if (isBowName(name)) {
                // Ranged training keeps every bow in inventory so level-ups can equip the next bow without banking.
                if (!isRanged() && !keepRangedUpgradeBows && id != wantBowId())
                    continue;
            } else if (isRanged()) {
                if (name.equals("Studded body") && (bankAdamantChainbody || bankRuneChainbody || !canEquipLevelForName("Studded body"))) continue;
                if (name.equals("Studded chaps") && (bankGreenDhideChaps || !canEquipLevelForName("Studded chaps"))) continue;
                if (name.equals("Leather body") && (bankAdamantChainbody || bankRuneChainbody
                        || (canEquipLevelForName("Studded body") && (Rs2Bank.hasItem(1133) || Rs2Equipment.isWearing(1133))))) continue;
                if (name.equals("Leather chaps") && (bankGreenDhideChaps
                        || (canEquipLevelForName("Studded chaps") && (Rs2Bank.hasItem(1097) || Rs2Equipment.isWearing(1097))))) continue;
                if (name.equals("Leather vambraces") && bankGreenDhideVambraces) continue;
            }
            if (Rs2Bank.count(id) <= 0 && !Rs2Bank.hasItem(name))
                continue;
            if (Rs2Inventory.isFull())
                break;
            log.info("[SS] BANK: withdrawing training gear {}", name);
            Rs2Bank.withdrawX(id, 1);
            Global.sleepUntil(() -> Rs2Inventory.hasItem(id) || Rs2Inventory.hasItem(name), 2500);
        }

        withdrawOptionalRangedUpgrade(RUNE_CHAINBODY_NAME, RUNE_CHAINBODY_ID, bankRuneChainbody);
        withdrawOptionalRangedUpgrade(ADAMANT_CHAINBODY_NAME, ADAMANT_CHAINBODY_ID, bankAdamantChainbody);
        withdrawOptionalRangedUpgrade(GREEN_DHIDE_CHAPS_NAME, GREEN_DHIDE_CHAPS_ID, bankGreenDhideChaps);
        withdrawOptionalRangedUpgrade(GREEN_DHIDE_VAMBRACES_NAME, GREEN_DHIDE_VAMBRACES_ID, bankGreenDhideVambraces);

        if (shouldUseBluePartyhat() && !Rs2Equipment.isWearing(BLUE_PARTYHAT_ID)
                && !Rs2Inventory.hasItem(BLUE_PARTYHAT_ID) && Rs2Bank.count(BLUE_PARTYHAT_ID) > 0
                && !Rs2Inventory.isFull()) {
            log.info("[SS] BANK: withdrawing the blue partyhat");
            Rs2Bank.withdrawX(BLUE_PARTYHAT_ID, 1);
            Global.sleepUntil(() -> Rs2Inventory.hasItem(BLUE_PARTYHAT_ID), 2500);
        }

        if (isRanged()) {
            // Keep both arrow types in inventory during ranged training so no bank trip is needed when bow tier changes.
            withdrawSupplyFromBank(IRON_ARROW_ID, IRON_ARROW_NAME, IRON_ARROW_TARGET);
            withdrawSupplyFromBank(MITHRIL_ARROW_ID, MITHRIL_ARROW_NAME, mithrilArrowTarget());
        } else {
            withdrawSupplyFromBank(MIND_RUNE_ID, MIND_RUNE_NAME, MIND_RUNE_TARGET);
            if (!isMageClanWarsEndgame())
                withdrawSupplyFromBank(WATER_RUNE_ID, WATER_RUNE_NAME, WATER_RUNE_TARGET);
            if (magicLvl() >= WATER_BOLT_MAGIC_LEVEL)
                withdrawSupplyFromBank(CHAOS_RUNE_ID, CHAOS_RUNE_NAME, CHAOS_RUNE_TARGET);
            if (magicLvl() >= TELEKINETIC_GRAB_MAGIC_LEVEL)
                withdrawSupplyFromBank(LAW_RUNE_ID, LAW_RUNE_NAME, LAW_RUNE_TARGET);
        }
    }

    public void withdrawSupplyFromBank(int id, String name, int target) {
        if (!Rs2Bank.isOpen())
            return;
        int have = qtyOf(id, name);
        int need = target - have;
        if (need <= 0)
            return;
        int bankQty = Rs2Bank.count(id);
        if (bankQty <= 0)
            return;
        if (Rs2Inventory.isFull() && !Rs2Inventory.hasItem(id))
            return;
        int take = Math.min(need, bankQty);
        Rs2Bank.withdrawX(id, take);
        Global.sleepUntil(() -> qtyOf(id, name) >= have + take, 3000);
    }

    private void withdrawOptionalRangedUpgrade(String name, int id, boolean wanted) {
        if (!wanted || !Rs2Bank.isOpen() || Rs2Inventory.isFull())
            return;
        if (Rs2Inventory.hasItem(id) || Rs2Equipment.isWearing(id))
            return;
        if (!Rs2Bank.hasItem(id) && !Rs2Bank.hasItem(name))
            return;
        log.info("[SS] BANK: withdrawing optional ranged upgrade {}", name);
        Rs2Bank.withdrawX(id, 1);
        Global.sleepUntil(() -> Rs2Inventory.hasItem(id) || Rs2Inventory.hasItem(name), 2500);
    }

    private void doBankItems() {
        log.info("[SS] BANK_ITEMS: banking everything before farming talismans");
        if (Rs2Equipment.isWearing("Wooden shield")) {
            Rs2Equipment.unEquip("Wooden shield");
            Global.sleepUntil(() -> !Rs2Equipment.isWearing("Wooden shield"), 2500);
        }
        if (!Rs2Bank.isOpen()) {
            Rs2Bank.walkToBankAndUseBank();
            Global.sleepUntil(Rs2Bank::isOpen, 8000);
            if (!Rs2Bank.isOpen())
                return;
        }
        dismissBankTutorialIfPresent();
        depositEverythingToBank();
        withdrawBankedTalismansAsNoted();
        Rs2Bank.closeBank();
        Global.sleepUntil(() -> !Rs2Bank.isOpen(), 3000);
        this.phase = Phase.GO_TO_DUKE;
        log.info("[SS] BANK_ITEMS complete, moving to GO_TO_DUKE");
    }

    private void withdrawBankedTalismansAsNoted() {
        if (!Rs2Bank.isOpen())
            return;
        int bankUnnoted = Rs2Bank.count(AIR_TALISMAN_ID);
        int bankNoted = Rs2Bank.count(AIR_TALISMAN_NOTED);
        if (bankUnnoted <= 0 && bankNoted <= 0)
            return;
        if (!Rs2Bank.setWithdrawAsNote())
            return;
        if (bankUnnoted > 0 && !Rs2Inventory.isFull()) {
            log.info("[SS] BANK_ITEMS: withdrawing {} banked air talisman(s) as noted", bankUnnoted);
            Rs2Bank.withdrawAll(AIR_TALISMAN_ID);
            Global.sleepUntil(() -> !Rs2Bank.isOpen() || Rs2Bank.count(AIR_TALISMAN_ID) == 0
                    || Rs2Inventory.hasItem(AIR_TALISMAN_NOTED), 3000);
        }
        if (bankNoted > 0 && !Rs2Inventory.isFull()) {
            log.info("[SS] BANK_ITEMS: withdrawing {} banked noted air talisman(s)", bankNoted);
            Rs2Bank.withdrawAll(AIR_TALISMAN_NOTED);
            Global.sleepUntil(() -> !Rs2Bank.isOpen() || Rs2Bank.count(AIR_TALISMAN_NOTED) == 0, 3000);
        }
    }

    private void doGoToDuke() {
        if (DUKE_TILE.distanceTo(Rs2Player.getWorldLocation()) <= 3) {
            this.phase = Phase.FARM_TALISMANS;
            log.info("[SS] GO_TO_DUKE complete, moving to FARM_TALISMANS");
            return;
        }
        Rs2Walker.walkTo(DUKE_TILE);
    }

    private long lastDukeDialogueEnd = 0L;

    private int groundTalismanQuantity() {
        List<Rs2TileItemModel> items = Microbot.getRs2TileItemCache().query()
                .withId(AIR_TALISMAN_ID)
                .within(DROP_TILE, GROUND_PICKUP_RADIUS)
                .toList();
        int total = 0;
        for (Rs2TileItemModel item : items) {
            if (item != null && item.getQuantity() > 0)
                total += item.getQuantity();
        }
        return total;
    }

    private void doFarmTalismans() {
        if (Rs2Dialogue.isInDialogue()) {
            advanceDukeDialogue();
            return;
        }
        int target = batchTarget();
        int invCount = Rs2Inventory.itemQuantity(AIR_TALISMAN_ID);
        int onGround = groundTalismanQuantity();
        this.groundDropCount = onGround;

        if (invCount >= target) {
            this.phase = Phase.BANK_NOTE_BATCH;
            log.info("[SS] FARM_TALISMANS: inventory holds {} talismans, moving to BANK_NOTE_BATCH", invCount);
            return;
        }

        if (onGround > 0 && invCount + onGround >= target) {
            log.info("[SS] FARM_TALISMANS: batch coverable (inv={} + ground={} >= target={}), collecting",
                    invCount, onGround, target);
            pickupAllDropped(true);
            int newInvCount = Rs2Inventory.itemQuantity(AIR_TALISMAN_ID);
            if (newInvCount >= target || Rs2Inventory.isFull()) {
                this.phase = Phase.BANK_NOTE_BATCH;
                log.info("[SS] FARM_TALISMANS: {} talismans ready for bank/noting", newInvCount);
            } else {
                log.info("[SS] FARM_TALISMANS: collect partial (inv={} groundLeft={}), retrying next tick",
                        newInvCount, groundTalismanQuantity());
            }
            return;
        }

        long now = System.currentTimeMillis();
        if (onGround > 0) {
            if (this.lastGroundRefreshAt == 0L) {
                this.lastGroundRefreshAt = now;
            } else if (now - this.lastGroundRefreshAt >= GROUND_REFRESH_INTERVAL_MS) {
                log.info("[SS] FARM_TALISMANS: refreshing {} ground talisman(s)", onGround);
                pickupAllDropped(false);
                return;
            }
        }

        if (invCount > 0) {
            dropTalismans();
            return;
        }

        if (Rs2Inventory.isFull()) {
            this.phase = Phase.BANK_NOTE_BATCH;
            log.info("[SS] FARM_TALISMANS: inventory full with nothing to collect, moving to BANK_NOTE_BATCH");
            return;
        }

        talkToDukeForTalisman();
    }

    private void talkToDukeForTalisman() {
        if (System.currentTimeMillis() - this.lastDukeDialogueEnd < 4000L
                && !Rs2Dialogue.isInDialogue()) {
            Global.sleepUntil(() -> Rs2Inventory.hasItem(AIR_TALISMAN_ID), 3000);
            return;
        }
        Rs2NpcModel duke = Microbot.getRs2NpcCache().query().withId(DUKE_NPC_ID).nearest(10);
        if (duke == null) {
            log.warn("[SS] FARM_TALISMANS: Duke not found");
            Global.sleep(300, 500);
            return;
        }
        int before = Rs2Inventory.itemQuantity(AIR_TALISMAN_ID);
        if (!duke.click("Talk-to")) {
            Global.sleep(300, 500);
            return;
        }
        if (!Global.sleepUntil(Rs2Dialogue::isInDialogue, 6000))
            return;
        advanceDukeDialogue();
        this.lastDukeDialogueEnd = System.currentTimeMillis();
        Global.sleepUntil(() -> Rs2Inventory.itemQuantity(AIR_TALISMAN_ID) > before, 3500);
    }

    private void advanceDukeDialogue() {
        long deadline = System.currentTimeMillis() + DUKE_DIALOGUE_TIMEOUT_MS;
        int guard = 0;
        while (guard++ < 60 && System.currentTimeMillis() < deadline) {
            if (!Rs2Dialogue.isInDialogue())
                break;
            if (Rs2Dialogue.hasSelectAnOption()) {
                if (!Rs2Dialogue.clickOption("rune") && !Rs2Dialogue.clickOption("talisman")
                        && !Rs2Dialogue.getDialogueOptions().isEmpty())
                    Rs2Dialogue.keyPressForDialogueOption(1);
            } else if (Rs2Dialogue.hasContinue()) {
                Rs2Dialogue.clickContinue();
            } else {
                break;
            }
            Global.sleep(700, 1000);
        }
    }

    private void dropTalismans() {
        Rs2Walker.walkTo(DROP_TILE);
        Global.sleepUntil(() -> DROP_TILE.distanceTo(Rs2Player.getWorldLocation()) <= 1, 3000);
        int dropped = 0;
        int guard = 0;
        while (guard++ < 40 && Rs2Inventory.hasItem(AIR_TALISMAN_ID)) {
            int before = Rs2Inventory.itemQuantity(AIR_TALISMAN_ID);
            if (!Rs2Inventory.drop(AIR_TALISMAN_ID))
                break;
            if (!Global.sleepUntil(() -> Rs2Inventory.itemQuantity(AIR_TALISMAN_ID) < before, 2000))
                break;
            int after = Rs2Inventory.itemQuantity(AIR_TALISMAN_ID);
            dropped += before - after;
            this.dropsSinceLastRefresh += before - after;
        }
        this.groundDropCount = groundTalismanQuantity();
        if (dropped > 0) {
            log.info("[SS] FARM_TALISMANS: dropped {} talisman(s), ground={} dropsSinceRefresh={}",
                    dropped, this.groundDropCount, this.dropsSinceLastRefresh);
        }
    }

    private void pickupAllDropped(boolean keepInInventory) {
        int onGround = groundTalismanQuantity();
        if (onGround <= 0) {
            this.groundDropCount = 0;
            this.pickupRetryCount = 0;
            this.dropsSinceLastRefresh = 0;
            this.lastGroundRefreshAt = 0L;
            return;
        }
        log.info("[SS] Collecting {} ground talisman(s), keep={}", onGround, keepInInventory);
        Rs2Walker.walkTo(STAND_TILE);
        Global.sleepUntil(() -> STAND_TILE.distanceTo(Rs2Player.getWorldLocation()) <= 1, 3000);

        int picked = 0;
        int misses = 0;
        int guard = 0;
        while (guard++ < onGround + PICKUP_MAX_MISSES_PER_PASS
                && misses < PICKUP_MAX_MISSES_PER_PASS
                && !Rs2Inventory.isFull()) {
            Rs2TileItemModel talisman = Microbot.getRs2TileItemCache().query()
                    .withId(AIR_TALISMAN_ID)
                    .within(DROP_TILE, GROUND_PICKUP_RADIUS)
                    .nearest(GROUND_PICKUP_RADIUS);
            if (talisman == null) {
                misses++;
                log.warn("[SS] No ground talisman found to loot (miss {}/{}), retrying",
                        misses, PICKUP_MAX_MISSES_PER_PASS);
                Global.sleep(300, 500);
                continue;
            }
            int before = Rs2Inventory.itemQuantity(AIR_TALISMAN_ID);
            int groundBefore = groundTalismanQuantity();
            if (!talisman.click("Take")) {
                misses++;
                log.warn("[SS] Could not dispatch Take on ground talisman (miss {}/{}), retrying",
                        misses, PICKUP_MAX_MISSES_PER_PASS);
                Global.sleep(300, 500);
                continue;
            }
            boolean gotSome = Global.sleepUntil(
                    () -> Rs2Inventory.itemQuantity(AIR_TALISMAN_ID) > before, 2000);
            if (gotSome) {
                int delta = Rs2Inventory.itemQuantity(AIR_TALISMAN_ID) - before;
                picked += delta;
                misses = 0;
                Global.sleepUntil(() -> groundTalismanQuantity() <= groundBefore - delta, 1500);
            } else {
                misses++;
                log.warn("[SS] Take fired but inventory count did not increase (miss {}/{}), retrying",
                        misses, PICKUP_MAX_MISSES_PER_PASS);
                Global.sleep(300, 500);
            }
        }
        this.groundDropCount = groundTalismanQuantity();
        this.dropsSinceLastRefresh = 0;
        if (picked > 0) {
            this.pickupRetryCount = 0;
        } else {
            this.pickupRetryCount++;
            log.warn("[SS] Pickup pass made no progress ({}/{} failed passes) - {} talisman(s) still on ground",
                    this.pickupRetryCount, PICKUP_MAX_FAILED_PASSES, this.groundDropCount);
            if (this.pickupRetryCount >= PICKUP_MAX_FAILED_PASSES) {
                log.warn("[SS] Giving up on {} ground talisman(s) after {} failed pickup passes - resuming Duke farming",
                        this.groundDropCount, this.pickupRetryCount);
                this.groundDropCount = 0;
                this.dropsSinceLastRefresh = 0;
                this.pickupRetryCount = 0;
            }
        }
        log.info("[SS] Pickup pass: picked={} remainingOnGround={} inv={}", picked,
                this.groundDropCount, Rs2Inventory.itemQuantity(AIR_TALISMAN_ID));

        if (!keepInInventory) {
            this.lastGroundRefreshAt = System.currentTimeMillis();
            redropTalismans();
        }
    }

    private void redropTalismans() {
        if (!Rs2Inventory.hasItem(AIR_TALISMAN_ID))
            return;
        Rs2Walker.walkTo(DROP_TILE);
        Global.sleepUntil(() -> DROP_TILE.distanceTo(Rs2Player.getWorldLocation()) <= 1, 3000);
        int redropped = 0;
        int guard = 0;
        while (guard++ < 40 && Rs2Inventory.hasItem(AIR_TALISMAN_ID)) {
            int before = Rs2Inventory.itemQuantity(AIR_TALISMAN_ID);
            if (!Rs2Inventory.drop(AIR_TALISMAN_ID))
                break;
            if (!Global.sleepUntil(() -> Rs2Inventory.itemQuantity(AIR_TALISMAN_ID) < before, 2000))
                break;
            redropped += before - Rs2Inventory.itemQuantity(AIR_TALISMAN_ID);
        }
        this.groundDropCount = groundTalismanQuantity();
        log.info("[SS] Refresh redrop: redropped={} ground={}", redropped, this.groundDropCount);
    }

    private boolean depositAllKeepingTalismans() {
        if (!Rs2Bank.isOpen())
            return false;
        if (!Rs2Bank.setWithdrawAsNote())
            return false;
        if (!Rs2Inventory.isEmpty()) {
            log.info("[SS] BANK_NOTE_BATCH: depositing inventory");
            if (!Rs2Bank.depositAll()) {
                log.warn("[SS] BANK_NOTE_BATCH: deposit all failed");
                return false;
            }
            if (!Global.sleepUntil(Rs2Inventory::isEmpty, 3000)) {
                log.warn("[SS] BANK_NOTE_BATCH: inventory not empty after deposit");
                return false;
            }
        }
        int unnotedInBank = Rs2Bank.count(AIR_TALISMAN_ID);
        if (unnotedInBank > 0 && !Rs2Bank.withdrawAll(AIR_TALISMAN_ID)) {
            log.warn("[SS] BANK_NOTE_BATCH: could not withdraw unnoted air talismans");
            return false;
        }
        return Global.sleepUntil(() -> !Rs2Bank.isOpen() || Rs2Inventory.hasItem(AIR_TALISMAN_NOTED)
                || Rs2Inventory.hasItem(AIR_TALISMAN_ID) || Rs2Bank.count(AIR_TALISMAN_ID) == 0, 3000);
    }

    private void doBankNoteBatch() {
        if (!Rs2Bank.isOpen()) {
            Rs2Bank.walkToBankAndUseBank();
            Global.sleepUntil(Rs2Bank::isOpen, 8000);
            if (!Rs2Bank.isOpen())
                return;
        }
        dismissBankTutorialIfPresent();
        boolean noted = false;
        for (int attempt = 1; attempt <= 5 && !noted; attempt++) {
            if (!Rs2Bank.isOpen()) {
                Rs2Bank.walkToBankAndUseBank();
                Global.sleepUntil(Rs2Bank::isOpen, 8000);
                if (!Rs2Bank.isOpen())
                    continue;
            }
            boolean banked = depositAllKeepingTalismans();
            noted = banked && !Rs2Inventory.hasItem(AIR_TALISMAN_ID)
                    && (Rs2Inventory.hasItem(AIR_TALISMAN_NOTED) || Rs2Bank.count(AIR_TALISMAN_ID) == 0);
            log.info("[SS] BANK_NOTE_BATCH attempt {}: invUnnoted={} invNoted={} bankUnnoted={} ok={}", attempt,
                    Rs2Inventory.itemQuantity(AIR_TALISMAN_ID), Rs2Inventory.itemQuantity(AIR_TALISMAN_NOTED),
                    Rs2Bank.count(AIR_TALISMAN_ID), noted);
        }
        if (!noted) {
            log.warn("[SS] BANK_NOTE_BATCH failed - retrying next tick");
            return;
        }

        int bankUnnoted = Rs2Bank.count(AIR_TALISMAN_ID);
        int bankNoted = Rs2Bank.count(AIR_TALISMAN_NOTED);
        int invNoted = Rs2Inventory.itemQuantity(AIR_TALISMAN_NOTED);
        int total = bankUnnoted + bankNoted + invNoted;
        int required = (this.restock && this.returnToClanWarsAfterRestock && !this.resumeTrainingAfterRestock)
                ? requiredRestockSupplyCost()
                : estimatedRequiredStartupCoins();
        long value = (long) total * TALISMAN_SELL_PRICE + totalCoinPurse();
        log.info("[SS] BANK_NOTE_BATCH: totalTalismans={} value={} required~={} bankUnnoted={} bankNoted={} invNoted={} restockSupply={}",
                total, value, required, bankUnnoted, bankNoted, invNoted,
                this.restock && this.returnToClanWarsAfterRestock && !this.resumeTrainingAfterRestock);

        if (this.farm) {
            Rs2Bank.closeBank();
            Global.sleepUntil(() -> !Rs2Bank.isOpen(), 3000);
            this.talismanBatch++;
            this.groundDropCount = 0;
            this.dropsSinceLastRefresh = 0;
            this.pickupRetryCount = 0;
            this.lastGroundRefreshAt = 0L;
            this.phase = Phase.GO_TO_DUKE;
            log.info("[SS] BANK_NOTE_BATCH: farm mode - continuing talisman farming");
            return;
        }

        if (hasEnoughCoinsForStartup()) {
            Rs2Bank.closeBank();
            Global.sleepUntil(() -> !Rs2Bank.isOpen(), 3000);
            this.bankChecked = false;
            this.phase = Phase.BANK_CHECK;
            log.info("[SS] BANK_NOTE_BATCH: enough coins available ({} >= ~{}), skipping talisman sale and re-evaluating startup needs",
                    totalCoinPurse(), requiredStartupCoins());
            return;
        }

        if (value < required) {
            Rs2Bank.closeBank();
            Global.sleepUntil(() -> !Rs2Bank.isOpen(), 3000);
            this.talismanBatch++;
            this.groundDropCount = 0;
            this.dropsSinceLastRefresh = 0;
            this.pickupRetryCount = 0;
            this.lastGroundRefreshAt = 0L;
            this.phase = Phase.GO_TO_DUKE;
            log.info("[SS] BANK_NOTE_BATCH: not enough talisman value yet ({} < {}), farming more", value, required);
            return;
        }

        if (invNoted <= 0 && bankNoted > 0) {
            Rs2Bank.withdrawAll(AIR_TALISMAN_NOTED);
            Global.sleepUntil(() -> Rs2Inventory.hasItem(AIR_TALISMAN_NOTED), 3000);
            invNoted = Rs2Inventory.itemQuantity(AIR_TALISMAN_NOTED);
        }
        Rs2Bank.closeBank();
        Global.sleepUntil(() -> !Rs2Bank.isOpen(), 3000);

        if (invNoted > 0) {
            this.phase = Phase.WALK_TO_GE;
            log.info("[SS] BANK_NOTE_BATCH complete, moving to WALK_TO_GE with {} noted talismans", invNoted);
        } else {
            this.phase = Phase.GO_TO_DUKE;
            log.warn("[SS] BANK_NOTE_BATCH: no noted talismans available after noting, resuming farming");
        }
    }

    private void doWalkToGe() {
        if (Rs2GrandExchange.walkToGrandExchange()) {
            this.talismanSellPrice = TALISMAN_SELL_PRICE;
            this.talismanSellOfferAt = 0L;
            this.talismanSoldQty = 0;
            this.phase = Phase.SELL_TALISMANS;
            log.info("[SS] WALK_TO_GE complete, moving to SELL_TALISMANS");
        }
    }

    private int openTalismanSellPrice() {
        return Microbot.getClientThread().runOnClientThreadOptional(() -> {
            GrandExchangeOffer[] offers = Microbot.getClient().getGrandExchangeOffers();
            if (offers == null)
                return -1;
            for (GrandExchangeOffer o : offers) {
                if (o != null && o.getItemId() == AIR_TALISMAN_ID) {
                    GrandExchangeOfferState st = o.getState();
                    if (st == GrandExchangeOfferState.SELLING || st == GrandExchangeOfferState.SOLD || st == GrandExchangeOfferState.CANCELLED_SELL)
                        return (int) o.getPrice();
                }
            }
            return -1;
        }).orElse(-1);
    }

    private boolean talismanSellStillOpen() {
        return Microbot.getClientThread().runOnClientThreadOptional(() -> {
            GrandExchangeOffer[] offers = Microbot.getClient().getGrandExchangeOffers();
            if (offers == null)
                return false;
            for (GrandExchangeOffer o : offers) {
                if (o != null && o.getItemId() == AIR_TALISMAN_ID && o.getState() == GrandExchangeOfferState.SELLING)
                    return true;
            }
            return false;
        }).orElse(false);
    }

    private void doSellTalismans() {
        if (!Rs2GrandExchange.isOpen()) {
            log.info("[SS] SELL_TALISMANS: GE not open (player at {}), attempting to open", Rs2Player.getWorldLocation());
            boolean opened = Rs2GrandExchange.openExchange();
            boolean becameOpen = Global.sleepUntil(Rs2GrandExchange::isOpen, 5000);
            log.info("[SS] SELL_TALISMANS: openExchange() returned {}, isOpen now {}", opened, becameOpen);
            return;
        }
        if (talismanSellStillOpen()) {
            manageOpenTalismanOffer();
            return;
        }
        this.talismanSellOfferAt = 0L;
        if (Rs2Inventory.hasItem(AIR_TALISMAN_NOTED) || Rs2Inventory.hasItem(AIR_TALISMAN_ID)) {
            int qty = Rs2Inventory.itemQuantity(AIR_TALISMAN_NOTED) + Rs2Inventory.itemQuantity(AIR_TALISMAN_ID);
            if (qty <= 0)
                qty = 1;
            int price = this.talismanSellPrice;
            log.info("[SS] SELL_TALISMANS: selling {} Air talisman @ {} each (library offer flow)", qty, price);
            boolean ok = Rs2GrandExchange.sellItem("Air talisman", qty, price);
            Global.sleep(500, 800);
            if (talismanSellStillOpen()) {
                this.talismanSellOfferAt = System.currentTimeMillis();
                this.talismanSoldQty = talismanOffersSoldQuantity();
            }
            log.info("[SS] SELL_TALISMANS: sellItem ok={} offer price on the exchange = {}", ok, openTalismanSellPrice());
            return;
        }
        log.info("[SS] SELL_TALISMANS: collecting sale proceeds");
        Rs2GrandExchange.collectAllToInventory();
        Global.sleep(800, 1200);
        if ((openTalismanSellPrice() > 0 || !Rs2Inventory.hasItem("Coins")) && !Rs2Inventory.hasItem("Coins"))
            return;

        if (this.endgame) {
            if (geBuyActive(MIND_RUNE_ID) || endgameRuneShortfall() <= 0 || coins() >= endgameRuneCost()) {
                this.phase = Phase.BUY_RUNES;
                log.info("[SS] SELL_TALISMANS complete ({} coins, {} mind runes) - buying the FFA rune stack", coins(), mindRunes());
            } else {
                log.info("[SS] SELL_TALISMANS complete ({} coins) - {} mind runes still needed (about {} coins), farming more",
                        coins(), endgameRuneShortfall(), endgameRuneCost());
                restartEndgameFarmCycle();
            }
            return;
        }

        int required = requiredStartupCoins();
        if (coins() < required && !this.restock) {
            log.info("[SS] SELL_TALISMANS: inv coins {} below required ~{} - banking to re-evaluate total funds/gear", coins(), required);
            Rs2GrandExchange.closeExchange();
            Global.sleepUntil(() -> !Rs2GrandExchange.isOpen(), 3000);
            this.bankChecked = false;
            this.phase = Phase.BANK_CHECK;
            return;
        }

        this.phase = (this.restock && allGearOwnedOrEquipped()) ? Phase.BUY_RUNES : Phase.BUY_GEAR;
        log.info("[SS] SELL_TALISMANS complete ({} coins inv, {} total), moving to {}", coins(), totalCoinPurse(), this.phase);
    }

    private int talismanOffersSoldQuantity() {
        return Microbot.getClientThread().runOnClientThreadOptional(() -> {
            GrandExchangeOffer[] offers = Microbot.getClient().getGrandExchangeOffers();
            if (offers == null)
                return 0;
            int sold = 0;
            for (GrandExchangeOffer o : offers) {
                if (o != null && o.getItemId() == AIR_TALISMAN_ID)
                    sold += o.getQuantitySold();
            }
            return sold;
        }).orElse(0);
    }

    private void manageOpenTalismanOffer() {
        long now = System.currentTimeMillis();
        if (this.talismanSellOfferAt == 0L) {
            this.talismanSellOfferAt = now;
            this.talismanSoldQty = talismanOffersSoldQuantity();
            Global.sleep(500, 800);
            return;
        }
        int soldNow = talismanOffersSoldQuantity();
        if (soldNow > this.talismanSoldQty) {
            this.talismanSoldQty = soldNow;
            this.talismanSellOfferAt = now;
            Global.sleep(800, 1200);
            return;
        }
        if (now - this.talismanSellOfferAt < TALISMAN_SELL_WAIT_MS) {
            Global.sleep(800, 1200);
            return;
        }
        int nextPrice = Math.max(TALISMAN_SELL_MIN_PRICE, this.talismanSellPrice - TALISMAN_SELL_STEP);
        if (nextPrice >= this.talismanSellPrice) {
            Global.sleep(800, 1200);
            return;
        }
        log.info("[SS] SELL_TALISMANS: air talismans not selling at {} after {}s - relisting at {} each",
                this.talismanSellPrice, TALISMAN_SELL_WAIT_MS / 1000, nextPrice);
        Rs2GrandExchange.abortAllOffers(false);
        Global.sleep(800, 1200);
        Rs2GrandExchange.collectAllToInventory();
        Global.sleep(300, 500);
        this.talismanSellPrice = nextPrice;
        this.talismanSellOfferAt = 0L;
        this.talismanSoldQty = 0;
    }

    private boolean geBuyActive(int itemId) {
        return Microbot.getClientThread().runOnClientThreadOptional(() -> {
            GrandExchangeOffer[] offers = Microbot.getClient().getGrandExchangeOffers();
            if (offers == null)
                return false;
            for (GrandExchangeOffer o : offers) {
                if (o != null && o.getItemId() == itemId && o.getState() == GrandExchangeOfferState.BUYING)
                    return true;
            }
            return false;
        }).orElse(false);
    }

    private void doBuyGear() {
        if (!Rs2GrandExchange.isOpen()) {
            Rs2GrandExchange.openExchange();
            Global.sleepUntil(Rs2GrandExchange::isOpen, 3000);
            return;
        }
        List<String> kitNow = kit();
        if (this.gearIndex >= kitNow.size()) {
            this.phase = Phase.BUY_RUNES;
            log.info("[SS] BUY_GEAR complete, moving to BUY_RUNES");
            return;
        }
        String name = kitNow.get(this.gearIndex);
        int id = gearIds()[this.gearIndex];
        if (this.gearGaveUp.contains(name)) {
            this.gearIndex++;
            return;
        }
        boolean banked = Rs2Bank.hasItem(id);
        if (!ownsOrWears(name) && !banked) {
            Rs2GrandExchange.collectAllToInventory();
            Global.sleepUntil(() -> ownsOrWears(name), 2500);
        }
        if (ownsOrWears(name) || banked) {
            this.gearIndex++;
            this.gearOfferPlaced.put(name, false);
            log.info("[SS] BUY_GEAR: already {} {}, moving to next item ({} remaining)",
                    ownsOrWears(name) ? "own" : "banked", name, kitNow.size() - this.gearIndex);
            return;
        }
        long now = System.currentTimeMillis();
        boolean active = geBuyActive(id);
        boolean placed = this.gearOfferPlaced.getOrDefault(name, false);
        long at = this.gearOfferAt.getOrDefault(name, 0L);
        int base = priceOf(name);
        int price = gearPrice(name);
        int maxPrice = base + GEAR_MAX_BUMP;
        if (active) {
            if (placed && now - at > GEAR_FILL_WAIT_MS && price < maxPrice) {
                int nextPrice = Math.min(maxPrice, price + 1);
                log.warn("[SS] BUY_GEAR: {} @ {} did not fill in {}s - cancelling, trying {}", name, price, GEAR_FILL_WAIT_MS / 1000, nextPrice);
                Rs2GrandExchange.abortAllOffers(false);
                Global.sleep(800, 1200);
                Rs2GrandExchange.collectAllToInventory();
                Global.sleep(500, 800);
                this.gearPriceOverride.put(name, nextPrice);
                this.gearOfferPlaced.put(name, false);
                return;
            }
            if (placed && now - at > GEAR_FILL_WAIT_MS * 3) {
                log.warn("[SS] BUY_GEAR: {} never filled at {} - skipping", name, price);
                this.gearGaveUp.add(name);
                this.gearIndex++;
                return;
            }
            Global.sleep(500, 800);
            return;
        }
        if (placed && now - at < 4000L) {
            Global.sleep(500, 800);
            return;
        }
        this.gearOfferPlaced.put(name, false);
        int coins = coins();
        if (coins < price) {
            log.warn("[SS] BUY_GEAR: not enough coins for {} (need {}, have {}) - skipping", name, price, coins);
            this.gearGaveUp.add(name);
            this.gearIndex++;
            return;
        }
        log.info("[SS] BUY_GEAR: placing buy offer for {} @ {}", name, price);
        Rs2GrandExchange.buyItem(name, price, 1);
        this.gearOfferPlaced.put(name, true);
        this.gearOfferAt.put(name, now);
        Global.sleep(600, 900);
    }

    private int runeBasePrice(int id) {
        return (id == MIND_RUNE_ID) ? MIND_RUNE_BUY_PRICE : WATER_RUNE_BUY_PRICE;
    }

    private int runePrice() {
        return this.runePrice.getOrDefault(SelfSufficientStartup.MIND_RUNE_ID, runeBasePrice(SelfSufficientStartup.MIND_RUNE_ID));
    }

    private void doBuyRunes() {
        if (!Rs2GrandExchange.isOpen()) {
            Rs2GrandExchange.openExchange();
            Global.sleepUntil(Rs2GrandExchange::isOpen, 3000);
            return;
        }
        Rs2GrandExchange.collectAllToInventory();
        Global.sleep(300, 500);
        long now = System.currentTimeMillis();
        if (isRanged()) {
            doBuyArrows(now);
            return;
        }
        if (isMageClanWarsEndgame()) {
            doBuyEndgameRunes(now);
            return;
        }
        if (mindRunes() < MIND_RUNE_TARGET && buyRuneStep(MIND_RUNE_ID, MIND_RUNE_NAME, MIND_RUNE_TARGET, now))
            return;
        if (waterRunes() < WATER_RUNE_TARGET && buyRuneStep(WATER_RUNE_ID, WATER_RUNE_NAME, WATER_RUNE_TARGET, now))
            return;
        Rs2GrandExchange.closeExchange();
        Global.sleepUntil(() -> !Rs2GrandExchange.isOpen(), 3000);
        this.equipGearWithdrawn = false;
        this.equipGearTries = 0;
        this.phase = Phase.EQUIP_GEAR;
        log.info("[SS] BUY_RUNES complete (mind {}, water {}, coins left {}), moving to EQUIP_GEAR", mindRunes(), waterRunes(), coins());
    }

    private void doBuyEndgameRunes(long now) {
        if (mindRunes() < ENDGAME_MIND_RUNE_TARGET) {
            if (buyRuneStep(MIND_RUNE_ID, MIND_RUNE_NAME, ENDGAME_MIND_RUNE_TARGET, now))
                return;
            if (geBuyActive(MIND_RUNE_ID)) {
                Global.sleep(600, 900);
                return;
            }
            if (mindRunes() < ENDGAME_MIND_RUNE_TARGET) {
                log.info("[SS] BUY_RUNES: {} mind runes still needed, only {} coins at {} each - farming more talismans",
                        ENDGAME_MIND_RUNE_TARGET - mindRunes(), coins(), runePrice());
                restartEndgameFarmCycle();
                return;
            }
        }
        Rs2GrandExchange.closeExchange();
        Global.sleepUntil(() -> !Rs2GrandExchange.isOpen(), 3000);
        this.clanWarsTeleportTries = 0;
        this.lobbyWalkTries = 0;
        this.phase = Phase.TELEPORT_CLAN_WARS;
        log.info("[SS] BUY_RUNES complete ({} mind runes, {} coins left) - teleporting to Clan Wars", mindRunes(), coins());
    }

    private void doBuyArrows(long now) {
        if (!usesMithrilArrowsOnly() && ironArrows() < IRON_ARROW_TARGET
                && buyAmmoStep(IRON_ARROW_ID, IRON_ARROW_NAME, IRON_ARROW_BUY_PRICE, IRON_ARROW_TARGET, now))
            return;
        // Mithril is always the priority; optional armour is only bought with gp left after mithril.
        if (buyAmmoStep(MITHRIL_ARROW_ID, MITHRIL_ARROW_NAME, MITHRIL_ARROW_BUY_PRICE, mithrilArrowTarget(), now))
            return;
        if (isRangedClanWarsEndgame() && coins() >= MITHRIL_ARROW_BUY_PRICE) {
            // End-game: keep turning all remaining gp into mithril arrows (no armour upgrades).
            Global.sleep(500, 800);
            return;
        }
        if (buyOptionalRangedUpgradeStep(now))
            return;
        Rs2GrandExchange.collectAllToInventory();
        Global.sleep(300, 500);
        Rs2GrandExchange.closeExchange();
        Global.sleepUntil(() -> !Rs2GrandExchange.isOpen(), 3000);
        this.equipGearWithdrawn = false;
        this.equipGearTries = 0;
        this.phase = Phase.EQUIP_GEAR;
        log.info("[SS] BUY_AMMO complete (iron {}, mithril {}, coins left {}), moving to EQUIP_GEAR",
                ironArrows(), mithrilArrows(), coins());
    }

    private String nextOptionalRangedUpgradeToBuy() {
        for (String name : optionalRangedUpgrades()) {
            if (this.gearGaveUp.contains(name))
                continue;
            if (ownsOrWears(name, optionalRangedUpgradeId(name)))
                continue;
            return name;
        }
        return null;
    }

    private boolean buyOptionalRangedUpgradeStep(long now) {
        String name = nextOptionalRangedUpgradeToBuy();
        if (name == null)
            return false;
        int id = optionalRangedUpgradeId(name);
        boolean active = geBuyActive(id);
        boolean placed = this.gearOfferPlaced.getOrDefault(name, false);
        long at = this.gearOfferAt.getOrDefault(name, 0L);
        int base = optionalRangedUpgradePrice(name);
        int price = this.gearPriceOverride.getOrDefault(name, base);
        int maxPrice = base + GEAR_MAX_BUMP;
        if (active) {
            if (placed && now - at > GEAR_FILL_WAIT_MS && price < maxPrice) {
                int nextPrice = Math.min(maxPrice, price + 1);
                log.warn("[SS] BUY_AMMO: optional {} @ {} did not fill in {}s - cancelling, trying {}",
                        name, price, GEAR_FILL_WAIT_MS / 1000, nextPrice);
                Rs2GrandExchange.abortAllOffers(false);
                Global.sleep(800, 1200);
                Rs2GrandExchange.collectAllToInventory();
                Global.sleep(500, 800);
                this.gearPriceOverride.put(name, nextPrice);
                this.gearOfferPlaced.put(name, false);
                return true;
            }
            if (placed && now - at > GEAR_FILL_WAIT_MS * 3) {
                log.warn("[SS] BUY_AMMO: optional {} never filled at {} - skipping", name, price);
                this.gearGaveUp.add(name);
                return true;
            }
            Global.sleep(500, 800);
            return true;
        }
        if (placed && now - at < 4000L) {
            Global.sleep(500, 800);
            return true;
        }
        this.gearOfferPlaced.put(name, false);
        int coins = coins();
        if (coins < price) {
            log.info("[SS] BUY_AMMO: only {} coins left after mithril arrows - skipping optional {}", coins, name);
            this.gearGaveUp.add(name);
            return true;
        }
        log.info("[SS] BUY_AMMO: placing optional upgrade buy offer for {} @ {} ({} coins left)", name, price, coins);
        Rs2GrandExchange.buyItem(name, price, 1);
        this.gearOfferPlaced.put(name, true);
        this.gearOfferAt.put(name, now);
        Global.sleep(600, 900);
        return true;
    }

    private boolean buyRuneStep(int id, String name, int target, long now) {
        return buySupplyStep(id, name, runeBasePrice(id), target, now, RUNE_MAX_BUMP, RUNE_FILL_WAIT_MS,
                this.runePrice, this.runeOfferAt, this.runeOfferPlaced, "BUY_RUNES");
    }

    private boolean buyAmmoStep(int id, String name, int basePrice, int target, long now) {
        return buySupplyStep(id, name, basePrice, target, now, AMMO_MAX_BUMP, AMMO_FILL_WAIT_MS,
                this.ammoPrice, this.ammoOfferAt, this.ammoOfferPlaced, "BUY_AMMO");
    }

    private boolean buySupplyStep(int id, String name, int basePrice, int target, long now,
                                  int maxBump, long fillWaitMs,
                                  Map<Integer, Integer> priceMap, Map<Integer, Long> offerAtMap,
                                  Map<Integer, Boolean> offerPlacedMap, String phaseLog) {
        int have = qtyOf(id, name);
        if (have >= target)
            return false;
        boolean active = geBuyActive(id);
        boolean placed = offerPlacedMap.getOrDefault(id, false);
        long at = offerAtMap.getOrDefault(id, 0L);
        int price = priceMap.getOrDefault(id, basePrice);
        if (active) {
            if (placed && now - at > fillWaitMs && price < basePrice + maxBump) {
                log.warn("[SS] {}: {} @ {} did not fill in {}s - cancelling, trying {}", phaseLog, name, price,
                        fillWaitMs / 1000, price + 1);
                Rs2GrandExchange.abortAllOffers(false);
                Global.sleep(800, 1200);
                Rs2GrandExchange.collectAllToInventory();
                Global.sleep(500, 800);
                priceMap.put(id, price + 1);
                offerPlacedMap.put(id, false);
                return true;
            }
            if (placed && now - at > fillWaitMs * 3) {
                log.warn("[SS] {}: {} never filled at {} - leaving the offer to finish", phaseLog, name, price);
                return false;
            }
            Global.sleep(500, 800);
            return true;
        }
        if (placed && now - at < 4000L) {
            Global.sleep(500, 800);
            return true;
        }
        offerPlacedMap.put(id, false);
        int coins = coins();
        int qty = (int) Math.min((long) target - have, coins / price);
        if (qty <= 0) {
            log.warn("[SS] {}: not enough coins for {} (price {}, have {})", phaseLog, name, price, coins);
            return false;
        }
        log.info("[SS] {}: placing buy offer for {} {} @ {}", phaseLog, qty, name, price);
        Rs2GrandExchange.buyItem(name, price, qty);
        offerPlacedMap.put(id, true);
        offerAtMap.put(id, now);
        Global.sleep(600, 900);
        return true;
    }

    private int endgameRuneShortfall() {
        return Math.max(0, ENDGAME_MIND_RUNE_TARGET - mindRunes());
    }

    private int endgameRuneCost() {
        int shortfall = endgameRuneShortfall();
        if (shortfall <= 0)
            return 0;
        return shortfall * runePrice() + ENDGAME_COIN_BUFFER;
    }

    private void beginEndgameRunes() {
        this.endgame = true;
        this.restock = false;
        this.farm = false;
        this.talismanBatch = 1;
        this.batchesThisRun = TALISMAN_BATCHES;
        this.groundDropCount = 0;
        this.dropsSinceLastRefresh = 0;
        this.pickupRetryCount = 0;
        this.lastGroundRefreshAt = 0L;
        this.clanWarsTeleportTries = 0;
        this.lobbyWalkTries = 0;
        resetMarketState();
        if (endgameRuneShortfall() <= 0) {
            this.phase = Phase.TELEPORT_CLAN_WARS;
        } else if (coins() >= endgameRuneCost()) {
            this.phase = Phase.WALK_TO_GE;
        } else {
            this.phase = Phase.GO_TO_DUKE;
        }
        log.info("[SS] Endgame rune grind started - {} mind runes needed ({}), {} coins held, phase {}",
                endgameRuneShortfall(), ENDGAME_MIND_RUNE_TARGET, coins(), this.phase);
    }

    private void beginRangedEndgame() {
        this.restock = false;
        this.farm = false;
        this.clanWarsTeleportTries = 0;
        this.lobbyWalkTries = 0;
        if (coins() >= MITHRIL_ARROW_BUY_PRICE) {
            this.endgame = true;
            resetMarketState();
            this.phase = Rs2GrandExchange.isOpen() ? Phase.BUY_RUNES : Phase.WALK_TO_GE;
            log.info("[SS] Ranged training complete (Ranged {}, Defence {}) - spending remaining {} gp on mithril arrows before Clan Wars",
                    rangedLvl(), defenceLvl(), coins());
        } else {
            this.endgame = false;
            this.phase = Phase.TELEPORT_CLAN_WARS;
            log.info("[SS] Ranged training complete (Ranged {}, Defence {}) - teleporting to Clan Wars",
                    rangedLvl(), defenceLvl());
        }
    }

    private void restartEndgameFarmCycle() {
        if (Rs2GrandExchange.isOpen()) {
            Rs2GrandExchange.abortAllOffers(false);
            Global.sleep(800, 1200);
            Rs2GrandExchange.collectAllToInventory();
            Global.sleep(300, 500);
            Rs2GrandExchange.closeExchange();
            Global.sleepUntil(() -> !Rs2GrandExchange.isOpen(), 3000);
        }
        this.talismanBatch = 1;
        this.batchesThisRun = TALISMAN_BATCHES;
        this.groundDropCount = 0;
        this.dropsSinceLastRefresh = 0;
        this.pickupRetryCount = 0;
        this.lastGroundRefreshAt = 0L;
        resetMarketState();
        this.phase = Phase.GO_TO_DUKE;
        log.info("[SS] Endgame farm cycle restarted - moving to GO_TO_DUKE");
    }

    private void doEquipGear() {
        if (this.equipGearWithdrawn) {
            if (equipTrainingKitStep())
                return;
            if (allGearEquipped()) {
                this.equipGearWithdrawn = false;
                this.equipGearTries = 0;
                finishEquipGear();
                return;
            }
            this.equipGearWithdrawn = false;
            if (this.equipGearTries >= EQUIP_GEAR_MAX_TRIES) {
                log.warn("[SS] EQUIP_GEAR: gear still incomplete after {} attempt(s) - missing {} - continuing without it",
                        this.equipGearTries, missingGearNames());
                this.equipGearTries = 0;
                finishEquipGear();
                return;
            }
            log.info("[SS] EQUIP_GEAR: nothing left to equip from inventory - returning to the bank (attempt {}/{})",
                    this.equipGearTries, EQUIP_GEAR_MAX_TRIES);
        }

        if (allGearEquipped()) {
            finishEquipGear();
            return;
        }

        if (!Rs2Bank.isOpen()) {
            if (Rs2Bank.walkToBankAndUseBank()) {
                Global.sleepUntil(Rs2Bank::isOpen, 8000);
            }
            if (!Rs2Bank.isOpen()) {
                log.warn("[SS] EQUIP_GEAR: bank not open, retrying next tick");
                return;
            }
        }
        if (Rs2Bank.isOpen()) {
            withdrawTrainingKit();
            Rs2Bank.closeBank();
            Global.sleepUntil(() -> !Rs2Bank.isOpen(), 3000);
            this.equipGearWithdrawn = true;
            this.equipGearTries++;
        }
    }

    private void finishEquipGear() {
        boolean wasRestock = this.restock;
        boolean returnToClanWars = this.returnToClanWarsAfterRestock;
        boolean resumeTraining = this.resumeTrainingAfterRestock;
        this.restock = false;
        this.returnToClanWarsAfterRestock = false;
        this.resumeTrainingAfterRestock = false;
        if (this.farm) {
            restartFarmCycle();
            return;
        }
        if (isRanged() && !hasTrainingSupplies()) {
            boolean backToClanWars = returnToClanWars || isAtClanWarsArea();
            if (trainNeeded() && !backToClanWars) {
                log.info("[SS] EQUIP_GEAR complete, out of arrows - restocking for training");
                beginRestock(true);
                return;
            }
            if (!trainNeeded()) {
                log.warn("[SS] EQUIP_GEAR complete, no arrows left but ranged training is done - continuing to Clan Wars");
                this.clanWarsTeleportTries = 0;
                this.lobbyWalkTries = 0;
                this.phase = Phase.TELEPORT_CLAN_WARS;
                return;
            }
            log.info("[SS] EQUIP_GEAR complete, out of arrows - restocking then returning to Clan Wars");
            beginRestock(false);
            return;
        }
        if (!isRanged() && !hasTrainingSupplies()) {
            if (trainNeeded()) {
                log.info("[SS] EQUIP_GEAR complete, out of runes - restocking for training");
                beginRestock(true);
                return;
            }
            log.warn("[SS] EQUIP_GEAR complete, no runes left but mage training is done - continuing to Clan Wars");
            this.clanWarsTeleportTries = 0;
            this.lobbyWalkTries = 0;
            this.phase = Phase.TELEPORT_CLAN_WARS;
            return;
        }
        if ((!wasRestock || resumeTraining) && trainNeeded()) {
            this.tpTries = 0;
            this.phase = trainEntryPhase();
            if (isRanged())
                log.info("[SS] EQUIP_GEAR complete - training next (Ranged {}/{}, Defence {}/{})",
                        rangedLvl(), RANGED_TARGET, defenceLvl(), defenceTarget());
            else
                log.info("[SS] EQUIP_GEAR complete - training next (Magic {}/{}, Defence {}/{})",
                        magicLvl(), MAGIC_TARGET, defenceLvl(), defenceTarget());
            return;
        }
        if (returnToClanWars && !resumeTraining) {
            this.clanWarsTeleportTries = 0;
            this.lobbyWalkTries = 0;
            this.phase = Phase.TELEPORT_CLAN_WARS;
            log.info("[SS] EQUIP_GEAR complete - restock finished, teleporting back to Clan Wars");
            return;
        }
        this.phase = Phase.DONE;
        log.info("[SS] EQUIP_GEAR complete, self-sufficient startup DONE");
    }

    private boolean equipTrainingKitStep() {
        if (isRanged()) {
            int bow = wantBowId();
            if (hasAcceptableRangedWeaponEquipped() && !Rs2Equipment.isWearing(bow) && Rs2Inventory.hasItem(bow)
                    && canEquipLevelForName(gearNameForId(bow))) {
                Rs2Inventory.interact(bow, "Wield");
                Global.sleep(400, 700);
                return true;
            }
            for (String name : kit()) {
                int id = gearIdForName(name);
                if (isBowName(name) || isHeadSlotItem(id, name) || Rs2Equipment.isWearing(name) || !Rs2Inventory.hasItem(name))
                    continue;
                if (!canEquipLevelForName(name)) continue;
                if (name.equals("Studded body") && (equipAdamantChainbody() || equipRuneChainbody() || !canEquipLevelForName("Studded body"))) continue;
                if (name.equals("Studded chaps") && (equipGreenDhideChaps() || !canEquipLevelForName("Studded chaps"))) continue;
                if (name.equals("Leather body") && (equipAdamantChainbody() || equipRuneChainbody()
                        || (canEquipLevelForName("Studded body") && hasGearAnywhere("Studded body", 1133)))) continue;
                if (name.equals("Leather chaps") && (equipGreenDhideChaps()
                        || (canEquipLevelForName("Studded chaps") && hasGearAnywhere("Studded chaps", 1097)))) continue;
                if (name.equals("Leather vambraces") && equipGreenDhideVambraces()) continue;
                Rs2Inventory.wear(name);
                Global.sleep(400, 700);
                return true;
            }
            if (equipRuneChainbody() && !Rs2Equipment.isWearing(RUNE_CHAINBODY_ID)
                    && Rs2Inventory.hasItem(RUNE_CHAINBODY_ID)) {
                Rs2Inventory.wear(RUNE_CHAINBODY_ID);
                Global.sleep(400, 700);
                return true;
            }
            if (equipAdamantChainbody() && !Rs2Equipment.isWearing(ADAMANT_CHAINBODY_ID)
                    && Rs2Inventory.hasItem(ADAMANT_CHAINBODY_ID)) {
                Rs2Inventory.wear(ADAMANT_CHAINBODY_ID);
                Global.sleep(400, 700);
                return true;
            }
            if (equipGreenDhideChaps() && !Rs2Equipment.isWearing(GREEN_DHIDE_CHAPS_ID)
                    && Rs2Inventory.hasItem(GREEN_DHIDE_CHAPS_ID)) {
                Rs2Inventory.wear(GREEN_DHIDE_CHAPS_ID);
                Global.sleep(400, 700);
                return true;
            }
            if (equipGreenDhideVambraces() && !Rs2Equipment.isWearing(GREEN_DHIDE_VAMBRACES_ID)
                    && Rs2Inventory.hasItem(GREEN_DHIDE_VAMBRACES_ID)) {
                Rs2Inventory.wear(GREEN_DHIDE_VAMBRACES_ID);
                Global.sleep(400, 700);
                return true;
            }
            if (shouldUseBluePartyhat() && !Rs2Equipment.isWearing(BLUE_PARTYHAT_ID) && Rs2Inventory.hasItem(BLUE_PARTYHAT_ID)) {
                Rs2Inventory.wear(BLUE_PARTYHAT_ID);
                Global.sleep(400, 700);
                return true;
            }
            if (!shouldUseBluePartyhat()) {
                int headId = wantsCoif() ? COIF_ID : LEATHER_COWL_ID;
                String headName = wantsCoif() ? COIF_NAME : LEATHER_COWL_NAME;
                if (canEquipLevelForName(headName) && !Rs2Equipment.isWearing(headId) && Rs2Inventory.hasItem(headId)) {
                    Rs2Inventory.wear(headId);
                    Global.sleep(400, 700);
                    return true;
                }
            }
            return equipAmmoIfNeeded();
        }
        if (!Rs2Equipment.isWearing("Staff of air") && Rs2Inventory.hasItem("Staff of air")) {
            Rs2Inventory.interact("Staff of air", "Wield");
            Global.sleep(400, 700);
            return true;
        }
        for (String name : kit()) {
            int id = gearIdForName(name);
            if (isHeadSlotItem(id, name) || Rs2Equipment.isWearing(name) || !Rs2Inventory.hasItem(name))
                continue;
            if (!canEquipLevelForName(name)) continue;
            Rs2Inventory.wear(name);
            Global.sleep(400, 700);
            return true;
        }
        if (shouldUseBluePartyhat() && !Rs2Equipment.isWearing(BLUE_PARTYHAT_ID) && Rs2Inventory.hasItem(BLUE_PARTYHAT_ID)) {
            Rs2Inventory.wear(BLUE_PARTYHAT_ID);
            Global.sleep(400, 700);
            return true;
        }
        if (!shouldUseBluePartyhat() && !Rs2Equipment.isWearing(MAGE_HEAD_ID) && Rs2Inventory.hasItem(MAGE_HEAD_ID)) {
            Rs2Inventory.wear(MAGE_HEAD_ID);
            Global.sleep(400, 700);
            return true;
        }
        return false;
    }

    private boolean clanWarsLoadoutReady() {
        // After training is complete, missing combat supplies should not block teleporting to Clan Wars.
        // The FFA/restock flow handles post-training ammo separately.
        return allGearEquipped() && (!trainNeeded() || hasTrainingSupplies());
    }

    private boolean prepareClanWarsLoadout() {
        if (clanWarsLoadoutReady()) {
            this.clanWarsLoadoutWithdrawn = false;
            this.clanWarsLoadoutTries = 0;
            return true;
        }
        if (this.clanWarsLoadoutTries >= CLAN_WARS_LOADOUT_MAX_TRIES) {
            log.warn("[SS] CLAN_WARS_LOADOUT: gear/supplies still incomplete after {} attempts (missing gear: {}, supplies {}) - continuing to Clan Wars",
                    this.clanWarsLoadoutTries, missingGearNames(), hasTrainingSupplies() ? "ok" : "missing");
            this.clanWarsLoadoutWithdrawn = false;
            this.clanWarsLoadoutTries = 0;
            return true;
        }
        this.clanWarsLoadoutTries++;

        if (this.clanWarsLoadoutWithdrawn) {
            if (equipTrainingKitStep())
                return false;
            if (clanWarsLoadoutReady()) {
                this.clanWarsLoadoutWithdrawn = false;
                this.clanWarsLoadoutTries = 0;
                log.info("[SS] CLAN_WARS_LOADOUT: gear equipped and supplies carried - ready to teleport");
                return true;
            }
            log.info("[SS] CLAN_WARS_LOADOUT: withdrawn kit is not enough - returning to the bank");
            this.clanWarsLoadoutWithdrawn = false;
            return false;
        }

        if (!Rs2Bank.isOpen()) {
            log.info("[SS] CLAN_WARS_LOADOUT: withdrawing missing gear/supplies from the bank");
            Rs2Bank.walkToBankAndUseBank();
            Global.sleepUntil(Rs2Bank::isOpen, 8000);
            return false;
        }

        withdrawTrainingKit();
        Rs2Bank.closeBank();
        Global.sleepUntil(() -> !Rs2Bank.isOpen(), 3000);
        this.clanWarsLoadoutWithdrawn = true;
        return false;
    }

    private int finalizeTries = 0;

    private void doFinalize() {
        if (Rs2Dialogue.isInDialogue()) {
            Rs2Dialogue.clickContinue();
            Global.sleep(300, 500);
            return;
        }
        if (Rs2GrandExchange.isOpen()) {
            Rs2GrandExchange.closeExchange();
            Global.sleepUntil(() -> !Rs2GrandExchange.isOpen(), 2000);
            return;
        }
        if (Rs2Bank.isOpen()) {
            Rs2Bank.closeBank();
            Global.sleepUntil(() -> !Rs2Bank.isOpen(), 2000);
            return;
        }
        if (!isRanged() && !Rs2Equipment.isWearing("Staff of air") && Rs2Inventory.hasItem("Staff of air")) {
            Rs2Inventory.interact("Staff of air", "Wield");
            Global.sleep(500, 800);
            return;
        }
        if (isRanged()) {
            int bow = wantBowId();
            if (hasAcceptableRangedWeaponEquipped() && !Rs2Equipment.isWearing(bow) && Rs2Inventory.hasItem(bow)
                    && canEquipLevelForName(gearNameForId(bow))) {
                Rs2Inventory.interact(bow, "Wield");
                Global.sleep(500, 800);
                return;
            }
            if (equipAmmoIfNeeded())
                return;
        }
        Rs2Tab.switchTo(InterfaceTab.INVENTORY);
        int drop = nextDropId();
        if (drop == -1 || this.finalizeTries++ > 80) {
            this.finalizeTries = 0;
            this.phase = Phase.DONE;
            log.info("[SS] FINALIZE complete ({}) - inventory keeps the gear and supplies", this.trainingStyle);
            return;
        }
        log.info("[SS] FINALIZE: dropping item {}", drop);
        Rs2Inventory.drop(drop);
        Global.sleep(250, 450);
    }

    private int nextDropId() {
        try {
            ItemContainer c = Microbot.getClientThread().runOnClientThreadOptional(() -> Microbot.getClient().getItemContainer(93)).orElse(null);
            if (c == null)
                return -1;
            for (Item it : c.getItems()) {
                if (it == null || it.getId() <= 0 || it.getQuantity() <= 0)
                    continue;
                if (isKeptItem(it.getId()))
                    continue;
                return it.getId();
            }
        } catch (Throwable t) {
            log.warn("[SS] FINALIZE: inventory read failed: {}", t.toString());
        }
        return -1;
    }

    private boolean isKeptItem(int id) {
        for (int keep : KEEP_ITEM_IDS) {
            if (keep == id)
                return true;
        }
        if (isRanged()) {
            for (int keep : RANGED_KEEP_ITEM_IDS) {
                if (keep == id)
                    return true;
            }
        }
        return false;
    }

    private int tpTries = 0;

    private long lastTp = 0L;

    private long noRunesSince = 0L;

    private long telegrabRetryAt = 0L;

    private long noAmmoSince = 0L;

    private long lastGateAt = 0L;

    private long lastCowStyleAt = 0L;

    private boolean hpBreak = false;

    private long hpBreakSince = 0L;

    private boolean nearLumbridge(WorldPoint p) {
        return (p != null && p.getPlane() <= 2 && p.getY() < 4000 && p.distanceTo2D(LUMBRIDGE) <= 45);
    }

    private boolean nearWizardTower(WorldPoint p) {
        return (p != null && p.getY() < 4000 && p.distanceTo2D(WIZARD_TOWER_BOTTOM) <= 40);
    }

    private boolean onWizardTowerTop(WorldPoint p) {
        return (p != null && p.getPlane() == 2 && p.getX() >= WIZARD_TOWER_MIN_X && p.getX() <= WIZARD_TOWER_MAX_X
                && p.getY() >= WIZARD_TOWER_MIN_Y && p.getY() <= WIZARD_TOWER_MAX_Y);
    }

    public boolean trainNeeded() {
        if (totalLevel() <= TOTAL_LEVEL_TARGET)
            return true;
        if (isRanged())
            return rangedLvl() < RANGED_TARGET || defenceLvl() < defenceTarget();
        return magicLvl() < MAGIC_TARGET || defenceLvl() < defenceTarget();
    }

    public boolean hasMinimumFfaCombatLevels() {
        boolean mageReady = magicLvl() >= MAGIC_TARGET && defenceLvl() >= MAGE_DEFENCE_TARGET;
        boolean rangedReady = rangedLvl() >= RANGED_TARGET && defenceLvl() >= RANGED_DEFENCE_TARGET;
        return mageReady || rangedReady;
    }

    public boolean isClanWarsFfaLevelReady(boolean atClanWars) {
        return atClanWars
                && totalLevel() > TOTAL_LEVEL_TARGET
                && hasMinimumFfaCombatLevels();
    }

    private int totalLevel() {
        return Microbot.getClientThread()
                .runOnClientThreadOptional(() -> Microbot.getClient().getTotalLevel())
                .orElse(0);
    }

    private Phase trainEntryPhase() {
        WorldPoint p = Rs2Player.getWorldLocation();
        if (isRanged())
            return inCowField(p) || nearCowPen(p) ? Phase.TRAIN_WALK : Phase.TRAIN_TELEPORT;
        return nearWizardTower(p) ? Phase.TRAIN_WALK : Phase.TRAIN_TELEPORT;
    }

    private boolean inCowField(WorldPoint p) {
        return p != null && p.getPlane() == 0 && p.getX() >= 3190 && p.getX() <= 3216
                && p.getY() >= 3283 && p.getY() <= 3302;
    }

    private boolean nearCowPen(WorldPoint p) {
        return p != null && p.getPlane() <= 2 && p.getY() < 4000 && p.distanceTo2D(COW_CENTER) <= 30;
    }

    private void doTrainTeleport() {
        if (isRanged()) {
            doRangedTrainTeleport();
            return;
        }
        WorldPoint p = Rs2Player.getWorldLocation();
        if (nearLumbridge(p)) {
            this.phase = Phase.TRAIN_WALK;
            return;
        }
        long now = System.currentTimeMillis();
        if (now - this.lastTp < 14000L) {
            Global.sleep(300, 500);
            return;
        }
        if (this.tpTries >= 3) {
            log.warn("[SS] TRAIN: home teleport did not work {} times - walking to the Wizard Tower", this.tpTries);
            Rs2Walker.walkTo(WIZARD_TOWER_TOP, 3);
            this.phase = Phase.TRAIN_WALK;
            return;
        }
        this.lastTp = now;
        this.tpTries++;
        log.info("[SS] TRAIN: Lumbridge Home Teleport (try {})", this.tpTries);
        Rs2Tab.switchTo(InterfaceTab.MAGIC);
        Global.sleepUntil(() -> (Rs2Tab.getCurrentTab() == InterfaceTab.MAGIC), 2000);
        Global.sleep(250, 400);
        Widget w = Rs2Widget.getWidget(218, 6);
        if (w == null) {
            log.warn("[SS] TRAIN: home teleport widget (218.6) not found");
            return;
        }
        Rs2Widget.clickWidget(w);
        boolean arrived = Global.sleepUntil(() -> {
            WorldPoint t = Rs2Player.getWorldLocation();
            return nearLumbridge(t);
        }, 35000);
        if (arrived) {
            Rs2Tab.switchTo(InterfaceTab.INVENTORY);
            this.phase = Phase.TRAIN_WALK;
        }
    }

    private void doTrainWalk() {
        if (isRanged()) {
            doCowWalk();
            return;
        }
        WorldPoint p = Rs2Player.getWorldLocation();
        if (p == null)
            return;
        if (onWizardTowerTop(p)) {
            this.phase = Phase.TRAIN;
            log.info("[SS] TRAIN: at the Wizard Tower top floor");
            return;
        }
        Rs2Walker.walkTo(WIZARD_TOWER_TOP, 2);
    }

    private long lastAutoCastAt = 0L;

    private Rs2CombatSpells autoCastRejectSpell = null;

    private int autoCastRejectLevel = -1;

    private void ensureAutoCast() {
        final boolean defensive = defenceLvl() < defenceTarget();
        Rs2CombatSpells want = desiredAutoCastSpell();
        if (want == null)
            return;
        final int wantedDefensive = defensive ? DEFENSIVE_CASTING_ON : 0;
        if (Rs2Magic.getCurrentAutoCastSpell() == want
                && Microbot.getVarbitValue(VarbitID.AUTOCAST_DEFMODE) == wantedDefensive)
            return;
        long now = System.currentTimeMillis();
        if (now - this.lastAutoCastAt < 3500L)
            return;
        this.lastAutoCastAt = now;
        if (Rs2Combat.setAutoCastSpell(want, defensive)) {
            if (want == this.autoCastRejectSpell)
                this.autoCastRejectSpell = null;
            log.info("[SS] TRAIN: {} autocast set to {}", defensive ? "defensive" : "standard", want);
        } else if (want != Rs2CombatSpells.WIND_STRIKE) {
            this.autoCastRejectSpell = want;
            this.autoCastRejectLevel = magicLvl();
            log.warn("[SS] TRAIN: could not set defensive autocast to {} at Magic {} - trying the next spell", want, magicLvl());
        } else {
            log.warn("[SS] TRAIN: failed to set autocast to {}", want);
        }
    }

    private Rs2CombatSpells desiredAutoCastSpell() {
        if (canAutoCast(Rs2CombatSpells.WATER_BOLT, WATER_BOLT_MAGIC_LEVEL))
            return Rs2CombatSpells.WATER_BOLT;
        if (canAutoCast(Rs2CombatSpells.WATER_STRIKE, WATER_STRIKE_MAGIC_LEVEL))
            return Rs2CombatSpells.WATER_STRIKE;
        if (canAutoCast(Rs2CombatSpells.WIND_STRIKE, 1))
            return Rs2CombatSpells.WIND_STRIKE;
        return null;
    }

    private boolean canAutoCast(Rs2CombatSpells spell, int level) {
        if (spell == this.autoCastRejectSpell && magicLvl() <= this.autoCastRejectLevel)
            return false;
        return magicLvl() >= level && Rs2Magic.canCast(spell);
    }

    private boolean handleLowHealthBreak() {
        int hp = Rs2Player.getBoostedSkillLevel(Skill.HITPOINTS);
        double healthPercent = Rs2Player.getHealthPercentage();
        if (!this.hpBreak) {
            if (hp >= HP_BREAK_ENTER)
                return false;
            this.hpBreak = true;
            this.hpBreakSince = System.currentTimeMillis();
            log.warn("[SS] TRAIN: hitpoints down to {} - taking an AFK break until above {}%", hp, (int) HP_BREAK_RESUME_PERCENT);
        }
        if (healthPercent > HP_BREAK_RESUME_PERCENT) {
            long waitedSeconds = (System.currentTimeMillis() - this.hpBreakSince) / 1000L;
            this.hpBreak = false;
            this.hpBreakSince = 0L;
            Microbot.status = "Training";
            log.info("[SS] TRAIN: hitpoints back to {}% after {}s - resuming training", (int) healthPercent, waitedSeconds);
            return false;
        }
        WorldPoint p = Rs2Player.getWorldLocation();
        if (inCowField(p)) {
            Rs2Walker.walkTo(COW_OUTSIDE, 2);
        }
        Microbot.status = "HP break (" + (int) healthPercent + "%) - waiting to heal";
        Global.sleep(600, 900);
        return true;
    }

    private void doTrain() {
        if (Rs2Dialogue.isInDialogue()) {
            Rs2Dialogue.clickContinue();
            Global.sleep(300, 500);
            return;
        }
        if (handleLowHealthBreak())
            return;
        if (isRanged()) {
            doRangedTrain();
            return;
        }
        if (!trainNeeded()) {
            log.info("[SS] TRAIN complete (Magic {}, Defence {}, Total {}) - starting the rune grind", magicLvl(), defenceLvl(), totalLevel());
            beginEndgameRunes();
            return;
        }
        WorldPoint p = Rs2Player.getWorldLocation();
        if (!onWizardTowerTop(p)) {
            this.phase = Phase.TRAIN_WALK;
            return;
        }
        if (!Rs2Equipment.isWearing("Staff of air") && Rs2Inventory.hasItem("Staff of air")) {
            log.info("[SS] TRAIN: wielding the Staff of air");
            Rs2Inventory.interact("Staff of air", "Wield");
            Global.sleep(700, 1000);
            return;
        }
        if (!hasCombatRunes()) {
            if (this.noRunesSince == 0L)
                this.noRunesSince = System.currentTimeMillis();
            if (System.currentTimeMillis() - this.noRunesSince > 25000L) {
                log.warn("[SS] TRAIN: out of combat runes - farming talismans to restock, then resuming training");
                beginRestock(true);
                return;
            }
            Global.sleep(300, 500);
            return;
        }
        this.noRunesSince = 0L;
        ensureAutoCast();
        Actor tgt = Rs2Player.getInteracting();
        boolean fighting = (tgt instanceof NPC && !tgt.isDead());
        if (fighting) {
            Global.sleep(100, 170);
            return;
        }
        if (telegrabDemonLoot())
            return;
        Rs2NpcModel demon = Microbot.getRs2NpcCache().query()
                .withName(LESSER_DEMON_NAME)
                .where(npc -> !npc.isDead())
                .nearest(10);
        if (demon == null || !demon.click("Attack")) {
            Global.sleep(250, 450);
            return;
        }
        Global.sleepUntil(() -> (Rs2Player.getInteracting() != null), 1500);
    }

    private boolean telegrabDemonLoot() {
        if (magicLvl() < TELEKINETIC_GRAB_MAGIC_LEVEL || Rs2Inventory.isFull()
                || System.currentTimeMillis() < this.telegrabRetryAt)
            return false;
        Rs2TileItemModel loot = findDemonLoot();
        if (loot == null)
            return false;
        if (!Rs2Magic.canCast(Rs2Spells.TELEKINETIC_GRAB))
            return false;
        int itemId = loot.getId();
        String itemName = loot.getName();
        int before = Rs2Inventory.itemQuantity(itemId);
        if (!Rs2Magic.cast(Rs2Spells.TELEKINETIC_GRAB)) {
            log.warn("[SS] TRAIN: could not select Telekinetic Grab for {}", itemName);
            this.telegrabRetryAt = System.currentTimeMillis() + TELEGRAB_FAIL_BACKOFF_MS;
            return false;
        }
        if (!Global.sleepUntil(() -> Microbot.getClientThread()
                .runOnClientThreadOptional(() -> Microbot.getClient().isWidgetSelected()).orElse(false), 1500)) {
            log.warn("[SS] TRAIN: Telekinetic Grab was not selected");
            this.telegrabRetryAt = System.currentTimeMillis() + TELEGRAB_FAIL_BACKOFF_MS;
            return false;
        }
        if (!loot.clickWithSelectedWidget("Cast")) {
            log.warn("[SS] TRAIN: could not cast Telekinetic Grab on {}", itemName);
            this.telegrabRetryAt = System.currentTimeMillis() + TELEGRAB_FAIL_BACKOFF_MS;
            return false;
        }
        boolean grabbed = Global.sleepUntil(() -> Rs2Inventory.itemQuantity(itemId) > before, 2000);
        if (grabbed) {
            log.info("[SS] TRAIN: telegrabbed {}", itemName);
            this.telegrabRetryAt = 0L;
            return true;
        }
        log.warn("[SS] TRAIN: Telekinetic Grab on {} did not yield loot", itemName);
        this.telegrabRetryAt = System.currentTimeMillis() + TELEGRAB_FAIL_BACKOFF_MS;
        return false;
    }

    private Rs2TileItemModel findDemonLoot() {
        Rs2TileItemModel helm = Microbot.getRs2TileItemCache().query()
                .withId(RUNE_MED_HELM_ID)
                .where(item -> item.isDespawned() && item.isLootAble())
                .nearest(TELEGRAB_LOOT_DISTANCE);
        if (helm != null)
            return helm;
        return Microbot.getRs2TileItemCache().query()
                .withId(DEATH_RUNE_ID)
                .where(item -> item.getQuantity() >= DEATH_RUNE_TELEGRAB_MIN_QTY
                        && item.isDespawned() && item.isLootAble())
                .nearest(TELEGRAB_LOOT_DISTANCE);
    }

    private void doRangedTrainTeleport() {
        WorldPoint p = Rs2Player.getWorldLocation();
        if (inCowField(p) || nearCowPen(p)) {
            this.phase = Phase.TRAIN_WALK;
            return;
        }
        long now = System.currentTimeMillis();
        if (now - this.lastTp < 14000L) {
            Global.sleep(300, 500);
            return;
        }
        if (this.tpTries >= 3) {
            log.warn("[SS] TRAIN: home teleport did not work {} times - walking to the cow pen", this.tpTries);
            Rs2Walker.walkTo(COW_OUTSIDE, 3);
            this.phase = Phase.TRAIN_WALK;
            return;
        }
        this.lastTp = now;
        this.tpTries++;
        log.info("[SS] TRAIN: Lumbridge Home Teleport (try {})", this.tpTries);
        Rs2Tab.switchTo(InterfaceTab.MAGIC);
        Global.sleepUntil(() -> Rs2Tab.getCurrentTab() == InterfaceTab.MAGIC, 2000);
        Global.sleep(250, 400);
        Widget w = Rs2Widget.getWidget(218, 6);
        if (w == null) {
            log.warn("[SS] TRAIN: home teleport widget (218.6) not found");
            return;
        }
        Rs2Widget.clickWidget(w);
        boolean arrived = Global.sleepUntil(() -> {
            WorldPoint t = Rs2Player.getWorldLocation();
            return nearCowPen(t) || nearLumbridge(t);
        }, 35000);
        if (arrived) {
            Rs2Tab.switchTo(InterfaceTab.INVENTORY);
            this.phase = Phase.TRAIN_WALK;
        }
    }

    private void doCowWalk() {
        WorldPoint p = Rs2Player.getWorldLocation();
        if (p == null)
            return;
        if (inCowField(p)) {
            if (p.distanceTo(COW_CENTER) <= 9) {
                this.phase = Phase.TRAIN;
                log.info("[SS] TRAIN: at the Lumbridge cow pen");
                return;
            }
            Rs2Walker.walkTo(COW_CENTER, 2);
            return;
        }
        if (p.distanceTo(COW_GATE) <= 4) {
            if (p.distanceTo(COW_GATE) > 2) {
                Rs2Walker.walkTo(COW_OUTSIDE, 1);
                return;
            }
            long now = System.currentTimeMillis();
            if (now - this.lastGateAt > 3500L) {
                this.lastGateAt = now;
                if (Microbot.getRs2TileObjectCache().query().withName("Gate").interact("Open", 4)) {
                    Global.sleep(1300, 1800);
                    return;
                }
            }
            Rs2Walker.walkTo(COW_CENTER, 2);
            return;
        }
        Rs2Walker.walkTo(COW_OUTSIDE, 2);
    }

    private void doRangedTrain() {
        if (!trainNeeded()) {
            beginRangedEndgame();
            return;
        }
        WorldPoint p = Rs2Player.getWorldLocation();
        if (!inCowField(p)) {
            this.phase = Phase.TRAIN_WALK;
            return;
        }
        int bow = wantBowId();
        if (hasAcceptableRangedWeaponEquipped() && !Rs2Equipment.isWearing(bow) && Rs2Inventory.hasItem(bow)
                && canEquipLevelForName(gearNameForId(bow))) {
            log.info("[SS] TRAIN: Ranged {} - wielding bow {}", rangedLvl(), bow);
            Rs2Inventory.interact(bow, "Wield");
            Global.sleep(700, 1000);
            return;
        }
        if (equipAmmoIfNeeded())
            return;
        ensureRangedStyle();
        Actor tgt = Rs2Player.getInteracting();
        if (tgt instanceof NPC && !tgt.isDead()) {
            Global.sleep(100, 170);
            return;
        }
        lootOwnArrow();
        if (!hasAmmo()) {
            if (this.noAmmoSince == 0L)
                this.noAmmoSince = System.currentTimeMillis();
            if (System.currentTimeMillis() - this.noAmmoSince > 25000L) {
                log.warn("[SS] TRAIN: out of arrows at the cow pen - farming talismans to restock, then resuming training");
                beginRestock(true);
            } else {
                Global.sleep(300, 500);
            }
            return;
        }
        this.noAmmoSince = 0L;
        Rs2NpcModel cow = Microbot.getRs2NpcCache().query()
                .withName(COW_NAME)
                .where(npc -> !npc.isDead())
                .nearest(10);
        if (cow == null || !cow.click("Attack")) {
            Global.sleep(250, 450);
            return;
        }
        Global.sleepUntil(() -> Rs2Player.getInteracting() != null, 1500);
    }

    private void lootOwnArrow() {
        int itemId = (usesMithrilArrowsOnly() || (hasWillowOrBetterBowEquipped() && mithrilArrows() > 0))
                ? MITHRIL_ARROW_ID : IRON_ARROW_ID;
        Rs2TileItemModel arrow = Microbot.getRs2TileItemCache().query()
                .withId(itemId)
                .where(Rs2TileItemModel::isOwned)
                .nearest(6);
        if (arrow == null)
            return;
        int before = qtyOf(itemId, itemId == MITHRIL_ARROW_ID ? MITHRIL_ARROW_NAME : IRON_ARROW_NAME);
        if (arrow.click("Take"))
            Global.sleepUntil(() -> qtyOf(itemId, itemId == MITHRIL_ARROW_ID ? MITHRIL_ARROW_NAME : IRON_ARROW_NAME) > before, 1500);
    }

    private void ensureRangedStyle() {
        int want = defenceLvl() < 20 ? LONGRANGE_STYLE_VALUE : RAPID_STYLE_VALUE;
        if (Microbot.getVarbitPlayerValue(VarPlayerID.COM_MODE) == want)
            return;
        long now = System.currentTimeMillis();
        if (now - this.lastCowStyleAt < 2500L)
            return;
        this.lastCowStyleAt = now;
        int child = want == RAPID_STYLE_VALUE ? RAPID_STYLE_CHILD : LONGRANGE_STYLE_CHILD;
        String style = want == RAPID_STYLE_VALUE ? "Rapid" : "Longrange";
        log.info("[SS] TRAIN: Defence {} - attack style -> {}", defenceLvl(), style);
        try {
            Rectangle bounds = Microbot.getClientThread().runOnClientThreadOptional(() -> {
                Widget widget = Microbot.getClient().getWidget(InterfaceID.COMBAT_INTERFACE, child);
                return widget == null ? null : widget.getBounds();
            }).orElse(null);
            NewMenuEntry entry = new NewMenuEntry(style, -1, (593 << 16) | child, MenuAction.CC_OP.getId(), 1, -1, "");
            Microbot.doInvoke(entry, bounds != null ? bounds : new Rectangle(1, 1));
            if (Global.sleepUntil(() -> Microbot.getVarbitPlayerValue(VarPlayerID.COM_MODE) == want, 800))
                return;
            Rs2Tab.switchTo(InterfaceTab.COMBAT);
            Global.sleep(300, 500);
            Widget widget = Rs2Widget.getWidget(593, child);
            if (widget != null)
                Rs2Widget.clickWidget(widget);
            Global.sleepUntil(() -> Microbot.getVarbitPlayerValue(VarPlayerID.COM_MODE) == want, 1000);
            Rs2Tab.switchTo(InterfaceTab.INVENTORY);
        } catch (Throwable t) {
            log.warn("[SS] TRAIN: attack style switch failed: {}", t.toString());
        }
    }

    private void doHomeTeleport() {
        if (nearLumbridge(Rs2Player.getWorldLocation())) {
            handleLumbridgeRestockArrival();
            return;
        }
        long now = System.currentTimeMillis();
        if (now - this.lastTp < 14000L) {
            Global.sleep(300, 500);
            return;
        }
        if (this.tpTries >= HOME_TELEPORT_MAX_TRIES) {
            log.warn("[SS] HOME_TELEPORT: {} failed {} times - aborting the restock", HOME_TELEPORT_SPELL, this.tpTries);
            this.phase = Phase.DONE;
            return;
        }
        this.lastTp = now;
        this.tpTries++;
        log.info("[SS] HOME_TELEPORT: casting {} (try {})", HOME_TELEPORT_SPELL, this.tpTries);
        if (!Rs2Magic.quickCast(HOME_TELEPORT_SPELL)) {
            log.warn("[SS] HOME_TELEPORT: could not cast {} (try {})", HOME_TELEPORT_SPELL, this.tpTries);
            Global.sleep(800, 1200);
            return;
        }
        boolean arrived = Global.sleepUntil(() -> nearLumbridge(Rs2Player.getWorldLocation()), 35000);
        if (arrived) {
            Rs2Tab.switchTo(InterfaceTab.INVENTORY);
            handleLumbridgeRestockArrival();
        } else {
            log.warn("[SS] HOME_TELEPORT: did not arrive in Lumbridge (try {})", this.tpTries);
        }
    }

    private void handleLumbridgeRestockArrival() {
        if (this.restock && this.returnToClanWarsAfterRestock && !this.resumeTrainingAfterRestock) {
            prepareRestockFromLumbridgeBank();
            return;
        }
        startRestockPhases(true);
    }

    /**
     * Restock flow requested by FFA bot: after arriving at Lumbridge castle, check bank first,
     * withdraw all air talismans as noted, then farm duke until inventory talisman gp value is
     * enough to sell at GE and buy required arrows/mind runes for the restock.
     */
    private void prepareRestockFromLumbridgeBank() {
        log.info("[SS] Restock arrival at Lumbridge - checking bank for air talismans before farming");
        if (!Rs2Bank.isOpen()) {
            Rs2Bank.walkToBankAndUseBank();
            if (!Global.sleepUntil(Rs2Bank::isOpen, 8000)) {
                log.warn("[SS] Restock bank prep: bank did not open, retrying next tick");
                return;
            }
        }
        dismissBankTutorialIfPresent();
        Rs2Bank.setWithdrawAsNote();
        Global.sleep(200, 350);

        int bankUnnoted = Rs2Bank.count(AIR_TALISMAN_ID);
        int bankNoted = Rs2Bank.count(AIR_TALISMAN_NOTED);
        if (bankUnnoted > 0 && !Rs2Inventory.isFull()) {
            log.info("[SS] Restock bank prep: withdrawing {} unnoted air talismans as noted", bankUnnoted);
            Rs2Bank.withdrawAll(AIR_TALISMAN_ID);
            Global.sleepUntil(() -> !Rs2Bank.isOpen() || Rs2Bank.count(AIR_TALISMAN_ID) == 0
                    || Rs2Inventory.hasItem(AIR_TALISMAN_NOTED), 3000);
        }
        if (bankNoted > 0 && !Rs2Inventory.isFull()) {
            log.info("[SS] Restock bank prep: withdrawing {} noted air talismans", bankNoted);
            Rs2Bank.withdrawAll(AIR_TALISMAN_NOTED);
            Global.sleepUntil(() -> !Rs2Bank.isOpen() || Rs2Bank.count(AIR_TALISMAN_NOTED) == 0
                    || Rs2Inventory.hasItem(AIR_TALISMAN_NOTED), 3000);
        }

        // Also grab coins if present so GE can place buys without an extra trip.
        int bankCoins = Rs2Bank.count("Coins");
        if (bankCoins > 0 && (Rs2Inventory.hasItem("Coins") || !Rs2Inventory.isFull())) {
            Rs2Bank.withdrawAll("Coins");
            Global.sleep(300, 500);
        }

        Rs2Bank.closeBank();
        Global.sleepUntil(() -> !Rs2Bank.isOpen(), 3000);

        this.restock = true;
        this.farm = false;
        this.endgame = true;
        this.returnToClanWarsAfterRestock = true;
        this.resumeTrainingAfterRestock = false;
        this.restockFresh = false;
        this.bankChecked = true;
        this.batchesThisRun = RESTOCK_BATCHES;
        this.talismanBatch = 1;
        this.gearIndex = 0;
        this.groundDropCount = 0;
        this.dropsSinceLastRefresh = 0;
        this.pickupRetryCount = 0;
        this.lastGroundRefreshAt = 0L;
        this.talismanSellPrice = TALISMAN_SELL_PRICE;
        this.talismanSellOfferAt = 0L;
        this.talismanSoldQty = 0;
        resetMarketState();

        int invTalismanGp = inventoryTalismanGpValue();
        int required = requiredRestockSupplyCost();
        log.info("[SS] Restock bank prep complete: invTalismanGp={} coins={} requiredSupplyCost={}", invTalismanGp, coins(), required);

        if (invTalismanGp + coins() >= required) {
            this.phase = Phase.WALK_TO_GE;
            log.info("[SS] Enough talisman/coin value in inventory for restock - heading to GE");
        } else {
            this.phase = Phase.GO_TO_DUKE;
            log.info("[SS] Not enough talisman value for restock ({} < {}) - farming Duke Horacio", invTalismanGp + coins(), required);
        }
    }

    private int inventoryTalismanGpValue() {
        int total = Rs2Inventory.itemQuantity(AIR_TALISMAN_NOTED) + Rs2Inventory.itemQuantity(AIR_TALISMAN_ID);
        return total * TALISMAN_SELL_PRICE;
    }

    private int requiredRestockSupplyCost() {
        if (isRanged()) {
            int have = mithrilArrows() + (Rs2Bank.isOpen() ? Rs2Bank.count(MITHRIL_ARROW_ID) : 0);
            int need = Math.max(0, CLAN_WARS_MITHRIL_ARROW_BUY_LIMIT - have);
            return need * MITHRIL_ARROW_BUY_PRICE + 500;
        }
        int have = mindRunes() + (Rs2Bank.isOpen() ? Rs2Bank.count(MIND_RUNE_ID) : 0);
        int need = Math.max(0, ENDGAME_MIND_RUNE_TARGET - have);
        int waterNeed = isMageClanWarsEndgame() ? 0 : Math.max(0, WATER_RUNE_TARGET - waterRunes() - (Rs2Bank.isOpen() ? Rs2Bank.count(WATER_RUNE_ID) : 0));
        return need * MIND_RUNE_BUY_PRICE
                + waterNeed * WATER_RUNE_BUY_PRICE
                + 500;
    }

    private void doTeleportClanWars() {
        if (!prepareClanWarsLoadout()) {
            Microbot.status = "Preparing Clan Wars loadout";
            return;
        }
        WorldPoint p = Rs2Player.getWorldLocation();
        if (nearClanWars(p)) {
            this.phase = Phase.WALK_TO_LOBBY;
            log.info("[SS] TELEPORT_CLAN_WARS: already at Clan Wars/Ferox Enclave");
            return;
        }
        if (this.clanWarsTeleportTries >= 3) {
            log.warn("[SS] TELEPORT_CLAN_WARS: minigame teleport did not land after {} tries - handing back to the FFA loop",
                    this.clanWarsTeleportTries);
            this.phase = Phase.DONE;
            return;
        }
        this.clanWarsTeleportTries++;
        log.info("[SS] TELEPORT_CLAN_WARS: using the Clan Wars minigame teleport (try {})", this.clanWarsTeleportTries);
        if (minigameTeleportToClanWars()) {
            this.phase = Phase.WALK_TO_LOBBY;
        } else {
            log.warn("[SS] TELEPORT_CLAN_WARS: teleport attempt {} failed", this.clanWarsTeleportTries);
            Global.sleep(600, 1000);
        }
    }

    private void doWalkToLobby() {
        if (nearLobby(Rs2Player.getWorldLocation())) {
            this.phase = Phase.DONE;
            log.info("[SS] WALK_TO_LOBBY complete - handing over to the FFA loop");
            return;
        }
        if (this.lobbyWalkTries >= 6) {
            log.warn("[SS] WALK_TO_LOBBY: could not reach the lobby after {} walks - handing over anyway", this.lobbyWalkTries);
            this.phase = Phase.DONE;
            return;
        }
        this.lobbyWalkTries++;
        Rs2Walker.walkTo(LOBBY_TILE, 2);
    }

    private boolean nearClanWars(WorldPoint p) {
        return (p != null && p.getY() < 4000 && p.distanceTo2D(CLAN_WARS_TILE) <= CLAN_WARS_ARRIVAL_DISTANCE);
    }

    public boolean isAtClanWarsArea() {
        WorldPoint p = Rs2Player.getWorldLocation();
        return nearClanWars(p) || nearLobby(p);
    }

    public boolean teleportToClanWars() {
        if (nearClanWars(Rs2Player.getWorldLocation())) {
            return true;
        }
        return minigameTeleportToClanWars();
    }

    private boolean nearLobby(WorldPoint p) {
        return p != null && LOBBY_AREA.contains(p);
    }

    private boolean minigameTeleportToClanWars() {
        if (Rs2Dialogue.isInDialogue()) {
            Rs2Dialogue.clickContinue();
            Global.sleep(300, 500);
            return false;
        }
        if (!Rs2Tab.switchTo(InterfaceTab.CHAT)
                || !Global.sleepUntil(() -> Rs2Tab.getCurrentTab() == InterfaceTab.CHAT, 2000)) {
            log.warn("[SS] TELEPORT_CLAN_WARS: could not open the grouping/chat tab");
            return false;
        }
        if (!groupingTabSelected()) {
            Rs2Widget.clickWidget(GROUPING_BUTTON_COMPONENT_ID);
            if (!Global.sleepUntil(this::groupingTabSelected, 2000)) {
                log.warn("[SS] TELEPORT_CLAN_WARS: grouping tab did not activate");
                return false;
            }
        }
        if (!clanWarsSelected()) {
            if (!minigameDropdownOpen()) {
                if (!Rs2Widget.clickWidget(DROPDOWN_BUTTON_COMPONENT_ID)) {
                    log.warn("[SS] TELEPORT_CLAN_WARS: could not click the minigame dropdown");
                    return false;
                }
                if (!Global.sleepUntil(this::minigameDropdownOpen, 2000)) {
                    log.warn("[SS] TELEPORT_CLAN_WARS: minigame dropdown did not open");
                    return false;
                }
            }
            Widget clanWarsOption = waitForClanWarsOption();
            if (clanWarsOption == null) {
                log.warn("[SS] TELEPORT_CLAN_WARS: '{}' did not appear in the minigame list (options: {})",
                        CLAN_WARS_MINIGAME, minigameOptionNames());
                return false;
            }
            selectMinigameOption(clanWarsOption);
            if (!Global.sleepUntil(this::clanWarsSelected, 2500)) {
                log.warn("[SS] TELEPORT_CLAN_WARS: '{}' was not selected", CLAN_WARS_MINIGAME);
                return false;
            }
        }
        if (!Rs2Widget.clickWidget(MINIGAME_TELEPORT_BUTTON)) {
            log.warn("[SS] TELEPORT_CLAN_WARS: teleport button is not available");
            return false;
        }
        Global.sleepUntil(Rs2Player::isAnimating, 2000);
        Global.sleepUntil(() -> !Rs2Player.isAnimating() && !hasMinigameTeleportGraphic(), 20000);
        Rs2Tab.switchTo(InterfaceTab.INVENTORY);
        return nearClanWars(Rs2Player.getWorldLocation());
    }

    private Widget waitForClanWarsOption() {
        long deadline = System.currentTimeMillis() + MINIGAME_LIST_WAIT_MS;
        do {
            Widget option = findClanWarsDropdownOption();
            if (option != null)
                return option;
            Global.sleep(150, 250);
        } while (System.currentTimeMillis() < deadline);
        return null;
    }

    private void selectMinigameOption(Widget option) {
        String text = Microbot.getClientThread().runOnClientThreadOptional(option::getText).orElse("");
        Rectangle bounds = Microbot.getClientThread().runOnClientThreadOptional(option::getBounds).orElse(null);
        if (bounds != null && bounds.width > 0 && bounds.height > 0) {
            log.info("[SS] TELEPORT_CLAN_WARS: clicking '{}' at {}", text, bounds);
            Microbot.getMouse().click(bounds);
            if (Global.sleepUntil(this::clanWarsSelected, 2000))
                return;
        }
        int index = Microbot.getClientThread().runOnClientThreadOptional(option::getIndex).orElse(-1);
        if (index < 0)
            return;
        log.info("[SS] TELEPORT_CLAN_WARS: selecting '{}' with CC_OP index {}", text, index);
        NewMenuEntry entry = new NewMenuEntry()
                .option("Select")
                .target("")
                .identifier(1)
                .type(MenuAction.CC_OP)
                .param0(index)
                .param1(MINIGAME_LIST)
                .forceLeftClick(false);
        Microbot.doInvoke(entry, bounds == null ? new Rectangle(1, 1) : bounds);
    }

    private Widget findClanWarsDropdownOption() {
        return Microbot.getClientThread().runOnClientThreadOptional(() -> {
            Widget list = Microbot.getClient().getWidget(MINIGAME_LIST);
            if (list != null && !list.isHidden()) {
                for (Widget child : minigameChildren(list)) {
                    if (widgetContainsText(child, CLAN_WARS_MINIGAME))
                        return child;
                }
            }
            Widget grouping = Microbot.getClient().getWidget(InterfaceID.GROUPING, 0);
            return findSelectableMinigameOption(grouping);
        }).orElse(null);
    }

    private static Widget findSelectableMinigameOption(Widget widget) {
        if (widget == null)
            return null;
        if (hasWidgetAction(widget) && widgetContainsText(widget, CLAN_WARS_MINIGAME))
            return widget;
        Widget[][] groups = {widget.getChildren(), widget.getDynamicChildren(), widget.getStaticChildren(), widget.getNestedChildren()};
        for (Widget[] group : groups) {
            if (group == null)
                continue;
            for (Widget child : group) {
                Widget found = findSelectableMinigameOption(child);
                if (found != null)
                    return found;
            }
        }
        return null;
    }

    private static boolean hasWidgetAction(Widget widget) {
        String[] actions = widget.getActions();
        if (actions == null)
            return false;
        for (String candidate : actions) {
            if (candidate != null && candidate.equalsIgnoreCase("Select"))
                return true;
        }
        return false;
    }

    private static List<Widget> minigameChildren(Widget list) {
        List<Widget> children = new ArrayList<>();
        Widget[][] groups = {list.getDynamicChildren(), list.getStaticChildren(), list.getChildren(), list.getNestedChildren()};
        for (Widget[] group : groups) {
            if (group == null)
                continue;
            for (Widget child : group) {
                if (child != null && !children.contains(child))
                    children.add(child);
            }
        }
        return children;
    }

    private static boolean widgetContainsText(Widget widget, String text) {
        if (widget == null)
            return false;
        String clean = Rs2UiHelper.stripTags(widget.getText());
        if (clean != null && clean.toLowerCase().contains(text.toLowerCase()))
            return true;
        Widget[][] groups = {widget.getChildren(), widget.getDynamicChildren(), widget.getStaticChildren(), widget.getNestedChildren()};
        for (Widget[] group : groups) {
            if (group == null)
                continue;
            for (Widget child : group) {
                if (widgetContainsText(child, text))
                    return true;
            }
        }
        return false;
    }

    private String minigameOptionNames() {
        return Microbot.getClientThread().runOnClientThreadOptional(() -> {
            Widget list = Microbot.getClient().getWidget(MINIGAME_LIST);
            if (list == null)
                return "none";
            List<String> names = new ArrayList<>();
            for (Widget child : minigameChildren(list)) {
                String name = Rs2UiHelper.stripTags(child.getText());
                if (name != null && !name.isEmpty() && !names.contains(name))
                    names.add(name);
            }
            return names.toString();
        }).orElse("none");
    }

    private boolean groupingTabSelected() {
        return Microbot.getClientThread().runOnClientThreadOptional(() -> {
            Widget button = Microbot.getClient().getWidget(GROUPING_BUTTON_COMPONENT_ID);
            return button != null && Arrays.equals(button.getOnOpListener(), GROUPING_SELECTED_OP);
        }).orElse(false);
    }

    private boolean clanWarsSelected() {
        return Microbot.getClientThread().runOnClientThreadOptional(() -> {
            Widget selected = Microbot.getClient().getWidget(SELECTED_MINIGAME);
            return selected != null && CLAN_WARS_MINIGAME.equalsIgnoreCase(selected.getText());
        }).orElse(false);
    }

    private boolean minigameDropdownOpen() {
        return Microbot.getClientThread().runOnClientThreadOptional(() -> {
            Widget list = Microbot.getClient().getWidget(MINIGAME_LIST);
            return list != null && !list.isHidden();
        }).orElse(false);
    }

    private boolean hasMinigameTeleportGraphic() {
        for (int graphic : MINIGAME_TELEPORT_GRAPHICS) {
            if (Rs2Player.hasSpotAnimation(graphic))
                return true;
        }
        return false;
    }
}

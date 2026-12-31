package net.runelite.client.plugins.microbot.viruzosbot;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import lombok.Getter;
import lombok.Setter;
import net.runelite.api.Actor;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.MenuEntry;
import net.runelite.api.ObjectComposition;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.kit.KitType;
import net.runelite.api.widgets.Widget;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldArea;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.client.RuneLiteDebug;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.plugins.microbot.Script;
import net.runelite.client.plugins.microbot.api.tileobject.models.Rs2TileObjectModel;
import net.runelite.client.plugins.microbot.api.tileobject.models.TileObjectType;
import net.runelite.client.plugins.microbot.util.Global;
import net.runelite.client.plugins.microbot.util.math.Rs2Random;
import net.runelite.client.plugins.microbot.util.bank.Rs2Bank;
import net.runelite.client.plugins.microbot.util.camera.Rs2Camera;
import net.runelite.client.plugins.microbot.util.equipment.Rs2Equipment;
import net.runelite.client.plugins.microbot.util.inventory.Rs2Inventory;
import net.runelite.client.plugins.microbot.util.inventory.Rs2ItemModel;
import net.runelite.client.plugins.microbot.util.keyboard.Rs2Keyboard;
import net.runelite.client.plugins.microbot.util.menu.NewMenuEntry;
import net.runelite.client.plugins.microbot.util.misc.Rs2UiHelper;
import net.runelite.client.plugins.microbot.util.player.Rs2Player;
import net.runelite.client.plugins.microbot.util.player.Rs2PlayerModel;
import net.runelite.client.plugins.microbot.util.prayer.Rs2Prayer;
import net.runelite.client.plugins.microbot.util.prayer.Rs2PrayerEnum;
import net.runelite.client.plugins.microbot.util.tabs.Rs2Tab;
import net.runelite.client.plugins.microbot.util.walker.Rs2Walker;
import net.runelite.client.plugins.microbot.util.walker.WalkerState;
import net.runelite.client.plugins.microbot.globval.enums.InterfaceTab;
import net.runelite.client.plugins.microbot.util.widget.Rs2Widget;
import net.runelite.client.plugins.microbot.viruzosbot.tutorialisland.TutorialIslandScript;

import java.awt.Point;
import java.awt.Rectangle;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.inject.Singleton;

import static java.nio.file.Paths.get;

@Singleton
public class ViruzFFABotScript extends Script
{
	private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ViruzFFABotScript.class);
	static final String VERSION = "1.0.61";

	private static final int SELF_SUFFICIENT_TOTAL_LEVEL_THRESHOLD = 120;
	private static final int SELF_SUFFICIENT_COMBAT_LEVEL_THRESHOLD = 40;

	public static void main(String[] args) throws Exception {
		RuneLiteDebug.pluginsToDebug.add(ViruzFFABotPlugin.class);
		RuneLiteDebug.main(args);
	}

    public void applyConfig() {
		if (config == null) return;
		this.selectedLocation = config.location() != null ? config.location().getDisplayName() : "None selected";
		miaTracker.setActiveLocation(config.location());
		this.attackEnabled = config.attack();
		this.walkToTargetEnabled = config.walkToTarget();
		this.quickprayersEnabled = config.quickPrayer();
		this.prayerOffEnabled = config.prayerOff();
		this.switchPrayersEnabled = config.switchPrayers();
		this.freeRoamEnabled = config.freeRoam();
		this.protectBluePhatsEnabled = config.protectBluePhats();
		this.reportEnabled = config.report();
		this.lureMultiEnabled = config.lureMulti();
		this.noDragEnabled = config.noDrag();
		this.dragModeEnabled = config.dragMode();
		this.multiDelayEnabled = config.multiDelay();
		if (!this.multiDelayEnabled) {
			this.lobbyMultiDelayUntilMs = 0L;
		}
		if (!this.dragModeEnabled) {
			resetDragMode();
		}
		if (this.lureMultiEnabled) {
			this.noDragEnabled = false;
		}

		refreshSelectedArea();

		focusPlayerNames.clear();
		String focus = config.focusPlayers();
		if (focus != null && !focus.trim().isEmpty()) {
			for (String name : focus.split(",")) {
				String trimmed = name.trim().toLowerCase(Locale.ROOT);
				if (!trimmed.isEmpty()) {
					focusPlayerNames.add(trimmed);
				}
			}
		}
		this.focusPlayersEnabled = !focusPlayerNames.isEmpty();
	}

	private void applyStartupLists() {
		if (config == null) return;
		String unlist = config.unlist();
		if (unlist != null && !unlist.trim().isEmpty()) {
			unlistNames(unlist);
		}
		String whitelist = config.whitelist();
		if (whitelist != null && !whitelist.trim().isEmpty()) {
			whitelistNames(whitelist);
		}
	}

	private void refreshSelectedArea() {
		if (areaMap.isEmpty()) return;
		this.currentArea = this.areaMap.get(this.selectedLocation);
	}

	public void setDiscordFocusPlayers(String namesCsv) {
		discordFocusPlayerNames.clear();
		if (namesCsv == null || namesCsv.trim().isEmpty()) {
			discordFocusEnabled = false;
			this.log("Discord focus cleared (empty input)");
			return;
		}
		for (String name : namesCsv.split(",")) {
			String trimmed = normalizeActorName(name);
			if (!trimmed.isEmpty()) {
				discordFocusPlayerNames.add(trimmed);
			}
		}
		discordFocusEnabled = !discordFocusPlayerNames.isEmpty();
		this.log("Discord focus set: " + String.join(", ", discordFocusPlayerNames));
	}

	public void clearDiscordFocusPlayers() {
		discordFocusPlayerNames.clear();
		discordFocusEnabled = false;
		this.log("Discord focus cleared");
	}

	public boolean sayInChat(String message) {
		if (message == null) return false;
		String text = message.trim();
		if (text.isEmpty()) return false;
		if (text.length() > 80) {
			text = text.substring(0, 80);
		}
		final String toSend = text;
		try {
			Rs2Keyboard.typeString(toSend);
			Global.sleep(Rs2Random.between(80, 180));
			Rs2Keyboard.enter();
			this.log("Typed chat message: " + toSend);
			return true;
		} catch (Exception e) {
			log.warn("Failed to type chat message: {}", e.getMessage());
			return false;
		}
	}
	private static final int REPORT_WIDGET_PARENT = 875;
	private static final int REASON_PARENT_CHILD_INDEX = 19;
	private static final int MACRO_REASON_CHILD_INDEX = 0;
	private static final long POST_REPORT_COOLDOWN_MS = 1000L;
	private static final int MAX_FAILS = 10;
	private static final double MAX_TARGET_DISTANCE = 15.0;
	private static final long POST_WALK_ATTACK_WINDOW_MS = 5000L;
	private static final int POST_WALK_ATTACK_SLEEP_MIN_MS = 25;
	private static final int POST_WALK_ATTACK_SLEEP_MAX_MS = 90;
	private static final String RUNE_ARROW = "Rune arrow";
	private static final String ADAMANT_ARROW = "Adamant arrow";
	private static final String MITHRIL_ARROW = "Mithril arrow";
	private static final int MITHRIL_ARROW_ID = 888;
	private final WorldArea AT_LOBBY = new WorldArea(3128, 3625, 7, 7, 0);
	private final WorldArea FEROX_ENCLAVE = new WorldArea(3125, 3615, 35, 35, 0);
	private final WorldArea SAFE_ZONE = new WorldArea(3318, 4748, 21, 12, 0);
	private static final int CLANWARS_FFAEXIT_OBJECT_ID = 26646;
	private static final WorldPoint FFA_EXIT_PORTAL_TILE = new WorldPoint(3327, 4751, 0);
	private static final int LOW_RUN_ENERGY_PERCENT = 25;
	private static final int ENERGY_REFRESH_MIN_PERCENT = 90;
	private static final long ENERGY_REFRESH_TIMEOUT_MS = 3L * 60L * 1000L;
	private final WorldArea IN_FFA = new WorldArea(3274, 4760, 106, 94, 0);
	private final WorldArea STUCK = new WorldArea(3126, 3618, 18, 9, 1);
	private final WorldArea FREE_ROAM_AREA = new WorldArea(3274, 4760, 77, 92, 0);
	private final WorldArea FREE_ROAM_AREA_2 = new WorldArea(3274, 4760, 107, 6, 0);
	private final WorldArea AT_MULTI = new WorldArea(3275, 4800, 104, 54, 0);
	private final WorldArea TOWER1 = new WorldArea(3364, 4824, 8, 5, 0);
	private final WorldArea TOWER2 = new WorldArea(3371, 4819, 4, 10, 0);
	private final WorldArea SECOND_TOWER1 = new WorldArea(3364, 4812, 3, 6, 0);
	private final WorldArea SECOND_TOWER2 = new WorldArea(3366, 4812, 4, 3, 0);
	private final WorldArea SECOND_TOWER3 = new WorldArea(3369, 4806, 5, 9, 0);
	private static final WorldPoint DRAG_EAST = new WorldPoint(3376, 4762, 0);
	private static final WorldPoint DRAG_WEST = new WorldPoint(3277, 4762, 0);
	private static final int DRAG_ROW_MIN_Y = 4761;
	private static final int DRAG_ROW_MAX_Y = 4767;
	private static final int DRAG_SAFE_ZONE_Y = 4758;
	private static final int DRAG_ARRIVE_DISTANCE = 2;
	private static final int DRAG_RETURN_ARRIVE_DISTANCE = 1;
	private static final int DRAG_SUCCESS_EDGE_DISTANCE = 3;
	private static final long DRAG_ATTACK_RETRY_DELAY_MS = 700L;
	private static final long DRAG_ATTACK_REGRACE_MS = 1800L;
	private static final long DRAG_STOPPED_ATTACKING_TIMEOUT_MS = 1500L;
	private static final long DRAG_NOT_ATTACKABLE_TIMEOUT_MS = 5000L;
	private static final long DRAG_TARGET_LOST_TIMEOUT_MS = 5000L;
	private static final double DRAG_FAR_DISTANCE = 12.0;
	private static final double DRAG_PORTAL_TARGET_NEAR_DISTANCE = 5.0;
	private static final double DRAG_EDGE_TARGET_NEAR_DISTANCE = 8.0;
	private static final double DRAG_PORTAL_MIN_MOVE_FROM_START = 3.0;
	private static final long DRAG_TOO_FAR_TIMEOUT_MS = 2000L;
	private static final long DRAG_TOO_FAR_URGENT_TIMEOUT_MS = 800L;
	private static final long DRAG_WALK_RECLICK_MS = 2200L;
	private static final long DRAG_WALK_TIMEOUT_MS = 20_000L;
	private static final int DRAG_MAX_REATTACKS = 4;
	private static final long DRAG_RETURN_MAX_MS = 60_000L;
	private static final int DRAG_APPROACH_DISTANCE = 8;
	private static final int DRAG_MAX_STEP_DISTANCE = 14;
	private static final int DRAG_STEP_SLEEP_MIN_MS = 120;
	private static final int DRAG_STEP_SLEEP_MAX_MS = 240;
	private static final long DRAG_SELF_ATTACK_RETALIATION_MS = 20_000L;
	private static final long DRAG_ABORT_COOLDOWN_MS = 5_000L;
	private static final long DRAG_COMPLETE_COOLDOWN_MS = 30_000L;
	private static final Set<String> DRAG_TO_PORTAL_LOCATION_NAMES =
			Set.of("Hills", "Lava", "Pond", "Hills single", "Lava single", "Pond single");
	private static final int OBSTACLE_AVOID_RADIUS = 2;
	private static final long OBSTACLE_AVOID_COOLDOWN_MS = 60_000L;
	@Getter
	@Setter
	private boolean attackEnabled = true;
	@Getter
	@Setter
	private boolean walkToTargetEnabled = false;
	@Getter
	@Setter
	private boolean quickprayersEnabled = false;
	@Getter
	@Setter
	private boolean prayerOffEnabled = false;
	@Getter
	@Setter
	private boolean switchPrayersEnabled = false;
	@Getter
	@Setter
	private boolean freeRoamEnabled = false;
	@Getter
	@Setter
	private boolean protectBluePhatsEnabled = false;
	@Getter
	@Setter
	private boolean reportEnabled = false;
	private int antiLureScan = 0;
	private int ffaScanMisses = 0;
	private int antiLureFails = 0;
	public volatile String status = "Paused";
	private volatile String lastKnownPlayerName = "";
	private final AtomicBoolean sessionInitialized = new AtomicBoolean(false);
	private volatile boolean sessionAnnounced = false;
	String selectedLocation = "None selected";
	private final int currentThreshold = getRandomThreshold();
	private WorldArea currentArea = null;
	private long lastSelectedLocationWalkFinishedAtMs = 0L;
	Timer timer2;
	private final Timer arrowCheckTimer = new Timer(0L);
	private boolean isAttacking = false;
	private final Set<String> attackSet = ConcurrentHashMap.newKeySet();
	private final Set<String> miaSuspendedTargets = ConcurrentHashMap.newKeySet();
	private final Set<String> clanMembers = new HashSet<>();
	private final Set<String> lureDragSet = new HashSet<>();
	private long nextActionTime;
	long fatigueStart = System.currentTimeMillis();
	private int actionsSinceBreak = 0;
	private double ultradianPhase = 0.0;
	long fatigueSpikeEndTime = 0L;
	private double fatigueSpikeMagnitude = 0.0;
	long performanceStreakEndTime = 0L;
	private double performanceStreakBoost = 0.0;
	private boolean forcedBreakPending = false;
	private boolean multiDelayEnabled = false;
	private long lobbyMultiDelayUntilMs = 0L;
	private long nextFatigueCheck = System.currentTimeMillis() + 60000;
	private long nextUltradianUpdateMs = System.currentTimeMillis() + Rs2Random.between(600000, 1200000);
	private long fatigueSpikeCheckTime = System.currentTimeMillis() + 180000;
	private double sessionFatiguePeak = 0.0;
	private final Set<String> BLOCKED_NAMES = Set.of("Viruz SO", "Zoloroc", "vRolts", "Hans Taween");
	private final String filePath = Config.getNsListFilePath();
	private static final String BLUE_PHAT_NAME = "Blue partyhat";
	private static final String STAFF_OF_AIR = "Staff of air";
	private static final int LOW_MIND_RUNE_THRESHOLD = 500; // trigger check below 500
	private static final int BANK_MIND_RUNE_WITHDRAW_MIN = 2000; // withdraw from bank if bank has more than this
	private static final int RESTOCK_MIND_RUNE_TARGET = 6000;

	private static final int LOW_MITHRIL_ARROW_THRESHOLD = 300; // trigger check below 300
	private static final int BANK_MITHRIL_ARROW_WITHDRAW_MIN = 1000; // withdraw from bank if bank has more than this
	private static final int RESTOCK_MITHRIL_ARROW_TARGET = 2000;
	private static final long MITHRIL_ARROW_CHECK_INTERVAL_MS = 10_000L;
	private static final int MAGIC_CASTING_STYLE = 4;
	private static final int MAGIC_DEFENSIVE_CASTING_STYLE = 5;
	private final Set<String> targets = ConcurrentHashMap.newKeySet();
	private final Set<String> bluePhatNames = new HashSet<>();
	private final Map<String, WorldArea> areaMap = new HashMap<>();
	private static final Set<Integer> MAGIC_ATTACK_ANIMATIONS = Set.of(1162, 1163, 1164, 1165, 1978, 1979);
	private long nextAfkBreakTime = System.currentTimeMillis() + Rs2Random.between(1800000, 3600000);
	private static final Set<Integer> RANGE_ATTACK_ANIMATIONS = Set.of(426, 4230, 929);
	private static final Set<Integer> MELEE_ATTACK_ANIMATIONS = Set.of(390, 386, 388, 400, 401, 407, 406, 393, 395, 412, 422, 419);
	private static final String[] MELEE_WEAPONS = new String[]{"Rune scimitar", "Rune sword", "Rune longsword", "Rune axe", "Rune pickaxe", "Rune mace", "Rune warhammer", "Rune battleaxe", "Rune dagger", "Gilded scimitar", "Gilded spade", "Gilded pickaxe", "Gilded axe"};

	boolean focusPlayersEnabled = false;
	boolean lureMultiEnabled = false;
	private boolean hillScanActive = false;
	boolean noDragEnabled = false;
	@Getter
	@Setter
	private boolean dragModeEnabled = false;

	private enum DragPhase { NONE, ATTACK, WALK, TO_SAFE_ZONE, RETURN }

	private DragPhase dragPhase = DragPhase.NONE;
	private String dragTargetKey = null;
	private boolean dragWest = false;
	private boolean dragToPortal = false;
	private int dragRowY = DRAG_ROW_MIN_Y;
	private WorldPoint dragDestinationTile = null;
	private WorldPoint dragStartLocalTile = null;
	private long dragStartedAtMs = 0L;
	private long dragLastAttackAtMs = 0L;
	private long dragLastAttackClickMs = 0L;
	private long dragNotAttackingUsSinceMs = 0L;
	private long dragFarSinceMs = 0L;
	private long dragNotAttackableSinceMs = 0L;
	private long dragTargetLostSinceMs = 0L;
	private long dragLastWalkAtMs = 0L;
	private int dragReattacks = 0;
	private boolean dragForceAttack = false;
	private long dragReturnStartedAtMs = 0L;
	private WorldPoint dragReturnTile = null;
	private long dragCameraPanAtMs = 0L;
	private int dragCameraPanStep = 0;
	private String lastSelfInitiatedAttackKey = null;
	private long lastSelfInitiatedAttackMs = 0L;

	private enum EnergyRefreshPhase { NONE, EXIT_FFA, USE_POOL, WAIT_ENERGY, ENTER_PORTAL }

	private EnergyRefreshPhase energyRefreshPhase = EnergyRefreshPhase.NONE;
	private long energyRefreshStartedAtMs = 0L;
	private long energyRefreshNextStepAtMs = 0L;

	@Setter
    private ViruzFFABotConfig config;
	private final Set<String> focusPlayerNames = new HashSet<>();
	private final Set<String> discordFocusPlayerNames = ConcurrentHashMap.newKeySet();
	private volatile boolean discordFocusEnabled = false;
	private long nextReportAttemptAtMs = 0L;
	private long nextReportListReloadAtMs = 0L;
	private static final long REPORT_ATTEMPT_MIN_INTERVAL_MS = 45_000L;
	private static final long REPORT_ATTEMPT_MAX_INTERVAL_MS = 180_000L;
	private static final long REPORT_LIST_RELOAD_MIN_INTERVAL_MS = 60_000L;
	private static final long ATTACK_LIST_RELOAD_INTERVAL_MS = 10L * 60L * 1000L;
	private static final int COMBAT_WIDGET_PARENT = 593;
	private static final int[] AUTO_RETALIATE_CANDIDATE_CHILDS = {25, 27, 30, 4, 5};
	private boolean autoRetaliateOffVerified = false;
	private long nextAutoRetaliateCheckMs = 0L;
	private static final long AUTO_RETALIATE_CHECK_INTERVAL_MS = 300_000L;
	private static final int[] RANDOM_EVENT_DIALOG_PARENTS = {231, 233, 217, 11};
	private static final int RANDOM_EVENT_CONTINUE_CHILD = 3;
	private long nextRandomEventCheckMs = 0L;
	private static final long RANDOM_EVENT_CHECK_INTERVAL_MS = 5_000L;
	private long nextAttackListReloadAtMs = 0L;
	private volatile boolean reloadNsListRequested = false;
	private volatile boolean trackerScanRequested = false;
	private volatile String hudAddTargetRequest = null;
	private volatile String hudRemoveTargetRequest = null;
	double energyBoost = 0.0;
	private long lastEnergyBoostTime = System.currentTimeMillis();
	private long nextEnergyBoostCheck = System.currentTimeMillis() + 60000;
	private long lastAttackAttemptAtMs = 0L;
	private String lastAttackTargetName = null;
	private long lastSameTargetAttemptAtMs = 0L;
	private static final long MIN_ATTACK_ATTEMPT_INTERVAL_MS = 600L;
	private static final long SAME_TARGET_COOLDOWN_MS = 1200L;
	private static final long TARGET_SKIP_COOLDOWN_MS = 5L * 60L * 1000L;
	private final Map<String, Long> targetCooldownUntilMs = new HashMap<>();
	private long sessionStartMs = System.currentTimeMillis();
	private long forcedBreakUntilMs = 0L;
	private long lastForcedBreakMs = 0L;
	private long nextAntiBanAtMs = 0L;
	final AIAssistant aiAssistant = new AIAssistant();
	final SessionTracker sessionTracker = new SessionTracker();
	final NonTargetTracker nonTargetTracker = new NonTargetTracker();
	final MiaTracker miaTracker = new MiaTracker();
	final PlayerStats playerStats = new PlayerStats();
	final SkillXpTracker skillXpTracker = new SkillXpTracker();
	final SelfSufficientStartup selfSufficientStartup = new SelfSufficientStartup();
	private TutorialIslandScript tutorialIslandScript;
	private boolean selfSufficientStartupDecided = false;
	private boolean selfSufficientStartupDone = false;
	private boolean startupLoadoutChecked = false;
	private long nextStartupLoadoutCheckMs = 0L;
	private enum CombatLoadoutStyle { MELEE, RANGED, MAGE }
	private CombatLoadoutStyle preferredLoadoutStyle = null;
	private volatile boolean farmModeRequested = false;
	private volatile boolean restockModeRequested = false;
	private volatile boolean stopFarmModeRequested = false;
	private long nextNonTargetScanMs = 0L;
	private long nextMiaCheckMs = 0L;
	private long nextMiaScanMs = 0L;
	private static final long MIA_CHECK_INTERVAL_MS = 10_000L;
	private static final long MIA_SCAN_MIN_INTERVAL_MS = 25L * 60L * 1000L;
	private static final long MIA_SCAN_MAX_INTERVAL_MS = 35L * 60L * 1000L;
	private long nextTrackerInfoSaveMs = System.currentTimeMillis() + 60_000L;
	private long nextMindRuneCheckMs = System.currentTimeMillis() + 10L * 60L * 1000L;
	private long nextMithrilArrowCheckMs = 0L;
	private long noValidTargetCooldownUntilMs = 0L;
	private static final int MAX_SAFE_ZONE_RETURN_ATTEMPTS = 8;
	private boolean safeZoneEscapeActive = false;
	private WorldPoint safeZoneReturnTarget = null;
	private int safeZoneReturnAttempts = 0;

	private static final int MAX_FEROX_TELEPORT_ATTEMPTS = 3;
	private static final long FEROX_TELEPORT_RETRY_DELAY_MS = 1500L;
	private static final long FEROX_TELEPORT_COOLDOWN_WAIT_MS = 20L * 60L * 1000L;
	private boolean feroxTeleportPending = false;
	private int feroxTeleportAttempts = 0;
	private long nextFeroxTeleportAttemptMs = 0L;

	private static final long MAX_SESSION_MS = 5L * 60L * 60L * 1000L;
	private static final long FORCED_BREAK_MIN_MS = 5L * 60L * 1000L;
	private static final long FORCED_BREAK_MAX_MS = 15L * 60L * 1000L;
	private static final long MULTI_DELAY_MIN_MS = 5L * 60L * 1000L;
	private static final long MULTI_DELAY_MAX_MS = 10L * 60L * 1000L;
	private static final long MIN_BREAK_INTERVAL_MS = 2L * 60L * 60L * 1000L;
	private static final long ANTIBAN_MIN_INTERVAL_MS = 120_000L;
	private static final long ANTIBAN_MAX_INTERVAL_MS = 300_000L;
	private long lastMistakeMs = 0L;
	private static final long MISTAKE_COOLDOWN_MS = 45_000L;
	private static final int AUTO_NS_ADD_ATTACKS_THRESHOLD = 15;
	private static final long AUTO_NS_ADD_MIN_EVENT_INTERVAL_MS = 750L;
	private static final int MIN_AUTO_ADD_ATTACKER_LEVEL = 50;
	private final Map<String, Integer> attackerAutoNsAddCounts = new HashMap<>();
	private final Map<String, Long> attackerAutoNsAddLastEventAtMs = new HashMap<>();
	private final Map<String, Integer> attackerAutoNsAddLastAttackAnim = new HashMap<>();
	private static final int ATTACK_STYLE_WIDGET_PARENT = 593;
	private static final int[] ATTACK_STYLE_CHILDS = {7, 8, 10};
	private int attackStyleIndex = 0;
	private int lastSwitchLevelForCurrentStyle = -1;
	private int nextStyleSwitchGain = ThreadLocalRandom.current().nextInt(4, 7);
	private long nextAttackStyleCheckMs = 0L;

	public enum ChatEventType {
		CLAN_CHAT, CHAT_CHANNEL, PRIVATE_INFO, OTHER
	}

	public void handleChatMessage(ChatMessage message) {
		if (message == null) return;
		final String senderRaw = message.getName();
		if (senderRaw == null) return;
		final String sender = senderRaw.replace('\u00A0', ' ');
		final ChatEventType type = resolveType(message);
		if (type == ChatEventType.CLAN_CHAT) {
			clanMembers.add(sender.toLowerCase(Locale.ROOT).trim());
		}
	}

	private ChatEventType resolveType(ChatMessage message) {
		try {
			switch (message.getType()) {
				case CLAN_CHAT:
				case CLAN_MESSAGE:
				case CLAN_GUEST_MESSAGE:
					return ChatEventType.CLAN_CHAT;
				case FRIENDSCHAT:
					return ChatEventType.CHAT_CHANNEL;
				case PRIVATECHAT:
				case PRIVATECHATOUT:
				case MODPRIVATECHAT:
					return ChatEventType.PRIVATE_INFO;
				default:
					return ChatEventType.OTHER;
			}
		} catch (Exception e) {
			return ChatEventType.OTHER;
		}
	}

	private void sendDiscordEmbed(String event) {
		try {
			DiscordWebhook.sendEmbed(getAccountName(), VERSION, this.status,
					this.timer2 != null ? this.timer2.formatTime() : "00:00:00", event);
		} catch (Exception e) {
			log.info("Failed to send Discord embed: {}", e.getMessage());
		}
	}

	private String getAccountName() {
		try {
			if (Microbot.isLoggedIn()) {
				Rs2PlayerModel local = Rs2Player.getLocalPlayer();
				if (local != null) {
					String name = local.getName();
					if (name != null && !name.isEmpty()) {
						lastKnownPlayerName = name;
					}
				}
			}
		} catch (Exception ignored) {
		}
		return lastKnownPlayerName != null ? lastKnownPlayerName : "";
	}

	private void saveListToFile() {
		File file = new File(Config.getNsListFilePath());
		try (BufferedWriter bw = new BufferedWriter(new FileWriter(file))) {
			for (String name : this.attackSet) {
				bw.write(name);
				bw.newLine();
			}
			log.info("Successfully saved {} names to nslist.txt.", this.attackSet.size());
		} catch (IOException e) {
			log.info("Error saving nslist.txt: {}", e.getMessage());
		}
	}

	private void loadBluePhatSet() {
		this.bluePhatNames.clear();
		Path path = get(Config.getBluePhatsFilePath());
		if (!Files.exists(path)) {
			log.info("bluephats.json not found, starting fresh.");
			return;
		}
		try {
			String json = Files.readString(path, StandardCharsets.UTF_8);
			Gson gson = new Gson();
			Type type = new TypeToken<List<String>>(){}.getType();
			List<String> loaded = gson.fromJson(json, type);
			if (loaded != null) {
				for (String name : loaded) {
					this.bluePhatNames.add(name.toLowerCase().trim());
				}
				log.info("Loaded {} blue phat players.", this.bluePhatNames.size());
			}
		} catch (Exception e) {
			log.info("Error loading bluephats.json: {}", e.getMessage());
		}
	}

	private void saveBluePhatSet() {
		try {
			Path path = get(Config.getBluePhatsFilePath());
			Path parent = path.getParent();
			if (parent != null && !Files.exists(parent)) Files.createDirectories(parent);
			List<String> list = new ArrayList<>(this.bluePhatNames);
			String json = new GsonBuilder().setPrettyPrinting().create().toJson(list);
			Files.writeString(path, json);
			log.info("Saved {} blue phat players to bluephats.json.", this.bluePhatNames.size());
		} catch (Exception e) {
			log.info("Error saving bluephats.json: {}", e.getMessage());
		}
	}

	private void addNameToList(String name) {
		String lowerName = name.toLowerCase().trim();
		for (String blocked : BLOCKED_NAMES) {
			if (blocked.equalsIgnoreCase(lowerName)) {
				log.info("Attempted to add blocked name: {}. Ignoring.", name);
				return;
			}
		}
		if (clanMembers.contains(lowerName)) {
			log.info("Refusing to add clan member to nslist: {}", name);
			return;
		}
		miaSuspendedTargets.remove(lowerName);
		if (this.attackSet.contains(lowerName)) {
			log.info("Name already in list: {}", name);
			return;
		}
		this.attackSet.add(lowerName);
		this.targets.add(lowerName);
		saveListToFile();
		log.info("Added {} to nslist.txt", name);
		sendDiscordEmbed("📝 Added **" + name + "** to nslist.txt");
	}

	private void addLureBotToDragList(String name) {
		if (name == null) return;
		String lowerName = name.toLowerCase(Locale.ROOT).trim();
		if (lowerName.isEmpty()) return;
		if (lureDragSet.contains(lowerName)) return;
		lureDragSet.add(lowerName);
		saveLureDragSet();
		log.info("Added {} to luredrag.txt", name);
		sendDiscordEmbed("Added **" + name + "** to luredrag.txt");
	}

	private void saveLureDragSet() {
		try {
			Path path = get(Config.getLureDragFilePath());
			Path parent = path.getParent();
			if (parent != null && !Files.exists(parent)) Files.createDirectories(parent);
			Files.write(path, lureDragSet, StandardCharsets.UTF_8);
			log.info("Saved {} names to luredrag.txt.", lureDragSet.size());
		} catch (IOException e) {
			log.info("Error saving luredrag.txt: {}", e.getMessage());
		}
	}

	private void loadLureDragSet() {
		lureDragSet.clear();
		Path path = get(Config.getLureDragFilePath());
		if (!Files.exists(path)) {
			log.info("luredrag.txt not found, starting fresh.");
			return;
		}
		try {
			List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
			for (String line : lines) {
				String trimmed = line.trim().toLowerCase(Locale.ROOT);
				if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
					lureDragSet.add(trimmed);
				}
			}
			log.info("Loaded {} names from luredrag.txt.", lureDragSet.size());
		} catch (IOException e) {
			log.info("Error loading luredrag.txt: {}", e.getMessage());
		}
	}

	private void removeNameFromAiData(String name) {
		boolean removed = aiAssistant.removeProfile(name);
		if (removed) {
			log.info("Removed {} from ai_data.json", name);
		} else {
			log.info("{} not found in ai_data.json", name);
		}
	}

	private void unlistNames(String input) {
		if (input == null || input.trim().isEmpty()) return;
		List<String> namesToRemove = new ArrayList<>();
		for (String name : input.split(",")) {
			String trimmed = name.trim();
			if (!trimmed.isEmpty()) {
				namesToRemove.add(trimmed);
			}
		}
		if (namesToRemove.isEmpty()) {
			log.info("Unlist: no valid names entered");
			return;
		}
		StringBuilder removedNames = new StringBuilder();
		for (String name : namesToRemove) {
			String lowerName = name.toLowerCase(Locale.ROOT).trim();
			miaSuspendedTargets.remove(lowerName);
			boolean removedFromNs = this.attackSet.remove(lowerName);
			this.targets.remove(lowerName);
			boolean removedFromAi = aiAssistant.removeProfile(lowerName);
			if (removedFromNs || removedFromAi) {
				if (removedNames.length() > 0) removedNames.append(", ");
				removedNames.append(name);
			}
		}
		saveListToFile();
		readMainUserFile();
		loadList();
		log.info("Unlist complete. Removed: {}", removedNames);
		sendDiscordEmbed("🗑️ Unlisted: **" + removedNames + "**");
	}

	private void whitelistNames(String input) {
		if (input == null || input.trim().isEmpty()) return;
		List<String> namesToAdd = new ArrayList<>();
		for (String name : input.split(",")) {
			String trimmed = name.trim();
			if (!trimmed.isEmpty()) {
				namesToAdd.add(trimmed);
			}
		}
		if (namesToAdd.isEmpty()) {
			log.info("Whitelist: no valid names entered");
			return;
		}
		StringBuilder addedNames = new StringBuilder();
		for (String name : namesToAdd) {
			String lowerName = name.toLowerCase(Locale.ROOT).trim();
			miaSuspendedTargets.remove(lowerName);
			if (bluePhatNames.add(lowerName)) {
				if (addedNames.length() > 0) addedNames.append(", ");
				addedNames.append(name);
			}
			this.attackSet.remove(lowerName);
			this.targets.remove(lowerName);
			aiAssistant.removeProfile(lowerName);
		}
		saveBluePhatSet();
		saveListToFile();
		readMainUserFile();
		loadList();
		loadBluePhatSet();
		log.info("Whitelist complete. Added: {}", addedNames);
		sendDiscordEmbed("⚪ Whitelisted: **" + addedNames + "**");
	}

	private boolean isTargetWearingBluePartyhat(Player target) {
		if (target == null) return false;
		try {
			Map<net.runelite.api.kit.KitType, Integer> equipped = Rs2Player.getPlayerEquipmentIds(new Rs2PlayerModel(target));
			for (Map.Entry<net.runelite.api.kit.KitType, Integer> e : equipped.entrySet()) {
				net.runelite.api.ItemComposition comp = Microbot.getClientThread().runOnClientThreadOptional(() ->
						Microbot.getClient().getItemDefinition(e.getValue())).orElse(null);
				if (comp != null && comp.getName() != null && comp.getName().equalsIgnoreCase(BLUE_PHAT_NAME)) {
					return true;
				}
			}
		} catch (Exception e) {
			// ignore item definition lookup failures
		}
		return false;
	}

	private void handleBluePhatDetection(Player target) {
		if (target == null) return;
		String rawName = target.getName();
		if (rawName == null || rawName.isEmpty()) return;
		final String lowerName = rawName.toLowerCase(Locale.ROOT).trim();

		if (bluePhatNames.contains(lowerName)) return;

		miaSuspendedTargets.remove(lowerName);
		bluePhatNames.add(lowerName);
		saveBluePhatSet();

		if (this.attackSet.remove(lowerName)) {
			this.targets.remove(lowerName);
			saveListToFile();
		}

		removeNameFromAiData(rawName);

		String safeName = rawName.replace("\\", "\\\\").replace("\"", "\\\"");
		sendDiscordEmbed("Removed from target-list for being fellow BluePhat - **" + safeName + "**");
		log.info("BluePhat detected and handled: {}", rawName);
	}

	static class Timer {
		private long startMs;
		Timer(long s) { this.startMs = s; }
		Timer() { reset(); }
		long elapsed() { return System.currentTimeMillis() - startMs; }
		void reset() { startMs = System.currentTimeMillis(); }
		String formatTime() {
			long e = elapsed();
			long h = e / 3600000L;
			long m = (e % 3600000L) / 60000L;
			long se = (e % 60000L) / 1000L;
			return String.format("%02d:%02d:%02d", h, m, se);
		}
	}

	private void log(String message) { log.info(message); }
	private WorldPoint getLocalPlayerLocation() {
		return Rs2Player.getWorldLocation();
	}
	private static final long CLIENT_STALL_TIMEOUT_MS = 8000L;
	private int lastSeenClientTick = -1;
	private long lastClientTickAdvanceMs = 0L;
	private long lastClientStallLogMs = 0L;

	private boolean clientThreadStalled() {
		final int tick = Microbot.getClient().getTickCount();
		final long now = System.currentTimeMillis();
		if (tick != lastSeenClientTick) {
			lastSeenClientTick = tick;
			lastClientTickAdvanceMs = now;
			return false;
		}
		if (lastClientTickAdvanceMs == 0L) {
			lastClientTickAdvanceMs = now;
			return false;
		}
		if (now - lastClientTickAdvanceMs <= CLIENT_STALL_TIMEOUT_MS) {
			return false;
		}
		if (now - lastClientStallLogMs >= 30_000L) {
			lastClientStallLogMs = now;
			log("Client thread stalled for " + (now - lastClientTickAdvanceMs) + "ms, pausing this tick");
		}
		return true;
	}
	private long lastInCombatMs = 0L;
	private boolean wasInFfaArea = false;
	private long postCombatPauseUntilMs = 0L;
	private long nextObstacleAvoidMs = 0L;

	private boolean runTutorialIslandIfNeeded() {
		if (Rs2Player.hasCompletedTutorialIsland()) {
			if (tutorialIslandScript != null) {
				tutorialIslandScript.shutdown();
				tutorialIslandScript = null;
				this.status = "Tutorial Island complete";
				Microbot.status = this.status;
				log.info("Tutorial Island complete - continuing startup");
				sendDiscordEmbed("✅ Tutorial Island complete - starting FFA setup");
			}
			return false;
		}
		if (tutorialIslandScript == null) {
			tutorialIslandScript = new TutorialIslandScript();
			tutorialIslandScript.run();
			log.info("Tutorial Island detected - completing it before FFA startup");
			sendDiscordEmbed("🧭 Tutorial Island detected - completing it first");
		}
		this.status = "Tutorial Island: " + TutorialIslandScript.status;
		Microbot.status = this.status;
		return true;
	}

	private void stopTutorialIsland() {
		if (tutorialIslandScript == null) {
			return;
		}
		tutorialIslandScript.shutdown();
		tutorialIslandScript = null;
	}

	@Override
	public boolean run() {
		sessionInitialized.set(false);
		sessionAnnounced = false;
		mainScheduledFuture = scheduledExecutorService.scheduleWithFixedDelay(() -> {
			try {
				if (!sessionInitialized.get()) {
					startSession();
					sessionInitialized.set(true);
				}
				if (!Microbot.isLoggedIn()) return;
				if (clientThreadStalled()) return;
				if (!super.run()) return;
				this.skillXpTracker.poll();
				this.applyHudTargetRequests();
				if (runTutorialIslandIfNeeded()) {
					return;
				}
				applyStartupModeRequests();
				if (!sessionAnnounced) {
					sessionAnnounced = true;
					sendDiscordEmbed("✅ Script started");
				}
				if (ensureStartupLoadoutReady()) {
					return;
				}
				if (runSelfSufficientStartupIfNeeded()) {
					return;
				}
				onLoop();
			} catch (Throwable ex) {
				if (ex.getCause() instanceof InterruptedException) {
					Thread.currentThread().interrupt();
					log.info("Script interrupted, shutting down");
					if (mainScheduledFuture != null) {
						mainScheduledFuture.cancel(true);
					}
					shutdown();
					return;
				}
				log.info("Error in main loop: {}", ex.getMessage());
			}
		}, 0, 300, TimeUnit.MILLISECONDS);
		return true;
	}

	@Override
	public void shutdown() {
		resetDragMode();
		this.lobbyMultiDelayUntilMs = 0L;
		this.energyRefreshPhase = EnergyRefreshPhase.NONE;
		this.energyRefreshStartedAtMs = 0L;
		this.energyRefreshNextStepAtMs = 0L;
		stopTutorialIsland();
		saveTrackerInfo();
		sendDiscordEmbed("🛑 Stopped script");
		super.shutdown();
	}

	public void saveTrackerInfo() {
		try {
			java.util.Map<String, java.util.Map<String, Object>> merged = new java.util.LinkedHashMap<>();
			java.util.Map<String, AIAssistant.PlayerProfile> profileSnapshot = new java.util.HashMap<>(aiAssistant.getPlayerProfiles());
			for (java.util.Map.Entry<String, AIAssistant.PlayerProfile> e : profileSnapshot.entrySet()) {
				if (e.getKey() == null || e.getValue() == null) continue;
				String key = e.getKey().toLowerCase(Locale.ROOT).trim();
				if (isMiaSuspended(key)) continue;
				AIAssistant.PlayerProfile p = e.getValue();
				java.util.Map<String, Object> entry = merged.computeIfAbsent(key, k -> new java.util.LinkedHashMap<>());
				entry.put("name", key);
				if (p.combatLevel > 0) entry.put("combatLevel", p.combatLevel);
				if (p.lastSeenAt > 0) {
					Object prev = entry.get("lastSeenMs");
					long prevMs = (prev instanceof Number) ? ((Number) prev).longValue() : 0L;
					if (p.lastSeenAt > prevMs) entry.put("lastSeenMs", p.lastSeenAt);
				}
				int encounters = p.encounterCount;
				Object prevEnc = entry.get("encounters");
				int prevEncN = (prevEnc instanceof Number) ? ((Number) prevEnc).intValue() : 0;
				entry.put("encounters", Math.max(prevEncN, encounters));
				entry.put("timesAttackedUs", p.timesAttackedUs);
			}

			for (java.util.Map.Entry<String, NonTargetTracker.LastSeenEntry> e : nonTargetTracker.getEntries().entrySet()) {
				if (e.getKey() == null || e.getValue() == null) continue;
				String key = e.getKey().toLowerCase(Locale.ROOT).trim();
				if (isMiaSuspended(key)) continue;
				NonTargetTracker.LastSeenEntry n = e.getValue();
				java.util.Map<String, Object> entry = merged.computeIfAbsent(key, k -> new java.util.LinkedHashMap<>());
				entry.put("name", n.getPlayerName() != null ? n.getPlayerName() : key);
				if (n.getCombatLevel() > 0) {
					Object prev = entry.get("combatLevel");
					int prevCb = (prev instanceof Number) ? ((Number) prev).intValue() : 0;
					if (n.getCombatLevel() > prevCb) entry.put("combatLevel", n.getCombatLevel());
				}
				if (n.getLastSeenMs() > 0) {
					Object prev = entry.get("lastSeenMs");
					long prevMs = (prev instanceof Number) ? ((Number) prev).longValue() : 0L;
					if (n.getLastSeenMs() > prevMs) entry.put("lastSeenMs", n.getLastSeenMs());
				}
				if (!entry.containsKey("encounters")) entry.put("encounters", 0);
			}

			for (java.util.Map.Entry<String, Integer> e : playerStats.getTopBullied(1000)) {
				if (e.getKey() == null) continue;
				String key = e.getKey().toLowerCase(Locale.ROOT).trim();
				if (isMiaSuspended(key)) continue;
				java.util.Map<String, Object> entry = merged.computeIfAbsent(key, k -> new java.util.LinkedHashMap<>());
				entry.put("name", key);
				int attacks = e.getValue() != null ? e.getValue() : 0;
				Object prevEnc = entry.get("encounters");
				int prevEncN = (prevEnc instanceof Number) ? ((Number) prevEnc).intValue() : 0;
				entry.put("encounters", Math.max(prevEncN, attacks));
				if (!entry.containsKey("lastSeenMs")) entry.put("lastSeenMs", 0L);
			}

			java.util.List<java.util.Map<String, Object>> list = new java.util.ArrayList<>(merged.values());
			list.sort((a, b) -> {
				Object la = a.get("lastSeenMs");
				Object lb = b.get("lastSeenMs");
				long x = (la instanceof Number) ? ((Number) la).longValue() : 0L;
				long y = (lb instanceof Number) ? ((Number) lb).longValue() : 0L;
				return Long.compare(y, x);
			});
			for (java.util.Map<String, Object> entry : list) {
				if (!entry.containsKey("combatLevel")) entry.put("combatLevel", 0);
				if (!entry.containsKey("lastSeenMs")) entry.put("lastSeenMs", 0L);
				if (!entry.containsKey("encounters")) entry.put("encounters", 0);
			}
			Path path = java.nio.file.Paths.get(Config.getTrackerInfoFilePath());
			Path parent = path.getParent();
			if (parent != null && !java.nio.file.Files.exists(parent)) java.nio.file.Files.createDirectories(parent);
			String json = new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(list);
			Path tmp = path.resolveSibling(path.getFileName() + ".tmp");
			java.nio.file.Files.writeString(tmp, json);
			try {
				java.nio.file.Files.move(tmp, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
			} catch (Exception moveEx) {
				java.nio.file.Files.move(tmp, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
			}
			aiAssistant.saveTrackerInfo();
			nonTargetTracker.saveTrackerInfo();
			miaTracker.saveTrackerInfo();
			playerStats.saveTrackerInfo();
			sessionTracker.saveTrackerInfo();
			humanBehavior.saveTrackerInfo();
		} catch (Exception e) {
			log.info("saveTrackerInfo error: {}", e.getMessage());
		}
	}

	private void startSession() {
		Config.load();
		miaSuspendedTargets.addAll(miaTracker.getAlertedTargetKeys());
		applyConfig();
		applyStartupLists();
		this.timer2 = new Timer();
		initializeAreaMap();
		this.currentArea = this.areaMap.get(this.selectedLocation);
		removeBlockedNamesFromFile(this.filePath);
		playerStats.startSession();
		this.saveTrackerInfo();
		removeDuplicateNamesFromAllLists();
		setNextPreventLogout();
		readMainUserFile();
		loadList();
		loadBluePhatSet();
		loadLureDragSet();
		ensureAutoRetaliateOff();
		this.sessionStartMs = System.currentTimeMillis();
		this.lobbyMultiDelayUntilMs = 0L;
		this.energyRefreshPhase = EnergyRefreshPhase.NONE;
		this.energyRefreshStartedAtMs = 0L;
		this.energyRefreshNextStepAtMs = 0L;
		this.nextAntiBanAtMs = System.currentTimeMillis() + Rs2Random.between(120000, 240000);
		this.nextAttackListReloadAtMs = System.currentTimeMillis() + ATTACK_LIST_RELOAD_INTERVAL_MS;
		this.nextMindRuneCheckMs = System.currentTimeMillis() + 10L * 60L * 1000L;
		this.nextMiaScanMs = System.currentTimeMillis() + Rs2Random.between((int) MIA_SCAN_MIN_INTERVAL_MS, (int) MIA_SCAN_MAX_INTERVAL_MS);
		this.nextUltradianUpdateMs = System.currentTimeMillis() + Rs2Random.between(600000, 1200000);
		this.feroxTeleportPending = false;
		this.feroxTeleportAttempts = 0;
		this.nextFeroxTeleportAttemptMs = 0L;
		lastSwitchLevelForCurrentStyle = Rs2Player.getRealSkillLevel(Skill.ATTACK);
		nextStyleSwitchGain = ThreadLocalRandom.current().nextInt(4, 7);
	}

	private void applyStartupModeRequests() {
		if (this.stopFarmModeRequested) {
			this.stopFarmModeRequested = false;
			this.feroxTeleportPending = false;
			this.feroxTeleportAttempts = 0;
			this.nextFeroxTeleportAttemptMs = 0L;
			this.selfSufficientStartup.stopFarm();
			this.selfSufficientStartupDecided = true;
			this.selfSufficientStartupDone = true;
			this.status = "Self-sufficient startup stopped";
			this.log("Farm mode stopped via Discord");
			sendDiscordEmbed("⏹️ Farming mode stopped - resuming the FFA loop");
		}
		if (this.restockModeRequested) {
			this.restockModeRequested = false;
			this.feroxTeleportPending = false;
			this.feroxTeleportAttempts = 0;
			this.nextFeroxTeleportAttemptMs = 0L;
			this.selfSufficientStartup.reset();
			this.selfSufficientStartup.beginRestock();
			this.selfSufficientStartupDecided = true;
			this.selfSufficientStartupDone = false;
			this.status = "Self-sufficient startup: " + this.selfSufficientStartup.phase;
			this.log("Restock run started via Discord");
			sendDiscordEmbed("🔁 Restocking run started");
		}
		if (this.farmModeRequested) {
			this.farmModeRequested = false;
			this.feroxTeleportPending = false;
			this.feroxTeleportAttempts = 0;
			this.nextFeroxTeleportAttemptMs = 0L;
			this.selfSufficientStartup.reset();
			this.selfSufficientStartup.beginFarm();
			this.selfSufficientStartupDecided = true;
			this.selfSufficientStartupDone = false;
			this.status = "Self-sufficient startup: " + this.selfSufficientStartup.phase;
			this.log("Farm mode started via Discord");
			sendDiscordEmbed("🌾 Farming mode started - endless farm mode");
		}
	}

	private boolean runSelfSufficientStartupIfNeeded() {
		if (this.selfSufficientStartupDone) {
			return false;
		}
		if (!this.selfSufficientStartupDecided) {
			if (!Rs2Player.hasCompletedTutorialIsland()) {
				return false;
			}
			int totalLevel = getTotalLevel();
			if (totalLevel <= 0) {
				this.status = "Waiting for skill levels";
				return true;
			}
			this.selfSufficientStartupDecided = true;
			if (shouldSkipSelfSufficientStartup()) {
				this.selfSufficientStartupDone = true;
				this.log("Skip criteria met (melee gear owned with Attack/Strength/Defence "
						+ SELF_SUFFICIENT_COMBAT_LEVEL_THRESHOLD
						+ "+, or no melee gear with total level above "
						+ SELF_SUFFICIENT_TOTAL_LEVEL_THRESHOLD
						+ ") - skipping self-sufficient startup");
				queueFeroxTeleportIfNeeded();
				return false;
			}
			if (isRangedWeaponEquipped()) {
				this.selfSufficientStartup.setTrainingStyle(SelfSufficientStartup.TrainingStyle.RANGED);
				if (this.selfSufficientStartup.isClanWarsFfaReady(isAtClanWars())) {
					this.selfSufficientStartup.equipFfaAmmoIfNeeded();
					this.selfSufficientStartupDone = true;
					this.status = "Ranged loadout ready - starting the FFA loop";
					this.log("Ranged account already geared at Clan Wars with more than "
							+ SelfSufficientStartup.CLAN_WARS_FFA_MITHRIL_ARROW_THRESHOLD
							+ " mithril arrows - skipping bank check and self-sufficient startup");
					queueFeroxTeleportIfNeeded();
					return false;
				}
			}
			if (this.selfSufficientStartup.isClanWarsFfaLevelReady(isAtClanWars())) {
				if (isRangedWeaponEquipped()) {
					this.selfSufficientStartup.equipFfaAmmoIfNeeded();
				}
				this.selfSufficientStartupDone = true;
				this.status = "Clan Wars FFA ready - starting the FFA loop";
				this.log("At Clan Wars with more than " + SelfSufficientStartup.TOTAL_LEVEL_TARGET
						+ " total level and required Magic/Ranged/Defence levels - skipping self-sufficient startup");
				queueFeroxTeleportIfNeeded();
				return false;
			}
			this.log("Skip criteria not met (melee gear owned needs Attack/Strength/Defence "
					+ SELF_SUFFICIENT_COMBAT_LEVEL_THRESHOLD
					+ "+, otherwise total level above "
					+ SELF_SUFFICIENT_TOTAL_LEVEL_THRESHOLD
					+ ") - running self-sufficient startup before the FFA loop");
			SelfSufficientStartup.TrainingStyle trainingStyle = ThreadLocalRandom.current().nextInt(100) < 65
					? SelfSufficientStartup.TrainingStyle.RANGED
					: SelfSufficientStartup.TrainingStyle.MAGE;
			this.selfSufficientStartup.setTrainingStyle(trainingStyle);
			this.log("Self-sufficient startup training style randomly selected: " + trainingStyle + " (65% range / 35% mage)");
			this.selfSufficientStartup.reset();
			this.selfSufficientStartup.detectAndSetPhase();
		}
		if (this.selfSufficientStartup.phase == SelfSufficientStartup.Phase.DONE) {
			this.selfSufficientStartupDone = true;
			this.status = "Self-sufficient startup complete";
			this.log("Self-sufficient startup complete - starting the FFA loop");
			queueFeroxTeleportIfNeeded();
			return false;
		}
		this.status = "Self-sufficient startup: " + this.selfSufficientStartup.phase;
		this.selfSufficientStartup.tick();
		return true;
	}

	private void queueFeroxTeleportIfNeeded() {
		WorldPoint tile = Rs2Player.getWorldLocation();
		if (isAtClanWars() || (tile != null && this.STUCK.contains(tile))) {
			return;
		}
		this.feroxTeleportPending = true;
		this.feroxTeleportAttempts = 0;
		this.nextFeroxTeleportAttemptMs = 0L;
		this.status = "Returning to Ferox Enclave via Clan Wars teleport";
		this.log(this.status);
		sendDiscordEmbed("Returning to Ferox Enclave via Clan Wars minigame teleport");
	}

	private boolean hasRequiredFfaGearEquipped() {
		if (this.preferredLoadoutStyle == null) {
			this.preferredLoadoutStyle = determinePreferredLoadoutStyle();
		}
		SelfSufficientStartup ss = this.selfSufficientStartup;
		if (this.preferredLoadoutStyle == CombatLoadoutStyle.RANGED) {
			ss.setTrainingStyle(SelfSufficientStartup.TrainingStyle.RANGED);
			return !ss.missingEquippedGearNames().isEmpty()
					|| (!Rs2Equipment.isWearing(MITHRIL_ARROW_ID) && !Rs2Equipment.isWearing(884));
		}
		if (this.preferredLoadoutStyle == CombatLoadoutStyle.MAGE) {
			ss.setTrainingStyle(SelfSufficientStartup.TrainingStyle.MAGE);
			return !ss.missingEquippedGearNames().isEmpty() || (!ss.hasMageSupplies() && !Rs2Inventory.hasItem("Mind rune"));
		}
		return !ss.missingMeleeEquippedLoadoutNames().isEmpty();
	}



	private boolean handleFeroxTeleport() {
		if (!this.feroxTeleportPending) {
			return false;
		}
		if (isAtClanWars()) {
			this.feroxTeleportPending = false;
			this.feroxTeleportAttempts = 0;
			this.nextFeroxTeleportAttemptMs = 0L;
			this.status = "Back at Ferox Enclave";
			this.log(this.status);
			return false;
		}
		long now = System.currentTimeMillis();
		if (now < this.nextFeroxTeleportAttemptMs) {
			this.status = "Waiting for Clan Wars minigame teleport";
			return true;
		}
		if (this.feroxTeleportAttempts >= MAX_FEROX_TELEPORT_ATTEMPTS) {
			this.feroxTeleportAttempts = 0;
			this.nextFeroxTeleportAttemptMs = now + FEROX_TELEPORT_COOLDOWN_WAIT_MS;
			this.status = "Waiting for Clan Wars teleport cooldown";
			this.log("Clan Wars teleport did not land - waiting instead of walking to "
					+ getAreaNameFor(this.currentArea));
			return true;
		}
		Rs2PlayerModel localPlayer = Rs2Player.getLocalPlayer();
		if (isPlayerInCombat(localPlayer)) {
			this.status = "Waiting for combat to end before returning to Ferox Enclave";
			return true;
		}
		this.feroxTeleportAttempts++;
		this.status = "Using Clan Wars minigame teleport to return to Ferox Enclave";
		this.log(this.status + " (try " + this.feroxTeleportAttempts + "/"
				+ MAX_FEROX_TELEPORT_ATTEMPTS + ")");
		boolean arrived = this.selfSufficientStartup.teleportToClanWars();
		this.nextFeroxTeleportAttemptMs = System.currentTimeMillis() + FEROX_TELEPORT_RETRY_DELAY_MS;
		if (arrived) {
			this.feroxTeleportPending = false;
			this.feroxTeleportAttempts = 0;
			this.nextFeroxTeleportAttemptMs = 0L;
			this.status = "Back at Ferox Enclave";
			this.log(this.status);
		}
		return true;
	}

	private int getTotalLevel() {
		int total = 0;
		for (Skill skill : Skill.values()) {
			total += Rs2Player.getRealSkillLevel(skill);
		}
		return total;
	}

	private int getRandomThreshold() {
		return ThreadLocalRandom.current().nextInt(5000, 10001);
	}

	private void onLoop() {
		try {
			if (this.reloadNsListRequested) {
				this.reloadNsListRequested = false;
				this.reloadNsListNow();
			}
			if (this.trackerScanRequested && !this.hillScanActive) {
				this.trackerScanRequested = false;
				this.runTrackerScans();
				return;
			}
			Rs2PlayerModel localPlayer = Rs2Player.getLocalPlayer();
			if (localPlayer == null) return;
			WorldPoint localTile = localPlayer.getWorldLocation();
			if (localTile == null) return;
			if (this.IN_FFA.contains(localTile) && !this.SAFE_ZONE.contains(localTile)) {
				wasInFfaArea = true;
				if (isPlayerInCombat(localPlayer)) {
					lastInCombatMs = System.currentTimeMillis();
				}
			}
			if (handleLobbyMultiDelay(localTile)) {
				return;
			}
			if (handleFeroxTeleport()) {
				return;
			}
			if (handleLowEnergyRefresh(localPlayer, localTile)) {
				return;
			}
			if (handleDragMode()) {
				return;
			}
			if (localTile.getPlane() == 1) {
				try {
					this.climbdownStairs();
					this.clickPortal();
				} catch (Throwable t) {
					if (t.getCause() instanceof InterruptedException) {
						Thread.currentThread().interrupt();
						return;
					}
					throw t;
				}
			}
			this.onAction();

			final boolean inSafeZone = this.handleSafeZoneEscape(localPlayer);
			final boolean inFfaArena = this.IN_FFA.contains(localTile) && !inSafeZone;

			if (this.isDistracted() && !isPlayerInCombat(localPlayer) && this.isAtDesignatedArea(localPlayer)) {
				this.handleDistraction(inFfaArena);
			}

			if (this.shouldLookAround() && !isPlayerInCombat(localPlayer) && this.isAtDesignatedArea(localPlayer)
					&& this.dragPhase == DragPhase.NONE && this.energyRefreshPhase == EnergyRefreshPhase.NONE
					&& this.lobbyMultiDelayUntilMs <= 0L) {
				this.lookAround();
			}

			if (!isPlayerInCombat(localPlayer) && this.isAtDesignatedArea(localPlayer)) {
				this.naturalIdle();
			}

			final long now = System.currentTimeMillis();
			if (now >= forcedBreakUntilMs && now - lastForcedBreakMs >= MIN_BREAK_INTERVAL_MS) {
				long sessionElapsed = now - sessionStartMs;
				long forcedBreakMaxDeferMs = 30L * 60L * 1000L;
				if (sessionElapsed >= MAX_SESSION_MS) {
					if (this.AT_LOBBY.contains(localTile)) {
						this.takeForcedBreak();
						Global.sleep(Rs2Random.between(3000, 5000));
						return;
					} else {
						this.forcedBreakPending = true;
						this.status = "Forced break queued (waiting for lobby)";
						if (sessionElapsed >= MAX_SESSION_MS + forcedBreakMaxDeferMs) {
							this.takeForcedBreak();
							Global.sleep(Rs2Random.between(3000, 5000));
							return;
						}
					}
				}
			}
			if (now >= this.nextAttackListReloadAtMs && !isPlayerInCombat(localPlayer) && !isPlayerMoving(localPlayer)) {
				this.saveTrackerInfo();
				this.readMainUserFile();
				this.loadList();
				this.removeDuplicateNamesFromAllLists();
				this.nextAttackListReloadAtMs = now + ATTACK_LIST_RELOAD_INTERVAL_MS;
			}
			this.trackRepeatAttackerAutoNsList(localPlayer, now);
			if (now >= this.nextActionTime) {
				this.setNextPreventLogout();
			}
			if (now >= this.nextAntiBanAtMs && !isPlayerInCombat(localPlayer) && !this.AT_LOBBY.contains(localTile) && this.isAtDesignatedArea(localPlayer) && !inSafeZone) {
				this.performAntiban();
			}
			this.checkHalfHourlyArrows();
			if (!this.AT_LOBBY.contains(localTile)) {
				this.avoidObstacles();
			}
			if (!inSafeZone) {
				if ((this.currentArea == null || !this.currentArea.contains(localTile)) && !this.STUCK.contains(localTile)) {
					this.handleOutOfArea(localPlayer);
				} else if (this.STUCK.contains(localTile)) {
					wasInFfaArea = false;
					this.sleepWithFatigue(1000, 3000);
					if (Rs2Random.between(0, 100) < 30) {
						this.performAntiban();
					}
					this.clickPortal();
				} else if (this.IN_FFA.contains(localTile)) {
					wasInFfaArea = true;
					this.handleInFFA(localPlayer);
				}
			}
			aiAssistant.onTick();
			if (now >= nextAutoRetaliateCheckMs && !autoRetaliateOffVerified) {
				ensureAutoRetaliateOff();
			}
			dismissRandomEvents();
			handleAttackerRetaliation(localPlayer);
			if (now >= nextNonTargetScanMs) {
				scanNonTargets(localPlayer);
				double scanFatigue = this.getFatigueFactor(now - sessionStartMs);
				nextNonTargetScanMs = now + sessionTracker.getRecommendedScanInterval(scanFatigue);
			}
			nonTargetTracker.tickSave();
			if (now >= nextMiaCheckMs) {
				this.checkMiaTargets(now);
				nextMiaCheckMs = now + MIA_CHECK_INTERVAL_MS;
			}
			miaTracker.tickSave();
			if (playerStats.shouldPeriodicSave()) {
				playerStats.saveTrackerInfo();
			}
			sessionTracker.tickSave();
			if (System.currentTimeMillis() >= nextTrackerInfoSaveMs) {
				this.saveTrackerInfo();
				nextTrackerInfoSaveMs = System.currentTimeMillis() + 60_000L;
			}
			if (now >= nextMindRuneCheckMs) {
				checkMindRunes();
				nextMindRuneCheckMs = now + 10L * 60L * 1000L;
			}
			if (now >= nextMithrilArrowCheckMs) {
				checkMithrilArrows();
				nextMithrilArrowCheckMs = now + MITHRIL_ARROW_CHECK_INTERVAL_MS;
			}
			if (inFfaArena && this.attackEnabled) {
				this.sleepCombat(40, 120);
			} else {
				int delay = (int) Math.max(100, Rs2Random.between(250, 500) * (1.0 - aiAssistant.getPlayerProfiles().size() * 0.001));
				delay = Math.min(delay, 600);
				this.sleepWithFatigue(delay, delay);
			}
		} catch (Throwable ex) {
			if (ex instanceof InterruptedException || (ex.getCause() instanceof InterruptedException)) {
				Thread.currentThread().interrupt();
				this.log("onLoop interrupted");
				throw ex;
			}
			this.log("Error in onLoop: " + ex.getMessage());
			java.io.StringWriter sw = new java.io.StringWriter();
			java.io.PrintWriter pw = new java.io.PrintWriter(sw);
			ex.printStackTrace(pw);
			pw.flush();
			this.log(sw.toString());
			Global.sleep(Rs2Random.between(1000, 2000));
		}
	}

	private void initializeAreaMap() {
		this.areaMap.put("Portal", new WorldArea(3323, 4760, 10, 6, 0));
		this.areaMap.put("Middle", new WorldArea(3324, 4770, 10, 7, 0));
		this.areaMap.put("Hills single", new WorldArea(3328, 4797, 4, 2, 0));
		this.areaMap.put("Lava single", new WorldArea(3313, 4797, 6, 2, 0));
		this.areaMap.put("Pond single", new WorldArea(3343, 4797, 9, 2, 0));
		this.areaMap.put("Hills", new WorldArea(3325, 4805, 10, 10, 0));
		this.areaMap.put("Pond", new WorldArea(3346, 4800, 7, 16, 0));
		this.areaMap.put("Lava", new WorldArea(3313, 4800, 6, 16, 0));
	}

	private void handleAfkBreak() {
		this.status = "Taking human-like AFK break";
		long now = System.currentTimeMillis();
		long runtime = now - this.fatigueStart;
		double fatigueFactor = this.getFatigueFactor(runtime);
		double fatigueMultiplier = 1.0 + fatigueFactor * 0.04;
		long breakDuration = (long) (Rs2Random.between(30000, 220000) * fatigueMultiplier);
		breakDuration = Math.min(breakDuration, 420000L);
		this.log("Starting AFK break for " + (breakDuration / 1000L) + " seconds (fatigue: " + String.format("%.2f", fatigueFactor) + ")");
		long breakEndTime = now + breakDuration;
		while (System.currentTimeMillis() < breakEndTime) {
			int sleepTime = Rs2Random.between(5000, 15000);
			this.sleepWithFatigue(sleepTime, sleepTime + 2000);
			this.status = "AFK break: " + ((breakEndTime - System.currentTimeMillis()) / 1000L) + "s left";
		}
		double recoveryFactor = 0.5 + (fatigueFactor / 20.0) * 0.3;
		this.fatigueStart += (long) (breakDuration * recoveryFactor);
		this.energyBoost = Math.min(2.0, this.energyBoost + fatigueFactor * 0.025);
		this.fatigueSpikeEndTime = 0L;
		this.fatigueSpikeMagnitude = 0.0;
		this.sessionFatiguePeak *= 0.7;
		long nextBreakInMs = (long) (Rs2Random.between(900000, 3600000) / (1.0 + Math.min(fatigueFactor, 12.0) * 0.05));
		this.nextAfkBreakTime = System.currentTimeMillis() + nextBreakInMs;
		sendDiscordEmbed("AFK break finished. Next break at " + new java.util.Date(this.nextAfkBreakTime));
		this.log("AFK break finished. Next break at " + new java.util.Date(this.nextAfkBreakTime));
		this.status = "AFK break finished";
	}

	private void handleOutOfArea(Rs2PlayerModel localPlayer) {
		WorldPoint tile = localPlayer.getWorldLocation();
		if (tile == null) {
			return;
		}
		if (this.currentArea == null) {
			this.status = "No location selected";
			if (this.AT_LOBBY.contains(tile)) {
				if (hasRequiredFfaGearEquipped()) {
					this.startupLoadoutChecked = false;
					this.nextStartupLoadoutCheckMs = 0L;
					return;
				}
				if (this.forcedBreakPending) {
					this.forcedBreakPending = false;
					this.takeForcedBreak();
				} else if (System.currentTimeMillis() >= this.nextAfkBreakTime) {
					this.handleAfkBreak();
				} else {
					this.clickPortal();
				}
			}
		} else if (this.AT_LOBBY.contains(tile)) {
			if (hasRequiredFfaGearEquipped()) {
				this.startupLoadoutChecked = false;
				this.nextStartupLoadoutCheckMs = 0L;
				return;
			}
			if (wasInFfaArea && lastInCombatMs > 0) {
				sessionTracker.recordDeath();
				wasInFfaArea = false;
				lastInCombatMs = 0L;
				this.equipMithrilArrowsFromInventoryIfPresent();
				this.startLobbyMultiDelay();
			}
			if (this.forcedBreakPending) {
				this.forcedBreakPending = false;
				this.takeForcedBreak();
			} else if (System.currentTimeMillis() >= this.nextAfkBreakTime) {
				this.handleAfkBreak();
			} else {
				this.clickPortal();
			}
		} else if (this.SAFE_ZONE.contains(tile)) {
			this.handleSafeZoneEscape(localPlayer);
		} else if (this.isFreeRoamEnabled()) {
			if (!this.FREE_ROAM_AREA.contains(tile) && !this.FREE_ROAM_AREA_2.contains(tile)) {
				this.waitBeforeWalkBack();
				this.antiLure();
			} else if (Rs2Random.between(0, 6) == 1 && !isPlayerInCombat(localPlayer)) {
				this.waitBeforeWalkBack();
				this.antiLure();
			}
		} else {
			this.waitBeforeWalkBack();
			this.antiLure();
		}
	}

	private boolean isAtDesignatedArea(Rs2PlayerModel localPlayer) {
		if (this.hillScanActive) return true;
		if (this.currentArea == null) return true;
		if (localPlayer == null) return true;
		WorldPoint tile = localPlayer.getWorldLocation();
		if (tile == null) return true;
		return this.AT_LOBBY.contains(tile)
				|| this.SAFE_ZONE.contains(tile)
				|| this.STUCK.contains(tile)
				|| this.currentArea.contains(tile);
	}

	private boolean handleSafeZoneEscape(Rs2PlayerModel localPlayer) {
		if (localPlayer == null) {
			return false;
		}
		WorldPoint tile = localPlayer.getWorldLocation();
		if (tile == null || !this.SAFE_ZONE.contains(tile)) {
			if (this.safeZoneEscapeActive) {
				this.safeZoneEscapeActive = false;
				this.resetSafeZoneReturn();
			}
			return false;
		}
		if (lastInCombatMs > 0) {
			sessionTracker.recordTargetRan();
			lastInCombatMs = 0L;
		}
		if (this.currentArea == null) {
			this.status = "Safe zone - no area selected";
			this.sleepWithFatigue(500, 1200);
			return true;
		}
		if (isPlayerInCombat(localPlayer)) {
			this.status = "In combat in safe zone";
			this.sleepWithFatigue(300, 800);
			return true;
		}
		final String areaName = this.getAreaNameFor(this.currentArea);
		if (!this.safeZoneEscapeActive) {
			this.safeZoneEscapeActive = true;
			this.safeZoneReturnAttempts = 0;
			this.safeZoneReturnTarget = this.pickSafeZoneReturnTarget();
			this.status = "Lured into safe zone - walking back to " + areaName;
			this.log(this.status);
			sessionTracker.recordAntiLure();
			sendDiscordEmbed("Dragged into safe zone, walking back to " + areaName);
		}
		if (this.safeZoneReturnTarget == null) {
			this.safeZoneReturnTarget = this.pickSafeZoneReturnTarget();
		}
		final WalkerState state = Rs2Walker.walkStep(this.safeZoneReturnTarget, 1);
		switch (state) {
			case ARRIVED:
				if (this.currentArea.contains(tile)) {
					this.resetSafeZoneReturn();
					this.safeZoneEscapeActive = false;
					this.lastSelectedLocationWalkFinishedAtMs = System.currentTimeMillis();
					this.status = "Back in " + areaName;
					this.log(this.status);
				} else {
					++this.safeZoneReturnAttempts;
					this.safeZoneReturnTarget = this.pickSafeZoneReturnTarget();
				}
				break;
			case UNREACHABLE:
			case EXIT:
				++this.safeZoneReturnAttempts;
				this.safeZoneReturnTarget = this.pickSafeZoneReturnTarget();
				this.log("Safe zone escape could not reach target, retry " + this.safeZoneReturnAttempts);
				break;
			default:
				break;
		}
		if (this.safeZoneReturnAttempts >= MAX_SAFE_ZONE_RETURN_ATTEMPTS) {
			this.safeZoneReturnAttempts = 0;
			this.safeZoneReturnTarget = null;
			final WorldPoint fallback = this.pickSafeZoneReturnTarget();
			if (fallback != null) {
				this.status = "Walking back to " + areaName;
				Rs2Walker.walkTo(fallback, 1);
			}
			Rs2Walker.setTarget(null, "viruz: safe zone escape finished");
		}
		this.sleepWithFatigue(100, 300);
		return true;
	}

	private WorldPoint pickSafeZoneReturnTarget() {
		if (this.currentArea == null) {
			return null;
		}
		for (int attempt = 0; attempt < 10; ++attempt) {
			WorldPoint candidate = randomAreaTile(this.currentArea);
			if (candidate != null && Rs2Walker.isWalkableInCollisionMap(candidate)) {
				return candidate;
			}
		}
		return randomAreaTile(this.currentArea);
	}

	private void resetSafeZoneReturn() {
		this.safeZoneReturnAttempts = 0;
		this.safeZoneReturnTarget = null;
		Rs2Walker.setTarget(null, "viruz: safe zone escape finished");
	}

	private void handleInFFA(Rs2PlayerModel localPlayer) {
		if (!isPlayerInCombat(localPlayer)) {
			if (lastInCombatMs > 0) {
				final long combatEndNow = System.currentTimeMillis();
				if (postCombatPauseUntilMs == 0L) {
					double postCombatFatigue = this.getFatigueFactor(combatEndNow - fatigueStart);
					postCombatPauseUntilMs = combatEndNow + sessionTracker.getRecommendedPostCombatPause(postCombatFatigue);
				}
				if (combatEndNow >= postCombatPauseUntilMs) {
					sessionTracker.recordCombatEnd();
					postCombatPauseUntilMs = 0L;
					if (Rs2Random.between(0, 100) < 25 && !this.hasAttackableTargetNow(localPlayer)) {
						this.postCombatGlance();
					}
				}
			}
		} else {
			lastInCombatMs = System.currentTimeMillis();
			postCombatPauseUntilMs = 0L;
		}
		if (this.isAttackEnabled()) {
			this.status = "Waiting";
			if (!isPlayerInCombat(localPlayer)) {
				final long now = System.currentTimeMillis();
				final long sinceWalk = now - this.lastSelectedLocationWalkFinishedAtMs;
				final boolean justArrived = sinceWalk >= 0L && sinceWalk <= POST_WALK_ATTACK_WINDOW_MS;
				long fatigueR = System.currentTimeMillis() - fatigueStart;
				double fatigueF = this.getFatigueFactor(fatigueR);
				int scanDelay;
				if (justArrived) {
					scanDelay = Rs2Random.between(POST_WALK_ATTACK_SLEEP_MIN_MS, POST_WALK_ATTACK_SLEEP_MAX_MS);
				} else {
					scanDelay = (int) (Rs2Random.between(25, 110) * (1.0 + Math.min(fatigueF * 0.01, 0.2)));
				}
				this.sleepCombat(scanDelay, scanDelay + 25);
				if (!isPlayerInCombat(localPlayer)) {
					sessionTracker.recordScan();
					this.attackingPlayer();
				}
			}
		} else {

			this.status = "Afking";
		}
		if (this.isPrayerOffEnabled() && !isPlayerInCombat(localPlayer)) {
			this.turnPrayersOff();
		}
		final WorldPoint localLoc = getLocalPlayerLocation();
		final boolean localInSpecialArea = localLoc == null
				|| this.AT_LOBBY.contains(localLoc)
				|| this.SAFE_ZONE.contains(localLoc)
				|| this.STUCK.contains(localLoc);
		if (!this.isQuickprayersEnabled() && this.isSwitchPrayersEnabled() && isPlayerInCombat(localPlayer)
				&& !localInSpecialArea) {
			this.checkPrayers();
		}
		if (this.isProtectBluePhatsEnabled() && !localInSpecialArea) {
			Player attacker = findAttackerOfBluePhat(localPlayer, localLoc);
			if (attacker != null && !isPlayerInCombat(localPlayer)) {
				this.status = "Protecting BluePhat from " + attacker.getName();
				Rectangle clickbox = getActorClickbox(attacker);
				if (clickbox != null) {
					net.runelite.api.Point clickPoint = Rs2UiHelper.getClickingPoint(clickbox, true);
					naturalMouseMovement(clickPoint.getX(), clickPoint.getY());
				}
				this.sleepCombat(40, 110);
				if (rightClickInteract(attacker)) {
					this.log("Attacking " + attacker.getName() + " (attacking a BluePhat)");
					sendDiscordEmbed("Protecting BluePhat - attacking " + attacker.getName());
				}
			}
		}
		if (this.isReportEnabled() && this.currentArea != null && this.currentArea.contains(localPlayer.getWorldLocation())) {
			this.handleReporting();
		}
		this.checkAttackStyleSwitch();
	}

	private void handleReporting() {
		final long now = System.currentTimeMillis();
		if (now < nextReportAttemptAtMs) {
			return;
		}
		nextReportAttemptAtMs = now + Rs2Random.between(
				(int) REPORT_ATTEMPT_MIN_INTERVAL_MS,
				(int) REPORT_ATTEMPT_MAX_INTERVAL_MS
		);
		final Rs2PlayerModel local = Rs2Player.getLocalPlayer();
		if (local == null || local.getWorldLocation() == null) {
			return;
		}
		if (isPlayerInCombat(local) || isPlayerMoving(local)) {
			return;
		}
		if (now >= nextReportListReloadAtMs) {
			this.loadList();
			nextReportListReloadAtMs = now + REPORT_LIST_RELOAD_MIN_INTERVAL_MS;
		}
		if (this.targets.isEmpty()) {
			this.sleepWithFatigue(250, 600);
			return;
		}
		final Rs2PlayerModel target = this.findReportTarget();
		if (target == null || target.getName() == null || target.getWorldLocation() == null) {
			this.sleepWithFatigue(250, 800);
			return;
		}
		WorldPoint localLoc = local.getWorldLocation();
		if (localLoc.distanceTo(target.getWorldLocation()) > MAX_TARGET_DISTANCE) {
			this.status = "Report target too far";
			this.sleepWithFatigue(250, 800);
			return;
		}
		if (Rs2Widget.getWidget(REPORT_WIDGET_PARENT) != null) {
			this.log("Report widget already open; skipping new report attempt.");
			return;
		}
		this.status = "Attempting report";
		this.log("Attempting to report: " + target.getName());
		final boolean menuClicked = rightClickReport(target);
		if (!menuClicked) {
			this.log("Could not open report option for " + target.getName());
			return;
		}
		this.sleepWithFatigue(120, 350);
		final boolean appeared = Global.sleepUntil(
				() -> Rs2Widget.getWidget(REPORT_WIDGET_PARENT) != null,
				3000
		);
		if (!appeared) {
			this.log("Report widget did not appear for " + target.getName());
			return;
		}
		final Widget reasonParent = Rs2Widget.getWidget(REPORT_WIDGET_PARENT, REASON_PARENT_CHILD_INDEX);
		if (reasonParent == null) {
			this.log("Couldn't find report reason container (widget indices may have changed).");
			return;
		}
		final Widget macroReason = reasonParent.getChild(MACRO_REASON_CHILD_INDEX);
		if (macroReason == null) {
			this.log("Couldn't find macro reason option (widget indices may have changed).");
			return;
		}
		this.sleepWithFatigue(90, 220);
		if (!clickWidget(macroReason)) {
			this.log("Failed to select macro reason for " + target.getName());
			return;
		}
		Global.sleepUntil(() -> Rs2Widget.getWidget(REPORT_WIDGET_PARENT) == null, 1500);
		this.status = "Report submitted";
		sessionTracker.recordReport();
		this.log("Submitted report for " + target.getName() + ". Cooldown " + POST_REPORT_COOLDOWN_MS + "ms.");
		sendDiscordEmbed("reported " + target.getName());
		Global.sleep((int) POST_REPORT_COOLDOWN_MS);
	}

	private Rs2PlayerModel closestPlayer(Predicate<Rs2PlayerModel> predicate) {
		final WorldPoint localLoc = getLocalPlayerLocation();
		return getPlayers(predicate).min(Comparator.comparingDouble(p -> {
			WorldPoint loc = p.getWorldLocation();
			if (loc == null || localLoc == null) return Double.MAX_VALUE;
			return loc.distanceTo(localLoc);
		})).orElse(null);
	}

	private boolean isPlayerOnScreen(Actor p) {
		if (p == null || p.getWorldLocation() == null) return false;
		return Microbot.getClientThread().runOnClientThreadOptional(() -> {
			LocalPoint lp = LocalPoint.fromWorld(Microbot.getClient().getTopLevelWorldView(), p.getWorldLocation());
			return lp != null && Rs2Camera.isTileOnScreen(lp);
		}).orElse(Boolean.FALSE);
	}

	private Rs2PlayerModel findReportTarget() {
		final Rs2PlayerModel local = Rs2Player.getLocalPlayer();
		final String localName = local != null && local.getName() != null ? local.getName() : "";
		final WorldPoint localLoc = local != null ? local.getWorldLocation() : null;

		Rs2PlayerModel target = closestPlayer(p ->
				p != null
						&& p.getName() != null
						&& !p.getName().equalsIgnoreCase(localName)
						&& isPlayerOnScreen(p)
						&& localLoc != null
						&& p.getWorldLocation() != null
						&& p.getWorldLocation().distanceTo(localLoc) <= MAX_TARGET_DISTANCE
						&& this.IN_FFA.contains(p.getWorldLocation())
						&& this.targets.contains(p.getName().toLowerCase(Locale.ROOT))
						&& !isMiaSuspended(p.getName()));

		if (target != null) {
			this.ffaScanMisses = 0;
		} else {
			++this.ffaScanMisses;
			if (this.ffaScanMisses >= MAX_FAILS) {
				target = closestPlayer(p ->
						p != null
								&& p.getName() != null
								&& !p.getName().equalsIgnoreCase(localName)
								&& isPlayerOnScreen(p)
								&& localLoc != null
								&& p.getWorldLocation() != null
								&& p.getWorldLocation().distanceTo(localLoc) <= MAX_TARGET_DISTANCE
								&& this.targets.contains(p.getName().toLowerCase(Locale.ROOT))
								&& !isMiaSuspended(p.getName()));

				if (target != null) {
					this.log("No FFA target after " + MAX_FAILS + " scans. Reporting outside FFA: " + target.getName());
				}
			}
		}
		return target;
	}

	private Rectangle getActorClickbox(Actor actor) {
		if (actor == null) return null;
		return Microbot.getClientThread().runOnClientThreadOptional(() -> Rs2UiHelper.getActorClickbox(actor)).orElse(null);
	}

	private boolean rightClickReport(Player target) {
		Rectangle clickbox = getActorClickbox(target);
		if (clickbox == null) return false;
		net.runelite.api.Point clickPoint = Rs2UiHelper.getClickingPoint(clickbox, true);
		Microbot.getMouse().click(clickPoint, true);
		Global.sleep(60, 160);
		return Microbot.getClientThread().runOnClientThreadOptional(() -> {
			MenuEntry[] entries = Microbot.getClient().getMenu().getMenuEntries();
			for (MenuEntry entry : entries) {
				if (entry.getOption() == null || !entry.getOption().equalsIgnoreCase("Report")) continue;
				NewMenuEntry nme = new NewMenuEntry(entry.getOption(), entry.getTarget(),
						entry.getIdentifier(), entry.getType(), entry.getParam0(), entry.getParam1(), false);
				Microbot.doInvoke(nme, clickbox);
				return true;
			}
			return false;
		}).orElse(false);
	}

	private boolean clickWidget(Widget widget) {
		if (widget == null) return false;
		return Microbot.getClientThread().runOnClientThreadOptional(() -> {
			if (widget.isHidden() || widget.getBounds() == null) return false;
			Rectangle bounds = widget.getBounds();
			if (bounds.width <= 0 || bounds.height <= 0) return false;
			Microbot.getMouse().click(Rs2UiHelper.getClickingPoint(bounds, true));
			return true;
		}).orElse(false);
	}

	private final HumanBehavior humanBehavior = new HumanBehavior();

	private void naturalMouseMovement(int targetX, int targetY) { humanBehavior.naturalMouseMovement(targetX, targetY); }

	private boolean microMissclick() { return humanBehavior.microMissclick(); }

	private void occasionalMisclick(double fatigueFactor) { humanBehavior.occasionalMisclick(200, 150, fatigueFactor); }

	private Point applyNaturalClickVariation(Point target) { return humanBehavior.applyNaturalClickVariation(target); }

	private long getNaturalAttackDelay() { return humanBehavior.getNaturalAttackDelay(); }

	private void resetSession() { humanBehavior.resetSession(); }

	private int getHumanReactionTime(HumanBehavior.ReactionContext context) { return humanBehavior.getHumanReactionTime(context); }

	private void onAction() {
		humanBehavior.onAction();
		++this.actionsSinceBreak;
	}

	private boolean simulateHumanError() { return humanBehavior.simulateHumanError(0.02); }

	private int getCurrentFatigueLevel() { return humanBehavior.getCurrentFatigueLevel(); }

	private HumanBehavior.AntiBanSuggestion getContextualAntiBanAction(double fatigueFactor) { return humanBehavior.getContextualAntiBanAction(fatigueFactor); }

	private boolean isDistracted() { return humanBehavior.isDistracted(); }

	private void handleDistraction(boolean combatArea) { humanBehavior.handleDistraction(combatArea); }

	private boolean shouldLookAround() { return humanBehavior.shouldLookAround(); }

	private void lookAround() { humanBehavior.lookAround(); }

	private void naturalIdle() { humanBehavior.naturalIdle(); }

	private boolean shouldHesitate() { return humanBehavior.shouldHesitate(); }

	private int addHesitationDelay() { return humanBehavior.addHesitationDelay(); }

	private boolean isAttacking() { return this.isAttacking; }

	private void setAttacking(boolean attacking) { this.isAttacking = attacking; }

	private boolean isPlayerInCombat(Rs2PlayerModel playerModel) {
		if (playerModel == null) return false;
		return playerModel.getInteracting() != null;
	}

	private boolean isPlayerMoving(Rs2PlayerModel playerModel) {
		return Rs2Player.isMoving(playerModel);
	}

	private boolean playerExists(Actor actor) {
		if (actor == null) return false;
		if (actor instanceof Rs2PlayerModel) {
			return ((Rs2PlayerModel) actor).getPlayer() != null;
		}
		return Microbot.getClientThread().runOnClientThreadOptional(() -> actor.getWorldLocation() != null).orElse(false);
	}

	private double distanceBetween(Rs2PlayerModel a, Rs2PlayerModel b) {
		if (a == null || b == null) return Double.MAX_VALUE;
		try {
			WorldPoint la = getLocalPlayerLocation();
			WorldPoint lb = b.getWorldLocation();
			if (la == null || lb == null) return Double.MAX_VALUE;
			return Math.hypot(la.getX() - lb.getX(), la.getY() - lb.getY());
		} catch (RuntimeException e) {
			return Double.MAX_VALUE;
		}
	}

	private Actor getInteractingWithMe() {
		Rs2PlayerModel local = Rs2Player.getLocalPlayer();
		if (local == null) return null;
		return local.getInteracting();
	}

	private boolean notInteractingWith(String name) {
		if (name == null) return true;
		Actor interacting = getInteractingWithMe();
		if (interacting == null) return true;
		String interactingName = interacting.getName();
		return interactingName == null || !normalizeActorName(interactingName).equals(normalizeActorName(name));
	}

	private int getAnimationOf(Actor actor) {
		if (actor == null) return -1;
		return Microbot.getClientThread().runOnClientThreadOptional(actor::getAnimation).orElse(-1);
	}

	private Point getClickablePoint(Actor actor) {
		Rectangle clickbox = getActorClickbox(actor);
		if (clickbox == null) return null;
		net.runelite.api.Point rp = Rs2UiHelper.getClickingPoint(clickbox, true);
		return new Point(rp.getX(), rp.getY());
	}

	private int getCameraYawDegrees() {
		return normalizeYaw(Rs2Camera.getAngle());
	}

	private void rotateCameraTo(int yawDegrees, int pitch) {
		int yawUnits = (int) Math.round(normalizeYaw(yawDegrees) * (2048 / 360.0)) % 2048;
		int clampedPitch = Math.max(128, Math.min(383, pitch));
		Rs2Camera.setYawInstant(yawUnits);
		Rs2Camera.setPitchInstant(clampedPitch);
	}

	private int getYawToFace(WorldPoint target) {
		WorldPoint current = getLocalPlayerLocation();
		if (current == null || target == null) return getCameraYawDegrees();
		// Matches Rs2Camera.getTileAngle(): camera yaw needed to look toward the target tile.
		double angleToTarget = Math.toDegrees(Math.atan2(
				target.getY() - current.getY(), target.getX() - current.getX()));
		return normalizeYaw((int) Math.round(angleToTarget) - 90);
	}

	private int getPitchForTile(Actor target) {
		WorldPoint local = getLocalPlayerLocation();
		WorldPoint tile = target == null ? null : target.getWorldLocation();
		if (local == null || tile == null) return 383;
		int dist = local.distanceTo(tile);
		if (dist <= 2) return 383;
		if (dist <= 6) return 255;
		return 128;
	}

	private WorldPoint randomAreaTile(WorldArea area) {
		if (area == null) return null;
		int x = area.getX() + ThreadLocalRandom.current().nextInt(area.getWidth());
		int y = area.getY() + ThreadLocalRandom.current().nextInt(area.getHeight());
		return new WorldPoint(x, y, area.getPlane());
	}

	private String getAreaNameFor(WorldArea area) {
		for (Map.Entry<String, WorldArea> entry : this.areaMap.entrySet()) {
			if (entry.getValue().equals(area)) {
				return entry.getKey();
			}
		}
		return "";
	}

	private void attackingPlayer() {
		if (this.isAttacking()) {
			return;
		}
		final long now = System.currentTimeMillis();
		if (now < this.noValidTargetCooldownUntilMs) {
			this.status = "Waiting for targets to finish combat";
			return;
		}
		this.setAttacking(true);
		try {
			Rs2PlayerModel localPlayer = Rs2Player.getLocalPlayer();
			if (!playerExists(localPlayer)) {
				this.status = "Local player not ready";
				return;
			}
			if (isPlayerInCombat(localPlayer)) {
				this.status = "Already engaged";
				return;
			}
			Set<String> activeAttackTargets = getActiveAttackTargets();
			Set<String> activeFocusNames = getActiveFocusNames();
			if (activeAttackTargets.isEmpty() && activeFocusNames.isEmpty()) {
				this.status = "Attack list empty";
				return;
			}
			String localName = localPlayer.getName() == null ? "" : localPlayer.getName().toLowerCase(Locale.ROOT).trim();
			WorldPoint localTile = localPlayer.getWorldLocation();
			if (localTile == null) {
				this.status = "Local tile not ready";
				return;
			}
			boolean localInMulti = this.AT_MULTI.contains(localTile);
			boolean localInSafeZone = this.SAFE_ZONE.contains(localTile);
			targetCooldownUntilMs.entrySet().removeIf(e -> now >= e.getValue());

			Set<String> activeFocus = getActiveFocusNames();
			List<Rs2PlayerModel> candidateModels;
			if (!activeFocus.isEmpty()) {
				candidateModels = getPlayers(p ->
						this.isEligibleFocusTarget(p, localPlayer, localName, localTile)
								&& this.isTargetAttackableNow(p, localName, localInSafeZone)
								&& activeFocus.contains(normalizeActorName(p.getName()))
								&& isTargetOnCooldown(p.getName()))
						.collect(Collectors.toList());
			} else {
				candidateModels = getPlayers(p ->
						this.isTargetValid(p, localPlayer, localName, localTile, localInSafeZone)
								&& isTargetOnCooldown(p.getName()))
						.collect(Collectors.toList());
			}

			long fatigueRuntime = System.currentTimeMillis() - fatigueStart;
			double fatigueFactor = this.getFatigueFactor(fatigueRuntime);

			Rs2PlayerModel target = null;
			if (!activeFocus.isEmpty()) {
				target = candidateModels.stream()
						.filter(p -> p.getName() != null && activeFocus.contains(normalizeActorName(p.getName())))
						.findFirst().orElse(null);
				if (target != null) {
					this.status = "Focusing " + target.getName();
				}
			}
			if (target == null) {
				List<Rs2PlayerModel> nsCandidates = activeFocus.isEmpty() ? candidateModels
						: getPlayers(p -> this.isTargetValid(p, localPlayer, localName, localTile, localInSafeZone)
								&& isTargetOnCooldown(p.getName())).collect(Collectors.toList());
				List<Player> nsCandidatePlayers = new ArrayList<>(nsCandidates);
				Player best = aiAssistant.selectBestTarget(nsCandidatePlayers, localPlayer, activeAttackTargets, localInMulti, fatigueFactor);
				if (best != null) {
					target = new Rs2PlayerModel(best);
				} else if (!nsCandidates.isEmpty()) {
					target = nsCandidates.get(ThreadLocalRandom.current().nextInt(nsCandidates.size()));
				}
			}

			if (target == null && !candidateModels.isEmpty()) {
				target = candidateModels.get(ThreadLocalRandom.current().nextInt(candidateModels.size()));
			}

			if (target == null) {
				boolean waitingOnInCombat = hasWaitingInCombatTarget(localPlayer, localName, localTile);
				this.status = waitingOnInCombat
						? "Waiting for in-combat target to finish"
						: "No valid targets found";
				long fatigueR = now - fatigueStart;
				double fatigueF = this.getFatigueFactor(fatigueR);
				long cooldown = Rs2Random.between(200, 450);
				cooldown = (long) (cooldown * (1.0 + Math.min(fatigueF * 0.01, 0.2)));
				this.noValidTargetCooldownUntilMs = now + cooldown;
				return;
			}

			this.noValidTargetCooldownUntilMs = 0L;

			if (!playerExists(target)) {
				this.status = "Target disappeared";
				return;
			}

			if (isTargetWearingBluePartyhat(target)) {
				handleBluePhatDetection(target);
				this.status = "BluePhat detected, finding new target";
				return;
			}
			{
				String tn = (target.getName() == null) ? "" : target.getName().toLowerCase(Locale.ROOT).trim();
				if (!tn.isEmpty() && clanMembers.contains(tn)) {
					this.status = "Target is a clan member, skipping";
					return;
				}
			}
			final String targetName = (target.getName() == null) ? "" : target.getName().toLowerCase(Locale.ROOT).trim();
			if (this.isDragModeEligible(target, localTile)) {
				this.beginDragMode(target, localTile);
				return;
			}
			if (!localInSafeZone && isLureBot(target.getName()) && !noDragEnabled) {
				lureDragToSafe(target, localPlayer);
				return;
			}
			if (!localInSafeZone && lureMultiEnabled && !isLureBot(target.getName())) {
				lureDragToHills(target, localPlayer);
				return;
			}
			long adaptiveCooldown = (long) (MIN_ATTACK_ATTEMPT_INTERVAL_MS * (getAdaptiveThreshold() / 5000.0));
			adaptiveCooldown = Math.max(400, Math.min(adaptiveCooldown, 5000));
			if (now - lastAttackAttemptAtMs < adaptiveCooldown) {
				this.status = "Attack cooldown";
				return;
			}
			if (!targetName.isEmpty()
					&& targetName.equals(lastAttackTargetName)
					&& now - lastSameTargetAttemptAtMs < SAME_TARGET_COOLDOWN_MS) {
				this.status = "Same target cooldown";
				return;
			}
			if (this.walkToTargetEnabled) {
				boolean reached = this.approachTargetIfNeeded(localPlayer, target);
				if (!reached) {
					this.log("Failed to reach target");
					this.status = "Failed to reach target";
					return;
				}
				this.status = "Approached target";
			}
			lastAttackAttemptAtMs = now;
			lastAttackTargetName = targetName.isEmpty() ? null : targetName;
			lastSameTargetAttemptAtMs = now;

			long fatigueRuntime2 = now - fatigueStart;
			double fatigueFactor2 = this.getFatigueFactor(fatigueRuntime2);
			long reactionMs = aiAssistant.calculateHumanReactionDelay(fatigueFactor2, true);
			if (reactionMs > 30) {
				this.sleepCombat((int) Math.min(reactionMs, 140), (int) Math.min(reactionMs + 50, 220));
			}

			if (this.shouldHesitate()) {
				this.status = "Hesitating...";
				int hesitation = this.addHesitationDelay();
				this.sleepCombat(Math.min(hesitation / 2, 220), Math.min(hesitation, 450));
			}

			long attackReaction = getNaturalAttackDelay();
			this.sleepCombat((int) attackReaction, (int) (attackReaction + 50));

			if (!this.isTargetAttackableNow(target, localName, localInSafeZone)) {
				this.status = "Target entered safe zone or is already fighting - scanning for next target";
				return;
			}

			boolean interacted = false;
			if (playerExists(target) && distanceBetween(localPlayer, target) <= MAX_TARGET_DISTANCE) {
				boolean onScreen = isPlayerOnScreen(target);
				boolean nearby = distanceBetween(localPlayer, target) <= 5.0;
				if (!onScreen && !nearby) {
					onScreen = this.rotateCameraToFace(target);
				}
				if (onScreen || nearby) {
					interacted = rightClickInteract(target);
					if (interacted) {
						this.lastSelfInitiatedAttackKey = normalizeActorName(target.getName());
						this.lastSelfInitiatedAttackMs = System.currentTimeMillis();
					}
				}
			}
			boolean attacked = interacted && !targetName.isEmpty()
					&& Global.sleepUntil(() -> !notInteractingWith(targetName), 1200);
			if (attacked) {
				this.status = "Attacking " + target.getName();
				this.log(this.status);
				sendDiscordEmbed("Attacking " + target.getName());
				recordTargetCooldown(target.getName());
				sessionTracker.recordAttack();
				playerStats.recordAttack(target.getName());
				recordMiaEngagement(target.getName(), target, localPlayer, System.currentTimeMillis());
				int timeout = Rs2Random.between(1200, 3000);
				for (int elapsed = 0; !isPlayerInCombat(localPlayer) && elapsed < timeout; elapsed += Rs2Random.between(50, 150)) {
					this.sleepCombat(20, 45);
				}
				Actor interacting = getInteractingWithMe();
				boolean foughtBack = interacting instanceof Player
						&& interacting.getName() != null
						&& targetName.equals(interacting.getName().toLowerCase(Locale.ROOT).trim());
				if (foughtBack) sessionTracker.recordTargetFoughtBack();
				String[] gear = aiAssistant.generateWeaponList(target);
				aiAssistant.learnFromEncounter(target.getName(), target.getCombatLevel(), gear, 99, foughtBack, false, true);
				if (!playerExists(target)) sessionTracker.recordSuccessfulHit();
			} else if (interacted) {
				this.status = "Attack did not land on " + target.getName();
			} else {
				this.status = "Couldn't attack target";
			}
		} finally {
			this.setAttacking(false);
		}
	}

	private boolean rotateCameraToFace(Actor target) {
		if (!playerExists(target)) return false;
		if (isPlayerOnScreen(target)) return true;
		WorldPoint targetTile = target.getWorldLocation();
		if (targetTile == null) return false;
		int desiredYaw = getYawToFace(targetTile);
		int desiredPitch = Math.max(128, Math.min(383, this.getPitchForTile(target)));
		this.status = "Rotating camera to " + target.getName();
		rotateCameraTo(desiredYaw, desiredPitch);
		this.sleepCombat(350, 550);
		return isPlayerOnScreen(target);
	}

	private void panCameraForDragMode(Actor target, WorldPoint targetTile) {
		long now = System.currentTimeMillis();
		if (now < this.dragCameraPanAtMs) return;
		this.dragCameraPanAtMs = now + Rs2Random.between(700, 1000);
		if (targetTile == null) return;
		int baseYaw = getYawToFace(targetTile);
		// First try one clean turn toward the target. If that does not reveal it, sweep calmly
		// in a single direction instead of oscillating left/right on every drag tick.
		int yaw = this.dragCameraPanStep == 0
				? baseYaw
				: normalizeYaw(baseYaw + this.dragCameraPanStep * 45);
		this.dragCameraPanStep = (this.dragCameraPanStep + 1) % 8;
		int pitch = Math.max(128, Math.min(383, this.getPitchForTile(target)));
		this.status = "Drag-Mode: panning camera for " + (target == null ? "target" : target.getName());
		rotateCameraTo(yaw, pitch);
	}

	private int normalizeYaw(int yaw) {
		return ((yaw % 360) + 360) % 360;
	}

	private void trackRepeatAttackerAutoNsList(Rs2PlayerModel localPlayer, long now) {
		if (!isPlayerInCombat(localPlayer)) {
			return;
		}
		Actor interacting = getInteractingWithMe();
		if (!(interacting instanceof Player)) {
			return;
		}
		Rs2PlayerModel attacker = new Rs2PlayerModel((Player) interacting);
		if (!playerExists(attacker)) {
			return;
		}
		if (attacker.getCombatLevel() < MIN_AUTO_ADD_ATTACKER_LEVEL) {
			return;
		}
		String attackerName = attacker.getName();
		if (attackerName == null) {
			return;
		}
		final String attackerKey = attackerName.toLowerCase(Locale.ROOT).trim();
		if (attackerKey.isEmpty()) {
			return;
		}
		String localName = localPlayer.getName() == null ? "" : localPlayer.getName().toLowerCase(Locale.ROOT).trim();
		if (!localName.isEmpty() && attackerKey.equals(localName)) {
			return;
		}
		recordMiaEngagement(attackerName, attacker, localPlayer, now);
		int animation = getAnimationOf(attacker);
		boolean isAttackAnimation =
				this.isMeleeAttack(animation) || this.isRangeAttack(animation) || this.isMagicAttack(animation);
		if (isAttackAnimation) {
			aiAssistant.learnAnimationPattern(attackerName, animation, now);
		}
		boolean theyRan = !isPlayerInCombat(localPlayer);
		aiAssistant.recordAttackedBy(attackerName, theyRan);
		if (!isAttackAnimation) {
			return;
		}
		Integer lastAnim = this.attackerAutoNsAddLastAttackAnim.get(attackerKey);
		long lastEventAt = this.attackerAutoNsAddLastEventAtMs.getOrDefault(attackerKey, 0L);
		boolean animChanged = lastAnim == null || lastAnim != animation;
		boolean enoughTimePassed = now - lastEventAt >= AUTO_NS_ADD_MIN_EVENT_INTERVAL_MS;
		if (!animChanged && !enoughTimePassed) {
			return;
		}
		int newCount = this.attackerAutoNsAddCounts.getOrDefault(attackerKey, 0) + 1;
		this.attackerAutoNsAddCounts.put(attackerKey, newCount);
		this.attackerAutoNsAddLastEventAtMs.put(attackerKey, now);
		this.attackerAutoNsAddLastAttackAnim.put(attackerKey, animation);
		if (newCount > AUTO_NS_ADD_ATTACKS_THRESHOLD && !this.attackSet.contains(attackerKey)) {
			if (isTargetWearingBluePartyhat(attacker)) {
				handleBluePhatDetection(attacker);
				this.attackerAutoNsAddCounts.remove(attackerKey);
				this.attackerAutoNsAddLastEventAtMs.remove(attackerKey);
				this.attackerAutoNsAddLastAttackAnim.remove(attackerKey);
				return;
			}
			if (clanMembers.contains(attackerKey)) {
				this.attackerAutoNsAddCounts.remove(attackerKey);
				this.attackerAutoNsAddLastEventAtMs.remove(attackerKey);
				this.attackerAutoNsAddLastAttackAnim.remove(attackerKey);
				return;
			}
			int combatLevel = attacker.getCombatLevel();
			if (combatLevel < MIN_AUTO_ADD_ATTACKER_LEVEL) {
				return;
			}
			this.log("Auto-adding attacker to nslist.txt after " + newCount + " attacks: " + attackerName);
			sendDiscordEmbed("Auto-adding attacker to nslist.txt after " + newCount + " attacks: " + attackerName);
			this.addNameToList(attackerName);
			this.attackerAutoNsAddCounts.remove(attackerKey);
			this.attackerAutoNsAddLastEventAtMs.remove(attackerKey);
			this.attackerAutoNsAddLastAttackAnim.remove(attackerKey);
		}
	}

	private boolean rightClickInteract(Actor target) {
		if (target == null) return false;
		if (this.microMissclick()) {
			this.sleepCombat(70, 180);
			return false;
		}
		long fatigueR = System.currentTimeMillis() - fatigueStart;
		double fatigueF = this.getFatigueFactor(fatigueR);
		occasionalMisclick(fatigueF * 0.5);
		Point clickPoint = getClickablePoint(target);
		if (clickPoint == null) return false;
		clickPoint = applyNaturalClickVariation(clickPoint);

		if (ThreadLocalRandom.current().nextDouble() < 0.015 + fatigueF * 0.001) {
			int overshootX = clickPoint.x + Rs2Random.between(-20, 20);
			int overshootY = clickPoint.y + Rs2Random.between(-12, 12);
			naturalMouseMovement(
					Math.max(0, Math.min(765, overshootX)),
					Math.max(0, Math.min(503, overshootY))
			);
			this.sleepCombat(35, 110);
		}

		naturalMouseMovement(clickPoint.x, clickPoint.y);
		this.sleepCombat(20, 75);

		if (ThreadLocalRandom.current().nextDouble() < 0.015 + fatigueF * 0.001) {
			this.sleepCombat(40, 130);
		}

		Rs2PlayerModel rpm = (target instanceof Rs2PlayerModel) ? (Rs2PlayerModel) target : new Rs2PlayerModel((Player) target);
		return Rs2Player.attack(rpm);
	}

	private Rs2PlayerModel findAttackerOfBluePhat(Rs2PlayerModel localPlayer, WorldPoint localLoc) {
		if (!playerExists(localPlayer) || this.bluePhatNames.isEmpty()) return null;
		if (localLoc == null) return null;
		final String localName = normalizeActorName(localPlayer.getName());

		Rs2PlayerModel best = null;
		double bestDistance = Double.MAX_VALUE;
		try {
			for (Rs2PlayerModel p : getPlayers(Objects::nonNull).collect(Collectors.toList())) {
				if (!playerExists(p)) continue;
				String name = p.getName();
				if (name == null) continue;
				String key = name.toLowerCase(Locale.ROOT).trim();
				if (key.isEmpty() || key.equals(localName)) continue;
				WorldPoint loc = p.getWorldLocation();
				if (loc == null || !this.IN_FFA.contains(loc)) continue;
				double distance = localLoc.distanceTo(loc);
				if (distance > MAX_TARGET_DISTANCE || distance >= bestDistance) continue;
				if (!isAttackerOfBluePhat(p, key)) continue;
				best = p;
				bestDistance = distance;
			}
		} catch (RuntimeException e) {
			return best;
		}
		return best;
	}

	private boolean isAttackerOfBluePhat(Rs2PlayerModel p, String attackerName) {
		if (!playerExists(p)) return false;
		if (attackerName == null || attackerName.isEmpty()) return false;
		if (this.protectBluePhatsEnabled && this.bluePhatNames.contains(attackerName)) {
			return false;
		}
		Actor interacting = p.getInteracting();
		if (!(interacting instanceof Player)) return false;
		String targetName = interacting.getName();
		return targetName != null
				&& this.bluePhatNames.contains(targetName.toLowerCase(Locale.ROOT).trim());
	}

	private boolean isLureBot(String name) {
		if (name == null) return false;
		String key = name.toLowerCase(Locale.ROOT).trim();
		if (lureDragSet.contains(key)) return true;
		return aiAssistant.isLikelyLureBot(key);
	}

	private boolean isStaffOfAirOnly(Rs2PlayerModel target) {
		if (!playerExists(target)) return false;
		try {
			Map<KitType, String> equipment = Rs2Player.getPlayerEquipmentNames(target);
			if (equipment == null) return false;
			int equippedCount = 0;
			boolean hasStaffOfAir = false;
			for (String name : equipment.values()) {
				if (name != null && !name.isEmpty()) {
					equippedCount++;
					if (name.equalsIgnoreCase(STAFF_OF_AIR)) {
						hasStaffOfAir = true;
					}
				}
			}
			return equippedCount == 1 && hasStaffOfAir;
		} catch (Exception e) {
			return false;
		}
	}

	private void checkMindRunes() {
		if (!Microbot.isLoggedIn()) return;
		Rs2ItemModel weapon = Rs2Equipment.get(EquipmentInventorySlot.WEAPON);
		if (weapon == null || weapon.getName() == null || !weapon.getName().equalsIgnoreCase(STAFF_OF_AIR)) {
			return;
		}
		if (!isUsingMagicAttackStyle()) {
			return;
		}
		int mindRuneCount = getMindRuneCount();
		if (mindRuneCount >= LOW_MIND_RUNE_THRESHOLD) {
			return;
		}
		if (!isAtClanWars()) {
			return;
		}

		this.status = "Checking bank for mind runes";
		this.log("Mind runes low (" + mindRuneCount + " < " + LOW_MIND_RUNE_THRESHOLD + ") - checking bank before restock");
		if (tryWithdrawMindRunesFromBank()) {
			return;
		}

		DiscordWebhook2.sendMessage("@Viruz, mind runes are running low (" + mindRuneCount + ") and bank has <= " + BANK_MIND_RUNE_WITHDRAW_MIN);
		this.status = "Restocking mind runes via self-sufficient startup";
		this.log("Mind runes low at Clan Wars and bank has <= " + BANK_MIND_RUNE_WITHDRAW_MIN + " - home teleporting to Lumbridge to farm air talismans");
		this.selfSufficientStartup.beginRuneRestock();
		this.selfSufficientStartupDecided = true;
		this.selfSufficientStartupDone = false;
		this.status = "Self-sufficient startup: " + this.selfSufficientStartup.phase;
	}

	private void checkMithrilArrows() {
		if (!Microbot.isLoggedIn()) return;
		if (!isRangedWeaponEquipped()) return;
		int arrows = mithrilArrowCount();
		if (arrows >= LOW_MITHRIL_ARROW_THRESHOLD) return;
		if (!isAtClanWars()) return;

		this.status = "Checking bank for mithril arrows";
		this.log("Mithril arrows low (" + arrows + " < " + LOW_MITHRIL_ARROW_THRESHOLD + ") - checking bank before restock");
		if (tryWithdrawMithrilArrowsFromBank()) {
			return;
		}

		DiscordWebhook2.sendMessage("@Viruz, mithril arrows are running low (" + arrows + ") and bank has <= " + BANK_MITHRIL_ARROW_WITHDRAW_MIN);
		this.status = "Restocking mithril arrows via self-sufficient startup";
		this.log("Mithril arrows low (" + arrows + ") at Clan Wars and bank has <= " + BANK_MITHRIL_ARROW_WITHDRAW_MIN + " - restocking and returning to Clan Wars");
		this.selfSufficientStartup.reset();
		this.selfSufficientStartup.beginAmmoRestock();
		this.selfSufficientStartupDecided = true;
		this.selfSufficientStartupDone = false;
		this.status = "Self-sufficient startup: " + this.selfSufficientStartup.phase;
	}

	private boolean tryWithdrawMindRunesFromBank() {
		if (openBankForSupplyCheck()) {
			this.log("Could not open bank for mind rune check - will restock");
			return false;
		}
		try {
			int bankMindRunes = Rs2Bank.count("Mind rune");
			this.log("Bank mind rune count: " + bankMindRunes);
			if (bankMindRunes <= BANK_MIND_RUNE_WITHDRAW_MIN) {
				return false;
			}
			int current = getMindRuneCount();
			int toWithdraw = Math.max(0, RESTOCK_MIND_RUNE_TARGET - current);
			if (toWithdraw == 0) {
				return true;
			}
			boolean withdrawn = Rs2Bank.withdrawX("Mind rune", toWithdraw);
			if (!withdrawn) {
				withdrawn = Rs2Bank.withdrawAll("Mind rune");
			}
			Global.sleepUntil(() -> getMindRuneCount() > current, 3000);
			int after = getMindRuneCount();
			this.log("Withdrew mind runes from bank (before=" + current + ", after=" + after + ", bankHad=" + bankMindRunes + ", withdrew=" + withdrawn + ")");
			return after > current;
		} finally {
			closeBankIfOpen();
		}
	}

	private boolean tryWithdrawMithrilArrowsFromBank() {
		if (openBankForSupplyCheck()) {
			this.log("Could not open bank for mithril arrow check - will restock");
			return false;
		}
		try {
			int bankArrows = Rs2Bank.count(MITHRIL_ARROW_ID);
			this.log("Bank mithril arrow count: " + bankArrows);
			if (bankArrows <= BANK_MITHRIL_ARROW_WITHDRAW_MIN) {
				return false;
			}
			int current = mithrilArrowCount();
			int toWithdraw = Math.max(0, RESTOCK_MITHRIL_ARROW_TARGET - current);
			if (toWithdraw == 0) {
				return true;
			}
			if (!Rs2Bank.hasItem(MITHRIL_ARROW_ID)) {
				return false;
			}
			// Prefer withdrawing as item so they can be equipped/used.
			boolean withdrawn = Rs2Bank.withdrawX(MITHRIL_ARROW_ID, toWithdraw);
			if (!withdrawn) {
				withdrawn = Rs2Bank.withdrawAll(MITHRIL_ARROW_ID);
			}
			Global.sleepUntil(() -> mithrilArrowCount() > current, 3000);
			int after = mithrilArrowCount();
			this.log("Withdrew mithril arrows from bank (before=" + current + ", after=" + after + ", bankHad=" + bankArrows + ", withdrew=" + withdrawn + ")");

			// Equip if not already equipped.
			if (!Rs2Equipment.isWearing(MITHRIL_ARROW_ID) && Rs2Inventory.hasItem(MITHRIL_ARROW_ID)) {
				Rs2Inventory.interact(MITHRIL_ARROW_ID, "Wield");
				Global.sleepUntil(() -> Rs2Equipment.isWearing(MITHRIL_ARROW_ID), 2000);
			}
			return after > current;
		} finally {
			closeBankIfOpen();
		}
	}

	private boolean openBankForSupplyCheck() {
		if (Rs2Bank.isOpen()) {
			return false;
		}
		if (!isAtClanWars()) {
			return true;
		}
		if (!Rs2Bank.walkToBankAndUseBank()) {
			Rs2Bank.openBank();
		}
		return !Global.sleepUntil(Rs2Bank::isOpen, 8000);
	}

	private void closeBankIfOpen() {
		if (Rs2Bank.isOpen()) {
			Rs2Bank.closeBank();
			Global.sleepUntil(() -> !Rs2Bank.isOpen(), 3000);
		}
	}

	private int getMindRuneCount() {
		return Rs2Inventory.itemQuantity("Mind rune");
	}

	private int mithrilArrowCount() {
		int count = Rs2Inventory.itemQuantity(MITHRIL_ARROW);
		Rs2ItemModel equipped = Rs2Equipment.get(MITHRIL_ARROW_ID);
		return equipped == null ? count : count + equipped.getQuantity();
	}

	private void equipMithrilArrowsFromInventoryIfPresent() {
		if (Rs2Equipment.isWearing(MITHRIL_ARROW_ID)) {
			return;
		}
		if (!Rs2Inventory.hasItem(MITHRIL_ARROW_ID)) {
			return;
		}
		this.status = "Equipping mithril arrows";
		this.log(this.status);
		Rs2Inventory.interact(MITHRIL_ARROW_ID, "Wield");
		Global.sleepUntil(() -> Rs2Equipment.isWearing(MITHRIL_ARROW_ID), 2000);
	}

	private boolean isRangedWeaponEquipped() {
		Rs2ItemModel weapon = Rs2Equipment.get(EquipmentInventorySlot.WEAPON);
		return weapon != null && weapon.getName() != null
				&& weapon.getName().toLowerCase(Locale.ROOT).contains("bow");
	}

	private boolean isUsingMagicAttackStyle() {
		int style = Microbot.getVarbitPlayerValue(VarPlayerID.COM_MODE);
		return style == MAGIC_CASTING_STYLE || style == MAGIC_DEFENSIVE_CASTING_STYLE;
	}

	private boolean isAtClanWars() {
		if (this.selfSufficientStartup.isAtClanWarsArea()) {
			return true;
		}
		WorldPoint tile = Rs2Player.getWorldLocation();
		return tile != null && (this.AT_LOBBY.contains(tile)
				|| this.SAFE_ZONE.contains(tile)
				|| this.IN_FFA.contains(tile));
	}

	private void lureDragToSafe(Rs2PlayerModel target, Rs2PlayerModel localPlayer) {
		if (localPlayer == null || !playerExists(target)) return;
		String targetName = target.getName();
		if (targetName == null) return;

		addLureBotToDragList(targetName);
		ensureAutoRetaliateOff();

		this.status = "Luring " + targetName + " to safe zone";
		this.log("Luring lure bot " + targetName + " to safe zone");
		sendDiscordEmbed("Luring lure bot to safe zone: " + targetName);

		if (!isPlayerInCombat(localPlayer) || notInteractingWith(targetName.toLowerCase(Locale.ROOT).trim())) {
			boolean attacked = rightClickInteract(target);
			if (!attacked) return;
			Global.sleepUntil(() -> isPlayerInCombat(Rs2Player.getLocalPlayer()), 3000);
		}

		WorldPoint safeCenter = new WorldPoint(3328, 4753, 0);
		for (int attempts = 0; attempts < 20 && playerExists(target) && playerExists(localPlayer); attempts++) {
			WorldPoint lt = localPlayer.getWorldLocation();
			if (lt != null && SAFE_ZONE.contains(lt)) return;
			Rs2Walker.walkTo(safeCenter, 1);
			Global.sleep(Rs2Random.between(400, 800));
		}
	}

	private void lureDragToHills(Rs2PlayerModel target, Rs2PlayerModel localPlayer) {
		if (localPlayer == null || !playerExists(target)) return;
		String targetName = target.getName();
		if (targetName == null) return;

		this.status = "Luring " + targetName + " to Hills";
		this.log("Luring " + targetName + " to Hills");
		sendDiscordEmbed("Luring to Hills: " + targetName);

		if (!isPlayerInCombat(localPlayer) || notInteractingWith(targetName.toLowerCase(Locale.ROOT).trim())) {
			boolean attacked = rightClickInteract(target);
			if (!attacked) return;
			Global.sleepUntil(() -> isPlayerInCombat(Rs2Player.getLocalPlayer()), 3000);
		}

		WorldArea hillsArea = this.areaMap.get("Hills");
		if (hillsArea == null) return;
		WorldPoint hillsTile = randomAreaTile(hillsArea);
		for (int attempts = 0; attempts < 20 && playerExists(target) && playerExists(localPlayer); attempts++) {
			WorldPoint localTile = localPlayer.getWorldLocation();
			if (localTile != null && hillsArea.contains(localTile)) return;
			if (localTile != null && SAFE_ZONE.contains(localTile)) return;
			Rs2Walker.walkTo(hillsTile, 1);
			Global.sleep(Rs2Random.between(400, 800));
		}
	}

	private boolean isDragModeEligible(Rs2PlayerModel target, WorldPoint localTile) {
		if (!this.dragModeEnabled || target == null || localTile == null) return false;
		if (this.dragPhase != DragPhase.NONE) return false;
		if (isDragStartLocationAllowed(localTile)) return false;
		WorldPoint targetTile = target.getWorldLocation();
		if (targetTile == null || targetTile.getPlane() != 0 || this.SAFE_ZONE.contains(targetTile)) return false;
		String key = normalizeActorName(target.getName());
		return !key.isEmpty() && this.attackSet.contains(key) && !isMiaSuspended(key);
	}

	private boolean isDragToPortalLocationSelected() {
		String name = this.selectedLocation;
		if (this.config != null && this.config.location() != null) {
			name = this.config.location().getDisplayName();
		}
		return name != null && DRAG_TO_PORTAL_LOCATION_NAMES.contains(name);
	}

	private boolean isDragStartLocationAllowed(WorldPoint localTile) {
		if (localTile == null || localTile.getPlane() != 0) return true;
		if (!this.IN_FFA.contains(localTile) || this.SAFE_ZONE.contains(localTile) || this.AT_LOBBY.contains(localTile)) {
			return true;
		}
		if (isDragToPortalLocationSelected()) {
			return false;
		}
		WorldArea portal = this.areaMap.get("Portal");
		return !isInPortalRow(localTile) && (portal == null || !portal.contains(localTile));
	}

	private boolean isInPortalRow(WorldPoint tile) {
		return tile != null && tile.getPlane() == 0
				&& tile.getY() >= DRAG_ROW_MIN_Y && tile.getY() <= DRAG_ROW_MAX_Y
				&& tile.getX() >= DRAG_WEST.getX() && tile.getX() <= DRAG_EAST.getX();
	}

	private void beginDragMode(Rs2PlayerModel target, WorldPoint localTile) {
		beginDragMode(target, localTile, false);
	}

	private void beginDragFromAttacker(Rs2PlayerModel attacker, WorldPoint localTile) {
		beginDragMode(attacker, localTile, true);
	}

	private void beginDragMode(Rs2PlayerModel target, WorldPoint localTile, boolean fromAttacker) {
		if (target == null || localTile == null) return;
		WorldPoint targetTile = target.getWorldLocation();
		if (targetTile == null) return;
		String key = normalizeActorName(target.getName());
		if (key.isEmpty()) return;
		resetDragMode();

		this.dragTargetKey = key;
		this.dragToPortal = isDragToPortalLocationSelected();
		this.dragWest = !this.dragToPortal && chooseNearestDragSide(localTile);
		this.dragStartLocalTile = localTile;
		this.dragRowY = Math.max(DRAG_ROW_MIN_Y, Math.min(localTile.getY(), DRAG_ROW_MAX_Y));
		this.dragStartedAtMs = System.currentTimeMillis();
		this.dragPhase = DragPhase.ATTACK;
		if (this.dragToPortal) {
			this.dragDestinationTile = pickDragPortalTile();
		}
		if (!fromAttacker) {
			this.lastSelfInitiatedAttackKey = key;
			this.lastSelfInitiatedAttackMs = this.dragStartedAtMs;
		}

		String direction = this.dragToPortal ? "to Portal" : (this.dragWest ? "west" : "east");
		if (fromAttacker) {
			this.status = "Drag-Mode: " + target.getName() + " attacked us - dragging " + direction;
			this.log("Drag-Mode: " + target.getName() + " attacked us at " + targetTile + " (us: " + localTile + "), dragging " + direction);
			sendDiscordEmbed("Drag-Mode: **" + target.getName() + "** attacked us - dragging " + direction);
		} else {
			this.status = "Drag-Mode: dragging " + target.getName() + " " + direction + " from current tile";
			this.log("Drag-Mode: engaging " + target.getName() + " (" + direction + ") from current tile " + localTile);
			sendDiscordEmbed("Drag-Mode: dragging **" + target.getName() + "** " + direction);
		}
	}

	private boolean chooseNearestDragSide(WorldPoint localTile) {
		int localX = localTile.getX();
		int westDistance = Math.abs(localX - DRAG_WEST.getX());
		int eastDistance = Math.abs(DRAG_EAST.getX() - localX);
		boolean west;
		if (westDistance == eastDistance) {
			west = ThreadLocalRandom.current().nextBoolean();
		} else {
			west = westDistance < eastDistance;
		}
		int westRoom = localX - DRAG_WEST.getX();
		int eastRoom = DRAG_EAST.getX() - localX;
		if (west && westRoom <= DRAG_SUCCESS_EDGE_DISTANCE + 3) {
			west = false;
		} else if (!west && eastRoom <= DRAG_SUCCESS_EDGE_DISTANCE + 3) {
			west = true;
		}
		return west;
	}

	private void tryStartDragFromAttacker() {
		Rs2PlayerModel local = Rs2Player.getLocalPlayer();
		if (!playerExists(local)) return;
		WorldPoint localTile = local.getWorldLocation();
		if (localTile == null || localTile.getPlane() != 0
				|| this.AT_LOBBY.contains(localTile) || this.SAFE_ZONE.contains(localTile)
				|| !this.IN_FFA.contains(localTile)) return;
		boolean activeDrag = this.dragPhase != DragPhase.NONE;
		if (!activeDrag && isDragStartLocationAllowed(localTile)) return;
		// If we are already dragging someone who is attacking us, stay on them instead of
		// switching back and forth between multiple attackers each tick.
		if (activeDrag && this.isTargetRetaliating(findDragTarget(), local)) return;
		Player localPlayer = local.getPlayer();
		if (localPlayer == null) return;

		long now = System.currentTimeMillis();
		final int localId = localPlayer.getId();
		List<Rs2PlayerModel> attackers = getPlayers(p -> {
			if (!playerExists(p)) return false;
			Actor interacting = p.getInteracting();
			if (!(interacting instanceof Player)) return false;
			Player interactingPlayer = (Player) interacting;
			return interactingPlayer == localPlayer || interactingPlayer.getId() == localId;
		}).collect(Collectors.toList());

		Rs2PlayerModel best = null;
		double bestDistance = Double.MAX_VALUE;
		for (Rs2PlayerModel candidate : attackers) {
			Player player = candidate.getPlayer();
			String key = normalizeActorName(candidate.getName());
			if (player == null || key.isEmpty()) continue;
			if (this.clanMembers.contains(key) || this.bluePhatNames.contains(key)) continue;
			if (activeDrag && key.equals(this.dragTargetKey)) continue;
			if (!activeDrag && key.equals(this.lastSelfInitiatedAttackKey)
					&& (now - this.lastSelfInitiatedAttackMs < DRAG_SELF_ATTACK_RETALIATION_MS
							|| !this.notInteractingWith(key))) {
				continue;
			}
			if (!activeDrag) {
				Long cooldownUntil = this.targetCooldownUntilMs.get(key);
				if (cooldownUntil != null && now < cooldownUntil) continue;
			}

			WorldPoint attackerTile = candidate.getWorldLocation();
			if (attackerTile == null || attackerTile.getPlane() != 0) continue;
			if (!this.IN_FFA.contains(attackerTile) || this.SAFE_ZONE.contains(attackerTile)) continue;
			double distance = localTile.distanceTo(attackerTile);
			if (distance > MAX_TARGET_DISTANCE || distance >= bestDistance) continue;

			best = candidate;
			bestDistance = distance;
		}

		if (best == null) return;
		beginDragFromAttacker(best, localTile);
	}

	private boolean handleDragMode() {
		if (!this.dragModeEnabled) {
			if (this.dragPhase != DragPhase.NONE) {
				resetDragMode();
			}
			return false;
		}
		tryStartDragFromAttacker();
		if (this.dragPhase == DragPhase.NONE) {
			return false;
		}

		Rs2PlayerModel local = Rs2Player.getLocalPlayer();
		if (!playerExists(local)) {
			resetDragMode();
			return false;
		}
		WorldPoint localTile = local.getWorldLocation();
		if (localTile == null || localTile.getPlane() != 0 || this.AT_LOBBY.contains(localTile)) {
			resetDragMode();
			return false;
		}

		if (this.dragPhase == DragPhase.TO_SAFE_ZONE) {
			tickDragToSafeZone(localTile);
			return true;
		}

		if (this.dragPhase == DragPhase.RETURN) {
			if (!this.IN_FFA.contains(localTile) && !this.SAFE_ZONE.contains(localTile)) {
				resetDragMode();
				return false;
			}
			tickDragReturn(localTile);
			return true;
		}

		if (!this.IN_FFA.contains(localTile) || this.SAFE_ZONE.contains(localTile)) {
			abortDragMode("left combat area");
			return true;
		}

		Rs2PlayerModel target = findDragTarget();
		if (!playerExists(target)) {
			long now = System.currentTimeMillis();
			if (this.dragTargetLostSinceMs == 0L) {
				this.dragTargetLostSinceMs = now;
				this.status = "Drag-Mode: target lost, waiting for reappearance";
				return true;
			}
			if (now - this.dragTargetLostSinceMs < DRAG_TARGET_LOST_TIMEOUT_MS) {
				return true;
			}
			abortDragMode("target lost");
			return true;
		}
		this.dragTargetLostSinceMs = 0L;

		switch (this.dragPhase) {
			case ATTACK:
				tickDragAttack(target, local);
				if (this.dragPhase == DragPhase.WALK) {
					WorldPoint freshTile = local.getWorldLocation();
					if (playerExists(target) && freshTile != null) {
						tickDragWalk(target, local, freshTile);
					}
				}
				break;
			case WALK:
				tickDragWalk(target, local, localTile);
				break;
			default:
				resetDragMode();
				return false;
		}
		return true;
	}

	private Rs2PlayerModel findDragTarget() {
		if (this.dragTargetKey == null) return null;
		String key = this.dragTargetKey;
		return getPlayers(p -> key.equals(normalizeActorName(p.getName()))).findFirst().orElse(null);
	}

	private void tickDragReturn(WorldPoint localTile) {
		WorldArea area = this.currentArea;
		if (area == null) {
			resetDragMode();
			return;
		}
		if (area.contains(localTile)) {
			this.lastSelectedLocationWalkFinishedAtMs = System.currentTimeMillis();
			String areaName = this.getAreaNameFor(area);
			resetDragMode();
			this.status = "Back in " + areaName;
			return;
		}

		long now = System.currentTimeMillis();
		if (now - this.dragReturnStartedAtMs > DRAG_RETURN_MAX_MS) {
			resetDragMode();
			return;
		}

		if (this.dragReturnTile == null) {
			this.dragReturnTile = pickWalkableAreaTile(area);
		}
		WalkerState state = Rs2Walker.walkStep(this.dragReturnTile, 1);
		if (state == WalkerState.ARRIVED || state == WalkerState.UNREACHABLE || state == WalkerState.EXIT) {
			Rs2Walker.setTarget(null, "viruz: drag return retarget");
			this.dragReturnTile = pickWalkableAreaTile(area);
		}
		this.status = "Drag-Mode: returning to " + this.getAreaNameFor(area);
		this.sleepWithFatigue(DRAG_STEP_SLEEP_MIN_MS, DRAG_STEP_SLEEP_MAX_MS);
	}

	private void tickDragAttack(Rs2PlayerModel target, Rs2PlayerModel local) {
		long now = System.currentTimeMillis();
		if (this.dragLastAttackAtMs > 0L && now - this.dragLastAttackAtMs < DRAG_ATTACK_RETRY_DELAY_MS) {
			return;
		}

		WorldPoint targetTile = target.getWorldLocation();
		if (targetTile != null && this.SAFE_ZONE.contains(targetTile)) {
			abortDragMode("target entered safe zone");
			return;
		}

		if (!this.isDragTargetAttackableNow(target, local)) {
			if (this.dragNotAttackableSinceMs == 0L) {
				this.dragNotAttackableSinceMs = now;
			} else if (now - this.dragNotAttackableSinceMs >= DRAG_NOT_ATTACKABLE_TIMEOUT_MS) {
				abortDragMode("target no longer attackable");
				return;
			}
			this.status = "Drag-Mode: target not attackable right now, retrying on " + target.getName();
			return;
		}
		this.dragNotAttackableSinceMs = 0L;

		boolean targetingUs = this.isTargetRetaliating(target, local);
		boolean alreadyEngaged = !this.notInteractingWith(this.dragTargetKey);
		boolean landed;
		if (targetingUs || (!this.dragForceAttack && alreadyEngaged)) {
			landed = true;
		} else {
			if (!this.isPlayerOnScreen(target)) {
				// Never rapidly rotate back-and-forth trying to find an off-screen target:
				// perform one calm camera sweep, and only approach if the sweep hasn't revealed them.
				this.panCameraForDragMode(target, targetTile);
				if (this.dragCameraPanStep < 2 && targetTile != null) {
					Rs2Walker.walkStep(targetTile, DRAG_APPROACH_DISTANCE);
				}
				this.dragLastAttackAtMs = now;
				this.status = "Drag-Mode: panning camera for " + target.getName() + " to re-attack";
				return;
			}
			this.dragLastAttackAtMs = now;
			if (!this.rightClickInteract(target)) {
				this.status = "Drag-Mode: attack click failed on " + target.getName() + ", retrying";
				return;
			}
			this.dragLastAttackClickMs = System.currentTimeMillis();
			final String key = this.dragTargetKey;
			landed = Global.sleepUntil(() -> !this.notInteractingWith(key) || this.isTargetRetaliating(target, local), 1500);
			if (landed) {
				this.dragForceAttack = false;
			}
		}

		if (!landed) {
			this.status = "Drag-Mode: attack did not land on " + target.getName() + ", retrying";
			return;
		}

		long engagedAt = System.currentTimeMillis();
		this.dragStartedAtMs = engagedAt;
		this.dragNotAttackingUsSinceMs = 0L;
		this.dragFarSinceMs = 0L;
		this.dragLastWalkAtMs = 0L;
		this.dragPhase = DragPhase.WALK;
		String direction = this.dragToPortal ? "to Portal" : (this.dragWest ? "west" : "east");
		this.status = "Drag-Mode: dragging " + target.getName() + " " + direction;

		this.lastAttackAttemptAtMs = engagedAt;
		this.lastSameTargetAttemptAtMs = engagedAt;
		this.lastAttackTargetName = this.dragTargetKey;
		this.sessionTracker.recordAttack();
		this.playerStats.recordAttack(target.getName());
		recordMiaEngagement(target.getName(), target, local, engagedAt);
	}

	private boolean isDragTargetAttackableNow(Rs2PlayerModel target, Rs2PlayerModel local) {
		WorldPoint targetTile = target.getWorldLocation();
		if (targetTile == null || targetTile.getPlane() != 0) return false;
		if (this.SAFE_ZONE.contains(targetTile) || !this.IN_FFA.contains(targetTile)) return false;
		if (this.isTargetRetaliating(target, local)) return true;
		if (this.AT_MULTI.contains(targetTile)) return true;
		return target.getInteracting() == null;
	}

	private void tickDragWalk(Rs2PlayerModel target, Rs2PlayerModel local, WorldPoint localTile) {
		WorldPoint targetTile = target.getWorldLocation();
		if (targetTile == null) {
			return;
		}
		if (this.SAFE_ZONE.contains(targetTile)) {
			abortDragMode("target entered safe zone");
			return;
		}
		if (targetTile.getPlane() != 0 || !this.IN_FFA.contains(targetTile)) {
			abortDragMode("target left combat area");
			return;
		}

		long now = System.currentTimeMillis();
		double distance = localTile.distanceTo(targetTile);
		boolean targetingUs = this.isTargetRetaliating(target, local);
		boolean recentAttackClick = this.dragLastAttackClickMs > 0L
				&& now - this.dragLastAttackClickMs < DRAG_ATTACK_REGRACE_MS;

		if (targetingUs) {
			this.dragNotAttackingUsSinceMs = 0L;
		} else if (this.dragNotAttackingUsSinceMs == 0L) {
			this.dragNotAttackingUsSinceMs = now;
		}

		if (distance > DRAG_FAR_DISTANCE) {
			if (this.dragFarSinceMs == 0L) {
				this.dragFarSinceMs = now;
			}
		} else {
			this.dragFarSinceMs = 0L;
		}

		if (this.dragToPortal) {
			WorldArea portal = this.areaMap.get("Portal");
			boolean targetAtPortal = portal != null && portal.contains(targetTile);
			boolean movedFromStart = this.dragStartLocalTile == null
					|| (portal != null && !portal.contains(this.dragStartLocalTile))
					|| localTile.distanceTo(this.dragStartLocalTile) >= DRAG_PORTAL_MIN_MOVE_FROM_START;
			if (portal != null && portal.contains(localTile) && movedFromStart
					&& (targetAtPortal || distance <= DRAG_PORTAL_TARGET_NEAR_DISTANCE)) {
				completeDragMode(target, local);
				return;
			}
		} else {
			boolean reached = this.dragWest
					? localTile.getX() <= DRAG_WEST.getX() + DRAG_SUCCESS_EDGE_DISTANCE
					: localTile.getX() >= DRAG_EAST.getX() - DRAG_SUCCESS_EDGE_DISTANCE;
			if (reached && distance <= DRAG_EDGE_TARGET_NEAR_DISTANCE) {
				completeDragMode(target, local);
				return;
			}
		}

		boolean stoppedAttackingUs = !targetingUs
				&& !recentAttackClick
				&& this.dragNotAttackingUsSinceMs != 0L
				&& now - this.dragNotAttackingUsSinceMs >= DRAG_STOPPED_ATTACKING_TIMEOUT_MS;
		long farTimeout = distance > MAX_TARGET_DISTANCE
				? DRAG_TOO_FAR_URGENT_TIMEOUT_MS : DRAG_TOO_FAR_TIMEOUT_MS;
		boolean tooFar = this.dragFarSinceMs != 0L
				&& now - this.dragFarSinceMs >= farTimeout;

		if (stoppedAttackingUs || tooFar) {
			retryDragAttack(target, stoppedAttackingUs ? "target stopped attacking" : "target too far");
			return;
		}

		WorldPoint destination = this.dragToPortal ? this.dragDestinationTile : dragDestination(localTile);
		if (destination == null) {
			destination = pickDragPortalTile();
			this.dragDestinationTile = destination;
		}

		if (!this.isPlayerMoving(local) || now - this.dragLastWalkAtMs >= DRAG_WALK_RECLICK_MS) {
			WalkerState state = Rs2Walker.walkStep(destination, this.dragToPortal ? 1 : DRAG_ARRIVE_DISTANCE);
			this.dragLastWalkAtMs = now;
			if (state == WalkerState.UNREACHABLE) {
				Rs2Walker.setTarget(null, "viruz: drag walk unreachable retry");
				if (this.dragToPortal) {
					WorldArea portal = this.areaMap.get("Portal");
					this.dragDestinationTile = portal != null ? pickWalkableAreaTile(portal) : pickDragPortalTile();
				}
			} else if (state == WalkerState.EXIT) {
				abortDragMode("walk interrupted");
			}
		}
	}

	private void retryDragAttack(Rs2PlayerModel target, String reason) {
		if (this.dragReattacks++ >= DRAG_MAX_REATTACKS) {
			abortDragMode(reason);
			return;
		}
		this.dragStartedAtMs = System.currentTimeMillis();
		this.dragLastAttackAtMs = 0L;
		this.dragFarSinceMs = 0L;
		this.dragNotAttackingUsSinceMs = 0L;
		this.dragForceAttack = true;
		this.dragPhase = DragPhase.ATTACK;
		this.status = "Drag-Mode: re-attacking " + target.getName() + " (" + reason + ")";
	}

	private WorldPoint dragDestination(WorldPoint localTile) {
		WorldPoint edge = this.dragWest ? DRAG_WEST : DRAG_EAST;
		int x = this.dragWest
				? Math.max(localTile.getX() - DRAG_MAX_STEP_DISTANCE, edge.getX())
				: Math.min(localTile.getX() + DRAG_MAX_STEP_DISTANCE, edge.getX());
		int y = Math.abs(localTile.getX() - edge.getX()) > DRAG_MAX_STEP_DISTANCE + 2
				? this.dragRowY : edge.getY();
		y = Math.max(DRAG_ROW_MIN_Y, Math.min(y, DRAG_ROW_MAX_Y));
		return new WorldPoint(x, y, 0);
	}

	private WorldPoint pickDragPortalTile() {
		WorldArea portal = this.areaMap.get("Portal");
		if (portal == null) {
			return new WorldPoint(3328, 4763, 0);
		}
		WorldPoint center = new WorldPoint(
				portal.getX() + portal.getWidth() / 2,
				portal.getY() + portal.getHeight() / 2,
				portal.getPlane());
		if (Rs2Walker.isWalkableInCollisionMap(center)) {
			return center;
		}
		return pickWalkableAreaTile(portal);
	}

	private WorldPoint pickWalkableAreaTile(WorldArea area) {
		if (area == null) return null;
		for (int attempt = 0; attempt < 10; ++attempt) {
			WorldPoint candidate = randomAreaTile(area);
			if (candidate != null && Rs2Walker.isWalkableInCollisionMap(candidate)) {
				return candidate;
			}
		}
		return randomAreaTile(area);
	}

	private void startDragSafeZoneLeg() {
		Rs2PlayerModel local = Rs2Player.getLocalPlayer();
		WorldPoint localTile = local == null ? null : local.getWorldLocation();
		if (localTile == null || this.SAFE_ZONE.contains(localTile)) {
			beginDragReturnToArea();
			return;
		}
		WorldPoint safePoint = pickDragSafeZoneTile(localTile);
		resetDragMode();
		this.dragPhase = DragPhase.TO_SAFE_ZONE;
		this.dragReturnStartedAtMs = System.currentTimeMillis();
		this.dragReturnTile = safePoint;
		this.status = "Drag-Mode: running to safe zone";
	}

	private void tickDragToSafeZone(WorldPoint localTile) {
		long now = System.currentTimeMillis();
		if (this.SAFE_ZONE.contains(localTile) || now - this.dragReturnStartedAtMs > DRAG_RETURN_MAX_MS) {
			beginDragReturnToArea();
			return;
		}

		if (this.dragReturnTile == null || !this.SAFE_ZONE.contains(this.dragReturnTile)) {
			this.dragReturnTile = pickDragSafeZoneTile(localTile);
		}
		WalkerState state = Rs2Walker.walkStep(this.dragReturnTile, 1);
		if (state == WalkerState.EXIT) {
			Rs2Walker.setTarget(null, "viruz: drag safe-zone walk interrupted");
			beginDragReturnToArea();
			return;
		}
		if (state == WalkerState.UNREACHABLE || state == WalkerState.ARRIVED) {
			Rs2Walker.setTarget(null, "viruz: drag safe-zone retarget");
			this.dragReturnTile = pickWalkableAreaTile(this.SAFE_ZONE);
		}
		this.status = "Drag-Mode: running to safe zone";
		this.sleepWithFatigue(DRAG_STEP_SLEEP_MIN_MS, DRAG_STEP_SLEEP_MAX_MS);
	}

	private WorldPoint pickDragSafeZoneTile(WorldPoint localTile) {
		int safeMinX = this.SAFE_ZONE.getX();
		int safeMaxX = safeMinX + this.SAFE_ZONE.getWidth() - 1;
		int safeX = localTile == null
				? safeMinX + this.SAFE_ZONE.getWidth() / 2
				: Math.max(safeMinX, Math.min(localTile.getX(), safeMaxX));
		WorldPoint safePoint = new WorldPoint(safeX, DRAG_SAFE_ZONE_Y, 0);
		if (Rs2Walker.isWalkableInCollisionMap(safePoint)) {
			return safePoint;
		}
		return pickWalkableAreaTile(this.SAFE_ZONE);
	}

	private void beginDragReturnToArea() {
		WorldArea area = this.currentArea;
		Rs2PlayerModel local = Rs2Player.getLocalPlayer();
		WorldPoint localTile = local == null ? null : local.getWorldLocation();
		if (area == null || localTile == null || area.contains(localTile)) {
			if (area != null && localTile != null && area.contains(localTile)) {
				this.lastSelectedLocationWalkFinishedAtMs = System.currentTimeMillis();
			}
			resetDragMode();
			return;
		}
		WorldPoint returnTile = pickWalkableAreaTile(area);
		resetDragMode();
		this.dragPhase = DragPhase.RETURN;
		this.dragReturnStartedAtMs = System.currentTimeMillis();
		this.dragReturnTile = returnTile;
		this.status = "Drag-Mode: returning to " + this.getAreaNameFor(area);
	}

	private void completeDragMode(Rs2PlayerModel target, Rs2PlayerModel local) {
		String name = target.getName() == null ? this.dragTargetKey : target.getName();
		boolean toPortal = this.dragToPortal;
		String direction = toPortal ? "to Portal" : (this.dragWest ? "west" : "east");
		if (this.dragTargetKey != null) {
			this.targetCooldownUntilMs.put(this.dragTargetKey, System.currentTimeMillis() + DRAG_COMPLETE_COOLDOWN_MS);
		}
		resetDragMode();
		this.status = "Drag-Mode: dragged " + name + " " + direction;
		this.log(this.status);
		sendDiscordEmbed("Drag-Mode: dragged **" + name + "** " + direction);
		if (toPortal) {
			startDragSafeZoneLeg();
		} else {
			this.runSafeZoneAndReturnToPortal(local);
		}
	}

	private void abortDragMode(String reason) {
		String key = this.dragTargetKey;
		String name = key == null ? "target" : key;
		this.status = "Drag-Mode: " + reason + " (" + name + ")";
		this.log(this.status);
		long now = System.currentTimeMillis();
		if (key != null) {
			this.targetCooldownUntilMs.put(key, now + DRAG_ABORT_COOLDOWN_MS);
		}
		Rs2PlayerModel local = Rs2Player.getLocalPlayer();
		WorldPoint localTile = local == null ? null : local.getWorldLocation();
		boolean needReturn = this.dragToPortal && localTile != null
				&& this.IN_FFA.contains(localTile) && !this.SAFE_ZONE.contains(localTile) && !this.AT_LOBBY.contains(localTile);
		if (needReturn) {
			beginDragReturnToArea();
		} else {
			resetDragMode();
		}
	}

	private void resetDragMode() {
		this.dragPhase = DragPhase.NONE;
		this.dragTargetKey = null;
		this.dragWest = false;
		this.dragToPortal = false;
		this.dragRowY = DRAG_ROW_MIN_Y;
		this.dragDestinationTile = null;
		this.dragStartLocalTile = null;
		this.dragStartedAtMs = 0L;
		this.dragLastAttackAtMs = 0L;
		this.dragLastAttackClickMs = 0L;
		this.dragNotAttackingUsSinceMs = 0L;
		this.dragFarSinceMs = 0L;
		this.dragNotAttackableSinceMs = 0L;
		this.dragTargetLostSinceMs = 0L;
		this.dragLastWalkAtMs = 0L;
		this.dragReattacks = 0;
		this.dragForceAttack = false;
		this.dragReturnStartedAtMs = 0L;
		this.dragReturnTile = null;
		this.dragCameraPanAtMs = 0L;
		this.dragCameraPanStep = 0;
		Rs2Walker.setTarget(null, "viruz: drag-mode reset");
	}

	private boolean isTargetRetaliating(Rs2PlayerModel target, Rs2PlayerModel localPlayer) {
		if (localPlayer == null || !playerExists(target)) return false;
		Actor interactingActor = target.getInteracting();
		if (!(interactingActor instanceof Player)) return false;
		Player interacting = (Player) interactingActor;
		Player localEntity = localPlayer.getPlayer();
		if (localEntity != null && (interacting == localEntity || interacting.getId() == localEntity.getId())) {
			return true;
		}
		String localName = normalizeActorName(localPlayer.getName());
		String interactingName = normalizeActorName(interacting.getName());
		return !localName.isEmpty() && localName.equals(interactingName);
	}

	private void runSafeZoneAndReturnToPortal(Rs2PlayerModel localPlayer) {
		WorldPoint localTile = localPlayer == null ? null : localPlayer.getWorldLocation();
		if (localTile == null) return;

		final int safeMinX = this.SAFE_ZONE.getX();
		final int safeMaxX = safeMinX + this.SAFE_ZONE.getWidth() - 1;
		final int safeX = Math.max(safeMinX, Math.min(localTile.getX(), safeMaxX));
		final WorldPoint safePoint = new WorldPoint(safeX, DRAG_SAFE_ZONE_Y, 0);

		this.status = "Drag-Mode: running to safe zone";
		this.log(this.status);
		if (!this.walkDragPoint(safePoint)) {
			this.status = "Drag-Mode: could not reach safe zone";
			this.log(this.status);
			return;
		}

		final WorldArea portal = this.areaMap.get("Portal");
		final WorldPoint portalPoint = portal == null ? null : this.randomAreaTile(portal);
		if (portalPoint == null) return;

		this.status = "Drag-Mode: returning to Portal through safe zone";
		this.log(this.status);
		if (this.walkDragPoint(portalPoint)) {
			this.status = "Drag-Mode: back at Portal";
			this.lastSelectedLocationWalkFinishedAtMs = System.currentTimeMillis();
		} else {
			this.status = "Drag-Mode: returning to Portal";
			this.log(this.status);
		}
	}

	private boolean walkDragPoint(WorldPoint point) {
		if (point == null) return false;
		long deadline = System.currentTimeMillis() + ViruzFFABotScript.DRAG_WALK_TIMEOUT_MS;
		while (System.currentTimeMillis() < deadline) {
			WalkerState state = Rs2Walker.walkStep(point, DRAG_RETURN_ARRIVE_DISTANCE);
			if (state == WalkerState.ARRIVED) {
				Rs2Walker.setTarget(null, "viruz: drag-mode walk complete");
				return true;
			}
			if (state == WalkerState.UNREACHABLE || state == WalkerState.EXIT) {
				Rs2Walker.setTarget(null, "viruz: drag-mode walk aborted");
				return false;
			}
			this.sleepWithFatigue(DRAG_STEP_SLEEP_MIN_MS, DRAG_STEP_SLEEP_MAX_MS);
		}
		Rs2Walker.setTarget(null, "viruz: drag-mode walk timed out");
		return false;
	}

	private static String normalizeActorName(String name) {
		return name == null ? "" : name.replace('\u00A0', ' ').trim().toLowerCase(Locale.ROOT);
	}

	private boolean isTargetValid(Rs2PlayerModel player,
								  Rs2PlayerModel localPlayer,
								  String localName,
								  WorldPoint localTile,
								  boolean localInSafeZone) {
		return this.isEligibleListedTarget(player, localPlayer, localName, localTile)
				&& this.isTargetAttackableNow(player, localName, localInSafeZone);
	}

	private boolean isEligibleListedTarget(Rs2PlayerModel player,
										   Rs2PlayerModel localPlayer,
										   String localName,
										   WorldPoint localTile) {
		if (isBaseEligibleTarget(player, localPlayer, localName, localTile)) {
			return false;
		}
		String playerName = normalizeActorName(player.getName());
		return this.attackSet.contains(playerName)
				&& !isMiaSuspended(playerName)
				&& !isLureBot(playerName);
	}

	private boolean isEligibleFocusTarget(Rs2PlayerModel player,
										  Rs2PlayerModel localPlayer,
										  String localName,
										  WorldPoint localTile) {
        return !isBaseEligibleTarget(player, localPlayer, localName, localTile);
    }

	private boolean isBaseEligibleTarget(Rs2PlayerModel player,
										 Rs2PlayerModel localPlayer,
										 String localName,
										 WorldPoint localTile) {
		if (!playerExists(player) || !playerExists(localPlayer) || localTile == null) {
			return true;
		}
		String rawName = player.getName();
		if (rawName == null) {
			return true;
		}
		String playerName = normalizeActorName(rawName);
		if (playerName.isEmpty() || playerName.equals(localName)) {
			return true;
		}
		return this.bluePhatNames.contains(playerName)
				|| this.clanMembers.contains(playerName)
				|| isStaffOfAirOnly(player)
				|| !(distanceBetween(localPlayer, player) <= MAX_TARGET_DISTANCE);
	}

	private boolean hasWaitingInCombatTarget(Rs2PlayerModel localPlayer, String localName, WorldPoint localTile) {
		return getPlayers(p -> {
			if (!this.isEligibleListedTarget(p, localPlayer, localName, localTile) || !isPlayerInCombat(p)) {
				return false;
			}
			WorldPoint tile = p.getWorldLocation();
			return tile != null && this.IN_FFA.contains(tile) && !this.SAFE_ZONE.contains(tile);
		}).anyMatch(p -> true);
	}

	private boolean isTargetAttackableNow(Rs2PlayerModel target, String localName, boolean localInSafeZone) {
		if (!playerExists(target)) {
			return false;
		}
		WorldPoint targetTile = target.getWorldLocation();
		if (targetTile == null) {
			return false;
		}
		if (localInSafeZone || this.SAFE_ZONE.contains(targetTile)) {
			return false;
		}
		if (!this.IN_FFA.contains(targetTile)) {
			return false;
		}
		Actor interacting = target.getInteracting();
		boolean interactingWithLocal = interacting instanceof Player
				&& interacting.getName() != null
				&& interacting.getName().toLowerCase(Locale.ROOT).trim().equals(localName);
		if (interactingWithLocal) {
			return true;
		}
		return !isPlayerInCombat(target);
	}

	private boolean isTargetOnCooldown(String targetName) {
		if (targetName == null) return true;
		Long until = targetCooldownUntilMs.get(targetName.toLowerCase(Locale.ROOT).trim());
		return until == null || System.currentTimeMillis() >= until;
	}

	private void recordTargetCooldown(String targetName) {
		if (targetName == null) return;
		String key = targetName.toLowerCase(Locale.ROOT).trim();
		if (!key.isEmpty()) {
			targetCooldownUntilMs.put(key, System.currentTimeMillis() + TARGET_SKIP_COOLDOWN_MS);
		}
	}

	private boolean approachTargetIfNeeded(Rs2PlayerModel localPlayer, Rs2PlayerModel target) {
		int maxAttempts = 15;
		for (int attempts = 0; playerExists(target) && distanceBetween(localPlayer, target) > MAX_TARGET_DISTANCE && attempts < maxAttempts; ++attempts) {
			Rs2Walker.walkTo(target.getWorldLocation(), 1);
			this.sleepWithFatigue(200, 400);
		}
		return playerExists(target) && distanceBetween(localPlayer, target) <= MAX_TARGET_DISTANCE;
	}

	private void checkAttackStyleSwitch() {
		final long now = System.currentTimeMillis();
		if (now < nextAttackStyleCheckMs) return;
		nextAttackStyleCheckMs = now + 180000;
		if (lastSwitchLevelForCurrentStyle < 0) return;
		Rs2PlayerModel localPlayer = Rs2Player.getLocalPlayer();
		if (localPlayer == null || isPlayerInCombat(localPlayer) || isPlayerMoving(localPlayer)) return;
		Skill skill = getSkillForStyle(attackStyleIndex);
		int currentLevel = Rs2Player.getRealSkillLevel(skill);
		int realGain = Math.abs(currentLevel - lastSwitchLevelForCurrentStyle);
		if (realGain < nextStyleSwitchGain) return;
		if (currentLevel >= lastSwitchLevelForCurrentStyle + nextStyleSwitchGain) {
			attackStyleIndex = (attackStyleIndex + 1) % ATTACK_STYLE_CHILDS.length;
			Skill newSkill = getSkillForStyle(attackStyleIndex);
			lastSwitchLevelForCurrentStyle = Rs2Player.getRealSkillLevel(newSkill);
			nextStyleSwitchGain = ThreadLocalRandom.current().nextInt(4, 7);
			if (Rs2Tab.switchTo(InterfaceTab.COMBAT)) {
				this.sleepWithFatigue(200, 600);
				Widget styleChild = Rs2Widget.getWidget(ATTACK_STYLE_WIDGET_PARENT, ATTACK_STYLE_CHILDS[attackStyleIndex]);
				if (clickWidget(styleChild)) {
					this.log("Switched attack style to " + newSkill.name());
					this.status = "Style: " + newSkill.name();
				}
				Rs2Tab.switchTo(InterfaceTab.INVENTORY);
			}
		}
	}

	private Skill getSkillForStyle(int index) {
		switch (index) {
			case 1: return Skill.STRENGTH;
			case 2: return Skill.DEFENCE;
			default: return Skill.ATTACK;
		}
	}

	private void checkPrayers() {
		int prayerPoints = Rs2Player.getBoostedSkillLevel(Skill.PRAYER);
		Rs2PlayerModel localPlayer = Rs2Player.getLocalPlayer();
		if (localPlayer == null) return;
		Actor interactingChar = getInteractingWithMe();
		this.sleepCombat(80, 220);
		if (isPlayerInCombat(localPlayer) && interactingChar instanceof Player) {
			Rs2PlayerModel opponent = new Rs2PlayerModel((Player) interactingChar);
			if (opponent.getName() == null) return;
			int animation = getAnimationOf(opponent);
			if (opponent.getCombatLevel() >= MIN_AUTO_ADD_ATTACKER_LEVEL) {
				aiAssistant.learnAnimationPattern(opponent.getName(), animation, System.currentTimeMillis());
			}

			WorldPoint localTile = localPlayer.getWorldLocation();
			boolean isInSafeZone = localTile != null && this.SAFE_ZONE.contains(localTile);
			boolean prayersAvailable = prayerPoints > 0;
			long fatigueRuntime = System.currentTimeMillis() - fatigueStart;
			double fatigueFactor = this.getFatigueFactor(fatigueRuntime);

			AIAssistant.SuggestedReaction suggestion = aiAssistant.suggestReaction(
					opponent, localPlayer, isInSafeZone, prayersAvailable, fatigueFactor, this.attackSet);

			switch (suggestion.reaction) {
				case PRAY_MAGIC:
					if (prayersAvailable) this.handleMagicAttack(prayerPoints);
					break;
				case PRAY_MELEE:
					if (prayersAvailable) this.handleMeleeAttack(prayerPoints);
					break;
				case PRAY_RANGED:
					if (prayersAvailable) this.handleRangeAttack(prayerPoints);
					break;
				case DRAG_TO_SAFE:
					if (!isInSafeZone) {
						this.status = "AI: Drag to safe - " + suggestion.reason;
						Rs2Walker.walkTo(new WorldPoint(3328, 4753, 0), 1);
					}
					break;
				case RUN_AWAY:
					this.status = "AI: Running away - " + suggestion.reason;
					Rs2Walker.walkTo(new WorldPoint(3328, 4753, 0), 1);
					break;
				case FIGHT_BACK:
					if (this.isMagicAttack(animation) && prayersAvailable) {
						this.handleMagicAttack(prayerPoints);
					} else if (this.isMeleeAttack(animation) && prayersAvailable) {
						this.handleMeleeAttack(prayerPoints);
					} else if (this.isRangeAttack(animation) && prayersAvailable) {
						this.handleRangeAttack(prayerPoints);
					}
					break;
				case IGNORE:
				default:
					break;
			}
		}
	}

	private void handleMagicAttack(int prayerPoints) {
		if (Rs2Player.getRealSkillLevel(Skill.PRAYER) >= 37 && !Rs2Prayer.isPrayerActive(Rs2PrayerEnum.PROTECT_MAGIC)) {
			if (prayerPoints > 0) {
				this.activateProtectFromMagic();
			}
		} else if (Rs2Prayer.isPrayerActive(Rs2PrayerEnum.PROTECT_MELEE) || Rs2Prayer.isPrayerActive(Rs2PrayerEnum.PROTECT_RANGE)) {
			this.switchToProtectFromMagic();
		}

	}

	private void handleMeleeAttack(int prayerPoints) {
		if (Rs2Player.getRealSkillLevel(Skill.PRAYER) >= 43 && !Rs2Prayer.isPrayerActive(Rs2PrayerEnum.PROTECT_MELEE)) {
			if (prayerPoints > 0) {
				this.activateProtectFromMelee();
			}
		} else if (Rs2Prayer.isPrayerActive(Rs2PrayerEnum.PROTECT_MAGIC) || Rs2Prayer.isPrayerActive(Rs2PrayerEnum.PROTECT_RANGE)) {
			this.switchToProtectFromMelee();
		}

	}

	private void handleRangeAttack(int prayerPoints) {
		if (Rs2Player.getRealSkillLevel(Skill.PRAYER) >= 40 && !Rs2Prayer.isPrayerActive(Rs2PrayerEnum.PROTECT_RANGE)) {
			if (prayerPoints > 0) {
				this.activateProtectFromRanged();
			}
		} else if (Rs2Prayer.isPrayerActive(Rs2PrayerEnum.PROTECT_MAGIC) || Rs2Prayer.isPrayerActive(Rs2PrayerEnum.PROTECT_MELEE)) {
			this.switchToProtectFromRanged();
		}

	}

	private void turnPrayersOff() {
		if (this.quickprayersEnabled && Rs2Prayer.isQuickPrayerEnabled()) {
			this.log("Turning off quick prayers.");
			Rs2Prayer.toggleQuickPrayer(false);
		} else if (Rs2Prayer.isPrayerActive(Rs2PrayerEnum.PROTECT_MAGIC) || Rs2Prayer.isPrayerActive(Rs2PrayerEnum.PROTECT_RANGE) || Rs2Prayer.isPrayerActive(Rs2PrayerEnum.PROTECT_MELEE)) {
			this.log("Turning off prayers as we are not in combat or have insufficient prayer points.");
			Rs2Prayer.toggle(Rs2PrayerEnum.PROTECT_MAGIC, false);
			Rs2Prayer.toggle(Rs2PrayerEnum.PROTECT_RANGE, false);
			Rs2Prayer.toggle(Rs2PrayerEnum.PROTECT_MELEE, false);
		}
	}

	private void switchToProtectFromMagic() {
		int prayerPoints = Rs2Player.getBoostedSkillLevel(Skill.PRAYER);
		if (this.isSwitchPrayersEnabled() && prayerPoints > 0) {
			this.status = "Switching to Protect from Magic";
			this.log(this.status);
			this.maybeMakePrayerMistake(Rs2PrayerEnum.PROTECT_MAGIC, Rs2PrayerEnum.PROTECT_MELEE, Rs2PrayerEnum.PROTECT_RANGE);
			Rs2Prayer.toggle(Rs2PrayerEnum.PROTECT_MELEE, false);
			Rs2Prayer.toggle(Rs2PrayerEnum.PROTECT_RANGE, false);
			Rs2Prayer.toggle(Rs2PrayerEnum.PROTECT_MAGIC, true);
			sessionTracker.recordPrayerSwitch();
			sessionTracker.recordCorrectPrayer();
			this.sleepCombat(60, 170);
		}
	}

	private void switchToProtectFromMelee() {
		int prayerPoints = Rs2Player.getBoostedSkillLevel(Skill.PRAYER);
		if (this.isSwitchPrayersEnabled() && prayerPoints > 0) {
			this.status = "Switching to Protect from Melee";
			this.log(this.status);
			this.maybeMakePrayerMistake(Rs2PrayerEnum.PROTECT_MELEE, Rs2PrayerEnum.PROTECT_MAGIC, Rs2PrayerEnum.PROTECT_RANGE);
			Rs2Prayer.toggle(Rs2PrayerEnum.PROTECT_MAGIC, false);
			Rs2Prayer.toggle(Rs2PrayerEnum.PROTECT_RANGE, false);
			Rs2Prayer.toggle(Rs2PrayerEnum.PROTECT_MELEE, true);
			sessionTracker.recordPrayerSwitch();
			sessionTracker.recordCorrectPrayer();
			this.sleepCombat(60, 170);
		}
	}

	private void switchToProtectFromRanged() {
		int prayerPoints = Rs2Player.getBoostedSkillLevel(Skill.PRAYER);
		if (this.isSwitchPrayersEnabled() && prayerPoints > 0) {
			this.status = "Switching to Protect from Ranged";
			this.log(this.status);
			this.maybeMakePrayerMistake(Rs2PrayerEnum.PROTECT_RANGE, Rs2PrayerEnum.PROTECT_MAGIC, Rs2PrayerEnum.PROTECT_MELEE);
			Rs2Prayer.toggle(Rs2PrayerEnum.PROTECT_MAGIC, false);
			Rs2Prayer.toggle(Rs2PrayerEnum.PROTECT_MELEE, false);
			Rs2Prayer.toggle(Rs2PrayerEnum.PROTECT_RANGE, true);
			sessionTracker.recordPrayerSwitch();
			this.sleepCombat(60, 170);
		}
	}

	private void activateProtectFromMagic() {
		int prayerPoints = Rs2Player.getBoostedSkillLevel(Skill.PRAYER);
		if (this.isSwitchPrayersEnabled() && prayerPoints > 0) {
			this.status = "Turning on Protect from Magic";
			this.log(this.status);
			Rs2Prayer.toggle(Rs2PrayerEnum.PROTECT_MAGIC, true);
			sessionTracker.recordPrayerSwitch();
			sessionTracker.recordCorrectPrayer();
			this.sleepCombat(60, 170);
		}
	}

	private void activateProtectFromRanged() {
		int prayerPoints = Rs2Player.getBoostedSkillLevel(Skill.PRAYER);
		if (this.isSwitchPrayersEnabled() && prayerPoints > 0) {
			Rs2Prayer.toggle(Rs2PrayerEnum.PROTECT_RANGE, true);
			this.status = "Turning on Protect from Ranged";
			this.log(this.status);
			sessionTracker.recordPrayerSwitch();
			sessionTracker.recordCorrectPrayer();
			this.sleepCombat(60, 170);
		}
	}

	private void activateProtectFromMelee() {
		int prayerPoints = Rs2Player.getBoostedSkillLevel(Skill.PRAYER);
		if (this.isSwitchPrayersEnabled() && prayerPoints > 0) {
			Rs2Prayer.toggle(Rs2PrayerEnum.PROTECT_MELEE, true);
			this.status = "Turning on Protect from Melee";
			this.log(this.status);
			sessionTracker.recordPrayerSwitch();
			sessionTracker.recordCorrectPrayer();
			this.sleepCombat(60, 170);
		}
	}

	private void maybeMakePrayerMistake(Rs2PrayerEnum correct, Rs2PrayerEnum alt1, Rs2PrayerEnum alt2) {
		long runtime = System.currentTimeMillis() - fatigueStart;
		double fatigueFactor = this.getFatigueFactor(runtime);
		if (fatigueFactor > 2.0 && ThreadLocalRandom.current().nextDouble() < fatigueFactor * 0.005
				&& System.currentTimeMillis() - lastMistakeMs > MISTAKE_COOLDOWN_MS) {
			this.lastMistakeMs = System.currentTimeMillis();
			this.status = "Prayer mistake!";
			this.log("Made a prayer mistake (fatigue: " + String.format("%.2f", fatigueFactor) + ")");
			sessionTracker.recordMissedPrayer();
			sessionTracker.recordMistake();
			Rs2PrayerEnum mistaken = ThreadLocalRandom.current().nextBoolean() ? alt1 : alt2;
			if (mistaken != correct) {
				Rs2Prayer.toggle(mistaken, true);
				this.sleepCombat(120, 350);
				Rs2Prayer.toggle(mistaken, false);
				this.sleepCombat(60, 180);
			}
		}
	}

	private boolean isMagicAttack(int animation) {
		return MAGIC_ATTACK_ANIMATIONS.contains(animation);
	}

	private boolean isRangeAttack(int animation) {
		return RANGE_ATTACK_ANIMATIONS.contains(animation);
	}

	private boolean isMeleeAttack(int animation) {
		return MELEE_ATTACK_ANIMATIONS.contains(animation);
	}

	private void waitBeforeWalkBack() {
		this.status = "Waiting";
		this.sleepWithFatigue(50, 150);
	}

	private void antiLure() {
		if (this.hillScanActive) return;
		Rs2PlayerModel localPlayer = Rs2Player.getLocalPlayer();
		if (this.currentArea == null || localPlayer == null) {
			return;
		}
		String areaName = this.getAreaNameFor(this.currentArea);
		WorldPoint currentTile = localPlayer.getWorldLocation();
		while (localPlayer != null && currentTile != null
				&& !this.currentArea.contains(currentTile)
				&& !this.AT_LOBBY.contains(currentTile)
				&& !this.SAFE_ZONE.contains(currentTile)
				&& !this.STUCK.contains(currentTile)) {
			if (this.TOWER1.contains(currentTile) || this.TOWER2.contains(currentTile)
					|| this.SECOND_TOWER1.contains(currentTile) || this.SECOND_TOWER2.contains(currentTile)
					|| this.SECOND_TOWER3.contains(currentTile)) {
				++this.antiLureFails;
				if (this.antiLureFails >= 10) {
					this.status = "Relogging";
					this.log(this.status);
					Rs2Player.logout();
					Global.sleep(3000);
					this.antiLureFails = 0;
					break;
				}
			}
			if (this.antiLureScan == 0) {
				++this.antiLureScan;
				this.status = "Being lured walking back";
				this.log(this.status);
				sessionTracker.recordAntiLure();
				sendDiscordEmbed("Detected possible drag/lure, returning to " + areaName);
			}
			Rs2Walker.walkTo(randomAreaTile(this.currentArea));
			Global.sleep(300);
			localPlayer = Rs2Player.getLocalPlayer();
			currentTile = localPlayer != null ? localPlayer.getWorldLocation() : null;
		}
		if (currentTile != null && this.currentArea.contains(currentTile)
				&& !this.TOWER1.contains(currentTile) && !this.TOWER2.contains(currentTile)
				&& !this.SECOND_TOWER1.contains(currentTile) && !this.SECOND_TOWER2.contains(currentTile)
				&& !this.SECOND_TOWER3.contains(currentTile)) {
			this.antiLureFails = 0;
			this.lastSelectedLocationWalkFinishedAtMs = System.currentTimeMillis();
		}
	}

	private void quickPrayer() {
		int reactionDelay = this.getHumanReactionTime(HumanBehavior.ReactionContext.COMBAT);
		Global.sleep(reactionDelay);
		Rs2Prayer.toggleQuickPrayer(true);
		this.sleepWithFatigue(500, 3000);
	}

	private void clickPortal() {
		try {
			this.resetSession();
			if (this.currentArea == null) {
				return;
			}
			this.waiting();
			int randomPrayers = ThreadLocalRandom.current().nextInt(2);
			if (randomPrayers == 0 && this.quickprayersEnabled && !this.switchPrayersEnabled) {
				this.status = "Turning on prayers";
				this.log(this.status);
				this.quickPrayer();
			}
			this.status = "Clicking portal";
			this.log(this.status);
			sendDiscordEmbed("Entering " + this.getAreaNameFor(this.currentArea));
			int reactionDelay = this.getHumanReactionTime(HumanBehavior.ReactionContext.CLICKING_PORTAL);
			Global.sleep(reactionDelay);
			WorldPoint areaTile = randomAreaTile(this.currentArea);
			if (areaTile != null) {
				Rs2Walker.walkTo(areaTile);
			}
			this.sleepWithFatigue(3000, 4500);
			this.lastSelectedLocationWalkFinishedAtMs = System.currentTimeMillis();
			if (randomPrayers == 1 && this.quickprayersEnabled && !this.switchPrayersEnabled) {
				this.status = "Turning on prayers";
				this.log(this.status);
				this.quickPrayer();
			}
		} catch (Throwable t) {
			if (t.getCause() instanceof InterruptedException) {
				Thread.currentThread().interrupt();
				throw t;
			}
			log.debug("clickPortal error", t);
		}
	}

	private void waiting() {
		this.status = "Waiting";
		if (!this.isAttacking() && !this.isInActiveFfaArena() && Rs2Random.between(0, 100) < 6) {
			this.performAntiban();
		}
		if (this.isDistracted()) {
			this.handleDistraction(this.isInActiveFfaArena());
		}
		this.sleepWithFatigue(1000, 2500);
	}

	private void gotoArea() {
		if (this.currentArea == null) {
			return;
		}
		int reactionDelay = this.getHumanReactionTime(HumanBehavior.ReactionContext.WALKING);
		Global.sleep(reactionDelay);
		this.waiting();
		String areaName = this.getAreaNameFor(this.currentArea);
		this.status = "Walking to " + areaName;
		this.log(this.status);
		sendDiscordEmbed("Walking to " + areaName);
		int maxAttempts = this.getMaxAttempts(areaName);
		boolean walked = false;
		for (int attempts = 0; attempts < maxAttempts; ++attempts) {
			Rs2PlayerModel localPlayer = Rs2Player.getLocalPlayer();
			if (localPlayer != null && localPlayer.getWorldLocation() != null
					&& this.currentArea.contains(localPlayer.getWorldLocation())) {
				break;
			}
			WorldPoint entranceTile = randomAreaTile(this.currentArea);
			if (entranceTile == null) break;
			Rs2Walker.walkTo(entranceTile, 1);
			Rs2PlayerModel afterWalk = Rs2Player.getLocalPlayer();
			if (afterWalk != null && afterWalk.getWorldLocation() != null
					&& this.currentArea.contains(afterWalk.getWorldLocation())) {
				walked = true;
				break;
			}
			this.sleepForArea(areaName);
		}
		if (walked) {
			this.lastSelectedLocationWalkFinishedAtMs = System.currentTimeMillis();
		}
	}

	private int getMaxAttempts(String areaName) {
		switch (areaName) {
			case "Portal":
				return 2;
			case "Middle":
				return 3;
			case "Hills single":
			case "Lava single":
			case "Pond single":
				return 5;
			case "Pond":
			case "Lava":
			case "Hills":
				return 7;
			default:
				return 1;
		}
	}

	private void sleepForArea(String areaName) {
		switch (areaName.toLowerCase()) {
			case "portal":
				this.sleepWithFatigue(3000, 5500);
				break;
			case "hills single":
				this.sleepWithFatigue(2000, 4500);
				break;
			case "lava single":
			case "pond single":
			case "middle":
			case "pond":
			case "lava":
				this.sleepWithFatigue(1750, 2500);
				break;
			default:
				this.sleepWithFatigue(2500, 4500);
		}
	}

	private int getAdaptiveThreshold() {
		long fatigueR = System.currentTimeMillis() - fatigueStart;
		double fatigueF = this.getFatigueFactor(fatigueR);
		return (int) Math.round(aiAssistant.calculateAdaptiveThreshold(currentThreshold, fatigueF));
	}

	private void checkHalfHourlyArrows() {
		if (this.arrowCheckTimer.elapsed() >= 900000L) {
			this.checkArrows();
			this.arrowCheckTimer.reset();
		}
	}

	private void checkArrows() {
		if (isUsingMeleeWeaponEquipped()) {
			return;
		}
		Rs2PlayerModel local = Rs2Player.getLocalPlayer();
		if (local != null && !isPlayerInCombat(local)) {
			if (!Rs2Inventory.isOpen()) {
				Rs2Tab.switchTo(InterfaceTab.INVENTORY);
				this.sleepWithFatigue(500, 2750);
				int elapsed = 0;

				int sleep;
				for (int timeout = 2000; !Rs2Inventory.isOpen() && elapsed < timeout; elapsed += sleep) {
					sleep = Rs2Random.between(50, 150);
					this.sleepWithFatigue(sleep, sleep + 50);
				}
			}
			Rs2ItemModel arrows = Rs2Inventory.get(RUNE_ARROW, ADAMANT_ARROW, MITHRIL_ARROW);
			if (arrows != null) {
				this.log("Equipping arrows");
				this.sleepWithFatigue(350, 1750);

				if (Rs2Inventory.interact(arrows, "Wield")) {
					int elapsed = 0;

					int sleep;
					for (int maxWait = 1500; Rs2Inventory.hasItem(RUNE_ARROW, ADAMANT_ARROW, MITHRIL_ARROW) && elapsed < maxWait; elapsed += sleep) {
						sleep = Rs2Random.between(50, 150);
						this.sleepWithFatigue(sleep, sleep + 50);
					}
				}
			}
		}
	}

	private boolean isUsingMeleeWeaponEquipped() {
		Rs2ItemModel weapon = Rs2Equipment.get(EquipmentInventorySlot.WEAPON);
		if (weapon == null || weapon.getName() == null) return false;
		String weaponName = weapon.getName();
		for (String meleeWeapon : MELEE_WEAPONS) {
			if (meleeWeapon.equalsIgnoreCase(weaponName)) {
				return true;
			}
		}
		return false;
	}

	private boolean shouldSkipSelfSufficientStartup() {
		if (this.selfSufficientStartup.hasMeleeGearEquippedOrInBank()) {
			return Rs2Player.getRealSkillLevel(Skill.ATTACK) >= SELF_SUFFICIENT_COMBAT_LEVEL_THRESHOLD
					&& Rs2Player.getRealSkillLevel(Skill.STRENGTH) >= SELF_SUFFICIENT_COMBAT_LEVEL_THRESHOLD
					&& Rs2Player.getRealSkillLevel(Skill.DEFENCE) >= SELF_SUFFICIENT_COMBAT_LEVEL_THRESHOLD;
		}
		return getTotalLevel() > SELF_SUFFICIENT_TOTAL_LEVEL_THRESHOLD;
	}

	private CombatLoadoutStyle determinePreferredLoadoutStyle() {
		int attack = Rs2Player.getRealSkillLevel(Skill.ATTACK);
		int strength = Rs2Player.getRealSkillLevel(Skill.STRENGTH);
		int ranged = Rs2Player.getRealSkillLevel(Skill.RANGED);
		int magic = Rs2Player.getRealSkillLevel(Skill.MAGIC);
		int melee = (attack + strength) / 2;
		if (ranged >= melee && ranged >= magic) {
			return CombatLoadoutStyle.RANGED;
		}
		if (magic >= melee) {
			return CombatLoadoutStyle.MAGE;
		}
		return CombatLoadoutStyle.MELEE;
	}

	private boolean ensureStartupLoadoutReady() {
		if (this.startupLoadoutChecked) {
			return false;
		}
		if (!Rs2Player.hasCompletedTutorialIsland()) {
			return false;
		}
		if (isPlayerInCombat(Rs2Player.getLocalPlayer())) {
			this.status = "Startup loadout: waiting for combat to end";
			return true;
		}
		if (this.preferredLoadoutStyle == null) {
			this.preferredLoadoutStyle = determinePreferredLoadoutStyle();
			this.log("Startup loadout: selected " + this.preferredLoadoutStyle
					+ " (Atk=" + Rs2Player.getRealSkillLevel(Skill.ATTACK)
					+ ", Str=" + Rs2Player.getRealSkillLevel(Skill.STRENGTH)
					+ ", Def=" + Rs2Player.getRealSkillLevel(Skill.DEFENCE)
					+ ", Rng=" + Rs2Player.getRealSkillLevel(Skill.RANGED)
					+ ", Mag=" + Rs2Player.getRealSkillLevel(Skill.MAGIC) + ")");
		}

		switch (this.preferredLoadoutStyle) {
			case RANGED:
				return ensureRangedStartupLoadout();
			case MAGE:
				return ensureMageStartupLoadout();
			case MELEE:
			default:
				return ensureMeleeStartupLoadout();
		}
	}

	private boolean ensureRangedStartupLoadout() {
		SelfSufficientStartup ss = this.selfSufficientStartup;
		ss.setTrainingStyle(SelfSufficientStartup.TrainingStyle.RANGED);
		ss.equipOwnedGearFromInventory();
		List<String> missing = ss.missingGearNames();
		boolean needsBank = !missing.isEmpty() || ss.hasUnwornRangedUpgradeAvailable();
		if (!needsBank) {
			this.startupLoadoutChecked = true;
			this.status = "Startup loadout ready (RANGED)";
			this.log("Startup loadout: ranged gear and ammo already equipped/owned");
			return false;
		}

		if (System.currentTimeMillis() < this.nextStartupLoadoutCheckMs) {
			this.status = "Startup loadout: waiting before bank retry";
			return true;
		}

		this.status = "Startup loadout: banking for ranged gear";
		if (!Rs2Bank.isOpen()) {
			Rs2Bank.walkToBankAndUseBank();
			if (!Global.sleepUntil(Rs2Bank::isOpen, 8000)) {
				this.log("Startup loadout: failed to open bank for ranged setup");
				this.nextStartupLoadoutCheckMs = System.currentTimeMillis() + 3000L;
				return true;
			}
		}

		// Equip what we already have, then withdraw missing/upgrades.
		ss.equipOwnedGearFromInventory();
		ss.withdrawLoadoutFromBank();
		Global.sleep(250, 450);
		ss.equipOwnedGearFromInventory();
		boolean equippedMithril = ss.equipFfaAmmoIfPresent();
		missing = ss.missingGearNames();
		boolean ammoMissing = ss.mithrilArrows() <= 0 && !Rs2Equipment.isWearing(MITHRIL_ARROW_ID) && !Rs2Equipment.isWearing(884);
		boolean stillMissing = !missing.isEmpty() || (ammoMissing && !equippedMithril);

		if (Rs2Bank.isOpen()) {
			Rs2Bank.closeBank();
			Global.sleepUntil(() -> !Rs2Bank.isOpen(), 3000);
		}

		if (stillMissing) {
			this.startupLoadoutChecked = true;
			this.selfSufficientStartupDecided = true;
			this.selfSufficientStartupDone = false;
			this.selfSufficientStartup.reset();
			this.selfSufficientStartup.setTrainingStyle(SelfSufficientStartup.TrainingStyle.RANGED);
			this.selfSufficientStartup.detectAndSetPhase();
			this.status = "Startup loadout incomplete - running self-sufficient ranged setup";
			this.log("Startup loadout: missing ranged gear/ammo " + missing + " - falling back to self-sufficient startup");
			return false;
		}

		this.startupLoadoutChecked = true;
		this.status = "Startup loadout ready (RANGED)";
		this.log("Startup loadout: ranged gear equipped from bank");
		return false;
	}

	private boolean ensureMageStartupLoadout() {
		SelfSufficientStartup ss = this.selfSufficientStartup;
		ss.setTrainingStyle(SelfSufficientStartup.TrainingStyle.MAGE);
		List<String> missing = ss.missingGearNames();
		boolean hasRunes = ss.hasMageSupplies() || Rs2Inventory.hasItem("Mind rune");
		if (missing.isEmpty() && hasRunes) {
			this.startupLoadoutChecked = true;
			this.status = "Startup loadout ready (MAGE)";
			this.log("Startup loadout: mage gear and runes already equipped/owned");
			return false;
		}
		this.status = "Startup loadout: banking for mage gear";
		if (!Rs2Bank.isOpen()) {
			Rs2Bank.walkToBankAndUseBank();
			if (!Global.sleepUntil(Rs2Bank::isOpen, 8000)) {
				this.nextStartupLoadoutCheckMs = System.currentTimeMillis() + 3000L;
				return true;
			}
		}
		ss.equipOwnedGearFromInventory();
		ss.withdrawLoadoutFromBank();
		ss.withdrawMageRunesFromBankIfAvailable();
		Global.sleep(250, 450);
		ss.equipOwnedGearFromInventory();
		if (Rs2Bank.isOpen()) {
			Rs2Bank.closeBank();
			Global.sleepUntil(() -> !Rs2Bank.isOpen(), 3000);
		}
		missing = ss.missingGearNames();
		if (!missing.isEmpty() || !ss.hasMageSupplies()) {
			this.startupLoadoutChecked = true;
			this.selfSufficientStartupDecided = true;
			this.selfSufficientStartupDone = false;
			this.selfSufficientStartup.reset();
			this.selfSufficientStartup.setTrainingStyle(SelfSufficientStartup.TrainingStyle.MAGE);
			this.selfSufficientStartup.detectAndSetPhase();
			this.status = "Startup loadout incomplete - running self-sufficient mage setup";
			this.log("Startup loadout: missing mage gear/runes " + missing + " - falling back to self-sufficient startup");
			return false;
		}
		this.startupLoadoutChecked = true;
		this.status = "Startup loadout ready (MAGE)";
		this.log("Startup loadout: mage gear equipped from bank");
		return false;
	}

	private boolean ensureMeleeStartupLoadout() {
		SelfSufficientStartup ss = this.selfSufficientStartup;
		ss.equipOwnedMeleeGearFromInventory();
		List<String> missing = ss.missingMeleeEquippedLoadoutNames();
		if (missing.isEmpty()) {
			this.startupLoadoutChecked = true;
			this.status = "Startup loadout ready (MELEE)";
			this.log("Startup loadout: melee gear already equipped");
			return false;
		}
		this.status = "Startup loadout: banking for melee gear";
		if (!Rs2Bank.isOpen()) {
			Rs2Bank.walkToBankAndUseBank();
			if (!Global.sleepUntil(Rs2Bank::isOpen, 8000)) {
				this.nextStartupLoadoutCheckMs = System.currentTimeMillis() + 3000L;
				return true;
			}
		}
		ss.withdrawMeleeLoadoutFromBank();
		Global.sleep(250, 450);
		ss.equipOwnedMeleeGearFromInventory();
		if (Rs2Bank.isOpen()) {
			Rs2Bank.closeBank();
			Global.sleepUntil(() -> !Rs2Bank.isOpen(), 3000);
		}
		missing = ss.missingMeleeEquippedLoadoutNames();
		if (!missing.isEmpty()) {
			this.startupLoadoutChecked = true;
			// No melee self-sufficient builder exists; continue with best effort.
			this.log("Startup loadout: melee gear still missing " + missing + " - continuing with available gear");
			return false;
		}
		this.startupLoadoutChecked = true;
		this.status = "Startup loadout ready (MELEE)";
		this.log("Startup loadout: melee gear equipped from bank");
		return false;
	}

	private void setNextPreventLogout() {
		long delay = 150000L + (long) (Math.random() * (double) 120000.0F);
		this.nextActionTime = System.currentTimeMillis() + delay;
	}

	private void performAntiban() {
		long now = System.currentTimeMillis();
		if (now < this.nextAntiBanAtMs) {
			return;
		}
		try {
			this.onAction();
			long runtime = now - fatigueStart;
			double fatigueF = this.getFatigueFactor(runtime);
			long fatiguePenalty = (long) (fatigueF * 500L);
			this.nextAntiBanAtMs = now
					+ Rs2Random.between((int) ANTIBAN_MIN_INTERVAL_MS, (int) ANTIBAN_MAX_INTERVAL_MS)
					+ fatiguePenalty;

			Rs2PlayerModel localPlayer = Rs2Player.getLocalPlayer();
			WorldPoint tile = localPlayer == null ? null : localPlayer.getWorldLocation();
			boolean inFfaArena = tile != null && this.IN_FFA.contains(tile) && !this.SAFE_ZONE.contains(tile);
			if (inFfaArena || isPlayerInCombat(localPlayer)) {
				this.performShortAntiBan();
				return;
			}

			if (this.simulateHumanError()) {
				this.status = "Brief glance";
				Point cur = Microbot.getMouse().getMousePosition();
				if (cur != null) {
					naturalMouseMovement(
							Math.max(0, Math.min(765, cur.x + Rs2Random.between(-120, 120))),
							Math.max(0, Math.min(503, cur.y + Rs2Random.between(-80, 80))));
				}
				this.sleepWithFatigue(350, 900);
				return;
			}
			int fatigueVariance = this.getCurrentFatigueLevel();
			if (fatigueVariance > 100 && Rs2Random.between(0, 100) < 15) {
				this.sleepWithFatigue(500, 2000);
				return;
			}

			double contextualChance = fatigueF > 8.0 ? 0.50 : fatigueF > 4.0 ? 0.35 : 0.25;
			if (ThreadLocalRandom.current().nextDouble() < contextualChance) {
				HumanBehavior.AntiBanSuggestion suggestion = getContextualAntiBanAction(fatigueF);
				if (suggestion != null) {
					executeAntiBanSuggestion(suggestion.action);
					return;
				}
			}
			int roll = Rs2Random.between(1, 500);
			if (roll <= 180) {
				this.sleepWithFatigue(2000, 8000);
			} else if (roll <= 265) {
				this.pseudoAfk();
			} else if (roll <= 290) {
				this.stretchMicrobreak();
			} else if (roll <= 335) {
				if (Rs2Random.between(0, 100) < 50) {
					this.checkEquipmentTab();
				} else {
					this.sleepWithFatigue(2000, 8000);
				}
			} else if (roll <= 365) {
				this.idleAtSelectedArea();
			} else if (roll <= 400) {
				this.doubleTabCycle();
			} else if (roll <= 455) {
				Microbot.naturalMouse.moveOffScreen();
				this.sleepWithFatigue(2000, 5000);
			} else {
				this.sleepWithFatigue(3000, 10000);
			}
			if (Rs2Random.between(0, 6) == 0) {
				sendDiscordEmbed("Running Anti-Ban routine");
			}
		} catch (RuntimeException ex) {
			this.log("Antiban interrupted: " + ex.getMessage());
		}
	}

	private void performShortAntiBan() {
		Rs2PlayerModel local = Rs2Player.getLocalPlayer();
		if (isPlayerInCombat(local)) {
			return;
		}
		int roll = Rs2Random.between(1, 101);
		if (roll <= 28) {
			this.lookAround();
		} else if (roll <= 52) {
			Point cur = Microbot.getMouse().getMousePosition();
			if (cur != null) {
				int nx = Math.max(0, Math.min(765, cur.x + Rs2Random.between(-25, 26)));
				int ny = Math.max(0, Math.min(503, cur.y + Rs2Random.between(-20, 21)));
				if (Math.abs(nx - cur.x) + Math.abs(ny - cur.y) > 1) {
					naturalMouseMovement(nx, ny);
				}
			}
			this.sleepCombat(100, 320);
		} else if (roll <= 76) {
			InterfaceTab current = Rs2Tab.getCurrentTab();
			int tabRoll = ThreadLocalRandom.current().nextInt(4);
			InterfaceTab glance = tabRoll == 0 ? InterfaceTab.EQUIPMENT
					: tabRoll == 1 ? InterfaceTab.PRAYER
					: tabRoll == 2 ? InterfaceTab.COMBAT : InterfaceTab.INVENTORY;
			if (current != null && glance != current && Rs2Tab.switchTo(glance)) {
				this.sleepCombat(130, 350);
				Rs2Tab.switchTo(current);
			}
		} else if (roll <= 90) {
			Point cur = Microbot.getMouse().getMousePosition();
			if (cur != null) {
				int nx = Math.max(0, Math.min(765, cur.x + Rs2Random.between(-8, 9)));
				int ny = Math.max(0, Math.min(503, cur.y + Rs2Random.between(-8, 9)));
				if (nx != cur.x || ny != cur.y) {
					Microbot.getMouse().move(new net.runelite.api.Point(nx, ny));
				}
			}
		} else {
			this.sleepCombat(130, 350);
		}
	}

	private void executeAntiBanSuggestion(String action) {
		long now = System.currentTimeMillis();
		long runtime = now - fatigueStart;
		double fatigueF = this.getFatigueFactor(runtime);
		switch (action) {
			case "camera_turn":
				break;
			case "tab_cycle":
				this.doubleTabCycle();
				break;
			case "microbreak":
				this.stretchMicrobreak();
				break;
			case "prayer_check":
				if (Rs2Tab.switchTo(InterfaceTab.PRAYER)) {
					this.sleepWithFatigue(400, 1200);
					Rs2Tab.switchTo(InterfaceTab.INVENTORY);
				}
				break;
			case "equipment_check":
				this.checkEquipmentTab();
				break;
			case "right_click_drag":
				this.rightClickDrag();
				break;
			case "world_map":
				this.openWorldMap();
				break;
			case "spellbook_check":
				this.checkSpellbook();
				break;
			case "emote_check":
				this.emoteTabHover();
				break;
			default:
				this.sleepWithFatigue((int) (300 * (1.0 + fatigueF * 0.04)), (int) (1000 * (1.0 + fatigueF * 0.04)));
		}
	}

	private void runTrackerScans() {
		this.hillScanActive = true;
		this.status = "Trackers Scan: starting";
		this.log("Trackers Scan started - Ignoring anti-lures temporarily.");
		sendDiscordEmbed("Updating Trackers..");

		try {
			WorldArea[] scanAreas = {this.AT_LOBBY, this.areaMap.get("Portal"), this.areaMap.get("Hills")};
			String[] scanAreaNames = {"Lobby", "Portal", "Hills"};

			for (int i = 0; i < scanAreas.length; i++) {
				WorldArea destArea = scanAreas[i];
				String areaName = scanAreaNames[i];
				if (destArea == null) {
					this.log("Trackers Scan: could not find area for " + areaName);
					continue;
				}

				this.status = "Trackers Scan: walking to " + areaName;
				Rs2PlayerModel localPlayer = Rs2Player.getLocalPlayer();
				if (!playerExists(localPlayer)) {
					this.log("Trackers Scan: local player not ready");
					return;
				}

				WorldPoint destTile = randomAreaTile(destArea);
				int maxAttempts = 10;
				for (int attempt = 0; attempt < maxAttempts; attempt++) {
					localPlayer = Rs2Player.getLocalPlayer();
					if (!playerExists(localPlayer)) break;
					if (localPlayer.getWorldLocation() != null && destArea.contains(localPlayer.getWorldLocation())) break;
					Rs2Walker.walkTo(destTile);
					this.sleepWithFatigue(1200, 2500);
				}

				localPlayer = Rs2Player.getLocalPlayer();
				if (playerExists(localPlayer)
						&& localPlayer.getWorldLocation() != null && destArea.contains(localPlayer.getWorldLocation())) {
					this.status = "Trackers Scan: scanning at " + areaName;
					this.log("Trackers Scan: performing full tracker scan/save at " + areaName);
					sessionTracker.recordScan();
					sessionTracker.tickSave();
					this.scanNonTargets(localPlayer);
					nonTargetTracker.tickSave();
					miaTracker.tickSave();
					playerStats.save();
					this.sleepWithFatigue(500, 1500);
					this.log("Trackers Scan: " + areaName + " scan complete");
				} else {
					this.log("Trackers Scan: failed to reach " + areaName);
				}
			}

			Rs2PlayerModel localPlayer = Rs2Player.getLocalPlayer();
			if (playerExists(localPlayer)) {
				this.status = "Trackers Scan: updating tracker info";
				this.log("Trackers Scan: updating all tracker info for GUI");
				this.readMainUserFile();
				this.loadList();
				this.scanNonTargets(localPlayer);
				this.sessionTracker.recordScan();
				this.sessionTracker.tickSave();
				this.nonTargetTracker.tickSave();
				this.playerStats.updateXpEarned();
				this.playerStats.save();
				this.aiAssistant.saveModel();
				this.saveTrackerInfo();
				this.sleepWithFatigue(300, 800);
			}
		} finally {
			this.hillScanActive = false;
			this.trackerScanRequested = false;
			this.status = "Trackers Scan finished";
			this.resetUpdateTrackersToggle();
		}
	}

	private void resetUpdateTrackersToggle() {
		try {
			if (Microbot.getConfigManager() != null) {
				Microbot.getConfigManager().setConfiguration(
						ViruzFFABotConfig.configGroup, "updateTrackers", false);
			}
		} catch (Exception e) {
			this.log("Could not reset Update Trackers toggle: " + e.getMessage());
		}
	}

	private void postCombatGlance() {
		this.status = "Quick equipment check";
		this.log(this.status);
		if (Rs2Random.between(0, 100) < 50) {
			if (Rs2Tab.switchTo(InterfaceTab.INVENTORY)) {
				this.sleepCombat(120, 320);
				Rs2ItemModel food = Rs2Inventory.get(i -> i != null && i.getName() != null
						&& (i.getName().toLowerCase(Locale.ROOT).contains("shark")
						|| i.getName().toLowerCase(Locale.ROOT).contains("lobster")
						|| i.getName().toLowerCase(Locale.ROOT).contains("swordfish")
						|| i.getName().toLowerCase(Locale.ROOT).contains("monkfish")));
				if (food != null) {
					int slot = food.getSlot();
					int col = slot % 4;
					int row = slot / 4;
					naturalMouseMovement(
							566 + col * 42 + Rs2Random.between(-6, 6),
							214 + row * 36 + Rs2Random.between(-6, 6));
					this.sleepCombat(90, 220);
				}
			}
		} else {
			if (Rs2Tab.switchTo(InterfaceTab.EQUIPMENT)) {
				this.sleepCombat(120, 320);
				Rs2ItemModel weapon = Rs2Equipment.get(EquipmentInventorySlot.WEAPON);
				if (weapon != null) {
					naturalMouseMovement(Rs2Random.between(600, 660), Rs2Random.between(150, 200));
					this.sleepCombat(120, 320);
				}
			}
		}
		if (Rs2Random.between(0, 100) < 20) {
			Rs2Tab.switchTo(InterfaceTab.COMBAT);
			this.sleepCombat(80, 220);
			Rs2Tab.switchTo(InterfaceTab.INVENTORY);
		}
	}

	private boolean hasAttackableTargetNow(Rs2PlayerModel localPlayer) {
		if (!playerExists(localPlayer)) {
			return false;
		}
		WorldPoint localTile = localPlayer.getWorldLocation();
		if (localTile == null) {
			return false;
		}
		String localName = localPlayer.getName() == null
				? "" : localPlayer.getName().toLowerCase(Locale.ROOT).trim();
		boolean localInSafeZone = this.SAFE_ZONE.contains(localTile);
		return getPlayers(p -> this.isTargetValid(p, localPlayer, localName, localTile, localInSafeZone)
				&& isTargetOnCooldown(p.getName())).anyMatch(p -> true);
	}

	private boolean isInActiveFfaArena() {
		Rs2PlayerModel local = Rs2Player.getLocalPlayer();
		if (local == null) {
			return false;
		}
		WorldPoint tile = local.getWorldLocation();
		return tile != null && this.IN_FFA.contains(tile) && !this.SAFE_ZONE.contains(tile);
	}

	private void sleepCombat(int minMillis, int maxMillis) {
		if (maxMillis <= minMillis) {
			maxMillis = minMillis + 1;
		}
		long runtime = System.currentTimeMillis() - this.fatigueStart;
		double fatigueFactor = this.getFatigueFactor(runtime);
		double scale = 1.0 + Math.min(fatigueFactor * 0.012, 0.18);
		double jitter = 0.92 + ThreadLocalRandom.current().nextDouble() * 0.16;
		int total = (int) Math.round(Rs2Random.between(minMillis, maxMillis) * scale * jitter);
		total = Math.max(10, Math.min(total, 650));
		int elapsed = 0;
		while (elapsed < total) {
			int chunk = Math.min(total - elapsed, Rs2Random.between(20, 85));
			Global.sleep(chunk);
			elapsed += chunk;
		}
	}

	private void sleepWithFatigue(int minMillis, int maxMillis) {
		if (maxMillis <= minMillis) {
			maxMillis = minMillis + 1;
		}

		long now = System.currentTimeMillis();
		boolean responsiveContext = this.isAttacking()
				|| this.isInActiveFfaArena()
				|| isPlayerInCombat(Rs2Player.getLocalPlayer());
		long runtime = now - this.fatigueStart;
		double fatigueFactor = this.getFatigueFactor(runtime);

		if (now > this.nextEnergyBoostCheck) {
			double boostChance = 0.02 + (this.sessionFatiguePeak > 12.0 ? 0.04 : 0.0);
			if (ThreadLocalRandom.current().nextDouble() < boostChance) {
				double boostValue = 0.3 + ThreadLocalRandom.current().nextDouble() * 1.2;
				this.energyBoost = Math.min(3.0, this.energyBoost + boostValue);
				this.log("Energy surge! Level: " + String.format("%.2f", this.energyBoost));
				this.lastEnergyBoostTime = now;
				this.nextAfkBreakTime += (long) (boostValue * 300000.0);
			}
			this.nextEnergyBoostCheck = now + Rs2Random.between(300000, 900000);
		}

		if (this.energyBoost > 0.01) {
			double decayHours = (double) (now - this.lastEnergyBoostTime) / 3600000.0;
			this.energyBoost = Math.max(0.0, this.energyBoost * Math.exp(-decayHours * 12.0) - 0.005);
			this.lastEnergyBoostTime = now;
		}

		if (now > this.fatigueSpikeCheckTime && fatigueFactor > 5.0 && ThreadLocalRandom.current().nextDouble() < 0.025) {
			this.fatigueSpikeMagnitude = 0.3 + ThreadLocalRandom.current().nextDouble() * 0.7;
			this.fatigueSpikeEndTime = now + (long) (Rs2Random.between(30000, 120000) * (1.0 + fatigueFactor * 0.04));
			this.log("Fatigue spike! +" + String.format("%.2f", this.fatigueSpikeMagnitude) + " for " + ((this.fatigueSpikeEndTime - now) / 1000) + "s");
			this.fatigueSpikeCheckTime = now + Rs2Random.between(300000, 600000);
		}

		if (now > this.nextFatigueCheck && ThreadLocalRandom.current().nextDouble() < 0.008 && fatigueFactor > 3.0) {
			this.performanceStreakBoost = 0.5 + ThreadLocalRandom.current().nextDouble() * 0.8;
			this.performanceStreakEndTime = now + Rs2Random.between(120000, 300000);
			this.log("Second wind! Performance streak boost: +" + String.format("%.2f", this.performanceStreakBoost));
			this.nextFatigueCheck = now + Rs2Random.between(600000, 1800000);
		}

		if (now > this.nextUltradianUpdateMs) {
			this.ultradianPhase = ThreadLocalRandom.current().nextDouble() * Math.PI * 2.0;
			this.nextUltradianUpdateMs = now + Rs2Random.between(600000, 1200000);
		}

		double attentionBase = 0.75 + 0.25 * Math.sin((double) runtime / 1800000.0);
		double fatiguePenalty = fatigueFactor * 0.015;
		double energyBonus = this.energyBoost * 0.05;
		double streakBonus = (now < this.performanceStreakEndTime) ? this.performanceStreakBoost * 0.1 : 0.0;
		double attention = Math.min(1.15, Math.max(0.55, attentionBase - fatiguePenalty + energyBonus + streakBonus));

		int baseSleep = Rs2Random.between(minMillis, maxMillis);
		double fatigueMult = 1.0 + Math.min(fatigueFactor * 0.035, 0.7);
		double attentionMult = 1.0 + (1.0 - attention) * 0.5;
		double variance = Math.exp(ThreadLocalRandom.current().nextGaussian() * 0.08);
		int total = (int) ((double) baseSleep * fatigueMult * attentionMult * variance);

		if (now < this.fatigueSpikeEndTime) {
			total = (int) (total * (1.0 + this.fatigueSpikeMagnitude * 0.3));
		}

		if (this.energyBoost > 0.5) {
			total = (int) (total * Math.max(0.6, 1.0 - this.energyBoost * 0.08));
		}

		if (!responsiveContext && ThreadLocalRandom.current().nextDouble() < 0.005 + fatigueFactor * 0.002) {
			total += Rs2Random.between(500, 3000);
		}

		total = Math.max(50, Math.min(total, 15000));

		int elapsed = 0;
		while (elapsed < total) {
			int chunkSize = Rs2Random.between(30, 180);
			int chunk = Math.min(total - elapsed, chunkSize);
			Global.sleep(chunk);
			elapsed += chunk;

			if (responsiveContext) {
				continue;
			}

			double microMoveChance = 0.0008 + fatigueFactor * 0.0003;
			if (ThreadLocalRandom.current().nextDouble() < microMoveChance) {
				Point p = Microbot.getMouse().getMousePosition();
				if (p != null) {
					int dx = Rs2Random.between(-6, 6);
					int dy = Rs2Random.between(-6, 6);
					if (Math.abs(dx) + Math.abs(dy) > 1) {
						Microbot.getMouse().move(new net.runelite.api.Point(
								Math.max(0, Math.min(765, p.x + dx)),
								Math.max(0, Math.min(503, p.y + dy))));
					}
				}
			}

			if (total > 2000 && ThreadLocalRandom.current().nextDouble() < 0.0008 + fatigueFactor * 0.0002) {
				int gazeX = Rs2Random.between(100, 650);
				int gazeY = Rs2Random.between(50, 450);
				naturalMouseMovement(gazeX, gazeY);
				Global.sleep(Rs2Random.between(200, 600));
				Point cur = Microbot.getMouse().getMousePosition();
				if (cur != null && cur.x > 50 && cur.x < 715 && cur.y > 30 && cur.y < 480) {
					naturalMouseMovement(cur.x + Rs2Random.between(-3, 3),
							cur.y + Rs2Random.between(-3, 3));
				}
			}

			if (total > 3000 && ThreadLocalRandom.current().nextDouble() < 0.0004 + fatigueFactor * 0.00015) {
				rotateCameraTo(
						getCameraYawDegrees() + Rs2Random.between(-8, 8),
						Rs2Camera.getPitch() + Rs2Random.between(-5, 5)
				);
				Global.sleep(Rs2Random.between(150, 400));
			}

			if (ThreadLocalRandom.current().nextDouble() < 0.003 + fatigueFactor * 0.0003) {
				Global.sleep(Rs2Random.between(50, 150));
			}
		}

		if (!responsiveContext
				&& Rs2Random.between(0, 1000) < 1 + (int) (fatigueFactor * 0.05) + (this.energyBoost > 2.0 ? 1 : 0)) {
			this.performAntiban();
		}

		++this.actionsSinceBreak;
		double fatigueAdjust = Math.max(0.55, 1.0 - fatigueFactor * 0.008);
		int actionsLimit = (int) ((Rs2Random.between(25, 60) + this.energyBoost * 20) * fatigueAdjust / (1.0 + fatigueFactor * 0.02));
		if (this.actionsSinceBreak > actionsLimit && !responsiveContext) {
			int maxBreak = (int) Math.min(5000.0, 1000.0 + fatigueFactor * 250.0);
			Global.sleep(Rs2Random.between(500, maxBreak));
			this.actionsSinceBreak = 0;
			if (Rs2Random.between(0, 100) < 3 + (int) (fatigueFactor * 0.15)) {
				this.performAntiban();
			}
		}
	}

	double getFatigueFactor(long runtime) {
		if (runtime <= 0) return 0.0;
		double hours = (double) runtime / 3600000.0;
		long now = System.currentTimeMillis();

		double effectiveHours = Math.max(0.0, hours - 1.5);
		double baseFatigue = 15.0 / (1.0 + Math.exp(4.5 - effectiveHours * 0.5));

		double ultradianAmp = 0.2 + baseFatigue * 0.03;
		double ultradianCycle = ultradianAmp * Math.sin(hours * 2.0 * Math.PI / 1.5 + this.ultradianPhase);

		double fatigue = getFatigue(now, baseFatigue, ultradianCycle);

		if (fatigue > this.sessionFatiguePeak) {
			this.sessionFatiguePeak = fatigue;
		}

		return fatigue;
	}

	private double getFatigue(long now, double baseFatigue, double ultradianCycle) {
		double microFatigue = Math.min(1.5, this.actionsSinceBreak * 0.015);

		double recovery = 0.0;
		long idleDuration = now - this.lastAttackAttemptAtMs;
		if (idleDuration > 8000) {
			double idleMinutes = Math.min(idleDuration / 60000.0, 10.0);
			recovery = Math.min(2.5, idleMinutes * 0.12);
		}

		double spike = (now < this.fatigueSpikeEndTime) ? this.fatigueSpikeMagnitude : 0.0;

		double streakBoost = (now < this.performanceStreakEndTime) ? this.performanceStreakBoost : 0.0;

		double energyReduction = this.energyBoost * 0.8;

		double fatigue = baseFatigue + ultradianCycle + microFatigue + spike
				- recovery - energyReduction - streakBoost;
		return Math.max(0.0, Math.min(20.0, fatigue));
	}

	private void pseudoAfk() {
		this.status = "Looking away";
		this.log(this.status);
		Microbot.naturalMouse.moveOffScreen();
		this.sleepWithFatigue(3000, 8000);
		if (Rs2Random.between(0, 100) < 30) {
			rotateCameraTo(getCameraYawDegrees() + Rs2Random.between(-25, 25), Rs2Camera.getPitch() + Rs2Random.between(-15, 15));
		}
	}

	private void stretchMicrobreak() {
		this.status = "Micro break";
		this.log(this.status);
		Microbot.naturalMouse.moveOffScreen();
		this.sleepWithFatigue(4000, 10000);
        Rs2Random.between(0, 100);
    }

	private void doubleTabCycle() {
		this.status = "Flicking through tabs";
		InterfaceTab[] order = {
				InterfaceTab.INVENTORY, InterfaceTab.PRAYER, InterfaceTab.MAGIC, InterfaceTab.COMBAT,
				InterfaceTab.EQUIPMENT, InterfaceTab.SKILLS, InterfaceTab.QUESTS, InterfaceTab.FRIENDS,
				InterfaceTab.CHAT, InterfaceTab.SETTINGS, InterfaceTab.MUSIC, InterfaceTab.LOGOUT
		};
		int startIdx = Rs2Random.between(0, order.length - 2);
		InterfaceTab open = Rs2Tab.getCurrentTab();
		if (open != null) {
			InterfaceTab first = order[startIdx];
			if (first != open) {
				Rs2Tab.switchTo(first);
				this.sleepWithFatigue(150, 450);
			}
			InterfaceTab second = order[startIdx + 1];
			if (second != first) {
				Rs2Tab.switchTo(second);
				this.sleepWithFatigue(200, 500);
			}
			Rs2Tab.switchTo(open);
			this.sleepWithFatigue(200, 600);
		}
	}

	private void rightClickDrag() {
		this.status = "Right-click dragging";
		int startX = Rs2Random.between(200, 500);
		int startY = Rs2Random.between(150, 350);
		int endX = startX + ThreadLocalRandom.current().nextInt(-35, 36);
		int endY = startY + ThreadLocalRandom.current().nextInt(-35, 36);
		naturalMouseMovement(startX, startY);
		Global.sleep(Rs2Random.between(100, 300));
		Point pos = Microbot.getMouse().getMousePosition();
		if (pos != null) {
			Microbot.getMouse().click(new net.runelite.api.Point(pos.x, pos.y), true);
			this.sleepWithFatigue(80, 200);
			naturalMouseMovement(endX, endY);
			Global.sleep(Rs2Random.between(60, 180));
			Microbot.getMouse().click();
		}
		this.sleepWithFatigue(100, 300);
	}

	private void openWorldMap() {
		this.status = "Checking world map";
		Rectangle mmBounds = Microbot.getClientThread().runOnClientThreadOptional(() -> {
			Widget mm = net.runelite.client.plugins.microbot.util.walker.Rs2MiniMap.getMinimapDrawWidget();
			return mm == null ? null : mm.getBounds();
		}).orElse(null);
		if (mmBounds == null) {
			mmBounds = new Rectangle(600, 20, 120, 120);
		}
		naturalMouseMovement(mmBounds.x + mmBounds.width / 2, mmBounds.y + mmBounds.height / 2);
		Global.sleep(Rs2Random.between(400, 1200));
		if (Rs2Random.between(0, 100) < 30) {
			Microbot.getMouse().click();
			Global.sleep(Rs2Random.between(200, 600));
		}
	}

	private void idleAtSelectedArea() {
		Rs2PlayerModel local = Rs2Player.getLocalPlayer();
		WorldPoint current = local == null ? null : local.getWorldLocation();
		if (this.currentArea != null && current != null && this.currentArea.contains(current)) {
			this.status = "Waiting for targets at " + getAreaNameFor(this.currentArea);
		} else {
			this.status = "Waiting";
		}
		this.sleepWithFatigue(1200, 2800);
	}

	private void checkSpellbook() {
		this.status = "Checking spellbook";
		if (Rs2Tab.switchTo(InterfaceTab.MAGIC)) {
			Global.sleep(Rs2Random.between(500, 1300));
			int spX = Rs2Random.between(100, 600);
			int spY = Rs2Random.between(100, 350);
			naturalMouseMovement(spX, spY);
			Global.sleep(Rs2Random.between(400, 1000));
			Rs2Tab.switchTo(InterfaceTab.INVENTORY);
		}
	}

	private void climbdownStairs() {
		Rs2PlayerModel localPlayer = Rs2Player.getLocalPlayer();
		if (localPlayer == null) return;
		WorldPoint loc = localPlayer.getWorldLocation();
		if (loc == null) return;
		if (loc.getPlane() == 1) {
			this.log("Player is on an upper level (Z=1). Searching for climbable object...");
			Rs2TileObjectModel climbableObject = this.findClimbableObject();
			if (climbableObject != null) {
				String objName = tileObjectName(climbableObject);
				this.log("Found climbable object: " + objName + " at " + climbableObject.getWorldLocation());
				String climbOption = tileObjectHasAction(climbableObject, "Climb-down") ? "Climb-down" : this.getFallbackClimbOption(climbableObject);
				if (climbOption != null) {
					this.log("Using action: " + climbOption + " on " + objName);
					if (climbableObject.click(climbOption)) {
						Global.sleepUntil(() -> {
							Rs2PlayerModel p = Rs2Player.getLocalPlayer();
							WorldPoint w = p == null ? null : p.getWorldLocation();
							return w != null && w.getPlane() == 0;
						}, 5000);
					}
					localPlayer = Rs2Player.getLocalPlayer();
					WorldPoint w2 = localPlayer == null ? null : localPlayer.getWorldLocation();
					if (w2 != null && w2.getPlane() == 0) {
						this.log("Successfully climbed down. Returning to combat area");
						this.gotoArea();
					} else {
						this.log("Failed to climb down.");
					}
				} else {
					this.log("No valid climb option found for " + objName);
				}
			} else {
				this.log("No climbable objects found on Z=1.");
			}
		}
	}

	private Rs2TileObjectModel findClimbableObject() {
		String[] names = {"Stairs", "Ladder", "Staircase", "Spiral staircase", "Trapdoor"};
		for (String name : names) {
			Rs2TileObjectModel obj = Microbot.getRs2TileObjectCache().query()
					.where(o -> o.getTileObjectType() == TileObjectType.GAME)
					.withName(name)
					.firstOnClientThread();
			if (obj != null) {
				return obj;
			}
		}
		return Microbot.getRs2TileObjectCache().query()
				.where(o -> o.getTileObjectType() == TileObjectType.GAME)
				.where(o -> tileObjectHasAction(o, "Climb-down"))
				.firstOnClientThread();
	}

	private String getFallbackClimbOption(Rs2TileObjectModel gameObject) {
		for (String action : new String[]{"Climb Down", "Climb", "Go-down"}) {
			if (tileObjectHasAction(gameObject, action)) {
				return action;
			}
		}
		return null;
	}

	private void avoidObstacles() {
		final long now = System.currentTimeMillis();
		if (now < nextObstacleAvoidMs) return;

		Rs2PlayerModel localPlayer = Rs2Player.getLocalPlayer();
		if (localPlayer == null) return;
		WorldPoint lt = localPlayer.getWorldLocation();
		if (lt == null) return;

		if (this.currentArea != null && this.currentArea.contains(lt)) return;
		if (isPlayerInCombat(localPlayer)) return;

		Rs2TileObjectModel obstacle = Microbot.getRs2TileObjectCache().query()
				.where(o -> o.getTileObjectType() == TileObjectType.GAME)
				.where(o -> tileObjectHasAction(o, "Climb-up") || tileObjectHasAction(o, "Climb-down"))
				.within(OBSTACLE_AVOID_RADIUS)
				.firstOnClientThread();
		if (obstacle == null) return;
		WorldPoint ot = obstacle.getWorldLocation();
		if (lt.distanceTo(ot) > OBSTACLE_AVOID_RADIUS) return;

		nextObstacleAvoidMs = now + OBSTACLE_AVOID_COOLDOWN_MS;
		this.log("Avoiding climbing obstacle");
		int dx = Integer.compare(lt.getX(), ot.getX());
		int dy = Integer.compare(lt.getY(), ot.getY());
		if (dx == 0 && dy == 0) {
			dx = Rs2Random.between(-1, 1);
			dy = Rs2Random.between(-1, 1);
			if (dx == 0 && dy == 0) dx = 1;
		}
		Rs2Walker.walkTo(lt.dx(dx * 2).dy(dy * 2), 1);
		Global.sleep(Rs2Random.between(800, 1500));
	}

	private void scanNonTargets(Rs2PlayerModel localPlayer) {
		if (localPlayer == null || localPlayer.getName() == null) return;
		String localName = localPlayer.getName().toLowerCase(Locale.ROOT).trim();
		String location = getLocationContext(localPlayer);
		long now = System.currentTimeMillis();
		List<Rs2PlayerModel> allPlayers = getPlayers(p -> p != null && p.getName() != null)
				.collect(Collectors.toList());
		for (Rs2PlayerModel p : allPlayers) {
			String playerName = p.getName();
			if (playerName == null) continue;
			String name = playerName.toLowerCase(Locale.ROOT).trim();
			if (name.equals(localName)) continue;
			reinstateMiaTarget(playerName);
			nonTargetTracker.record(p, location);
			aiAssistant.trackPlayer(playerName, p.getCombatLevel());
			if (this.attackSet.contains(name)) {
				miaTracker.recordSighting(playerName, location, now);
			}
		}
	}

	private String getLocationContext(Rs2PlayerModel localPlayer) {
		if (localPlayer == null) return "Unknown";
		WorldPoint tile = localPlayer.getWorldLocation();
		if (tile == null) return "Unknown";
		if (AT_LOBBY.contains(tile)) return "Lobby";
		if (SAFE_ZONE.contains(tile)) return "Safe zone";
		if (STUCK.contains(tile)) return "Stuck";
		if (IN_FFA.contains(tile)) {
			String areaName = "";
			for (Map.Entry<String, WorldArea> entry : areaMap.entrySet()) {
				if (entry.getValue().contains(tile)) {
					areaName = entry.getKey();
					break;
				}
			}
			if (!areaName.isEmpty()) return "FFA - " + areaName;
			return "FFA";
		}
		return "Unknown";
	}

	private boolean isMiaSuspended(String playerName) {
		return miaSuspendedTargets.contains(normalizeActorName(playerName));
	}

	private Set<String> getActiveAttackTargets() {
		if (miaSuspendedTargets.isEmpty()) {
			return attackSet;
		}
		Set<String> active = new HashSet<>(attackSet);
		active.removeAll(miaSuspendedTargets);
		return active;
	}

	private Set<String> getActiveFocusNames() {
		if (discordFocusEnabled && !discordFocusPlayerNames.isEmpty()) {
			return new HashSet<>(discordFocusPlayerNames);
		}
		if (focusPlayersEnabled && !focusPlayerNames.isEmpty()) {
			return new HashSet<>(focusPlayerNames);
		}
		return Collections.emptySet();
	}

	private void reinstateMiaTarget(String playerName) {
		String key = normalizeActorName(playerName);
		if (key.isEmpty() || !miaSuspendedTargets.remove(key)) {
			return;
		}
		this.log("MIA: " + playerName + " seen again, restored to active tracking");
		this.saveTrackerInfo();
	}

	private void recordMiaEngagement(String playerName, Rs2PlayerModel target, Rs2PlayerModel localPlayer, long now) {
		reinstateMiaTarget(playerName);
		if (playerName == null || target == null || localPlayer == null) return;
		String key = playerName.toLowerCase(Locale.ROOT).trim();
		if (key.isEmpty() || !this.attackSet.contains(key)) return;
		miaTracker.recordEngagement(playerName, getLocationContext(target), getLocationContext(localPlayer), now);
	}

	private void checkMiaTargets(long now) {
		miaTracker.prune(now, this.attackSet);
		if (!miaTracker.hasArmedTargets(now, this.attackSet)) {
			return;
		}
		if (now < this.nextMiaScanMs || this.hillScanActive) {
			return;
		}
		Rs2PlayerModel localPlayer = Rs2Player.getLocalPlayer();
		if (localPlayer == null || isPlayerInCombat(localPlayer)) {
			return;
		}
		this.runMiaVerificationScans();
		now = System.currentTimeMillis();
		this.nextMiaScanMs = now + Rs2Random.between((int) MIA_SCAN_MIN_INTERVAL_MS, (int) MIA_SCAN_MAX_INTERVAL_MS);
		List<MiaTracker.MiaAlert> alerts = miaTracker.collectDueAlerts(now, this.attackSet);
		for (MiaTracker.MiaAlert alert : alerts) {
			String message = alert.getName() + " has been MIA for more than 25 minutes.";
			String lastSeen = formatMiaLastSeen(alert.getLastSeenMs());
			try {
				DiscordWebhook.sendMiaAlert(alert.getName(), lastSeen, alert.getLocation(), message);
			} catch (Exception e) {
				log.info("Failed to send MIA alert: {}", e.getMessage());
			}
			String key = normalizeActorName(alert.getName());
			if (!key.isEmpty()) {
				miaSuspendedTargets.add(key);
			}
			this.log("MIA: " + alert.getName() + " last seen " + lastSeen + " at " + alert.getLocation()
					+ " - suspended from active tracking until seen again");
			this.status = "MIA: " + alert.getName();
		}
		if (!alerts.isEmpty()) {
			this.saveTrackerInfo();
		}
	}

	private void runMiaVerificationScans() {
		if (this.hillScanActive) {
			return;
		}
		this.hillScanActive = true;
		String previousStatus = this.status;
		this.status = "MIA verification scan";
		List<WorldArea> scanAreas = new ArrayList<>();
		List<String> scanAreaNames = new ArrayList<>();
		scanAreas.add(this.AT_LOBBY);
		scanAreaNames.add("Lobby");
		if (this.currentArea != null) {
			scanAreas.add(this.currentArea);
			scanAreaNames.add(this.selectedLocation);
		} else {
			this.log("MIA verification scan: no Location selected, only Lobby will be scanned");
		}
		this.log("MIA verification: scanning Lobby and "
				+ (this.currentArea != null ? this.selectedLocation : "no selected Location") + " only");
		try {
			for (int i = 0; i < scanAreas.size(); i++) {
				WorldArea destArea = scanAreas.get(i);
				String areaName = scanAreaNames.get(i);
				if (destArea == null) {
					this.log("MIA verification scan: could not find area for " + areaName);
					continue;
				}

				this.status = "MIA verification: walking to " + areaName;
				Rs2PlayerModel localPlayer = Rs2Player.getLocalPlayer();
				if (!playerExists(localPlayer)) {
					this.log("MIA verification scan: local player not ready");
					return;
				}

				WorldPoint destTile = randomAreaTile(destArea);
				int maxAttempts = 10;
				for (int attempt = 0; attempt < maxAttempts; attempt++) {
					localPlayer = Rs2Player.getLocalPlayer();
					if (!playerExists(localPlayer)) break;
					if (localPlayer.getWorldLocation() != null && destArea.contains(localPlayer.getWorldLocation())) break;
					Rs2Walker.walkTo(destTile);
					this.sleepWithFatigue(1200, 2500);
				}

				localPlayer = Rs2Player.getLocalPlayer();
				if (playerExists(localPlayer)
						&& localPlayer.getWorldLocation() != null && destArea.contains(localPlayer.getWorldLocation())) {
					this.status = "MIA verification: scanning at " + areaName;
					sessionTracker.recordScan();
					this.scanNonTargets(localPlayer);
					nonTargetTracker.tickSave();
					miaTracker.tickSave();
					this.sleepWithFatigue(500, 1500);
				} else {
					this.log("MIA verification scan: failed to reach " + areaName);
				}
			}
			miaTracker.saveTrackerInfo();
		} finally {
			this.hillScanActive = false;
			if (this.status != null && this.status.startsWith("MIA verification")) {
				this.status = previousStatus != null ? previousStatus : "Waiting";
			}
		}
	}

	private static String formatMiaLastSeen(long lastSeenMs) {
		if (lastSeenMs <= 0L) return "Unknown";
		long minutes = Math.max(0L, (System.currentTimeMillis() - lastSeenMs) / 60000L);
		String absolute = java.time.Instant.ofEpochMilli(lastSeenMs)
				.atZone(java.time.ZoneId.systemDefault())
				.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
		return absolute + " (" + minutes + "m ago)";
	}

	private List<String> readLines(Path path) throws IOException {
		try {
			return Files.readAllLines(path, StandardCharsets.UTF_8);
		} catch (java.nio.charset.MalformedInputException e) {
			this.log("Malformed UTF-8 input, trying ISO_8859_1");
			return Files.readAllLines(path, StandardCharsets.ISO_8859_1);
		}
	}

	private void removeDuplicateNames(String filePath) {
		try {
			Path fileLocation = get(filePath);
			if (!Files.exists(fileLocation)) {
				return;
			}
			if (filePath.toLowerCase(Locale.ROOT).endsWith(".json")) {
				removeDuplicateJsonNames(fileLocation);
				return;
			}
			List<String> lines = readLines(fileLocation);
			Set<String> uniqueLines = new LinkedHashSet<>();
			boolean modified = false;

			for (String line : lines) {
				String trimmed = line.trim();
				if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
					if (!uniqueLines.add(trimmed.toLowerCase())) {
						modified = true;
						this.log("Removing duplicate name: " + trimmed);
					}
				}
			}

			if (modified) {
				Files.write(fileLocation, uniqueLines, StandardCharsets.UTF_8);
				this.log(fileLocation.getFileName() + " updated: removed duplicates.");
			}
		} catch (Exception e) {
			this.log("Error in removeDuplicateNames: " + e);
		}
	}

	private void removeDuplicateJsonNames(Path fileLocation) {
		try {
			String json = Files.readString(fileLocation, StandardCharsets.UTF_8);
			if (json.isBlank()) {
				return;
			}
			com.google.gson.JsonElement root = new com.google.gson.JsonParser().parse(json);
			boolean modified = false;

			if (root.isJsonObject()) {
				com.google.gson.JsonObject obj = root.getAsJsonObject();
				for (String mapKey : new String[]{"profiles", "patterns"}) {
					if (obj.has(mapKey) && obj.get(mapKey).isJsonObject()) {
						com.google.gson.JsonObject map = obj.getAsJsonObject(mapKey);
						java.util.LinkedHashMap<String, com.google.gson.JsonObject> byLower = new java.util.LinkedHashMap<>();
						for (Map.Entry<String, com.google.gson.JsonElement> e : map.entrySet()) {
							if (!e.getValue().isJsonObject()) continue;
							String lower = e.getKey().toLowerCase(Locale.ROOT).trim();
							com.google.gson.JsonObject val = e.getValue().getAsJsonObject();
							com.google.gson.JsonObject existing = byLower.get(lower);
							if (existing == null) {
								byLower.put(lower, val);
							} else {
								modified = true;
								this.log("Removing duplicate name in " + fileLocation.getFileName() + ": " + e.getKey());
								if ("profiles".equals(mapKey)) {
									byLower.put(lower, mergeProfileJson(existing, val));
								} else {
									byLower.put(lower, mergePatternJson(existing, val));
								}
							}
						}
						com.google.gson.JsonObject deduped = new com.google.gson.JsonObject();
						for (Map.Entry<String, com.google.gson.JsonObject> e : byLower.entrySet()) {
							deduped.add(e.getKey(), e.getValue());
						}
						obj.add(mapKey, deduped);
					}
				}
				if (obj.has("encounters") && obj.get("encounters").isJsonArray()) {
					com.google.gson.JsonArray arr = obj.getAsJsonArray("encounters");
					java.util.LinkedHashMap<String, com.google.gson.JsonObject> bestByTarget = new java.util.LinkedHashMap<>();
					com.google.gson.JsonArray deduped = new com.google.gson.JsonArray();
					for (com.google.gson.JsonElement el : arr) {
						String tname = null;
						if (el.isJsonObject() && el.getAsJsonObject().has("targetName")) {
							com.google.gson.JsonElement t = el.getAsJsonObject().get("targetName");
							if (t.isJsonPrimitive() && t.getAsJsonPrimitive().isString()) {
								tname = t.getAsString().toLowerCase(Locale.ROOT).trim();
							}
						}
						if (tname == null || tname.isEmpty()) {
							deduped.add(el);
							continue;
						}
						com.google.gson.JsonObject cur = el.getAsJsonObject();
						com.google.gson.JsonObject prev = bestByTarget.get(tname);
						if (prev == null) {
							bestByTarget.put(tname, cur);
						} else {
							modified = true;
							this.log("Removing duplicate encounter in " + fileLocation.getFileName() + ": " + tname);
							long curTs = getJsonLong(cur, "timestamp");
							long prevTs = getJsonLong(prev, "timestamp");
							if (curTs >= prevTs) {
								bestByTarget.put(tname, cur);
							}
						}
					}
					for (com.google.gson.JsonObject o : bestByTarget.values()) {
						deduped.add(o);
					}
					obj.add("encounters", deduped);
				}
				root = obj;
			} else if (root.isJsonArray()) {
				com.google.gson.JsonArray arr = root.getAsJsonArray();
				com.google.gson.JsonArray deduped = new com.google.gson.JsonArray();
				java.util.LinkedHashMap<String, com.google.gson.JsonElement> byLower = new java.util.LinkedHashMap<>();
				for (com.google.gson.JsonElement el : arr) {
					String key = "";
					if (el.isJsonPrimitive() && el.getAsJsonPrimitive().isString()) {
						key = el.getAsString().toLowerCase(Locale.ROOT).trim();
					} else if (el.isJsonObject() && el.getAsJsonObject().has("playerName")) {
						com.google.gson.JsonElement pn = el.getAsJsonObject().get("playerName");
						if (pn.isJsonPrimitive() && pn.getAsJsonPrimitive().isString()) {
							key = pn.getAsString().toLowerCase(Locale.ROOT).trim();
						}
					}
					if (key.isEmpty()) {
						deduped.add(el);
						continue;
					}
					com.google.gson.JsonElement existing = byLower.get(key);
					if (existing == null) {
						byLower.put(key, el);
					} else {
						modified = true;
						this.log("Removing duplicate name in " + fileLocation.getFileName() + ": " + key);
						if (el.isJsonObject() && existing.isJsonObject()) {
							com.google.gson.JsonObject merged = mergeLastSeenJson(existing.getAsJsonObject(), el.getAsJsonObject());
							byLower.put(key, merged);
						} else {
							boolean keepNewer = el.isJsonObject() && existing.isJsonObject()
									&& el.getAsJsonObject().has("lastSeenMs") && existing.getAsJsonObject().has("lastSeenMs")
									&& el.getAsJsonObject().get("lastSeenMs").getAsLong() > existing.getAsJsonObject().get("lastSeenMs").getAsLong();
							if (keepNewer) {
								byLower.put(key, el);
							}
						}
					}
				}
				for (com.google.gson.JsonElement el : byLower.values()) {
					deduped.add(el);
				}
				if (deduped.size() != arr.size()) {
					modified = true;
				}
				root = deduped;
			}

			if (modified) {
				Files.writeString(fileLocation,
						new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(root),
						StandardCharsets.UTF_8);
				this.log(fileLocation.getFileName() + " updated: removed duplicates.");
			}
		} catch (Exception e) {
			this.log("Error in removeDuplicateJsonNames for " + fileLocation.getFileName() + ": " + e);
		}
	}

	private static long getJsonLong(com.google.gson.JsonObject o, String field) {
		if (o == null || !o.has(field)) return 0L;
		com.google.gson.JsonElement e = o.get(field);
		if (e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber()) {
			return e.getAsLong();
		}
		return 0L;
	}

	private static com.google.gson.JsonObject mergeProfileJson(com.google.gson.JsonObject a, com.google.gson.JsonObject b) {
		com.google.gson.JsonObject out = new com.google.gson.JsonObject();
		long aSeen = getJsonLong(a, "lastSeenAt");
		long bSeen = getJsonLong(b, "lastSeenAt");
		com.google.gson.JsonObject latest = (bSeen >= aSeen) ? b : a;
		com.google.gson.JsonObject other = (bSeen >= aSeen) ? a : b;
		for (String k : latest.keySet()) {
			out.add(k, latest.get(k).deepCopy());
		}

		for (String field : new String[]{"encounterCount", "timesFoughtBack", "timesRanToSafe", "timesWeWon",
				"timesAttackedUs", "timesHitAndRan", "consecutiveHitAndRuns"}) {
			long va = a.has(field) ? getJsonLong(a, field) : 0L;
			long vb = b.has(field) ? getJsonLong(b, field) : 0L;
			if (va > 0 || vb > 0) {
				out.addProperty(field, Math.max(va, vb));
			}
		}

		long ca = a.has("combatLevel") ? getJsonLong(a, "combatLevel") : 0L;
		long cb = b.has("combatLevel") ? getJsonLong(b, "combatLevel") : 0L;
		if (Math.max(ca, cb) > 0) out.addProperty("combatLevel", Math.max(ca, cb));
		out.addProperty("lastSeenAt", Math.max(aSeen, bSeen));
		long la = a.has("lastAttackOnUsAt") ? getJsonLong(a, "lastAttackOnUsAt") : 0L;
		long lb = b.has("lastAttackOnUsAt") ? getJsonLong(b, "lastAttackOnUsAt") : 0L;
		if (Math.max(la, lb) > 0) out.addProperty("lastAttackOnUsAt", Math.max(la, lb));
		if (!hasNonEmptyArray(latest) && hasNonEmptyArray(other)) {
			out.add("gear", other.get("gear").deepCopy());
		}
		if (latest.has("threatScore")) out.add("threatScore", latest.get("threatScore").deepCopy());
		if (latest.has("status") && !latest.get("status").isJsonNull()) {
			out.add("status", latest.get("status").deepCopy());
		} else if (other.has("status") && !other.get("status").isJsonNull()) {
			out.add("status", other.get("status").deepCopy());
		}
		if (latest.has("lastSeenHp")) out.add("lastSeenHp", latest.get("lastSeenHp").deepCopy());
		return out;
	}

	private static boolean hasNonEmptyArray(JsonObject o) {
		if (o == null || !o.has("gear")) return false;
		com.google.gson.JsonElement e = o.get("gear");
		return e.isJsonArray() && e.getAsJsonArray().size() > 0;
	}

	private static com.google.gson.JsonObject mergePatternJson(com.google.gson.JsonObject a, com.google.gson.JsonObject b) {
		com.google.gson.JsonObject out = new com.google.gson.JsonObject();
		com.google.gson.JsonArray anims = new com.google.gson.JsonArray();
		if (a.has("recentAnims") && a.get("recentAnims").isJsonArray()) {
			for (com.google.gson.JsonElement e : a.getAsJsonArray("recentAnims")) anims.add(e.deepCopy());
		}
		if (b.has("recentAnims") && b.get("recentAnims").isJsonArray()) {
			for (com.google.gson.JsonElement e : b.getAsJsonArray("recentAnims")) anims.add(e.deepCopy());
		}
		while (anims.size() > 20) anims.remove(0);
		out.add("recentAnims", anims);
		// count: sum.
		long ca = a.has("count") ? getJsonLong(a, "count") : 0L;
		long cb = b.has("count") ? getJsonLong(b, "count") : 0L;
		out.addProperty("count", ca + cb);
		return out;
	}

	private static com.google.gson.JsonObject mergeLastSeenJson(com.google.gson.JsonObject a, com.google.gson.JsonObject b) {
		long aSeen = getJsonLong(a, "lastSeenMs");
		long bSeen = getJsonLong(b, "lastSeenMs");
		com.google.gson.JsonObject latest = (bSeen >= aSeen) ? b : a;
		com.google.gson.JsonObject out = new com.google.gson.JsonObject();
		for (String k : latest.keySet()) {
			out.add(k, latest.get(k).deepCopy());
		}
		long ca = a.has("combatLevel") ? getJsonLong(a, "combatLevel") : 0L;
		long cb = b.has("combatLevel") ? getJsonLong(b, "combatLevel") : 0L;
		if (Math.max(ca, cb) > 0) out.addProperty("combatLevel", Math.max(ca, cb));
		out.addProperty("lastSeenMs", Math.max(aSeen, bSeen));
		if (!latest.has("playerName") && a.has("playerName")) out.add("playerName", a.get("playerName").deepCopy());
		return out;
	}

	private void removeDuplicateNamesFromAllLists() {
		removeDuplicateNames(this.filePath);
		removeDuplicateNames(Config.getLureDragFilePath());
		removeDuplicateNames(Config.getBluePhatsFilePath());
		removeDuplicateNames(Config.getAiDataFilePath());
		removeDuplicateNames(Config.getLastSeenFilePath());
	}

	private void removeBlockedNamesFromFile(String filePath) {
		try {
			Path fileLocation = get(filePath);
			if (!Files.exists(fileLocation)) {
				return;
			}
			List<String> lines = readLines(fileLocation);
			Set<String> uniqueLines = new LinkedHashSet<>();
			boolean modified = false;

			for (String line : lines) {
				String trimmed = line.trim();
				String lowerLine = trimmed.toLowerCase();
				boolean isBlocked = false;

				for (String blockedName : this.BLOCKED_NAMES) {
					if (lowerLine.equals(blockedName.toLowerCase())) {
						isBlocked = true;
						break;
					}
				}

				if (isBlocked) {
					modified = true;
					this.log("Removing blocked name from file: " + trimmed);
				} else if (!trimmed.isEmpty()) {
					if (!uniqueLines.add(line)) {
						modified = true;
					}
				}
			}

			if (modified) {
				Files.write(fileLocation, uniqueLines, StandardCharsets.UTF_8);
				this.log("nslist.txt updated: removed blocked names and/or duplicates.");
			}
		} catch (Exception e) {
			this.log("Error in removeBlockedNamesFromFile: " + e);
		}
	}

	private void loadList() {
		Path path = get(this.filePath);
		if (!Files.exists(path)) {
			this.log("File not found: " + this.filePath);
		} else {
			try {
				removeBlockedNamesFromFile(this.filePath);
				removeDuplicateNames(this.filePath);
				List<String> lines = readLines(path);

				Set<String> trimmed = lines.stream()
						.map(String::trim)
						.filter(s -> !s.isEmpty() && !s.startsWith("#"))
						.map(String::toLowerCase)
						.collect(Collectors.toSet());

				this.targets.clear();
				this.targets.addAll(trimmed);
				this.log("Successfully loaded " + this.attackSet.size() + " names from nslist.txt.");
			} catch (IOException e) {
				this.log("Error reading file: " + e.getMessage());
			}
		}
	}

	private void readMainUserFile() {
		this.attackSet.clear();

		Path path = get(this.filePath);
		if (!Files.exists(path)) {
			return;
		}

		try {
			removeBlockedNamesFromFile(this.filePath);
			List<String> lines = readLines(path);

			Set<String> loaded = lines.stream()
					.map(String::trim)
					.filter((name) -> !name.isEmpty())
					.map(String::toLowerCase)
					.collect(Collectors.toSet());
			this.attackSet.addAll(loaded);
		} catch (IOException var7) {
			this.log("Error reading main user file: " + var7.getMessage());
		}
	}

	private void checkEquipmentTab() {
		if (!Rs2Tab.switchTo(InterfaceTab.EQUIPMENT)) return;
		this.sleepWithFatigue(300, 800);
		Rs2ItemModel weapon = Rs2Equipment.get(EquipmentInventorySlot.WEAPON);
		if (weapon != null) {
			Point p = getInventoryItemClickPoint(weapon);
			if (p != null) {
				naturalMouseMovement(p.x, p.y);
			}
			this.sleepWithFatigue(500, 1500);
		}
		this.status = "Checking equipment";
		this.log(this.status);
		if (Rs2Random.between(0, 100) < 30) {
			Rs2Tab.switchTo(InterfaceTab.INVENTORY);
		}
	}

	private void emoteTabHover() {
		if (!Rs2Tab.switchTo(InterfaceTab.EMOTES)) return;
		this.sleepWithFatigue(400, 1000);
		this.status = "Browsing emotes";
		this.log(this.status);
		this.sleepWithFatigue(600, 1500);
		Rs2Tab.switchTo(InterfaceTab.INVENTORY);
	}

	private void startLobbyMultiDelay() {
		if (!this.multiDelayEnabled || this.currentArea == null) {
			return;
		}
		long duration = Rs2Random.between((int) MULTI_DELAY_MIN_MS, (int) MULTI_DELAY_MAX_MS);
		this.lobbyMultiDelayUntilMs = System.currentTimeMillis() + duration;
		this.forcedBreakPending = false;
		this.nextAfkBreakTime = Math.max(this.nextAfkBreakTime,
				this.lobbyMultiDelayUntilMs + Rs2Random.between(600000, 1200000));
		this.sessionStartMs = System.currentTimeMillis();
		this.status = "Multi-Delay: AFK at lobby after death";
		this.log("Multi-Delay: idling at lobby for " + (duration / 60000L) + "m "
				+ ((duration / 1000L) % 60L) + "s before returning to " + getAreaNameFor(this.currentArea));
		sendDiscordEmbed("Multi-Delay: idling at lobby for " + (duration / 60000L) + " minutes after death");
	}

	private boolean handleLobbyMultiDelay(WorldPoint localTile) {
		if (this.lobbyMultiDelayUntilMs <= 0L) {
			return false;
		}
		if (!this.AT_LOBBY.contains(localTile)) {
			this.lobbyMultiDelayUntilMs = 0L;
			return false;
		}
		long remainingMs = this.lobbyMultiDelayUntilMs - System.currentTimeMillis();
		if (remainingMs <= 0L) {
			this.lobbyMultiDelayUntilMs = 0L;
			this.status = "Multi-Delay finished, returning to " + getAreaNameFor(this.currentArea);
			return false;
		}
		long remainingSeconds = (remainingMs + 999L) / 1000L;
		this.status = "Multi-Delay: AFK at lobby (" + (remainingSeconds / 60L) + "m "
				+ (remainingSeconds % 60L) + "s left)";
		Global.sleep(Rs2Random.between(1000, 2000));
		return true;
	}

	private boolean handleLowEnergyRefresh(Rs2PlayerModel localPlayer, WorldPoint localTile) {
		final long now = System.currentTimeMillis();
		if (this.energyRefreshPhase == EnergyRefreshPhase.NONE) {
			if (this.currentArea == null || localTile == null) return false;
			if (!this.IN_FFA.contains(localTile)) return false;
			if (isPlayerInCombat(localPlayer) || this.dragPhase != DragPhase.NONE
					|| this.safeZoneEscapeActive || this.lobbyMultiDelayUntilMs > 0L) return false;
			int energy = Rs2Player.getRunEnergy();
			if (energy >= LOW_RUN_ENERGY_PERCENT) return false;
			this.energyRefreshPhase = EnergyRefreshPhase.EXIT_FFA;
			this.energyRefreshStartedAtMs = now;
			this.energyRefreshNextStepAtMs = 0L;
			this.status = "Low run energy (" + energy + "%): exiting to lobby to refresh";
			this.log(this.status);
			sendDiscordEmbed("Low run energy (" + energy + "%): exiting to lobby to refresh");
			return false;
		}

		if (now - this.energyRefreshStartedAtMs > ENERGY_REFRESH_TIMEOUT_MS) {
			this.log("Energy refresh timed out - resuming FFA loop");
			this.resetEnergyRefresh();
			this.status = "Energy refresh timed out";
			return false;
		}

		boolean atLobby = localTile != null && this.AT_LOBBY.contains(localTile);
		boolean inFfa = localTile != null && this.IN_FFA.contains(localTile);
		if (atLobby && this.energyRefreshPhase == EnergyRefreshPhase.EXIT_FFA) {
			this.energyRefreshPhase = EnergyRefreshPhase.USE_POOL;
			this.energyRefreshNextStepAtMs = 0L;
		} else if (inFfa && this.energyRefreshPhase != EnergyRefreshPhase.EXIT_FFA) {
			this.resetEnergyRefresh();
			this.lastSelectedLocationWalkFinishedAtMs = now;
			this.status = "Energy refreshed, back in " + getAreaNameFor(this.currentArea);
			return false;
		}

		switch (this.energyRefreshPhase) {
			case EXIT_FFA:
				this.status = "Low energy: exiting FFA to lobby (run " + Rs2Player.getRunEnergy() + "%)";
				if (now >= this.energyRefreshNextStepAtMs) {
					this.exitFfaToLobby(localTile);
					this.energyRefreshNextStepAtMs = now + Rs2Random.between(1200, 1800);
				}
				break;
			case USE_POOL:
				if (Rs2Player.getRunEnergy() >= ENERGY_REFRESH_MIN_PERCENT) {
					this.energyRefreshPhase = EnergyRefreshPhase.ENTER_PORTAL;
					this.energyRefreshNextStepAtMs = 0L;
					break;
				}
				this.status = "Low energy: refreshing at Ferox pool (run " + Rs2Player.getRunEnergy() + "%)";
				if (now >= this.energyRefreshNextStepAtMs) {
					this.useFeroxPool();
					this.energyRefreshNextStepAtMs = now + Rs2Random.between(1200, 1800);
				}
				break;
			case WAIT_ENERGY:
				this.status = "Low energy: recovering at lobby (run " + Rs2Player.getRunEnergy() + "%)";
				if (Rs2Player.getRunEnergy() >= ENERGY_REFRESH_MIN_PERCENT
						|| now - this.energyRefreshStartedAtMs > 90_000L) {
					this.energyRefreshPhase = EnergyRefreshPhase.ENTER_PORTAL;
					this.energyRefreshNextStepAtMs = 0L;
				} else if (now >= this.energyRefreshNextStepAtMs) {
					this.useFeroxPool();
					this.energyRefreshNextStepAtMs = now + Rs2Random.between(1500, 2200);
				} else {
					Global.sleep(Rs2Random.between(500, 1000));
				}
				break;
			case ENTER_PORTAL:
				this.status = "Energy refreshed: returning to " + getAreaNameFor(this.currentArea);
				if (atLobby) {
					if (now >= this.energyRefreshNextStepAtMs) {
						this.clickPortal();
						this.energyRefreshNextStepAtMs = now + Rs2Random.between(3500, 5000);
					}
				} else {
					this.resetEnergyRefresh();
					return false;
				}
				break;
			default:
				return false;
		}
		return true;
	}

	private void resetEnergyRefresh() {
		this.energyRefreshPhase = EnergyRefreshPhase.NONE;
		this.energyRefreshStartedAtMs = 0L;
		this.energyRefreshNextStepAtMs = 0L;
	}

	private void exitFfaToLobby(WorldPoint localTile) {
		Rs2TileObjectModel exitPortal = Microbot.getRs2TileObjectCache().query()
				.where(o -> o.getTileObjectType() == TileObjectType.GAME)
				.where(o -> o.getId() == CLANWARS_FFAEXIT_OBJECT_ID)
				.within(localTile, 14)
				.firstOnClientThread();
		if (exitPortal != null) {
			WorldPoint portalTile = exitPortal.getWorldLocation();
			if (localTile.distanceTo(portalTile) > 2) {
				Rs2Walker.walkStep(portalTile, 1);
				return;
			}
			String action = findObjectAction(exitPortal, "exit", "leave", "enter");
			if (action != null && exitPortal.click(action)) {
				return;
			}
		}
		Rs2Walker.walkStep(FFA_EXIT_PORTAL_TILE, 1);
	}

	private void useFeroxPool() {
		Rs2TileObjectModel pool = Microbot.getRs2TileObjectCache().query()
				.where(o -> o.getTileObjectType() == TileObjectType.GAME)
				.within(20)
				.where(o -> {
					WorldPoint t = o.getWorldLocation();
					if (!this.FEROX_ENCLAVE.contains(t)) return false;
					String name = tileObjectName(o);
					return name != null && name.toLowerCase(Locale.ROOT).contains("pool");
				})
				.where(o -> findObjectAction(o, "use", "drink", "enter") != null)
				.firstOnClientThread();
		if (pool == null) {
			this.energyRefreshPhase = EnergyRefreshPhase.WAIT_ENERGY;
			this.log("Ferox pool not found - waiting for natural run energy recovery");
			return;
		}
		Rs2PlayerModel local = Rs2Player.getLocalPlayer();
		WorldPoint localTile = local == null ? null : local.getWorldLocation();
		WorldPoint poolTile = pool.getWorldLocation();
		if (localTile != null && localTile.distanceTo(poolTile) > 2) {
			Rs2Walker.walkStep(poolTile, 1);
			return;
		}
		String action = findObjectAction(pool, "use", "drink", "enter");
		if (action != null) {
			pool.click(action);
		}
	}

	private static String findObjectAction(Rs2TileObjectModel obj, String... candidates) {
		if (obj == null) return null;
		ObjectComposition comp = obj.getObjectComposition();
		if (comp == null || comp.getActions() == null) return null;
		for (String candidate : candidates) {
			String needle = candidate.toLowerCase(Locale.ROOT);
			for (String action : comp.getActions()) {
				if (action != null && action.toLowerCase(Locale.ROOT).contains(needle)) {
					return action;
				}
			}
		}
		return null;
	}

	private void takeForcedBreak() {
		this.forcedBreakPending = false;
		long runtime = System.currentTimeMillis() - this.fatigueStart;
		double fatigueFactor = this.getFatigueFactor(runtime);
		double fatigueMult = 1.0 + fatigueFactor * 0.05;
		long breakDuration = (long) (Rs2Random.between((int) FORCED_BREAK_MIN_MS, (int) FORCED_BREAK_MAX_MS) * fatigueMult);
		breakDuration = Math.min(breakDuration, 900000L);
		this.status = "Taking a break";
		this.log("Starting forced break for " + (breakDuration / 1000L) + " seconds (fatigue: " + String.format("%.2f", fatigueFactor) + ")");
		sendDiscordEmbed("Forced " + (breakDuration / 1000L / 60L) + "min break ~ ");
		Rs2PlayerModel local = Rs2Player.getLocalPlayer();
		WorldPoint localTile = local == null ? null : local.getWorldLocation();
		if (Rs2Random.between(0, 100) < 30 && localTile != null && this.AT_LOBBY.contains(localTile)) {
			Rs2Player.logout();
		}
		long breakEnd = System.currentTimeMillis() + breakDuration;
		while (System.currentTimeMillis() < breakEnd) {
			int sleepTime = Rs2Random.between(5000, 15000);
			this.sleepWithFatigue(sleepTime, sleepTime + 2000);
            Rs2Random.between(0, 100);
            this.status = "Forced break: " + ((breakEnd - System.currentTimeMillis()) / 1000L) + "s left";
		}
		double recoveryFactor = 0.6 + (fatigueFactor / 20.0) * 0.2;
		this.fatigueStart += (long) (breakDuration * recoveryFactor);
		this.energyBoost = Math.min(2.5, this.energyBoost + fatigueFactor * 0.0375);
		this.fatigueSpikeEndTime = 0L;
		this.fatigueSpikeMagnitude = 0.0;
		this.sessionFatiguePeak *= 0.5;
		this.forcedBreakUntilMs = System.currentTimeMillis() + Rs2Random.between(30000, 120000);
		this.lastForcedBreakMs = System.currentTimeMillis();
		this.sessionStartMs = System.currentTimeMillis();
		this.actionsSinceBreak = 0;
		if (Microbot.isLoggedIn()) {
			this.status = "Break over, returning";
			this.log("Forced break finished, resuming");
		} else {
			this.log("Break over, logging back in");
		}
	}

	private Point getInventoryItemClickPoint(Rs2ItemModel item) {
		if (item == null) return null;
		Rectangle b = Rs2Inventory.itemBounds(item);
		if (b == null) return null;
		return new Point(b.x + b.width / 2, b.y + b.height / 2);
	}

	private static Stream<Rs2PlayerModel> getPlayers(Predicate<Rs2PlayerModel> predicate) {
		final Player localPlayer = Microbot.getClient().getLocalPlayer();
		return Microbot.getRs2PlayerCache().getStream()
				.map(p -> new Rs2PlayerModel(p.getPlayer()))
				.filter(p -> p.getPlayer() != localPlayer)
				.filter(predicate);
	}

	private static boolean tileObjectHasAction(Rs2TileObjectModel obj, String action) {
		if (obj == null || action == null) return false;
		final ObjectComposition comp = obj.getObjectComposition();
		if (comp == null || comp.getActions() == null) return false;
		final String needle = action.toLowerCase(Locale.ROOT);
		return Arrays.stream(comp.getActions()).filter(Objects::nonNull)
				.anyMatch(a -> a.toLowerCase(Locale.ROOT).contains(needle));
	}

	private static String tileObjectName(Rs2TileObjectModel obj) {
		if (obj == null) return null;
		final String name = obj.getName();
		if (name == null || name.equals("null")) return null;
		return name;
	}

	private void ensureAutoRetaliateOff() {
		if (autoRetaliateOffVerified) return;
		try {
			if (Rs2Tab.switchTo(InterfaceTab.COMBAT)) {
				Global.sleep(Rs2Random.between(300, 800));
				for (int childIdx : AUTO_RETALIATE_CANDIDATE_CHILDS) {
					Widget w = Rs2Widget.getWidget(COMBAT_WIDGET_PARENT);
					if (w == null) continue;
					Widget wc = w.getChild(childIdx);
					if (wc != null && !wc.isHidden()) {
						String[] actions = wc.getActions();
						if (actions != null) {
							for (String action : actions) {
								if (action != null && action.toLowerCase(Locale.ROOT).contains("auto")) {
									Rs2Widget.clickWidget(wc);
									Global.sleep(Rs2Random.between(200, 500));
									autoRetaliateOffVerified = true;
									this.log("Auto-retaliate toggled off via widget " + childIdx);
									return;
								}
							}
						}
					}
				}
				Rs2Tab.switchTo(InterfaceTab.INVENTORY);
			}
		} catch (Exception e) {
			this.log("Could not toggle auto-retaliate: " + e.getMessage());
		} finally {
			nextAutoRetaliateCheckMs = System.currentTimeMillis() + AUTO_RETALIATE_CHECK_INTERVAL_MS;
		}
	}

	private void dismissRandomEvents() {
		long now = System.currentTimeMillis();
		if (now < nextRandomEventCheckMs) return;
		nextRandomEventCheckMs = now + RANDOM_EVENT_CHECK_INTERVAL_MS;
		for (int parent : RANDOM_EVENT_DIALOG_PARENTS) {
			try {
				Widget w2 = Rs2Widget.getWidget(parent);
				if (w2 == null) continue;
				Widget continueBtn = w2.getChild(RANDOM_EVENT_CONTINUE_CHILD);
				if (continueBtn != null && !continueBtn.isHidden()) {
					String txt = continueBtn.getText();
					if (txt != null && (txt.toLowerCase(Locale.ROOT).contains("click here to continue") || txt.toLowerCase(Locale.ROOT).contains("continue"))) {
						Rs2Widget.clickWidget(continueBtn);
						Global.sleep(Rs2Random.between(500, 1500));
						this.log("Dismissed random event dialog (widget " + parent + ")");
						sessionTracker.recordAntiBan();
						return;
					}
				}
			} catch (Exception ignored) {}
		}
		try {
			Widget w231 = Rs2Widget.getWidget(231);
			if (w231 == null) return;
			Widget npcDialog = w231.getChild(0);
			if (npcDialog != null && !npcDialog.isHidden()) {
				Widget npcName = w231.getChild(1);
				if (npcName != null) {
					String nm = npcName.getText();
					String name = nm == null ? "" : nm.toLowerCase(Locale.ROOT);
					if (name.contains("mysterious") || name.contains("drill") || name.contains("genie")
							|| name.contains("captain") || name.contains("beekeeper") || name.contains("gravedigger")
							|| name.contains("sandwich") || name.contains("frog") || name.contains("mime")
							|| name.contains("quiz") || name.contains("demon") || name.contains("pillory")
							|| name.contains("maze") || name.contains("strange")) {
						Widget cont = w231.getChild(3);
						if (cont != null && !cont.isHidden()) {
							Rs2Widget.clickWidget(cont);
							Global.sleep(Rs2Random.between(400, 1200));
							this.log("Dismissed random event: " + nm);
							sessionTracker.recordAntiBan();
						}
					}
				}
			}
		} catch (Exception ignored) {}
	}

	private void handleAttackerRetaliation(Rs2PlayerModel localPlayer) {
		if (!playerExists(localPlayer)) return;
		if (this.isAttacking()) return;
		Player attacker = getCharacterInteractingWithMe();
		if (!playerExists(attacker) || attacker.getName() == null) return;
		String attackerKey = attacker.getName().toLowerCase(Locale.ROOT).trim();
		recordMiaEngagement(attacker.getName(), new Rs2PlayerModel(attacker), localPlayer, System.currentTimeMillis());

		WorldPoint localTile = localPlayer.getWorldLocation();
		boolean isInSafeZone = localTile != null && this.SAFE_ZONE.contains(localTile);
		long fatigueRuntime = System.currentTimeMillis() - fatigueStart;
		double fatigueFactor = this.getFatigueFactor(fatigueRuntime);
		boolean prayersAvailable = Rs2Player.getBoostedSkillLevel(Skill.PRAYER) > 0;

		AIAssistant.SuggestedReaction suggestion = aiAssistant.suggestReaction(
				attacker, localPlayer, isInSafeZone, prayersAvailable, fatigueFactor, this.attackSet);

		switch (suggestion.reaction) {
			case DRAG_TO_SAFE:
				if (!isInSafeZone && !noDragEnabled) {
					addLureBotToDragList(attacker.getName());
					ensureAutoRetaliateOff();
					this.status = "AI: Drag to safe - " + suggestion.reason;
					lureDragToSafe(new Rs2PlayerModel(attacker), localPlayer);
					return;
				}
				if (noDragEnabled) {
					this.status = "AI: No Drag - fighting " + attacker.getName();
				} else {
					this.status = "AI: Lure bot in safe, ignoring: " + attacker.getName();
					return;
				}
			case FIGHT_BACK:
				if (isPlayerInCombat(localPlayer)) return;
				this.status = "AI: Retaliating against " + attacker.getName() + " - " + suggestion.reason;
				long delay = aiAssistant.calculateHumanReactionDelay(fatigueFactor, true);
				int reaction = (int) Math.max(80, Math.min(delay, 300));
				this.sleepCombat(reaction, reaction + 90);
				if (playerExists(attacker) && !isPlayerInCombat(localPlayer)) {
					boolean attacked = rightClickInteract(attacker);
					if (attacked) {
						this.log("AI retaliation on " + attacker.getName());
						sessionTracker.recordAttack();
						playerStats.recordAttack(attacker.getName());
						String[] gear = aiAssistant.generateWeaponList(attacker);
						aiAssistant.learnFromEncounter(attacker.getName(), attacker.getCombatLevel(), gear, 99, true, false, true);
					}
				}
				return;
			case PRAY_MAGIC:
			case PRAY_MELEE:
			case PRAY_RANGED:
				int prayerPoints = Rs2Player.getBoostedSkillLevel(Skill.PRAYER);
				if (prayersAvailable) {
					if (suggestion.reaction == AIAssistant.Reaction.PRAY_MAGIC) this.handleMagicAttack(prayerPoints);
					else if (suggestion.reaction == AIAssistant.Reaction.PRAY_MELEE) this.handleMeleeAttack(prayerPoints);
					else this.handleRangeAttack(prayerPoints);
				}
				break;
			case IGNORE:
			default:
				break;
		}

		boolean theyRanAway = !isPlayerInCombat(localPlayer);
		if (attacker.getCombatLevel() >= MIN_AUTO_ADD_ATTACKER_LEVEL) {
			aiAssistant.recordAttackedBy(attacker.getName(), theyRanAway);
			if (aiAssistant.isRepeatedLowLevelAttacker(attackerKey) && !theyRanAway && !this.attackSet.contains(attackerKey)) {
				if (!clanMembers.contains(attackerKey)) {
					this.addNameToList(attacker.getName());
					this.log("Auto-added persistent low-level attacker to nslist: " + attacker.getName());
				}
			}
		}
	}

	private Player getCharacterInteractingWithMe() {
		Rs2PlayerModel local = Rs2Player.getLocalPlayer();
		if (local == null) return null;
		Player localPlayer = local.getPlayer();
		if (localPlayer == null) return null;
		final int localId = localPlayer.getId();
		return getPlayers(p -> {
			if (!playerExists(p)) return false;
			Actor interacting = p.getInteracting();
			if (!(interacting instanceof Player)) return false;
			Player interactingPlayer = (Player) interacting;
			return interactingPlayer == localPlayer || interactingPlayer.getId() == localId;
		}).findFirst().orElse(null);
	}

	public void resetFatigue() {
		long now = System.currentTimeMillis();
		this.fatigueStart = now;
		this.fatigueSpikeEndTime = 0L;
		this.fatigueSpikeMagnitude = 0.0;
		this.performanceStreakEndTime = 0L;
		this.performanceStreakBoost = 0.0;
		this.energyBoost = 0.0;
		this.lastEnergyBoostTime = now;
		this.nextEnergyBoostCheck = now + 60000;
		this.nextFatigueCheck = now + 60000;
		this.nextUltradianUpdateMs = now + Rs2Random.between(600000, 1200000);
		this.fatigueSpikeCheckTime = now + 180000;
		this.sessionFatiguePeak = 0.0;
		this.actionsSinceBreak = 0;
		this.forcedBreakPending = false;
		this.forcedBreakUntilMs = 0L;
		this.nextAfkBreakTime = now + Rs2Random.between(1800000, 3600000);
		this.status = "Fatigue reset";
		this.log("Fatigue manually reset");
	}

	public void reloadNsList() {
		this.reloadNsListRequested = true;
	}

	public void requestTrackerScan() {
		this.trackerScanRequested = true;
	}

	public void beginFarmMode() {
		this.stopFarmModeRequested = false;
		this.restockModeRequested = false;
		this.farmModeRequested = true;
	}

	public void beginRestockMode() {
		this.stopFarmModeRequested = false;
		this.farmModeRequested = false;
		this.restockModeRequested = true;
	}

	public void stopFarmMode() {
		this.farmModeRequested = false;
		this.restockModeRequested = false;
		this.stopFarmModeRequested = true;
	}

	public void requestAddTargetFromHud(String name) {
		if (name == null || name.trim().isEmpty()) return;
		this.hudAddTargetRequest = name.trim();
	}

	public void requestRemoveTargetFromHud(String name) {
		if (name == null || name.trim().isEmpty()) return;
		this.hudRemoveTargetRequest = name.trim();
	}

	public boolean isNameInNsList(String name) {
		if (name == null) return false;
		String lowerName = name.toLowerCase(Locale.ROOT).trim();
		return !lowerName.isEmpty() && this.attackSet.contains(lowerName);
	}

	public int getNsListSize() {
		return this.attackSet.size();
	}

	public List<NearbyPlayer> getNearbyPlayers(int maxDistance, int limit) {
		List<NearbyPlayer> result = new ArrayList<>();
		if (limit <= 0 || maxDistance < 0) return result;

		WorldPoint me = Rs2Player.getWorldLocation();
		if (me == null) return result;

		return getPlayers(p -> p != null && p.getName() != null && !p.getName().isEmpty())
				.map(p -> {
					WorldPoint location = p.getWorldLocation();
					int distance = location == null ? Integer.MAX_VALUE : me.distanceTo(location);
					String name = Objects.requireNonNull(p.getName()).replace('\u00A0', ' ').trim();
					return new NearbyPlayer(name, p.getCombatLevel(), distance);
				})
				.filter(p -> !p.name.isEmpty() && !"null".equalsIgnoreCase(p.name) && p.distance <= maxDistance)
				.sorted(Comparator.comparingInt((NearbyPlayer p) -> p.distance).thenComparing(p -> p.name))
				.limit(limit)
				.collect(Collectors.toList());
	}

	private void applyHudTargetRequests() {
		String add = this.hudAddTargetRequest;
		if (add != null) {
			this.hudAddTargetRequest = null;
			this.addNameToList(add);
		}
		String remove = this.hudRemoveTargetRequest;
		if (remove != null) {
			this.hudRemoveTargetRequest = null;
			this.removeNameFromList(remove);
		}
	}

	private void removeNameFromList(String name) {
		String lowerName = name.toLowerCase(Locale.ROOT).trim();
		if (lowerName.isEmpty()) return;

		boolean removed = this.attackSet.remove(lowerName);
		this.targets.remove(lowerName);
		this.miaSuspendedTargets.remove(lowerName);
		this.aiAssistant.removeProfile(lowerName);
		saveListToFile();
		this.readMainUserFile();
		this.loadList();

		if (removed) {
			this.status = "Removed " + name + " from nslist";
			this.log("Removed " + name + " from nslist.txt (HUD)");
			sendDiscordEmbed("🗑️ Deleted **" + name + "** from nslist.txt");
		} else {
			this.status = name + " is not in nslist";
			this.log("HUD delete ignored, not in nslist: " + name);
		}
	}

	public static final class NearbyPlayer {
		public final String name;
		public final int combatLevel;
		public final int distance;

		NearbyPlayer(String name, int combatLevel, int distance) {
			this.name = name;
			this.combatLevel = combatLevel;
			this.distance = distance;
		}
	}

	private void reloadNsListNow() {
		this.readMainUserFile();
		this.loadList();
		this.nextAttackListReloadAtMs = System.currentTimeMillis() + ATTACK_LIST_RELOAD_INTERVAL_MS;
		this.status = "Reloaded nslist (" + this.attackSet.size() + " names)";
		this.log("Manually reloaded nslist.txt: " + this.attackSet.size() + " names");
	}

}

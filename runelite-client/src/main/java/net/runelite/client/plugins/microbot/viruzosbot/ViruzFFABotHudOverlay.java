package net.runelite.client.plugins.microbot.viruzosbot;

import net.runelite.client.input.MouseAdapter;
import net.runelite.client.input.MouseListener;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.plugins.microbot.util.mouse.BotEventGuard;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

import javax.imageio.ImageIO;
import javax.inject.Inject;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Lightweight two-tab HUD.
 *
 * <p>Everything is painted directly with a handful of rectangles, one cached background blit and
 * plain strings, so there is no component tree, no progress-bar math and no per-frame image
 * scaling. Tab 1 shows session state and per-skill XP; tab 2 lists nearby players and lets the
 * user add/delete them from {@code nslist.txt}.
 */
public class ViruzFFABotHudOverlay extends Overlay
{
	private static final Color ACCENT = new Color(255, 122, 26);
	private static final Color TEXT = new Color(236, 238, 241);
	private static final Color DIM = new Color(168, 173, 182);
	private static final Color BORDER = new Color(255, 122, 26, 175);
	private static final Color TINT = new Color(5, 7, 11, 135);
	private static final Color TAB_ACTIVE = new Color(255, 122, 26, 55);
	private static final Color TAB_HOVER = new Color(255, 255, 255, 20);
	private static final Color DIVIDER = new Color(255, 255, 255, 28);
	private static final Color ROW_HOVER = new Color(255, 255, 255, 16);
	private static final Color ROW_SELECTED = new Color(255, 122, 26, 55);
	private static final Color BUTTON_ADD = new Color(74, 168, 104);
	private static final Color BUTTON_DELETE = new Color(178, 74, 74);
	private static final Color BUTTON_OFF = new Color(255, 255, 255, 22);
	private static final Color GREEN = new Color(94, 214, 128);
	private static final Color AMBER = new Color(255, 197, 76);
	private static final Color RED = new Color(255, 100, 100);

	private static final Font FONT_TITLE = new Font(Font.SANS_SERIF, Font.BOLD, 15);
	private static final Font FONT_TAB = new Font(Font.SANS_SERIF, Font.BOLD, 10);
	private static final Font FONT_LABEL = new Font(Font.SANS_SERIF, Font.BOLD, 9);
	private static final Font FONT_BODY = new Font(Font.SANS_SERIF, Font.PLAIN, 11);
	private static final Font FONT_BODY_BOLD = new Font(Font.SANS_SERIF, Font.BOLD, 11);
	private static final Font FONT_SMALL = new Font(Font.SANS_SERIF, Font.PLAIN, 10);

	private static final int PANEL_WIDTH = 288;
	private static final int PANEL_HEIGHT = 300;
	private static final int PAD = 12;
	private static final int CONTENT = PANEL_WIDTH - PAD * 2;

	private static final int TAB_STATUS = 0;
	private static final int TAB_PLAYERS = 1;
	private static final int TAB_TOP = 8;
	private static final int TAB_HEIGHT = 22;
	private static final int TAB_WIDTH = 68;
	private static final int TAB_GAP = 4;

	private static final int SKILL_ROWS = 3;
	private static final int PLAYER_ROWS = 8;
	private static final int PLAYER_ROW_HEIGHT = 19;
	private static final int PLAYER_ROWS_TOP = 86;
	private static final int NEARBY_RADIUS = 30;

	private static final long NEARBY_REFRESH_MS = 1_500L;
	private static final long AIR_REFRESH_MS = 1_000L;
	private static final long FEEDBACK_MS = 4_000L;

	private static final Stroke PANEL_STROKE = new BasicStroke(1f);
	private static final Shape PANEL_SHAPE =
			new RoundRectangle2D.Float(0f, 0f, PANEL_WIDTH, PANEL_HEIGHT, 10f, 10f);
	private static final Dimension PANEL_SIZE = new Dimension(PANEL_WIDTH, PANEL_HEIGHT);
	private static final AlphaComposite IMAGE_ALPHA = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.55f);

	private final ViruzFFABotScript script;
	private final ViruzFFABotConfig config;

	private final Rectangle[] tabHits = {new Rectangle(), new Rectangle()};
	private final Rectangle[] rowHits = new Rectangle[PLAYER_ROWS];
	private final Rectangle addHit = new Rectangle();
	private final Rectangle deleteHit = new Rectangle();

	private int activeTab = TAB_STATUS;
	private int hoverTab = -1;
	private int hoverRow = -1;
	private int hoverButton = 0;

	private String selectedPlayer;
	private String feedback;
	private long feedbackUntilMs;

	private List<ViruzFFABotScript.NearbyPlayer> nearby = Collections.emptyList();
	private long nextNearbyRefreshMs;
	private SelfSufficientStartup.AirTalismanHud airHud;
	private long nextAirRefreshMs;

	private boolean mouseHooked;

	private BufferedImage bg;
	private boolean bgTried;
	private BufferedImage bgScaled;
	private int bgW;
	private int bgH;
	private BufferedImage composedBg;

	private final MouseListener mouseListener = new MouseAdapter()
	{
		@Override
		public MouseEvent mouseMoved(MouseEvent event)
		{
			if (BotEventGuard.isSynthetic())
			{
				return event;
			}
			Point point = localPoint(event);
			if (point == null)
			{
				hoverTab = -1;
				hoverRow = -1;
				hoverButton = 0;
			}
			else
			{
				updateHover(point);
			}
			return event;
		}

		@Override
		public MouseEvent mouseExited(MouseEvent event)
		{
			hoverTab = -1;
			hoverRow = -1;
			hoverButton = 0;
			return event;
		}

		@Override
		public MouseEvent mousePressed(MouseEvent event)
		{
			if (BotEventGuard.isSynthetic() || event.getButton() != MouseEvent.BUTTON1)
			{
				return event;
			}
			Point point = localPoint(event);
			if (point == null)
			{
				return event;
			}

			for (int i = 0; i < tabHits.length; i++)
			{
				if (tabHits[i].contains(point))
				{
					activeTab = i;
					hoverTab = i;
					hoverRow = -1;
					event.consume();
					return event;
				}
			}

			if (activeTab != TAB_PLAYERS)
			{
				return event;
			}

			if (addHit.contains(point))
			{
				if (canAddSelected())
				{
					script.requestAddTargetFromHud(selectedPlayer);
					setFeedback("Add queued: " + selectedPlayer);
				}
				event.consume();
				return event;
			}
			if (deleteHit.contains(point))
			{
				if (canDeleteSelected())
				{
					script.requestRemoveTargetFromHud(selectedPlayer);
					setFeedback("Delete queued: " + selectedPlayer);
				}
				event.consume();
				return event;
			}

			int rows = Math.min(nearby.size(), PLAYER_ROWS);
			for (int i = 0; i < rows; i++)
			{
				if (rowHits[i].contains(point))
				{
					selectedPlayer = nearby.get(i).name;
					hoverRow = i;
					event.consume();
					return event;
				}
			}
			return event;
		}
	};

	@Inject
	public ViruzFFABotHudOverlay(ViruzFFABotScript script, ViruzFFABotConfig config)
	{
		this.script = script;
		this.config = config;
		for (int i = 0; i < rowHits.length; i++)
		{
			rowHits[i] = new Rectangle();
		}
		setPosition(OverlayPosition.TOP_LEFT);
		setLayer(OverlayLayer.ABOVE_SCENE);
		hookMouse();
	}

	private void hookMouse()
	{
		if (mouseHooked || Microbot.getMouseManager() == null)
		{
			return;
		}
		Microbot.getMouseManager().registerMouseListener(mouseListener);
		mouseHooked = true;
	}

	/** Called from the plugin on shutdown so the input listener does not leak. */
	public void dispose()
	{
		if (mouseHooked && Microbot.getMouseManager() != null)
		{
			Microbot.getMouseManager().unregisterMouseListener(mouseListener);
		}
		mouseHooked = false;
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		hookMouse();
		if (config != null && config.hideHud())
		{
			return null;
		}
		if (script == null || !Microbot.isLoggedIn())
		{
			return null;
		}

		final Object oldAntialias = g.getRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING);
		try
		{
			g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			drawBackground(g);
			drawTabs(g);
			if (activeTab == TAB_PLAYERS)
			{
				drawPlayersTab(g);
			}
			else
			{
				drawStatusTab(g);
			}
		}
		catch (Exception ignored)
		{
			return null;
		}
		finally
		{
			if (oldAntialias != null)
			{
				g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, oldAntialias);
			}
		}
		return PANEL_SIZE;
	}

	private void drawBackground(Graphics2D g)
	{
		BufferedImage composed = composedBackground();
		if (composed != null)
		{
			g.drawImage(composed, 0, 0, null);
		}
		g.setColor(BORDER);
		g.setStroke(PANEL_STROKE);
		g.draw(PANEL_SHAPE);
	}

	/**
	 * Bakes the semi-transparent logo, the readability tint and the rounded corner clip once.
	 * Every frame then costs a single image blit instead of a composite + clip + fill.
	 */
	private BufferedImage composedBackground()
	{
		if (composedBg != null)
		{
			return composedBg;
		}
		BufferedImage out = new BufferedImage(PANEL_WIDTH, PANEL_HEIGHT, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = out.createGraphics();
		g.setClip(PANEL_SHAPE);

		BufferedImage image = background();
		if (image != null)
		{
			g.setComposite(IMAGE_ALPHA);
			g.drawImage(cover(image, PANEL_WIDTH, PANEL_HEIGHT), 0, 0, null);
			g.setComposite(AlphaComposite.SrcOver);
		}
		g.setColor(TINT);
		g.fillRect(0, 0, PANEL_WIDTH, PANEL_HEIGHT);
		g.dispose();
		composedBg = out;
		return out;
	}

	private void drawTabs(Graphics2D g)
	{
		int x = PAD;
		drawTab(g, x, TAB_STATUS, "STATUS");
		x += TAB_WIDTH + TAB_GAP;
		drawTab(g, x, TAB_PLAYERS, "PLAYERS");

		g.setColor(DIVIDER);
		g.fillRect(PAD, 36, CONTENT, 1);
	}

	private void drawTab(Graphics2D g, int x, int index, String label)
	{
		tabHits[index].setBounds(x, TAB_TOP, TAB_WIDTH, TAB_HEIGHT);
		boolean active = activeTab == index;

		if (active)
		{
			g.setColor(TAB_ACTIVE);
			g.fillRoundRect(x, TAB_TOP, TAB_WIDTH, TAB_HEIGHT, 7, 7);
			g.setColor(ACCENT);
			g.drawRoundRect(x, TAB_TOP, TAB_WIDTH - 1, TAB_HEIGHT - 1, 7, 7);
		}
		else if (hoverTab == index)
		{
			g.setColor(TAB_HOVER);
			g.fillRoundRect(x, TAB_TOP, TAB_WIDTH, TAB_HEIGHT, 7, 7);
		}

		g.setFont(FONT_TAB);
		g.setColor(active ? ACCENT : DIM);
		FontMetrics fm = g.getFontMetrics();
		g.drawString(label, x + (TAB_WIDTH - fm.stringWidth(label)) / 2,
				TAB_TOP + (TAB_HEIGHT - fm.getHeight()) / 2 + fm.getAscent());
	}

	private void drawStatusTab(Graphics2D g)
	{
		drawTitle(g, 56);

		final String status = script.status != null ? script.status : "";
		final Color statusColor = statusColor(status);
		g.setFont(FONT_LABEL);
		g.setColor(DIM);
		g.drawString("STATUS", PAD, 74);
		g.setFont(FONT_BODY);
		g.setColor(statusColor);
		FontMetrics bodyFm = g.getFontMetrics();
		g.drawString(truncate(bodyFm, status.isEmpty() ? "Ready" : status, CONTENT - 52), PAD + 52, 74);

		divider(g, 86);

		g.setFont(FONT_LABEL);
		g.setColor(DIM);
		g.drawString("XP SINCE START", PAD, 102);
		g.setFont(FONT_SMALL);
		FontMetrics smallFm = g.getFontMetrics();
		String total = compact(script.skillXpTracker.getTotalXpGained()) + " total";
		g.drawString(total, PANEL_WIDTH - PAD - smallFm.stringWidth(total), 102);

		List<SkillXpTracker.Row> rows = script.skillXpTracker.getRows();
		if (rows.isEmpty())
		{
			g.setFont(FONT_SMALL);
			g.setColor(DIM);
			g.drawString("No XP gained yet", PAD, 121);
		}
		else
		{
			int y = 119;
			int shown = Math.min(SKILL_ROWS, rows.size());
			for (int i = 0; i < shown; i++)
			{
				drawSkillRow(g, y, rows.get(i));
				y += 16;
			}
			if (rows.size() > shown)
			{
				g.setFont(FONT_SMALL);
				g.setColor(DIM);
				g.drawString("+" + (rows.size() - shown) + " more skill(s)", PAD, y + 2);
			}
		}

		divider(g, 174);

		g.setFont(FONT_LABEL);
		g.setColor(DIM);
		g.drawString("RUNTIME", PAD, 190);
		g.setFont(FONT_SMALL);
		smallFm = g.getFontMetrics();
		String runtime = script.playerStats != null ? script.playerStats.getRuntimeString() : "0:00:00";
		g.setColor(TEXT);
		g.drawString(runtime, PANEL_WIDTH - PAD - smallFm.stringWidth(runtime), 190);

		drawAirTalismanSectionOrSession(g);

		divider(g, 264);
		g.setFont(FONT_LABEL);
		g.setColor(DIM);
		g.drawString("MODE", PAD, 282);
		g.setFont(FONT_SMALL);
		smallFm = g.getFontMetrics();
		String modes = describeModes();
		g.setColor(TEXT);
		g.drawString(truncate(smallFm, modes, CONTENT - 44), PAD + 44, 282);
	}

	private void drawSkillRow(Graphics2D g, int y, SkillXpTracker.Row row)
	{
		g.setFont(FONT_BODY_BOLD);
		g.setColor(TEXT);
		String left = row.skill.getName() + " " + row.startLevel
				+ (row.levelsGained > 0 ? "(+" + row.levelsGained + ")" : "");
		g.drawString(left, PAD, y);

		g.setFont(FONT_SMALL);
		g.setColor(DIM);
		FontMetrics fm = g.getFontMetrics();
		String right = compact(row.xpGained) + " xp · " + compact(row.xpPerHour) + "/hr";
		g.drawString(right, PANEL_WIDTH - PAD - fm.stringWidth(right), y);
	}

	private void drawAirTalismanSectionOrSession(Graphics2D g)
	{
		final SelfSufficientStartup startup = script.selfSufficientStartup;
		if (startup == null || !startup.isFarmingAirTalismans())
		{
			drawSessionSummary(g);
			return;
		}

		final long now = System.currentTimeMillis();
		if (airHud == null || now >= nextAirRefreshMs)
		{
			airHud = startup.airTalismanHud();
			nextAirRefreshMs = now + AIR_REFRESH_MS;
		}
		final SelfSufficientStartup.AirTalismanHud hud = airHud;
		if (hud == null)
		{
			return;
		}

		divider(g, 202);

		g.setFont(FONT_LABEL);
		g.setColor(DIM);
		g.drawString("AIR TALISMANS (FARMING)", PAD, 218);

		g.setFont(FONT_BODY);
		g.setColor(TEXT);
		int held = hud.unnoted + hud.noted;
		String value = held + " held" + (hud.noted > 0 ? " (" + hud.noted + " noted)" : "")
				+ " · " + compact(hud.value) + " gp";
		g.drawString(truncate(g.getFontMetrics(), value, CONTENT), PAD, 234);

		g.setFont(FONT_SMALL);
		g.setColor(hud.needed > 0 ? AMBER : GREEN);
		String needed = hud.needed > 0
				? "Need " + hud.needed + " more for " + compact(hud.target) + " gp target"
				: "Startup target reached (" + compact(hud.target) + " gp)";
		g.drawString(truncate(g.getFontMetrics(), needed, CONTENT), PAD, 250);
	}

	private void drawSessionSummary(Graphics2D g)
	{
		divider(g, 202);

		g.setFont(FONT_LABEL);
		g.setColor(DIM);
		g.drawString("SESSION", PAD, 218);

		g.setFont(FONT_BODY);
		g.setColor(TEXT);
		int attacks = script.sessionTracker != null ? script.sessionTracker.getTotalAttacks() : 0;
		double apm = script.sessionTracker != null ? script.sessionTracker.getAttacksPerMinute() : 0.0;
		int reports = script.sessionTracker != null ? script.sessionTracker.getReportsFiled() : 0;
		String summary = attacks + " attacks · " + String.format(Locale.ROOT, "%.1f", apm)
				+ "/min · " + reports + " reports";
		g.drawString(truncate(g.getFontMetrics(), summary, CONTENT), PAD, 234);
	}

	private void drawPlayersTab(Graphics2D g)
	{
		drawTitle(g, 56);

		final long now = System.currentTimeMillis();
		if (now >= nextNearbyRefreshMs)
		{
			nearby = script.getNearbyPlayers(NEARBY_RADIUS, PLAYER_ROWS);
			nextNearbyRefreshMs = now + NEARBY_REFRESH_MS;
		}

		divider(g, 64);

		g.setFont(FONT_LABEL);
		g.setColor(DIM);
		g.drawString("NEARBY PLAYERS", PAD, 80);
		g.setFont(FONT_SMALL);
		FontMetrics smallFm = g.getFontMetrics();
		String count = "30m · nslist " + script.getNsListSize();
		g.drawString(count, PANEL_WIDTH - PAD - smallFm.stringWidth(count), 80);

		final int rows = Math.min(nearby.size(), PLAYER_ROWS);
		for (int i = 0; i < PLAYER_ROWS; i++)
		{
			Rectangle row = rowHits[i];
			row.setBounds(PAD, PLAYER_ROWS_TOP + i * PLAYER_ROW_HEIGHT, CONTENT, PLAYER_ROW_HEIGHT - 2);
			if (i >= rows)
			{
				continue;
			}
			drawPlayerRow(g, i, nearby.get(i));
		}

		if (rows == 0)
		{
			g.setFont(FONT_SMALL);
			g.setColor(DIM);
			g.drawString("No players within " + NEARBY_RADIUS + " tiles", PAD, 120);
		}

		addHit.setBounds(PAD, 244, 128, 24);
		deleteHit.setBounds(PAD + 136, 244, 128, 24);
		drawButton(g, addHit, "ADD TO NSLIST", canAddSelected(), hoverButton == 1, BUTTON_ADD);
		drawButton(g, deleteHit, "DELETE", canDeleteSelected(), hoverButton == 2, BUTTON_DELETE);

		g.setFont(FONT_SMALL);
		if (feedback != null && now < feedbackUntilMs)
		{
			g.setColor(ACCENT);
			g.drawString(truncate(g.getFontMetrics(), feedback, CONTENT), PAD, 286);
		}
		else if (selectedPlayer != null)
		{
			g.setColor(DIM);
			String selection = "Selected: " + selectedPlayer;
			g.drawString(truncate(g.getFontMetrics(), selection, CONTENT), PAD, 286);
		}
	}

	private void drawPlayerRow(Graphics2D g, int index, ViruzFFABotScript.NearbyPlayer player)
	{
		final Rectangle row = rowHits[index];
		final boolean selected = player.name.equalsIgnoreCase(selectedPlayer);
		final boolean inList = script.isNameInNsList(player.name);

		if (selected)
		{
			g.setColor(ROW_SELECTED);
			g.fillRoundRect(row.x, row.y, row.width, row.height, 6, 6);
			g.setColor(ACCENT);
			g.fillRect(row.x, row.y + 3, 2, row.height - 6);
		}
		else if (hoverRow == index)
		{
			g.setColor(ROW_HOVER);
			g.fillRoundRect(row.x, row.y, row.width, row.height, 6, 6);
		}

		final int baseline = row.y + 13;
		g.setFont(FONT_BODY_BOLD);
		g.setColor(selected ? ACCENT : TEXT);
		FontMetrics fm = g.getFontMetrics();
		int nameWidth = CONTENT - 116;
		g.drawString(truncate(fm, player.name, nameWidth), row.x + 8, baseline);

		g.setFont(FONT_SMALL);
		fm = g.getFontMetrics();
		g.setColor(DIM);
		String info = "Lv " + player.combatLevel + " · " + player.distance + "m";
		g.drawString(info, row.x + CONTENT - 22 - fm.stringWidth(info), baseline);

		if (inList)
		{
			g.setColor(GREEN);
			g.drawString("✓", row.x + CONTENT - 14, baseline);
		}
	}

	private void drawButton(Graphics2D g, Rectangle bounds, String label, boolean enabled,
							boolean hovered, Color color)
	{
		if (!enabled)
		{
			g.setColor(BUTTON_OFF);
			g.fillRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, 7, 7);
			g.setColor(new Color(255, 255, 255, 30));
			g.drawRoundRect(bounds.x, bounds.y, bounds.width - 1, bounds.height - 1, 7, 7);
			g.setFont(FONT_TAB);
			g.setColor(DIM);
		}
		else
		{
			Color fill = hovered ? color.brighter() : color;
			g.setColor(new Color(fill.getRed(), fill.getGreen(), fill.getBlue(), 90));
			g.fillRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, 7, 7);
			g.setColor(new Color(fill.getRed(), fill.getGreen(), fill.getBlue(), 190));
			g.drawRoundRect(bounds.x, bounds.y, bounds.width - 1, bounds.height - 1, 7, 7);
			g.setFont(FONT_TAB);
			g.setColor(TEXT);
		}

		FontMetrics fm = g.getFontMetrics();
		g.drawString(label, bounds.x + (bounds.width - fm.stringWidth(label)) / 2,
				bounds.y + (bounds.height - fm.getHeight()) / 2 + fm.getAscent());
	}

	private void drawTitle(Graphics2D g, int baseline)
	{
		g.setFont(FONT_TITLE);
		g.setColor(ACCENT);
		g.drawString("BluePhatsBot", PAD, baseline);

		g.setFont(FONT_SMALL);
		g.setColor(DIM);
		FontMetrics fm = g.getFontMetrics();
		String version = "v" + ViruzFFABotScript.VERSION;
		g.drawString(version, PANEL_WIDTH - PAD - fm.stringWidth(version), baseline);
	}

	private static void divider(Graphics2D g, int y)
	{
		g.setColor(DIVIDER);
		g.fillRect(PAD, y, CONTENT, 1);
	}

	private boolean canAddSelected()
	{
		return selectedPlayer != null && !script.isNameInNsList(selectedPlayer);
	}

	private boolean canDeleteSelected()
	{
		return selectedPlayer != null && script.isNameInNsList(selectedPlayer);
	}

	private void setFeedback(String message)
	{
		this.feedback = message;
		this.feedbackUntilMs = System.currentTimeMillis() + FEEDBACK_MS;
	}

	private Point localPoint(MouseEvent event)
	{
		if (config != null && config.hideHud())
		{
			return null;
		}
		if (!Microbot.isLoggedIn())
		{
			return null;
		}
		final Rectangle bounds = getBounds();
		if (bounds == null || bounds.width <= 0 || bounds.height <= 0)
		{
			return null;
		}
		final Point point = event.getPoint();
		if (!bounds.contains(point))
		{
			return null;
		}
		return new Point(point.x - bounds.x, point.y - bounds.y);
	}

	private void updateHover(Point point)
	{
		hoverTab = -1;
		hoverRow = -1;
		hoverButton = 0;

		for (int i = 0; i < tabHits.length; i++)
		{
			if (tabHits[i].contains(point))
			{
				hoverTab = i;
				break;
			}
		}

		if (activeTab != TAB_PLAYERS)
		{
			return;
		}

		if (addHit.contains(point))
		{
			hoverButton = canAddSelected() ? 1 : 0;
			return;
		}
		if (deleteHit.contains(point))
		{
			hoverButton = canDeleteSelected() ? 2 : 0;
			return;
		}

		int rows = Math.min(nearby.size(), PLAYER_ROWS);
		for (int i = 0; i < rows; i++)
		{
			if (rowHits[i].contains(point))
			{
				hoverRow = i;
				return;
			}
		}
	}

	private String describeModes()
	{
		List<String> modes = new ArrayList<>();
		if (script.isDragModeEnabled())
		{
			modes.add("Drag Mode");
		}
		if (script.isFreeRoamEnabled())
		{
			modes.add("Persist Mode");
		}
		if (script.isProtectBluePhatsEnabled())
		{
			modes.add("Protect BluePhats");
		}
		if (script.isReportEnabled())
		{
			modes.add("Report Mode");
		}
		return modes.isEmpty() ? "Standard" : String.join(" · ", modes);
	}

	private static Color statusColor(String status)
	{
		String value = status != null ? status.toLowerCase(Locale.ROOT) : "";
		if (value.contains("fail") || value.contains("error") || value.contains("cannot")
				|| value.contains("couldn't") || value.contains("not ready") || value.contains("lost"))
		{
			return RED;
		}
		if (value.contains("paused") || value.contains("waiting") || value.contains("afk")
				|| value.contains("break") || value.contains("hesitat") || value.contains("cooldown")
				|| value.contains("idle") || value.contains("stopped") || value.contains("restock"))
		{
			return AMBER;
		}
		if (value.contains("attack") || value.contains("focus") || value.contains("protect")
				|| value.contains("drag") || value.contains("lure") || value.contains("walk")
				|| value.contains("back at") || value.contains("returning") || value.contains("farm"))
		{
			return GREEN;
		}
		return ACCENT;
	}

	private BufferedImage background()
	{
		if (bgTried)
		{
			return bg;
		}
		bgTried = true;
		try (InputStream in = ViruzFFABotHudOverlay.class.getResourceAsStream("viruzosbot.png"))
		{
			if (in != null)
			{
				bg = ImageIO.read(in);
				if (bg != null)
				{
					return bg;
				}
			}
		}
		catch (Exception ignored)
		{
		}
		try
		{
			File file = new File(System.getProperty("user.home"), ".microbot/viruzosbot/viruzosbot.png");
			if (file.exists())
			{
				bg = ImageIO.read(file);
			}
		}
		catch (Exception ignored)
		{
		}
		return bg;
	}

	private BufferedImage cover(BufferedImage source, int width, int height)
	{
		if (bgScaled != null && bgW == width && bgH == height)
		{
			return bgScaled;
		}
		double scale = Math.max((double) width / source.getWidth(), (double) height / source.getHeight());
		int scaledWidth = (int) Math.ceil(source.getWidth() * scale);
		int scaledHeight = (int) Math.ceil(source.getHeight() * scale);
		BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = out.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g.drawImage(source, (width - scaledWidth) / 2, (height - scaledHeight) / 2,
				scaledWidth, scaledHeight, null);
		g.dispose();
		bgScaled = out;
		bgW = width;
		bgH = height;
		return out;
	}

	private static String truncate(FontMetrics fm, String text, int maxWidth)
	{
		if (text == null || maxWidth <= 0)
		{
			return "";
		}
		if (fm.stringWidth(text) <= maxWidth)
		{
			return text;
		}
		String ellipsis = "…";
		int ellipsisWidth = fm.stringWidth(ellipsis);
		int end = text.length();
		while (end > 0 && fm.stringWidth(text.substring(0, end)) + ellipsisWidth > maxWidth)
		{
			end--;
		}
		return text.substring(0, end) + ellipsis;
	}

	private static String compact(long value)
	{
		if (value >= 1_000_000L)
		{
			return String.format(Locale.ROOT, "%.2fM", value / 1_000_000.0);
		}
		if (value >= 100_000L)
		{
			return String.format(Locale.ROOT, "%.0fk", value / 1_000.0);
		}
		if (value >= 1_000L)
		{
			return String.format(Locale.ROOT, "%.1fk", value / 1_000.0);
		}
		return String.format(Locale.ROOT, "%,d", value);
	}
}

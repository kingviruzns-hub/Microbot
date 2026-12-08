package net.runelite.client.plugins.microbot.viruzosbot;

import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;

import javax.inject.Inject;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.imageio.ImageIO;

public class ViruzFFABotHudOverlay extends OverlayPanel
{
	private static final Color ACCENT = new Color(255, 122, 26);
	private static final Color ACCENT_SOFT = new Color(255, 138, 44, 190);
	private static final Color OVERLAY_TINT = new Color(0, 0, 0, 150);
	private static final Color TEXT = new Color(236, 238, 241);
	private static final Color TEXT_DIM = new Color(164, 169, 178);
	private static final Color DIVIDER = new Color(255, 255, 255, 38);
	private static final Color TRACK = new Color(255, 255, 255, 32);
	private static final Color TILE_BG = new Color(255, 255, 255, 16);
	private static final Color TILE_BORDER = new Color(255, 255, 255, 26);
	private static final Color GREEN = new Color(94, 214, 128);
	private static final Color AMBER = new Color(255, 197, 76);
	private static final Color RED = new Color(255, 100, 100);

	private static final int BADGE_HEIGHT = 15;
	private static final int BADGE_ARC = BADGE_HEIGHT;
	private static final int PANEL_WIDTH = 264;
	private static final int PANEL_HEIGHT = 302;
	private static final int PAD = 12;
	private static final int CONTENT = PANEL_WIDTH - PAD * 2;
	private static final int TILE_HEIGHT = 34;
	private static final int TILE_GAP = 6;
	private static final int BULLIED_ROWS = 3;
	private static final long SESSION_CAP_MS = 5L * 60L * 60L * 1000L;

	private static final int SIMPLE_WIDTH = 320;
	private static final int SIMPLE_HEIGHT = 170;
	private static final int SIMPLE_PAD = 10;
	private static final int SIMPLE_CONTENT = SIMPLE_WIDTH - SIMPLE_PAD * 2;
	private static final int SIMPLE_LINE = 16;
	private static final Color SIMPLE_TINT = new Color(0, 0, 0, 160);

	private final ViruzFFABotScript script;
	private final ViruzFFABotConfig config;

	private BufferedImage bg;
	private boolean bgTried;
	private BufferedImage bgScaled;
	private int bgW;
	private int bgH;

	@Inject
	public ViruzFFABotHudOverlay(ViruzFFABotScript script, ViruzFFABotConfig config)
	{
		this.script = script;
		this.config = config;
		setPosition(OverlayPosition.TOP_LEFT);
		setLayer(OverlayLayer.ABOVE_SCENE);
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
			File f = new File(System.getProperty("user.home"), ".microbot/viruzosbot/viruzosbot.png");
			if (f.exists())
			{
				bg = ImageIO.read(f);
			}
		}
		catch (Exception ignored)
		{
		}
		return bg;
	}

	private BufferedImage cover(BufferedImage src, int width, int height)
	{
		if (bgScaled != null && bgW == width && bgH == height)
		{
			return bgScaled;
		}
		double sc = Math.max((double) width / (double) src.getWidth(), (double) height / (double) src.getHeight());
		int sw = (int) Math.ceil(src.getWidth() * sc);
		int sh = (int) Math.ceil(src.getHeight() * sc);
		BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = out.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		g.drawImage(src, (width - sw) / 2, (height - sh) / 2, sw, sh, null);
		g.dispose();
		bgScaled = out;
		bgW = width;
		bgH = height;
		return out;
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		if (config != null && config.hideHud())
		{
			return null;
		}
		if (!Microbot.isLoggedIn() || script == null)
		{
			return null;
		}

		if (config != null && config.hudStyle() == ViruzFFABotConfig.HudStyle.SIMPLE)
		{
			try
			{
				return renderSimple(g);
			}
			catch (Exception e)
			{
				return null;
			}
		}

		return renderFancy(g);
	}

	private Dimension renderSimple(Graphics2D g)
	{
		final Object oldAntialias = g.getRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING);
		final Font baseFont = g.getFont();
		final Font titleFont = baseFont.deriveFont(Font.BOLD, 14f);
		final Font labelFont = baseFont.deriveFont(Font.BOLD, 10f);
		final Font bodyFont = baseFont.deriveFont(Font.PLAIN, 11.5f);

		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

		drawSimpleBackground(g);

		final String status = script.status != null ? script.status : "";
		final Color statusColor = statusColor(status);

		int y = SIMPLE_PAD;

		g.setFont(titleFont);
		FontMetrics titleFm = g.getFontMetrics();
		g.setColor(ACCENT);
		g.drawString("BluePhatsBot", SIMPLE_PAD, y + titleFm.getAscent());

		g.setFont(labelFont);
		FontMetrics labelFm = g.getFontMetrics();
		String headerStatus = statusBadge(statusColor);
		g.setColor(statusColor);
		g.drawString(headerStatus, SIMPLE_WIDTH - SIMPLE_PAD - labelFm.stringWidth(headerStatus),
				y + titleFm.getAscent());

		y += 20;

		g.setFont(bodyFont);
		FontMetrics bodyFm = g.getFontMetrics();
		String location = config != null && config.location() != null
				? config.location().getDisplayName()
				: "No location selected";
		String runtime = "Runtime " + (script.playerStats != null ? script.playerStats.getRuntimeString() : "0:00:00");
		g.setColor(TEXT_DIM);
		g.drawString(truncate(bodyFm, location, SIMPLE_CONTENT - bodyFm.stringWidth(runtime) - 10),
				SIMPLE_PAD, y + bodyFm.getAscent());
		g.setColor(TEXT);
		g.drawString(runtime, SIMPLE_WIDTH - SIMPLE_PAD - bodyFm.stringWidth(runtime),
				y + bodyFm.getAscent());

		y += SIMPLE_LINE;

		g.setFont(labelFont);
		g.setColor(TEXT_DIM);
		g.drawString("STATUS", SIMPLE_PAD, y + labelFm.getAscent());
		g.setFont(bodyFont);
		drawWrapped(g, status.isEmpty() ? "Ready" : status,
				y, statusColor);
		y += SIMPLE_LINE * 2;

		long xpEarned = script.playerStats != null ? script.playerStats.getXpEarned() : 0L;
		int attacks = script.sessionTracker != null ? script.sessionTracker.getTotalAttacks() : 0;
		double apm = script.sessionTracker != null ? script.sessionTracker.getAttacksPerMinute() : 0.0;
		int reports = script.sessionTracker != null ? script.sessionTracker.getReportsFiled() : 0;
		drawSimpleStat(g, SIMPLE_PAD, y, "XP EARNED", formatNumber(xpEarned), ACCENT, labelFont, bodyFont);
		drawSimpleStat(g, SIMPLE_PAD + 155, y, "ATTACKS", formatNumber(attacks), TEXT, labelFont, bodyFont);
		y += SIMPLE_LINE;
		drawSimpleStat(g, SIMPLE_PAD, y, "ATTACKS / MIN", formatDecimal(apm), TEXT, labelFont, bodyFont);
		drawSimpleStat(g, SIMPLE_PAD + 155, y, "REPORTS", formatNumber(reports), TEXT, labelFont, bodyFont);
		y += SIMPLE_LINE;

		long elapsed = script.sessionTracker != null ? script.sessionTracker.getSessionElapsedMs() : 0L;
		long combat = script.sessionTracker != null ? script.sessionTracker.getCombatTimeMs() : 0L;
		int combatPercent = elapsed > 0 ? (int) Math.round(Math.min(1.0, combat / (double) elapsed) * 100.0) : 0;

		g.setFont(labelFont);
		g.setColor(TEXT_DIM);
		g.drawString("SESSION", SIMPLE_PAD, y + labelFm.getAscent());
		g.setFont(bodyFont);
		String session = formatClock(elapsed) + " / " + formatClock(SESSION_CAP_MS)
				+ "    Combat " + combatPercent + "%";
		g.setColor(TEXT);
		g.drawString(truncate(bodyFm, session, SIMPLE_CONTENT - 70),
				SIMPLE_PAD + 70, y + bodyFm.getAscent());
		y += SIMPLE_LINE;

		g.setFont(labelFont);
		g.setColor(TEXT_DIM);
		g.drawString("MODE", SIMPLE_PAD, y + labelFm.getAscent());
		g.setFont(bodyFont);
		drawWrapped(g, describeModes(), y, TEXT);

		if (oldAntialias != null)
		{
			g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, oldAntialias);
		}

		return new Dimension(SIMPLE_WIDTH, SIMPLE_HEIGHT);
	}

	private void drawSimpleBackground(Graphics2D g)
	{
		BufferedImage img = background();
		if (img != null)
		{
			g.drawImage(cover(img, SIMPLE_WIDTH, SIMPLE_HEIGHT), 0, 0, null);
		}
		g.setColor(SIMPLE_TINT);
		g.fillRect(0, 0, SIMPLE_WIDTH, SIMPLE_HEIGHT);
		g.setColor(ACCENT);
		g.drawRect(0, 0, SIMPLE_WIDTH - 1, SIMPLE_HEIGHT - 1);
	}

	private void drawSimpleStat(Graphics2D g, int x, int y, String label, String value,
								Color valueColor, Font labelFont, Font bodyFont)
	{
		g.setFont(labelFont);
		g.setColor(TEXT_DIM);
		g.drawString(label, x, y + g.getFontMetrics().getAscent());
		g.setFont(bodyFont);
		g.setColor(valueColor);
		g.drawString(value, x + 95, y + g.getFontMetrics().getAscent());
	}

	private void drawWrapped(Graphics2D g, String text, int topY,
							 Color color)
	{
		final FontMetrics fm = g.getFontMetrics();
		g.setColor(color);

		String remaining = text != null ? text.trim() : "";
		for (int line = 0; line < 2 && !remaining.isEmpty(); line++)
		{
			final int baseline = topY + line * ViruzFFABotHudOverlay.SIMPLE_LINE + fm.getAscent();

			if (line == 2 - 1 || fm.stringWidth(remaining) <= 246)
			{
				g.drawString(truncate(fm, remaining, 246), 64, baseline);
				return;
			}

			int breakAt = remaining.length();
			int lastSpace = -1;
			for (int i = 0; i < remaining.length(); i++)
			{
				if (remaining.charAt(i) == ' ')
				{
					lastSpace = i;
				}
				if (fm.stringWidth(remaining.substring(0, i + 1)) > 246)
				{
					breakAt = i;
					break;
				}
			}

			int cut = lastSpace > 0 && lastSpace < breakAt ? lastSpace : Math.max(1, breakAt);
			g.drawString(remaining.substring(0, cut).trim(), 64, baseline);
			remaining = remaining.substring(cut).trim();
		}
	}

	private Dimension renderFancy(Graphics2D g)
	{
		try
		{
			final Object oldAntialias = g.getRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING);
			final Font baseFont = g.getFont();

			final Font titleFont = baseFont.deriveFont(Font.BOLD, 15f);
			final Font subtitleFont = baseFont.deriveFont(Font.PLAIN, 10.5f);
			final Font labelFont = baseFont.deriveFont(Font.BOLD, 8.5f);
			final Font valueFont = baseFont.deriveFont(Font.BOLD, 13.5f);
			final Font bodyFont = baseFont.deriveFont(Font.PLAIN, 11f);

			g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

			drawBackground(g);

			final String status = script.status != null ? script.status : "";
			final Color statusColor = statusColor(status);

			int y = PAD;
			drawHeader(g, titleFont, labelFont, y, statusColor);
			y += 20;

			drawLocationRow(g, subtitleFont, y);
			y += 14;

			drawStatusRow(g, labelFont, bodyFont, y, status, statusColor);
			y += 14;

			y = drawDivider(g, y + 4) + 6;

			drawStatsGrid(g, labelFont, valueFont, y);
			y += TILE_HEIGHT * 2 + TILE_GAP + 8;

			y = drawDivider(g, y + 3) + 6;

			drawBars(g, labelFont, subtitleFont, y);
			y += 44 + 8;

			y = drawDivider(g, y + 3) + 6;

			drawMostBullied(g, labelFont, bodyFont, y);
			y += 10 + BULLIED_ROWS * 18;

			drawModes(g, labelFont, subtitleFont, y);

			if (oldAntialias != null)
			{
				g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, oldAntialias);
			}

			return new Dimension(PANEL_WIDTH, PANEL_HEIGHT);
		}
		catch (Exception e)
		{
			return null;
		}
	}

	private void drawBackground(Graphics2D g)
	{
		final Shape oldClip = g.getClip();
		final Stroke oldStroke = g.getStroke();
		final Shape rounded = new RoundRectangle2D.Float(0.0f, 0.0f, (float) ViruzFFABotHudOverlay.PANEL_WIDTH, (float) ViruzFFABotHudOverlay.PANEL_HEIGHT, 10.0f, 10.0f);

		g.setClip(rounded);
		BufferedImage img = background();
		if (img != null)
		{
			g.drawImage(cover(img, ViruzFFABotHudOverlay.PANEL_WIDTH, ViruzFFABotHudOverlay.PANEL_HEIGHT), 0, 0, null);
		}
		g.setColor(OVERLAY_TINT);
		g.fillRect(0, 0, ViruzFFABotHudOverlay.PANEL_WIDTH, ViruzFFABotHudOverlay.PANEL_HEIGHT);
		g.setClip(oldClip);

		g.setColor(ACCENT);
		g.setStroke(new BasicStroke(1.2f));
		g.draw(rounded);
		g.setStroke(oldStroke);
	}

	private void drawHeader(Graphics2D g, Font titleFont, Font labelFont, int y, Color statusColor)
	{
		g.setFont(titleFont);
		g.setColor(ACCENT);
		g.drawString("BluePhatsBot", PAD, y + g.getFontMetrics().getAscent());
		drawBadge(g, y + 1, statusBadge(statusColor), statusColor, labelFont);
	}

	private void drawLocationRow(Graphics2D g, Font subtitleFont, int y)
	{
		g.setFont(subtitleFont);
		FontMetrics fm = g.getFontMetrics();
		int baseline = y + fm.getAscent();

		String location = config != null && config.location() != null
				? config.location().getDisplayName()
				: "No location selected";
		String runtime = script.playerStats != null ? script.playerStats.getRuntimeString() : "0:00:00";
		String runtimeText = "Runtime " + runtime;

		g.setColor(TEXT_DIM);
		g.drawString(truncate(fm, location, CONTENT - fm.stringWidth(runtimeText) - 10), PAD, baseline);
		g.setColor(TEXT);
		g.drawString(runtimeText, PAD + CONTENT - fm.stringWidth(runtimeText), baseline);
	}

	private void drawStatusRow(Graphics2D g, Font labelFont, Font bodyFont, int y, String status, Color statusColor)
	{
		g.setFont(labelFont);
		FontMetrics labelFm = g.getFontMetrics();
		g.setColor(TEXT_DIM);
		g.drawString("STATUS", PAD, y + labelFm.getAscent());

		g.setFont(bodyFont);
		FontMetrics bodyFm = g.getFontMetrics();
		g.setColor(statusColor);
		g.drawString(truncate(bodyFm, status, CONTENT - 46), PAD + 46, y + bodyFm.getAscent());
	}

	private void drawStatsGrid(Graphics2D g, Font labelFont, Font valueFont, int y)
	{
		int tileWidth = (CONTENT - TILE_GAP) / 2;
		long xpEarned = script.playerStats != null ? script.playerStats.getXpEarned() : 0L;
		int attacks = script.sessionTracker != null ? script.sessionTracker.getTotalAttacks() : 0;
		double apm = script.sessionTracker != null ? script.sessionTracker.getAttacksPerMinute() : 0.0;
		int reports = script.sessionTracker != null ? script.sessionTracker.getReportsFiled() : 0;

		drawTile(g, PAD, y, tileWidth, "XP EARNED", formatNumber(xpEarned), ACCENT, labelFont, valueFont);
		drawTile(g, PAD + tileWidth + TILE_GAP, y, tileWidth,
				"ATTACKS", formatNumber(attacks), TEXT, labelFont, valueFont);

		int secondRow = y + TILE_HEIGHT + TILE_GAP;
		drawTile(g, PAD, secondRow, tileWidth,
				"ATTACKS / MIN", formatDecimal(apm), TEXT, labelFont, valueFont);
		drawTile(g, PAD + tileWidth + TILE_GAP, secondRow, tileWidth,
				"REPORTS", formatNumber(reports), TEXT, labelFont, valueFont);
	}

	private void drawTile(Graphics2D g, int x, int y, int w, String label, String value,
						  Color valueColor, Font labelFont, Font valueFont)
	{
		g.setColor(TILE_BG);
		g.fillRoundRect(x, y, w, ViruzFFABotHudOverlay.TILE_HEIGHT, 8, 8);
		g.setColor(TILE_BORDER);
		g.drawRoundRect(x, y, w - 1, ViruzFFABotHudOverlay.TILE_HEIGHT - 1, 8, 8);

		Shape oldClip = g.getClip();
		g.setClip(new RoundRectangle2D.Float(x, y, w, ViruzFFABotHudOverlay.TILE_HEIGHT, 8.0f, 8.0f));

		g.setFont(labelFont);
		g.setColor(TEXT_DIM);
		g.drawString(label, x + 9, y + 12);

		g.setFont(valueFont);
		g.setColor(valueColor);
		g.drawString(value, x + 9, y + 27);

		g.setClip(oldClip);
	}

	private void drawBars(Graphics2D g, Font labelFont, Font smallFont, int y)
	{
		long elapsed = script.sessionTracker != null ? script.sessionTracker.getSessionElapsedMs() : 0L;
		long combat = script.sessionTracker != null ? script.sessionTracker.getCombatTimeMs() : 0L;

		double sessionFraction = Math.min(1.0, elapsed / (double) SESSION_CAP_MS);
		double combatFraction = elapsed > 0 ? Math.min(1.0, combat / (double) elapsed) : 0.0;

		drawBarRow(g, y, "SESSION", formatClock(elapsed) + " / " + formatClock(SESSION_CAP_MS),
				sessionFraction, ACCENT_SOFT, labelFont, smallFont);
		drawBarRow(g, y + 22, "IN COMBAT", Math.round(combatFraction * 100.0) + "%",
				combatFraction, GREEN, labelFont, smallFont);
	}

	private void drawBarRow(Graphics2D g, int y, String label, String right, double fraction,
							Color color, Font labelFont, Font smallFont)
	{
		g.setFont(labelFont);
		FontMetrics labelFm = g.getFontMetrics();
		int baseline = y + labelFm.getAscent();
		g.setColor(TEXT_DIM);
		g.drawString(label, PAD, baseline);

		g.setFont(smallFont);
		FontMetrics smallFm = g.getFontMetrics();
		g.drawString(right, PAD + ViruzFFABotHudOverlay.CONTENT - smallFm.stringWidth(right), baseline);

		drawBar(g, y + 13, 5, fraction, color);
	}

	private void drawMostBullied(Graphics2D g, Font labelFont, Font bodyFont, int y)
	{
		g.setFont(labelFont);
		g.setColor(TEXT_DIM);
		g.drawString("MOST BULLIED", PAD, y + g.getFontMetrics().getAscent());
		y += 10;

		List<Map.Entry<String, Integer>> top = script.playerStats != null
				? script.playerStats.getTopBullied(BULLIED_ROWS)
				: new ArrayList<>();
		int max = top.isEmpty() ? 0 : top.get(0).getValue();

		for (int i = 0; i < BULLIED_ROWS; i++)
		{
			if (i < top.size())
			{
				Map.Entry<String, Integer> entry = top.get(i);
				drawBulliedRow(g, y, entry.getKey(), entry.getValue(), max, bodyFont);
			}
			else
			{
				drawBulliedRow(g, y, "-", 0, max, bodyFont);
			}
			y += 18;
		}
	}

	private void drawBulliedRow(Graphics2D g, int y, String name, int count, int max, Font bodyFont)
	{
		g.setFont(bodyFont);
		FontMetrics fm = g.getFontMetrics();
		int baseline = y + fm.getAscent();
		String countText = String.valueOf(count);
		int countWidth = fm.stringWidth(countText);

		g.setColor(count > 0 ? TEXT : TEXT_DIM);
		g.drawString(truncate(fm, name, CONTENT - countWidth - 12), PAD, baseline);

		g.setColor(TEXT_DIM);
		g.drawString(countText, PAD + CONTENT - countWidth, baseline);

		double fraction = max > 0 ? count / (double) max : 0.0;
		drawBar(g, y + 12, 3, fraction, ACCENT_SOFT);
	}

	private void drawModes(Graphics2D g, Font labelFont, Font smallFont, int y)
	{
		g.setFont(labelFont);
		FontMetrics labelFm = g.getFontMetrics();
		g.setColor(TEXT_DIM);
		g.drawString("MODE", PAD, y + labelFm.getAscent());

		g.setFont(smallFont);
		FontMetrics smallFm = g.getFontMetrics();
		String modes = describeModes();
		int available = CONTENT - 34;
		String text = truncate(smallFm, modes, available);
		g.setColor(TEXT);
		g.drawString(text, PAD + CONTENT - smallFm.stringWidth(text), y + smallFm.getAscent());
	}

	private int drawDivider(Graphics2D g, int y)
	{
		g.setColor(DIVIDER);
		g.fillRect(PAD, y, CONTENT, 1);
		return y + 1;
	}

	private void drawBadge(Graphics2D g, int topY, String text, Color color, Font labelFont)
	{
		g.setFont(labelFont);
		FontMetrics fm = g.getFontMetrics();
		int dot = 5;
		int badgeWidth = 9 + dot + 5 + fm.stringWidth(text) + 9;
		int x = 252 - badgeWidth;

		g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 45));
		g.fillRoundRect(x, topY, badgeWidth, BADGE_HEIGHT, BADGE_ARC, BADGE_ARC);
		g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 170));
		g.drawRoundRect(x, topY, badgeWidth - 1, BADGE_HEIGHT - 1, BADGE_ARC, BADGE_ARC);

		g.setColor(color);
		g.fillOval(x + 9, topY + (BADGE_HEIGHT - dot) / 2, dot, dot);
		g.drawString(text, x + 9 + dot + 5,
				topY + (BADGE_HEIGHT - fm.getHeight()) / 2 + fm.getAscent());
	}

	private static void drawBar(Graphics2D g, int y, int h, double fraction, Color color)
	{
		double clamped = Math.max(0.0, Math.min(1.0, fraction));
		Shape track = new RoundRectangle2D.Float(PAD, y, CONTENT, h, h, h);

		g.setColor(TRACK);
		g.fill(track);

		int fillWidth = (int) Math.round(ViruzFFABotHudOverlay.CONTENT * clamped);
		if (fillWidth > 0)
		{
			Shape oldClip = g.getClip();
			g.setClip(track);
			g.setColor(color);
			g.fillRect(ViruzFFABotHudOverlay.PAD, y, fillWidth, h);
			g.setClip(oldClip);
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
				|| value.contains("idle") || value.contains("stopped"))
		{
			return AMBER;
		}
		if (value.contains("attack") || value.contains("focus") || value.contains("protect")
				|| value.contains("drag") || value.contains("lure") || value.contains("walk")
				|| value.contains("back at") || value.contains("returning"))
		{
			return GREEN;
		}
		return ACCENT;
	}

	private static String statusBadge(Color color)
	{
		if (GREEN.equals(color))
		{
			return "ACTIVE";
		}
		if (AMBER.equals(color))
		{
			return "IDLE";
		}
		if (RED.equals(color))
		{
			return "ALERT";
		}
		return "READY";
	}

	private static String truncate(FontMetrics fm, String text, int maxWidth)
	{
		if (text == null)
		{
			return "";
		}
		if (maxWidth <= 0)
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

	private static String formatNumber(long value)
	{
		if (value >= 1_000_000L)
		{
			return String.format(Locale.ROOT, "%.2fM", value / 1_000_000.0);
		}
		if (value >= 10_000L)
		{
			return String.format(Locale.ROOT, "%.1fk", value / 1_000.0);
		}
		return String.format(Locale.ROOT, "%,d", value);
	}

	private static String formatDecimal(double value)
	{
		return String.format(Locale.ROOT, "%.1f", value);
	}

	private static String formatClock(long ms)
	{
		long hours = ms / 3_600_000L;
		long minutes = (ms % 3_600_000L) / 60_000L;
		long seconds = (ms % 60_000L) / 1_000L;
		return String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds);
	}
}

package net.runelite.client.plugins.microbot.viruzosbot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import net.runelite.api.Client;
import net.runelite.api.Experience;
import net.runelite.api.Skill;
import net.runelite.client.plugins.microbot.Microbot;

/**
 * Session-scoped per-skill XP tracker for the HUD.
 *
 * <p>Every skill is sampled once per second on the script thread. The first sample taken while
 * logged in becomes the session baseline, so the HUD can show "Magic 45(+5)" (start level plus
 * levels gained) together with the XP gained and the XP/hour rate for each skill.
 */
final class SkillXpTracker
{
	private static final long SAMPLE_INTERVAL_MS = 1_000L;

	static final class Row
	{
		final Skill skill;
		final int startLevel;
		final int levelsGained;
		final long xpGained;
		final long xpPerHour;

		Row(Skill skill, int startLevel, int levelsGained, long xpGained, long xpPerHour)
		{
			this.skill = skill;
			this.startLevel = startLevel;
			this.levelsGained = levelsGained;
			this.xpGained = xpGained;
			this.xpPerHour = xpPerHour;
		}
	}

	private final Map<Skill, Long> startXp = new EnumMap<>(Skill.class);
	private final Map<Skill, Integer> startLevel = new EnumMap<>(Skill.class);

	private volatile List<Row> rows = Collections.emptyList();
	private volatile long totalXpGained = 0L;
	private long startMs = 0L;
	private long lastSampleMs = 0L;

	synchronized void poll()
	{
		final long now = System.currentTimeMillis();
		if (now - lastSampleMs < SAMPLE_INTERVAL_MS)
		{
			return;
		}
		lastSampleMs = now;

		if (!Microbot.isLoggedIn())
		{
			return;
		}

		// Game state reads belong on the client thread; sample every skill in one hop.
		final Skill[] skills = Skill.values();
		final long[] current = Microbot.getClientThread().runOnClientThreadOptional(() -> {
			Client client = Microbot.getClient();
			long[] sample = new long[skills.length];
			for (int i = 0; i < skills.length; i++)
			{
				sample[i] = client.getSkillExperience(skills[i]);
			}
			return sample;
		}).orElse(null);
		if (current == null)
		{
			return;
		}

		final boolean baseline = startXp.isEmpty();
		if (baseline)
		{
			startMs = now;
		}
		final long elapsedMs = Math.max(1L, now - startMs);

		final List<Row> updated = new ArrayList<>(skills.length);
		long total = 0L;

		for (int i = 0; i < skills.length; i++)
		{
			final Skill skill = skills[i];
			if (skill == null)
			{
				continue;
			}

			final long xp = current[i];
			final int level = Math.max(1, Experience.getLevelForXp((int) xp));

			final Long previousXp = startXp.get(skill);
			if (previousXp == null)
			{
				startXp.put(skill, xp);
				startLevel.put(skill, level);
				continue;
			}

			final long gained = xp - previousXp;
			if (gained <= 0L)
			{
				continue;
			}

			total += gained;
			final int baseLevel = startLevel.getOrDefault(skill, level);
			final int levelsGained = Math.max(0, level - baseLevel);
			final long perHour = Math.round(gained * 3_600_000.0 / elapsedMs);
			updated.add(new Row(skill, baseLevel, levelsGained, gained, perHour));
		}

		updated.sort((a, b) -> Long.compare(b.xpGained, a.xpGained));
		this.rows = updated;
		this.totalXpGained = total;
	}

	List<Row> getRows()
	{
		return rows;
	}

	long getTotalXpGained()
	{
		return totalXpGained;
	}
}

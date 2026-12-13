package net.runelite.client.plugins.microbot.viruzosbot;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.events.ChatMessage;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import com.google.inject.Provides;
import net.runelite.client.config.ConfigManager;

import javax.inject.Inject;

@SuppressWarnings("unused")
@PluginDescriptor(
		name = PluginDescriptor.Default + "Viruz FFA Bot",
		description = "BluePhats FFA Bot",
		tags = {"microbot", "pvp", "clanwars", "minigame", "viruz"},
		enabledByDefault = false,
		authors = {"Viruz Scripts, O12"},
		version = ViruzFFABotScript.VERSION,
		minClientVersion = "2.6.65",
		isExternal = true
)
@Slf4j
public class ViruzFFABotPlugin extends Plugin {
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

	@Provides
	ViruzFFABotConfig provideConfig(ConfigManager configManager) {
		return configManager.getConfig(ViruzFFABotConfig.class);
	}

    @Override
	protected void startUp() throws Exception {
		script.setConfig(config);
		botControl.setScript(script);
		if (config == null || !config.hideHud()) {
			overlayManager.add(hudOverlay);
		}
		script.run();
		botControl.run();
	}

	@Override
	protected void shutDown() throws Exception {
		overlayManager.remove(hudOverlay);
		hudOverlay.dispose();
		if (botControl != null) botControl.shutdown();
		script.shutdown();
	}

	@Subscribe
	public void onChatMessage(ChatMessage event) {
		script.handleChatMessage(event);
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
}

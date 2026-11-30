package net.runelite.client.plugins.microbot.viruzosbot;

import java.awt.GraphicsEnvironment;
import java.lang.reflect.InvocationTargetException;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Asks which combat style the self-sufficient startup should buy gear and train for. */
public final class StartupTrainingStylePrompt {
    private static final Logger log = LoggerFactory.getLogger(StartupTrainingStylePrompt.class);

    private StartupTrainingStylePrompt() {
    }

    public static SelfSufficientStartup.TrainingStyle ask() {
        // Scripts run on a background executor; never show Swing dialogs from the client thread or in headless test mode.
        if (GraphicsEnvironment.isHeadless() || Boolean.getBoolean("microbot.test.mode")) {
            return SelfSufficientStartup.TrainingStyle.MAGE;
        }

        AtomicInteger answer = new AtomicInteger(JOptionPane.CLOSED_OPTION);
        Runnable showPrompt = () -> {
            Object[] options = {"Mage", "Ranged"};
            answer.set(JOptionPane.showOptionDialog(null,
                    "<html><body style='width:430px'>This account needs combat training before FFA "
                            + "(total level 120 or less).<br><br>Choose which style to buy gear for and train with:"
                            + "<br><b>Mage</b> - Blue wizard hat, Staff of air, wizard robes, Wizard Tower.<br>"
                            + "<b>Ranged</b> - Leather cowl/Coif, bows and leather armour, Lumbridge cow pen.</body></html>",
                    "Self-sufficient startup - training style",
                    JOptionPane.DEFAULT_OPTION,
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    options,
                    options[0]));
        };
        try {
            if (SwingUtilities.isEventDispatchThread()) {
                showPrompt.run();
            } else {
                SwingUtilities.invokeAndWait(showPrompt);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (InvocationTargetException e) {
            log.warn("Training style prompt failed: {}", e.getCause());
        }

        if (answer.get() == 1) {
            return SelfSufficientStartup.TrainingStyle.RANGED;
        }
        if (answer.get() == JOptionPane.CLOSED_OPTION) {
            log.info("No training style selected - defaulting to Mage");
        }
        return SelfSufficientStartup.TrainingStyle.MAGE;
    }
}

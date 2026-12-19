package com.windfire.notify;

import com.windfire.notify.NotifyConfig.Rule;
import com.windfire.windchat.api.SettingsPage;
import com.windfire.windchat.api.WindChat;
import com.windfire.windchat.api.WindChatAddon;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import java.util.List;

public class NotifyAddon implements WindChatAddon {
    public static NotifyConfig config;

    private static final RuleMatcher matcher = new RuleMatcher();
    private static SettingsPage page;

    @Override
    public void onInitialize() {
        config = NotifyConfig.load();
        WindChat.onMessage(matcher::onMessage);
        ClientTickEvents.END_CLIENT_TICK.register(matcher::tick);
        page = WindChat.addSettingsPage("Notify");
        buildPage();
    }

    @Override
    public void onSettingsSaved() {
        config.save();
    }

    private static void buildPage() {
        page.clear();
        page.section("Rules")
                .info("Custom notifications", "Each rule watches chat for words or a regex and can play its own sound, "
                        + "highlight the line and put it in the Mentions tab. Its sound replaces WindChat's normal ping.")
                .button("Add a rule", "", "Add", () -> {
                    Rule rule = new Rule();
                    config.rules.add(0, rule);
                    opened = rule.id;
                    buildPage();
                });

        for (Rule rule : config.rules) {
            boolean folded = !rule.id.equals(opened);
            page.foldingSection(rule.id, () -> heading(rule), "", folded);
            page.toggle("Enabled", "", () -> rule.enabled, v -> rule.enabled = v)
                    .text("Name", "Only for you, shown as the heading.", "Rule name", () -> rule.name, v -> rule.name = v)
                    .list("Triggers", "The rule fires when any of these is in a line.", "Word or phrase",
                            () -> rule.triggers)
                    .choice("Trigger type", "Words: whole words, any case (rock finds Rock! but not rocket). "
                                    + "Regex: a Java regular expression.",
                            List.of("Words", "Regex"), () -> rule.regex ? "Regex" : "Words", v -> {
                                rule.regex = v.equals("Regex");
                                buildPage();
                            });
            if (rule.regex) page.info("Regex check", "", () -> regexStatus(rule));
            page.list("Must also have", "Every one of these has to be in the line too.", "Word or phrase",
                            () -> rule.mustInclude)
                    .list("Ignore if it has", "Any one of these stops the rule.", "Word or phrase",
                            () -> rule.exclude)
                    .toggle("Play a sound", "", () -> rule.playSound, v -> rule.playSound = v)
                    .sound("Sound", "", () -> rule.sound)
                    .choice("Highlight", "What gets the color and style below.",
                            List.of("Off", "Matched text", "Whole line"), () -> rule.highlight, v -> rule.highlight = v)
                    .color("Color", "", () -> rule.color, v -> rule.color = v, 0xFFD24A)
                    .toggle("Bold", "", () -> rule.bold, v -> rule.bold = v)
                    .toggle("Italic", "", () -> rule.italic, v -> rule.italic = v)
                    .toggle("Underline", "", () -> rule.underline, v -> rule.underline = v)
                    .toggle("Show in Mentions", "Also put the line in the Mentions tab.",
                            () -> rule.toMentions, v -> rule.toMentions = v)
                    .toggle("Skip my own messages", "", () -> rule.ignoreMine, v -> rule.ignoreMine = v)
                    .wideText("Auto reply", "Sent to chat when the rule fires. {name} becomes the sender's name, "
                                    + "a /command works too. At most once every 5 seconds, never for your own lines.",
                            "Leave empty for no reply", () -> rule.reply, v -> rule.reply = v)
                    .button("Remove rule", "", "Remove", () -> {
                        config.rules.remove(rule);
                        buildPage();
                    });
        }
    }

    private static String opened;

    private static String heading(Rule rule) {
        String name = rule.name.isBlank() ? "Unnamed rule" : rule.name;
        return rule.enabled ? name : name + " (off)";
    }

    private static String regexStatus(Rule rule) {
        String problem = RuleMatcher.regexProblem(rule.triggers);
        return problem == null ? "Regex looks fine" : problem;
    }
}

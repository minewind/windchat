# Writing a WindChat addon

An addon is a normal Fabric client mod that also lists a class under the
`windchat` entrypoint. WindChat starts it once at game start, after its own
setup. Windfire (in `windfire/`) is a full example.

## fabric.mod.json

```json
"entrypoints": {
  "windchat": ["com.example.myaddon.MyAddon"]
},
"depends": {
  "windchat": ">=2.0.0-rc.1"
}
```

## The addon class

```java
public class MyAddon implements WindChatAddon {

    static AddonTab tab;

    @Override
    public void onInitialize() {
        // a tab after WindChat's own tabs (0 = theme color)
        tab = WindChat.addTab("bounties", "Bounties", 0xFF7A59);

        // every chat line, even ones WindChat hides
        WindChat.onChat((text, plain) -> {
            if (plain.startsWith("Bounty placed on ")) tab.alert(text);
        });

        // a page in the WindChat settings menu
        WindChat.addSettingsPage("Bounties")
                .section("General")
                .toggle("Enabled", "Watch for bounties.", () -> Config.enabled, v -> Config.enabled = v);
    }

    @Override
    public void onSettingsSaved() {
        Config.save();   // the menu closed
    }
}
```

## What you can use

`WindChat` (static):

| Call | What it does |
| --- | --- |
| `addTab(id, label, color)` | Adds a tab and returns it. Same id gives the same tab back. |
| `tab(id)` | A tab added earlier, or null. |
| `onChat(listener)` | `(Component text, String plain)` for every line the game receives, before WindChat hides or sorts it. `plain` has no formatting codes and no timestamp. |
| `onMessage(listener)` | Gets an `IncomingMessage` for each line just before it is shown, and can change it (see below). Hidden lines never get here. |
| `addSettingsPage(name)` | A new page in the sidebar. |
| `notice(text)` | A local line in chat. A `[Tag]` at the start is drawn in the accent color. |
| `ping()` | Plays the "Addon alerts" sound the player picked in WindChat. |
| `playSound(sound)` | Plays a `PingSound` (id, volume, pitch), like one from a `sound` settings row. |
| `API_VERSION` | 3 for this version. |

`IncomingMessage`: `text()`, `plain()`, `channel()` ("main", "clan",
"events", "deaths" or "dm"), `sender()`, `fromMe()`, `isMention()`, and
changes: `setText`, `restyleMatches(pattern, style -> ...)`,
`restyleAll(style -> ...)`, `markMention()` (also shows it in Mentions),
`playSound(sound)` (replaces WindChat's own ping for that line, first one
wins) and `hide()`. WindChat Notify (in `notify/`) is an example.

`AddonTab`: `post(text)` adds a line, `alert(text)` adds a line and pings
(unless the player turned WindChat's notification sound off), `isOpen()`,
`open()`, `id()`, `label()`. Lines on an addon tab give it an unread badge.

`SettingsPage` rows, added top to bottom: `section`, `foldingSection` (a
heading that folds its rows away, starts folded), `toggle`, `slider`,
`choice`, `text`, `wideText`, `list`, `button`, `info` (text with an
optional live value on the right), `sound` (play button and sound picker)
and `color` (swatch and color picker). Every row takes a getter and a setter
for your own config. Changes apply straight away; save in `onSettingsSaved()`.

For pages that change (a list of your own entries, each with its own rows),
call `clear()` and add the rows again. `foldingSection(key, name, ...)` takes
a heading that is read every frame and a key that keeps it open or folded
across rebuilds.

If an addon throws while starting, saving or reading chat, WindChat logs it
and carries on.

## Building against WindChat

Minecraft 26.x is not obfuscated, so the WindChat jar can be used as is:

```groovy
def windchatJar = fileTree(dir: '../build/libs', include: 'windchat-*.jar')
dependencies {
    compileOnly windchatJar
    localRuntime windchatJar   // so ./gradlew runClient loads WindChat too
}
```

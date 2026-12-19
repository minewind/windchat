# WindChat Notify

<img src="src/main/resources/assets/windchat_notify/icon.png" width="96" align="right">

Custom chat notifications for [WindChat](https://github.com/minewind/windchat). Make rules that watch chat for words or a regex, and give each one its own sound, highlight color and style. Matching lines can also go to the Mentions tab, and a rule can send an automatic reply.

## Requirements

- Minecraft 26.3
- [WindChat](https://github.com/minewind/windchat) 2.0
- [Fabric Loader](https://fabricmc.net/use/) 0.20 or newer, [Fabric API](https://modrinth.com/mod/fabric-api) and Java 25

Put the jar in your `mods` folder next to WindChat.

## Rules

Open WindChat's settings (Right Shift or `/wconfig`) and pick **Notify**. Click **Add a rule**, and the new rule opens at the top of the list. Each rule has:

| Setting | What it does |
| --- | --- |
| **Enabled** | Turns the rule on or off |
| **Name** | Only for you, shown as the rule's heading |
| **Triggers** | The rule fires when any of these is in a line |
| **Trigger type** | **Words**: whole words, any case, so "rock" finds "Rock!" but not "rocket". **Regex**: a Java regular expression, with a check that tells you if it's valid |
| **Must also have** | Every one of these has to be in the line too |
| **Ignore if it has** | Any one of these stops the rule |
| **Sound** | Any game or resource pack sound, with volume and pitch. It plays instead of WindChat's normal ping |
| **Highlight** | Color and style the matched text or the whole line. Choose the color, and bold, italic or underline |
| **Show in Mentions** | Also put the line in the Mentions tab |
| **Skip my own messages** | Don't fire on lines you sent |
| **Auto reply** | Sends a message or `/command` when the rule fires. `{name}` becomes the sender's name. At most once every 5 seconds per rule, and never in reply to your own lines |

A "Trade offers" example rule comes with it, turned off, to show how one is set up.

Rules are checked after WindChat's mutes and filters, so muted players and hidden lines never trigger a rule. WindChat's own mention and event pings keep working alongside your rules.

Rules are saved in `config/windchat-notify.json`.

## Building

Put a WindChat jar in `libs/`, then:

```
./gradlew build        # the jar ends up in build/libs
./gradlew runClient    # starts Minecraft with WindChat and Notify
```

Needs Java 25.

## License

MIT

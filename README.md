# WindChat

<img src="src/main/resources/assets/windchat/icon.png" width="96" align="right">

Tabbed chat for the Minewind server, for Minecraft 26.3 (Fabric). WindChat replaces the chat box with one that sorts chat into tabs, opens a tab for every DM, alerts you to events and mentions, and lets you filter, color and theme everything.

## Requirements

- Minecraft 26.3
- [Fabric Loader](https://fabricmc.net/use/) 0.20 or newer
- [Fabric API](https://modrinth.com/mod/fabric-api)
- Java 25 (the official launcher includes it)
- [Mod Menu](https://modrinth.com/mod/modmenu) (optional, adds a settings button to the mod list)

Put the WindChat jar in your `mods` folder. Open the settings with **Right Shift**, `/wconfig`, or Mod Menu.

### Upgrading from 1.x

Your `windchat.json` carries over, including tabs, mutes, filters, pinned DMs, color rules and macros. 2.0 doesn't use YetAnotherConfigLib anymore, so you can remove it if nothing else needs it. Remove the old WindChat jar before adding the new one.

## Features

### Tabs
- **Main**: regular chat, with clan, event and death messages moved to their own tabs
- **Global**: every message in one place
- **Clan**: clan chat, including any `[TAG] name:` line. Typing in this tab sends to clan chat automatically
- **Events**: Minewind events, from countdowns to winners and leaderboards
- **Deaths**: kill feed and death messages
- **Mentions**: lines with your name or one of your trigger words
- **DM tabs**: a tab opens for each player you message. Typing in one sends `/msg` to them automatically
- **Pinned DMs** stay open, and idle DM tabs can close after 2.5 minutes
- **Unread badges** show what you missed. Main only badges on mentions
- Turn any tab off, and choose whether its messages go back to Main
- Scroll over the tab bar to switch tabs

### Chat box
- Drag the grips to move or resize it, or set width and lines in settings
- **Text size**: 50% to 150%, for big GUI scales (Settings > Appearance > Size and position)
- **Persistent chat**: the box stays on screen instead of fading. Turn it off to fade after 1 to 30 seconds, or right away when you close chat
- Keeps up to 4,000 messages, even across teleports, server switches and reconnects
- Timestamps: 12 hour, 24 hour or off
- **Chat heads**: a player's face next to their messages, nicknames included
- **Nickname lookup**: can ask `/realname` about unknown nicknames and remember the answer
- **Teleport requests** get Accept and Ignore buttons, shown on every tab for 2 minutes
- Mentions show in orange and DMs in pink. Mentions count in clan chat too, and in event results that name you
- **Links**: web addresses in chat are clickable, and open an "Open this link?" popup with Open, Copy and Cancel
- Background opacity setting

### Right-click menu
- Copy a message, with or without its time
- Screenshot one message or the whole chat box straight to your clipboard (on Mac it's saved to your screenshots folder)
- **Copy debug info**: copies how WindChat read a message (which tab, who sent it) plus the raw message from the server. Paste it in a bug report when a message lands in the wrong tab

### Look
- Themes: **Slate**, **Glass**, **Rail** (tabs in a side list) and **Dock** (tabs under the messages)
- Color palettes: Blue, Gray, Lunar and Custom, plus accent and background color pickers. The settings menu follows them too
- Interface font: Figtree, Figtree Medium or Minecraft. Chat messages keep your resource pack's font

### Notifications
- Pings for DMs, mentions and events, each with its own sound, volume and pitch. Pick any game or resource pack sound
- Events only ping when it counts: the 1-minute countdown, or the start of Fox Hunt, Labyrinth, Snowmen, Attack on Giant and Battle for Minewind
- Trigger words count as mentions

### Filters
- Mute players and clans
- Hide welcome, vote and sharpen messages, and heart messages for players you muted on the server
- Regex filters hide any line that matches
- Color rules color a word, a whole line or a clan

### Macros
- **Key macros**: press a key while playing to send a command or message
- **Auto-post**: send a message on a timer, every 1 to 60 minutes

## Commands

| Command | What it does |
| --- | --- |
| `/wconfig`, `/windchat` | Open settings |
| `/windchat reload` | Reload the config files |
| `/windchat clear` | Clear chat history |
| `/wtab <player>` | Open a DM tab with someone, or close it if it's open |
| `/wtab pin <player>`, `/wtab unpin <player>` | Keep a DM tab open, or stop |
| `/wtab <tab>` | Switch to main, global, clan, events, deaths or mentions |
| `/wtab <tab> on`, `/wtab <tab> off` | Show or hide a tab (`dms` too) |
| `/wmute <player>`, `/wunmute <player>` | Mute or unmute a player |
| `/wmute clan <tag>`, `/wunmute clan <tag>` | Mute or unmute a clan |
| `/wfilter add <name> <regex>` | Hide lines matching a regex (`remove <name>`, `list`) |
| `/wcolor add <word> <#hex> <LINE\|WORD\|CLAN>` | Add a color rule (`remove <word>`, `list`) |
| `/wtrigger add <word>` | Add a trigger word (`remove <word>`, `list`) |
| `/wmacro set <key> <command>` | Bind a key, like F6, NUMPAD7 or G (`clear <key>`, `list`) |
| `/wtimestamp off\|12h\|24h` | Timestamp style |
| `/wnotify dm\|mention\|event\|sound on\|off` | Turn pings on or off |
| `/wpost set 30m <message>` | Auto-post a message every 30 minutes (`on`, `off`, `status`, `remove`) |

Names with spaces in `/wfilter` and `/wcolor` use dashes: `no-ads` becomes "no ads".

## Config files

All in your `config` folder:
- `windchat.json`: every setting
- `windchat-patterns.json`: your own extra death and event patterns (`deaths`, `events`, and `eventPings` for event lines that should ping)
- `windchat-nicknames.json`: nicknames learned from `/realname`

After editing them by hand, run `/windchat reload`.

## Addons

Other mods can add tabs, read and restyle chat, and add pages to the settings menu. See [ADDONS.md](ADDONS.md).

## Building

```
./gradlew build
```

The jar ends up in `build/libs`. Needs Java 25.

## License

MIT. The Figtree font is under the SIL Open Font License (see `src/main/resources/figtree-license.txt`).

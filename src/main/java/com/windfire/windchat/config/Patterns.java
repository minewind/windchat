package com.windfire.windchat.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class Patterns {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private static final List<String> BUILTIN_DEATHS = List.of(
            "\\bwas rekt by\\b",
            "\\bwas fragged by\\b",
            "\\bwas blown up by\\b",
            "\\brekt\\b.+\\bgot a double kill\\b",
            "\\brekt\\b.+\\bgot a TRIPLE kill\\b",
            "\\brekt\\b.+\\bgot an ULTRA KILL\\b",
            "\\bsuffocated in a wall\\b",
            "\\btried to swim in lava\\b",
            "\\bdied because of\\b",
            "\\bsucked\\b.+\\bdry\\b",
            "\\bwithered away\\b",
            "\\bwas slain by\\b",
            "\\bfell from a high place\\b",
            "\\bfell out of the world\\b",
            "\\bwas fireballed by\\b",
            "\\bwas doomed to fall\\b",
            "\\bwas shot by\\b",
            "\\bwas stung to death\\b",
            "\\bexperienced kinetic energy\\b",
            "\\bwent up in flames\\b",
            "\\bis on RAMPAGE\\b",
            "\\bwas zapped by\\b",
            "\\bdrowned\\b",
            "\\bborrowed soul of\\b",
            "\\bobliterated by a sonically-charged shriek\\b",
            "^\\S+ died$",
            "\\bwas killed by magic\\b",
            "\\bwas burned to a crisp while fighting\\b",
            "\\brekt\\b.+\\bfor \\d+ kills\\b",
            "\\bgot \\d+ kills from\\b.+\\bas they ran away\\b",
            "\\bwas killed by\\b.+\\busing\\b",
            "\\bhit the ground too hard\\b",
            "\\bfell (off|while climbing)\\b",
            "\\bwas pricked to death\\b",
            "\\bwalked into a cactus\\b",
            "\\bburned to death\\b",
            "\\bwalked into fire\\b",
            "\\bstarved to death\\b",
            "\\bfroze to death\\b",
            "\\bwas squashed by\\b",
            "\\bwas squished too much\\b",
            "\\bwas impaled\\b",
            "\\bwas pummeled by\\b",
            "\\bblew up$",
            "\\bwas struck by lightning\\b",
            "\\bdiscovered the floor was lava\\b",
            "\\bwalked into the danger zone\\b",
            "\\bwas poked to death\\b",
            "\\bwas skewered by\\b",
            "\\bwas smashed by\\b",
            "\\bwas speared by\\b",
            "\\bwas roasted in dragon's breath\\b",
            "\\bdied from dehydration\\b",
            "\\bwas killed by even more magic\\b",
            "\\bwent off with a bang\\b",
            "\\bwas frozen to death by\\b",
            "^\\S+ was killed$",
            "\\bwas killed while (fighting|trying to hurt)\\b",
            "\\bwas killed by\\b.+\\bwhile trying to hurt\\b",
            "\\bwas killed by \\[?Intentional Game Design\\]?",
            "\\bleft the confines of this world\\b",
            "\\bdidn't want to live in the same world as\\b",
            "\\bfell too far and was finished by\\b",
            "\\bnot just the floor is lava\\b",
            "^\\S+ (was )?(zapped|sparked|maced|speared|smashed|fragged|rekt) by \\S+"
    );

    private static final List<String> BUILTIN_EVENTS = List.of(
            "^(Abyssal event|Beef Event|Fox Hunt Event|Snovasion Event|Labyrinth Event|Bait Event|Attack on Giant Event"
                    + "|Free-For-All Event|Team Deathmatch Event|Battle for Minewind|Fishing event|Attack on Giant)"
                    + " begins in (1 hour|30 minutes|20 minutes|10 minutes|5 minutes|1 minute|10 seconds)\\.",
            "^Poseidon will deliver your prize once the event ends",
            "^\\S+ wins the abyssal event",
            "^\\S+ (beefed|pwned) \\S+ for \\d+!",
            "^Team (red|aqua) wins the beef event",
            "^\\S+ has slain Fox-chan!",
            "^Fox Hunt event ends",
            "^\\d+\\) \\S+ -- \\d+ (foxes|fish|kills)\\b",
            "^Snowmen melt away",
            "^Labyrinth event has (started|ended)",
            "^\\S+ has escaped the labyrinth!",
            "^Thanks for participating! <3",
            "^\\S+ rekt \\S+ for \\d+ fish\\b",
            "^\\S+ lost \\d+ fish as they ran away",
            "^\\S+ got \\d+ fish from \\S+ as they ran away",
            "^Fishing event ends",
            "^Attack on Giant Event ends",
            "^Free-For-All event ends",
            "^Team (red|aqua) wins the Team Deathmatch event",
            "^\\S+ take (Abaddon|Beleth|Chort|Demiurge|Eligos) sheep",
            "^(Abaddon|Beleth|Chort|Demiurge|Eligos) sheep went too far",
            "^The sheep is on your team",
            "\\) hold the Minewind City!",
            "\\) take the Minewind City from ",
            "(Anarchy|Capitalism|Communism|Fascism) LV\\d.*has been lifted"
    );

    private static final List<String> BUILTIN_EVENT_PINGS = List.of(
            "^(Abyssal event|Beef Event|Bait Event|Free-For-All Event|Team Deathmatch Event) begins in 1 minute\\.",
            "^Battle for Minewind begins in 5 minutes\\.",
            "^Battle for Minewind has begun!",
            "^Fox Hunt has begun!",
            "^Fox-chan spawned at ",
            "^Snowmen invade /pvp!",
            "^Labyrinth event is starting",
            "^Attack on Giant Event has begun!"
    );

    public String note = "Extra regex patterns on top of the built-in ones. events go to the Events tab, "
            + "eventPings go there and ping too. Remember to double the backslashes.";
    public List<String> deaths = new ArrayList<>();
    public List<String> events = new ArrayList<>();
    public List<String> eventPings = new ArrayList<>();

    public transient List<Pattern> deathPatterns = new ArrayList<>();
    public transient List<Pattern> eventPatterns = new ArrayList<>();
    public transient List<Pattern> eventPingPatterns = new ArrayList<>();

    public static Patterns builtIn() {
        Patterns p = new Patterns();
        p.compileAll();
        return p;
    }

    private void compileAll() {
        deathPatterns = compile(BUILTIN_DEATHS, deaths);
        eventPingPatterns = compile(BUILTIN_EVENT_PINGS, eventPings);
        List<String> allEvents = new ArrayList<>(BUILTIN_EVENTS);
        allEvents.addAll(BUILTIN_EVENT_PINGS);
        List<String> extraEvents = new ArrayList<>(events);
        extraEvents.addAll(eventPings);
        eventPatterns = compile(allEvents, extraEvents);
    }

    public static Patterns load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("windchat-patterns.json");
        Patterns p = null;
        if (Files.exists(path)) {
            try (Reader r = Files.newBufferedReader(path)) {
                p = GSON.fromJson(r, Patterns.class);
            } catch (Exception e) {
                System.err.println("[WindChat] Could not read windchat-patterns.json: " + e.getMessage());
            }
        } else {
            p = new Patterns();
            try (Writer w = Files.newBufferedWriter(path)) {
                GSON.toJson(p, w);
            } catch (Exception e) {
                System.err.println("[WindChat] Could not write windchat-patterns.json: " + e.getMessage());
            }
        }
        if (p == null) p = new Patterns();
        if (p.deaths == null) p.deaths = new ArrayList<>();
        if (p.events == null) p.events = new ArrayList<>();
        if (p.eventPings == null) p.eventPings = new ArrayList<>();
        p.compileAll();
        return p;
    }

    private static List<Pattern> compile(List<String> builtin, List<String> extra) {
        List<String> all = new ArrayList<>(builtin);
        for (String s : extra) {
            if (s != null && !s.isBlank() && !all.contains(s)) all.add(s);
        }
        List<Pattern> out = new ArrayList<>();
        for (String s : all) {
            try {
                out.add(Pattern.compile(s));
            } catch (Exception e) {
                System.err.println("[WindChat] Bad pattern skipped: " + s);
            }
        }
        return out;
    }
}

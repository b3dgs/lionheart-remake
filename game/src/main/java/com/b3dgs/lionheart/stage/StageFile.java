/*
 * Copyright (C) 2013-2026 Byron 3D Games Studio (www.b3dgs.com) Pierre-Alexandre (contact@b3dgs.com)
 * 
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 * 
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 * 
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package com.b3dgs.lionheart.stage;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import com.b3dgs.lionengine.Alternatives;
import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelLoader;
import com.b3dgs.lionengine.level.LevelReader;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.tilemap.TilesetLoader;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.core.DataFiles;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.view.Copper;

/**
 * A stage file, {@code worlds/<world>/levels/<stage>/stage.json}: a stage names its theme, its level, its objects and
 * its rules in data (docs/game.md, rule 2), and the difficulties its level is played in (requirement E5).
 * 
 * <p>
 * The level is a file of the engine format {@code lionengine.level}, read by its {@code LevelReader} when the stage is
 * played. Each difficulty names the version of the levels of {@link DifficultyFile#levels()} and plays the level as
 * it is, a level of its own (1_1, 2_1, 2_2, 3_1 and 3_2 in hard) or the level with differences
 * ({@link DifferencesFile}).
 * 
 * <pre>
 * {"format": "lionheart.stage", "version": 1, "theme": "worlds/swamp/theme/one.json",
 *  "level": "worlds/swamp/levels/one/level.json",
 *  "difficulties": [{"levels": "normal"}, {"levels": "hard", "differences": "worlds/swamp/levels/one/hard.json"}],
 *  "actors": {"0": "worlds/swamp/sprites/eater-type.json"},
 *  "objects": {"explosion-big": "worlds/swamp/sprites/explosion.json"}, "rules": {"ride": false, "water": 48},
 *  "hints": [{"from": 10, "to": 24, "text": "training.walk", "actions": ["left", "right"]}],
 *  "themeChange": {"theme": "worlds/custom/theme/dawn.json", "from": 44},
 *  "arena": {"hearts": 8, "waves": "worlds/arena/levels/battle/waves.json"}}
 * </pre>
 * 
 * <p>
 * The objects of a level are in its placement file ({@code lionheart.placement}), {@value #PLACEMENT_FILE} beside the
 * level file unless the stage names another for its own level; {@code actors} gives the actor type file of each
 * enemy index of the records (the {@code .NMY} of the world).
 * 
 * @param theme The key of the theme file.
 * @param level The key of the level file, the version of a difficulty that names no other.
 * @param placement The key of the placement file of {@link #level()}, {@code null} for the one beside it.
 * @param difficulties The difficulties the stage is played in, at least one, each version once.
 * @param actors The actor type file of each enemy index of the records, by index.
 * @param objects The actor type files of the roles of {@link #ROLES} the stage gives, by role.
 * @param rules The rules of the stage.
 * @param hints The hints shown along the stage, in the order they are looked for, empty for none.
 * @param change The other theme of a part of the stage, {@code null} for none.
 * @param arena The rules of an arena, {@code null} for a stage that is none.
 */
public record StageFile(ResourceKey theme,
                        ResourceKey level,
                        ResourceKey placement,
                        List<StageDifficulty> difficulties,
                        Map<Integer, ResourceKey> actors,
                        Map<String, ResourceKey> objects,
                        StageRules rules,
                        List<StageHint> hints,
                        ThemeChange change,
                        StageArena arena)
{
    /** Name of the placement file beside a level file. */
    public static final String PLACEMENT_FILE = "placement.json";
    /** Name of the format. */
    public static final String FORMAT = DataFiles.PREFIX + "stage";
    /** Newest version of the format. */
    public static final int VERSION = 1;
    /**
     * Roles of the objects a stage gives, in the order of the object numbers of the script of the stages
     * (docs/reference/formats/stage.md, "Script of the stages", offset 10): big explosion, small explosion, part to
     * destroy, destroyed part, cloak of invisibility, crystal stars, then the four parts of a swing.
     */
    public static final List<String> ROLES = List.of("explosion-big",
                                                     "explosion-small",
                                                     "part",
                                                     "part-destroyed",
                                                     "invisibility",
                                                     "crystal-stars",
                                                     "swing-chain",
                                                     "swing-ball",
                                                     "swing-end",
                                                     "swing-platform");

    /** Name of the member of a level of its own. */
    private static final String MEMBER_LEVEL = "level";
    /** Name of the member of the differences. */
    private static final String MEMBER_DIFFERENCES = "differences";
    /** Most digits of an enemy index. */
    private static final int MAX_INDEX_DIGITS = 4;

    /** Members of a difficulty. */
    private static final Schema DIFFICULTY = new Schema();
    /** Version of the levels of the difficulty. */
    private static final Parameter<String> LEVELS = DIFFICULTY.text("levels")
                                                              .description("Version of the levels it is played in.")
                                                              .minLength(1)
                                                              .required();
    /** Level of its own. */
    private static final Parameter<String> OWN = DIFFICULTY.resourceKey(MEMBER_LEVEL)
                                                           .description("Level file of its own.")
                                                           .minLength(1)
                                                           .optional();
    /** Differences to the level. */
    private static final Parameter<String> DIFFERENCES = DIFFICULTY.resourceKey(MEMBER_DIFFERENCES)
                                                                   .description("Changes to the level of the stage.")
                                                                   .minLength(1)
                                                                   .optional();
    /** The level a difficulty plays. */
    private static final Alternatives VARIANT = DIFFICULTY.alternatives("variant")
                                                          .description("The level of the stage when none.")
                                                          .alternative(MEMBER_LEVEL, OWN)
                                                          .alternative(MEMBER_DIFFERENCES, DIFFERENCES)
                                                          .optional();
    /** Members of the rules. */
    private static final Schema RULES_SCHEMA = new Schema();
    /** Ride. */
    private static final Parameter<Boolean> RIDE = RULES_SCHEMA.bool("ride")
                                                        .description("The hero rides (script flag REITTIER).")
                                                        .defaultValue(Boolean.FALSE);
    /** Picture shown while loading. */
    private static final Parameter<String> LOADING = RULES_SCHEMA.resourceKey("loading")
                                                          .description("Picture while it loads (script flag PICTURE).")
                                                          .minLength(1)
                                                          .optional();
    /** World. */
    private static final Parameter<Integer> WORLD = RULES_SCHEMA.integer("world")
                                                         .description("World of the stage, for its loading story.")
                                                         .min(Integer.valueOf(StageRules.NO_WORLD))
                                                         .defaultValue(Integer.valueOf(StageRules.NO_WORLD));
    /** Music. */
    private static final Parameter<String> MUSIC = RULES_SCHEMA.text("music")
                                                        .description("Module of the music (music.json).")
                                                        .minLength(1)
                                                        .optional();
    /** Song. */
    private static final Parameter<Integer> SONG = RULES_SCHEMA.integer("song")
                                                       .description("Song of the module of the music.")
                                                       .min(Integer.valueOf(0))
                                                       .defaultValue(Integer.valueOf(0));
    /** Hero line. */
    private static final Parameter<Integer> HERO_LINE = RULES_SCHEMA.integer("heroLine")
                                                            .description("First line of the hero (copper.md).")
                                                            .min(Integer.valueOf(0))
                                                            .defaultValue(Integer.valueOf(Copper.HERO_LINE));
    /** Water. */
    private static final Parameter<Integer> WATER = RULES_SCHEMA.integer("water")
                                                        .description("Line of the water, pixels above the bottom.")
                                                        .min(Integer.valueOf(0))
                                                        .optional();
    /** Blink. */
    private static final Parameter<Boolean> BLINK = RULES_SCHEMA.bool("blink")
                                                         .description("A pushed hero blinks.")
                                                         .defaultValue(Boolean.TRUE);
    /** Module of the boss fight in this map. */
    private static final Parameter<String> BOSS_MUSIC = RULES_SCHEMA.text("bossMusic")
        .description("Module of the boss fight in this map.")
        .minLength(1)
        .optional();
    /** Song of the boss fight in this map. */
    private static final Parameter<Integer> BOSS_SONG = RULES_SCHEMA.integer("bossSong")
        .description("Song of the module of the boss fight in this map.")
        .min(Integer.valueOf(0))
        .defaultValue(Integer.valueOf(0));
    /** Module of the defeat of the boss. */
    private static final Parameter<String> VICTORY_MUSIC = RULES_SCHEMA.text("victoryMusic")
        .description("Module of the defeat of the boss.")
        .minLength(1)
        .optional();
    /** Song of the defeat of the boss. */
    private static final Parameter<Integer> VICTORY_SONG = RULES_SCHEMA.integer("victorySong")
        .description("Song of the module of the defeat of the boss.")
        .min(Integer.valueOf(0))
        .defaultValue(Integer.valueOf(0));
    /** Module of the amulet. */
    private static final Parameter<String> AMULET_MUSIC = RULES_SCHEMA.text("amuletMusic")
        .description("Module of the amulet.")
        .minLength(1)
        .optional();
    /** Song of the amulet. */
    private static final Parameter<Integer> AMULET_SONG = RULES_SCHEMA.integer("amuletSong")
        .description("Song of the module of the amulet.")
        .min(Integer.valueOf(0))
        .defaultValue(Integer.valueOf(0));
    /** Members of the root. */
    private static final Schema SCHEMA = new Schema();
    /** Theme. */
    private static final Parameter<String> THEME_MEMBER = SCHEMA.resourceKey("theme")
                                                                .description("Theme file of the stage.")
                                                                .minLength(1)
                                                                .required();
    /** Level. */
    private static final Parameter<String> LEVEL_MEMBER = SCHEMA.resourceKey(MEMBER_LEVEL)
                                                                .description(
                                                                    "Level file of the stage (lionengine.level).")
                                                                .minLength(1)
                                                                .required();
    /** Placement. */
    private static final Parameter<String> PLACEMENT_MEMBER = SCHEMA.resourceKey("placement")
                                                                    .description("Placement file of the level.")
                                                                    .minLength(1)
                                                                    .optional();
    /** Difficulties. */
    private static final Parameter<List<Configuration>> DIFFICULTIES_MEMBER = SCHEMA.object("difficulties", DIFFICULTY)
                                                                                    .description("Its difficulties.")
                                                                                    .list()
                                                                                    .minCount(1)
                                                                                    .required();
    /** Actors by enemy index. */
    private static final Parameter<Map<String, String>> ACTORS_MEMBER = SCHEMA.resourceKey("actors")
                                                                              .description(
                                                                                  "Type file of each enemy index.")
                                                                              .minLength(1)
                                                                              .map(Parameter.Type.TEXT)
                                                                              .defaultValue(Map.of());
    /** Objects by role. */
    private static final Parameter<Map<String, String>> OBJECTS_MEMBER = SCHEMA.resourceKey("objects")
                                                                               .description(
                                                                                   "Actor type file of each role.")
                                                                               .minLength(1)
                                                                               .map(Parameter.Type.CHOICE,
                                                                             ROLES.toArray(new String[0]))
                                                                        .defaultValue(Map.of());
    /** Rules. */
    private static final Parameter<Configuration> RULES_MEMBER = SCHEMA.object("rules", RULES_SCHEMA)
                                                                       .description("Rules of the stage.")
                                                                       .optional();
    /** Hints. */
    private static final Parameter<List<Configuration>> HINTS_MEMBER = SCHEMA.object("hints", StageHint.getSchema())
                                                                             .description("Hints along the stage.")
                                                                             .list()
                                                                             .defaultValue(List.of());
    /** Other theme of a part. */
    private static final Parameter<Configuration> CHANGE_MEMBER = SCHEMA.object("themeChange", ThemeChange.getSchema())
                                                                        .description("Another theme in a part of it.")
                                                                        .optional();
    /** Arena. */
    private static final Parameter<Configuration> ARENA_MEMBER = SCHEMA.object("arena", StageArena.getSchema())
                                                                       .description("Rules of an arena.")
                                                                       .optional();

    static
    {
        SCHEMA.close();
    }

    /**
     * Keep the values.
     * 
     * @param theme The key of the theme file.
     * @param level The key of the level file.
     * @param placement The key of the placement file of the level, {@code null} for the one beside it.
     * @param difficulties The difficulties the stage is played in.
     * @param actors The actor type files by enemy index.
     * @param objects The actor type files by role.
     * @param rules The rules of the stage.
     * @param hints The hints shown along the stage.
     * @param change The other theme of a part of the stage, {@code null} for none.
     * @param arena The rules of an arena, {@code null} for a stage that is none.
     */
    public StageFile
    {
        difficulties = List.copyOf(difficulties);
        actors = Map.copyOf(actors);
        objects = Map.copyOf(objects);
        hints = List.copyOf(hints);
    }

    /**
     * Get the schema of the root of the file, for the editor.
     * 
     * @return The closed schema.
     */
    public static Schema getSchema()
    {
        return SCHEMA;
    }

    /**
     * Load a stage file, or its override.
     * 
     * @param resources The resources of the game.
     * @param key The key of the file.
     * @return The stage.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is refused, with its name and the field.
     */
    public static StageFile load(Resources resources, ResourceKey key)
    {
        return read(DataFiles.read(resources, key));
    }

    /**
     * Read the root of a stage file.
     * 
     * @param root The root of the document.
     * @return The stage.
     * @throws com.b3dgs.lionengine.DefinitionException If the document is refused, with its source and the field, or
     *             names a version of the levels twice.
     */
    public static StageFile read(JsonValue root)
    {
        final Configuration configuration = DataFiles.open(root, FORMAT, VERSION);
        final List<StageDifficulty> difficulties = new ArrayList<>();
        final Set<String> names = new HashSet<>();
        for (final Configuration difficulty : DIFFICULTIES_MEMBER.read(configuration))
        {
            final StageDifficulty read = readDifficulty(difficulty);
            if (!names.add(read.levels()))
            {
                throw difficulty.createError(LEVELS.getName(), "Version of the levels named twice: " + read.levels());
            }
            difficulties.add(read);
        }
        final Map<String, ResourceKey> objects = new LinkedHashMap<>();
        for (final Map.Entry<String, String> entry : OBJECTS_MEMBER.read(configuration).entrySet())
        {
            objects.put(entry.getKey(), new ResourceKey(entry.getValue()));
        }
        final Map<Integer, ResourceKey> actors = new TreeMap<>();
        for (final Map.Entry<String, String> entry : ACTORS_MEMBER.read(configuration).entrySet())
        {
            actors.put(Integer.valueOf(readIndex(configuration, entry.getKey())), new ResourceKey(entry.getValue()));
        }
        final StageRules rules;
        if (RULES_MEMBER.isPresent(configuration))
        {
            rules = readRules(RULES_MEMBER.read(configuration));
        }
        else
        {
            rules = StageRules.DEFAULT;
        }
        final ResourceKey placement = PLACEMENT_MEMBER.isPresent(configuration)
                                      ? new ResourceKey(PLACEMENT_MEMBER.read(configuration))
                                      : null;
        final StageFile stage = new StageFile(new ResourceKey(THEME_MEMBER.read(configuration)),
                                              new ResourceKey(LEVEL_MEMBER.read(configuration)),
                                              placement,
                                              difficulties,
                                              actors,
                                              objects,
                                              rules,
                                              HINTS_MEMBER.read(configuration).stream().map(StageHint::read).toList(),
                                              CHANGE_MEMBER.isPresent(configuration)
                                              ? ThemeChange.read(CHANGE_MEMBER.read(configuration))
                                              : null,
                                              ARENA_MEMBER.isPresent(configuration)
                                              ? StageArena.read(ARENA_MEMBER.read(configuration))
                                              : null);
        configuration.checkAllRead();
        return stage;
    }

    /**
     * Read an enemy index, a key of {@code actors}.
     * 
     * @param configuration The root.
     * @param key The key.
     * @return The index, 0 or more.
     * @throws com.b3dgs.lionengine.DefinitionException If the key is not an index.
     */
    private static int readIndex(Configuration configuration, String key)
    {
        if (key.isEmpty() || key.length() > MAX_INDEX_DIGITS || !key.chars().allMatch(Character::isDigit))
        {
            throw configuration.createError(ACTORS_MEMBER.getName(), "Not an enemy index: " + key);
        }
        return Integer.parseInt(key);
    }

    /**
     * Read the rules.
     * 
     * @param read The object of the rules.
     * @return The rules.
     */
    private static StageRules readRules(Configuration read)
    {
        return new StageRules(RIDE.readBoolean(read),
                              LOADING.isPresent(read) ? new ResourceKey(LOADING.read(read)) : null,
                              WORLD.readInt(read),
                              MUSIC.isPresent(read) ? MUSIC.read(read) : null,
                              SONG.readInt(read),
                              HERO_LINE.readInt(read),
                              WATER.isPresent(read) ? WATER.readInt(read) : StageRules.NO_WATER,
                              BLINK.readBoolean(read),
                              readTrack(read, BOSS_MUSIC, BOSS_SONG),
                              readTrack(read, VICTORY_MUSIC, VICTORY_SONG),
                              readTrack(read, AMULET_MUSIC, AMULET_SONG));
    }

    /**
     * Read a song of the rules.
     * 
     * @param read The object of the rules.
     * @param module The member of its module.
     * @param song The member of its number.
     * @return The song, {@code null} if its module is not named.
     */
    private static Track readTrack(Configuration read, Parameter<String> module, Parameter<Integer> song)
    {
        final int number = song.readInt(read);
        return module.isPresent(read) ? new Track(module.read(read), number) : null;
    }

    /**
     * Read a difficulty of the stage.
     * 
     * @param configuration The object of the difficulty.
     * @return The difficulty.
     */
    private static StageDifficulty readDifficulty(Configuration configuration)
    {
        final String levels = LEVELS.read(configuration);
        final int variant = VARIANT.read(configuration);
        final ResourceKey own = variant == 0 ? new ResourceKey(OWN.read(configuration)) : null;
        final ResourceKey differences = variant == 1 ? new ResourceKey(DIFFERENCES.read(configuration)) : null;
        return new StageDifficulty(levels, own, differences);
    }

    /**
     * Get the difficulty of a version of the levels.
     * 
     * @param levels The version of the levels, {@link DifficultyFile#levels()}.
     * @return The difficulty, {@code null} if the stage is not played in this version.
     */
    public StageDifficulty getDifficulty(String levels)
    {
        for (final StageDifficulty difficulty : difficulties)
        {
            if (difficulty.levels().equals(levels))
            {
                return difficulty;
            }
        }
        return null;
    }

    /**
     * Get the level file a difficulty plays: its own, else the level of the stage, which the differences of a
     * difficulty change ({@link #loadLevel(Resources, StageDifficulty)}).
     * 
     * @param difficulty The difficulty, {@code null} for the level of the stage.
     * @return The key of the level file.
     */
    public ResourceKey getLevel(StageDifficulty difficulty)
    {
        return difficulty == null || difficulty.level() == null ? level : difficulty.level();
    }

    /**
     * Get the placement file of the level a difficulty plays: {@link #placement()} for the level of the stage if
     * named, else {@value #PLACEMENT_FILE} beside the level file.
     * 
     * @param difficulty The difficulty, {@code null} for the level of the stage.
     * @return The key of the placement file, which may not exist.
     */
    public ResourceKey getPlacement(StageDifficulty difficulty)
    {
        final ResourceKey played = getLevel(difficulty);
        if (placement != null && played.equals(level))
        {
            return placement;
        }
        final String path = played.path();
        return new ResourceKey(path.substring(0, path.lastIndexOf('/') + 1) + PLACEMENT_FILE);
    }

    /**
     * Load the level a difficulty plays, its differences applied.
     * 
     * @param resources The resources of the game.
     * @param difficulty The difficulty, {@code null} for the level of the stage.
     * @return The level.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If a file is refused, or its differences cannot be applied.
     */
    public Level loadLevel(Resources resources, StageDifficulty difficulty)
    {
        final ResourceKey key = getLevel(difficulty);
        if (difficulty == null || difficulty.differences() == null)
        {
            return new LevelLoader(resources).load(key);
        }
        final DifferencesFile differences = DifferencesFile.load(resources, difficulty.differences());
        return LevelReader.read(differences.applyToLevel(resources, key), null, null, new TilesetLoader(resources));
    }

    /**
     * Load the placement of the level a difficulty plays, its differences applied.
     * 
     * @param resources The resources of the game.
     * @param difficulty The difficulty, {@code null} for the level of the stage.
     * @return The placement, {@code null} if the level has no placement file.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If a file is refused, or its differences cannot be applied.
     */
    public PlacementFile loadPlacement(Resources resources, StageDifficulty difficulty)
    {
        final ResourceKey key = getPlacement(difficulty);
        final PlacementFile loaded;
        if (!resources.exists(key))
        {
            loaded = null;
        }
        else if (difficulty == null || difficulty.differences() == null)
        {
            loaded = PlacementFile.load(resources, key);
        }
        else
        {
            final DifferencesFile differences = DifferencesFile.load(resources, difficulty.differences());
            loaded = PlacementFile.read(differences.applyToPlacement(resources, key));
        }
        return loaded;
    }

    /**
     * Get the difficulty of a version of the levels, else the first one.
     * 
     * @param levels The version of the levels, {@link DifficultyFile#levels()}.
     * @return The difficulty, the first of the stage if it is not played in this version.
     */
    public StageDifficulty getDifficultyOrFirst(String levels)
    {
        for (final StageDifficulty difficulty : difficulties)
        {
            if (difficulty.levels().equals(levels))
            {
                return difficulty;
            }
        }
        return difficulties.get(0);
    }
}

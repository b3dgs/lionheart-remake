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

import com.b3dgs.lionengine.Alternatives;
import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFiles;

/**
 * A stage file, {@code worlds/<world>/levels/<stage>/stage.json}: a stage names its theme, its level, its objects and
 * its rules in data (docs/game.md, rule 2), and the difficulties its level is played in (requirement E5).
 * 
 * <p>
 * The level is a file of the engine format {@code lionengine.level}, read by its {@code LevelReader} when the stage is
 * played. Each difficulty names the version of the levels of {@link DifficultyFile#levels()} and plays the level as
 * it is, a level of its own (1_1, 2_1, 2_2, 3_1 and 3_2 in hard) or the level with differences.
 * 
 * <pre>
 * {"format": "lionheart.stage", "version": 1, "theme": "worlds/swamp/theme/one.json",
 *  "level": "worlds/swamp/levels/one/level.json",
 *  "difficulties": [{"levels": "normal"}, {"levels": "hard", "differences": "worlds/swamp/levels/one/hard.json"}],
 *  "objects": {"explosion-big": "worlds/swamp/sprites/explosion.json"}, "rules": {"ride": false}}
 * </pre>
 * 
 * @param theme The key of the theme file.
 * @param level The key of the level file, the version of a difficulty that names no other.
 * @param difficulties The difficulties the stage is played in, at least one, each version once.
 * @param objects The actor type files of the roles of {@link #ROLES} the stage gives, by role.
 * @param rules The rules of the stage.
 */
public record StageFile(ResourceKey theme,
                        ResourceKey level,
                        List<StageDifficulty> difficulties,
                        Map<String, ResourceKey> objects,
                        StageRules rules)
{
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
    /** Difficulties. */
    private static final Parameter<List<Configuration>> DIFFICULTIES_MEMBER = SCHEMA.object("difficulties", DIFFICULTY)
                                                                                    .description("Its difficulties.")
                                                                                    .list()
                                                                                    .minCount(1)
                                                                                    .required();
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

    static
    {
        SCHEMA.close();
    }

    /**
     * Keep the values.
     * 
     * @param theme The key of the theme file.
     * @param level The key of the level file.
     * @param difficulties The difficulties the stage is played in.
     * @param objects The actor type files by role.
     * @param rules The rules of the stage.
     */
    public StageFile
    {
        difficulties = List.copyOf(difficulties);
        objects = Map.copyOf(objects);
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
        final ResourceKey theme = new ResourceKey(THEME_MEMBER.read(configuration));
        final ResourceKey level = new ResourceKey(LEVEL_MEMBER.read(configuration));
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
        final StageRules rules;
        if (RULES_MEMBER.isPresent(configuration))
        {
            final Configuration read = RULES_MEMBER.read(configuration);
            rules = new StageRules(RIDE.readBoolean(read),
                                   LOADING.isPresent(read) ? new ResourceKey(LOADING.read(read)) : null);
        }
        else
        {
            rules = StageRules.DEFAULT;
        }
        configuration.checkAllRead();
        return new StageFile(theme, level, difficulties, objects, rules);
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
        final ResourceKey own;
        final ResourceKey differences;
        if (variant == 0)
        {
            own = new ResourceKey(OWN.read(configuration));
            differences = null;
        }
        else if (variant == 1)
        {
            own = null;
            differences = new ResourceKey(DIFFERENCES.read(configuration));
        }
        else
        {
            own = null;
            differences = null;
        }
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
}

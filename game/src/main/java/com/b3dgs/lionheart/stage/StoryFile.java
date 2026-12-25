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
import java.util.List;
import java.util.Set;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFiles;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.input.Actions;

/**
 * A story file, {@code stories/<story>/story.json}: a story is a level set (requirement W2), its stages with their
 * links, the stage it starts with and its difficulties. Each link has its kind (next, secret, return, boss victory,
 * condition) and its passage (cut, fade, seamless: requirement T5; as the original without it); a link without
 * {@code to} ends the story. The reader refuses two stages of one id, a start, a link or a cheat key to no stage of
 * the story, a condition link without its condition and a condition on another kind.
 * 
 * <pre>
 * {"format": "lionheart.story", "version": 1, "title": "story.original",
 *  "difficulties": ["difficulties/normal.json"], "start": "one",
 *  "stages": [{"id": "one", "stage": "worlds/swamp/levels/one/stage.json",
 *              "links": [{"kind": "next", "to": "two", "passage": "fade"}]}, ...],
 *  "cheats": ["one", "two"]}
 * </pre>
 * 
 * @param title The key of the name of the story in the strings files.
 * @param difficulties The keys of the difficulty files of the story, in the order of the menu, at least one.
 * @param start The id of the first stage.
 * @param stages The stages of the story, at least one.
 * @param cheats The ids of the stages the keys of the cheat mode jump to, in the order of the keys (F1 to F10, then 1
 *            to 4), empty if none: a key without id does nothing.
 * @param ending {@code true} if the ending of the game plays at the end of the story, by default; {@code false} to go
 *            back to the launcher menu at once.
 * @param sword The level of the sword of the hero at a new game of the story, {@link Stock#SWORD_NEW_GAME} by default
 *            (member {@code sword}: 3 for the Desert, docs/remake/desert.md, "Story set").
 */
public record StoryFile(String title, List<ResourceKey> difficulties, String start, List<StoryStage> stages,
                        List<String> cheats, boolean ending, int sword)
{
    /** Name of the format. */
    public static final String FORMAT = DataFiles.PREFIX + "story";
    /** Newest version of the format. */
    public static final int VERSION = 1;

    /** Highest level of the sword (hero-fight.md, "State"). */
    private static final int SWORD_MAX = 4;
    /** Refusal of an id of no stage. */
    private static final String NO_STAGE = "No stage of id ";

    /** Members of a link. */
    private static final Schema LINK = new Schema();
    /** Kind of the link. */
    private static final Parameter<String> KIND = LINK.choice("kind", LinkKind.getFileNames())
                                                      .description("Kind of the link.")
                                                      .required();
    /** Target of the link. */
    private static final Parameter<String> TO = LINK.text("to")
                                                    .description("Id of the stage it leads to; none ends the story.")
                                                    .minLength(1)
                                                    .optional();
    /** Passage of the link. */
    private static final Parameter<String> PASSAGE = LINK.choice("passage", Passage.getFileNames())
                                                         .description("Passage to the next stage; none for the "
                                                                      + "passage of the original.")
                                                         .optional();
    /** Condition of the link. */
    private static final Parameter<String> CONDITION = LINK.text("condition")
                                                           .description("Condition of a condition link: amulet...")
                                                           .minLength(1)
                                                           .optional();
    /** Members of a stage. */
    private static final Schema STAGE = new Schema();
    /** Id of the stage. */
    private static final Parameter<String> ID = STAGE.text("id")
                                                     .description("Id of the stage in the story.")
                                                     .minLength(1)
                                                     .required();
    /** File of the stage. */
    private static final Parameter<String> FILE = STAGE.resourceKey("stage")
                                                       .description("Stage file.")
                                                       .minLength(1)
                                                       .required();
    /** Links of the stage. */
    private static final Parameter<List<Configuration>> LINKS = STAGE.object("links", LINK)
                                                                     .description("Links from the stage.")
                                                                     .list()
                                                                     .defaultValue(List.of());
    /** Members of the root. */
    private static final Schema SCHEMA = new Schema();
    /** Name of the story. */
    private static final Parameter<String> TITLE_MEMBER = SCHEMA.text("title")
                                                                .description(
                                                                    "Key of the name of the story in the strings.")
                                                                .minLength(1)
                                                                .required();
    /** Difficulties of the story. */
    private static final Parameter<List<String>> DIFFICULTIES_MEMBER = SCHEMA.resourceKey("difficulties")
                                                                             .description("Difficulty files, in order.")
                                                                             .minLength(1)
                                                                             .list()
                                                                             .minCount(1)
                                                                             .required();
    /** First stage. */
    private static final Parameter<String> START_MEMBER = SCHEMA.text("start")
                                                                .description("Id of the first stage.")
                                                                .minLength(1)
                                                                .required();
    /** Stages of the story. */
    private static final Parameter<List<Configuration>> STAGES_MEMBER = SCHEMA.object("stages", STAGE)
                                                                              .description("Stages of the story.")
                                                                              .list()
                                                                              .minCount(1)
                                                                              .required();
    /** Stages of the keys of the cheat mode. */
    private static final Parameter<List<String>> CHEATS_MEMBER = SCHEMA.text("cheats")
                                                                       .description(
                                                                           "Ids of the stages of the cheat keys.")
                                                                       .minLength(1)
                                                                       .list()
                                                                       .maxCount(Actions.STAGE_COUNT)
                                                                       .defaultValue(List.of());

    /** Ending of the game at the end of the story. */
    private static final Parameter<Boolean> ENDING_MEMBER = SCHEMA.bool("ending")
                                                                  .description("Whether the ending of the game plays "
                                                                               + "at the end of the story.")
                                                                  .defaultValue(Boolean.TRUE);
    /** Sword of the hero at a new game. */
    private static final Parameter<Integer> SWORD_MEMBER = SCHEMA.integer("sword")
                                                                 .description("Level of the sword of the hero at a "
                                                                              + "new game of the story.")
                                                                 .min(Integer.valueOf(Stock.SWORD_NEW_GAME))
                                                                 .max(Integer.valueOf(SWORD_MAX))
                                                                 .defaultValue(Integer.valueOf(Stock.SWORD_NEW_GAME));

    static
    {
        SCHEMA.close();
    }

    /**
     * Keep the values.
     * 
     * @param title The key of the name of the story in the strings files.
     * @param difficulties The keys of the difficulty files of the story.
     * @param start The id of the first stage.
     * @param stages The stages of the story.
     * @param cheats The ids of the stages of the keys of the cheat mode, in the order of the keys.
     * @param ending {@code true} if the ending of the game plays at the end of the story.
     * @param sword The level of the sword of the hero at a new game of the story.
     */
    public StoryFile
    {
        difficulties = List.copyOf(difficulties);
        stages = List.copyOf(stages);
        cheats = List.copyOf(cheats);
    }

    /**
     * Create a story that ends with the ending of the game.
     * 
     * @param title The key of the name of the story in the strings files.
     * @param difficulties The keys of the difficulty files of the story.
     * @param start The id of the first stage.
     * @param stages The stages of the story.
     * @param cheats The ids of the stages of the keys of the cheat mode, in the order of the keys.
     */
    public StoryFile(String title, List<ResourceKey> difficulties, String start, List<StoryStage> stages,
                     List<String> cheats)
    {
        this(title, difficulties, start, stages, cheats, true);
    }

    /**
     * Create a story whose hero starts with the first sword.
     * 
     * @param title The key of the name of the story in the strings files.
     * @param difficulties The keys of the difficulty files of the story.
     * @param start The id of the first stage.
     * @param stages The stages of the story.
     * @param cheats The ids of the stages of the keys of the cheat mode, in the order of the keys.
     * @param ending {@code true} if the ending of the game plays at the end of the story.
     */
    public StoryFile(String title, List<ResourceKey> difficulties, String start, List<StoryStage> stages,
                     List<String> cheats, boolean ending)
    {
        this(title, difficulties, start, stages, cheats, ending, Stock.SWORD_NEW_GAME);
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
     * Load a story file, or its override.
     * 
     * @param resources The resources of the game.
     * @param key The key of the file.
     * @return The story.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is refused, with its name and the field.
     */
    public static StoryFile load(Resources resources, ResourceKey key)
    {
        return read(DataFiles.read(resources, key));
    }

    /**
     * Read the root of a story file.
     * 
     * @param root The root of the document.
     * @return The story.
     * @throws com.b3dgs.lionengine.DefinitionException If the document is refused, with its source and the field.
     */
    public static StoryFile read(JsonValue root)
    {
        final Configuration configuration = DataFiles.open(root, FORMAT, VERSION);
        final List<ResourceKey> difficulties = new ArrayList<>();
        for (final String difficulty : DIFFICULTIES_MEMBER.read(configuration))
        {
            difficulties.add(new ResourceKey(difficulty));
        }
        final List<Configuration> stageConfigurations = STAGES_MEMBER.read(configuration);
        final Set<String> ids = readIds(stageConfigurations);
        final String start = START_MEMBER.read(configuration);
        if (!ids.contains(start))
        {
            throw configuration.createError(START_MEMBER.getName(), NO_STAGE + start);
        }
        final List<StoryStage> stages = new ArrayList<>();
        for (final Configuration stage : stageConfigurations)
        {
            final List<StoryLink> links = new ArrayList<>();
            for (final Configuration link : LINKS.read(stage))
            {
                links.add(readLink(link, ids));
            }
            stages.add(new StoryStage(ID.read(stage), new ResourceKey(FILE.read(stage)), links));
        }
        final List<String> cheats = CHEATS_MEMBER.read(configuration);
        for (final String cheat : cheats)
        {
            if (!ids.contains(cheat))
            {
                throw configuration.createError(CHEATS_MEMBER.getName(), NO_STAGE + cheat);
            }
        }
        final StoryFile story = new StoryFile(TITLE_MEMBER.read(configuration),
                                              difficulties,
                                              start,
                                              stages,
                                              cheats,
                                              ENDING_MEMBER.read(configuration).booleanValue(),
                                              SWORD_MEMBER.read(configuration).intValue());
        configuration.checkAllRead();
        return story;
    }

    /**
     * Read the ids of the stages, all of them before any link is checked, since a link can lead to a later stage.
     * 
     * @param stages The objects of the stages.
     * @return The ids of the stages.
     * @throws com.b3dgs.lionengine.DefinitionException If an id is used twice.
     */
    private static Set<String> readIds(List<Configuration> stages)
    {
        final Set<String> ids = new HashSet<>();
        for (final Configuration stage : stages)
        {
            final String id = ID.read(stage);
            if (!ids.add(id))
            {
                throw stage.createError(ID.getName(), "Stage id used twice: " + id);
            }
        }
        return ids;
    }

    /**
     * Read a link and check it.
     * 
     * @param link The object of the link.
     * @param ids The ids of the stages of the story.
     * @return The link.
     * @throws com.b3dgs.lionengine.DefinitionException If it leads to no stage of the story, or its condition does not
     *             match its kind.
     */
    private static StoryLink readLink(Configuration link, Set<String> ids)
    {
        final String to = TO.isPresent(link) ? TO.read(link) : null;
        if (to != null && !ids.contains(to))
        {
            throw link.createError(TO.getName(), NO_STAGE + to);
        }
        final boolean conditional = CONDITION.isPresent(link);
        final LinkKind kind = LinkKind.fromFileName(KIND.read(link));
        if (conditional != (kind == LinkKind.CONDITION))
        {
            throw link.createError(conditional ? CONDITION.getName() : KIND.getName(),
                                   "A condition goes with the kind " + LinkKind.CONDITION.getFileName() + " only");
        }
        final Passage passage = PASSAGE.isPresent(link) ? Passage.fromFileName(PASSAGE.read(link)) : null;
        return new StoryLink(kind, to, passage, conditional ? CONDITION.read(link) : null);
    }

    /**
     * Get a stage of the story.
     * 
     * @param id The id of the stage.
     * @return The stage, {@code null} if none has this id.
     */
    public StoryStage getStage(String id)
    {
        for (final StoryStage stage : stages)
        {
            if (stage.id().equals(id))
            {
                return stage;
            }
        }
        return null;
    }
}

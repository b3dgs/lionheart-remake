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
import java.util.stream.Stream;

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
 *  "cheats": ["one", "two"],
 *  "chains": [{"levels": "beginner", "start": "small", "stages": [...], "cheats": ["small"]}]}
 * </pre>
 * 
 * <p>
 * A story may have another chain of stages for the difficulties of a version of the levels, its {@code chains}: its own
 * start, stages, links and cheat keys, checked as those of the story ({@link #getChain(String)}). The beginner has one
 * stage by world this way (docs/remake/beginner.md).
 * </p>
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
 * @param chains The other chains of the story, by version of the levels; empty for none.
 */
public record StoryFile(String title, List<ResourceKey> difficulties, String start, List<StoryStage> stages,
                        List<String> cheats, boolean ending, int sword, Map<String, StoryChain> chains)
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
    /** Members of a chain. */
    private static final Schema CHAIN = new Schema();
    /** Version of the levels of a chain. */
    private static final Parameter<String> CHAIN_LEVELS = CHAIN.text("levels")
                                                               .description("Version of the levels that plays it.")
                                                               .minLength(1)
                                                               .required();
    /** First stage of a chain. */
    private static final Parameter<String> CHAIN_START = CHAIN.text(START_MEMBER.getName())
                                                              .description("Id of its first stage.")
                                                              .minLength(1)
                                                              .required();
    /** Stages of a chain. */
    private static final Parameter<List<Configuration>> CHAIN_STAGES = CHAIN.object(STAGES_MEMBER.getName(), STAGE)
                                                                            .description("Stages of the chain.")
                                                                            .list()
                                                                            .minCount(1)
                                                                            .required();
    /** Stages of the keys of the cheat mode of a chain. */
    private static final Parameter<List<String>> CHAIN_CHEATS = CHAIN.text(CHEATS_MEMBER.getName())
                                                                     .description(
                                                                         "Ids of the stages of its cheat keys.")
                                                                     .minLength(1)
                                                                     .list()
                                                                     .maxCount(Actions.STAGE_COUNT)
                                                                     .defaultValue(List.of());
    /** The other chains. */
    private static final Parameter<List<Configuration>> CHAINS_MEMBER = SCHEMA.object("chains", CHAIN)
                                                                       .description("Other chains of stages, each for "
                                                                                    + "a version of the levels.")
                                                                       .list()
                                                                       .defaultValue(List.of());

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
     * @param chains The other chains of the story, by version of the levels.
     */
    public StoryFile
    {
        chains = Map.copyOf(chains);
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
        this(title, difficulties, start, stages, cheats, ending, Stock.SWORD_NEW_GAME, Map.of());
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
        final Map<String, StoryChain> chains = new LinkedHashMap<>();
        for (final Configuration chain : CHAINS_MEMBER.read(configuration))
        {
            final String levels = CHAIN_LEVELS.read(chain);
            if (chains.put(levels, readChain(chain, CHAIN_START, CHAIN_STAGES, CHAIN_CHEATS)) != null)
            {
                throw chain.createError(CHAIN_LEVELS.getName(), "Two chains for the levels " + levels);
            }
        }
        final StoryChain main = readChain(configuration, START_MEMBER, STAGES_MEMBER, CHEATS_MEMBER);
        final StoryFile story = new StoryFile(TITLE_MEMBER.read(configuration),
                                              difficulties,
                                              main.start(),
                                              main.stages(),
                                              main.cheats(),
                                              ENDING_MEMBER.read(configuration).booleanValue(),
                                              SWORD_MEMBER.read(configuration).intValue(),
                                              chains);
        configuration.checkAllRead();
        return story;
    }

    /**
     * Read a chain of stages and check it: its start, its links and its cheat keys name its own stages.
     * 
     * @param from The object that holds it: the root, or a chain.
     * @param startMember The member of its first stage.
     * @param stagesMember The member of its stages.
     * @param cheatsMember The member of its cheat keys.
     * @return The chain.
     * @throws com.b3dgs.lionengine.DefinitionException If it names a stage it does not have.
     */
    private static StoryChain readChain(Configuration from,
                                        Parameter<String> startMember,
                                        Parameter<List<Configuration>> stagesMember,
                                        Parameter<List<String>> cheatsMember)
    {
        final List<Configuration> stageConfigurations = stagesMember.read(from);
        final Set<String> ids = readIds(stageConfigurations);
        final String start = startMember.read(from);
        if (!ids.contains(start))
        {
            throw from.createError(startMember.getName(), NO_STAGE + start);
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
        final List<String> cheats = cheatsMember.read(from);
        for (final String cheat : cheats)
        {
            if (!ids.contains(cheat))
            {
                throw from.createError(cheatsMember.getName(), NO_STAGE + cheat);
            }
        }
        return new StoryChain(start, stages, cheats);
    }

    /**
     * Get the story as a version of the levels plays it: with the start, the stages and the cheat keys of its chain.
     * 
     * @param levels The version of the levels of the difficulty ({@link DifficultyFile#levels()}).
     * @return The story with its chain, this story when it has no chain for the version.
     */
    public StoryFile getChain(String levels)
    {
        final StoryChain chain = chains.get(levels);
        return chain == null ? this
                             : new StoryFile(title, difficulties, chain.start(), chain.stages(), chain.cheats(), ending,
                                             sword, Map.of());
    }

    /**
     * Get the story as a stage started apart plays it: with the chain of the version of the levels, or with the chain
     * that holds the stage when the one of the version does not.
     * 
     * @param levels The version of the levels of the difficulty.
     * @param stage The stage file started.
     * @return The story with the chain, the one of the version when no chain holds the stage.
     */
    public StoryFile getChain(String levels, ResourceKey stage)
    {
        final StoryFile played = getChain(levels);
        if (played.hasStage(stage))
        {
            return played;
        }
        return Stream.concat(Stream.of(this), chains.keySet().stream().sorted().map(this::getChain))
                     .filter(chain -> chain.hasStage(stage))
                     .findFirst()
                     .orElse(played);
    }

    /**
     * Tell if a stage file is one of the stages.
     * 
     * @param stage The stage file.
     * @return {@code true} if a stage plays it.
     */
    private boolean hasStage(ResourceKey stage)
    {
        return stages.stream().anyMatch(played -> played.stage().equals(stage));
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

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
package com.b3dgs.lionheart.convert.level;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.stage.LinkKind;
import com.b3dgs.lionheart.stage.StoryFile;
import com.b3dgs.lionheart.stage.StoryLink;
import com.b3dgs.lionheart.stage.StoryStage;

/**
 * Where the exits of the levels lead: the links of the story of the game ({@value #STORY}, written by hand), not the
 * numbers of the stages of the script of the original. An ordinary exit leads to the stage of the link {@code next} of
 * its stage in the story, else of its only link that is not secret; the secret exit leads to the stage of its link
 * {@code secret}. The exit enters the level at {@value Levels#START}, or at {@value Levels#RETURN} for a link
 * {@code return}. A stage whose exit has no fitting link fails the conversion. The exit of a stage alone in its story
 * ({@link #ALONE}) names its own level, as an exit needs one: the end of the story takes it.
 */
public final class Exits
{
    /** The story of the game, in the resources of the game. */
    static final String STORY = "stories/lionheart/story.json";
    /** The exits of a stage alone in its story. */
    static final Exits ALONE = new Exits(null, List.of());
    /** Name of the stage file of a stage. */
    private static final String STAGE_FILE = "/stage.json";
    /** Name of the level file of a stage. */
    private static final String LEVEL_FILE = "/level.json";
    /** Start of an error. */
    private static final String STAGE = "Stage ";

    /** The story, {@code null} for a stage alone in its story. */
    private final StoryFile storyFile;
    /** The stages an exit can lead to. */
    private final List<Stage> targets;

    /**
     * Create the exits of a story.
     * 
     * @param story The story, {@code null} for a stage alone in its story.
     * @param stages The stages an exit can lead to.
     */
    Exits(StoryFile story, List<Stage> stages)
    {
        super();

        storyFile = story;
        targets = List.copyOf(stages);
    }

    /**
     * Read the story of the game from the class path, where the resources of the game are.
     * 
     * @return The exits of the stages of the original.
     * @throws IOException If the story cannot be read.
     */
    static Exits load() throws IOException
    {
        return load("normal", Stage.ALL);
    }

    /**
     * Read a chain of the story of the game from the class path, where the resources of the game are.
     * 
     * @param levels The version of the levels that plays the chain.
     * @param stages The stages an exit can lead to.
     * @return The exits.
     * @throws IOException If the story cannot be read.
     */
    public static Exits load(String levels, List<Stage> stages) throws IOException
    {
        try (InputStream input = Exits.class.getClassLoader().getResourceAsStream(STORY))
        {
            if (input == null)
            {
                throw new IOException("No story " + STORY + " on the class path");
            }
            return new Exits(StoryFile.read(new JsonReader().read(input.readAllBytes(), STORY)).getChain(levels),
                             stages);
        }
    }

    /**
     * Get where an exit of a stage leads.
     * 
     * @param stage The stage of the exit.
     * @param secret {@code true} for the secret exit.
     * @return The target.
     * @throws IllegalStateException If the story has no fitting link for the exit, or the stage it leads to is not
     *             converted.
     */
    Target of(Stage stage, boolean secret)
    {
        if (storyFile == null)
        {
            return new Target(new ResourceKey(stage.getFolder() + LEVEL_FILE), Levels.START);
        }
        final StoryStage from = find(stage.getFolder() + STAGE_FILE);
        final StoryLink link = from == null ? null : link(from, secret);
        if (link == null)
        {
            throw new IllegalStateException(STAGE + stage.getName() + ": no link " + (secret ? "secret" : "next")
                                            + " of the story " + STORY + " for its " + (secret ? "secret " : "")
                                            + "exit");
        }
        final StoryStage to = storyFile.getStage(link.to());
        for (final Stage target : targets)
        {
            if (to != null && to.stage().path().equals(target.getFolder() + STAGE_FILE))
            {
                final String entry = link.kind() == LinkKind.RETURN ? Levels.RETURN : Levels.START;
                return new Target(new ResourceKey(target.getFolder() + LEVEL_FILE), entry);
            }
        }
        throw new IllegalStateException(STAGE + stage.getName() + ": the link of its exit leads to " + link.to()
                                        + ", not a converted stage");
    }

    /**
     * Find the stage of the story that plays a stage file.
     * 
     * @param file The key of the stage file.
     * @return The stage of the story, {@code null} if none.
     */
    private StoryStage find(String file)
    {
        for (final StoryStage stage : storyFile.stages())
        {
            if (stage.stage().path().equals(file))
            {
                return stage;
            }
        }
        return null;
    }

    /**
     * Get the link an exit takes.
     * 
     * @param from The stage of the exit in the story.
     * @param secret {@code true} for the secret exit.
     * @return The link {@code secret} for the secret exit, else the link {@code next} or the only link that is not
     *         secret; {@code null} if none fits or it leads nowhere.
     */
    private static StoryLink link(StoryStage from, boolean secret)
    {
        StoryLink found = null;
        final List<StoryLink> others = new ArrayList<>();
        for (final StoryLink link : from.links())
        {
            if (found == null && link.kind() == (secret ? LinkKind.SECRET : LinkKind.NEXT))
            {
                found = link;
            }
            if (link.kind() != LinkKind.SECRET)
            {
                others.add(link);
            }
        }
        if (found == null && !secret)
        {
            found = only(others);
        }
        return found == null || found.isEnd() ? null : found;
    }

    /**
     * Get the only link of a list.
     * 
     * @param links The links.
     * @return The link, {@code null} if there is not one only.
     */
    private static StoryLink only(List<StoryLink> links)
    {
        return links.size() == 1 ? links.get(0) : null;
    }

    /**
     * Where an exit leads.
     * 
     * @param level The level file of the stage it leads to.
     * @param entry The entry of that level.
     */
    record Target(ResourceKey level, String entry)
    {
    }
}

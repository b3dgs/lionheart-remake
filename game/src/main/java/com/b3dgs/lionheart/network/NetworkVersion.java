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
package com.b3dgs.lionheart.network;

import java.util.LinkedHashSet;
import java.util.Set;

import com.b3dgs.lionengine.network.ContentHash;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.sound.MusicTable;
import com.b3dgs.lionheart.stage.StageDifficulty;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.stage.StoryChain;
import com.b3dgs.lionheart.stage.StoryFile;
import com.b3dgs.lionheart.stage.StoryIndex;
import com.b3dgs.lionheart.stage.StoryStage;

/**
 * Version of the game on the network. Two machines play together only with the same: the rules of the messages, the
 * fields shown and the files of the stages, data folder of the player included, since the host names a stage, a kind of
 * actor and a cell by its number.
 */
public final class NetworkVersion
{
    /** Version of the rules of a network game: one more when a message or a step changes its meaning. */
    static final int RULES = 1;
    /** Largest file read. */
    private static final int LARGEST = 1 << 24;

    /**
     * Compute the version from the files.
     * 
     * @param resources The resources.
     * @return The version.
     */
    public static int compute(Resources resources)
    {
        final ContentHash hash = new ContentHash();
        hash.addInt(RULES);
        NetworkSchema.addTo(hash);
        final Set<ResourceKey> files = new LinkedHashSet<>();
        files.add(StoryIndex.KEY);
        files.add(MusicTable.FILE);
        for (final ResourceKey story : NetworkStories.load(resources))
        {
            addStory(resources, story, files);
        }
        for (final ResourceKey file : files)
        {
            hash.addText(file.path());
            for (final byte value : resources.readBytes(file, LARGEST))
            {
                hash.addByte(value);
            }
        }
        return hash.get();
    }

    /**
     * Add the files of a story.
     * 
     * @param resources The resources.
     * @param story The story.
     * @param files The files.
     */
    private static void addStory(Resources resources, ResourceKey story, Set<ResourceKey> files)
    {
        final StoryFile file = StoryFile.load(resources, story);
        files.add(story);
        files.addAll(file.difficulties());
        final Set<ResourceKey> stages = new LinkedHashSet<>();
        file.stages().stream().map(StoryStage::stage).forEach(stages::add);
        file.chains()
            .keySet()
            .stream()
            .sorted()
            .map(file.chains()::get)
            .map(StoryChain::stages)
            .forEach(chain -> chain.stream().map(StoryStage::stage).forEach(stages::add));
        for (final ResourceKey stage : stages)
        {
            addStage(resources, stage, files);
        }
    }

    /**
     * Add the files of a stage.
     * 
     * @param resources The resources.
     * @param stage The stage.
     * @param files The files.
     */
    private static void addStage(Resources resources, ResourceKey stage, Set<ResourceKey> files)
    {
        final StageFile file = StageFile.load(resources, stage);
        files.add(stage);
        final Set<ResourceKey> named = new LinkedHashSet<>();
        named.add(file.level());
        named.add(file.getPlacement(null));
        for (final StageDifficulty difficulty : file.difficulties())
        {
            named.add(file.getLevel(difficulty));
            named.add(file.getPlacement(difficulty));
            if (difficulty.differences() != null)
            {
                named.add(difficulty.differences());
            }
        }
        file.actors().keySet().stream().sorted().map(file.actors()::get).forEach(named::add);
        file.objects().keySet().stream().sorted().map(file.objects()::get).forEach(named::add);
        named.stream().filter(resources::exists).forEach(files::add);
    }

    /**
     * Private constructor.
     */
    private NetworkVersion()
    {
        throw new UnsupportedOperationException();
    }
}

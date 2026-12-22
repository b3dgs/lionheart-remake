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
package com.b3dgs.lionheart.editor;

import java.util.List;

import com.b3dgs.lionengine.editor.EditorExtension;
import com.b3dgs.lionengine.editor.EditorRegistry;
import com.b3dgs.lionengine.editor.EngineExtension;
import com.b3dgs.lionengine.editor.swing.SwingLauncher;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.actor.ActorTypeFile;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.cinematic.CinematicFile;
import com.b3dgs.lionheart.cinematic.Credits;
import com.b3dgs.lionheart.cinematic.PictureTable;
import com.b3dgs.lionheart.core.Marks;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.fight.StrokesFile;
import com.b3dgs.lionheart.gallery.Contents;
import com.b3dgs.lionheart.hero.MovesFile;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.random.PlacesFile;
import com.b3dgs.lionheart.save.BestTimesFile;
import com.b3dgs.lionheart.save.OptionsFile;
import com.b3dgs.lionheart.save.ProgressFile;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.scene.PlaySetup;
import com.b3dgs.lionheart.sound.MusicTable;
import com.b3dgs.lionheart.sound.SoundBank;
import com.b3dgs.lionheart.stage.DifferencesFile;
import com.b3dgs.lionheart.stage.DifficultyFile;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.stage.StoryFile;
import com.b3dgs.lionheart.stage.StoryIndex;
import com.b3dgs.lionheart.stage.WorldFile;
import com.b3dgs.lionheart.theme.ThemeFile;
import com.b3dgs.lionheart.view.HeroFrames;
import com.b3dgs.lionheart.view.ViewMode;

/**
 * The editor launcher of the game: the desktop editor of the engine, its window or its command line, with the
 * extension of the engine and this one, which gives the actions of the game, its scale and base view, its formats
 * (docs/architecture.md, "Data files": world, stage, theme, actor type, placement, differences, difficulty, story,
 * places of the blocks of the random levels, options, save, gallery list) and its playtest hook ({@link
 * PlayScenePlaytest}, any stage file), the names of the marks of its cells and the levels where a play starts, for
 * the stage map (the start of the story, and the stage made with the brush, played alone); a stage file is checked
 * with the levels it plays ({@link StageChecks}). Register here what the game adds: its trait factories and formats.
 * The brush of the editor is measured by {@link BrushMeasure}; {@link DuskStage} made a short stage with it. The data
 * of the game is at the root of the class path ({@link Game#RESOURCES} is empty), so the data folder given to a
 * command, {@code game/src/main/resources}, is the root of the keys and no root is added.
 */
public final class Editor implements EditorExtension
{
    /**
     * The names of the marks of the cells, by bit from the lowest: the bits of {@link Marks}, which the converter
     * writes over the tiles where the original differs from the usual collision (requirements, "Collision from the
     * tile"), the kept floor of the original ({@link Marks#FLOOR}) and its shape.
     */
    static final List<String> MARK_NAMES = List.of("rope",
                                                   "climbing",
                                                   "damaging",
                                                   "deadly",
                                                   "destructible",
                                                   "floor",
                                                   "floor-slope-low",
                                                   "floor-slope-high",
                                                   "floor-to-left",
                                                   "floor-half",
                                                   "wall-left",
                                                   "wall-right");

    /**
     * Get the level where the story starts: the level of the stage of the start of the story of the game.
     * 
     * @return The key of the level file.
     */
    static ResourceKey startLevel()
    {
        final Resources resources = Game.createResources();
        final StoryFile story = StoryFile.load(resources, PlaySetup.ORIGINAL_STORY.story());
        return StageFile.load(resources, story.getStage(story.start()).stage()).level();
    }

    /**
     * Open the editor window on the data folders given, or on none, when a display is there; otherwise run a command
     * of the editor with the extension of the game, then exit with its code.
     * 
     * @param args The data folders of the window, or the command ({@code validate}, {@code serve}, {@code playtest},
     *            {@code help}...) and its arguments.
     */
    public static void main(String[] args) // CHECKSTYLE IGNORE LINE: TrailingComment|UncommentedMain
    {
        SwingLauncher.run(args, new EngineExtension(), new Editor());
    }

    /**
     * Create the extension of the game.
     */
    public Editor()
    {
        super();
    }

    @Override
    public void register(EditorRegistry registry)
    {
        for (final Action action : Actions.LIST)
        {
            registry.addAction(action);
        }
        registry.addRoot("resources");
        registry.setPixelsPerMeter(Scale.PIXELS_PER_METER);
        registry.setLogicalFrame(ViewMode.BASE.getMinWidth(), ViewMode.BASE.getHeight());
        registry.setPlaytest(new PlayScenePlaytest());
        registry.getLevelHooks().addDrawing(new PlacementDrawing());
        registry.getLevelHooks().setPlayFrom(new CursorPlay());
        registry.setMarkNames(MARK_NAMES);
        registry.setStartLevels(List.of(startLevel(), DuskStage.LEVEL));
        registry.addFormat(WorldFile.FORMAT, WorldFile.getSchema(), file -> WorldFile.read(file.root()));
        registry.addFormat(StageFile.FORMAT, StageFile.getSchema(), StageChecks::check);
        registry.addFormat(ThemeFile.FORMAT, ThemeFile.getSchema(), file -> ThemeFile.read(file.root()));
        registry.addFormat(ActorTypeFile.FORMAT, ActorTypeFile.getSchema(), file -> ActorTypeFile.read(file.root()));
        registry.addFormat(PlacementFile.FORMAT, PlacementFile.getSchema(), file -> PlacementFile.read(file.root()));
        registry.addFormat(DifferencesFile.FORMAT,
                           DifferencesFile.getSchema(),
                           file -> DifferencesFile.read(file.root()));
        registry.addFormat(MovesFile.FORMAT, MovesFile.getSchema(), file -> MovesFile.read(file.root()));
        registry.addFormat(StrokesFile.FORMAT, StrokesFile.getSchema(), file -> StrokesFile.read(file.root()));
        registry.addFormat(DifficultyFile.FORMAT, DifficultyFile.getSchema(), file -> DifficultyFile.read(file.root()));
        registry.addFormat(StoryFile.FORMAT, StoryFile.getSchema(), SeamChecks::check);
        registry.addFormat(StoryIndex.FORMAT, StoryIndex.getSchema(), file -> StoryIndex.read(file.root()));
        registry.addFormat(PlacesFile.FORMAT, PlacesFile.getSchema(), file -> PlacesFile.read(file.root()));
        registry.addFormat(OptionsFile.FORMAT, OptionsFile.getSchema(), file -> OptionsFile.read(file.root()));
        registry.addFormat(ProgressFile.FORMAT, ProgressFile.getSchema(), file -> ProgressFile.read(file.root()));
        registry.addFormat(BestTimesFile.FORMAT, BestTimesFile.getSchema(), file -> BestTimesFile.read(file.root()));
        registry.addFormat(SoundBank.FORMAT, SoundBank.getSchema(), file -> SoundBank.read(file.root()));
        registry.addFormat(MusicTable.FORMAT, MusicTable.getSchema(), file -> MusicTable.read(file.root()));
        registry.addFormat(HeroFrames.FORMAT, HeroFrames.getSchema(), file -> HeroFrames.read(file.root()));
        registry.addFormat(Contents.FORMAT, Contents.getSchema(), file -> Contents.read(file.root()));
        registerCinematics(registry);
    }

    /**
     * Register the formats of the cinematics.
     * 
     * @param registry The registry.
     */
    private static void registerCinematics(EditorRegistry registry)
    {
        registry.addFormat(CinematicFile.FORMAT, CinematicFile.getSchema(), file -> CinematicFile.read(file.root()));
        registry.addFormat(PictureTable.FORMAT, PictureTable.getSchema(), file -> PictureTable.read(file.root()));
        registry.addFormat(Credits.FORMAT, Credits.getSchema(), file -> Credits.read(file.root()));
    }
}

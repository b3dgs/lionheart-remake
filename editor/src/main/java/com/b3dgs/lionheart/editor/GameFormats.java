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

import java.util.logging.Level;
import java.util.logging.Logger;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.editor.FileIcon;
import com.b3dgs.lionengine.editor.FormatData;
import com.b3dgs.lionengine.editor.FormatKind;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.actor.ActorTypeFile;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.arena.SupplyFile;
import com.b3dgs.lionheart.arena.WaveFile;
import com.b3dgs.lionheart.cinematic.CinematicFile;
import com.b3dgs.lionheart.cinematic.Credits;
import com.b3dgs.lionheart.cinematic.CreditsLanguage;
import com.b3dgs.lionheart.cinematic.PictureTable;
import com.b3dgs.lionheart.editor.object.SheetPictures;
import com.b3dgs.lionheart.editor.theme.ThemeChoices;
import com.b3dgs.lionheart.fight.StrokesFile;
import com.b3dgs.lionheart.gallery.Contents;
import com.b3dgs.lionheart.hero.MovesFile;
import com.b3dgs.lionheart.random.PlacesFile;
import com.b3dgs.lionheart.save.BestTimesFile;
import com.b3dgs.lionheart.save.OptionsFile;
import com.b3dgs.lionheart.save.ProgressFile;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.sound.MusicTable;
import com.b3dgs.lionheart.sound.SoundBank;
import com.b3dgs.lionheart.stage.DifferencesFile;
import com.b3dgs.lionheart.stage.DifficultyFile;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.stage.StoryFile;
import com.b3dgs.lionheart.stage.StoryIndex;
import com.b3dgs.lionheart.stage.WorldFile;
import com.b3dgs.lionheart.theme.ThemeFile;
import com.b3dgs.lionheart.view.HeroColors;
import com.b3dgs.lionheart.view.HeroFrames;

/**
 * The names and the pictures of the formats of the game in the list of files of the editor: a type of object has the
 * picture of its sheet that shows it best ({@link SheetPictures}), any other file the icon of its kind.
 */
final class GameFormats
{
    /** The log. */
    private static final Logger LOG = Logger.getLogger(GameFormats.class.getName());
    /** The format of the offsets of a sheet, which the converter and the sheets share. */
    private static final String OFFSETS = "lionheart.offsets";
    /** The member of a type of object that holds the key of its sheet. */
    private static final String SHEET = "sheet";

    /**
     * Describe the formats of the game.
     * 
     * @param formats The descriptions.
     */
    static void describe(FormatData formats)
    {
        formats.describe(WorldFile.FORMAT, FormatKind.LEVEL, "World");
        formats.describe(StageFile.FORMAT, FormatKind.LEVEL, "Stage");
        formats.describe(StoryFile.FORMAT, FormatKind.LEVEL, "Story");
        formats.describe(StoryIndex.FORMAT, FormatKind.LEVEL, "List of stories");
        formats.describe(PlacesFile.FORMAT, FormatKind.LEVEL, "Places of a random level");
        formats.describe(DifferencesFile.FORMAT, FormatKind.DATA, "Differences of a level");
        formats.describe(DifficultyFile.FORMAT, FormatKind.DATA, "Difficulty");
        formats.describe(ThemeFile.FORMAT, FormatKind.SCENERY, "Theme");
        formats.describe(ThemeChoices.FORMAT, FormatKind.SCENERY, "Choices of a theme");
        formats.describe(ActorTypeFile.FORMAT, FormatKind.OBJECT, "Object type");
        formats.describe(PlacementFile.FORMAT, FormatKind.OBJECT, "Objects of a level");
        formats.describe(WaveFile.FORMAT, FormatKind.OBJECT, "Waves of an arena");
        formats.describe(SupplyFile.FORMAT, FormatKind.OBJECT, "Supply of an arena");
        describeHero(formats);
        formats.describe(OFFSETS, FormatKind.SPRITE, "Offsets of a sheet");
        formats.describe(OptionsFile.FORMAT, FormatKind.DATA, "Options");
        formats.describe(ProgressFile.FORMAT, FormatKind.DATA, "Saved game");
        formats.describe(BestTimesFile.FORMAT, FormatKind.DATA, "Best times");
        formats.describe(SoundBank.FORMAT, FormatKind.SOUND, "Sounds");
        formats.describe(MusicTable.FORMAT, FormatKind.SOUND, "Music");
        formats.describe(CinematicFile.FORMAT, FormatKind.SCENERY, "Cinematic");
        formats.describe(PictureTable.FORMAT, FormatKind.SPRITE, "Pictures of a cinematic");
        formats.describe(Credits.FORMAT, FormatKind.TEXT, "Credits");
        formats.describe(CreditsLanguage.FORMAT, FormatKind.TEXT, "Credits in a language");
        formats.describe(Contents.FORMAT, FormatKind.TECHNICAL, "List of the gallery");
        final SheetPictures pictures = new SheetPictures(Game.createResources());
        formats.setIcon(ActorTypeFile.FORMAT, root -> findIcon(root, pictures));
    }

    /**
     * Describe the formats of the hero.
     * 
     * @param formats The descriptions.
     */
    private static void describeHero(FormatData formats)
    {
        formats.describe(MovesFile.FORMAT, FormatKind.OBJECT, "Moves of the hero");
        formats.describe(StrokesFile.FORMAT, FormatKind.OBJECT, "Strokes of the hero");
        formats.describe(HeroFrames.FORMAT, FormatKind.SPRITE, "Pictures of the hero");
        formats.describe(HeroColors.FORMAT, FormatKind.SPRITE, "Colours of the hero");
    }

    /**
     * Find the picture of a type of object.
     * 
     * @param root The type.
     * @param pictures The pictures of the sheets of the game.
     * @return The cell that shows it best; the one the editor chooses for a sheet the game does not have yet; {@code
     *         null} without a sheet.
     */
    private static FileIcon findIcon(JsonValue root, SheetPictures pictures)
    {
        FileIcon icon = null;
        try
        {
            final String sheet = new Configuration(root.asObject()).getString(SHEET, "");
            if (!sheet.isEmpty())
            {
                final ResourceKey key = new ResourceKey(sheet);
                final SheetPictures.Picture picture = pictures.get(key);
                icon = picture == null ? FileIcon.of(key) : new FileIcon(key, null, picture.cell());
            }
        }
        catch (final DefinitionException | IllegalArgumentException exception)
        {
            LOG.log(Level.FINE, exception, () -> "No sheet named");
        }
        return icon;
    }

    /**
     * Private constructor.
     */
    private GameFormats()
    {
        super();
    }
}

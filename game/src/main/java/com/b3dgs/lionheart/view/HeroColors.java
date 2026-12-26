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
package com.b3dgs.lionheart.view;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.graphics.ColorMapping;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFiles;

/**
 * The colours of the clothes of the heroes, {@code hero/colors.json} ({@code lionheart.hero-colors};
 * docs/remake/versus.md, "Colours"): the colours of the clothes in the sheets of the hero and in the face of the
 * panel, and what each player has in their place. The first player keeps those of the original.
 * 
 * <pre>
 * {"format": "lionheart.hero-colors", "version": 1,
 *  "clothes": ["#222255"], "face": ["#000000"],
 *  "players": [{"name": "blue", "clothes": ["#222255"], "face": ["#77AAFF"]},
 *              {"name": "green", "clothes": ["#225522"], "face": ["#22AA22"]}]}
 * </pre>
 * 
 * @param clothes The change of the colours of the hero of each player.
 * @param faces The change of the colours of the face of each player in the panel.
 */
public record HeroColors(List<ColorMapping> clothes, List<ColorMapping> faces)
{
    /** Name of the format. */
    public static final String FORMAT = DataFiles.PREFIX + "hero-colors";
    /** Newest version of the format. */
    public static final int VERSION = 1;
    /** Key of the file. */
    public static final ResourceKey FILE = new ResourceKey("hero/colors.json");
    /** Name of the member of the clothes. */
    private static final String CLOTHES_MEMBER = "clothes";
    /** Name of the member of the face. */
    private static final String FACE_MEMBER = "face";

    /** Members of a player. */
    private static final Schema PLAYER = new Schema();
    /** Name of the colours of a player. */
    private static final Parameter<String> NAME = PLAYER.text("name").description("Name of the colour.").required();
    /** Clothes of a player. */
    private static final Parameter<List<Integer>> PLAYER_CLOTHES = PLAYER.color(CLOTHES_MEMBER)
                                                                         .description("Colours of his clothes, in the "
                                                                                      + "order of those of the sheet.")
                                                                         .list()
                                                                         .required();
    /** Face of a player. */
    private static final Parameter<List<Integer>> PLAYER_FACE = PLAYER.color(FACE_MEMBER)
                                                                      .description("Colours of the outline and the "
                                                                                   + "clothes of his face, in the "
                                                                                   + "order of those of the picture.")
                                                                      .list()
                                                                      .required();
    /** Members of the root. */
    private static final Schema SCHEMA = new Schema();
    /** Clothes in the sheets. */
    private static final Parameter<List<Integer>> SHEET_CLOTHES = SCHEMA.color(CLOTHES_MEMBER)
                                                                        .description("Colours of the clothes in the "
                                                                                     + "sheets of the hero.")
                                                                        .list()
                                                                        .required();
    /** Clothes in the face. */
    private static final Parameter<List<Integer>> SHEET_FACE = SCHEMA.color(FACE_MEMBER)
                                                                     .description("Colours of the outline and of the "
                                                                                  + "clothes in the face of the panel.")
                                                                     .list()
                                                                     .required();
    /** Players. */
    private static final Parameter<List<Configuration>> PLAYERS = SCHEMA.object("players", PLAYER)
                                                                        .description("Colours of each player.")
                                                                        .list()
                                                                        .minCount(1)
                                                                        .required();

    static
    {
        PLAYER.close();
        SCHEMA.close();
    }

    /**
     * Keep the values.
     * 
     * @param clothes The change of the colours of the hero of each player.
     * @param faces The change of the colours of the face of each player.
     */
    public HeroColors
    {
        clothes = List.copyOf(clothes);
        faces = List.copyOf(faces);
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
     * Load the colours of the game, or their override.
     * 
     * @param resources The resources of the game.
     * @return The colours.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is refused, with its name and the field.
     */
    public static HeroColors load(Resources resources)
    {
        return read(DataFiles.read(resources, FILE));
    }

    /**
     * Read the root of the file.
     * 
     * @param root The root of the document.
     * @return The colours.
     * @throws com.b3dgs.lionengine.DefinitionException If the document is refused, with its source and the field, or
     *             if a player has not as many colours as the pictures.
     */
    public static HeroColors read(JsonValue root)
    {
        final Configuration configuration = DataFiles.open(root, FORMAT, VERSION);
        final List<Integer> clothes = SHEET_CLOTHES.read(configuration);
        final List<Integer> face = SHEET_FACE.read(configuration);
        final List<ColorMapping> heroes = new ArrayList<>();
        final List<ColorMapping> faces = new ArrayList<>();
        for (final Configuration player : PLAYERS.read(configuration))
        {
            NAME.read(player);
            heroes.add(readMapping(player, PLAYER_CLOTHES, clothes));
            faces.add(readMapping(player, PLAYER_FACE, face));
            player.checkAllRead();
        }
        configuration.checkAllRead();
        return new HeroColors(heroes, faces);
    }

    /**
     * Read the colours of a player.
     * 
     * @param player The object of the player.
     * @param parameter The member of the colours.
     * @param sources The colours of the picture they take the place of.
     * @return The change of the colours.
     */
    private static ColorMapping readMapping(Configuration player,
                                            Parameter<List<Integer>> parameter,
                                            List<Integer> sources)
    {
        final List<Integer> targets = parameter.read(player);
        if (targets.size() != sources.size())
        {
            throw player.createError(parameter.getName(), "Not as many colours as the picture: " + sources.size());
        }
        ColorMapping mapping = ColorMapping.NONE;
        for (int i = 0; i < targets.size(); i++)
        {
            if (!targets.get(i).equals(sources.get(i)))
            {
                mapping = mapping.with(sources.get(i).intValue(), targets.get(i).intValue());
            }
        }
        return mapping;
    }

    /**
     * Get the change of the colours of the hero of a player.
     * 
     * @param player The index of the player; the colours start again after the last ones.
     * @return The change, none for the first player.
     */
    public ColorMapping getClothes(int player)
    {
        return clothes.get(player % clothes.size());
    }

    /**
     * Get the change of the colours of the face of a player in the panel, for the players who share a view: its outline
     * tells the player.
     * 
     * @param player The index of the player; the colours start again after the last ones.
     * @return The change.
     */
    public ColorMapping getFace(int player)
    {
        return faces.get(player % faces.size());
    }
}

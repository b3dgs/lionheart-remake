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
/**
 * The command line of the converters ({@link com.b3dgs.lionheart.convert.Convert}), their contract and their registry:
 * the original material of {@code original/} converted to the resources of the game, never shipped. A converted file is
 * written again whole by its converter, never edited (docs/decisions/0008-converted-files.md). The reader of the XML
 * files of the old remake ({@link com.b3dgs.lionheart.convert.OldXml}), used by several converters, is here. It calls
 * the game and the engine.
 */
package com.b3dgs.lionheart.convert;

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
package com.b3dgs.lionheart.save;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.edit.JsonValues;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionengine.input.BindingsBuilder;
import com.b3dgs.lionengine.input.GamepadButton;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.input.PlayerBindings;
import com.b3dgs.lionheart.view.ViewMode;

/**
 * Test {@link OptionsFile}.
 */
final class OptionsFileTest
{
    /** Key of the file. */
    private static final ResourceKey KEY = Saves.OPTIONS_KEY;

    /**
     * Read a document.
     * 
     * @param text The document.
     * @return The options.
     */
    private static Options read(String text)
    {
        return OptionsFile.decode(KEY, text.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Test that a file of the format alone gives the defaults: every option of the original off, the default
     * bindings.
     */
    @Test
    void testDefaults()
    {
        final Options options = read("{\"format\": \"lionheart.options\", \"version\": 1}");

        assertEquals(OptionsFile.write(Options.DEFAULT).length, OptionsFile.write(options).length);
        assertArrayEquals(OptionsFile.write(Options.DEFAULT), OptionsFile.write(options));
        assertEquals(ViewMode.WIDE, options.view());
        assertEquals("lionengine:none", options.filter());
        assertEquals(Options.SYSTEM_LANGUAGE, options.language());
        assertEquals("fr", options.getLanguage("fr"));
        assertEquals(1, options.bindings().size());
    }

    /**
     * Test that the options written are read again equal, the bindings of each player included.
     */
    @Test
    void testRoundTrip()
    {
        final Options options = new Options(ViewMode.BASE,
                                            true,
                                            "lionengine:crt",
                                            true,
                                            true,
                                            "de",
                                            0.5,
                                            0.25,
                                            List.of(Actions.createDefaultBindings(),
                                                    new BindingsBuilder(Actions.createDefaultBindings())
                                                            .clear(Actions.LEFT)
                                                            .clear(Actions.JUMP)
                                                            .bind(Actions.JUMP, Key.UP)
                                                            .build())).change()
                                                                      .splitScreen(true)
                                                                      .build();

        final byte[] bytes = OptionsFile.write(options);
        final Options read = OptionsFile.decode(KEY, bytes);

        assertTrue(read.splitScreen());
        assertFalse(Options.DEFAULT.splitScreen());
        assertArrayEquals(bytes, OptionsFile.write(read));
        assertEquals(ViewMode.BASE, read.view());
        assertTrue(read.originalGame());
        assertEquals(ViewMode.ORIGINAL, read.playedView(), "the option Original game");
        assertEquals("de", read.getLanguage("fr"));
        assertEquals(0.25, read.effectsVolume());
        assertArrayEquals(new int[]
        {
            Key.UP
        }, read.getBindings(1).getCodes(Actions.JUMP));
        assertEquals(0, read.getBindings(1).getCodes(Actions.LEFT).length);
        assertArrayEquals(Actions.createDefaultBindings(2).getCodes(Actions.LEFT), read.getBindings(2)
                                                                                      .getCodes(Actions.LEFT));
        assertEquals("lionheart.options",
                     new JsonReader().read(bytes, KEY.path()).asObject().get("format").asString());
    }

    /**
     * Test the option "Original game": one member of the file, off by default; the view of the file is Base or Wide,
     * the view of the original refused there and in the options, where only the option gives it.
     */
    @Test
    void testOriginalGame()
    {
        assertFalse(Options.DEFAULT.originalGame());
        assertEquals(Options.DEFAULT_VIEW, Options.DEFAULT.playedView());
        final Options original = Options.DEFAULT.change().view(ViewMode.BASE).originalGame(true).build();
        final String text = new String(OptionsFile.write(original), StandardCharsets.UTF_8);
        assertTrue(text.matches("(?s).*\"originalGame\"\\s*:\\s*true.*"), text);
        assertFalse(text.contains("originalFlicker") || text.contains("originalHalfRate"), text);
        final Options read = OptionsFile.decode(KEY, OptionsFile.write(original));
        assertTrue(read.originalGame());
        assertEquals(ViewMode.BASE, read.view(), "the view chosen, kept for the way back");
        assertEquals(ViewMode.ORIGINAL, read.playedView());
        assertFalse(read.change().dynamicEffects(true).build().showsDynamicEffects(), "none in the original game");
        assertTrue(read.change().originalGame(false).dynamicEffects(true).build().showsDynamicEffects());
        final OptionsBuilder originalView = Options.DEFAULT.change().view(ViewMode.ORIGINAL);
        assertThrows(IllegalArgumentException.class, originalView::build);
        final byte[] refused = "{\"format\": \"lionheart.options\", \"version\": 1, \"view\": \"original\"}"
                                                                                                   .getBytes(StandardCharsets.UTF_8);
        assertThrows(DefinitionException.class, () -> OptionsFile.decode(KEY, refused));
    }

    /**
     * Test that the story, the difficulty, the whole scaling and the touch controls are written and read again, and
     * that a touch size out of range is refused.
     */
    @Test
    void testStoryAndTouch()
    {
        assertEquals("lionheart", Options.DEFAULT.story());
        assertEquals("normal", Options.DEFAULT.difficulty());
        final Options options = Options.DEFAULT.change()
                                                .story("other")
                                                .difficulty("hard")
                                                .wholeScaling(true)
                                                .touchLeftHanded(true)
                                                .touchSize(2)
                                                .build();
        final Options read = OptionsFile.decode(KEY, OptionsFile.write(options));

        assertArrayEquals(OptionsFile.write(options), OptionsFile.write(read));
        assertEquals("other", read.story());
        assertEquals("hard", read.difficulty());
        assertTrue(read.wholeScaling());
        assertTrue(read.touchLeftHanded());
        assertEquals(2, read.touchSize());
        final OptionsBuilder tooLarge = Options.DEFAULT.change().touchSize(Options.TOUCH_SIZES);
        assertThrows(IllegalArgumentException.class, tooLarge::build);
        assertThrows(DefinitionException.class,
                     () -> read("{\"format\": \"lionheart.options\", \"version\": 1, \"touchSize\": 7}"));
    }

    /**
     * Test the dynamic effects: on at a first start and in a file without them, written and read again once off.
     */
    @Test
    void testDynamicEffects()
    {
        assertTrue(Options.DEFAULT.dynamicEffects());
        assertTrue(read("{\"format\": \"lionheart.options\", \"version\": 2}").dynamicEffects());
        assertTrue(read("{\"format\": \"lionheart.options\", \"version\": 1}").dynamicEffects());

        final Options options = Options.DEFAULT.change().dynamicEffects(false).build();
        final Options read = OptionsFile.decode(KEY, OptionsFile.write(options));
        assertFalse(read.dynamicEffects());
        assertArrayEquals(OptionsFile.write(options), OptionsFile.write(read));
        assertTrue(read.change().dynamicEffects(true).build().dynamicEffects());
    }

    /**
     * Test the sword level: on at a first start and in a file written while it was off by default, whatever its value,
     * then written and read again once off.
     */
    @Test
    void testSwordLevel()
    {
        assertTrue(Options.DEFAULT.swordLevel());
        assertTrue(read("{\"format\": \"lionheart.options\", \"version\": 4}").swordLevel());
        for (int version = 1; version < OptionsFile.VERSION; version++)
        {
            final Options older = read("{\"format\": \"lionheart.options\", \"version\": " + version
                                       + ", \"swordLevel\": false, \"assistedJump\": true}");
            assertTrue(older.swordLevel(), "version " + version);
            assertTrue(older.assistedJump(), "the other members are kept");
        }

        final Options options = Options.DEFAULT.change().swordLevel(false).build();
        assertFalse(OptionsFile.decode(KEY, OptionsFile.write(options)).swordLevel());
    }

    /**
     * Test that the vertical synchronization is on by default, also in a file written before it, of each version, and is
     * written and read again.
     */
    @Test
    void testVerticalSync()
    {
        assertTrue(Options.DEFAULT.verticalSync());
        assertTrue(read("{\"format\": \"lionheart.options\", \"version\": 2, \"wholeScaling\": true}").verticalSync());
        assertTrue(read("{\"format\": \"lionheart.options\", \"version\": 1, \"ambience\": false}").verticalSync());

        final Options options = Options.DEFAULT.change().verticalSync(false).build();
        final Options read = OptionsFile.decode(KEY, OptionsFile.write(options));
        assertFalse(read.verticalSync());
        assertFalse(read.wholeScaling(), "each member read in its own place");
        assertFalse(read.touchLeftHanded());
        assertArrayEquals(OptionsFile.write(options), OptionsFile.write(read));
        assertTrue(read.change().verticalSync(true).build().verticalSync());
    }

    /**
     * Test a file of the version 1: the option is on if either old member was, a missing one counting with its default
     * (cinematics off, ambience on), and the next save writes the new member only.
     * 
     * @param members The old members of the file, separated by semicolons.
     * @param on The option read.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
        "cinematicEffects": true, "ambience": true   | true
        "cinematicEffects": true, "ambience": false  | true
        "cinematicEffects": false, "ambience": true  | true
        "cinematicEffects": false, "ambience": false | false
        "cinematicEffects": true                     | true
        "cinematicEffects": false                    | true
        "ambience": true                             | true
        "ambience": false                            | false
        "seed": 0                                    | true
        """, quoteCharacter = '\'')
    void testFirstVersionEffects(String members, boolean on)
    {
        final Options options = read("{\"format\": \"lionheart.options\", \"version\": 1, " + members
                                     + ", \"story\": \"other\"}");

        assertEquals(Boolean.valueOf(on), Boolean.valueOf(options.dynamicEffects()));
        assertEquals("other", options.story());
        final String text = new String(OptionsFile.write(options), StandardCharsets.UTF_8);
        assertTrue(text.contains("dynamicEffects"), text);
        assertFalse(text.contains("cinematicEffects") || text.contains("ambience"), text);
        assertThrows(DefinitionException.class,
                     () -> read("{\"format\": \"lionheart.options\", \"version\": 2, \"ambience\": true}"));
    }

    /**
     * Test that the mode of the game and the stage of the stage modes are written and read again, that a file without
     * them, written before the launcher menu, takes the story and the first stage, and that an empty mode is refused.
     */
    @Test
    void testModeAndStage()
    {
        assertEquals("story", Options.DEFAULT.mode());
        assertEquals("", Options.DEFAULT.stage());
        final Options options = Options.DEFAULT.change().mode("speedrun").stage("3-2").build();
        final Options read = OptionsFile.decode(KEY, OptionsFile.write(options));

        assertArrayEquals(OptionsFile.write(options), OptionsFile.write(read));
        assertEquals("speedrun", read.mode());
        assertEquals("3-2", read.stage());
        final Options before = read("{\"format\": \"lionheart.options\", \"version\": 1, \"story\": \"other\"}");
        assertEquals(Options.DEFAULT_MODE, before.mode());
        assertEquals(Options.DEFAULT_STAGE, before.stage());
        assertEquals("other", before.story());
        assertEquals(0, before.seed());
        final Options seeded = Options.DEFAULT.change().seed(9999).build();
        assertEquals(9999, OptionsFile.decode(KEY, OptionsFile.write(seeded)).seed());
        for (final int seed : new int[]
        {
            -1, 10_000
        })
        {
            final OptionsBuilder builder = Options.DEFAULT.change().seed(seed);
            assertThrows(IllegalArgumentException.class, builder::build);
            final String document = "{\"format\": \"lionheart.options\", \"version\": 1, \"seed\": " + seed + "}";
            assertThrows(DefinitionException.class, () -> read(document));
        }
        assertThrows(DefinitionException.class,
                     () -> read("{\"format\": \"lionheart.options\", \"version\": 1, \"mode\": \"\"}"));
    }

    /**
     * Test that a file written before the cheat mode, whose bindings hold only the actions of the play, is read: its
     * own bindings are kept, the actions it does not hold take their default bindings.
     */
    @Test
    void testBindingsBeforeCheatMode()
    {
        final Options options = read("{\"format\": \"lionheart.options\", \"version\": 1, \"bindings\": [{"
                                     + "\"format\": \"lionengine.bindings\", \"version\": 1, \"actions\": {"
                                     + "\"left\": [\"KEY_A\"], \"right\": [\"KEY_D\"], \"up\": [\"KEY_W\"], "
                                     + "\"down\": [\"KEY_S\"], \"jump\": [\"KEY_SPACE\"], \"attack\": [], "
                                     + "\"pause\": [\"KEY_P\"], \"back\": [\"KEY_ESCAPE\"]}}]}");

        final Bindings bindings = options.getBindings(0);
        final Bindings defaults = Actions.createDefaultBindings();
        assertArrayEquals(new int[]
        {
            Key.A
        }, bindings.getCodes(Actions.LEFT), "kept from the file");
        assertEquals(0, bindings.getCodes(Actions.ATTACK).length, "unbound in the file, kept unbound");
        assertArrayEquals(defaults.getCodes(Actions.HELP), bindings.getCodes(Actions.HELP), "HELP: Page Down");
        assertArrayEquals(new int[]
        {
            Key.PAGE_DOWN
        }, bindings.getCodes(Actions.HELP));
        assertArrayEquals(defaults.getCodes(Actions.CONTROL), bindings.getCodes(Actions.CONTROL));
        assertArrayEquals(defaults.getCodes(Actions.STEP), bindings.getCodes(Actions.STEP));
        assertArrayEquals(new int[]
        {
            Key.ESCAPE, Key.BACK
        }, bindings.getCodes(Actions.BACK), "the back key of an Android device, unbound it closes the game");
        for (final Action action : Actions.LIST)
        {
            assertTrue(bindings.contains(action) || !defaults.contains(action), action.name());
        }
        final Options again = OptionsFile.decode(KEY, OptionsFile.write(options));
        assertArrayEquals(OptionsFile.write(options), OptionsFile.write(again), "written with every action");
    }

    /**
     * Read the bindings of the first player of a file.
     * 
     * @param version The version of the file.
     * @param actions The members of its bindings.
     * @return The bindings.
     */
    private static Bindings readBindings(int version, String actions)
    {
        return read("{\"format\": \"lionheart.options\", \"version\": " + version + ", \"bindings\": [{"
                    + "\"format\": \"lionengine.bindings\", \"version\": 1, \"actions\": {"
                    + actions
                    + "}}]}").getBindings(0);
    }

    /**
     * Get the keys of an action, the buttons left out.
     * 
     * @param bindings The bindings.
     * @param action The action.
     * @return The keys.
     */
    private static int[] keys(Bindings bindings, Action action)
    {
        return PlayerBindings.getKeys(bindings, action);
    }

    /**
     * Test that a file of before with the default keys, both control keys or the left one on the stroke and the control
     * of the cheat mode, takes the stroke on the right one and the control on the left one, the gamepad button kept.
     * 
     * @param version The version of the file.
     */
    @ParameterizedTest
    @ValueSource(ints =
    {
        1, 2
    })
    void testControlsApart(int version)
    {
        for (final String codes : new String[]
        {
            "\"KEY_CONTROL_LEFT\", \"KEY_CONTROL_RIGHT\"", "\"KEY_CONTROL_LEFT\""
        })
        {
            final Bindings bindings = readBindings(version,
                                                   "\"attack\": [" + codes + ", \"GAMEPAD_X\"], \"control\": ["
                                                            + codes + "]");
            assertArrayEquals(new int[]
            {
                Key.CONTROL_RIGHT
            }, keys(bindings, Actions.ATTACK), codes);
            assertArrayEquals(new int[]
            {
                GamepadButton.X
            }, PlayerBindings.getButtons(bindings, Actions.ATTACK), codes);
            assertArrayEquals(new int[]
            {
                Key.CONTROL_LEFT
            }, bindings.getCodes(Actions.CONTROL), codes);
        }
    }

    /**
     * Test that the keys the player chose stay, and that the right control key he gave to another action stays to this
     * action only.
     */
    @Test
    void testChosenKeys()
    {
        final String both = "\"KEY_CONTROL_LEFT\", \"KEY_CONTROL_RIGHT\"";
        final Bindings chosen = readBindings(2, "\"attack\": [\"KEY_E\"], \"control\": [" + both + "]");
        assertArrayEquals(new int[]
        {
            Key.E
        }, keys(chosen, Actions.ATTACK));
        assertArrayEquals(new int[]
        {
            Key.CONTROL_LEFT
        }, keys(chosen, Actions.CONTROL));

        final Bindings left = readBindings(2, "\"attack\": [\"KEY_CONTROL_LEFT\"], \"control\": [" + both + "]");
        assertArrayEquals(new int[]
        {
            Key.CONTROL_LEFT
        }, keys(left, Actions.ATTACK), "given to the stroke after the right one was there");

        final Bindings used = readBindings(2,
                                           "\"jump\": [\"KEY_CONTROL_RIGHT\"], "
                                              + "\"attack\": [\"KEY_CONTROL_LEFT\"], "
                                              + "\"control\": [\"KEY_CONTROL_LEFT\"]");
        assertArrayEquals(new int[]
        {
            Key.CONTROL_LEFT
        }, keys(used, Actions.ATTACK), "the right key jumps");
    }

    /**
     * Test that a file written after the change is read unchanged, the left control key given back to the stroke by the
     * player too.
     */
    @Test
    void testControlsKept()
    {
        final Bindings given = PlayerBindings.give(List.of(Actions.createDefaultBindings()),
                                                   0,
                                                   Actions.ATTACK,
                                                   Key.CONTROL_LEFT)
                                             .get(0);
        final Options options = Options.DEFAULT.change().bindings(List.of(given)).build();

        final Bindings read = OptionsFile.decode(KEY, OptionsFile.write(options)).getBindings(0);
        assertArrayEquals(new int[]
        {
            Key.CONTROL_LEFT
        }, keys(read, Actions.ATTACK));
        assertArrayEquals(new int[]
        {
            Key.CONTROL_LEFT
        }, keys(read, Actions.CONTROL));
    }

    /**
     * Test that a file of a player saved with every action is read: the names of the codes in the order of the file,
     * an action without key kept so, the back action too, and written again as it was.
     */
    @Test
    void testBindingsOfEveryAction()
    {
        final StringBuilder actions = new StringBuilder();
        for (final Action action : Actions.LIST)
        {
            final String codes = switch (action.name())
            {
                case "jump" -> "\"GAMEPAD_A\", \"KEY_W\"";
                case "back" -> "\"KEY_ESCAPE\"";
                case "step" -> "\"POINTER_LEFT\"";
                default -> "";
            };
            actions.append(actions.isEmpty() ? "" : ", ").append('"').append(action.name()).append("\": [").append(codes)
                   .append(']');
        }
        final Options options = read("{\"format\": \"lionheart.options\", \"version\": 1, \"bindings\": [{"
                                     + "\"format\": \"lionengine.bindings\", \"version\": 1, \"actions\": {"
                                     + actions
                                     + "}}]}");

        final Bindings bindings = options.getBindings(0);
        assertArrayEquals(new int[]
        {
            GamepadButton.A, Key.W
        }, bindings.getCodes(Actions.JUMP));
        assertArrayEquals(new int[]
        {
            Key.ESCAPE
        }, bindings.getCodes(Actions.BACK), "as the player saved it");
        assertEquals(0, bindings.getCodes(Actions.HELP).length, "without key, not the default one");
        final JsonObject written = new JsonReader().read(OptionsFile.write(options), KEY.path())
                                                   .asObject()
                                                   .get("bindings")
                                                   .asArray()
                                                   .get(0)
                                                   .asObject();
        assertEquals("lionengine.bindings", written.get("format").asString());
        assertTrue(JsonValues.same(new JsonReader().read("{" + actions + "}", KEY.path()), written.get("actions")));
    }

    /**
     * Test the refusals: another format, a newer version, a value out of range, an unknown member, a broken binding.
     */
    @Test
    void testRefusals()
    {
        assertThrows(DefinitionException.class, () -> read("{\"format\": \"lionheart.save\", \"version\": 1}"));
        assertThrows(DefinitionException.class, () -> read("{\"format\": \"lionheart.options\", \"version\": 5}"));
        assertThrows(DefinitionException.class,
                     () -> read("{\"format\": \"lionheart.options\", \"version\": 1, \"musicVolume\": 2.0}"));
        assertThrows(DefinitionException.class,
                     () -> read("{\"format\": \"lionheart.options\", \"version\": 1, \"view\": \"tall\"}"));
        assertThrows(DefinitionException.class,
                     () -> read("{\"format\": \"lionheart.options\", \"version\": 1, \"other\": 0}"));
        assertThrows(DefinitionException.class,
                     () -> read("{\"format\": \"lionheart.options\", \"version\": 1, \"bindings\": [{}]}"));
        assertThrows(DefinitionException.class, () -> read("not json"));
        assertEquals(3, OptionsFile.MIGRATIONS.size(), "One step per older version");
    }
}

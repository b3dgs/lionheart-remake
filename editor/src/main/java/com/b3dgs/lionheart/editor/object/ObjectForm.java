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
package com.b3dgs.lionheart.editor.object;

import java.util.List;

import javax.swing.JComponent;

import com.b3dgs.lionengine.editor.swing.EditorIcon;
import com.b3dgs.lionengine.editor.swing.Form;
import com.b3dgs.lionengine.editor.swing.FormNumber;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.device.DeviceRegistry;
import com.b3dgs.lionheart.core.Scale;

/**
 * The properties of the selected object: its place, what its type does with each parameter in the unit a person reads,
 * the object it brings along, and when it appears. The form is made again for another object or another number of
 * parameters only, so that the focus stays while a value changes.
 */
final class ObjectForm
{
    /** The side of the picture. */
    private static final int PICTURE = 48;
    /** The most pixels of a place. */
    private static final int FAR = 1 << 16;
    /** The unit of a place. */
    private static final String PIXELS = "px";
    /** The most steps of a delay. */
    private static final int LONGEST = 1 << 15;
    /** How long an object stays once out of sight. */
    private static final List<String> WINDOWS = List.of("Just out of the screen", "A little farther", "Much farther");

    /** The tool. */
    private final ObjectTool tool;
    /** The objects placed. */
    private final StagePlacement placement;
    /** The form. */
    private final Form form = new Form();
    /** The record shown, {@code null} for none. */
    private Placed shown;

    /**
     * Create the form.
     * 
     * @param tool The tool.
     * @param placement The objects placed.
     */
    ObjectForm(ObjectTool tool, StagePlacement placement)
    {
        super();
        this.tool = tool;
        this.placement = placement;
        create();
    }

    /**
     * Get the component of the form.
     * 
     * @return The component.
     */
    JComponent getComponent()
    {
        return form.getComponent();
    }

    /**
     * Show a record.
     * 
     * @param placed The record, {@code null} for none.
     */
    void show(Placed placed)
    {
        final Placed before = shown;
        shown = placed;
        if (placed == null || before == null || !isSameForm(before, placed))
        {
            create();
        }
        else
        {
            form.refresh();
        }
    }

    /**
     * Tell whether two records have the same rows.
     * 
     * @param before The record shown.
     * @param after The record to show.
     * @return {@code true} if the values alone differ.
     */
    private static boolean isSameForm(Placed before, Placed after)
    {
        return before.getRecord() == after.getRecord()
               && before.getEnemy() == after.getEnemy()
               && before.getParamCount() == after.getParamCount()
               && before.getAttached() == after.getAttached();
    }

    /**
     * Make the rows of the record shown.
     */
    private void create()
    {
        form.clear();
        if (shown == null)
        {
            form.addNote("Click an object of the level to change it. Drag it to move it, with the Ctrl key to copy it, "
                         + "Delete to remove it.");
        }
        else
        {
            final ObjectKind kind = placement.getKind(shown);
            final StageObject object = placement.getObject(shown);
            form.addTitle(object == null ? kind.text().group().getIcon() : new ObjectIcon(object, PICTURE),
                          placement.getName(shown),
                          kind.text().about());
            addPlace();
            addParameters(kind);
            addFlags(kind);
            addLink(kind);
            addLife();
            form.addButton(EditorIcon.REMOVE, "Remove the object", "Delete key over the level", tool::remove);
        }
    }

    /**
     * Add the place.
     */
    private void addPlace()
    {
        form.addSection("Place");
        final String tip = "In pixels, 16 for a tile";
        form.addNumber("Left",
                       FormNumber.whole(-FAR, FAR, PIXELS, tip),
                       () -> Scale.toPixels(shown.getX()),
                       value -> tool.moveTo(shown, value, Scale.toPixels(shown.getY())));
        form.addNumber("Bottom",
                       FormNumber.whole(-FAR, FAR, PIXELS, tip),
                       () -> Scale.toPixels(shown.getY()),
                       value -> tool.moveTo(shown, Scale.toPixels(shown.getX()), value));
    }

    /**
     * Add the parameters of the type.
     * 
     * @param kind The type.
     */
    private void addParameters(ObjectKind kind)
    {
        final int first = kind.parameters().first().size();
        final int group = kind.parameters().repeated().size();
        final int groups = kind.parameters().getGroups(shown.getParamCount());
        if (first > 0)
        {
            form.addSection("What it does");
            for (int i = 1; i <= first; i++)
            {
                addParameter(kind.parameters().get(i), i);
            }
        }
        for (int i = 0; i < groups; i++)
        {
            final int from = first + 1 + i * group;
            form.addSection((kind.shape() == ObjectShape.MOVES ? "Move " : "Point ") + (i + 1));
            for (int j = 0; j < group; j++)
            {
                addParameter(kind.parameters().get(from + j), from + j);
            }
            if (groups > 1)
            {
                form.addButton(EditorIcon.REMOVE, "Remove it", "The others stay", () -> removeGroup(from, group));
            }
        }
        if (group > 0)
        {
            form.addButton(EditorIcon.ADD,
                           kind.shape() == ObjectShape.MOVES ? "Add a move" : "Add a point",
                           "After the last one",
                           () -> addGroup(kind));
        }
    }

    /**
     * Add a parameter.
     * 
     * @param parameter The parameter.
     * @param number Its number, from 1.
     */
    private void addParameter(ObjectParameter parameter, int number)
    {
        if (parameter.unit() == ObjectUnit.RAW)
        {
            return;
        }
        if (parameter.unit() == ObjectUnit.CHOICE)
        {
            form.addChoice(parameter.name(),
                           parameter.tip(),
                           parameter.choices(),
                           () -> getChoice(parameter, number),
                           index -> set(number, parameter.min() + index));
        }
        else
        {
            final ObjectUnit unit = parameter.unit();
            final int value = shown.getParam(number);
            form.addNumber(parameter.name(),
                           new FormNumber(unit.toShown(Math.min(value, parameter.min())),
                                          unit.toShown(Math.max(value, parameter.max())),
                                          unit.getScale(),
                                          unit.getLabel(),
                                          parameter.tip()),
                           () -> unit.toShown(shown.getParam(number)),
                           edited -> set(number, unit.toValue(edited)));
        }
    }

    /**
     * Get the choice of a parameter.
     * 
     * @param parameter The parameter.
     * @param number Its number, from 1.
     * @return The index of the choice: a value below the first one is the first one, above the last one the last one.
     */
    private int getChoice(ObjectParameter parameter, int number)
    {
        final int index = shown.getParam(number) - parameter.min();
        return Math.clamp(index, 0, parameter.choices().size() - 1);
    }

    /**
     * Change a parameter.
     * 
     * @param number Its number, from 1.
     * @param value Its value.
     */
    private void set(int number, int value)
    {
        if (shown.getParam(number) != value || shown.getParamCount() < number)
        {
            tool.apply(placement.getEdits().setParameters(shown, PlacementEdits.with(shown, number, value)));
        }
    }

    /**
     * Remove a group of parameters.
     * 
     * @param from Its first parameter, from 1.
     * @param count Its number of parameters.
     */
    private void removeGroup(int from, int count)
    {
        final List<Integer> values = PlacementEdits.getParameters(shown);
        values.subList(from - 1, from - 1 + count).clear();
        tool.apply(placement.getEdits().setParameters(shown, values));
    }

    /**
     * Add a group of parameters.
     * 
     * @param kind The type.
     */
    private void addGroup(ObjectKind kind)
    {
        final List<Integer> values = PlacementEdits.getParameters(shown);
        kind.parameters().repeated().forEach(parameter -> values.add(Integer.valueOf(parameter.initial())));
        tool.apply(placement.getEdits().setParameters(shown, values));
    }

    /**
     * Add the flags of the type.
     * 
     * @param kind The type.
     */
    private void addFlags(ObjectKind kind)
    {
        for (final ObjectFlag flag : kind.flags())
        {
            addFlag(flag.name(), flag.tip(), flag.getMask());
        }
    }

    /**
     * Add a flag.
     * 
     * @param name Its name.
     * @param tip Its tool tip.
     * @param mask Its mask.
     */
    private void addFlag(String name, String tip, int mask)
    {
        form.addCheck(name, tip, () -> shown.hasFlag(mask), ticked ->
        {
            final int flags = ticked.booleanValue() ? shown.getFlags() | mask : shown.getFlags() & ~mask;
            tool.apply(placement.getEdits().setFlags(shown, flags));
        });
    }

    /**
     * Add the object it brings along.
     * 
     * @param kind The type.
     */
    private void addLink(ObjectKind kind)
    {
        final Placed attached = placement.find(shown.getAttached());
        final boolean makes = kind.type() == DeviceRegistry.GENERATOR;
        form.addSection(makes ? "Object made" : "Object brought along");
        if (attached == null)
        {
            form.addNote(makes ? "None yet: it makes nothing." : "None. Linked objects appear together.");
        }
        else
        {
            form.addButton(EditorIcon.SEARCH, placement.getName(attached), "Show it", () -> tool.go(attached));
            form.addButton(EditorIcon.CLOSE,
                           "Unlink",
                           "It stays in the level",
                           () -> tool.apply(placement.getEdits().setAttached(shown, Placed.NO_RECORD)));
        }
        form.addButton(EditorIcon.LINK, "Choose in the level", "Then click the object", tool::startLink);
    }

    /**
     * Add when the object appears and disappears.
     */
    private void addLife()
    {
        form.addSection("When it appears");
        form.addNumber("Delay",
                       new FormNumber(0.0, LONGEST, Scale.STEP_SECONDS, "s", "Its start waits, to be out of step with "
                                                                             + "its neighbours"),
                       () -> shown.getDelay() * Scale.STEP_SECONDS,
                       value -> tool.apply(placement.getEdits().setDelay(shown, (int) Scale.toSteps(value))));
        addFlag("Made by a generator only", "It is not in the level at the start", Placed.GENERATED_ONLY);
        addFlag("Only once", "It does not come back once the hero left it behind", Placed.INIT_ONLY_ONCE);
        addFlag("In front of the others", "", Placed.FORE_ENEMY);
        form.addChoice("Leaves", "How far from the screen it is forgotten", WINDOWS, this::getWindow, this::setWindow);
    }

    /**
     * Get how long the object stays.
     * 
     * @return The index of the choice.
     */
    private int getWindow()
    {
        final int window;
        if (shown.hasFlag(Placed.SMALL_WINDOW))
        {
            window = 1;
        }
        else
        {
            window = shown.hasFlag(Placed.LARGE_WINDOW) ? 2 : 0;
        }
        return window;
    }

    /**
     * Change how long the object stays.
     * 
     * @param window The index of the choice.
     */
    private void setWindow(int window)
    {
        final int[] masks =
        {
            0, Placed.SMALL_WINDOW, Placed.LARGE_WINDOW
        };
        final int others = shown.getFlags() & ~(Placed.SMALL_WINDOW | Placed.LARGE_WINDOW);
        tool.apply(placement.getEdits().setFlags(shown, others | masks[window]));
    }
}

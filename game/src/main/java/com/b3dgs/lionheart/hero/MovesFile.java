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
package com.b3dgs.lionheart.hero;

import java.util.List;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFiles;

/**
 * The moves file of the hero, {@code hero/moves.json}: the tables of speeds, accelerations and jumps of
 * docs/reference/specs/hero.md, "Constants and tables", and the steps of his pictures, "19. Picture". Values in the
 * units of the spec: pixels, pixels per step, pixels per step per step, steps; {@link Moves} converts them through
 * {@code core.Scale}.
 * 
 * <pre>
 * {"format": "lionheart.hero-moves", "version": 1,
 *  "grounds": [{"ground": -1, "min": -2.0, "rest": 0.0, "max": 2.0, "tolerance": 256.0},
 *              {"ground": 0, "min": -2.0, "rest": 0.0, "max": 2.0, "tolerance": 4.0,
 *               "hang": {"min": -1.0, "rest": 0.0, "max": 1.0}}, ...],
 *  "accelerations": {"ground": 0.15625, "air": 0.125, "slow": 0.0078277587890625, "turn": 2.0, "frictionAir": 0.0625,
 *                    "frictionSide": 0.125, "frictionReleased": 0.1875, "frictionSideDivisor": 8.0, "gravity": 0.4375,
 *                    "fastestFall": 8.0},
 *  "jump": {"speed": 4.0, "boost": 0.5390625, "boostFlying": 0.421875, "boostSteep": 0.2578125, "speedSteep": 2.5,
 *           "boostLoss": 0.0234375, "boostPicture": 0.457763671875},
 *  "pictures": {"landing": 10, "run": 6.0, "runStep": 3.0, "hang": 6.0, "swing": 5, "ledge": 4, "climbUp": 55,
 *               "climbDown": 51, "climb": 5, "wobbleFirst": 5, "wobble": 7, "wobbleRandom": 7, "slide": 0.625,
 *               "slideFast": 1.125}}
 * </pre>
 * 
 * @param grounds The speeds of each ground type, -1 (on an object) to 7, each once.
 * @param accelerations The accelerations, frictions and gravity.
 * @param jump The jump.
 * @param pictures The steps and distances of the pictures.
 */
public record MovesFile(List<Ground> grounds, Accelerations accelerations, Jump jump, Pictures pictures)
{
    /** Name of the format. */
    public static final String FORMAT = DataFiles.PREFIX + "hero-moves";
    /** Newest version of the format. */
    public static final int VERSION = 1;
    /** Key of the file of the game. */
    public static final ResourceKey FILE = new ResourceKey("hero/moves.json");
    /** Ground type on an object (hero.md, "Speeds by ground type"). */
    public static final int OBJECT = -1;
    /** Highest ground type: 60 degrees, down to the left (hero.md, "Speeds by ground type": 7). */
    public static final int LAST = 7;

    /** Name of the lowest speed. */
    private static final String MIN = "min";
    /** Name of the speed of rest. */
    private static final String REST = "rest";
    /** Name of the highest speed. */
    private static final String MAX = "max";
    /** Description of a speed in pixels per step. */
    private static final String PER_STEP = "Pixels per step.";
    /** Description of an acceleration. */
    private static final String PER_STEP_2 = "Pixels per step, per step.";
    /** Description of a number of steps. */
    private static final String STEPS = "Steps.";
    /** Description of a distance. */
    private static final String PIXELS = "Pixels.";

    /** Speeds while hanging. */
    private static final Schema LIMITS = new Schema();
    /** Lowest speed while hanging. */
    private static final Parameter<Double> HANG_MIN = LIMITS.real(MIN).description(PER_STEP).required();
    /** Speed of rest while hanging. */
    private static final Parameter<Double> HANG_REST = LIMITS.real(REST).description(PER_STEP).required();
    /** Highest speed while hanging. */
    private static final Parameter<Double> HANG_MAX = LIMITS.real(MAX).description(PER_STEP).required();

    /** Name of the ground type, and of the gain on the ground. */
    private static final String NAME_GROUND = "ground";
    /** Name of the speeds while hanging, and of the distance of a picture along a rope. */
    private static final String NAME_HANG = "hang";
    /** One ground type. */
    private static final Schema GROUND = new Schema();
    /** Ground type. */
    private static final Parameter<Integer> TYPE = GROUND.integer(NAME_GROUND)
                                                         .description("Ground type, -1 on an object, 0 to 7.")
                                                         .min(Integer.valueOf(OBJECT))
                                                         .max(Integer.valueOf(LAST))
                                                         .required();
    /** Lowest speed. */
    private static final Parameter<Double> SPEED_MIN = GROUND.real(MIN).description(PER_STEP).required();
    /** Speed of rest. */
    private static final Parameter<Double> SPEED_REST = GROUND.real(REST).description(PER_STEP).required();
    /** Highest speed. */
    private static final Parameter<Double> SPEED_MAX = GROUND.real(MAX).description(PER_STEP).required();
    /** Distance to the ground within which he stays on it. */
    private static final Parameter<Double> TOLERANCE = GROUND.real("tolerance")
                                                             .description(PIXELS)
                                                             .min(Double.valueOf(0.0))
                                                             .required();
    /** Speeds while hanging. */
    private static final Parameter<Configuration> HANG = GROUND.object(NAME_HANG, LIMITS)
                                                               .description("Speeds while hanging, not on an object.")
                                                               .optional();

    /** Accelerations. */
    private static final Schema ACCELERATIONS_SCHEMA = new Schema();
    /** Acceleration on the ground. */
    private static final Parameter<Double> ACCEL_GROUND = positive(ACCELERATIONS_SCHEMA, NAME_GROUND, PER_STEP_2);
    /** Acceleration in the air. */
    private static final Parameter<Double> ACCEL_AIR = positive(ACCELERATIONS_SCHEMA, "air", PER_STEP_2);
    /** Acceleration on his knees or at a ledge. */
    private static final Parameter<Double> ACCEL_SLOW = positive(ACCELERATIONS_SCHEMA, "slow", PER_STEP_2);
    /** Factor of the accelerations when he looks the other way. */
    private static final Parameter<Double> TURN = positive(ACCELERATIONS_SCHEMA, "turn", "Factor.");
    /** Friction in the air. */
    private static final Parameter<Double> FRICTION_AIR = positive(ACCELERATIONS_SCHEMA, "frictionAir", PER_STEP_2);
    /** Friction on the ground, the stick to a side. */
    private static final Parameter<Double> FRICTION_SIDE = positive(ACCELERATIONS_SCHEMA, "frictionSide", PER_STEP_2);
    /** Friction on the ground, the stick not to a side. */
    private static final Parameter<Double> FRICTION_RELEASED = positive(ACCELERATIONS_SCHEMA,
                                                                        "frictionReleased",
                                                                        PER_STEP_2);
    /** Divisor of the friction, the stick to a side and a ground type below 4. */
    private static final Parameter<Double> FRICTION_DIVISOR = positive(ACCELERATIONS_SCHEMA,
                                                                       "frictionSideDivisor",
                                                                       "Divisor.");
    /** Gravity. */
    private static final Parameter<Double> GRAVITY = positive(ACCELERATIONS_SCHEMA, "gravity", PER_STEP_2);
    /** Fastest fall. */
    private static final Parameter<Double> FASTEST_FALL = positive(ACCELERATIONS_SCHEMA, "fastestFall", PER_STEP);

    /** Jump. */
    private static final Schema JUMP_SCHEMA = new Schema();
    /** Upward speed at the start of a jump. */
    private static final Parameter<Double> JUMP_SPEED = positive(JUMP_SCHEMA, "speed", PER_STEP);
    /** Boost at the start of a jump. */
    private static final Parameter<Double> BOOST = positive(JUMP_SCHEMA, "boost", PER_STEP);
    /** Boost while flying. */
    private static final Parameter<Double> BOOST_FLYING = positive(JUMP_SCHEMA, "boostFlying", PER_STEP);
    /** Boost from a 60 degree slope. */
    private static final Parameter<Double> BOOST_STEEP = positive(JUMP_SCHEMA, "boostSteep", PER_STEP);
    /** Horizontal speed of a jump from a 60 degree slope. */
    private static final Parameter<Double> SPEED_STEEP = positive(JUMP_SCHEMA, "speedSteep", PER_STEP);
    /** Boost lost at each step. */
    private static final Parameter<Double> BOOST_LOSS = positive(JUMP_SCHEMA, "boostLoss", PER_STEP);
    /** Boost at or below which the picture of the rise is shown. */
    private static final Parameter<Double> BOOST_PICTURE = positive(JUMP_SCHEMA, "boostPicture", PER_STEP);

    /** Pictures. */
    private static final Schema PICTURES_SCHEMA = new Schema();
    /** Steps on his knees after a landing. */
    private static final Parameter<Integer> LANDING = steps(PICTURES_SCHEMA, "landing");
    /** Distance run for one picture. */
    private static final Parameter<Double> RUN = positive(PICTURES_SCHEMA, "run", PIXELS);
    /** Most distance counted in one step of the run. */
    private static final Parameter<Double> RUN_STEP = positive(PICTURES_SCHEMA, "runStep", PIXELS);
    /** Distance moved along a rope for one picture. */
    private static final Parameter<Double> HANG_DISTANCE = positive(PICTURES_SCHEMA, NAME_HANG, PIXELS);
    /** Counter of a position of the swing, kept for one step more. */
    private static final Parameter<Integer> SWING = steps(PICTURES_SCHEMA, "swing");
    /** Counter of the picture of the turn at a ledge. */
    private static final Parameter<Integer> LEDGE = steps(PICTURES_SCHEMA, "ledge");
    /** Last value of the counter of the climb up. */
    private static final Parameter<Integer> CLIMB_UP = steps(PICTURES_SCHEMA, "climbUp");
    /** First value of the counter of the climb down. */
    private static final Parameter<Integer> CLIMB_DOWN = steps(PICTURES_SCHEMA, "climbDown");
    /** Steps of a picture of the climb. */
    private static final Parameter<Integer> CLIMB = steps(PICTURES_SCHEMA, "climb");
    /** Counter of the first picture of the wobble. */
    private static final Parameter<Integer> WOBBLE_FIRST = steps(PICTURES_SCHEMA, "wobbleFirst");
    /** Least counter of a picture of the wobble. */
    private static final Parameter<Integer> WOBBLE = steps(PICTURES_SCHEMA, "wobble");
    /** Random part of the counter of the wobble, a mask. */
    private static final Parameter<Integer> WOBBLE_RANDOM = steps(PICTURES_SCHEMA, "wobbleRandom");
    /** Speed of the first picture of the slide. */
    private static final Parameter<Double> SLIDE = positive(PICTURES_SCHEMA, "slide", PER_STEP);
    /** Speed of the second picture of the slide. */
    private static final Parameter<Double> SLIDE_FAST = positive(PICTURES_SCHEMA, "slideFast", PER_STEP);

    /** Members of the root. */
    private static final Schema SCHEMA = new Schema();
    /** Ground types. */
    private static final Parameter<List<Configuration>> GROUNDS_MEMBER = SCHEMA.object("grounds", GROUND)
                                                                        .description("Speeds of each ground type.")
                                                                        .list()
                                                                        .minCount(LAST + 2)
                                                                        .maxCount(LAST + 2)
                                                                        .required();
    /** Accelerations. */
    private static final Parameter<Configuration> ACCELERATIONS_MEMBER = SCHEMA.object("accelerations",
                                                                                     ACCELERATIONS_SCHEMA)
                                                                               .description("Accelerations.")
                                                                               .required();
    /** Jump. */
    private static final Parameter<Configuration> JUMP_MEMBER = SCHEMA.object("jump", JUMP_SCHEMA)
                                                                      .description("Jump.")
                                                                      .required();
    /** Pictures. */
    private static final Parameter<Configuration> PICTURES_MEMBER = SCHEMA.object("pictures", PICTURES_SCHEMA)
                                                                          .description("Steps of the pictures.")
                                                                          .required();

    static
    {
        LIMITS.close();
        GROUND.close();
        ACCELERATIONS_SCHEMA.close();
        JUMP_SCHEMA.close();
        PICTURES_SCHEMA.close();
        SCHEMA.close();
    }

    /**
     * Create a moves file.
     * 
     * @param grounds The speeds of each ground type.
     * @param accelerations The accelerations.
     * @param jump The jump.
     * @param pictures The pictures.
     */
    public MovesFile
    {
        grounds = List.copyOf(grounds);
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
     * Load a moves file, or its override.
     * 
     * @param resources The resources of the game.
     * @param key The key of the file.
     * @return The moves.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is refused, with its name and the field.
     */
    public static MovesFile load(Resources resources, ResourceKey key)
    {
        return read(DataFiles.read(resources, key));
    }

    /**
     * Read the root of a moves file.
     * 
     * @param root The root of the document.
     * @return The moves.
     * @throws com.b3dgs.lionengine.DefinitionException If the document is refused, with its source and the field.
     */
    public static MovesFile read(JsonValue root)
    {
        final Configuration configuration = DataFiles.open(root, FORMAT, VERSION);
        final List<Ground> grounds = readGrounds(configuration);
        final MovesFile moves = new MovesFile(grounds,
                                              readAccelerations(ACCELERATIONS_MEMBER.read(configuration)),
                                              readJump(JUMP_MEMBER.read(configuration)),
                                              readPictures(PICTURES_MEMBER.read(configuration)));
        configuration.checkAllRead();
        return moves;
    }

    /**
     * Declare a positive real number.
     * 
     * @param schema The schema of the member.
     * @param name The name of the member.
     * @param description The description of its unit.
     * @return The required parameter.
     */
    private static Parameter<Double> positive(Schema schema, String name, String description)
    {
        return schema.real(name).description(description).min(Double.valueOf(0.0)).required();
    }

    /**
     * Declare a count of steps.
     * 
     * @param schema The schema of the member.
     * @param name The name of the member.
     * @return The required parameter.
     */
    private static Parameter<Integer> steps(Schema schema, String name)
    {
        return schema.integer(name).description(STEPS).min(Integer.valueOf(0)).required();
    }

    /**
     * Read the ground types, each once, by type.
     * 
     * @param configuration The root.
     * @return The ground types, from -1 to 7.
     * @throws com.b3dgs.lionengine.DefinitionException If a type is missing or named twice.
     */
    private static List<Ground> readGrounds(Configuration configuration)
    {
        final Ground[] grounds = new Ground[LAST + 2];
        for (final Configuration entry : GROUNDS_MEMBER.read(configuration))
        {
            final int type = TYPE.readInt(entry);
            if (grounds[type + 1] != null)
            {
                throw entry.createError(TYPE.getName(), "Ground type named twice: " + type);
            }
            final Limits hang = readHang(entry, type);
            grounds[type + 1] = new Ground(type,
                                           SPEED_MIN.readDouble(entry),
                                           SPEED_REST.readDouble(entry),
                                           SPEED_MAX.readDouble(entry),
                                           TOLERANCE.readDouble(entry),
                                           hang);
            entry.checkAllRead();
        }
        return List.of(grounds);
    }

    /**
     * Read the speeds while hanging of a ground type: required for the types of the map, refused on an object.
     * 
     * @param entry The ground type.
     * @param type The number of the type.
     * @return The speeds, {@code null} on an object.
     * @throws com.b3dgs.lionengine.DefinitionException If they are missing or not expected.
     */
    private static Limits readHang(Configuration entry, int type)
    {
        final boolean present = HANG.isPresent(entry);
        if (present == (type == OBJECT))
        {
            throw entry.createError(HANG.getName(), "Speeds while hanging for the types 0 to 7 only: " + type);
        }
        if (!present)
        {
            return null;
        }
        final Configuration hang = HANG.read(entry);
        final Limits limits = new Limits(HANG_MIN.readDouble(hang),
                                         HANG_REST.readDouble(hang),
                                         HANG_MAX.readDouble(hang));
        hang.checkAllRead();
        return limits;
    }

    /**
     * Read the accelerations.
     * 
     * @param configuration The member.
     * @return The accelerations.
     */
    private static Accelerations readAccelerations(Configuration configuration)
    {
        final Accelerations accelerations = new Accelerations(ACCEL_GROUND.readDouble(configuration),
                                                              ACCEL_AIR.readDouble(configuration),
                                                              ACCEL_SLOW.readDouble(configuration),
                                                              TURN.readDouble(configuration),
                                                              FRICTION_AIR.readDouble(configuration),
                                                              FRICTION_SIDE.readDouble(configuration),
                                                              FRICTION_RELEASED.readDouble(configuration),
                                                              FRICTION_DIVISOR.readDouble(configuration),
                                                              GRAVITY.readDouble(configuration),
                                                              FASTEST_FALL.readDouble(configuration));
        configuration.checkAllRead();
        return accelerations;
    }

    /**
     * Read the jump.
     * 
     * @param configuration The member.
     * @return The jump.
     */
    private static Jump readJump(Configuration configuration)
    {
        final Jump jump = new Jump(JUMP_SPEED.readDouble(configuration),
                                   BOOST.readDouble(configuration),
                                   BOOST_FLYING.readDouble(configuration),
                                   BOOST_STEEP.readDouble(configuration),
                                   SPEED_STEEP.readDouble(configuration),
                                   BOOST_LOSS.readDouble(configuration),
                                   BOOST_PICTURE.readDouble(configuration));
        configuration.checkAllRead();
        return jump;
    }

    /**
     * Read the pictures.
     * 
     * @param configuration The member.
     * @return The pictures.
     */
    private static Pictures readPictures(Configuration configuration)
    {
        final Pictures pictures = new Pictures(LANDING.readInt(configuration),
                                               RUN.readDouble(configuration),
                                               RUN_STEP.readDouble(configuration),
                                               HANG_DISTANCE.readDouble(configuration),
                                               SWING.readInt(configuration),
                                               LEDGE.readInt(configuration),
                                               CLIMB_UP.readInt(configuration),
                                               CLIMB_DOWN.readInt(configuration),
                                               CLIMB.readInt(configuration),
                                               WOBBLE_FIRST.readInt(configuration),
                                               WOBBLE.readInt(configuration),
                                               WOBBLE_RANDOM.readInt(configuration),
                                               SLIDE.readDouble(configuration),
                                               SLIDE_FAST.readDouble(configuration));
        configuration.checkAllRead();
        return pictures;
    }

    /**
     * The speeds of one ground type (hero.md, "Speeds by ground type"), pixels per step.
     * 
     * @param ground The ground type, -1 on an object, 0 to 7.
     * @param min The lowest speed.
     * @param rest The speed he tends to without the stick.
     * @param max The highest speed.
     * @param tolerance The distance up or down, in pixels, within which he stays on the ground.
     * @param hang The speeds while hanging, {@code null} on an object.
     */
    public record Ground(int ground, double min, double rest, double max, double tolerance, Limits hang)
    {
        // Data only.
    }

    /**
     * Three speeds, pixels per step.
     * 
     * @param min The lowest speed.
     * @param rest The speed he tends to without the stick.
     * @param max The highest speed.
     */
    public record Limits(double min, double rest, double max)
    {
        // Data only.
    }

    /**
     * The accelerations (hero.md, "Accelerations, in 1/65536 of a pixel per step"), pixels per step per step.
     * 
     * @param ground The acceleration on the ground (10240).
     * @param air The acceleration in the air (8192).
     * @param slow The acceleration on his knees or at a ledge (513).
     * @param turn The factor when he looks the other way (2).
     * @param frictionAir The friction in the air (4096).
     * @param frictionSide The friction on the ground, the stick to a side (8192).
     * @param frictionReleased The friction on the ground, the stick not to a side (12288).
     * @param frictionSideDivisor The divisor of the friction with the stick to a side and a ground type below 4 (8).
     * @param gravity The gravity (28672).
     * @param fastestFall The fastest fall, pixels per step (8).
     */
    public record Accelerations(double ground,
                                double air,
                                double slow,
                                double turn,
                                double frictionAir,
                                double frictionSide,
                                double frictionReleased,
                                double frictionSideDivisor,
                                double gravity,
                                double fastestFall)
    {
        // Data only.
    }

    /**
     * The jump (hero.md, "Jump"), pixels per step.
     * 
     * @param speed The upward speed at the start (4.0).
     * @param boost The boost at the start (35328 / 65536).
     * @param boostFlying The boost while the hero flies (27648 / 65536).
     * @param boostSteep The boost from a 60 degree slope (16896 / 65536).
     * @param speedSteep The horizontal speed of a jump from a 60 degree slope (2.5).
     * @param boostLoss The boost lost at each step (1536 / 65536).
     * @param boostPicture The boost at or below which the picture 13 is shown (30000 / 65536).
     */
    public record Jump(double speed,
                       double boost,
                       double boostFlying,
                       double boostSteep,
                       double speedSteep,
                       double boostLoss,
                       double boostPicture)
    {
        // Data only.
    }

    /**
     * The steps and distances of the pictures (hero.md, "19. Picture"): the moves choose the picture of each step.
     * 
     * @param landing The steps on his knees after a landing (10).
     * @param run The distance run for one picture, pixels (6.0).
     * @param runStep The most distance counted in one step of the run, pixels (3.0).
     * @param hang The distance moved along a rope for one picture, pixels (6.0).
     * @param swing The counter of a position of the swing (5: 6 steps).
     * @param ledge The counter of the picture of the turn at a ledge (4).
     * @param climbUp The last value of the counter of the climb up (55: 56 steps).
     * @param climbDown The first value of the counter of the climb down (51: 51 steps).
     * @param climb The steps of a picture of the climb (5).
     * @param wobbleFirst The counter of the first picture of the wobble (5: 6 steps).
     * @param wobble The least counter of a picture of the wobble (7: 8 steps).
     * @param wobbleRandom The mask of the random part of the counter of the wobble (7: up to 15 steps).
     * @param slide The speed up to which the slide shows its first picture, pixels per step (40960 / 65536).
     * @param slideFast The speed up to which the slide shows its second picture, pixels per step (1.125).
     */
    public record Pictures(int landing,
                           double run,
                           double runStep,
                           double hang,
                           int swing,
                           int ledge,
                           int climbUp,
                           int climbDown,
                           int climb,
                           int wobbleFirst,
                           int wobble,
                           int wobbleRandom,
                           double slide,
                           double slideFast)
    {
        // Data only.
    }
}

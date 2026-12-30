package com.b3dgs.lionheart.random;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.b3dgs.lionengine.JsonWriter;

/** Writes the route of the level of a seed as a playtest: args seed, file. */
public final class SeedRoute
{
    public static void main(String[] args) throws Exception
    {
        final RandomStage stage = new RandomStage(BlockRoutes.RESOURCES, BlockRoutes.STAGE);
        final List<String> names = stage.choose(Integer.parseInt(args[0]));
        final JsonWriter json = new JsonWriter();
        json.beginObject();
        BlockRoutes.join(names).write(json);
        json.endObject();
        Files.write(Path.of(args[1]), json.toBytes());
        System.out.println(names);
    }

    private SeedRoute()
    {
    }
}

package com.b3dgs.lionheart.scene;

import com.b3dgs.lionheart.menu.LauncherModel;

/** Changes of the launcher model by name, for the recorded menu. */
final class MenuScript
{
    static void apply(LauncherModel model, String change)
    {
        final int direction = change.endsWith("-1") ? -1 : 1;
        final String name = change.replace("+1", "").replace("-1", "");
        switch (name)
        {
            case "mode" -> model.changeMode(direction);
            case "story" -> model.changeStory(direction);
            case "difficulty" -> model.changeDifficulty(direction);
            case "stage" -> model.changeStage(direction);
            case "lang" -> model.changeLanguage(direction);
            case "split" -> model.toggleSplitScreen();
            default -> throw new IllegalArgumentException(change);
        }
    }

    private MenuScript()
    {
    }
}

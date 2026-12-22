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
package com.b3dgs.lionheart.scene;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.WorkerPool;
import com.b3dgs.lionengine.WorkerTask;
import com.b3dgs.lionengine.platform.Platform;

/**
 * What a passage to the next stage needs of the platform (docs/remake/passage.md): the workers that read and decode the
 * files, and the log told when the hero waits for them.
 * 
 * @param pool The workers.
 * @param log The log.
 */
public record PassageWorkers(WorkerPool pool, Log log)
{
    /**
     * Get the workers of a platform.
     * 
     * @param platform The platform.
     * @param log The log.
     * @return The workers and the log.
     */
    static PassageWorkers of(Platform platform, Log log)
    {
        return new PassageWorkers(platform.getWorkerPool(), log);
    }

    /**
     * Create the workers of a launcher that gives none (the editor, the tests): the files are read in the step that
     * asks for them.
     * 
     * @return The workers.
     */
    static PassageWorkers direct()
    {
        return new PassageWorkers(new WorkerPool()
        {
            @Override
            public void submit(WorkerTask task)
            {
                task.execute();
            }

            @Override
            public int getWorkerCount()
            {
                return 1;
            }
        }, new Log());
    }
}

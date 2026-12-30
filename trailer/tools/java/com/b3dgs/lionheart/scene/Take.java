package com.b3dgs.lionheart.scene;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;

import com.b3dgs.lionengine.testsupport.take.TakeFormat;
import com.b3dgs.lionengine.testsupport.take.TakeRecorder;

/**
 * A take of the trailer written by the recorder of the engine: {@code <take>.mkv} (lossless), {@code <take>.wav} and
 * {@code <take>.tsv} (step, name, detail). The takes are played without the mixer of the game: the sound is silence.
 */
final class Take implements AutoCloseable
{
    /** Sound frames a second. */
    private static final int SOUND_RATE = 48_000;

    /** The recorder of the engine. */
    private final TakeRecorder recorder;
    /** The format. */
    private final TakeFormat format;
    /** The silence of one frame. */
    private final byte[] silence;
    /** A frame of the size of the format. */
    private int[] exact;

    /**
     * Create the take.
     * 
     * @param take The path of the take, without extension (a .mkv or .mp4 at its end is removed).
     * @param size The size of its frames, {@code WxH}.
     * @param rate Frames a second.
     * @throws IOException If the take cannot be written.
     */
    Take(String take, String size, int rate) throws IOException
    {
        final String[] parts = size.split("x");
        format = new TakeFormat(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), rate, SOUND_RATE);
        recorder = new TakeRecorder(format, Path.of(take.replaceAll("\\.(mkv|mp4)$", "")));
        silence = new byte[format.getSoundFrames() * TakeFormat.SOUND_FRAME_BYTES];
        exact = new int[format.getPixels()];
    }

    /**
     * Add a frame.
     * 
     * @param pixels Its pixels, at least those of the format.
     * @throws IOException If the take cannot be written.
     */
    void frame(int[] pixels) throws IOException
    {
        if (pixels.length == format.getPixels())
        {
            recorder.addFrame(pixels);
        }
        else
        {
            System.arraycopy(pixels, 0, exact, 0, exact.length);
            recorder.addFrame(exact);
        }
        recorder.addSound(silence, silence.length);
    }

    /**
     * Mark a step.
     * 
     * @param step The step.
     * @param name The name of the mark.
     * @param detail Its detail.
     * @throws IOException If the take cannot be written.
     */
    void mark(long step, String name, String detail) throws IOException
    {
        recorder.mark(step, name, detail);
    }

    @Override
    public void close() throws IOException
    {
        recorder.close();
    }
}

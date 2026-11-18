package top.zelius.utils.helpers;

import java.util.concurrent.atomic.AtomicLongArray;

/** Tracks clicks per second for each mouse button. */
public final class CPSHelper {

    private static final int MAX_CPS = 500;
    private static final long WINDOW_MS = 1000L;
    private static final AtomicLongArray[] TIMESTAMPS = new AtomicLongArray[MouseButton.values().length];

    static {
        for (int i = 0; i < TIMESTAMPS.length; i++) {
            TIMESTAMPS[i] = new AtomicLongArray(MAX_CPS);
        }
    }

    private CPSHelper() {
    }

    public static void registerClick(MouseButton button) {
        long now = System.currentTimeMillis();
        TIMESTAMPS[button.ordinal()].set((int) (now % MAX_CPS), now);
    }

    public static int getCPS(MouseButton button) {
        AtomicLongArray timestamps = TIMESTAMPS[button.ordinal()];
        long threshold = System.currentTimeMillis() - WINDOW_MS;
        int count = 0;

        for (int i = 0; i < MAX_CPS; i++) {
            if (timestamps.get(i) > threshold) {
                count++;
            }
        }

        return count;
    }

    public enum MouseButton {
        LEFT, MIDDLE, RIGHT
    }
}

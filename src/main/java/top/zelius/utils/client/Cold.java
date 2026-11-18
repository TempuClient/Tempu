package top.zelius.utils.client;

import lombok.Getter;
import lombok.Setter;

/**
 * Simple millisecond timer. The stored value {@code ms} is the reference timestamp
 * (the moment of the last {@link #reset()}).
 */
@Getter
@Setter
public class Cold {

    private long ms;

    public Cold() {
        this.ms = System.currentTimeMillis();
    }

    public Cold(long ms) {
        this.ms = ms;
    }

    public void reset() {
        this.ms = System.currentTimeMillis();
    }

    public void start() {
        reset();
    }

    /** Milliseconds elapsed since the last reset (never negative). */
    public long getTime() {
        return Math.max(0L, System.currentTimeMillis() - ms);
    }

    /** True once the reference timestamp has been reached. */
    public boolean hasFinished() {
        return System.currentTimeMillis() >= ms;
    }

    /** True when at least {@code delay} ms have passed since the reference timestamp. */
    public boolean finished(long delay) {
        return System.currentTimeMillis() - delay >= ms;
    }

    public boolean reached(long time) {
        return getTime() >= time;
    }

    public boolean hasElapsed(long time) {
        return getTime() >= time;
    }

    /** Like {@link #hasElapsed(long)}, optionally restarting the timer when it has elapsed. */
    public boolean hasTimeElapsed(long time, boolean reset) {
        if (!hasElapsed(time)) {
            return false;
        }
        if (reset) {
            reset();
        }
        return true;
    }
}

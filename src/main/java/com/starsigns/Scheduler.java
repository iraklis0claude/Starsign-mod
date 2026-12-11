package com.starsigns;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/** Tiny server-tick scheduler used for multi-tick ability visuals. */
public final class Scheduler {
    private record Task(long runAt, Runnable action) {}

    private static final List<Task> TASKS = new ArrayList<>();
    private static long now = 0;

    private Scheduler() {}

    public static void later(int delayTicks, Runnable action) {
        TASKS.add(new Task(now + Math.max(0, delayTicks), action));
    }

    /** Runs step(0..times-1), one every {@code period} ticks. */
    public static void repeat(int period, int times, IntConsumer step) {
        for (int i = 0; i < times; i++) {
            final int index = i;
            later(i * period, () -> step.accept(index));
        }
    }

    public static void tick() {
        now++;
        if (TASKS.isEmpty()) {
            return;
        }
        List<Runnable> due = new ArrayList<>();
        TASKS.removeIf(t -> {
            if (t.runAt() <= now) {
                due.add(t.action());
                return true;
            }
            return false;
        });
        for (Runnable r : due) {
            try {
                r.run();
            } catch (Exception e) {
                StarSignsMod.LOGGER.warn("Scheduled star sign task failed", e);
            }
        }
    }

    public static void clear() {
        TASKS.clear();
    }
}

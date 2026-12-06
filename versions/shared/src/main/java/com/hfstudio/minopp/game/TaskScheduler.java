package com.hfstudio.minopp.game;

import java.util.ArrayList;
import java.util.List;

public interface TaskScheduler {
    void schedule(int ticks, Runnable task);

    public class Holder {
        public static final ServerTickScheduler INSTANCE = new ServerTickScheduler();
    }

    public class ServerTickScheduler implements TaskScheduler {
        private final List<ScheduledTask> tasks = new ArrayList<>();

        private static class ScheduledTask {
            private int ticksRemaining;
            private final Runnable task;

            private ScheduledTask(int ticks, Runnable task) {
                ticksRemaining = ticks;
                this.task = task;
            }
        }

        @Override
        public void schedule(int ticks, Runnable task) {
            synchronized (tasks) {
                tasks.add(new ScheduledTask(ticks, task));
            }
        }

        public void tick() {
            List<Runnable> toRun = null;
            synchronized (tasks) {
                if (tasks.isEmpty()) return;
                int remaining = 0;
                for (ScheduledTask task : tasks) {
                    if (--task.ticksRemaining <= 0) {
                        if (toRun == null) toRun = new ArrayList<>();
                        toRun.add(task.task);
                    } else tasks.set(remaining++, task);
                }
                if (remaining < tasks.size()) tasks.subList(remaining, tasks.size()).clear();
            }
            if (toRun != null) for (Runnable task : toRun) task.run();
        }

        public void clear() {
            synchronized (tasks) {
                tasks.clear();
            }
        }
    }
}

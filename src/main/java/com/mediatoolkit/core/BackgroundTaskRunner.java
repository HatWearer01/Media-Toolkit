package com.mediatoolkit.core;

import javafx.concurrent.Task;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.concurrent.*;
import java.util.function.Consumer;

/**
 * Centralized executor for long-running or blocking work that should not run on the JavaFX UI thread.
 * Provides uniform logging, thread naming, and lifecycle management so background work
 * feels consistent across the entire application.
 */
public final class BackgroundTaskRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(BackgroundTaskRunner.class);

    private static final ExecutorService EXECUTOR = new ThreadPoolExecutor(
        Math.max(4, Runtime.getRuntime().availableProcessors()),
        Math.max(6, Runtime.getRuntime().availableProcessors() * 2),
        60L,
        TimeUnit.SECONDS,
        new LinkedBlockingQueue<>(),
        new NamedThreadFactory("mtk-worker")
    );

    static {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            LOGGER.info("Shutting down background executor...");
            EXECUTOR.shutdown();
            try {
                if (!EXECUTOR.awaitTermination(10, TimeUnit.SECONDS)) {
                    LOGGER.warn("Forcing shutdown of background executor");
                    EXECUTOR.shutdownNow();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                EXECUTOR.shutdownNow();
            }
        }, "mtk-background-shutdown"));
    }

    private BackgroundTaskRunner() {
    }

    /**
     * Submits background work, wiring the JavaFX lifecycle callbacks for callers.
     *
     * @param taskName   Human-readable name for logging/metrics
     * @param work       The blocking work to execute off the UI thread
     * @param onSuccess  Callback executed on JavaFX thread with the result
     * @param onFailure  Callback executed on JavaFX thread if the task fails
     * @param <T>        Type returned by the work
     * @return The JavaFX Task representing the execution (already scheduled)
     */
    public static <T> Task<T> submit(String taskName,
                                     Callable<T> work,
                                     Consumer<T> onSuccess,
                                     Consumer<Throwable> onFailure) {
        Objects.requireNonNull(work, "work");

        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                LOGGER.info("Starting task: {}", taskName);
                long start = System.currentTimeMillis();
                try {
                    return work.call();
                } finally {
                    long duration = System.currentTimeMillis() - start;
                    LOGGER.info("Completed task: {} in {} ms", taskName, duration);
                }
            }
        };

        task.setOnFailed(event -> {
            Throwable error = task.getException();
            LOGGER.error("Task failed: {}", taskName, error);
            if (onFailure != null) {
                onFailure.accept(error);
            }
        });

        task.setOnSucceeded(event -> {
            if (onSuccess != null) {
                onSuccess.accept(task.getValue());
            }
        });

        try {
            EXECUTOR.submit(task);
        } catch (RejectedExecutionException ex) {
            LOGGER.error("Executor saturated while scheduling task: {}", taskName, ex);
            if (onFailure != null) {
                onFailure.accept(ex);
            }
        }

        return task;
    }

    private static final class NamedThreadFactory implements ThreadFactory {
        private final String prefix;
        private final ThreadFactory delegate = Executors.defaultThreadFactory();
        private int counter = 0;

        private NamedThreadFactory(String prefix) {
            this.prefix = prefix;
        }

        @Override
        public synchronized Thread newThread(Runnable runnable) {
            Thread thread = delegate.newThread(runnable);
            thread.setName(prefix + "-" + counter++);
            thread.setDaemon(true);
            return thread;
        }
    }
}


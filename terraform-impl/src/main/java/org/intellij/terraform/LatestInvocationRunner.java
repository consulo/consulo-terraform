// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform;

import consulo.application.progress.EmptyProgressIndicator;
import consulo.application.progress.ProgressIndicator;
import consulo.application.progress.ProgressManager;
import consulo.application.progress.StandardProgressIndicator;
import consulo.application.progress.WrappedProgressIndicator;
import consulo.localize.LocalizeValue;
import consulo.ui.ModalityState;
import consulo.component.ProcessCanceledException;
import org.jspecify.annotations.Nullable;

import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

/**
 * A utility class that executes a function {@code body} and cancels any previous invocation if it was still running.
 * This way, only the "latest" invocation will complete its execution.
 * <p>
 * The {@code body} runs in the thread calling {@link #cancelPreviousAndRun()} under its own progress indicator; a newer call
 * cancels that indicator, so {@code body} should check for cancellation ({@link ProgressManager#checkCanceled()}). The
 * indicator is also canceled with the indicator of the calling thread (the body is a child of the caller).
 * <p>
 * Example in usage:
 *
 * <pre>{@code
 * LatestInvocationRunner<Void> executor = new LatestInvocationRunner<>(() -> {
 *     sleep(1000); // debounce
 *     heavyLongRunningTask(); // will be called only after 1000ms pause after the last `EVENT_THAT_HAPPENS_MANY_TIMES_IN_A_ROW` happens
 *     return null;
 * });
 *
 * subscribe(EVENT_THAT_HAPPENS_MANY_TIMES_IN_A_ROW, () -> {
 *     executeOnPooledThread(() -> executor.cancelPreviousAndRun()); // Cancels if there's a still running task and runs a new invocation
 * });
 * }</pre>
 */
public class LatestInvocationRunner<T> {

  private final Supplier<T> body;

  private final AtomicReference<@Nullable Invocation<T>> currentComputation = new AtomicReference<>();

  public LatestInvocationRunner(Supplier<T> body) {
    this.body = body;
  }

  /**
   * Cancels any previous execution of {@code body} (if it was still running) and runs the {@code body} again.
   * <p>
   * Note: Only the execution of {@code body} is canceled, the call of {@link #cancelPreviousAndRun()} continues to wait
   * until the latest call of {@code body} is completed, and returns its value.
   * Thus, this method ensures that {@code body} execution completes before returning.
   *
   * @return The result of the latest invocation of {@code body}.
   */
  public T cancelPreviousAndRun() {
    while (true) {
      ProgressManager.checkCanceled();
      Invocation<T> newInvocation = new Invocation<>();
      Invocation<T> prev = currentComputation.get();
      if (prev != null) {
        prev.cancel();
      }
      if (currentComputation.compareAndSet(prev, newInvocation)) {
        try {
          return newInvocation.run(body);
        }
        catch (ProcessCanceledException | CancellationException e) {
          ProgressManager.checkCanceled();
        }
        finally {
          currentComputation.compareAndSet(newInvocation, null);
        }
      }
      newInvocation.cancel();
      while (true) {
        ProgressManager.checkCanceled();
        Invocation<T> storedInvocation = currentComputation.get();
        if (storedInvocation == null) break;
        try {
          return storedInvocation.await();
        }
        catch (CancellationException e) {
          ProgressManager.checkCanceled();
        }
      }
    }
  }

  private static final class Invocation<T> {
    private final CompletableFuture<T> future = new CompletableFuture<>();
    private volatile boolean canceled;
    private volatile @Nullable ProgressIndicator indicator;

    void cancel() {
      canceled = true;
      ProgressIndicator running = indicator;
      if (running != null) {
        running.cancel();
      }
      future.cancel(false);
    }

    T run(Supplier<T> body) {
      try {
        ProgressIndicator caller = ProgressManager.getInstance().getProgressIndicator();
        ProgressIndicator childIndicator = new ChildIndicator(caller != null ? caller : new EmptyProgressIndicator());
        indicator = childIndicator;
        if (canceled) {
          childIndicator.cancel();
        }
        T result = ProgressManager.getInstance().runProcess(body, childIndicator);
        future.complete(result);
        return result;
      }
      catch (Throwable e) {
        future.completeExceptionally(e);
        throw e;
      }
    }

    T await() {
      while (true) {
        ProgressManager.checkCanceled();
        try {
          return future.get(10, TimeUnit.MILLISECONDS);
        }
        catch (TimeoutException ignored) {
        }
        catch (InterruptedException e) {
          Thread.currentThread().interrupt();
          throw new ProcessCanceledException(e);
        }
        catch (ExecutionException e) {
          Throwable cause = e.getCause();
          if (cause instanceof ProcessCanceledException) {
            throw new CancellationException();
          }
          if (cause instanceof RuntimeException runtimeException) throw runtimeException;
          if (cause instanceof Error error) throw error;
          throw new IllegalStateException(cause);
        }
      }
    }
  }

  /**
   * The indicator of an invocation: canceled by a newer call or with the indicator of the caller (it wraps that one, so
   * the progress manager marks the thread canceled when either is canceled).
   */
  private static final class ChildIndicator implements StandardProgressIndicator, WrappedProgressIndicator {
    private final ProgressIndicator parent;
    private volatile boolean running;
    private volatile boolean canceled;

    ChildIndicator(ProgressIndicator parent) {
      this.parent = parent;
    }

    @Override
    public ProgressIndicator getOriginalProgressIndicator() {
      return parent;
    }

    @Override
    public void start() {
      running = true;
    }

    @Override
    public void stop() {
      running = false;
    }

    @Override
    public boolean isRunning() {
      return running;
    }

    @Override
    public void cancel() {
      canceled = true;
      ProgressManager.canceled(this);
    }

    @Override
    public boolean isCanceled() {
      return canceled || parent.isCanceled();
    }

    @Override
    public void checkCanceled() {
      if (isCanceled()) {
        throw new ProcessCanceledException();
      }
    }

    @Override
    public void setText(LocalizeValue text) {
    }

    @Override
    public LocalizeValue getText() {
      return LocalizeValue.empty();
    }

    @Override
    public void setText2(LocalizeValue text) {
    }

    @Override
    public LocalizeValue getText2() {
      return LocalizeValue.empty();
    }

    @Override
    public double getFraction() {
      return 0;
    }

    @Override
    public void setFraction(double fraction) {
    }

    @Override
    public void pushState() {
    }

    @Override
    public void popState() {
    }

    @Override
    public boolean isModal() {
      return false;
    }

    @Override
    public ModalityState getModalityState() {
      return parent.getModalityState();
    }

    @Override
    public void setModalityProgress(@Nullable ProgressIndicator modalityProgress) {
    }

    @Override
    public boolean isIndeterminate() {
      return true;
    }

    @Override
    public void setIndeterminate(boolean indeterminate) {
    }

    @Override
    public boolean isPopupWasShown() {
      return false;
    }

    @Override
    public boolean isShowing() {
      return false;
    }
  }
}

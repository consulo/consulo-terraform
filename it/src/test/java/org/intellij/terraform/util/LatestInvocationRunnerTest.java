/*
 * Copyright 2013-2026 consulo.io
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.intellij.terraform.util;

import consulo.application.progress.EmptyProgressIndicator;
import consulo.application.progress.ProgressManager;
import consulo.component.ProcessCanceledException;
import consulo.it.HeadlessApplicationExtension;
import org.intellij.terraform.LatestInvocationRunner;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The runner is blocking: each caller is a thread, a cancelled caller is a thread whose progress indicator is cancelled,
 * the suspending waits of the body are waits that check the cancellation.
 */
@ExtendWith(HeadlessApplicationExtension.class)
@Timeout(value = 60, unit = TimeUnit.SECONDS)
public class LatestInvocationRunnerTest {
  @Test
  public void executedOnce() throws Exception {
    CountDownLatch waiter = new CountDownLatch(1);
    Semaphore started = new Semaphore(0);
    AtomicInteger counter = new AtomicInteger(0);
    AtomicInteger canceledBodies = new AtomicInteger(0);
    LatestInvocationRunner<Integer> latestExecutor = new LatestInvocationRunner<>(() -> {
      started.release();
      try {
        await(waiter);
      }
      catch (ProcessCanceledException e) {
        canceledBodies.incrementAndGet();
        throw e;
      }
      return counter.incrementAndGet();
    });

    ExecutorService executor = Executors.newCachedThreadPool();
    try {
      List<Future<Integer>> jobs = new ArrayList<>();
      for (int i = 1; i <= 10; i++) {
        jobs.add(executor.submit(() -> latestExecutor.cancelPreviousAndRun()));
        // the coroutine version starts each job undispatched: the body is running when the next job starts
        started.acquire();
      }

      // in the single-threaded coroutine version the cancellations of the previous bodies are dispatched before the
      // completion of the waiter: wait until the threads of the canceled bodies have seen their cancellation
      while (canceledBodies.get() < 9) {
        Thread.sleep(1);
      }
      waiter.countDown();
      List<Integer> results = new ArrayList<>();
      for (Future<Integer> job : jobs) {
        results.add(job.get());
      }
      Assertions.assertEquals(Collections.nCopies(10, 1), results);
    }
    finally {
      executor.shutdownNow();
    }
  }

  @Test
  public void redoFirstIfSecondCancelld() throws Exception {
    CountDownLatch waiter = new CountDownLatch(1);
    Semaphore startSemaphore = new Semaphore(0);
    AtomicInteger endCounter = new AtomicInteger(0);

    LatestInvocationRunner<Integer> latestExecutor = new LatestInvocationRunner<>(() -> {
      startSemaphore.release();
      await(waiter);
      return endCounter.incrementAndGet();
    });

    EmptyProgressIndicator job2Indicator = new EmptyProgressIndicator();
    CompletableFuture<Integer> job1 = runAsync(new EmptyProgressIndicator(), latestExecutor);
    startSemaphore.acquire();
    CompletableFuture<Integer> job2 = runAsync(job2Indicator, latestExecutor);
    startSemaphore.acquire();
    job2Indicator.cancel();
    waiter.countDown();
    job1.get();
    Assertions.assertEquals(1, startSemaphore.availablePermits());
    Assertions.assertEquals(1, endCounter.get());
    Assertions.assertTrue(job2.handle((r, e) -> e != null).get(), "job2 is cancelled");
  }

  @Test
  public void noInfiniteRestarts() throws Exception {
    LatestInvocationRunner<Object> latestExecutor = new LatestInvocationRunner<>(() -> {
      sleep(10); // increases chance of live-lock
      return new Object();
    });

    ExecutorService executor = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());
    try {
      List<Future<Object>> jobs = new ArrayList<>();
      for (int i = 1; i <= 100; i++) {
        jobs.add(executor.submit(() -> latestExecutor.cancelPreviousAndRun()));
      }
      for (Future<Object> job : jobs) {
        job.get();
      }
      // if the test finished - it is successful
    }
    finally {
      executor.shutdownNow();
    }
  }

  private static <T> CompletableFuture<T> runAsync(EmptyProgressIndicator indicator, LatestInvocationRunner<T> runner) {
    CompletableFuture<T> result = new CompletableFuture<>();
    Thread thread = new Thread(() -> {
      try {
        result.complete(ProgressManager.getInstance().runProcess(runner::cancelPreviousAndRun, indicator));
      }
      catch (Throwable e) {
        result.completeExceptionally(e);
      }
    });
    thread.setDaemon(true);
    thread.start();
    return result;
  }

  /**
   * A cancellable wait, as the suspending {@code await} of the coroutine version: a canceled caller fails even when the
   * latch is already open (prompt cancellation of a resumed coroutine).
   */
  private static void await(CountDownLatch latch) {
    try {
      while (!latch.await(5, TimeUnit.MILLISECONDS)) {
        ProgressManager.checkCanceled();
      }
      ProgressManager.checkCanceled();
    }
    catch (InterruptedException e) {
      throw new RuntimeException(e);
    }
  }

  /**
   * A cancellable delay, as the suspending {@code delay} of the coroutine version.
   */
  private static void sleep(long millis) {
    long end = System.currentTimeMillis() + millis;
    while (System.currentTimeMillis() < end) {
      ProgressManager.checkCanceled();
      try {
        Thread.sleep(1);
      }
      catch (InterruptedException e) {
        throw new RuntimeException(e);
      }
    }
  }
}

// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import java.util.Objects;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import consulo.application.Application;
import consulo.application.progress.ProgressManager;
import consulo.application.util.concurrent.AppExecutorUtil;
import consulo.component.ProcessCanceledException;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.virtualFileSystem.VirtualFile;
import jakarta.inject.Singleton;
import org.intellij.terraform.config.model.loader.TfMetadataLoader;
import org.intellij.terraform.config.model.local.TfLocalSchemaService;
import org.jspecify.annotations.Nullable;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@ServiceAPI(ComponentScope.APPLICATION)
@ServiceImpl
@Singleton
public class TypeModelProvider {
  private volatile @Nullable CompletableFuture<TfTypeModel> _model;

  private volatile @Nullable Set<String> ignoredReferences;

  public static TypeModelProvider getInstance() {
    return Application.get().getInstance(TypeModelProvider.class);
  }

  private CompletableFuture<TfTypeModel> getModelFuture() {
    CompletableFuture<TfTypeModel> future = _model;
    if (future == null) {
      synchronized (this) {
        future = _model;
        if (future == null) {
          future = CompletableFuture.supplyAsync(() -> {
            TfTypeModel model = new TfMetadataLoader().loadDefaults();
            return model != null ? model : new TfTypeModel();
          }, AppExecutorUtil.getAppExecutorService());
          _model = future;
        }
      }
    }
    return future;
  }

  public Set<String> getIgnoredReferences() {
    Set<String> result = ignoredReferences;
    if (result == null) {
      synchronized (this) {
        result = ignoredReferences;
        if (result == null) {
          result = loadIgnoredReferences();
          ignoredReferences = result;
        }
      }
    }
    return result;
  }

  public static TfTypeModel getGlobalModel() {
    CompletableFuture<TfTypeModel> asyncModelLoadTask = getInstance().getModelFuture();
    if (asyncModelLoadTask.isDone()) {
      return asyncModelLoadTask.join();
    }
    return awaitWithCheckCanceled(asyncModelLoadTask);
  }

  private static <T> T awaitWithCheckCanceled(CompletableFuture<T> future) {
    while (true) {
      ProgressManager.checkCanceled();
      try {
        return future.get(10, TimeUnit.MILLISECONDS);
      }
      catch (TimeoutException ignored) {
      }
      catch (InterruptedException e) {
        throw new ProcessCanceledException(e);
      }
      catch (ExecutionException e) {
        Throwable cause = e.getCause();
        if (cause instanceof RuntimeException runtimeException) throw runtimeException;
        if (cause instanceof Error error) throw error;
        throw new RuntimeException(cause);
      }
    }
  }

  /**
   * Should be called from a background thread: the local model is built from the lock file of the containing directory.
   */
  public static TfTypeModel getModel(PsiElement psiElement) {
    PsiFile containingFile = HclTypeModelKt.getContainingFile(psiElement);
    VirtualFile virtualFile = containingFile != null ? containingFile.getVirtualFile() : null;
    if (virtualFile == null) return getGlobalModel();
    TfTypeModel localModel = Objects.requireNonNull(psiElement.getContainingFile()).getProject().getInstance(TfLocalSchemaService.class).getModel(virtualFile);
    return localModel != null ? localModel : getGlobalModel();
  }

  private Set<String> loadIgnoredReferences() {
    try {
      InputStream stream = TfMetadataLoader.loadExternalResource("ignored-references.list");
      if (stream == null) {
        TfMetadataLoader.getLOG().warn(
          "Cannot read 'ignored-references.list': resource '/terraform/model-external/ignored-references.list' not found");
        return Set.of();
      }
      Set<String> lines = new LinkedHashSet<>();
      try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
        String line;
        while ((line = reader.readLine()) != null) {
          String trimmed = line.trim();
          if (!trimmed.isEmpty()) lines.add(trimmed);
        }
      }
      return Collections.unmodifiableSet(lines);
    }
    catch (Exception e) {
      TfMetadataLoader.getLOG().warn("Cannot read 'ignored-references.list': " + e.getMessage());
      return Set.of();
    }
  }
}

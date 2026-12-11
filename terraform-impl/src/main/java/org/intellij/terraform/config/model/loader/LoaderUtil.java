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
package org.intellij.terraform.config.model.loader;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Small helpers shared by the schema loaders (Kotlin elvis/null-safe call replacements).
 */
final class LoaderUtil {
  private LoaderUtil() {
  }

  static @Nullable String pool(@Nullable String s, LoadContext context) {
    return s != null ? TfReusePoolKt.pool(s, context) : null;
  }

  static boolean firstNonNull(@Nullable Boolean first, @Nullable Boolean second) {
    if (first != null) return first;
    if (second != null) return second;
    return false;
  }

  static @Nullable List<String> parseConflicts(LoadContext context, @Nullable JsonArray array) {
    if (array == null) return null;
    List<String> result = new ArrayList<>();
    for (JsonElement element : array) {
      String value = ExtensionsKt.stringValue(element);
      if (value != null) result.add(TfReusePoolKt.pool(value, context));
    }
    return result;
  }
}

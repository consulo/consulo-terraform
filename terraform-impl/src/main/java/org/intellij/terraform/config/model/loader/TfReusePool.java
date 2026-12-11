// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.loader;

import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.PropertyType;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

public class TfReusePool {
  private final Map<String, String> strings = new HashMap<>();
  private final Map<PropertyType, PropertyType> properties = new HashMap<>();

  private final Map<BlockType, BlockType> blocks = createCache(2048);
  private final Map<HclType, HclType> types = createCache(20);

  public String pool(String v) {
    String ret = strings.get(v);
    if (ret != null) return ret;
    ret = v;
    strings.put(ret, ret);
    return ret;
  }

  public PropertyType pool(PropertyType v) {
    PropertyType ret = properties.get(v);
    if (ret != null) return ret;
    ret = v;
    properties.put(ret, ret);
    return ret;
  }

  public synchronized BlockType pool(BlockType block) {
    return blocks.computeIfAbsent(block, it -> block);
  }

  public synchronized HclType pool(HclType type) {
    return types.computeIfAbsent(type, it -> type);
  }

  /**
   * Size-bounded LRU cache (replacement of the bounded Caffeine cache).
   */
  private static <K, V> Map<K, V> createCache(int maximumSize) {
    return new LinkedHashMap<>(16, 0.75f, true) {
      @Override
      protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
        return size() > maximumSize;
      }
    };
  }
}

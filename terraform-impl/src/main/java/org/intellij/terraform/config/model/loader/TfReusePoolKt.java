// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.loader;

import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.ContainerType;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.PrimitiveType;
import org.intellij.terraform.config.model.PropertyType;
import org.intellij.terraform.config.model.TupleType;

public final class TfReusePoolKt {
  private TfReusePoolKt() {
  }

  public static String pool(String receiver, LoadContext context) {
    return context.getPool().pool(receiver);
  }

  public static PropertyType pool(PropertyType receiver, LoadContext context) {
    return context.getPool().pool(receiver);
  }

  public static BlockType pool(BlockType receiver, LoadContext context) {
    return context.getPool().pool(receiver);
  }

  public static HclType pool(HclType receiver, LoadContext context) {
    return shouldPoolTypes(receiver) ? context.getPool().pool(receiver) : receiver;
  }

  private static boolean shouldPoolTypes(HclType type) {
    if (type instanceof PrimitiveType) return true;
    if (type instanceof TupleType tupleType) return tupleType.getElements().stream().allMatch(it -> it instanceof PrimitiveType);
    if (type instanceof ContainerType<?> containerType) return containerType.getElements() instanceof PrimitiveType;
    return false;
  }
}

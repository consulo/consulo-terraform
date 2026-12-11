// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class Types {
  private Types() {
  }

  public static final HclType Identifier = new HclTypeImpl("identifier");

  public static final PrimitiveType String = new PrimitiveType("string");
  public static final PrimitiveType Number = new PrimitiveType("number");
  public static final PrimitiveType Boolean = new PrimitiveType("bool", List.of("false", "true"));
  public static final PrimitiveType Null = new PrimitiveType("null"); // TODO: Unify Null and Any
  public static final PrimitiveType Any = new PrimitiveType("any"); // supertype, like java.lang.Object

  public static final ListType Array = new ListType(null);
  public static final ObjectType Object = HclTypeModelKt.ObjectType(null);
  public static final HclType Invalid = new HclTypeImpl("invalid"); // special value for parsing errors, unsupported types, etc


  // Separate, as could be used as String, Number, Boolean, etc
  public static final PrimitiveType StringWithInjection = new PrimitiveType("string");

  public static final Set<PrimitiveType> SimpleValueTypes = Collections.unmodifiableSet(new LinkedHashSet<>(List.of(String, Number, Boolean)));

  // cty types
  public static final HclType Expression = new HclTypeImpl("expression");
}

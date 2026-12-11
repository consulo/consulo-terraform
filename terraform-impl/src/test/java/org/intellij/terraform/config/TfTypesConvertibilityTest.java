// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config;

import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.HclTypeModelKt;
import org.intellij.terraform.config.model.ListType;
import org.intellij.terraform.config.model.MapType;
import org.intellij.terraform.config.model.OptionalType;
import org.intellij.terraform.config.model.SetType;
import org.intellij.terraform.config.model.Types;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.intellij.terraform.config.model.HclTypeModelKt.isConvertibleTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class TfTypesConvertibilityTest {
  @Test
  public void testPrimitiveTypes() {
    doTest(Types.String, Types.Number, true);
    doTest(Types.String, Types.Number, true);
    doTest(Types.String, Types.Boolean, true);
    doTest(Types.String, Types.Null, false);
    doTest(Types.String, Types.Any, true);
    doTest(Types.Number, Types.String, true);
    doTest(Types.Number, Types.String, true);
    doTest(Types.Boolean, Types.String, true);
    doTest(Types.Null, Types.String, true);
    doTest(Types.Any, Types.String, true);
    doTest(Types.Number, Types.Boolean, false);
    doTest(Types.Boolean, Types.Number, false);
  }

  @Test
  public void testListTypes() {
    doTest(new ListType(null), new ListType(null), true);
    doTest(new ListType(null), new ListType(Types.Any), true);
    doTest(new ListType(Types.Any), new ListType(Types.Any), true);
    doTest(new ListType(Types.Any), new ListType(null), true);
    doTest(new ListType(new ListType(Types.Any)), new ListType(null), true);
    doTest(new ListType(new ListType(Types.Any)), new ListType(Types.Any), true);
    doTest(new ListType(Types.Number), new ListType(null), true);
    doTest(new ListType(Types.Number), new ListType(Types.String), true);
    doTest(new ListType(Types.Number), new ListType(Types.Any), true);
    doTest(new ListType(Types.Any), new ListType(Types.Number), true);
    doTest(new ListType(Types.Number), new ListType(Types.Boolean), false);
    doTest(new ListType(Types.Boolean), new ListType(Types.Number), false);
  }

  @Test
  public void testSetTypes() {
    doTest(new SetType(null), new SetType(null), true);
    doTest(new SetType(null), new SetType(Types.Any), true);
    doTest(new SetType(Types.Any), new SetType(Types.Any), true);
    doTest(new SetType(Types.Any), new SetType(null), true);
    doTest(new SetType(Types.Number), new SetType(null), true);
    doTest(new SetType(Types.Number), new SetType(Types.String), true);
    doTest(new SetType(Types.Number), new SetType(Types.Any), true);
    doTest(new SetType(Types.Any), new SetType(Types.Number), true);
    doTest(new SetType(Types.Number), new SetType(Types.Boolean), false);
    doTest(new SetType(Types.Boolean), new SetType(Types.Number), false);
  }

  @Test
  public void testListToSetTypes() {
    doTest(new ListType(null), new SetType(null), true);
    doTest(new ListType(null), new SetType(Types.Any), true);
    doTest(new ListType(Types.Any), new SetType(Types.Any), true);
    doTest(new ListType(Types.Any), new SetType(null), true);
    doTest(new ListType(Types.Number), new SetType(null), true);
    doTest(new ListType(Types.Number), new SetType(Types.String), true);
    doTest(new ListType(Types.Number), new SetType(Types.Any), true);
    doTest(new ListType(Types.Any), new SetType(Types.Number), true);
    doTest(new ListType(Types.Number), new SetType(Types.Boolean), false);
    doTest(new ListType(Types.Boolean), new SetType(Types.Number), false);
  }

  @Test
  public void testSetToListTypes() {
    doTest(new SetType(null), new ListType(null), true);
    doTest(new SetType(null), new ListType(Types.Any), true);
    doTest(new SetType(Types.Any), new ListType(Types.Any), true);
    doTest(new SetType(Types.Any), new ListType(null), true);
    doTest(new SetType(Types.Number), new ListType(null), true);
    doTest(new SetType(Types.Number), new ListType(Types.String), true);
    doTest(new SetType(Types.Number), new ListType(Types.Any), true);
    doTest(new SetType(Types.Any), new ListType(Types.Number), true);
    doTest(new SetType(Types.Number), new ListType(Types.Boolean), false);
    doTest(new SetType(Types.Boolean), new ListType(Types.Number), false);
  }

  @Test
  public void testObjectTypes() {
    doTest(HclTypeModelKt.ObjectType(null), HclTypeModelKt.ObjectType(null), true);
    doTest(HclTypeModelKt.ObjectType(null), HclTypeModelKt.ObjectType(map("x", Types.Any)), true);
    doTest(HclTypeModelKt.ObjectType(map("x", Types.Any)), HclTypeModelKt.ObjectType(null), true);
    doTest(HclTypeModelKt.ObjectType(map("x", Types.Any)), HclTypeModelKt.ObjectType(map("x", null)), true);
    doTest(HclTypeModelKt.ObjectType(map("x", null)), HclTypeModelKt.ObjectType(map("x", Types.Any)), true);
    doTest(HclTypeModelKt.ObjectType(map("x", Types.Number)), HclTypeModelKt.ObjectType(map("x", Types.String)), true);
    doTest(HclTypeModelKt.ObjectType(map("x", Types.String)), HclTypeModelKt.ObjectType(map("x", Types.Number)), true);
    doTest(HclTypeModelKt.ObjectType(map("x", Types.Any)), HclTypeModelKt.ObjectType(map("y", Types.Any)), false);
    doTest(HclTypeModelKt.ObjectType(map("y", Types.Any)), HclTypeModelKt.ObjectType(map("x", Types.Any)), false);
    doTest(HclTypeModelKt.ObjectType(map("x", Types.Any)), HclTypeModelKt.ObjectType(map("x", Types.Any, "y", Types.Any)), false);
    doTest(HclTypeModelKt.ObjectType(map("x", Types.Any, "y", Types.Any)), HclTypeModelKt.ObjectType(map("x", Types.Any)), true);
  }

  @Test
  public void testMapTypes() {
    doTest(new MapType(null), new MapType(null), true);
    doTest(new MapType(Types.Any), new MapType(null), true);
    doTest(new MapType(null), new MapType(Types.Any), true);
    doTest(new MapType(Types.Any), new MapType(Types.Any), true);
    doTest(new MapType(Types.Any), new MapType(Types.String), true);
    doTest(new MapType(Types.String), new MapType(Types.Any), true);
    doTest(new MapType(Types.String), new MapType(Types.Number), true);
    doTest(new MapType(Types.Number), new MapType(Types.String), true);
  }

  @Test
  public void testObjectToMapTypes() {
    doTest(HclTypeModelKt.ObjectType(null), new MapType(null), true);
    doTest(HclTypeModelKt.ObjectType(null), new MapType(Types.Any), true);
    doTest(HclTypeModelKt.ObjectType(map("x", Types.Any)), new MapType(null), true);
    doTest(HclTypeModelKt.ObjectType(map("x", Types.Any)), new MapType(Types.Any), true);
    doTest(HclTypeModelKt.ObjectType(map("x", Types.String)), new MapType(Types.Any), true);
    doTest(HclTypeModelKt.ObjectType(map("x", Types.Number)), new MapType(Types.Any), true);
    doTest(HclTypeModelKt.ObjectType(map("x", Types.String, "y", Types.Number, "z", Types.Boolean)), new MapType(Types.Any), true);
    // same primitive
    doTest(HclTypeModelKt.ObjectType(map("x", Types.String)), new MapType(Types.String), true);
    doTest(HclTypeModelKt.ObjectType(map("x", Types.Number)), new MapType(Types.Number), true);
    // convert primitive
    doTest(HclTypeModelKt.ObjectType(map("x", Types.Number)), new MapType(Types.String), true);
    doTest(HclTypeModelKt.ObjectType(map("x", Types.String)), new MapType(Types.Number), true);
    doTest(HclTypeModelKt.ObjectType(map("x", Types.Number)), new MapType(Types.Boolean), false);
  }

  @Test
  public void testMapToObjectTypes() {
    doTest(new MapType(null), HclTypeModelKt.ObjectType(null), true);
    doTest(new MapType(Types.Any), HclTypeModelKt.ObjectType(null), true);
    doTest(new MapType(null), HclTypeModelKt.ObjectType(map("x", Types.Any)), true);
    doTest(new MapType(Types.Any), HclTypeModelKt.ObjectType(map("x", Types.Any)), true);
    doTest(new MapType(Types.Any), HclTypeModelKt.ObjectType(map("x", Types.String)), true);
    doTest(new MapType(Types.Any), HclTypeModelKt.ObjectType(map("x", Types.Number)), true);
    // same primitive
    doTest(new MapType(Types.String), HclTypeModelKt.ObjectType(map("x", Types.String)), true);
    doTest(new MapType(Types.Number), HclTypeModelKt.ObjectType(map("x", Types.Number)), true);
    // convert primitive
    doTest(new MapType(Types.String), HclTypeModelKt.ObjectType(map("x", Types.Number)), true);
    doTest(new MapType(Types.Number), HclTypeModelKt.ObjectType(map("x", Types.String)), true);
    doTest(new MapType(Types.Number), HclTypeModelKt.ObjectType(map("x", Types.Boolean)), false);
  }

  @Test
  public void testOptionalTypes() {
    doTest(Types.String, new OptionalType(Types.String), true);
    doTest(HclTypeModelKt.ObjectType(map("x", Types.String)), HclTypeModelKt.ObjectType(map("x", Types.String, "y", new OptionalType(Types.String))), true);
    doTest(HclTypeModelKt.ObjectType(map("x", Types.String, "y", new OptionalType(Types.String))), HclTypeModelKt.ObjectType(map("x", Types.String)), true);
    doTest(HclTypeModelKt.ObjectType(map("x", Types.String, "y", new OptionalType(Types.String))), HclTypeModelKt.ObjectType(map("x", Types.String, "z", new OptionalType(Types.String))), true);
  }

  private static Map<String, @Nullable HclType> map(@Nullable Object... keysAndValues) {
    Map<String, @Nullable HclType> result = new LinkedHashMap<>();
    for (int i = 0; i < keysAndValues.length; i += 2) {
      result.put((String)keysAndValues[i], (HclType)keysAndValues[i + 1]);
    }
    return result;
  }

  private void doTest(HclType from, HclType to, boolean expected) {
    // self check
    assertTrue(isConvertibleTo(from, from));
    assertTrue(isConvertibleTo(to, to));

    assertEquals(expected, isConvertibleTo(from, to));

    // everything should be convertible to Types.Any
    assertTrue(isConvertibleTo(from, Types.Any));
    assertTrue(isConvertibleTo(to, Types.Any));
  }
}

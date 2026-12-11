// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config;

import consulo.project.Project;
import consulo.test.junit.impl.extension.ConsuloProjectLoader;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.HclTypeModelKt;
import org.intellij.terraform.config.model.ListType;
import org.intellij.terraform.config.model.MapType;
import org.intellij.terraform.config.model.SetType;
import org.intellij.terraform.config.model.TupleType;
import org.intellij.terraform.config.model.Types;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;
import java.util.Map;

@ExtendWith(ConsuloProjectLoader.class)
public class TfTypesPresentationTest {
  private Project project;

  @BeforeEach
  public void setUp(Project project) {
    this.project = project;
  }

  @Test
  public void testPrimitiveTypes() {
    doTest(Types.Number, "number");
    doTest(Types.Boolean, "bool");
  }

  @Test
  public void testComplex() {
    doTest(new ListType(null), "list");
    doTest(new ListType(Types.Any), "list(any)");
    doTest(new ListType(Types.Number), "list(number)");
    doTest(new ListType(new ListType(Types.Number)), "list(list(number))");

    doTest(new SetType(null), "set");
    doTest(new SetType(Types.Any), "set(any)");
    doTest(new SetType(Types.Number), "set(number)");
    doTest(new SetType(new SetType(Types.Number)), "set(set(number))");

    doTest(new MapType(null), "map");
    doTest(new MapType(Types.Any), "map(any)");
    doTest(new MapType(Types.Number), "map(number)");
    doTest(new MapType(new MapType(Types.Number)), "map(map(number))");

    doTest(new TupleType(List.of()), "tuple([])");
    doTest(new TupleType(List.of(Types.Any)), "tuple([any])");
    doTest(new TupleType(List.of(Types.Number)), "tuple([number])");
    doTest(new TupleType(List.of(Types.Number, Types.Number)), "tuple([number, number])");

    doTest(HclTypeModelKt.ObjectType(Map.of()), "object");
    doTest(HclTypeModelKt.ObjectType(Map.of("a", Types.Any)), "object({a=any})");
  }

  private void doTest(HclType type, String expected) {
    Assertions.assertEquals(expected, type.getPresentableText());
    TfTypesTestUtil.getTypeFromString(project, expected);
  }
}

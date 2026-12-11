// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config;

import consulo.project.Project;
import consulo.test.junit.impl.extension.ConsuloProjectLoader;
import org.intellij.terraform.config.model.HclType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.List;

import static org.intellij.terraform.config.model.HclTypeModelKt.getCommonSupertype;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@ExtendWith(ConsuloProjectLoader.class)
public class TfTypesGetCommonSupertypeTest {
  private Project project;

  @BeforeEach
  public void setUp(Project project) {
    this.project = project;
  }

  @Test
  public void testObjectTypes() {
    doTest("object({x=number})", "object({x=string})", "object({x=number})");
    doTest("object({x=string})", "object({x=string})", "object({x=number})", "object({x=bool})");

    doTest("object({x=number, y=string})",
        "object({x=number, y=string})", "object({x=number, y=string})");
    doTest("object({x=number, y=string})",
        "object({x=number, y=string})", "object({x=number})");
    doTest("object({x=number, y=string})",
        "object({x=number})", "object({x=number, y=string})");
    doTest("object({x=number, y=string})",
        "object({x=number, y=string})", "object({y=string})");
    doTest("object({x=number, y=string})",
        "object({y=string})", "object({x=number, y=string})");
  }

  @Test
  public void testMapAndObjectTypes() {
    doTest("map(number)",
        "object({x=number})", "map(number)");

    doTest("map(object({a=number, b=string}))",
        "map(object({a=number, b=string}))",
        "object({x=object({a=number}), y=object({a=number})})");
  }

  @Test
  public void testOptionalTypes() {
    doTest("number",
        "optional(number)", "number");
    doTest("object({x=number, y=optional(number)})",
        "object({x=number, y=optional(number)})", "object({x=number})");
    doTest("object({x=number, y=number})",
        "object({x=number, y=optional(number)})", "object({x=number, y=number})");
  }

  private void doTest(String expected, String... from) {
    List<HclType> types = new ArrayList<>();
    for (String s : from) {
      types.add(getTypeFromString(s));
    }
    HclType actual = getCommonSupertype(types);
    assertEquals(getTypeFromString(expected), actual);
  }

  private HclType getTypeFromString(String input) {
    HclType type = TfTypesTestUtil.getTypeFromString(project, input);
    assertNotNull(type);
    return type;
  }
}

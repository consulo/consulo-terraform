// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.runtime;

import consulo.it.CodeInsightTestFixture;
import consulo.util.jdom.JDOMUtil;
import consulo.util.xml.serializer.XmlSerializer;
import org.intellij.terraform.it.TfItTestUtil;
import org.jdom.Element;
import org.junit.jupiter.api.Test;

import java.io.Reader;
import java.io.StringReader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The serialized settings are written into a temporary file (not into the test data).
 */
public class TfProjectSettingsTest extends TfBaseRunConfigurationTest {
  @Test
  public void testLoadingSimpleTfSettings(CodeInsightTestFixture fixture) throws Exception {
    setUp(fixture);
    Element element = JDOMUtil.load(new StringReader(TfItTestUtil.loadText(getTestDataPath() + "/tf-project-settings-simple.xml")));
    TfProjectSettings settings = XmlSerializer.deserialize(element, TfProjectSettings.class);

    assertEquals("/path/to/terraform", settings.getToolPath());
    assertTrue(settings.isFormattedBeforeCommit());
    assertTrue(settings.isIgnoredTemplateCandidate("/path/to/ignored_file1"));
    assertTrue(settings.isIgnoredTemplateCandidate("/path/to/ignored_file2"));
    assertFalse(settings.isIgnoredTemplateCandidate("/not/added_file"));
  }

  @Test
  public void testSerializationAndDeserialization(CodeInsightTestFixture fixture) throws Exception {
    setUp(fixture);
    TfProjectSettings settings = new TfProjectSettings();
    settings.setToolPath("/opt/homebrew/bin/terraform");
    settings.setFormattedBeforeCommit(false);
    settings.addIgnoredTemplateCandidate("/path/to/ignored_file1");
    settings.addIgnoredTemplateCandidate("/path/to/ignored_file2");

    Path path = Files.createTempFile("tf-project-settings", ".xml");
    try {
      Element element = XmlSerializer.serialize(settings);
      try (Writer writer = Files.newBufferedWriter(path)) {
        JDOMUtil.writeElement(element, writer, "\n");
      }

      Element newElement;
      try (Reader reader = Files.newBufferedReader(path)) {
        newElement = JDOMUtil.load(reader);
      }
      TfProjectSettings newSettings = XmlSerializer.deserialize(newElement, TfProjectSettings.class);

      assertEquals(settings.getToolPath(), newSettings.getToolPath());
      assertEquals(settings.isFormattedBeforeCommit(), newSettings.isFormattedBeforeCommit());
      assertTrue(newSettings.isIgnoredTemplateCandidate("/path/to/ignored_file1"));
      assertTrue(newSettings.isIgnoredTemplateCandidate("/path/to/ignored_file2"));
      assertFalse(newSettings.isIgnoredTemplateCandidate("/not/added_file"));
    }
    finally {
      Files.deleteIfExists(path);
    }
  }
}

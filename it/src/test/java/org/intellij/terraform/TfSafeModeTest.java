// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform;

import consulo.application.Application;
import consulo.dataContext.DataContext;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.pathMacro.Macro;
import consulo.project.Project;
import consulo.util.jdom.JDOMUtil;
import consulo.util.lang.StringUtil;
import consulo.util.xml.serializer.XmlSerializer;
import org.intellij.terraform.install.TfToolType;
import org.intellij.terraform.macros.TfExecutableMacro;
import org.intellij.terraform.runtime.TfProjectSettings;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.jdom.Element;
import org.junit.jupiter.api.extension.ExtendWith;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Covers the trust gates that keep the Terraform tool path from being executed before the user trusts the project.
 * <p>
 * Consulo has no trusted projects (Safe Mode): every project is trusted, so only the trusted variants of the macro tests
 * run. The other tests need the untrusted state, or a mock of the command line service (not replaceable headless) to
 * record the started processes.
 */
@ExtendWith(HeadlessProjectExtension.class)
public class TfSafeModeTest {
  private static final String NO_TRUSTED_PROJECTS = "Consulo has no trusted projects (Safe Mode); the started processes are "
                                                    + "recorded by a mock of the command line service, which can't replace the "
                                                    + "service headless";

  private Path toolPath;

  private void setUp(CodeInsightTestFixture fixture) throws Exception {
    toolPath = Files.createTempFile("terraform-test", null);
    new File(toolPath.toString()).setExecutable(true);
    loadToolPathFromProjectXml(fixture.getProject(), executablePath());
  }

  private void tearDown() throws Exception {
    if (toolPath != null) Files.deleteIfExists(toolPath);
  }

  @Test
  @Disabled(NO_TRUSTED_PROJECTS)
  public void testFormatActionDoesNotRunInUntrustedProject() {
  }

  @Test
  @Disabled(NO_TRUSTED_PROJECTS)
  public void testFormatActionRunsInTrustedProject() {
  }

  @Test
  @Disabled(NO_TRUSTED_PROJECTS)
  public void testLocalSchemaIsNotBuiltOnTfFileOpenInUntrustedProject() {
  }

  @Test
  @Disabled(NO_TRUSTED_PROJECTS)
  public void testLocalSchemaIsBuiltOnTfFileOpenInTrustedProject() {
  }

  @Test
  @Disabled(NO_TRUSTED_PROJECTS)
  public void testExecutableMacroCancelsExecutionInUntrustedProject() {
  }

  @Test
  public void testExecutableMacroExpandsToolPathInTrustedProject(CodeInsightTestFixture fixture) throws Exception {
    setUp(fixture);
    try {
      assertEquals(executablePath(), expandExecutableMacro(fixture.getProject()));
    }
    finally {
      tearDown();
    }
  }

  @Test
  public void testExecutableMacroExpandsBinaryNameWhenToolPathIsEmpty(CodeInsightTestFixture fixture) throws Exception {
    setUp(fixture);
    try {
      loadToolPathFromProjectXml(fixture.getProject(), "");

      assertEquals(TfToolType.TERRAFORM.getBinaryName(), expandExecutableMacro(fixture.getProject()));
    }
    finally {
      tearDown();
    }
  }

  @Test
  @Disabled(NO_TRUSTED_PROJECTS)
  public void testFormattingTaskDoesNotRunInUntrustedProject() {
  }

  private static String expandExecutableMacro(Project project) throws Exception {
    Macro macro = Application.get().getExtensionPoint(Macro.class).findExtensionOrFail(TfExecutableMacro.class);
    return macro.expand(DataContext.builder().add(Project.KEY, project).build());
  }

  private static void loadToolPathFromProjectXml(Project project, String path) throws Exception {
    Element element = JDOMUtil.load(new java.io.StringReader("""
      <component name="TerraformProjectSettings">
        <option name="toolPath" value="%s" />
      </component>""".formatted(StringUtil.escapeXmlEntities(path))));
    TfProjectSettings.getInstance(project).loadState(XmlSerializer.deserialize(element, TfProjectSettings.class));
  }

  private String executablePath() {
    return toolPath.toString();
  }
}

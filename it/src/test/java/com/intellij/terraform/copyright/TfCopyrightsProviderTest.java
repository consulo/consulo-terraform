// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.terraform.copyright;

import consulo.application.ReadAction;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.language.copyright.UpdateCopyrightsProvider;
import consulo.language.copyright.UpdatePsiFileCopyright;
import consulo.language.copyright.config.CopyrightProfile;
import consulo.language.file.LanguageFileType;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiFile;
import consulo.project.Project;
import consulo.undoRedo.CommandProcessor;
import org.intellij.terraform.config.TerraformFileType;
import org.intellij.terraform.it.hil.HilItTestUtil;
import org.intellij.terraform.opentofu.OpenTofuFileType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Every test runs for each file type (the parameters of the original test): one file per type in the same project.
 */
@ExtendWith(HeadlessProjectExtension.class)
public class TfCopyrightsProviderTest {
  private static List<LanguageFileType> testData() {
    return List.of(TerraformFileType.INSTANCE, OpenTofuFileType.INSTANCE);
  }

  @Test
  public void testEmptyFile(CodeInsightTestFixture fixture) throws Exception {
    checkCopyright(fixture, "emptyFile",
      "",
      """
        # Copyright 2000-2025 JetBrains s.r.o. and contributors.
        # Use of this source code is governed by the Apache 2.0 license.
        
        """
    );
  }

  @Test
  public void testLineComment(CodeInsightTestFixture fixture) throws Exception {
    checkCopyright(fixture, "lineComment",
      """
        resource "null_resource" "example" {
        }""",
      """
        # Copyright 2000-2025 JetBrains s.r.o. and contributors.
        # Use of this source code is governed by the Apache 2.0 license.

        resource "null_resource" "example" {
        }"""
    );
  }

  @Test
  public void testFileWithComment(CodeInsightTestFixture fixture) throws Exception {
    checkCopyright(fixture, "fileWithComment",
      """
        # Some serious comment

        terraform {
          required_version = "1.8.0"
          required_providers {
            aws = {
              source  = "hashicorp/aws"
              version = "5.99.1"
            }
          }
        }""",
      """
        # Copyright 2000-2025 JetBrains s.r.o. and contributors.
        # Use of this source code is governed by the Apache 2.0 license.

        # Some serious comment

        terraform {
          required_version = "1.8.0"
          required_providers {
            aws = {
              source  = "hashicorp/aws"
              version = "5.99.1"
            }
          }
        }"""
    );
  }

  @Test
  public void testOutdatedVersion(CodeInsightTestFixture fixture) throws Exception {
    checkCopyright(fixture, "outdatedVersion",
      """
        # Copyright 2000-2023 JetBrains s.r.o. and contributors.
        # Use of this source code is governed by the Apache 2.0 license.

        resource "aws_instance" "test" {
          id = "some_id"
        }""",
      """
        # Copyright 2000-2025 JetBrains s.r.o. and contributors.
        # Use of this source code is governed by the Apache 2.0 license.

        resource "aws_instance" "test" {
          id = "some_id"
        }"""
    );
  }

  private static void checkCopyright(CodeInsightTestFixture fixture, String testName, String before, String after) throws Exception {
    for (LanguageFileType fileType : testData()) {
      PsiFile file = fixture.configureByText(testName + "." + fileType.getDefaultExtension(), before);

      CopyrightProfile profile = new CopyrightProfile();
      profile.setNotice("Copyright 2000-2025 JetBrains s.r.o. and contributors.\nUse of this source code is governed by the Apache 2.0 license.");

      Project project = fixture.getProject();
      UpdatePsiFileCopyright<?> updateCopyright = ReadAction.compute(() -> {
        UpdateCopyrightsProvider<?> provider = UpdateCopyrightsProvider.forFileType(file.getFileType());
        return provider == null ? null : provider.createInstance(file, profile);
      });
      assertNotNull(updateCopyright, fileType.getId());

      project.getUIAccess().giveAndWait(() -> CommandProcessor.getInstance().newCommand().project(project).run(() -> {
        try {
          updateCopyright.process();
        }
        catch (Exception e) {
          throw new RuntimeException(e);
        }
        PsiDocumentManager.getInstance(project).commitAllDocuments();
      }));
      assertEquals(after, HilItTestUtil.getText(fixture), fileType.getId());
    }
  }
}

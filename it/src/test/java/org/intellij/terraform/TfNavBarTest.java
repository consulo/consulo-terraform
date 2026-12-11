// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform;

import consulo.application.Application;
import consulo.application.ReadAction;
import consulo.codeEditor.Editor;
import consulo.codeEditor.EditorFactory;
import consulo.dataContext.DataContext;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.language.psi.PsiDirectory;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.ui.navigationBar.NavBarModelExtension;
import consulo.project.Project;
import consulo.util.lang.ref.SimpleReference;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The navigation bar model lives in the IDE (not headless): the path is built here as the model does - the leaf element
 * of the extensions for an editor at the caret, then the parents the extensions give up to the file, the file and its
 * directory - with the presentable texts of the extensions.
 */
@ExtendWith(HeadlessProjectExtension.class)
public class TfNavBarTest {
  @Test
  public void testNavBarResource(CodeInsightTestFixture fixture) throws Exception {
    fixture.configureByText("example.tf", """
      resource "aws_s3_bucket" <caret> "example_bucket" {
      }
      """);

    assertNavBarModel(fixture,
                      "src",
                      "example.tf",
                      "resource aws_s3_bucket example_bucket"
    );
  }

  @Test
  public void testNavBarProperties(CodeInsightTestFixture fixture) throws Exception {
    fixture.configureByText("example.tf", """
      provider "aws" {
        region = "us-west-2"
      }

      resource "aws_s3_bucket" "example_bucket" {
        bucket = "terraform-example-bucket"
        acl    = "private"                 \s
        tags = {
          Name<caret> = "ExampleBucket"
          Environment = "Dev"
        }
      }
      """);

    assertNavBarModel(fixture,
                      "src",
                      "example.tf",
                      "resource aws_s3_bucket example_bucket",
                      "tags",
                      "Name"
    );
  }

  @Test
  public void testNavBarBlock(CodeInsightTestFixture fixture) throws Exception {
    fixture.configureByText("example.tf", """
      resource "aws_s3_bucket" "example_bucket" {<caret>
      }
      """);

    assertNavBarModel(fixture,
                      "src",
                      "example.tf",
                      "resource aws_s3_bucket example_bucket"
    );
  }

  @Test
  public void testNavBarObject(CodeInsightTestFixture fixture) throws Exception {
    fixture.configureByText("example.tf", """
      resource "aws_s3_bucket" "example_bucket" {
        tags = {<caret>
        }
      }
      """);

    assertNavBarModel(fixture,
                      "src",
                      "example.tf",
                      "resource aws_s3_bucket example_bucket",
                      "tags"
    );
  }

  private static void assertNavBarModel(CodeInsightTestFixture fixture, String... expectedItems) {
    Project project = fixture.getProject();
    PsiFile file = fixture.getFile();
    SimpleReference<Editor> editorRef = SimpleReference.create();
    project.getUIAccess().giveAndWait(() -> {
      Editor editor = EditorFactory.getInstance().createEditor(fixture.getDocument(), project);
      editor.getCaretModel().moveToOffset(fixture.getExpectedHighlightingData().getCaretOffset());
      editorRef.set(editor);
    });
    try {
      Editor editor = editorRef.get();
      DataContext dataContext = DataContext.builder().add(Project.KEY, project).add(PsiFile.KEY, file).add(Editor.KEY, editor).build();
      List<String> items = ReadAction.compute(() -> contextNavBarPathStrings(file, dataContext));
      assertEquals(List.of(expectedItems), items);
    }
    finally {
      project.getUIAccess().giveAndWait(() -> EditorFactory.getInstance().releaseEditor(editorRef.get()));
    }
  }

  private static List<String> contextNavBarPathStrings(PsiFile file, DataContext dataContext) {
    List<NavBarModelExtension> extensions = Application.get().getExtensionList(NavBarModelExtension.class);
    PsiElement leaf = null;
    for (NavBarModelExtension extension : extensions) {
      leaf = extension.getLeafElement(dataContext);
      if (leaf != null) break;
    }
    List<String> path = new ArrayList<>();
    PsiElement element = leaf;
    while (element != null && !(element instanceof PsiFile)) {
      path.add(presentableText(extensions, element));
      element = parent(extensions, element);
    }
    path.add(file.getName());
    PsiDirectory directory = file.getContainingDirectory();
    if (directory != null) {
      path.add(directory.getName());
    }
    Collections.reverse(path);
    return path;
  }

  private static @Nullable PsiElement parent(List<NavBarModelExtension> extensions, PsiElement element) {
    for (NavBarModelExtension extension : extensions) {
      PsiElement parent = extension.getParent(element);
      if (parent != null) return parent;
    }
    return null;
  }

  private static String presentableText(List<NavBarModelExtension> extensions, PsiElement element) {
    for (NavBarModelExtension extension : extensions) {
      String text = extension.getPresentableText(element);
      if (text != null) return text;
    }
    return element.toString();
  }
}

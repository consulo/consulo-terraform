// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.util;

import consulo.language.file.light.LightVirtualFile;
import consulo.test.junit.impl.extension.ConsuloProjectLoader;
import consulo.test.light.impl.LightFileTypeRegistry;
import consulo.virtualFileSystem.fileType.FileTypeRegistry;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.VirtualFileManager;
import org.intellij.terraform.config.TerraformFileType;
import org.intellij.terraform.install.TfToolType;
import org.intellij.terraform.opentofu.OpenTofuFileType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

import static org.intellij.terraform.config.util.TfExecutorUtilKt.getApplicableToolType;
import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(ConsuloProjectLoader.class)
public class TfExecutorUtilTest {
  @BeforeEach
  public void setUp() {
    // the light file type registry knows only the registered file types
    LightFileTypeRegistry registry = (LightFileTypeRegistry)FileTypeRegistry.getInstance();
    registry.registerFileType(TerraformFileType.INSTANCE, "tf");
    registry.registerFileType(OpenTofuFileType.INSTANCE, "tofu");
  }

  /**
   * Consulo: a light virtual file created without a file type has the unknown file type; pass the file type of the name.
   */
  private static LightVirtualFile lightVirtualFile(String name, String text) {
    return new LightVirtualFile(name, FileTypeRegistry.getInstance().getFileTypeByFileName(name), text);
  }

  @Test
  public void testTerraformFileDetection(VirtualFileManager virtualFileManager, @TempDir Path tempDir) throws Exception {
    Path file1 = tempDir.resolve("file1.tf");
    Path file2 = tempDir.resolve("file2.tf");
    Files.writeString(file1, "resource \"aws_instance\" \"example\" {}");
    Files.writeString(file2, "resource \"google_storage_bucket\" \"example\" {}");
    VirtualFile vFile = virtualFileManager.refreshAndFindFileByNioPath(file1);

    Objects.requireNonNull(vFile, () -> "Virtual file conversion failed for " + file1);
    TfToolType toolType = getApplicableToolType(vFile);

    assertEquals(TfToolType.TERRAFORM, toolType);
  }

  @Test
  public void testTofuFileDetection(VirtualFileManager virtualFileManager, @TempDir Path tempDir) throws Exception {
    Path file1 = tempDir.resolve("file1.tofu");
    Path file2 = tempDir.resolve("file2.tofu");
    Files.writeString(file1, "resource \"aws_instance\" \"example\" {}");
    Files.writeString(file2, "resource \"google_storage_bucket\" \"example\" {}");
    VirtualFile vFile = virtualFileManager.refreshAndFindFileByNioPath(file1);

    Objects.requireNonNull(vFile, () -> "Virtual file conversion failed for " + file1);
    TfToolType toolType = getApplicableToolType(vFile);

    assertEquals(TfToolType.OPENTOFU, toolType);
  }

  @Test
  public void testMixedFileDetection(VirtualFileManager virtualFileManager, @TempDir Path tempDir) throws Exception {
    Path file1 = tempDir.resolve("file1.tf");
    Path file2 = tempDir.resolve("file2.tofu");
    Files.writeString(file1, "resource \"aws_instance\" \"example\" {}");
    Files.writeString(file2, "resource \"google_storage_bucket\" \"example\" {}");
    VirtualFile vFileTF = virtualFileManager.refreshAndFindFileByNioPath(file1);

    Objects.requireNonNull(vFileTF, () -> "Virtual file conversion failed for " + file1);
    TfToolType toolTypeTF = getApplicableToolType(vFileTF);
    assertEquals(TfToolType.OPENTOFU, toolTypeTF);


    VirtualFile vFileTofu = virtualFileManager.refreshAndFindFileByNioPath(file2);
    Objects.requireNonNull(vFileTofu, () -> "Virtual file conversion failed for " + file2);
    TfToolType toolTypeTofu = getApplicableToolType(vFileTofu);
    assertEquals(TfToolType.OPENTOFU, toolTypeTofu);
  }

  @Test
  public void testNoParentTerraformFileDetection() {
    VirtualFile vFile = lightVirtualFile("test.tf", "resource \"aws_instance\" \"example\" {}");
    TfToolType toolType = getApplicableToolType(vFile);
    assertEquals(TfToolType.TERRAFORM, toolType);
  }

  @Test
  public void testNoParentTofuFileDetection() {
    VirtualFile vFile = lightVirtualFile("test.tofu", "resource \"aws_instance\" \"example\" {}");
    TfToolType toolType = getApplicableToolType(vFile);
    assertEquals(TfToolType.OPENTOFU, toolType);
  }
}

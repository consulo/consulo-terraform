// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.opentofu.model;

import consulo.virtualFileSystem.fileType.FileType;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.model.TfTypeModelKt;
import org.intellij.terraform.opentofu.OpenTofuConstants;
import org.intellij.terraform.opentofu.OpenTofuFileType;

import java.util.List;

public class EncryptionBlockType extends BlockType {
  public EncryptionBlockType() {
    super(OpenTofuConstants.TOFU_ENCRYPTION, 0, null, null, true, false, false, null, null, null,
          TfTypeModelKt.toMap(List.<PropertyOrBlockType>of(
            OpenTofuTypeModelKt.block(OpenTofuConstants.TOFU_KEY_PROVIDER, 2, List.of()),
            OpenTofuTypeModelKt.AbstractEncryptionMethodInstance,
            OpenTofuTypeModelKt.State,
            OpenTofuTypeModelKt.Plan,
            OpenTofuTypeModelKt.RemoteStateDataSources
          )));
  }

  @Override
  public boolean canBeUsedIn(FileType fileType) {
    return fileType == OpenTofuFileType.INSTANCE;
  }
}

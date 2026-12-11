// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl;

import consulo.platform.base.icon.PlatformIconGroup;
import consulo.ui.image.Image;

public final class Icons {
  private Icons() {
  }

  public static Image getHIL() {
    return PlatformIconGroup.filetypesCustom();
  }

  public static Image getProperty() {
    return PlatformIconGroup.nodesProperty();
  }

  public static Image getArray() {
    return PlatformIconGroup.nodesDatatables();
  }

  public static Image getObject() {
    return PlatformIconGroup.nodesStruct();
  }
}

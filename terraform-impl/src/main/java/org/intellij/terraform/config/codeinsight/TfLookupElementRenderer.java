// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.codeinsight;

import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.editor.completion.lookup.LookupElementPresentation;
import consulo.language.editor.completion.lookup.LookupElementRenderer;
import consulo.ui.image.Image;
import consulo.util.lang.StringUtil;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.HclTypeModelKt;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.model.PropertyType;
import org.intellij.terraform.hcl.Icons;
import org.jspecify.annotations.Nullable;

public class TfLookupElementRenderer extends LookupElementRenderer<LookupElement> {
  @Override
  public void renderElement(LookupElement element, LookupElementPresentation presentation) {
    presentation.setItemText(element.getLookupString());
    Object obj = element.getObject();
    if (obj instanceof PropertyOrBlockType propertyOrBlockType) {
      presentation.setItemTextBold(propertyOrBlockType.getRequired());
      presentation.setStrikeout(propertyOrBlockType.getDeprecated() != null);
      if (obj instanceof PropertyType propertyType) {
        presentation.setIcon(Icons.getProperty());
        presentation.setTypeText(trimType(propertyType.getType()), getTypeIcon(propertyType.getType()));
      }
      else if (obj instanceof BlockType) {
        presentation.setIcon(Icons.getObject());
      }
    }
  }

  private static String trimType(HclType type) {
    return StringUtil.shortenTextWithEllipsis(type.toString(), 30, 0);
  }

  private static @Nullable Image getTypeIcon(HclType type) {
    // the computed icon is not returned, exactly as in the original implementation
    if (HclTypeModelKt.isObjectType(type)) {
      Icons.getObject();
    }
    else if (HclTypeModelKt.isListType(type)) {
      Icons.getArray();
    }
    return null;
  }
}

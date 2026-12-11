// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.codeinsight;

import consulo.codeEditor.Editor;
import consulo.codeEditor.util.EditorModificationUtil;
import consulo.language.ast.IElementType;
import consulo.language.editor.completion.lookup.InsertHandler;
import consulo.language.editor.completion.lookup.InsertionContext;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.project.Project;
import consulo.util.lang.Pair;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.Hint;
import org.intellij.terraform.config.model.ListType;
import org.intellij.terraform.config.model.MapType;
import org.intellij.terraform.config.model.Module;
import org.intellij.terraform.config.model.ObjectType;
import org.intellij.terraform.config.model.PropertyType;
import org.intellij.terraform.config.model.ReferenceHint;
import org.intellij.terraform.config.model.SetType;
import org.intellij.terraform.config.model.TupleType;
import org.intellij.terraform.config.model.Types;
import org.intellij.terraform.hcl.HCLElementTypes;
import org.intellij.terraform.hcl.HCLTokenTypes;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLPsiUtil;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hil.codeinsight.ReferenceCompletionHelper;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class ResourcePropertyInsertHandler implements InsertHandler<LookupElement> {
  public static final ResourcePropertyInsertHandler INSTANCE = new ResourcePropertyInsertHandler();

  private ResourcePropertyInsertHandler() {
  }

  @Override
  public void handleInsert(InsertionContext context, LookupElement item) {
    Editor editor = context.getEditor();
    Project project = context.getProject();
    // Add property name - done by default

    PsiElement element = context.getFile().findElementAt(context.getStartOffset());

    // Ensure not modifying existing property
    IElementType elementType = element != null && element.getNode() != null ? element.getNode().getElementType() : null;
    if (element instanceof HCLIdentifier || element instanceof HCLStringLiteral) {
      if (isNextIsEqual(element)) return;
    }
    else if (element != null && elementType != null && HCLTokenTypes.IDENTIFYING_LITERALS.contains(elementType)) {
      if (isNextIsEqual(element.getParent())) return;
    }

    // Add equals sign
    if (" =".indexOf(context.getCompletionChar()) >= 0) {
      context.setAddCompletionChar(false);
    }
    EditorModificationUtil.insertStringAtCaret(editor, " = ");

    // Add value placeholder: "" for string; 0 for int, "${}" for string with IL, etc
    Object obj = item.getObject();
    if (obj instanceof PropertyType propertyType) {
      HCLElement hclElement = PsiTreeUtil.getParentOfType(element, HCLElement.class);
      Module module = hclElement != null ? ExtensionsKt.getTerraformModule(hclElement) : null;
      Pair<String, Integer> pair = module != null ? getProposedValueFromModelAndHint(propertyType, module) : null;
      if (pair == null) {
        pair = getPlaceholderValue(propertyType.getType());
      }
      if (pair != null) {
        EditorModificationUtil.insertStringAtCaret(editor, pair.getFirst());
        EditorModificationUtil.moveCaretRelatively(editor, pair.getSecond());
      }
    }

    PsiDocumentManager.getInstance(project).commitDocument(editor.getDocument());
  }

  public @Nullable Pair<String, Integer> getPlaceholderValue(HclType type) {
    if (type == Types.String) return Pair.create("\"\"", -1);
    if (type instanceof MapType || type instanceof ObjectType) return Pair.create("{}", -1);
    if (type instanceof ListType || type instanceof SetType || type instanceof TupleType) return Pair.create("[]", -1);
    return null;
  }

  public @Nullable Pair<String, Integer> getProposedValueFromModelAndHint(PropertyType property, Module module) {
    Hint hint = property.getHint();
    if (hint instanceof ReferenceHint referenceHint) {
      List<Pair<String, Integer>> suggestions = new ArrayList<>();
      for (String fqn : referenceHint.getHint()) {
        List<Object> found = ReferenceCompletionHelper.findByFQNRef(fqn, module);
        if (found == null) continue;
        for (Object it : found) {
          // TODO: Enable or remove next two lines
          // is HCLBlock -> HCLQualifiedNameProvider.getQualifiedModelName(it)
          // is HCLProperty -> HCLQualifiedNameProvider.getQualifiedModelName(it)
          if (it instanceof String s) {
            suggestions.add(Pair.create(module.isHCL2Supported() ? s : "\"${" + s + "}\"", 0));
          }
        }
      }
      if (suggestions.size() == 1) {
        return suggestions.get(0);
      }
    }
    return null;
  }

  private static boolean isNextIsEqual(@Nullable PsiElement element) {
    if (element == null) return false;
    PsiElement next = HCLPsiUtil.getNextSiblingNonWhiteSpace(element);
    return next != null && next.getNode() != null && next.getNode().getElementType() == HCLElementTypes.EQUALS;
  }
}

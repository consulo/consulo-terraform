// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.refactoring;

import consulo.document.event.DocumentEvent;
import consulo.document.event.DocumentListener;
import consulo.language.editor.refactoring.localize.RefactoringLocalize;
import consulo.language.editor.ui.awt.EditorComboBoxEditor;
import consulo.language.editor.ui.awt.EditorComboBoxRenderer;
import consulo.language.editor.ui.awt.EditorTextField;
import consulo.language.editor.ui.awt.StringComboboxEditor;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.ex.awt.ComboBox;
import consulo.ui.ex.awt.DialogWrapper;
import consulo.ui.ex.awt.FormBuilder;
import org.intellij.terraform.config.TerraformFileType;
import org.intellij.terraform.hcl.psi.HCLElement;
import org.jspecify.annotations.Nullable;

import javax.swing.AbstractButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.event.KeyEvent;
import java.util.Collection;
import java.util.Collections;

public class VariableIntroduceDialog extends DialogWrapper {
  private final JPanel myContentPane;
  private final JLabel myNameLabel;
  private final ComboBox<String> myNameComboBox;
  private final JCheckBox myReplaceAll;

  private final Project myProject;
  private final int myOccurrencesCount;
  private final IntroduceValidator myValidator;
  private final @Nullable HCLElement myExpression;

  public VariableIntroduceDialog(final Project project,
                                 final LocalizeValue caption,
                                 IntroduceValidator validator,
                                 final IntroduceOperation operation) {
    super(project, true);
    myNameLabel = new JLabel();
    myNameLabel.setText(LocalizeValue.localizeTODO("Name:").get());
    myNameLabel.setDisplayedMnemonic(KeyEvent.VK_N);
    myNameComboBox = new ComboBox<>();
    myNameComboBox.setEditable(true);
    myNameComboBox.setLightWeightPopupEnabled(true);
    myReplaceAll = new JCheckBox();
    myReplaceAll.setSelected(false);
    loadButtonText(myReplaceAll, RefactoringLocalize.replaceAllOccurencesCheckbox().get());
    myContentPane = FormBuilder.createFormBuilder()
      .addLabeledComponent(myNameLabel, myNameComboBox)
      .addComponent(myReplaceAll)
      .addComponentFillVertically(new JPanel(), 0)
      .getPanel();

    myOccurrencesCount = operation.getOccurrences().size();
    myValidator = validator;
    myProject = project;
    myExpression = operation.getInitializer();
    Collection<String> suggestedNames = operation.getSuggestedNames();
    setUpNameComboBox(suggestedNames != null ? suggestedNames : Collections.emptyList());

    setTitle(caption);
    init();
    setupDialog();
    updateControls();
  }

  private static void loadButtonText(AbstractButton component, String text) {
    StringBuilder result = new StringBuilder();
    boolean haveMnemonic = false;
    char mnemonic = '\0';
    int mnemonicIndex = -1;
    for (int i = 0; i < text.length(); i++) {
      if (text.charAt(i) == '&') {
        i++;
        if (i == text.length()) break;
        if (!haveMnemonic && text.charAt(i) != '&') {
          haveMnemonic = true;
          mnemonic = text.charAt(i);
          mnemonicIndex = result.length();
        }
      }
      result.append(text.charAt(i));
    }
    component.setText(result.toString());
    if (haveMnemonic) {
      component.setMnemonic(mnemonic);
      component.setDisplayedMnemonicIndex(mnemonicIndex);
    }
  }

  @SuppressWarnings("unchecked")
  private void setUpNameComboBox(Collection<String> possibleNames) {
    final EditorComboBoxEditor comboEditor = new StringComboboxEditor(myProject, TerraformFileType.INSTANCE, myNameComboBox);

    myNameComboBox.setEditor(comboEditor);
    myNameComboBox.setRenderer(new EditorComboBoxRenderer(comboEditor));
    myNameComboBox.setEditable(true);
    myNameComboBox.setMaximumRowCount(8);

    myNameComboBox.addItemListener(e -> updateControls());
    ((EditorTextField)myNameComboBox.getEditor().getEditorComponent()).addDocumentListener(new DocumentListener() {
      @Override
      public void documentChanged(DocumentEvent event) {
        updateControls();
      }
    });

    for (String possibleName : possibleNames) {
      myNameComboBox.addItem(possibleName);
    }
  }

  private void setupDialog() {
    myReplaceAll.setMnemonic(KeyEvent.VK_A);
    myNameLabel.setLabelFor(myNameComboBox);

    // Replace occurrences check box setup
    if (myOccurrencesCount > 1) {
      myReplaceAll.setSelected(false);
      myReplaceAll.setEnabled(true);
      myReplaceAll.setText(HCLLocalize.introduceDialogsReplaceAllCheckboxTitle(myReplaceAll.getText(), myOccurrencesCount).get());
    }
    else {
      myReplaceAll.setSelected(false);
      myReplaceAll.setEnabled(false);
    }
  }

  @Override
  public @Nullable JComponent getPreferredFocusedComponent() {
    return myNameComboBox;
  }

  @Override
  protected JComponent createCenterPanel() {
    return myContentPane;
  }

  public @Nullable String getName() {
    final Object item = myNameComboBox.getEditor().getItem();
    if ((item instanceof String str) && !str.isEmpty()) {
      return str.trim();
    }
    return null;
  }

  public Project getProject() {
    return myProject;
  }

  public @Nullable HCLElement getExpression() {
    return myExpression;
  }

  public boolean doReplaceAllOccurrences() {
    return myReplaceAll.isSelected();
  }

  private void updateControls() {
    final String name = getName();
    boolean nameValid = myValidator.isNameValid(name, getProject());
    setErrorText(!nameValid ? HCLLocalize.refactoringIntroduceNameError() : LocalizeValue.empty());
    nameValid &= name != null && myExpression != null && myValidator.checkPossibleName(name, myExpression);
    setErrorText(!nameValid ? HCLLocalize.refactoringIntroduceVariableScopeError() : LocalizeValue.empty());
    setOKActionEnabled(nameValid);
  }
}

// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hil.refactoring;

import consulo.application.ui.wm.IdeFocusManager;
import consulo.document.event.DocumentEvent;
import consulo.document.event.DocumentListener;
import consulo.language.editor.refactoring.localize.RefactoringLocalize;
import consulo.language.editor.ui.awt.EditorComboBoxEditor;
import consulo.language.editor.ui.awt.EditorComboBoxRenderer;
import consulo.language.editor.ui.awt.EditorTextField;
import consulo.language.editor.ui.awt.StringComboboxEditor;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.ex.awt.ComboBox;
import consulo.ui.ex.awt.DialogWrapper;
import org.intellij.terraform.config.TerraformFileType;
import org.intellij.terraform.hil.psi.ILExpression;
import org.jspecify.annotations.Nullable;

import javax.swing.AbstractButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.Collection;

public class ILIntroduceDialog extends DialogWrapper {
  private final JPanel myContentPane;
  private final JLabel myNameLabel;
  private final ComboBox<String> myNameComboBox;
  private final JCheckBox myReplaceAll;

  private final Project myProject;
  private final int myOccurrencesCount;
  private final IntroduceValidator myValidator;
  private final @Nullable ILExpression myExpression;

  public ILIntroduceDialog(Project project,
                           String caption,
                           IntroduceValidator validator,
                           IntroduceOperation operation) {
    super(project, true);
    {
      // UI layout (replaces the GUI designer form):
      // row 0: "Name:" label + editable name combo box
      // row 1: "Replace all occurrences" check box
      // row 2: vertical filler
      myContentPane = new JPanel(new GridBagLayout());

      JPanel namePanel = new JPanel(new GridBagLayout());
      myNameLabel = new JLabel();
      myNameLabel.setText("<HTML><u>N</u>ame:");
      namePanel.add(myNameLabel, new GridBagConstraints(0, 0, 1, 1, 0, 0, GridBagConstraints.WEST, GridBagConstraints.NONE,
                                                        new Insets(0, 0, 0, 5), 0, 0));
      myNameComboBox = new ComboBox<>();
      myNameComboBox.setEditable(true);
      myNameComboBox.setLightWeightPopupEnabled(true);
      namePanel.add(myNameComboBox, new GridBagConstraints(1, 0, 1, 1, 1, 0, GridBagConstraints.WEST, GridBagConstraints.HORIZONTAL,
                                                           new Insets(0, 0, 0, 0), 0, 0));
      myContentPane.add(namePanel, new GridBagConstraints(0, 0, 1, 1, 1, 0, GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                          new Insets(0, 0, 0, 0), 0, 0));

      myReplaceAll = new JCheckBox();
      myReplaceAll.setSelected(false);
      loadButtonText(myReplaceAll, RefactoringLocalize.replaceAllOccurencesCheckbox().get());
      myContentPane.add(myReplaceAll, new GridBagConstraints(0, 1, 1, 1, 1, 0, GridBagConstraints.WEST, GridBagConstraints.NONE,
                                                             new Insets(4, 0, 0, 0), 0, 0));

      myContentPane.add(new JPanel(), new GridBagConstraints(0, 2, 1, 1, 1, 1, GridBagConstraints.CENTER, GridBagConstraints.VERTICAL,
                                                             new Insets(0, 0, 0, 0), 0, 0));
    }
    myOccurrencesCount = operation.getOccurrences().size();
    myValidator = validator;
    myProject = project;
    myExpression = operation.getInitializer();
    Collection<String> suggestedNames = operation.getSuggestedNames();
    setUpNameComboBox(suggestedNames != null ? suggestedNames : java.util.List.of());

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

    myContentPane.registerKeyboardAction(e -> IdeFocusManager.getGlobalInstance().doWhenFocusSettlesDown(
                                           () -> IdeFocusManager.getGlobalInstance().requestFocus(myNameComboBox, true)),
                                         KeyStroke.getKeyStroke(KeyEvent.VK_N, InputEvent.ALT_DOWN_MASK),
                                         JComponent.WHEN_IN_FOCUSED_WINDOW);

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
    if ((item instanceof String s) && !s.isEmpty()) {
      return s.trim();
    }
    return null;
  }

  public Project getProject() {
    return myProject;
  }

  public @Nullable ILExpression getExpression() {
    return myExpression;
  }

  public boolean doReplaceAllOccurrences() {
    return myReplaceAll.isSelected();
  }

  private void updateControls() {
    final String name = getName();
    boolean nameValid = myValidator.isNameValid(name, getProject());
    setErrorText(!nameValid ? HCLLocalize.refactoringIntroduceNameError().get() : null);
    nameValid &= name != null && myExpression != null && myValidator.checkPossibleName(name, myExpression);
    setErrorText(!nameValid ? HCLLocalize.refactoringIntroduceVariableScopeError().get() : null);
    setOKActionEnabled(nameValid);
  }
}

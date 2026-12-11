// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.hcl.formatter;

import consulo.colorScheme.EditorColorsScheme;
import consulo.codeEditor.EditorHighlighter;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.codeStyle.ui.setting.CodeStyleAbstractPanel;
import consulo.language.editor.highlight.HighlighterFactory;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.ex.awt.CollectionComboBoxModel;
import consulo.ui.ex.awt.ComboBox;
import consulo.ui.ex.awt.FormBuilder;
import consulo.ui.ex.awt.JBCheckBox;
import consulo.ui.ex.awt.UIUtil;
import consulo.virtualFileSystem.fileType.FileType;
import org.intellij.terraform.config.TerraformFileType;
import org.intellij.terraform.hcl.HCLParserDefinitionKt;
import org.intellij.terraform.hcl.HCLSyntaxHighlighter;
import org.jspecify.annotations.Nullable;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.util.Arrays;

public class HclCodeStyleOtherPanel extends CodeStyleAbstractPanel {
  private static final String ALIGNMENT_SAMPLE = """
    provider "aws" {
      region = "us-east-1"
    }

    resource "aws_instance" "example" {
      ami                    = "ami-0c55b159cbfafe1f0"
      instance_type          = "t2.micro"
      key_name               = aws_key_pair.deployer.key_name
      vpc_security_group_ids = [aws_security_group.allow_ssh.id]

      tags = {
        Name = "ExampleInstance"
      }
    }""";

  private final CollectionComboBoxModel<PropertyAlignment> alignmentComboBox =
    new CollectionComboBoxModel<>(Arrays.asList(PropertyAlignment.values()));
  private final CollectionComboBoxModel<LineCommenterPrefix> commentSymbolComboBox =
    new CollectionComboBoxModel<>(Arrays.asList(LineCommenterPrefix.values()));
  private final JBCheckBox reformatCheckBox;
  private final JBCheckBox importProviders;

  private final JPanel settingsPanel = new JPanel(new BorderLayout());

  public HclCodeStyleOtherPanel(CodeStyleSettings settings) {
    super(settings);

    importProviders = new JBCheckBox(HCLLocalize.codeStyleImportProviderAutomatically().get());
    importProviders.setToolTipText(HCLLocalize.codeStyleImportProviderHeader().get() + ": " + HCLLocalize.codeStyleImportProviderText().get());
    reformatCheckBox = new JBCheckBox(HCLLocalize.codeStyleRunTfFmtTitle().get());
    reformatCheckBox.setToolTipText(HCLLocalize.codeStyleRunTfFmtHeader().get() + ": " + HCLLocalize.codeStyleRunTfFmtComment().get());

    JPanel panel = FormBuilder.createFormBuilder()
      .addLabeledComponent(HCLLocalize.codeStyleAlignPropertiesTitle().get(), new ComboBox<>(alignmentComboBox))
      .addLabeledComponent(HCLLocalize.codeStyleLineCommenterCharacterTitle().get(), new ComboBox<>(commentSymbolComboBox))
      .addComponent(importProviders)
      .addComponent(reformatCheckBox)
      .getPanel();
    panel.setBorder(BorderFactory.createEmptyBorder(UIUtil.DEFAULT_VGAP, UIUtil.DEFAULT_HGAP, UIUtil.DEFAULT_VGAP, UIUtil.DEFAULT_HGAP));
    settingsPanel.add(panel, BorderLayout.WEST);

    JPanel previewPanel = new JPanel();
    installPreviewPanel(previewPanel);

    settingsPanel.add(previewPanel, BorderLayout.CENTER);
  }

  @Override
  protected int getRightMargin() {
    return 0;
  }

  @Override
  protected @Nullable EditorHighlighter createHighlighter(EditorColorsScheme scheme) {
    return HighlighterFactory.createHighlighter(new HCLSyntaxHighlighter(HCLParserDefinitionKt.createHclLexer()), scheme);
  }

  @Override
  protected FileType getFileType() {
    return TerraformFileType.INSTANCE;
  }

  @Override
  protected @Nullable String getPreviewText() {
    return ALIGNMENT_SAMPLE;
  }

  @Override
  public void apply(CodeStyleSettings settings) {
    HclCodeStyleSettings tfSettings = settings.getCustomSettings(HclCodeStyleSettings.class);

    PropertyAlignment alignment = alignmentComboBox.getSelected();
    tfSettings.PROPERTY_ALIGNMENT = alignment != null ? alignment : PropertyAlignment.ON_EQUALS;
    LineCommenterPrefix prefix = commentSymbolComboBox.getSelected();
    tfSettings.LINE_COMMENTER_CHARACTER = prefix != null ? prefix : LineCommenterPrefix.POUND_SIGN;
    tfSettings.RUN_TF_FMT_ON_REFORMAT = reformatCheckBox.isSelected();
    tfSettings.IMPORT_PROVIDERS_AUTOMATICALLY = importProviders.isSelected();
  }

  @Override
  public boolean isModified(CodeStyleSettings settings) {
    HclCodeStyleSettings tfSettings = settings.getCustomSettings(HclCodeStyleSettings.class);

    return reformatCheckBox.isSelected() != tfSettings.RUN_TF_FMT_ON_REFORMAT ||
           alignmentComboBox.getSelected() != tfSettings.PROPERTY_ALIGNMENT ||
           commentSymbolComboBox.getSelected() != tfSettings.LINE_COMMENTER_CHARACTER ||
           importProviders.isSelected() != tfSettings.IMPORT_PROVIDERS_AUTOMATICALLY;
  }

  @Override
  protected void resetImpl(CodeStyleSettings settings) {
    HclCodeStyleSettings tfSettings = settings.getCustomSettings(HclCodeStyleSettings.class);

    alignmentComboBox.setSelectedItem(tfSettings.PROPERTY_ALIGNMENT);
    commentSymbolComboBox.setSelectedItem(tfSettings.LINE_COMMENTER_CHARACTER);
    reformatCheckBox.setSelected(tfSettings.RUN_TF_FMT_ON_REFORMAT);
    importProviders.setSelected(tfSettings.IMPORT_PROVIDERS_AUTOMATICALLY);
  }

  @Override
  public JPanel getPanel() {
    return settingsPanel;
  }
}

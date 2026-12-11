// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.runtime;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.application.dumb.DumbAware;
import consulo.execution.RunManager;
import consulo.execution.RunnerAndConfigurationSettings;
import consulo.execution.lineMarker.RunLineMarkerContributor;
import consulo.language.Language;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.platform.base.icon.PlatformIconGroup;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.ex.action.ActionManager;
import consulo.ui.ex.action.AnAction;
import consulo.ui.ex.action.AnSeparator;
import consulo.ui.ex.action.DefaultActionGroup;
import consulo.ui.ex.action.IdeActions;
import consulo.ui.image.Image;
import consulo.ui.image.ImageEffects;
import consulo.virtualFileSystem.VirtualFile;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.actions.TfInitActionKt;
import org.intellij.terraform.config.util.TfExecutorUtilKt;
import org.intellij.terraform.hcl.HCLLanguage;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.install.TfToolType;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

@ExtensionImpl
public class TfRunLineMarkerContributor extends RunLineMarkerContributor implements DumbAware {
  @Override
  @RequiredReadAction
  public @Nullable Info getInfo(PsiElement leaf) {
    PsiFile psiFile = leaf.getContainingFile();
    if (psiFile == null || !UtilKt.isTfOrTofuPsiFile(psiFile)) {
      return null;
    }

    PsiElement identifier = leaf.getParent();
    if (identifier == null) return null;
    if (!(identifier.getParent() instanceof HCLBlock block)) return null;

    PsiElement firstHCLBlock = null;
    for (PsiElement child : psiFile.getChildren()) {
      if (child instanceof HCLBlock) {
        firstHCLBlock = child;
        break;
      }
    }
    if (firstHCLBlock == null) return null;
    if (block != firstHCLBlock) {
      return null;
    }
    if (block.getNameIdentifier() != identifier) {
      return null;
    }

    VirtualFile virtualFile = psiFile.getVirtualFile();
    if (virtualFile == null) return null;
    TfToolType toolType = TfExecutorUtilKt.getApplicableToolType(virtualFile);

    Image icon;
    Function<PsiElement, String> tooltipProvider;
    if (TfInitActionKt.isInitRequired(leaf.getProject(), virtualFile)) {
      icon = ImageEffects.layered(PlatformIconGroup.actionsExecute(), PlatformIconGroup.generalWarningdecorator());
      tooltipProvider = element -> HCLLocalize.notInitializedInspectionErrorMessage().get();
    }
    else {
      icon = PlatformIconGroup.actionsExecute();
      tooltipProvider = element -> HCLLocalize.terraformRunText(toolType.getDisplayName()).get();
    }

    return new Info(icon, tooltipProvider, computeActions(block, toolType));
  }

  @RequiredReadAction
  private AnAction[] computeActions(HCLBlock block, TfToolType toolType) {
    Project project = block.getProject();
    AnAction[] templateActions = getRunTemplateActions(toolType);
    RootModulePath rootModule = TfRunBaseConfigAction.getRootModule(block);

    Set<String> templateConfigNames = new HashSet<>();
    for (AnAction action : templateActions) {
      if (action instanceof TfRunBaseConfigAction configAction) {
        templateConfigNames.add(configAction.getConfigurationName(rootModule).get());
      }
    }
    RunManager runManager = RunManager.getInstance(project);
    List<RunnerAndConfigurationSettings> existingConfigs = new ArrayList<>();
    for (RunnerAndConfigurationSettings it : runManager.getAllSettings()) {
      if (it.getConfiguration() instanceof TfToolsRunConfigurationBase configuration &&
          rootModule.getPath().equals(configuration.getWorkingDirectory()) &&
          !templateConfigNames.contains(configuration.getName())) {
        existingConfigs.add(it);
      }
    }

    List<AnAction> actions = new ArrayList<>(List.of(templateActions));
    for (RunnerAndConfigurationSettings config : existingConfigs) {
      actions.add(new TfRunExistingConfigAction(config));
    }

    actions.add(AnSeparator.getInstance());
    actions.add(ActionManager.getInstance().getAction(IdeActions.ACTION_EDIT_RUN_CONFIGURATIONS));

    return actions.toArray(AnAction.EMPTY_ARRAY);
  }

  private AnAction[] getRunTemplateActions(TfToolType toolType) {
    ActionManager actionManager = ActionManager.getInstance();
    TfToolConfigurationTypeBase configurationType = TfToolConfigurationTypeBaseKt.tfRunConfigurationType(toolType);
    if (configurationType == null) return AnAction.EMPTY_ARRAY;
    if (!(actionManager.getAction(configurationType.getActionGroupId()) instanceof DefaultActionGroup group)) {
      return AnAction.EMPTY_ARRAY;
    }
    return group.getChildren(null, actionManager);
  }

  @Override
  public Language getLanguage() {
    return HCLLanguage.INSTANCE;
  }
}

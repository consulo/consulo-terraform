// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.runtime;

import consulo.ui.ex.action.AnActionWithSyncUpdate;
import consulo.annotation.access.RequiredReadAction;
import consulo.application.dumb.DumbAware;
import consulo.execution.ProgramRunnerUtil;
import consulo.execution.RunManager;
import consulo.execution.RunnerAndConfigurationSettings;
import consulo.execution.configuration.ConfigurationFactory;
import consulo.execution.executor.DefaultRunExecutor;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiFileSystemItem;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.ex.action.AnAction;
import consulo.ui.ex.action.AnActionEvent;
import consulo.virtualFileSystem.VirtualFile;
import org.intellij.terraform.UtilKt;
import org.intellij.terraform.config.model.ExtensionsKt;
import org.intellij.terraform.config.util.TfExecutorUtilKt;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.install.TfToolType;
import org.jspecify.annotations.Nullable;

public abstract class TfRunBaseConfigAction extends AnAction implements DumbAware, AnActionWithSyncUpdate {

  public abstract TfCommand getCommand();

  private TfToolType toolType = TfToolType.TERRAFORM;

  @Override
  @RequiredUIAccess
  public void update(AnActionEvent e) {
    Project project = e.getData(Project.KEY);
    PsiFile psiFile = e.getData(PsiFile.KEY);

    HCLBlock hclBlock = psiFile != null ? findFirstBlock(psiFile) : null;
    e.getPresentation().setEnabledAndVisible(project != null && UtilKt.isTfOrTofuPsiFile(psiFile) && hclBlock != null);

    if (hclBlock != null && psiFile != null) {
      e.getPresentation().setText(getConfigurationName(getRootModule(hclBlock)));
      VirtualFile virtualFile = psiFile.getVirtualFile();
      if (virtualFile != null) {
        toolType = TfExecutorUtilKt.getApplicableToolType(virtualFile);
      }
    }
  }

  @Override
  @RequiredUIAccess
  public void actionPerformed(AnActionEvent e) {
    Project project = e.getData(Project.KEY);
    if (project == null) return;
    PsiFile psiFile = e.getData(PsiFile.KEY);
    if (psiFile == null) return;

    if (!UtilKt.isTfOrTofuPsiFile(psiFile)) return;
    HCLBlock hclBlock = findFirstBlock(psiFile);
    if (hclBlock == null) return;

    RootModulePath rootModule = getRootModule(hclBlock);
    LocalizeValue configurationName = getConfigurationName(rootModule);

    RunManager runManager = RunManager.getInstance(project);
    TfToolConfigurationTypeBase configurationType = TfToolConfigurationTypeBaseKt.tfRunConfigurationType(toolType);
    if (configurationType == null) return;
    RunnerAndConfigurationSettings existingConfiguration = null;
    for (RunnerAndConfigurationSettings it : runManager.getAllSettings()) {
      TfToolsRunConfigurationBase configuration = it.getConfiguration() instanceof TfToolsRunConfigurationBase c ? c : null;
      if (it.getType() == configurationType && configurationName.get().equals(it.getName()) &&
          configuration != null && rootModule.getPath().equals(configuration.getWorkingDirectory())) {
        existingConfiguration = it;
        break;
      }
    }
    RunnerAndConfigurationSettings settings = existingConfiguration != null
                                              ? existingConfiguration
                                              : createAndConfigureSettings(runManager, configurationName.get(), rootModule.getPath(), configurationType);

    runManager.setSelectedConfiguration(settings);
    ProgramRunnerUtil.executeConfiguration(settings, DefaultRunExecutor.getRunExecutorInstance());
  }

  private RunnerAndConfigurationSettings createAndConfigureSettings(RunManager runManager,
                                                                    String suggestName,
                                                                    String modulePath,
                                                                    TfToolConfigurationTypeBase configurationType) {
    String configurationName = runManager.suggestUniqueName(suggestName, configurationType);
    RunnerAndConfigurationSettings settings = runManager.createRunConfiguration(configurationName, getConfigurationFactory(configurationType));

    settings.setTemporary(true);
    if (settings.getConfiguration() instanceof TfToolsRunConfigurationBase configuration) {
      configuration.setWorkingDirectory(modulePath);
    }

    runManager.addConfiguration(settings);
    return settings;
  }

  public LocalizeValue getConfigurationName(RootModulePath rootModule) {
    return LocalizeValue.join(" ", getCommand().getNameSuffix(), LocalizeValue.of(rootModule.getName()));
  }

  private ConfigurationFactory getConfigurationFactory(TfToolConfigurationTypeBase configurationType) {
    return switch (getCommand()) {
      case INIT -> configurationType.getInitFactory();
      case VALIDATE -> configurationType.getValidateFactory();
      case PLAN -> configurationType.getPlanFactory();
      case APPLY -> configurationType.getApplyFactory();
      case DESTROY -> configurationType.getDestroyFactory();
      default -> configurationType.getBaseFactory();
    };
  }

  private static @Nullable HCLBlock findFirstBlock(PsiFile psiFile) {
    for (PsiElement child : psiFile.getChildren()) {
      if (child instanceof HCLBlock block) return block;
    }
    return null;
  }

  @RequiredReadAction
  public static RootModulePath getRootModule(HCLBlock block) {
    PsiFileSystemItem moduleRoot = ExtensionsKt.getTerraformModule(block).getModuleRoot();

    VirtualFile virtualFile = moduleRoot.getVirtualFile();
    if (moduleRoot.isDirectory() && virtualFile != null) {
      return new RootModulePath(virtualFile.getPath(), virtualFile.getName());
    }
    else {
      Project project = block.getProject();
      String basePath = project.getBasePath();
      return new RootModulePath(basePath != null ? basePath : "", project.getName());
    }
  }
}

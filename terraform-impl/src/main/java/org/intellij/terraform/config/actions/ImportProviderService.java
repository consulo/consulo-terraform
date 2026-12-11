// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.actions;

import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import consulo.application.Application;
import consulo.application.ReadAction;
import consulo.codeEditor.Editor;
import consulo.codeEditor.EditorPopupHelper;
import consulo.language.editor.WriteCommandAction;
import consulo.language.psi.PsiFile;
import consulo.language.psi.SmartPointerManager;
import consulo.language.psi.SmartPsiElementPointer;
import consulo.platform.Platform;
import consulo.project.Project;
import consulo.terraform.localize.HCLLocalize;
import consulo.ui.NotificationType;
import consulo.ui.ex.RelativePoint;
import consulo.ui.ex.popup.Balloon;
import consulo.ui.ex.popup.JBPopupFactory;
import consulo.ui.ex.popup.ListPopup;
import consulo.util.lang.StringUtil;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.intellij.terraform.config.codeinsight.TfInsertHandlerService;
import org.intellij.terraform.config.codeinsight.TfModelHelper;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.HclTypeModelKt;
import org.intellij.terraform.config.model.ProviderType;
import org.intellij.terraform.config.model.TfTypeModel;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.UtilKt;

import javax.swing.event.HyperlinkEvent;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

@Singleton
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
public class ImportProviderService {
  private final Project myProject;

  @Inject
  public ImportProviderService(Project project) {
    myProject = project;
  }

  private void showResourceSelectionPopup(String title, List<BlockType> possibleTypes, Editor editor, SmartPsiElementPointer<PsiFile> filePointer) {
    ListPopup popup = JBPopupFactory.getInstance().createListPopup(new SelectUnknownResourceStep(title, possibleTypes, filePointer));
    EditorPopupHelper.getInstance().showPopupInBestPositionFor(editor, popup);
  }

  private void showProvidersNotFoundBalloon(String message, Editor editor) {
    JBPopupFactory.getInstance()
      .createHtmlTextBalloonBuilder(message, NotificationType.WARNING, e -> {
        if (e.getEventType() == HyperlinkEvent.EventType.ACTIVATED) {
          if (e.getURL() != null) {
            Platform.current().openInBrowser(e.getURL());
          }
        }
      })
      .setHideOnLinkClick(true)
      .setHideOnClickOutside(true)
      .setFadeoutTime(AddProviderActionKt.FADEOUT_TIME_MILLIS)
      .createBalloon()
      .show(RelativePoint.from(EditorPopupHelper.getInstance().guessBestPopupLocation(editor)), Balloon.Position.below);
  }

  public void scheduleAddProvider(Editor editor, SmartPsiElementPointer<HCLBlock> blockPointer) {
    Application application = Application.get();
    application.executeOnPooledThread(() -> {
      List<BlockType> possibleTypes = ReadAction.compute(() -> TfModelHelper.getAllTypesForBlockByIdentifier(blockPointer));
      if (possibleTypes.isEmpty()) {
        String message = ReadAction.compute(() -> {
          HCLBlock block = blockPointer.getElement();
          if (block == null) {
            return null;
          }
          String type = Objects.requireNonNullElse(UtilKt.getNameElementUnquoted(block, 0), "");
          String identifier = Objects.requireNonNullElse(UtilKt.getNameElementUnquoted(block, 1), "");
          return HCLLocalize.popupContentCouldNotFindBundledProviderFor(type, identifier, TfTypeModel.getResourcePrefix(identifier)).get();
        });
        if (message == null) {
          return;
        }
        application.invokeLater(() -> showProvidersNotFoundBalloon(message, editor));
      }
      else {
        @Nullable SmartPsiElementPointer<PsiFile> filePointer = ReadAction.<@Nullable SmartPsiElementPointer<PsiFile>, RuntimeException>compute(() -> {
          HCLBlock block = blockPointer.getElement();
          return block != null ? SmartPointerManager.createPointer(Objects.requireNonNull(block.getContainingFile())) : null;
        });
        if (filePointer == null) {
          return;
        }
        if (possibleTypes.size() == 1) {
          addRequiredProvider(possibleTypes.get(0), filePointer);
        }
        else {
          application.invokeLater(() -> {
            String title = HCLLocalize.terraformAddProviderDialogTitle(StringUtil.capitalize(possibleTypes.get(0).getName())).get();
            showResourceSelectionPopup(title, possibleTypes, editor, filePointer);
          });
        }
      }
    });
  }

  public void addSelectedProvider(BlockType blockType, SmartPsiElementPointer<PsiFile> filePointer) {
    Application.get().executeOnPooledThread(() -> addRequiredProvider(blockType, filePointer));
  }

  private void addRequiredProvider(BlockType blockType, SmartPsiElementPointer<PsiFile> filePointer) {
    Application.get().invokeLater(() -> {
      PsiFile file = filePointer.getElement();
      if (file == null) {
        return;
      }
      Project project = file.getProject();
      String commandName = HCLLocalize.terraformAddProviderDialogTitle(blockType.getLiteral()).get();

      HCLBlock terraformBlock = TfTypeModel.getTerraformBlockInModule(file);
      WriteCommandAction.writeCommandAction(project).withName(commandName).run(() -> {
        ProviderType provider = HclTypeModelKt.getProviderForBlockType(blockType);
        if (provider != null) {
          TfInsertHandlerService.getInstance(project).addRequiredProvidersBlockToConfig(provider, terraformBlock, file);
        }
      });
    });
  }

  public static ImportProviderService getInstance(Project project) {
    return project.getInstance(ImportProviderService.class);
  }
}

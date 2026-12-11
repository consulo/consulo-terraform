/*
 * Copyright 2013-2026 consulo.io
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.intellij.terraform;

import com.intellij.terraform.template.TftplFileType;
import consulo.annotation.component.ExtensionImpl;
import consulo.virtualFileSystem.fileType.FileNameMatcher;
import consulo.virtualFileSystem.fileType.FileNameMatcherFactory;
import consulo.virtualFileSystem.fileType.FileType;
import consulo.virtualFileSystem.fileType.FileTypeConsumer;
import consulo.virtualFileSystem.fileType.FileTypeFactory;
import org.intellij.terraform.config.TerraformFileType;
import org.intellij.terraform.hcl.HclFileType;
import org.intellij.terraform.opentofu.OpenTofuFileType;
import org.intellij.terraform.stack.component.TfComponentFileType;
import org.intellij.terraform.stack.deployment.TfDeployFileType;
import org.intellij.terraform.terragrunt.TerragruntFileType;
import org.intellij.terraform.test.TfTestFileType;

/**
 * All file types of the plugin with their extensions and file name patterns.
 * The file name patterns (Terragrunt, Terraform Stack and Test files) win over the {@code hcl} extension of the HCL file type.
 */
@ExtensionImpl
public class TfFileTypeFactory extends FileTypeFactory {
  @Override
  public void createFileTypes(FileTypeConsumer consumer) {
    consumer.consume(HclFileType.INSTANCE, "hcl;nomad");
    consumer.consume(TerraformFileType.INSTANCE, "tf;tfvars");
    consumer.consume(OpenTofuFileType.INSTANCE, "tofu");

    consumePatterns(consumer, TerragruntFileType.INSTANCE, "root.hcl", "*.root.hcl", "*terragrunt.hcl", "*terragrunt.*.hcl");
    consumePatterns(consumer, TfComponentFileType.INSTANCE, "*.tfcomponent.hcl");
    consumePatterns(consumer, TfDeployFileType.INSTANCE, "*.tfdeploy.hcl");
    consumePatterns(consumer, TfTestFileType.INSTANCE, "*.tftest.hcl", "*.tfmock.hcl");

    consumer.consume(TftplFileType.INSTANCE, "tfpl;tftpl");
  }

  private static void consumePatterns(FileTypeConsumer consumer, FileType fileType, String... patterns) {
    FileNameMatcherFactory factory = FileNameMatcherFactory.getInstance();
    FileNameMatcher[] matchers = new FileNameMatcher[patterns.length];
    for (int i = 0; i < patterns.length; i++) {
      matchers[i] = factory.createMatcher(patterns[i]);
    }
    consumer.consume(fileType, matchers);
  }
}

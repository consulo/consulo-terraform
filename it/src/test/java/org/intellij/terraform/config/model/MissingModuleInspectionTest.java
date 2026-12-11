// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import org.intellij.terraform.config.inspection.HclBlockMissingPropertyInspection;
import org.intellij.terraform.config.inspection.TfMissingModuleInspection;
import org.intellij.terraform.install.TfToolType;
import org.intellij.terraform.it.TfItTestUtil;
import org.intellij.terraform.runtime.TfProjectSettings;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(HeadlessProjectExtension.class)
public class MissingModuleInspectionTest {
  private static void setUp(CodeInsightTestFixture fixture) {
    TfProjectSettings.getInstance(fixture.getProject()).setToolPath(TfToolType.TERRAFORM.getBinaryName());
  }

  @Test
  public void setOfModules(CodeInsightTestFixture fixture) throws Exception {
    setUp(fixture);
    TfItTestUtil.enableInspections(fixture, TfMissingModuleInspection.class);
    // Renamed to `dot_terraform` to satisfy the `no excludes under source roots` smoke test requirement
    TfItTestUtil.copyDirectoryToProject(fixture, "terraform/inspections/missing_module/dot-terraform", "src/.terraform");
    TfItTestUtil.configureAndCheck(fixture, "main.tf", """
      module "registry_short" {
        source = "terraform-aws-modules/vpc/aws"
      }

      module "registry_short_module" {
        source = "terraform-aws-modules/vpc/aws///modules/vpc-endpoints"
      }

      module "registry_full" {
        source = "registry.terraform.io/terraform-aws-modules/vpc/aws"
      }

      module "registry_full_module" {
        source = "registry.terraform.io/terraform-aws-modules/vpc/aws///modules/vpc-endpoints"
      }

      module "github_https" {
        source = "github.com/terraform-aws-modules/terraform-aws-vpc"
      }

      module "github_https_ref_branch" {
        source = "github.com/terraform-aws-modules/terraform-aws-vpc?ref=master"
      }

      module "github_https_ref_tag" {
        source = "github.com/terraform-aws-modules/terraform-aws-vpc?ref=v3.14.2"
      }

      module "github_https_ref_hash" {
        source = "github.com/terraform-aws-modules/terraform-aws-vpc?ref=c3fd1566df23cc4a2d3447b1964956964b9830a3"
      }

      module "github_https_ref_branch_module" {
        source = "github.com/terraform-aws-modules/terraform-aws-vpc///modules/vpc-endpoints?ref=master"
      }

      module "github_https_ref_tag_module" {
        source = "github.com/terraform-aws-modules/terraform-aws-vpc///modules/vpc-endpoints?ref=v3.14.2"
      }

      module "github_https_ref_hash_module" {
        source = "github.com/terraform-aws-modules/terraform-aws-vpc///modules/vpc-endpoints?ref=c3fd1566df23cc4a2d3447b1964956964b9830a3"
      }

      module "github_git" {
        source = "git@github.com:terraform-aws-modules/terraform-aws-vpc.git"
      }

      module "github_git_module" {
        source = "git@github.com:terraform-aws-modules/terraform-aws-vpc.git///modules/vpc-endpoints"
      }

      module "github_git_ref_branch" {
        source = "git@github.com:terraform-aws-modules/terraform-aws-vpc.git?ref=master"
      }

      module "github_git_ref_tag" {
        source = "git@github.com:terraform-aws-modules/terraform-aws-vpc.git?ref=v3.14.2"
      }

      module "github_git_ref_hash" {
        source = "git@github.com:terraform-aws-modules/terraform-aws-vpc.git?ref=c3fd1566df23cc4a2d3447b1964956964b9830a3"
      }

      module "github_git_ref_branch_module" {
        source = "git@github.com:terraform-aws-modules/terraform-aws-vpc.git///modules/vpc-endpoints?ref=master"
      }

      module "github_git_ref_tag_module" {
        source = "git@github.com:terraform-aws-modules/terraform-aws-vpc.git///modules/vpc-endpoints?ref=v3.14.2"
      }

      module "github_git_ref_hash_module" {
        source = "git@github.com:terraform-aws-modules/terraform-aws-vpc.git///modules/vpc-endpoints?ref=c3fd1566df23cc4a2d3447b1964956964b9830a3"
      }

      module "bitbucket" {
        source = "bitbucket.org/hashicorp/tf-test-git"
      }

      module "bitbucket_ref_branch" {
        source = "bitbucket.org/hashicorp/tf-test-git?ref=master"
      }

      module "bitbucket_ref_hash" {
        source = "bitbucket.org/hashicorp/tf-test-git?ref=9077dc1fa372aaeda1b2580eabf5627669be1e9b"
      }

      module "generic_git_https" {
        source = "git::https://github.com/terraform-aws-modules/terraform-aws-vpc.git"
      }

      module "generic_git_https_ref_branch" {
        source = "git::https://github.com/terraform-aws-modules/terraform-aws-vpc.git?ref=master"
      }

      module "generic_git_https_ref_tag" {
        source = "git::https://github.com/terraform-aws-modules/terraform-aws-vpc.git?ref=v3.14.2"
      }

      module "generic_git_https_ref_hash" {
        source = "git::https://github.com/terraform-aws-modules/terraform-aws-vpc.git?ref=c3fd1566df23cc4a2d3447b1964956964b9830a3"
      }

      module "generic_git_https_ref_branch_module" {
        source = "git::https://github.com/terraform-aws-modules/terraform-aws-vpc.git///modules/vpc-endpoints?ref=master"
      }

      module "generic_git_https_ref_tag_module" {
        source = "git::https://github.com/terraform-aws-modules/terraform-aws-vpc.git///modules/vpc-endpoints?ref=v3.14.2"
      }

      module "generic_git_https_ref_hash_module" {
        source = "git::https://github.com/terraform-aws-modules/terraform-aws-vpc.git///modules/vpc-endpoints?ref=c3fd1566df23cc4a2d3447b1964956964b9830a3"
      }

      module "generic_git_ssh" {
        source = "git::ssh://git@github.com/terraform-aws-modules/terraform-aws-vpc.git"
      }

      module "generic_git_ssh_ref" {
        source = "git::ssh://git@github.com/terraform-aws-modules/terraform-aws-vpc.git?ref=v3.14.2"
      }

      module "generic_git_ssh_module" {
        source = "git::ssh://git@github.com/terraform-aws-modules/terraform-aws-vpc.git///modules/vpc-endpoints"
      }

      module "generic_git_ssh_ref_module" {
        source = "git::ssh://git@github.com/terraform-aws-modules/terraform-aws-vpc.git///modules/vpc-endpoints?ref=v3.14.2"
      }

      <warning descr="Cannot locate module locally: Could not find module directory in `src/.terraform/modules`">module "unresolved" {
        source = "git::ssh://git@github.com/not-found"
      }</warning>


      """);
  }

  @Test
  public void testDynamicSourceFromVariableAndLocalInTf(CodeInsightTestFixture fixture) throws Exception {
    setUp(fixture);
    TfItTestUtil.enableInspections(fixture, TfMissingModuleInspection.class);
    fixture.addFileToProject("src/common_modules/pattern/eks/main.tf", "");
    TfItTestUtil.configureAndCheck(fixture, "main.tf", """
      variable "root" {\s
        type        = string
        description = "The path to the Terraform lib directory"
        default     = "./common_modules"  \s
      }

      locals { sub = "pattern" }

      module "eks" {
        source = "${var.root}/${local.sub}/eks"
      }
      """);
  }

  @Test
  public void testDynamicSourceFromVariableInTofu(CodeInsightTestFixture fixture) throws Exception {
    setUp(fixture);
    TfItTestUtil.enableInspections(fixture, TfMissingModuleInspection.class);
    fixture.addFileToProject("src/common_modules/main.tofu", "");
    TfItTestUtil.configureAndCheck(fixture, "main.tofu", """
      variable "root" { default = "./common_modules" }

      module "common" {
        source = var.root
      }
      """);
  }

  @Test
  public void testUnresolvableDynamicSourceInTf(CodeInsightTestFixture fixture) throws Exception {
    setUp(fixture);
    TfItTestUtil.enableInspections(fixture, TfMissingModuleInspection.class);
    TfItTestUtil.configureAndCheck(fixture, "main.tf", """
      variable "some_var" { }

      <warning descr="Cannot locate module locally: Cannot get module source value">module "eks" {
        source = "${var.test_var}/eks"
      }</warning>
      """);
  }

  @Test
  public void testMissingPropertyWithDynamicSourceInTofu(CodeInsightTestFixture fixture) throws Exception {
    setUp(fixture);
    TfItTestUtil.enableInspections(fixture, TfMissingModuleInspection.class, HclBlockMissingPropertyInspection.class);

    fixture.addFileToProject("src/common_modules/sub_dir/main.tofu", "variable \"test_var\" {}");
    TfItTestUtil.configureAndCheck(fixture, "main.tofu", """
      locals { default_path = "./common_modules/sub_dir"}

      module <warning descr="Missing required properties: test_var">"eks"</warning> {
        source = local.default_path
      }
      """);
  }

  @Test
  public void testPreventStackOverflowInTofu(CodeInsightTestFixture fixture) throws Exception {
    setUp(fixture);
    TfItTestUtil.enableInspections(fixture, TfMissingModuleInspection.class);
    TfItTestUtil.configureAndCheck(fixture, "main.tofu", """
      locals {
        module_source = local.module_source
      }

      <warning descr="Cannot locate module locally: Cannot get module source value">module "test" {
        source = local.module_source
        variable = "test"
      }</warning>
      """);
  }
}

// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ModuleDetectionTest {
  @Test
  public void registrySame() {
    assertAccepts("hashicorp/consul/aws", "hashicorp/consul/aws");
    assertAccepts("/hashicorp/consul/aws", "hashicorp/consul/aws");
    assertAccepts("hashicorp/consul/aws", "/hashicorp/consul/aws");
    assertAccepts("/hashicorp/consul/aws", "/hashicorp/consul/aws");
    assertAccepts("/hashicorp/consul/aws", "/hashicorp/consul/aws");
  }

  @Test
  public void testLongSourceMatch() {
    assertAccepts("registry.terraform.io/terraform-aws-modules/vpc/aws///modules/vpc-endpoints", "registry.terraform.io/terraform-aws-modules/vpc/aws///modules/vpc-endpoints");
  }

  @Test
  public void registryMatches() {
    assertAccepts("registry.terraform.io/hashicorp/consul/aws", "hashicorp/consul/aws");
  }

  @Test
  @Disabled("We need to figure out why we cannot support custom registries")
  public void notPublicRegistry() {
    assertNotAccepts("my.registry.io/hashicorp/consul/aws", "hashicorp/consul/aws");
  }

  @Test
  public void gitSshMatch() {
    assertAccepts("git::ssh://git@github.com/terraform-community-modules/tf_aws_elasticsearch.git?ref=v1.1.0", "git@github.com:terraform-community-modules/tf_aws_elasticsearch.git?ref=v1.1.0");
  }

  @Test
  public void gitSshNoMatchWithoutRev() {
    assertNotAccepts("git::ssh://git@github.com/terraform-community-modules/tf_aws_elasticsearch.git?ref=v1.1.0", "git@github.com:terraform-community-modules/tf_aws_elasticsearch.git");
  }

  @Test
  public void gitHttpMatch() {
    assertAccepts("git::https://github.com/terraform-community-modules/tf_aws_bastion_s3_keys.git", "github.com/terraform-community-modules/tf_aws_bastion_s3_keys");
  }

  @Test
  public void gitGitWithDirs() {
    assertAccepts("git::ssh://git@gitserver.com/mygroup/myrepo.git//myfolder?ref=myBranch", "git@gitserver.com/mygroup/myrepo.git//myfolder?ref=myBranch");
  }

  @Test
  public void gitGitWithMisplacedDir() {
    assertAccepts("git::ssh://git@github.com/MyRepo/my-project.git?ref=v1.3.0//infrastructure/modules/vpc", "git@github.com:MyRepo/my-project.git//infrastructure/modules/vpc?ref=v1.3.0");
  }

  @Test
  public void gitGitWithQAfterSlashes() {
    assertAccepts("git::ssh://git@github.com/terraform-aws-modules/terraform-aws-vpc.git//?ref=v3.14.2", "git@github.com:terraform-aws-modules/terraform-aws-vpc.git?ref=v3.14.2");
  }

  @Test
  public void gitGitWithMisplacedDirWithScheme() {
    assertAccepts("git::https://github.mycompany.com/project/terraform-modules?ref=v23.5.0&e=//my-sub-dir", "git::https://github.mycompany.com/project/terraform-modules//my-sub-dir?ref=v23.5.0&e=");
  }

  @Test
  public void gitGitWithSlashInRef() {
    assertAccepts("git::https://github.mycompany.com/project/terraform-modules?ref=some-module%2F1.0.0&mode=1//my-sub-dir", "git::https://github.mycompany.com/project/terraform-modules//my-sub-dir?mode=1&ref=some-module/1.0.0");
  }

  @Test
  public void gitGitWithSlashInRefBothEncoded() {
    assertAccepts("git::https://github.mycompany.com/project/terraform-modules?ref=some-module%2F1.0.0&mode=1//my-sub-dir", "git::https://github.mycompany.com/project/terraform-modules//my-sub-dir?mode=1&ref=some-module%2F1.0.0");
  }

  @Test
  public void gitGitSshWithMisplacedDirWithScheme() {
    assertAccepts("git::ssh://git@github.com/mycompany/terraform-aws-ecs.git?ref=v0.33.2//modules/ecs-service", "git::git@github.com:mycompany/terraform-aws-ecs.git//modules/ecs-service?ref=v0.33.2");
  }

  private static void assertAccepts(String fromJson, String given) {
    assertTrue(ModuleDetectionUtil.sourceMatch(fromJson, given), "descriptor '" + fromJson + "' should accept '" + given + "'");
  }

  private static void assertNotAccepts(String fromJson, String given) {
    assertFalse(ModuleDetectionUtil.sourceMatch(fromJson, given), "descriptor '" + fromJson + "' should not accept '" + given + "'");
  }
}

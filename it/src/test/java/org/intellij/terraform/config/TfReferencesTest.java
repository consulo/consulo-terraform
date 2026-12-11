// Copyright 2000-2025 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config;

import consulo.application.ReadAction;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.language.editor.inspection.InspectionTool;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiMultiReference;
import consulo.language.psi.PsiPolyVariantReference;
import consulo.language.psi.PsiReference;
import consulo.language.psi.ResolveResult;
import consulo.language.psi.util.PsiTreeUtil;
import org.intellij.terraform.config.inspection.TfIncorrectVariableTypeInspection;
import org.intellij.terraform.config.patterns.TfPsiPatterns;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.HCLIdentifier;
import org.intellij.terraform.hcl.psi.HCLObject;
import org.intellij.terraform.hcl.psi.HCLProperty;
import org.intellij.terraform.hcl.psi.HCLStringLiteral;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.intellij.terraform.hil.inspection.HILUnknownResourceTypeInspection;
import org.intellij.terraform.hil.inspection.HILUnresolvedReferenceInspection;
import org.intellij.terraform.it.TfItTestUtil;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The completion parts are not ported: consulo-it has no CompletionService.
 */
@ExtendWith(HeadlessProjectExtension.class)
public class TfReferencesTest {
  private static final String NO_COMPLETION = "consulo-it has no completion (CompletionService lives in consulo.ide.impl)";

  @Test
  public void forEachOnObject(CodeInsightTestFixture fixture) throws Exception {
    configure(fixture, """
      locals {
        virtual_machines = [
          {
            ip_address = "10.0.0.1"
            name       = "vm-1"
          },
          {
            ip_address = "10.0.0.1"
            name       = "vm-2"
          }
        ]
      }

      resource "example" "example" {
        for_each = {
        for index, vm in local.virtual_machines :
        vm.name => vm
        }
        name       = each.value.name
        ip_address = each.value.ip_<caret>address
      }
      """);
    assertResolvedNames(fixture.getReferenceAtCaretPositionWithAssertion(), "ip_address", "ip_address");
  }

  @Test
  public void forEachOnObjectNonRecursive(CodeInsightTestFixture fixture) throws Exception {
    TfItTestUtil.enableInspections(fixture, HILUnresolvedReferenceInspection.class);
    configure(fixture, """
      locals {
        vm = [
          {
            ip_address = "10.0.0.1"
            name       = "vm-1"
          },
          {
            ip_address = "10.0.0.1"
            name       = "vm-2"
          }
        ]
      }

      resource "example" "example" {
        for_each = {
        for index, vm in local.vm :
        vm.name => vm
        }
        name       = each.value.name
        ip_address = each.value.ip_<caret>address
      }
      """);
    assertResolvedNames(fixture.getReferenceAtCaretPositionWithAssertion(), "ip_address", "ip_address");
    TfItTestUtil.checkHighlighting(fixture);
  }

  @Test
  public void checkSoeInResolve(CodeInsightTestFixture fixture) throws Exception {
    TfItTestUtil.enableInspections(fixture, HILUnresolvedReferenceInspection.class);
    TfItTestUtil.configureAndCheck(fixture, "main.tf", """
      locals {
        myprop = toset(
         [for elem in var.my_var.elem : elem.field]
        )
        another = var.<error descr="Unresolved reference unresolved">unresolved</error>
      }

      variable "my_var" {
        type = object({
          elem = list(object({
            field = string
          }))
        })
      }
      """);
  }

  @Test
  public void checkSoeInForNamesakes(CodeInsightTestFixture fixture) throws Exception {
    TfItTestUtil.enableInspections(fixture, HILUnresolvedReferenceInspection.class);
    TfItTestUtil.configureAndCheck(fixture, "main.tf", """
      locals {s = {}}
      result = [for s in local.s.<error descr="Unresolved reference unresolved">unresolved</error> : s]
      """);
  }

  private static String asAssertString(PsiElement element) {
    if (element instanceof HCLProperty property) {
      return property.getName();
    }
    return element == null ? null : element.toString();
  }

  private static void assertResolvedNames(PsiReference ref, String... names) {
    List<String> strings = ReadAction.compute(() -> {
      List<String> result = new ArrayList<>();
      if (ref instanceof PsiMultiReference multiReference) {
        for (PsiReference reference : multiReference.getReferences()) {
          PsiElement resolved = reference.resolve();
          if (!reference.isSoft()) {
            assertNotNull(resolved, "reference " + reference + " should be resolved");
          }
          result.add(asAssertString(resolved));
        }
      }
      else if (ref instanceof PsiPolyVariantReference polyVariantReference) {
        for (ResolveResult resolveResult : polyVariantReference.multiResolve(false)) {
          result.add(((HCLProperty)resolveResult.getElement()).getName());
        }
      }
      else {
        result.add(asAssertString(ref.resolve()));
      }
      return result;
    });
    assertEquals(Arrays.asList(names), strings);
  }

  @Test
  public void forEachOnInst(CodeInsightTestFixture fixture) throws Exception {
    configure(fixture, """
      locals {
        insts = {
          aa = 1
          bb = 2
          cc = 3
        }
      }

      resource "aws_instance" "example" {
        for_each = local.insts
        ami = each.value.a<caret>a
      }
      """);
    assertResolvedNames(fixture.getReferenceAtCaretPositionWithAssertion(), "aa");
  }

  @Test
  public void forEachNestedProperty(CodeInsightTestFixture fixture) throws Exception {
    PsiFile file = configure(fixture, """
      resource "aws_instance" "resource-name-test0" {
        for_each = {"vm1" = { type = "t2.micro", ami = "ami-052efd3df9dad4825", name = "resource-terraform-test0" }}
        ami           = each.value.ami
        instance_type = each.value.type
        tags = {
          Name = each.value.name
        }
      }
      """);

    assertResolvedNames(TfItTestUtil.findReferenceByText(file, "each.value.ami", -1), "ami");
    assertResolvedNames(TfItTestUtil.findReferenceByText(file, "each.value.type", -1), "type");
    assertResolvedNames(TfItTestUtil.findReferenceByText(file, "each.value.name", -1), "name");
  }

  @Test
  public void forGenerator(CodeInsightTestFixture fixture) throws Exception {
    configure(fixture, """
      locals {     \s
          bar = [
              for i in range(0,1):
              {
                  name: "value",
              }
          ]
      }

      output "server" {
          value = local.bar[*].na<caret>me\s
      }
      """);
    assertResolvedNames(fixture.getReferenceAtCaretPositionWithAssertion(), "name");
  }

  @Test
  public void forGeneratorWithArrow(CodeInsightTestFixture fixture) throws Exception {
    PsiFile file = configure(fixture, """
      resource "aws_route53_record" "example" {
        for_each = {
        for dvo in aws_acm_certificate.example.domain_validation_options : dvo.domain_name => {
          name   = dvo.resource_record_name
          record = dvo.resource_record_value
          type   = dvo.resource_record_type
        }
        }

        allow_overwrite = true
        name            = each.value.name
        records         = [each.value.record]
        ttl             = 60
        type            = each.value.type
        zone_id         = data.aws_route53_zone.example.zone_id
      }
      """);

    assertResolvedNames(TfItTestUtil.findReferenceByText(file, "each.value.name", -1), "name");
    assertResolvedNames(TfItTestUtil.findReferenceByText(file, "each.value.record", -1), "record");
    assertResolvedNames(TfItTestUtil.findReferenceByText(file, "each.value.type", -1), "type");
  }

  @Test
  public void nestedLoopsResolve(CodeInsightTestFixture fixture) throws Exception {
    PsiFile file = terraformFIle(fixture, """
      for user in local.users : [
                  {
                    name : user.username
                    els : [for p in user.innerarr : p.name1]
                  }
                ]""");

    assertResolvedNames(TfItTestUtil.findReferenceByText(file, "user.username", -1), "username");
    assertResolvedNames(TfItTestUtil.findReferenceByText(file, "user.innerarr", -1), "innerarr");
    assertResolvedNames(TfItTestUtil.findReferenceByText(file, "p.name1", -1), "name1");
  }

  @Test
  @Disabled(NO_COMPLETION)
  public void loopVariableCompletion() {
  }

  @Test
  @Disabled(NO_COMPLETION)
  public void loopVariableSelectCompletion() {
  }

  @Test
  @Disabled(NO_COMPLETION)
  public void nonLoopVariableSelectCompletion() {
  }

  @Test
  @Disabled(NO_COMPLETION)
  public void loopVariableNestedCompletion() {
  }

  @Test
  @Disabled(NO_COMPLETION)
  public void loopVariableNestedSelectCompletion() {
  }

  private static PsiFile terraformFIle(CodeInsightTestFixture fixture, String loop) throws Exception {
    return configure(fixture, """
      locals {
        users = {
          aa : {
            username = "aaa"
            innerarr = {
              key1 : {
                name1 = 1
                name2 = 2
              }
            }
          }
        }
      }

      locals {
        policies = [
          %s
        ]
      }
      """.formatted(loop));
  }

  @Test
  public void forItemString(CodeInsightTestFixture fixture) throws Exception {
    TfItTestUtil.enableInspections(fixture, HILUnknownResourceTypeInspection.class);
    PsiFile file = TfItTestUtil.configureAndCheck(fixture, "main.tf", """
      locals {
        object_items = [
          {
            aa = "1"
            b = "2"
          },
          {
            aa = "3"
            b = "4"
          }
        ]
        as_list_non_string = [
        for item in local.object_items : item.aa
        ]
        as_map = {
        for item in local.object_items : "key-${item.aa}" => "value-${item.b}"\s
        }
        as_list = [
        for item in local.object_items : "just-${item.aa}-and-unresolved${<warning descr="Unknown resource type">unresolved</warning>.aa}"
        ]

        list_items = [["a"], ["b"], ["c"]]
        as_list2 = [
        for item in local.list_items : "text-${item[0]}"
        ]
      }
      """);
    List<PsiReference> references = TfItTestUtil.findAllReferencesByText(file, "item.aa", -1);
    assertEquals(3, references.size());
    for (PsiReference psiReference : references) {
      assertResolvedNames(psiReference, "aa", "aa");
    }
  }

  @Test
  @Disabled(NO_COMPLETION)
  public void forItemStringCompletion() {
  }

  /**
   * The completion part is not ported.
   */
  @Test
  public void listOfObjectTypeVariableForEach(CodeInsightTestFixture fixture) throws Exception {
    TfItTestUtil.enableInspections(fixture, HILUnknownResourceTypeInspection.class, HILUnresolvedReferenceInspection.class);
    PsiFile file = TfItTestUtil.configureAndCheck(fixture, "main.tf", """
      variable "my_var" {
        type = list(
          object({
            f1 = string,
            f2 = string,
            f3 = string,
            f4 = string,
          })
        )
        default = []
      }

      resource "usage" "example" {
        for_each = {for each in var.my_var : each.<caret>f1 => each}
        u1 = each.value.f2
      }
      """);

    assertResolvedNames(TfItTestUtil.findReferenceByText(file, "each.f1", -1), "f1", null);
    assertResolvedNames(TfItTestUtil.findReferenceByText(file, "each.value.f2", -1), "f2");
  }

  /**
   * The completion part is not ported.
   */
  @Test
  public void reassignedInputVariable(CodeInsightTestFixture fixture) throws Exception {
    TfItTestUtil.enableInspections(fixture, HILUnknownResourceTypeInspection.class, HILUnresolvedReferenceInspection.class);
    PsiFile file = TfItTestUtil.configureAndCheck(fixture, "main.tf", """
      variable "input_variable" {
        type = object({
          attribute_one = string
          attribute_two = string
          attribute_three = string
        })
      }

      locals {
         local_variable = var.input_variable
      }

      resource "my_resource" "example" {
         argument_key = local.local_variable.<caret>attribute_one
      }
      """);

    assertResolvedNames(TfItTestUtil.findReferenceByText(file, "local_variable.attribute_one", -1), "attribute_one");
  }

  /**
   * The completion part is not ported.
   */
  @Test
  public void nestedTypesCompletion(CodeInsightTestFixture fixture) throws Exception {
    TfItTestUtil.enableInspections(fixture, HILUnknownResourceTypeInspection.class, HILUnresolvedReferenceInspection.class);
    PsiFile file = TfItTestUtil.configureAndCheck(fixture, "main.tf", """
      variable "context" {
        type = object({
          env     = string
          service = object({
            name      = string
            role_name = string
          })
        })
      }

      output "service_name" {
        value = var.context.service.<caret>name
      }
      """);

    assertResolvedNames(TfItTestUtil.findReferenceByText(file, "service.name", -1), "name");
  }

  @Test
  public void variableTypesSOE(CodeInsightTestFixture fixture) throws Exception {
    TfItTestUtil.enableInspections(fixture, TfIncorrectVariableTypeInspection.class);
    TfItTestUtil.configureAndCheck(fixture, "main.tf", """
      variable "input_variable" {
        type = list(object({
          attribute_one   = string
          attribute_two   = string
          attribute_three = string
        }))

        default = <warning>{
          attribute_one   = "test"
          attribute_two   = var.input_variable
          attribute_three = "test3"
        }</warning>

      }

      locals {
        local_variable = var.input_variable.attribute_two
      }
      """);
  }

  @Test
  public void testResolveResourceFromOtherModuleInImportBlock(CodeInsightTestFixture fixture) throws Exception {
    noInspections(fixture);
    fixture.addFileToProject("src/submodule/sub.tf", """
      resource "MyType" "MyName" {}
      """);
    TfItTestUtil.configureAndCheck(fixture, "main.tf", """
      import {
        id = "terraform"
        to = module.submodule.MyType.My<caret>Name
      }

      module "submodule" {
        source = "./submodule"
      }
      """);
    PsiElement targetResource = resolveIdentifierAtCaret(fixture);
    HCLBlock block = assertInstanceOf(HCLBlock.class, targetResource);
    assertEquals("MyName", ReadAction.compute(block::getName));
    assertEquals("sub.tf", ReadAction.compute(() -> block.getContainingFile().getName()));
  }

  @Test
  public void testResolveOutputBlock(CodeInsightTestFixture fixture) throws Exception {
    TfItTestUtil.enableInspections(fixture, HILUnknownResourceTypeInspection.class, HILUnresolvedReferenceInspection.class);
    PsiFile file = TfItTestUtil.configureAndCheck(fixture, "main.tf", """
      output "output_structure" {
        value = {
          name = "aws_lambda_function.function.function_name"
          arn = "aws_lambda_function.function.arn"

          nested_field = {
            field1 = false
            field2 = "some_string"
          }
        }
      }

      module "foo" {
        source = "./"
      }

      resource "test_instance" "x" {
        some_attribute = module.foo.output_structure.<caret>arn
      }
      """);

    assertResolvedNames(TfItTestUtil.findReferenceByText(file, "output_structure.arn", -1), "arn");
    // the completion part is not ported
  }

  @Test
  public void testResolveResourceFromMovedBlock(CodeInsightTestFixture fixture) throws Exception {
    noInspections(fixture);
    fixture.addFileToProject("src/modules/compute/main.tf", """
      resource "aws_instance" "example1" { }

      resource "aws_instance" "example" { }
      """);
    TfItTestUtil.configureAndCheck(fixture, "main.tf", """
      module "ec2_instance" {
        source         = "./modules/compute"
        security_group = module.web_security_group.security_group_id
        public_subnets = module.vpc.public_subnets
      }

      moved {
        from = aws_instance.example
        to = module.ec2_instance.aws_instance.example<caret>1
      }
      """);

    PsiElement targetResource = resolveIdentifierAtCaret(fixture);
    HCLBlock block = assertInstanceOf(HCLBlock.class, targetResource);
    assertEquals("example1", ReadAction.compute(block::getName));
    assertEquals("main.tf", ReadAction.compute(() -> block.getContainingFile().getName()));
  }

  @Test
  public void testResolveActionBlock(CodeInsightTestFixture fixture) throws Exception {
    TfItTestUtil.enableInspections(fixture, HILUnresolvedReferenceInspection.class);
    TfItTestUtil.configureAndCheck(fixture, "main.tf", """
      resource "terraform_data" "test" {
        lifecycle {
          action_trigger {
            events  = [after_create]
            actions = [action.local_command.bash_<caret>example]
          }
        }
      }
      action "local_command" "bash_example" { }
      """);

    PsiElement targetAction = resolveIdentifierAtCaret(fixture);
    HCLBlock block = assertInstanceOf(HCLBlock.class, targetAction);
    assertEquals("local_command", ReadAction.compute(() -> UtilKt.getNameElementUnquoted(block, 1)));
    assertEquals("bash_example", ReadAction.compute(block::getName));
  }

  @Test
  public void testResolveKeyOfProperty(CodeInsightTestFixture fixture) throws Exception {
    PsiFile file = configure(fixture, """
      locals {
        dev  = "dev"
        test = "test"

        ips = {
          (local.dev) = "127.0.0.2"
          "${local.test}" = "127.0.0.3"
        }
      }
      """);

    assertResolvedNames(TfItTestUtil.findReferenceByText(file, "local.dev", -1), "dev");
    assertResolvedNames(TfItTestUtil.findReferenceByText(file, "local.test", -1), "test");
  }

  @Test
  public void testResolveRequiredProperty(CodeInsightTestFixture fixture) throws Exception {
    noInspections(fixture);
    TfItTestUtil.configureAndCheck(fixture, "main.tf", """
      terraform {
        required_providers {
          aws = {
            source  = "hashicorp/aws"
            version = "~> 5.0"
          }
          azurerm = {
            source  = "hashicorp/azurerm"
            version = "~> 3.0"
          }
        }
      }

      provider "aws<caret>" {
        region  = "us-east-1"
        profile = "default"
      }
      provider "azurerm" {
        features {}
      }
      """);

    PsiReference requiredPropertyReference = fixture.getReferenceAtCaretPosition();
    assertNotNull(requiredPropertyReference);

    PsiElement resolved = ReadAction.compute(requiredPropertyReference::resolve);
    HCLProperty requiredProvider = assertInstanceOf(HCLProperty.class, resolved);
    assertEquals("aws", ReadAction.compute(requiredProvider::getName));

    HCLBlock requiredProviderBlock = ReadAction.compute(() -> PsiTreeUtil.getParentOfType(requiredProvider, HCLBlock.class));
    assertTrue(ReadAction.compute(() -> TfPsiPatterns.TfRequiredProvidersBlock.accepts(requiredProviderBlock)));
  }

  @Test
  public void testResolveAliasedProviderInResource(CodeInsightTestFixture fixture) throws Exception {
    TfItTestUtil.enableInspections(fixture, HILUnresolvedReferenceInspection.class);
    TfItTestUtil.configureAndCheck(fixture, "main.tf", """
      provider "aws" { }

      provider "aws" {
        alias = "global_region"
      }

      resource "aws_eks_addon" "test" {
        provider = aws.global_<caret>region
      }
      """);

    assertAliasedProvider(fixture, "global_region");
  }

  @Test
  public void testResolveAliasedProviderInModule(CodeInsightTestFixture fixture) throws Exception {
    TfItTestUtil.enableInspections(fixture, HILUnresolvedReferenceInspection.class);
    fixture.addFileToProject("src/example/dir/providers.tf", "provider \"aws\" { alias = \"global\" }");
    TfItTestUtil.configureAndCheck(fixture, "main.tf", """
      provider "aws" { }

      provider "aws" {
        alias = "usw3"
      }

      module "example" {
        source    = "./example/dir"
        providers = {
          aws.global = aws.usw<caret>3
        }
      }
      """);

    assertAliasedProvider(fixture, "usw3");
  }

  private static void assertAliasedProvider(CodeInsightTestFixture fixture, String alias) {
    PsiReference reference = fixture.getReferenceAtCaretPosition();
    assertNotNull(reference, "Expected a reference on the aliased provider");

    PsiElement resolved = ReadAction.compute(reference::resolve);
    HCLBlock providerBlock = assertInstanceOf(HCLBlock.class, resolved);
    ReadAction.run(() -> {
      assertEquals("provider", UtilKt.getNameElementUnquoted(providerBlock, 0));
      assertEquals("aws", UtilKt.getNameElementUnquoted(providerBlock, 1));
      HCLObject object = providerBlock.getObject();
      HCLProperty aliasProperty = object == null ? null : object.findProperty("alias");
      PsiElement value = aliasProperty == null ? null : aliasProperty.getValue();
      assertEquals(alias, value instanceof HCLStringLiteral literal ? literal.getValue() : null);
    });
  }

  @Test
  public void testResolveModuleProviderToConfigurationAlias(CodeInsightTestFixture fixture) throws Exception {
    TfItTestUtil.enableInspections(fixture, HILUnresolvedReferenceInspection.class);
    fixture.addFileToProject("src/example/dir/providers.tf", """
      terraform {
        required_providers {
          aws = {
            source                = "hashicorp/aws"
            configuration_aliases = [aws.east_region]
          }
        }
      }
      """);
    TfItTestUtil.configureAndCheck(fixture, "main.tf", """
      provider "aws" {}

      module "example" {
        source    = "./example/dir"
        providers = {
          aws.east<caret>_region = aws
        }
      }
      """);

    PsiReference reference = fixture.getReferenceAtCaretPosition();
    assertNotNull(reference, "Expected a reference on the aliased provider key");

    PsiElement resolved = ReadAction.compute(reference::resolve);
    assertNotNull(resolved, "'aws.east_region' should resolve to the child module's configuration_aliases entry");
    assertEquals("aws.east_region", ReadAction.compute(resolved::getText));
  }

  private static PsiElement resolveIdentifierAtCaret(CodeInsightTestFixture fixture) {
    int offset = fixture.getExpectedHighlightingData().getCaretOffset();
    return ReadAction.compute(() -> {
      HCLIdentifier identifier = PsiTreeUtil.getParentOfType(fixture.getFile().findElementAt(offset), HCLIdentifier.class);
      PsiReference reference = identifier == null ? null : identifier.getReference();
      return reference == null ? null : reference.resolve();
    });
  }

  private static PsiFile configure(CodeInsightTestFixture fixture, String text) throws Exception {
    return fixture.configureByText("main.tf", text);
  }

  /**
   * No inspection is enabled by default in the original tests.
   */
  static void noInspections(CodeInsightTestFixture fixture) {
    TfItTestUtil.enableInspections(fixture, List.<Class<? extends InspectionTool>>of());
  }
}

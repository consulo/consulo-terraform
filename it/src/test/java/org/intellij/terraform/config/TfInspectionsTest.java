// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config;

import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import org.intellij.terraform.config.inspection.HCLBlockConflictingPropertiesInspection;
import org.intellij.terraform.config.inspection.HCLLiteralValidnessInspection;
import org.intellij.terraform.config.inspection.HclBlockMissingPropertyInspection;
import org.intellij.terraform.config.inspection.HclBlockNameValidnessInspection;
import org.intellij.terraform.config.inspection.HclDuplicatedPropertyInspection;
import org.intellij.terraform.config.inspection.TfDuplicatedOutputInspection;
import org.intellij.terraform.config.inspection.TfDuplicatedProviderInspection;
import org.intellij.terraform.config.inspection.TfDuplicatedVariableInspection;
import org.intellij.terraform.config.inspection.TfIncorrectVariableTypeInspection;
import org.intellij.terraform.config.inspection.TfNoInterpolationsAllowedInspection;
import org.intellij.terraform.config.inspection.TfUnknownBlockTypeInspection;
import org.intellij.terraform.config.inspection.TfUnknownPropertyInspection;
import org.intellij.terraform.config.inspection.TfUnknownResourceInspection;
import org.intellij.terraform.config.inspection.TfUnusedElementsInspection;
import org.intellij.terraform.config.inspection.TfVARSIncorrectElementInspection;
import org.intellij.terraform.hil.inspection.HILConvertToHCLInspection;
import org.intellij.terraform.hil.inspection.HILMissingSelfInContextInspection;
import org.intellij.terraform.hil.inspection.HILOperationTypesMismatchInspection;
import org.intellij.terraform.hil.inspection.HILUnknownResourceTypeInspection;
import org.intellij.terraform.hil.inspection.HILUnresolvedReferenceInspection;
import org.intellij.terraform.it.TfItTestUtil;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(HeadlessProjectExtension.class)
public class TfInspectionsTest extends TfInspectionFixtureTestCase {
  /**
   * The test data has no model of its own: the problems depend on the provider schemas (aws, azurerm, google...)
   * bundled with the original plugin; the port bundles only the functions/backends/provisioners model.
   */
  static final String NO_PROVIDER_SCHEMAS = "depends on the bundled provider schemas (aws, azurerm, google, vault...), not bundled";
  private static final String NO_SPELLCHECKER = "the spellchecker (Grazie) is not available";

  @Override
  protected String getBasePath() {
    return "terraform/inspections/";
  }

  @Test
  @Disabled(NO_PROVIDER_SCHEMAS)
  public void testResourcePropertyReferences(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "resource_property_reference", HILUnresolvedReferenceInspection.class);
  }

  @Test
  public void testMappingVariableReference(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "mapping_variable_reference", HILUnresolvedReferenceInspection.class);
  }

  @Test
  public void testWeirdBlockComputedPropertyReference(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "weird_block_computed_property_reference", HILUnresolvedReferenceInspection.class);
  }

  @Test
  public void testUnresolvedVariable(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "unresolved_variable", HILUnresolvedReferenceInspection.class);
  }

  @Test
  @Disabled(NO_PROVIDER_SCHEMAS)
  public void testResolveForVariables(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "resolve_for_variables", HILUnresolvedReferenceInspection.class);
  }

  @Test
  @Disabled(NO_PROVIDER_SCHEMAS)
  public void testResolveDynamicVariables(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "resolve_dynamic_variables", HILUnresolvedReferenceInspection.class);
  }

  @Test
  public void testResolveVariables(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "resolve_variables", HILUnresolvedReferenceInspection.class);
  }

  @Test
  public void testResolveProvider(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "resolve_provider", HILUnresolvedReferenceInspection.class);
  }

  @Test
  public void testModuleComplexOutputReferences(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "module_complex_output_references", HILUnresolvedReferenceInspection.class);
  }

  @Test
  @Disabled(NO_PROVIDER_SCHEMAS)
  public void testSelfReferences(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "self_references", HILUnresolvedReferenceInspection.class);
  }

  @Test
  @Disabled(NO_PROVIDER_SCHEMAS)
  public void testSelfReferenceInPostCondition(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "self_reference_in_post_condition", HILUnresolvedReferenceInspection.class);
  }

  @Test
  public void testComplexPropertyKeys(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "complex_property_keys", HILUnresolvedReferenceInspection.class);
  }

  @Test
  @Disabled(NO_PROVIDER_SCHEMAS)
  public void testKnownBlockNameFromModel(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "unknown_block_name", TfUnknownBlockTypeInspection.class);
  }

  @Test
  @Disabled(NO_PROVIDER_SCHEMAS)
  public void testUnknownPropertyInResource(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "unknown_property_in_resource", TfUnknownPropertyInspection.class);
  }

  // Test for issue #198
  @Test
  public void testNoUnknownBlocksForNomad(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "no_unknown_blocks_for_nomad", TfUnknownBlockTypeInspection.class);
  }

  @Test
  public void testIncorrectTFVARS(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "incorrect_tfvars", TfVARSIncorrectElementInspection.class);
  }

  @Test
  public void testIncorrectVariableType(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "incorrect_variable_type", TfIncorrectVariableTypeInspection.class);
  }

  @Test
  public void testMapOfAnyVariableType(CodeInsightTestFixture fixture) throws Exception {
    TfItTestUtil.enableInspections(fixture, TfIncorrectVariableTypeInspection.class);
    TfItTestUtil.configureAndCheck(fixture, "a.tf", """
      variable "foo" {
        type = map(any)
        default = {
          "bar" = "a-string"
          "baz" = 10
          "qux" = true
        }
      }
      """);
  }

  @Test
  public void testDuplicatedProvider(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "duplicated_provider", TfDuplicatedProviderInspection.class);
  }

  @Test
  public void testDuplicatedOutput(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "duplicated_output", TfDuplicatedOutputInspection.class);
  }

  @Test
  public void testDuplicatedVariable(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "duplicated_variable", TfDuplicatedVariableInspection.class);
  }

  @Test
  public void testDuplicatedBlockProperty(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "duplicated_block_property", HclDuplicatedPropertyInspection.class);
  }

  @Test
  public void testInterpolationsInWrongPlaces(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "interpolations_in_wrong_places", TfNoInterpolationsAllowedInspection.class);
  }

  @Test
  @Disabled(NO_PROVIDER_SCHEMAS)
  public void testMissingBlockProperty(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "missing_properties", HclBlockMissingPropertyInspection.class);
  }

  @Test
  public void testMissingPropertyConflictsWith(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "missing_property_conflicts_with", HclBlockMissingPropertyInspection.class);
  }

  // ignored, because no "Conflicts" medatada is provided in recent updates
  @Test
  @Disabled("ignored in the original: no \"Conflicts\" metadata is provided in recent updates")
  public void _testConflictingBlockProperty(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "conflicting_properties", HCLBlockConflictingPropertiesInspection.class);
  }

  @Test
  public void testMissingSelfInContext(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "reference_to_self", HILMissingSelfInContextInspection.class);
  }

  @Test
  public void testInterpolationBinaryExpressionsTypesCheck(CodeInsightTestFixture fixture) throws Exception {
    TfItTestUtil.enableInspections(fixture, HILOperationTypesMismatchInspection.class);
    TfItTestUtil.configureAndCheck(fixture, "test.tf",
                                   TfItTestUtil.loadText(getBasePath() + "interpolation_operations_types/src/test.tf"));
    TfItTestUtil.configureAndCheck(fixture, "ternary.tf",
                                   TfItTestUtil.loadText(getBasePath() + "interpolation_operations_types/src/ternary.tf"));
  }

  @Test
  public void testConvertHILToHCL(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "convert_hil_to_hcl", HILConvertToHCLInspection.class);
  }

  @Test
  public void testNoConvertHILToHCL(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "no_convert_hil_to_hcl", HILConvertToHCLInspection.class);
  }

  @Test
  @Disabled(NO_SPELLCHECKER)
  public void testSpellchecking() {
  }

  @Test
  @Disabled(NO_SPELLCHECKER)
  public void testSpellcheckingInDependsOn() {
  }

  @Test
  @Disabled(NO_SPELLCHECKER)
  public void testSpellcheckingInHashesProperty() {
  }

  @Test
  @Disabled(NO_SPELLCHECKER)
  public void testSpellcheckingForBlockIdentifiers() {
  }

  @Test
  public void testUnknownResourceType(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "unknown_resource_type", HILUnknownResourceTypeInspection.class);
  }

  @Test
  public void testDoubleQuotedStringLiteral(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "double_quoted_string_literal", HCLLiteralValidnessInspection.class);
  }

  @Test
  public void testStringLiteral(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "check_string_literal", HCLLiteralValidnessInspection.class);
  }

  @Test
  @Disabled(NO_PROVIDER_SCHEMAS)
  public void testUnknownResource(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "unknown_resource", TfUnknownResourceInspection.class);
  }

  @Test
  @Disabled(NO_PROVIDER_SCHEMAS)
  public void testGoogleAndGoogleBetaResources(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "google_beta_resource", TfUnknownResourceInspection.class);
  }

  @Test
  public void testUnusedVariableAndLocals(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "unused_elements", TfUnusedElementsInspection.class);
  }

  @Test
  public void testHclBlockWithEmptyName(CodeInsightTestFixture fixture) throws Exception {
    doTest(fixture, "hcl_block_with_empty_name", HclBlockNameValidnessInspection.class);
  }
}

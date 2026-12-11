// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.opentofu.model;

import consulo.terraform.localize.HCLLocalize;
import org.intellij.terraform.config.Constants;
import org.intellij.terraform.config.model.BlockType;
import org.intellij.terraform.config.model.HclType;
import org.intellij.terraform.config.model.Hint;
import org.intellij.terraform.config.model.PropertyOrBlockType;
import org.intellij.terraform.config.model.PropertyType;
import org.intellij.terraform.config.model.ReferenceHint;
import org.intellij.terraform.config.model.SimpleValueHint;
import org.intellij.terraform.config.model.TfTypeModelKt;
import org.intellij.terraform.config.model.Types;
import org.intellij.terraform.hcl.psi.HCLBlock;
import org.intellij.terraform.hcl.psi.UtilKt;
import org.intellij.terraform.opentofu.OpenTofuConstants;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class OpenTofuTypeModelKt {
  private OpenTofuTypeModelKt() {
  }

  // BlockType(literal, args, properties = ...)
  static BlockType block(String literal, int args, List<PropertyOrBlockType> properties) {
    return new BlockType(literal, args, null, null, true, false, false, null, null, null, TfTypeModelKt.toMap(properties));
  }

  // PropertyType(name, type, hint = ..., description = ..., required = ...)
  private static PropertyType property(String name, HclType type, @Nullable Hint hint, @Nullable String description, boolean required) {
    return new PropertyType(name, type, hint, true, description, null, true, required, false, false, null, null, false);
  }

  //<editor-fold desc="Encryption providers">
  private static final BlockType abstractProviderInstance = block(OpenTofuConstants.TOFU_KEY_PROVIDER, 0, List.of());

  private static String[] keyLengthHints() {
    String[] result = new String[32];
    for (int i = 0; i < 32; i++) {
      result[i] = String.valueOf(32 - i);
    }
    return result;
  }

  public static final AbstractEncryptionProvider Pbkdf2Provider = new AbstractEncryptionProvider("pbkdf2", List.of(
    property("passphrase", Types.String, null, HCLLocalize.opentofuKey_providerPbkdf2PassphraseDescription().get(), true),
    property("key_length", Types.Number, new SimpleValueHint(keyLengthHints()),
             HCLLocalize.opentofuKey_providerPbkdf2Key_lengthDescription(1, 32).get(), false),
    property("iterations", Types.Number, null, HCLLocalize.opentofuKey_providerPbkdf2IterationsDescription().get(), false),
    property("salt_length", Types.Number, null, HCLLocalize.opentofuKey_providerPbkdf2Salt_lengthDescription().get(), false),
    property("hash_function", Types.String, new SimpleValueHint("sha256", "sha512"),
             HCLLocalize.opentofuKey_providerPbkdf2Hash_functionDescription().get(), false)
  ), abstractProviderInstance);

  public static final AbstractEncryptionProvider AwsKmsProvider = new AbstractEncryptionProvider("aws_kms", List.of(
    property("kms_key_id", Types.String, null, HCLLocalize.opentofuKey_providerAws_kmsKms_key_idDescription().get(), true),
    property("key_spec", Types.String, new SimpleValueHint("SYMMETRIC_DEFAULT",
                                                           "HMAC_224", "HMAC_256", "HMAC_384", "HMAC_512",
                                                           "RSA_2048", "RSA_3072", "RSA_4096",
                                                           "ECC_NIST_P256", "ECC_NIST_P384", "ECC_NIST_P521", "ECC_SECG_P256K1",
                                                           "SM2"), HCLLocalize.opentofuKey_providerAws_kmsKey_specDescription().get(), true),
    property("region", Types.String, null, null, true)
  ), abstractProviderInstance);

  public static final AbstractEncryptionProvider GcpKmsProvider = new AbstractEncryptionProvider("gcp_kms", List.of(
    property("kms_encryption_key", Types.String, null, HCLLocalize.opentofuKey_providerGcp_kmsKms_encryption_keyDescription().get(), true),
    property("key_length", Types.Number, null, HCLLocalize.opentofuKey_providerGcp_kmsKey_lengthDescription(1, 1024).get(), true)
  ), abstractProviderInstance);

  public static final Map<String, AbstractEncryptionProvider> encryptionKeyProviders = associateBy(List.of(AwsKmsProvider, GcpKmsProvider, Pbkdf2Provider));
  //</editor-fold>

  //<editor-fold desc="Encryption Methods">
  public static final BlockType AbstractEncryptionMethodInstance = block(OpenTofuConstants.TOFU_ENCRYPTION_METHOD_BLOCK, 2, List.of());

  public static final AbstractEncryptionMethod UnencryptedMethod = new AbstractEncryptionMethod("unencrypted", List.of(), AbstractEncryptionMethodInstance);

  public static final AbstractEncryptionMethod AesGcmMethod = new AbstractEncryptionMethod("aes_gcm",
                                                                                           List.of(
                                                                                             property("keys", Types.String, new ReferenceHint("key_provider.#name"), null, true)
                                                                                           ),
                                                                                           AbstractEncryptionMethodInstance);

  public static final Map<String, AbstractEncryptionMethod> encryptionMethods = associateBy(List.of(AesGcmMethod, UnencryptedMethod));
  //</editor-fold>

  //<editor-fold desc="Plan and state encryption">
  public static final BlockType fallbackMethod = block("fallback", 0, List.of(
    property("method", Types.String, new ReferenceHint("method.#name"), null, false)));

  public static final BlockType State = block("state", 0, List.of(
    property("method", Types.String, new ReferenceHint("method.#name"), null, false),
    new PropertyType("enforced", Types.Boolean),
    fallbackMethod
  ));

  public static final BlockType Plan = block("plan", 0, List.of(
    property("method", Types.String, new ReferenceHint("method.#name"), null, false),
    new PropertyType("enforced", Types.Boolean),
    fallbackMethod
  ));
  //</editor-fold>

  public static final BlockType RemoteStateDataSource = block("remote_state_data_source", 1, List.of(
    new PropertyType("method", Types.String)
  ));

  public static final BlockType DefaultDataSource = block(Constants.HCL_DEFAULT_IDENTIFIER, 0, List.of(
    new PropertyType("method", Types.String)
  ));

  public static final BlockType RemoteStateDataSources = block("remote_state_data_sources", 0, List.of(
    DefaultDataSource,
    RemoteStateDataSource
  ));

  public static Map<String, PropertyOrBlockType> getEncryptionKeyProviderProperties(HCLBlock block) {
    String type = UtilKt.getNameElementUnquoted(block, 1);
    if (type == null) return Map.of();
    AbstractEncryptionProvider provider = encryptionKeyProviders.get(type);
    return provider != null ? provider.getProperties() : Map.of();
  }

  public static Map<String, PropertyOrBlockType> getEncryptionMethodProperties(HCLBlock block) {
    String type = UtilKt.getNameElementUnquoted(block, 1);
    if (type == null) return Map.of();
    AbstractEncryptionMethod method = encryptionMethods.get(type);
    return method != null ? method.getProperties() : Map.of();
  }

  private static <T extends org.intellij.terraform.config.model.NamedType> Map<String, T> associateBy(List<T> list) {
    Map<String, T> result = new LinkedHashMap<>();
    for (T t : list) {
      result.put(t.getType(), t);
    }
    return result;
  }
}

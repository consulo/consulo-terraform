// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.loader;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import consulo.application.Application;
import consulo.component.ProcessCanceledException;
import consulo.logging.Logger;
import consulo.platform.Platform;
import consulo.util.io.FileUtil;
import org.intellij.terraform.config.model.*;
import org.jspecify.annotations.Nullable;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class TfMetadataLoader {
  private static final String MODEL_RESOURCE_PREFIX = "/terraform/model";

  private final TfReusePool pool = new TfReusePool();
  private final LoadingModel model = new LoadingModel();
  private final LoadContext context = new LoadContext(pool, model);

  private final List<VersionedMetadataLoader> loaders = List.of(
    new TfProvidersSchemaLoader(),
    new TfFunctionSignaturesLoader(),

    new ProviderLoaderV2(),
    new ProvisionerLoaderV2(),
    new BackendLoaderV2(),

    new ProviderLoaderV1(),
    new ProvisionerLoaderV1(),
    new BackendLoaderV1()
  );

  public @Nullable TfTypeModel loadDefaults() {
    try {
      model.getExternal().putAll(loadExternalInformation());
      loadExternal();
      loadBundled();

      return buildModel();
    }
    catch (Exception e) {
      logErrorAndFailInInternalMode("Failed to load Terraform Model", e);
      return null;
    }
  }

  public void loadFrom(TfTypeModel another) {
    TfTypeModel tmp = buildModel();
    for (ResourceType it : another.allResources()) {
      if (tmp.getResourceType(it.getType()) == null) model.getResources().add(it);
    }
    for (DataSourceType it : another.allDataSources()) {
      if (tmp.getDataSourceType(it.getType()) == null) model.getDataSources().add(it);
    }
    for (ProviderType it : another.allProviders()) {
      if (tmp.getProviderType(it.getType()) == null) model.getProviders().add(it);
    }
    for (EphemeralType it : another.allEphemeralResources()) {
      if (tmp.getEphemeralType(it.getType()) == null) model.getEphemeralResources().add(it);
    }
    for (ActionType it : another.allActions()) {
      if (tmp.getActionType(it.getType()) == null) model.getActions().add(it);
    }
    for (ProvisionerType it : another.getProvisioners()) {
      if (tmp.getProvisionerType(it.getType()) == null) model.getProvisioners().add(it);
    }
    for (BackendType it : another.getBackends()) {
      if (tmp.getBackendType(it.getType()) == null) model.getBackends().add(it);
    }
    for (TfFunction it : another.getFunctions()) {
      if (tmp.getFunction(it.getName()) == null) model.getFunctions().add(it);
    }
    for (TfFunction it : another.getProviderDefinedFunctions()) {
      if (tmp.getFunction(it.getName()) == null) model.getProviderDefinedFunctions().add(it);
    }
  }

  public TfTypeModel buildModel() {
    return new TfTypeModel(
      model.getResources(),
      model.getDataSources(),
      model.getProviders(),
      model.getProvisioners(),
      model.getBackends(),
      model.getFunctions(),
      model.getProviderDefinedFunctions(),
      model.getEphemeralResources(),
      model.getActions()
    );
  }

  private static @Nullable JsonObject readJsonObject(InputStream stream) throws IOException {
    try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
      JsonElement element = JsonParser.parseReader(reader);
      return element instanceof JsonObject jsonObject ? jsonObject : null;
    }
  }

  private Map<String, LoadingModel.Additional> loadExternalInformation() throws IOException {
    Map<String, LoadingModel.Additional> map = new HashMap<>();

    InputStream stream = loadExternalResource("external-data.json");
    if (stream == null) return map;
    JsonObject json = readJsonObject(stream);

    if (json != null) {
      for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
        String fqn = entry.getKey();
        if (!(entry.getValue() instanceof JsonObject obj)) {
          LOG.warn("In external-data.json value for '" + fqn + "' root key is not an object");
          continue;
        }
        JsonElement hintV = obj.get("hint");
        Hint hint = null;
        if (hintV != null) {
          String hintString = ExtensionsKt.stringValue(hintV);
          if (hintString != null) {
            hint = new ReferenceHint(hintString);
          }
          else if (hintV instanceof JsonArray hintArray) {
            List<String> values = new ArrayList<>();
            for (JsonElement it : hintArray) {
              String value = ExtensionsKt.stringValue(it);
              if (value != null) values.add(value);
            }
            hint = new SimpleValueHint(values.toArray(new String[0]));
          }
        }
        LoadingModel.Additional additional = new LoadingModel.Additional(fqn, ExtensionsKt.string(obj, "description"), hint,
                                                                         ExtensionsKt.bool(obj, "optional"),
                                                                         ExtensionsKt.bool(obj, "required"));
        map.put(fqn, additional);
      }
    }
    return map;
  }

  private void loadBundled() {
    Collection<String> resources = getAllResourcesToLoad(MODEL_RESOURCE_PREFIX);

    for (String it : resources) {
      String file = ExtensionsKt.ensureHavePrefix(it, "/");
      InputStream stream = getResource(file);
      if (stream == null) {
        LOG.warn("Resource '" + file + "' was not found");
        continue;
      }

      loadOne(file, stream);
    }
  }

  private void loadExternal() {
    List<File> schemas = getSharedSchemas();
    for (File file : schemas) {
      InputStream stream;
      try {
        stream = new FileInputStream(file);
      }
      catch (Exception e) {
        logErrorAndFailInInternalMode("Cannot open stream for file '" + file.getAbsolutePath() + "'", e);
        continue;
      }
      loadOne(file.getAbsolutePath(), stream);
    }
  }

  public void loadOne(String sourceName, InputStream stream) {
    JsonObject json;
    try {
      json = readJsonObject(stream);
      if (json == null) {
        logErrorAndFailInInternalMode("In file '" + sourceName + "' no JSON found", null);
        return;
      }
    }
    catch (Exception e) {
      logErrorAndFailInInternalMode("Failed to load json data from file '" + sourceName + "'", e);
      return;
    }
    try {
      parseFile(json, sourceName);
    }
    catch (Throwable e) {
      logErrorAndFailInInternalMode("Failed to parse file '" + sourceName + "'", e);
    }
  }

  private void logErrorAndFailInInternalMode(String msg, @Nullable Throwable e) {
    if (e instanceof ProcessCanceledException processCanceledException) throw processCanceledException;

    String msg2 = e == null ? msg : msg + ": " + e.getMessage();
    if (e == null) {
      LOG.error(msg2);
    }
    else {
      LOG.error(msg2, e);
    }
    if (Application.get().isInternal()) {
      throw new AssertionError(msg2, e);
    }
  }

  private List<File> getSharedSchemas() {
    File terraform_d = getGlobalTerraformDir();
    if (terraform_d == null) return List.of();

    List<File> result = new ArrayList<>();

    File schemas = new File(terraform_d, "schemas");
    if (schemas.exists() && schemas.isDirectory()) {
      FileUtil.processFilesRecursively(schemas, it -> {
        if (it.isFile() && it.getName().toLowerCase(Locale.ROOT).endsWith(".json")) {
          result.add(it);
        }
        return true;
      });
    }

    File metadataRepo = new File(terraform_d, "metadata-repo/terraform/model");
    if (metadataRepo.exists() && metadataRepo.isDirectory()) {
      FileUtil.processFilesRecursively(metadataRepo, it -> {
        if (it.isFile() && it.getName().toLowerCase(Locale.ROOT).endsWith(".json")) {
          result.add(it);
        }
        return true;
      });
    }

    return result;
  }

  private static final Logger LOG = Logger.getInstance(TfMetadataLoader.class);

  public static Logger getLOG() {
    return LOG;
  }

  public static @Nullable InputStream getResource(String path) {
    return TfMetadataLoader.class.getResourceAsStream(path);
  }

  public static Collection<String> getAllResourcesToLoad(String prefix) {
    List<String> resources = new ArrayList<>();
    for (String it : loadList(prefix + "/providers.list")) {
      resources.add(prefix + "/providers/" + it + ".json");
    }
    for (String it : loadList(prefix + "/provisioners.list")) {
      resources.add(prefix + "/provisioners/" + it + ".json");
    }
    for (String it : loadList(prefix + "/backends.list")) {
      resources.add(prefix + "/backends/" + it + ".json");
    }
    resources.add(prefix + "/functions.json");
    return resources;
  }

  private static Set<String> loadList(String name) {
    try {
      InputStream stream = getResource(name);
      if (stream == null) {
        String message = "Cannot read list '" + name + "': resource not found";
        LOG.warn(message);
        Application application = Application.get();
        if (application.isUnitTestMode() || application.isInternal()) {
          assert false : message;
        }
        return Set.of();
      }
      Set<String> lines = new LinkedHashSet<>();
      try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
        String line;
        while ((line = reader.readLine()) != null) {
          String trimmed = line.trim();
          if (!trimmed.isEmpty()) lines.add(trimmed);
        }
      }
      return lines;
    }
    catch (Exception e) {
      LOG.warn("Cannot read 'ignored-references.list': " + e.getMessage());
      return Set.of();
    }
  }

  public static @Nullable File getGlobalTerraformDir() {
    if (!TfAdvancedSettings.getInstance().isUseGlobalMeta()) return null;
    File terraform_d;
    if (Platform.current().os().isWindows()) {
      String appData = System.getenv("APPDATA");
      terraform_d = appData != null ? new File(appData, "terraform.d") : null;
    }
    else {
      String userHome = System.getProperty("user.home");
      terraform_d = new File(userHome, ".terraform.d");
    }
    if (terraform_d == null || !terraform_d.exists() || !terraform_d.isDirectory()) return null;
    return terraform_d;
  }

  public static @Nullable InputStream loadExternalResource(String name) {
    InputStream stream = null;
    File tf = getGlobalTerraformDir();
    if (tf != null) {
      for (File it : List.of(new File(tf, "schemas/" + name), new File(tf, "metadata-repo/terraform/model-external/" + name))) {
        if (it.exists() && it.isFile()) {
          try {
            stream = new FileInputStream(it);
          }
          catch (Exception e) {
            LOG.warn("Cannot open stream for file '" + it.getAbsolutePath() + "'", e);
            stream = null;
          }
          break;
        }
      }
    }
    if (stream == null) {
      stream = getResource("/terraform/model-external/" + name);
    }
    return stream;
  }

  private void parseFile(JsonObject json, String fileName) {
    String type;
    String version;
    JsonObject schemas = ExtensionsKt.obj(json, "schemas");
    JsonObject schemasNode = schemas != null ? schemas : json;
    if (schemasNode.has("format_version")) {
      type = schemasNode.has("function_signatures") ? TfFunctionSignaturesLoaderKt.FUNCTION_SIGNATURES_TYPE : "terraform-providers-schema-json";
      version = schemasNode.get("format_version").getAsString();
    }
    else {
      String typeValue = ExtensionsKt.string(schemasNode, "type");
      type = typeValue != null ? typeValue : "unknown";
      String versionValue = ExtensionsKt.string(schemasNode, ".schema_version");
      version = versionValue != null ? versionValue : "1";
    }
    // IJPL-189614 Investigate why we have 9 Loaders, but we take the first one,
    // for example, if we comment ProviderLoaderV2() and ProviderLoaderV1() no tests will fail
    VersionedMetadataLoader loader = null;
    for (VersionedMetadataLoader it : loaders) {
      if (it.isSupportedType(type) && it.isSupportedVersion(version)) {
        loader = it;
        break;
      }
    }
    if (loader == null) {
      String message = "Cannot find loader for model file content '" + fileName + "', type: '" + type + "', version: '" + version + "'";
      Application application = Application.get();
      if (application.isUnitTestMode() || application.isInternal()) {
        LOG.error(message);
        assert false : message;
      }
      LOG.warn(message);
      return;
    }
    loader.load(context, json, fileName);
  }
}

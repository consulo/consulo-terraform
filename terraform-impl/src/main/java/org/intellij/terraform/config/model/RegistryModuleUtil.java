// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import consulo.logging.Logger;
import consulo.util.lang.Pair;
import org.jspecify.annotations.Nullable;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Based on Terraform sources
public final class RegistryModuleUtil {
  private RegistryModuleUtil() {
  }

  private static final Set<String> KnownGitHosts = Set.of("github.com", "bitbucket.org");

  public static @Nullable RegistryModule parseRegistryModule(String source) {
    Pair<@Nullable String, String> pair = parseFriendlyHost(source);
    String host = pair.first;
    String rest = pair.second;
    if (host != null) {
      if (KnownGitHosts.contains(host.toLowerCase(Locale.getDefault()))) return null;
      if (!isValidHost(host)) return null;
    }

    Matcher m = ModuleSourceRE.matcher(rest);
    if (!m.find()) return null;

    return new RegistryModule(host, m.group(1), m.group(2), m.group(3), m.group(4));
  }

  private static @Nullable Integer toIntOrNull(String s) {
    try {
      return Integer.parseInt(s);
    }
    catch (NumberFormatException e) {
      return null;
    }
  }

  private static boolean isValidHost(String given) {
    String[] split = given.split(":", 2);
    String host = split[0];
    if (split.length == 2) {
      Integer port = toIntOrNull(split[1]);
      if (port == null) return false;
      if (port > 65535) return false;
    }
    if (host.isEmpty()) return false;

    String[] parts = host.split("\\.", -1);
    for (String part : parts) {
      if (part.isEmpty()) return false;
      if (part.startsWith("xn--")) return false;
    }
    try {
      java.net.IDN.toASCII(host);
    }
    catch (Exception e) {
      Logger.getInstance(RegistryModuleUtil.class).debug("Error converting IDN to ASCII", e);
      return false;
    }
    return true;
  }

  private static Pair<@Nullable String, String> parseFriendlyHost(String source) {
    String[] parts = source.split("/", 2);
    if (parts.length == 0) return Pair.create(null, "");
    String host = parts[0];
    if (isValidUrlHost(host)) {
      return Pair.create(host, parts.length > 1 ? parts[1] : "");
    }
    else {
      return Pair.create(null, source);
    }
  }

  private static boolean isValidUrlHost(String host) {
    int indexOfColon = host.indexOf(':');
    if (indexOfColon != -1) {
      if (host.lastIndexOf(':') != indexOfColon) {
        // more than one colon
        return false;
      }
      if (indexOfColon == host.length() - 1) {
        // ends with colon
        return false;
      }
      Integer port = toIntOrNull(host.substring(indexOfColon + 1));
      if (port == null) return false;
      if (port > 65535) return false;
      return isValidUrlHost(host.substring(0, indexOfColon));
    }
    String[] parts = host.split("\\.", -1);
    if (parts.length < 2) return false;
    for (String part : parts) {
      if (!isValidUrlHostPart(part)) return false;
    }
    return true;
  }

  private static boolean isValidUrlHostPart(String part) {
    int length = part.length();
    if (length == 0 || length > 63) return false;
    Matcher matcher = HostLabelSubRe.matcher(part);
    return matcher.find();
  }

  private static final String nameSubRe = "[0-9A-Za-z](?:[0-9A-Za-z-_]{0,62}[0-9A-Za-z])?";
  private static final String providerSubRe = "[0-9a-z]{1,64}";
  private static final Pattern ModuleSourceRE = Pattern.compile("^(" + nameSubRe + ")/(" + nameSubRe + ")/(" + providerSubRe + ")(?://(.*))?$");


  private static final String urlLabelEndSubRe = "[0-9A-Za-z]";
  private static final String urlLabelMidSubRe = "[0-9A-Za-z-]";
  private static final String urlLabelUnicodeSubRe = "[^[:ascii:]]";
  private static final String hostLabelSubRe = "" +
                                               // Match valid initial char, or unicode char
                                               "(?:" + urlLabelEndSubRe + "|" + urlLabelUnicodeSubRe + ")" +
                                               // Optionally, match 0 to 61 valid URL or Unicode chars,
                                               // followed by one valid end char or unicode char
                                               "(?:" +
                                               "(?:" + urlLabelMidSubRe + "|" + urlLabelUnicodeSubRe + "){0,61}" +
                                               "(?:" + urlLabelEndSubRe + "|" + urlLabelUnicodeSubRe + ")" +
                                               ")?";
  private static final Pattern HostLabelSubRe = Pattern.compile("^" + hostLabelSubRe + "$", Pattern.CASE_INSENSITIVE);

  // registry/regsrc/module.go:Module
  public static final class RegistryModule {
    private final @Nullable String host;
    private final String namespace;
    private final String name;
    private final String provider;
    private final @Nullable String submodule;

    public RegistryModule(@Nullable String host, String namespace, String name, String provider, @Nullable String submodule) {
      this.host = host;
      this.namespace = namespace;
      this.name = name;
      this.provider = provider;
      this.submodule = submodule;
    }

    public @Nullable String getHost() {
      return host;
    }

    public String getNamespace() {
      return namespace;
    }

    public String getName() {
      return name;
    }

    public String getProvider() {
      return provider;
    }

    public @Nullable String getSubmodule() {
      return submodule;
    }

    @Override
    public String toString() {
      String prefix = host != null ? host + "/" : "";
      return formatWithPrefix(prefix);
    }

    private String formatWithPrefix(String hostPrefix) {
      String suffix = submodule != null ? "//" + submodule : "";
      return hostPrefix + namespace + "/" + name + "/" + provider + suffix;
    }

    @Override
    public boolean equals(@Nullable Object o) {
      if (this == o) return true;
      if (!(o instanceof RegistryModule that)) return false;
      return Objects.equals(host, that.host) &&
             namespace.equals(that.namespace) &&
             name.equals(that.name) &&
             provider.equals(that.provider) &&
             Objects.equals(submodule, that.submodule);
    }

    @Override
    public int hashCode() {
      return Objects.hash(host, namespace, name, provider, submodule);
    }
  }
}

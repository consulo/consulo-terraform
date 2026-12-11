// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.version;

import org.jspecify.annotations.Nullable;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class VersionConstraint {
  private final List<Constraint> constraints;

  private VersionConstraint(List<Constraint> constraints) {
    this.constraints = constraints;
  }

  public List<Constraint> getConstraints() {
    return constraints;
  }

  public static final class Constraint {
    private final ConstraintFunction operation;
    private final Version check;
    private final String original;

    public Constraint(ConstraintFunction operation, Version check, String original) {
      this.operation = operation;
      this.check = check;
      this.original = original;
    }

    public ConstraintFunction getOperation() {
      return operation;
    }

    public Version getCheck() {
      return check;
    }

    public String getOriginal() {
      return original;
    }

    public boolean check(Version version) {
      return operation.apply(version, this.check);
    }

    @Override
    public boolean equals(@Nullable Object o) {
      if (this == o) return true;
      if (!(o instanceof Constraint that)) return false;
      return operation.equals(that.operation) && check.equals(that.check) && original.equals(that.original);
    }

    @Override
    public int hashCode() {
      return Objects.hash(operation, check, original);
    }

    @Override
    public String toString() {
      return original;
    }
  }

  private static volatile @Nullable VersionConstraint anyVersion;

  public static VersionConstraint getAnyVersion() {
    VersionConstraint result = anyVersion;
    if (result == null) {
      try {
        result = parse(">=0.0.0");
      }
      catch (MalformedConstraintException e) {
        throw new IllegalStateException(e);
      }
      anyVersion = result;
    }
    return result;
  }

  public static VersionConstraint parse(String source) throws MalformedConstraintException {
    List<Constraint> result = new ArrayList<>();
    for (String it : source.split(",", -1)) {
      result.add(parseSingle(it));
    }
    return new VersionConstraint(result);
  }

  public static VersionConstraint intersect(VersionConstraint a, VersionConstraint b) {
    if (a.equals(getAnyVersion())) return b;
    if (b.equals(getAnyVersion())) return a;

    List<Constraint> result = new ArrayList<>(a.constraints);
    result.addAll(b.constraints);
    return new VersionConstraint(result);
  }

  private static final Map<String, ConstraintFunction> ops;

  static {
    Map<String, ConstraintFunction> map = new LinkedHashMap<>();
    map.put("", ConstraintFunction.Equal.INSTANCE);
    map.put("=", ConstraintFunction.Equal.INSTANCE);
    map.put("!=", ConstraintFunction.NotEqual.INSTANCE);
    map.put(">", ConstraintFunction.GreaterThan.INSTANCE);
    map.put("<", ConstraintFunction.LessThan.INSTANCE);
    map.put(">=", ConstraintFunction.GreaterThanOrEqual.INSTANCE);
    map.put("<=", ConstraintFunction.LessThanOrEqual.INSTANCE);
    map.put("~>", ConstraintFunction.Pessimistic.INSTANCE);
    ops = map;
  }

  private static final Pattern constraintRegexp = Pattern.compile(String.format(
    "^\\s*(%s)\\s*(%s)\\s*$",
    ops.keySet().stream().map(Pattern::quote).collect(Collectors.joining("|")),
    VersionKt.VersionRegexpRaw));


  private static Constraint parseSingle(String s) throws MalformedConstraintException {
    Matcher match = constraintRegexp.matcher(s);
    if (!match.matches()) throw new MalformedConstraintException("Malformed constraint: " + s);
    String op = match.group(1) != null ? match.group(1) : "";
    String versionText = match.group(2) != null ? match.group(2) : "";
    Version version;
    try {
      version = Version.parse(versionText);
    }
    catch (MalformedVersionException e) {
      throw new MalformedConstraintException(Objects.requireNonNull(e.getMessage()));
    }
    ConstraintFunction operation = ops.get(op);
    if (operation == null) throw new MalformedConstraintException("Unsupported operation: " + op);
    return new Constraint(operation, version, s);
  }

  public boolean check(Version version) {
    for (Constraint it : constraints) {
      if (!it.check(version)) return false;
    }
    return true;
  }

  private static @Nullable Version max(@Nullable List<Version> list) {
    if (list == null || list.isEmpty()) return null;
    return Collections.max(list);
  }

  private static @Nullable Version min(@Nullable List<Version> list) {
    if (list == null || list.isEmpty()) return null;
    return Collections.min(list);
  }

  private static Version orElse(@Nullable Version version, Version fallback) {
    return version != null ? version : fallback;
  }

  // Intersects all constrains an checks whether it's empty
  public boolean isEmpty() {
    Map<ConstraintFunction, List<Version>> map = new LinkedHashMap<>();
    for (Constraint constraint : constraints) {
      map.computeIfAbsent(constraint.getOperation(), k -> new ArrayList<>()).add(constraint.getCheck());
    }
    List<Version> equalList = map.get(ConstraintFunction.Equal.INSTANCE);
    Set<Version> equal = equalList != null ? new TreeSet<>(equalList) : Set.of();
    List<Version> notEqualList = map.get(ConstraintFunction.NotEqual.INSTANCE);
    Set<Version> notEqual = notEqualList != null ? new TreeSet<>(notEqualList) : Set.of();

    Version greaterThan = orElse(max(map.get(ConstraintFunction.GreaterThan.INSTANCE)), Version.ZERO);
    Version greaterThanOrEqual = orElse(max(map.get(ConstraintFunction.GreaterThanOrEqual.INSTANCE)), Version.ZERO);

    Version lessThan = orElse(min(map.get(ConstraintFunction.LessThan.INSTANCE)), Version.MAX);
    Version lessThanOrEqual = orElse(min(map.get(ConstraintFunction.LessThanOrEqual.INSTANCE)), Version.MAX);

    Version pessimistic = orElse(max(map.get(ConstraintFunction.Pessimistic.INSTANCE)), Version.ZERO);

    if (equal.size() > 1) {
      return true;
    }

    Version unique = equal.isEmpty() ? null : equal.iterator().next();

    if (lessThan.compareTo(greaterThan) <= 0) return true;
    // OK: LT > GT
    if (lessThan.compareTo(greaterThanOrEqual) <= 0) return true;
    // OK: LT > GTE
    if (lessThan.compareTo(pessimistic) <= 0) return true;
    // OK: LT > P

    if (lessThanOrEqual.compareTo(greaterThan) <= 0) return true;
    // OK: LTE > GT
    if (lessThanOrEqual.compareTo(greaterThanOrEqual) < 0) return true;
    // OK: LTE >= GTE
    if (lessThanOrEqual.compareTo(pessimistic) < 0) return true;
    // OK: LTE >= P

    if (lessThanOrEqual.equals(greaterThanOrEqual) || lessThanOrEqual.equals(pessimistic)) {
      if (unique != null && !unique.equals(lessThanOrEqual)) return true;
      unique = lessThanOrEqual;
    }
    if (lessThan.equals(Version.ZERO)) return true;

    if (!pessimistic.equals(Version.ZERO)) {
      if (greaterThan.compareTo(pessimistic) >= 0 && !ConstraintFunction.Pessimistic.INSTANCE.apply(greaterThan, pessimistic)) return true;
      if (greaterThanOrEqual.compareTo(pessimistic) >= 0 && !ConstraintFunction.Pessimistic.INSTANCE.apply(greaterThanOrEqual, pessimistic)) {
        return true;
      }
    }

    if (unique != null) {
      if (notEqual.contains(unique)) return true;
      if (unique.compareTo(lessThan) >= 0) return true;
      if (unique.compareTo(lessThanOrEqual) > 0) return true;
      if (unique.compareTo(greaterThanOrEqual) < 0) return true;
      if (!greaterThan.equals(Version.ZERO) && unique.compareTo(greaterThan) <= 0) return true;
    }
    return false;
  }

  @Override
  public String toString() {
    return constraints.stream().map(Constraint::toString).collect(Collectors.joining(","));
  }
}

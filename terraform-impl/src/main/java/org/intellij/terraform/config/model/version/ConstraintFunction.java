// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.version;

import java.util.function.BiFunction;
import java.util.function.BiPredicate;

public abstract class ConstraintFunction implements BiFunction<Version, Version, Boolean> {
  private final String name;
  private final BiPredicate<Version, Version> f;

  private ConstraintFunction(String name, BiPredicate<Version, Version> f) {
    this.name = name;
    this.f = f;
  }

  public String getName() {
    return name;
  }

  @Override
  public Boolean apply(Version t, Version u) {
    return f.test(t, u);
  }

  public static final class Equal extends ConstraintFunction {
    public static final Equal INSTANCE = new Equal();

    private Equal() {
      super("=", (v, c) -> v.equals(c));
    }
  }

  public static final class NotEqual extends ConstraintFunction {
    public static final NotEqual INSTANCE = new NotEqual();

    private NotEqual() {
      super("!=", (v, c) -> !v.equals(c));
    }
  }

  public static final class GreaterThan extends ConstraintFunction {
    public static final GreaterThan INSTANCE = new GreaterThan();

    private GreaterThan() {
      super(">", (v, c) -> ConstraintKt.prereleaseCheck(v, c) && v.compareTo(c) > 0);
    }
  }

  public static final class LessThan extends ConstraintFunction {
    public static final LessThan INSTANCE = new LessThan();

    private LessThan() {
      super("<", (v, c) -> ConstraintKt.prereleaseCheck(v, c) && v.compareTo(c) < 0);
    }
  }

  public static final class GreaterThanOrEqual extends ConstraintFunction {
    public static final GreaterThanOrEqual INSTANCE = new GreaterThanOrEqual();

    private GreaterThanOrEqual() {
      super(">=", (v, c) -> ConstraintKt.prereleaseCheck(v, c) && v.compareTo(c) >= 0);
    }
  }

  public static final class LessThanOrEqual extends ConstraintFunction {
    public static final LessThanOrEqual INSTANCE = new LessThanOrEqual();

    private LessThanOrEqual() {
      super("<=", (v, c) -> ConstraintKt.prereleaseCheck(v, c) && v.compareTo(c) <= 0);
    }
  }

  public static final class Pessimistic extends ConstraintFunction {
    public static final Pessimistic INSTANCE = new Pessimistic();

    private Pessimistic() {
      super("~>", Pessimistic::check);
    }

    private static boolean check(Version v, Version c) {
      if (!ConstraintKt.prereleaseCheck(v, c) || (!c.getPre().isEmpty() && v.getPre().isEmpty())) {
        // Using a pessimistic constraint with a pre-release, restricts versions to pre-releases
        return false;
      }

      // If the version being checked is naturally less than the constraint, then there
      // is no way for the version to be valid against the constraint
      if (v.compareTo(c) < 0) {
        return false;
      }

      // If the version being checked has less specificity than the constraint, then there
      // is no way for the version to be valid against the constraint
      if (c.getSegments().length > v.getSegments().length) {
        return false;
      }

      // Check the segments in the constraint against those in the version. If the version
      // being checked, at any point, does not have the same values in each index of the
      // constraints segments, then it cannot be valid against the constraint.
      for (int i = 0; i <= c.getSi() - 2; i++) {
        if (v.getSegments()[i] != c.getSegments()[i]) {
          return false;
        }
      }

      // Check the last part of the segment in the constraint. If the version segment at
      // this index is less than the constraints segment at this index, then it cannot
      // be valid against the constraint
      if (c.getSegments()[c.getSi() - 1] > v.getSegments()[c.getSi() - 1]) {
        return false;
      }

      // If nothing has rejected the version by now, it's valid
      return true;
    }
  }
}

// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model.version;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;

/*
type Version struct {
	metadata string
	pre      string
	segments []int64
	si       int
	original string
}
 */
public final class Version implements Comparable<Version> {
  public static final Version MAX = parseUnchecked(Integer.MAX_VALUE + "." + Integer.MAX_VALUE + "." + Integer.MAX_VALUE);
  public static final Version ZERO = parseUnchecked("0.0");

  private final String metadata;
  private final String pre;
  private final long[] segments;
  private final int si;
  private final String original;

  public Version(String metadata, String pre, long[] segments, int si, String original) {
    this.metadata = metadata;
    this.pre = pre;
    this.segments = segments;
    this.si = si;
    this.original = original;
    assert segments.length >= 3;
  }

  public String getMetadata() {
    return metadata;
  }

  public String getPre() {
    return pre;
  }

  public long[] getSegments() {
    return segments;
  }

  public int getSi() {
    return si;
  }

  public String getOriginal() {
    return original;
  }

  private static Version parseUnchecked(String v) {
    try {
      return parse(v);
    }
    catch (MalformedVersionException e) {
      throw new IllegalStateException(e);
    }
  }

  public static @Nullable Version parseOrNull(String v) {
    try {
      return parse(v);
    }
    catch (MalformedVersionException e) {
      return null;
    }
  }

  private static String group(Matcher matcher, int group) {
    String value = matcher.group(group);
    return value != null ? value : "";
  }

  private static @Nullable Long toLongOrNull(String s) {
    try {
      return Long.parseLong(s);
    }
    catch (NumberFormatException e) {
      return null;
    }
  }

  public static Version parse(String v) throws MalformedVersionException {
    Matcher matches = VersionKt.VersionRegexp.matcher(v);
    if (!matches.matches()) throw new MalformedVersionException("Malformed version: " + v);
    String[] segmentsStr = group(matches, 1).split("\\.", -1);
    List<Long> segments = new ArrayList<>();
    for (String it : segmentsStr) {
      Long value = toLongOrNull(it);
      if (value == null) throw new MalformedVersionException("Malformed version part: " + it + ", full version: " + v);
      segments.add(value);
    }

    // Even though we could support more than three segments, if we
    // got less than three, pad it with 0s. This is to cover the basic
    // default use case of semver, which is MAJOR.MINOR.PATCH at the minimum
    while (segments.size() < 3) {
      segments.add(0L);
    }

    String pre = group(matches, 7);
    if (pre.isEmpty()) pre = group(matches, 4);

    long[] array = new long[segments.size()];
    for (int i = 0; i < array.length; i++) {
      array[i] = segments.get(i);
    }
    return new Version(group(matches, 10), pre, array, segmentsStr.length, v);
  }

  @Override
  public int compareTo(Version other) {
    if (other.toString().equals(this.toString())) return 0;
    long[] segmentsSelf = segments;
    long[] segmentsOther = other.segments;

    // If the segments are the same, we must compare on prerelease info
    if (Arrays.equals(segmentsSelf, segmentsOther)) {
      String preSelf = pre;
      String preOther = other.pre;

      if (preSelf.equals(preOther)) return 0;
      if (preSelf.isEmpty()) return 1;
      if (preOther.isEmpty()) return -1;
      return comparePrereleases(preSelf, preOther);
    }

    // Compare the segments
    // Because a constraint could have more/less specificity than the version it's
    // checking, we need to account for a lopsided or jagged comparison
    int selfLastIndex = segmentsSelf.length - 1;
    int otherLastIndex = segmentsOther.length - 1;
    for (int i = 0; i <= Math.max(selfLastIndex, otherLastIndex); i++) {
      if (i > selfLastIndex) {
        // This means Self had the lower specificity
        // Check to see if the remaining segments in Other are all zeros
        if (!isAllZero(segmentsOther, i)) {
          // if not, it means that Other has to be greater than Self
          return -1;
        }
        break;
      }
      if (i > otherLastIndex) {
        // this means Other had the lower specificity
        // Check to see if the remaining segments in Self are all zeros -
        if (!isAllZero(segmentsSelf, i)) {
          //if not, it means that Self has to be greater than Other
          return 1;
        }
        break;
      }

      long lhs = segmentsSelf[i];
      long rhs = segmentsOther[i];
      if (lhs == rhs) continue;
      return Integer.signum(Long.compare(lhs, rhs));
    }

    return 0;
  }

  private static boolean isAllZero(long[] longs, int startIndex) {
    for (int i = startIndex; i < longs.length; i++) {
      if (longs[i] != 0L) return false;
    }
    return true;
  }

  private static int comparePrereleases(String self, String other) {
    if (self.equals(other)) return 0;

    // split both pre releases for analyse their parts
    String[] selfPreReleaseMeta = self.split("\\.", -1);
    String[] otherPreReleaseMeta = other.split("\\.", -1);


    for (int i = 0; i <= Math.max(selfPreReleaseMeta.length - 1, otherPreReleaseMeta.length - 1); i++) {
      String partSelfPre = i < selfPreReleaseMeta.length ? selfPreReleaseMeta[i] : "";
      String partOtherPre = i < otherPreReleaseMeta.length ? otherPreReleaseMeta[i] : "";

      int compare = Integer.signum(comparePart(partSelfPre, partOtherPre));
      if (compare != 0) return compare;
    }

    return 0;
  }

  private static int comparePart(String self, String other) {
    if (self.equals(other)) return 0;

    Long selfInt = toLongOrNull(self);

    Long otherInt = toLongOrNull(other);

    // if a part is empty, we use the other to decide
    if (self.isEmpty()) {
      if (otherInt != null) return -1;
      return 1;
    }
    if (other.isEmpty()) {
      if (selfInt != null) return 1;
      return -1;
    }

    if (selfInt != null) {
      if (otherInt != null) return selfInt.compareTo(otherInt);
      return -1;
    }
    else {
      if (otherInt == null) return self.compareTo(other);
      return 1;
    }
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < segments.length; i++) {
      if (i > 0) sb.append('.');
      sb.append(segments[i]);
    }
    if (!pre.isEmpty()) sb.append('-').append(pre);
    if (!metadata.isEmpty()) sb.append('+').append(metadata);
    return sb.toString();
  }

  @Override
  public boolean equals(@Nullable Object other) {
    if (this == other) return true;
    if (!(other instanceof Version)) return false;

    return this.compareTo((Version)other) == 0;
  }

  @Override
  public int hashCode() {
    int result = metadata.hashCode();
    result = 31 * result + pre.hashCode();
    result = 31 * result + Arrays.hashCode(Arrays.copyOfRange(segments, 0, 3));
    return result;
  }
}

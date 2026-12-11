// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package org.intellij.terraform.config.model;

import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiFileFactory;
import org.jspecify.annotations.Nullable;

import java.util.*;

public final class HclTypeModelKt {
  private HclTypeModelKt() {
  }

  public static ObjectType ObjectType(@Nullable Map<String, @Nullable HclType> elements) {
    return ObjectType(elements, null);
  }

  public static ObjectType ObjectType(@Nullable Map<String, @Nullable HclType> elements, @Nullable Set<String> optional) {
    return new ObjectTypeImpl(elements, optional);
  }

  public static boolean isListType(@Nullable HclType type) {
    return type instanceof ListType || type instanceof SetType || type instanceof TupleType;
  }

  public static boolean isObjectType(@Nullable HclType type) {
    return type instanceof MapType || type instanceof ObjectType;
  }

  private static HclType orAny(@Nullable HclType type) {
    return type != null ? type : Types.Any;
  }

  /**
   * Returns a type that any of inputs could be casted to
   * <p>
   * Note, it returns null if cannot find common type, not Any
   */
  public static @Nullable HclType getCommonSupertype(Collection<? extends @Nullable HclType> input) {
    if (input.isEmpty()) return null;
    for (HclType type : input) {
      if (type == null) return null;
      if (type.equals(Types.Any)) return Types.Any;
    }
    Set<HclType> set = new LinkedHashSet<>();
    for (HclType type : input) {
      if (type != null) set.add(type);
    }
    if (set.size() == 1) {
      return set.iterator().next();
    }
    // two or more types

    if (set.contains(Types.String)) {
      if (set.size() == 2) {
        HclType another = set.stream().filter(it -> !it.equals(Types.String)).findFirst().orElseThrow();
        if (isConvertibleTo(Types.String, another)) return another;
      }
      if (set.stream().allMatch(it -> isConvertibleTo(it, Types.String))) return Types.String;
    }

    if (set.stream().allMatch(HclTypeModelKt::isListType)) {
      Set<@Nullable HclType> innerTypes = new HashSet<>(set.size());
      for (HclType t : set) {
        if (t instanceof ListType listType) {
          innerTypes.add(orAny(listType.getElements()));
        }
        else if (t instanceof SetType setType) {
          innerTypes.add(orAny(setType.getElements()));
        }
        else if (t instanceof TupleType tupleType) {
          innerTypes.add(orAny(getCommonSupertype(tupleType.getElements())));
        }
      }
      HclType commonInnerType = orAny(getCommonSupertype(innerTypes));
      return new ListType(commonInnerType);
    }

    if (set.stream().allMatch(it -> it instanceof ObjectType)) {
      Map<String, List<@Nullable HclType>> common = new HashMap<>();
      for (HclType t : set) {
        Map<String, @Nullable HclType> map = ((ObjectType)t).getElements();
        if (map == null) continue;
        for (Map.Entry<String, @Nullable HclType> entry : map.entrySet()) {
          common.computeIfAbsent(entry.getKey(), k -> new ArrayList<>(1)).add(entry.getValue());
        }
      }
      Map<String, @Nullable HclType> result = new LinkedHashMap<>();
      for (Map.Entry<String, List<@Nullable HclType>> entry : common.entrySet()) {
        result.put(entry.getKey(), getCommonSupertype(entry.getValue()));
      }
      return ObjectType(result);
    }

    if (set.stream().allMatch(HclTypeModelKt::isObjectType)) {
      Set<@Nullable HclType> innerTypes = new HashSet<>(set.size());
      for (HclType t : set) {
        if (t instanceof MapType mapType) {
          innerTypes.add(orAny(mapType.getElements()));
        }
        else if (t instanceof ObjectType objectType) {
          Map<String, @Nullable HclType> elements = objectType.getElements();
          if (elements != null) {
            for (HclType value : elements.values()) {
              if (value != null) innerTypes.add(value);
            }
          }
        }
      }
      HclType commonInnerType = orAny(getCommonSupertype(innerTypes));
      return new MapType(commonInnerType);
    }

    if (set.stream().anyMatch(it -> it instanceof OptionalType)) {
      List<@Nullable HclType> unwrapped = new ArrayList<>(set.size());
      for (HclType t : set) {
        unwrapped.add(t instanceof OptionalType optionalType ? optionalType.getElements() : t);
      }
      return getCommonSupertype(unwrapped);
    }

    // TODO: Consider using isConvertibleTo
    return null;
  }

  // Based on getConversionKnown from
  // github.com/zclconf/go-cty/cty/convert/conversion.go
  public static boolean isConvertibleTo(HclType receiver, HclType other) {
    if (receiver.equals(other)) return true;

    if (other.equals(Types.Any)) return true;
    if (other instanceof OptionalType otherOptional) {
      HclType otherElements = otherOptional.getElements();
      if (receiver instanceof OptionalType thisOptional) {
        HclType thisElements = thisOptional.getElements();
        return thisElements == null || otherElements == null || isConvertibleTo(thisElements, otherElements);
      }
      return otherElements == null || isConvertibleTo(receiver, otherElements);
    }

    if (receiver.equals(Types.String)) return other.equals(Types.Number) || other.equals(Types.Boolean);
    if (receiver.equals(Types.Number)) return other.equals(Types.String);
    if (receiver.equals(Types.Boolean)) return other.equals(Types.String);
    if (receiver.equals(Types.Null)) return true;
    if (receiver.equals(Types.Any)) return true;

    if (receiver instanceof PrimitiveType) return false;

    if (receiver instanceof ObjectType thisObject) {
      if (other instanceof MapType otherMap) {
        Map<String, @Nullable HclType> thisElements = thisObject.getElements();
        if (thisElements == null) return true;
        HclType otherElements = otherMap.getElements();
        if (otherElements == null) return true;

        if (thisElements.isEmpty()) return true;
        for (HclType value : thisElements.values()) {
          if (value != null && !isConvertibleTo(value, otherElements)) return false;
        }
        return true;
      }
      if (other instanceof ObjectType otherObject) {
        // other may have same or less elements
        Map<String, @Nullable HclType> thisElements = thisObject.getElements();
        Map<String, @Nullable HclType> otherElements = otherObject.getElements();
        if (thisElements == null || otherElements == null) return true;
        for (Map.Entry<String, @Nullable HclType> entry : otherElements.entrySet()) {
          if (!(entry.getValue() instanceof OptionalType) && !thisElements.containsKey(entry.getKey())) return false;
        }
        for (Map.Entry<String, @Nullable HclType> entry : thisElements.entrySet()) {
          HclType type = entry.getValue();
          if (type instanceof OptionalType) continue;
          if (!otherElements.containsKey(entry.getKey())) continue;
          if (type == null) continue; // TODO: check this
          HclType oT = otherElements.get(entry.getKey());
          if (oT == null) continue;
          if (!isConvertibleTo(type, oT)) return false;
        }
        return true;
      }
      return false;
    }

    if (receiver instanceof MapType thisMap) {
      HclType thisElements = thisMap.getElements();
      if (other instanceof MapType otherMap) {
        HclType otherElements = otherMap.getElements();
        if (thisElements == null || otherElements == null) return true;
        return isConvertibleTo(thisElements, otherElements);
      }
      if (other instanceof ObjectType otherObject) {
        // generally it's thin ice

        Map<String, @Nullable HclType> otherElements = otherObject.getElements();
        if (thisElements == null || otherElements == null) return true;
        for (HclType value : new LinkedHashSet<>(otherElements.values())) {
          if (value != null && !isConvertibleTo(thisElements, value)) return false;
        }
        return true;
      }
      return false;
    }

    if (receiver instanceof TupleType thisTuple) {
      List<@Nullable HclType> thisElements = thisTuple.getElements();
      if (other instanceof TupleType otherTuple) {
        List<@Nullable HclType> otherElements = otherTuple.getElements();
        if (thisElements.size() != otherElements.size()) return false;
        for (int i = 0; i < thisElements.size(); i++) {
          HclType tT = thisElements.get(i);
          if (tT == null) continue;
          HclType oT = otherElements.get(i);
          if (oT == null) continue;
          if (!isConvertibleTo(tT, oT)) return false;
        }
        return true;
      }
      if (other instanceof ListType otherList) {
        // tuple(number, any) -> list(any) - OK
        HclType otherElements = otherList.getElements();
        if (otherElements == null) return true;
        return thisElements.stream().filter(Objects::nonNull).allMatch(it -> isConvertibleTo(it, otherElements));
      }
      if (other instanceof SetType otherSet) {
        // tuple(number, any) -> set(any) - OK
        HclType otherElements = otherSet.getElements();
        if (otherElements == null) return true;
        return thisElements.stream().filter(Objects::nonNull).allMatch(it -> isConvertibleTo(it, otherElements));
      }
      return false;
    }

    if (receiver instanceof ListType || receiver instanceof SetType) {
      HclType thisElements = ((ContainerType<@Nullable HclType>)receiver).getElements();
      if (other instanceof SetType || other instanceof ListType) {
        HclType otherElements = ((ContainerType<@Nullable HclType>)other).getElements();
        return thisElements == null || otherElements == null || isConvertibleTo(thisElements, otherElements);
      }
      return false;
    }

    return false;
  }

  public static Map<String, PropertyOrBlockType> withDefaults(List<PropertyOrBlockType> properties, BlockType defaultType) {
    if (properties.isEmpty()) return defaultType.getProperties();

    // Custom properties override defaults when keys collide
    Map<String, PropertyOrBlockType> result = new LinkedHashMap<>(defaultType.getProperties());
    result.putAll(TfTypeModelKt.toMap(properties));
    return result;
  }

  public static Map<String, PropertyOrBlockType> withDefaults(@Nullable BlockType origin, BlockType defaultType) {
    Map<String, PropertyOrBlockType> properties = origin != null ? origin.getProperties() : null;
    Map<String, PropertyOrBlockType> defaultProperties = defaultType.getProperties();

    // Custom properties override defaults when keys collide.
    if (properties == null || properties.isEmpty()) return defaultProperties;
    Map<String, PropertyOrBlockType> result = new LinkedHashMap<>(defaultProperties);
    result.putAll(properties);
    return result;
  }

  public static @Nullable PsiFile getContainingFile(PsiElement psiElement) {
    if (!psiElement.isValid()) return null;
    PsiFile containingFile = psiElement.getContainingFile();
    if (containingFile == null) return null;
    PsiFile original = containingFile.getUserData(PsiFileFactory.ORIGINAL_FILE);
    return original != null ? original : containingFile.getOriginalFile();
  }

  public static @Nullable ProviderType getProviderForBlockType(@Nullable BlockType blockType) {
    if (blockType instanceof ProviderDefinedType providerDefinedType) {
      return providerDefinedType.getProvider();
    }
    if (blockType instanceof ProviderType providerType) {
      return providerType;
    }
    return null;
  }
}

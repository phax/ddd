/*
 * Copyright (C) 2023-2026 Philip Helger (www.helger.com)
 * philip[at]helger[dot]com
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.helger.ddd.custom;

import java.util.List;
import java.util.Map;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.concurrent.Immutable;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.ICommonsList;
import com.helger.ddd.model.EDDDSourceField;
import com.helger.ddd.model.jaxb.vp1.VPIfType;
import com.helger.ddd.model.jaxb.vp1.VPSelectType;
import com.helger.ddd.model.jaxb.vp1.VPSetType;
import com.helger.ddd.model.jaxb.vp1.VPSyntaxType;
import com.helger.ddd.model.jaxb.vp1.ValueProvidersType;

/**
 * Internal helper to navigate the JAXB value provider tree.
 *
 * @author Philip Helger
 * @since 0.9.5
 */
@Immutable
final class VPJaxbHelper
{
  private VPJaxbHelper ()
  {}

  @Nullable
  static VPSyntaxType findSyntax (@NonNull final ValueProvidersType aVps, @Nullable final String sSyntaxID)
  {
    for (final VPSyntaxType aSyntax : aVps.getSyntax ())
      if (aSyntax.getId ().equals (sSyntaxID))
        return aSyntax;
    return null;
  }

  @Nullable
  static VPSelectType findSelect (@NonNull final List <VPSelectType> aSelects, @Nullable final String sFieldID)
  {
    for (final VPSelectType aSelect : aSelects)
      if (aSelect.getId ().equals (sFieldID))
        return aSelect;
    return null;
  }

  @Nullable
  static VPIfType findIf (@NonNull final VPSelectType aSelect, @Nullable final String sValue)
  {
    for (final VPIfType aIf : aSelect.getIf ())
      if (aIf.getValue ().equals (sValue))
        return aIf;
    return null;
  }

  @Nullable
  static VPSetType findSet (@NonNull final VPIfType aIf, @Nullable final String sFieldID)
  {
    for (final VPSetType aSet : aIf.getSet ())
      if (aSet.getId ().equals (sFieldID))
        return aSet;
    return null;
  }

  /**
   * @param aIf
   *        The if to check. May not be <code>null</code>.
   * @return <code>true</code> if the if has no nested selects and therefore is the end of a mapping
   */
  static boolean isLeaf (@NonNull final VPIfType aIf)
  {
    return aIf.getSelect ().isEmpty ();
  }

  /**
   * Find the leaf <code>if</code> at the end of a path.
   *
   * @param aVps
   *        The value provider root. May not be <code>null</code>.
   * @param aPath
   *        The path to search. May not be <code>null</code>.
   * @return <code>null</code> if no such leaf exists.
   */
  @Nullable
  static VPIfType findLeafIf (@NonNull final ValueProvidersType aVps, @NonNull final DDDMappingPath aPath)
  {
    final VPSyntaxType aSyntax = findSyntax (aVps, aPath.getSyntaxID ());
    if (aSyntax == null)
      return null;

    List <VPSelectType> aSelects = aSyntax.getSelect ();
    VPIfType aIf = null;
    for (final Map.Entry <EDDDSourceField, String> aEntry : aPath.getConditions ().entrySet ())
    {
      if (aSelects == null)
        return null;
      final VPSelectType aSelect = findSelect (aSelects, aEntry.getKey ().getID ());
      if (aSelect == null)
        return null;
      aIf = findIf (aSelect, aEntry.getValue ());
      if (aIf == null)
        return null;
      aSelects = isLeaf (aIf) ? null : aIf.getSelect ();
    }
    return aIf != null && isLeaf (aIf) ? aIf : null;
  }

  private static boolean _removeRecursive (@NonNull final List <VPSelectType> aSelects,
                                           @NonNull final ICommonsList <Map.Entry <EDDDSourceField, String>> aConditions,
                                           final int nIndex)
  {
    final Map.Entry <EDDDSourceField, String> aEntry = aConditions.get (nIndex);
    final VPSelectType aSelect = findSelect (aSelects, aEntry.getKey ().getID ());
    if (aSelect == null)
      return false;
    final VPIfType aIf = findIf (aSelect, aEntry.getValue ());
    if (aIf == null)
      return false;

    final boolean bLast = nIndex == aConditions.size () - 1;
    if (bLast)
    {
      // Only leaves can be removed
      if (!isLeaf (aIf))
        return false;
      aSelect.getIf ().remove (aIf);
    }
    else
    {
      if (isLeaf (aIf))
        return false;
      if (!_removeRecursive (aIf.getSelect (), aConditions, nIndex + 1))
        return false;
      // Prune an if that has no more nested selects
      if (aIf.getSelect ().isEmpty ())
        aSelect.getIf ().remove (aIf);
    }

    // Prune a select that has no more ifs
    if (aSelect.getIf ().isEmpty ())
      aSelects.remove (aSelect);
    return true;
  }

  /**
   * Remove the leaf at the end of the path and prune all <code>if</code>, <code>select</code> and
   * <code>syntax</code> elements that are empty afterwards, since the XML Schema requires at least
   * one child.
   *
   * @param aVps
   *        The value provider root. May not be <code>null</code>.
   * @param aPath
   *        The path to remove. May not be <code>null</code>.
   * @return <code>true</code> if the leaf was found and removed.
   */
  static boolean removeLeaf (@NonNull final ValueProvidersType aVps, @NonNull final DDDMappingPath aPath)
  {
    final VPSyntaxType aSyntax = findSyntax (aVps, aPath.getSyntaxID ());
    if (aSyntax == null)
      return false;

    final ICommonsList <Map.Entry <EDDDSourceField, String>> aConditions = new CommonsArrayList <> (aPath.getConditions ()
                                                                                                         .entrySet ());
    if (!_removeRecursive (aSyntax.getSelect (), aConditions, 0))
      return false;

    if (aSyntax.getSelect ().isEmpty ())
      aVps.getSyntax ().remove (aSyntax);
    return true;
  }
}

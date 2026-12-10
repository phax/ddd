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

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.annotation.style.ReturnsMutableObject;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.state.EChange;
import com.helger.base.state.ESuccess;
import com.helger.base.tostring.ToStringGenerator;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.CommonsLinkedHashMap;
import com.helger.collection.commons.ICommonsList;
import com.helger.collection.commons.ICommonsOrderedMap;
import com.helger.datetime.xml.XMLOffsetDate;
import com.helger.ddd.model.EDDDDeterminedField;
import com.helger.ddd.model.EDDDSourceField;
import com.helger.ddd.model.jaxb.ValueProviderListMarshaller;
import com.helger.ddd.model.jaxb.vp1.VPIfType;
import com.helger.ddd.model.jaxb.vp1.VPSelectType;
import com.helger.ddd.model.jaxb.vp1.VPSetType;
import com.helger.ddd.model.jaxb.vp1.VPSyntaxType;
import com.helger.ddd.model.jaxb.vp1.ValueProvidersType;
import com.helger.diagnostics.error.list.ErrorList;
import com.helger.io.resource.IReadableResource;
import com.helger.io.resource.IWritableResource;

/**
 * Editor for a DDD value provider list file. It wraps the mutable generated JAXB root object, so
 * the order of the elements in the file is kept, and offers a flat "mapping row" view (see
 * {@link DDDMappingRow}) over the nested <code>select</code>/<code>if</code> tree. The file itself
 * stays a tree. New elements are appended at the end of their parent. Note: XML comments are not
 * retained when writing.
 *
 * @author Philip Helger
 * @since 0.9.5
 */
@NotThreadSafe
public class DDDValueProviderListEditor
{
  private final ValueProvidersType m_aJaxb;

  /**
   * Constructor
   *
   * @param aJaxb
   *        The JAXB object to edit. It is used directly and not copied. May not be
   *        <code>null</code>.
   */
  public DDDValueProviderListEditor (@NonNull final ValueProvidersType aJaxb)
  {
    ValueEnforcer.notNull (aJaxb, "Jaxb");
    m_aJaxb = aJaxb;
  }

  @NonNull
  private static EDDDSourceField _getSourceField (@NonNull final String sSyntaxID, @NonNull final String sFieldID)
  {
    final EDDDSourceField ret = EDDDSourceField.getFromIDOrNull (sFieldID);
    if (ret == null)
      throw new IllegalStateException ("Syntax '" + sSyntaxID + "': the select ID '" + sFieldID + "' is unknown");
    return ret;
  }

  @NonNull
  private static DDDMappingRow _createRow (@NonNull final DDDMappingPath aPath, @NonNull final VPIfType aIf)
  {
    final ICommonsOrderedMap <EDDDDeterminedField, String> aValues = new CommonsLinkedHashMap <> ();
    for (final VPSetType aSet : aIf.getSet ())
    {
      final EDDDDeterminedField eField = EDDDDeterminedField.getFromIDOrNull (aSet.getId ());
      if (eField == null)
        throw new IllegalStateException ("Syntax '" +
                                         aPath.getSyntaxID () +
                                         "', path " +
                                         aPath.getConditionsAsString () +
                                         ": the set ID '" +
                                         aSet.getId () +
                                         "' is unknown");
      aValues.put (eField, aSet.getValue ());
    }
    return new DDDMappingRow (aPath, aValues, aIf.getFlag ());
  }

  private static void _collectRowsRecursive (@NonNull final String sSyntaxID,
                                             @Nullable final DDDMappingPath aParentPath,
                                             @NonNull final List <VPSelectType> aSelects,
                                             @NonNull final ICommonsList <DDDMappingRow> aTarget)
  {
    for (final VPSelectType aSelect : aSelects)
    {
      final EDDDSourceField eField = _getSourceField (sSyntaxID, aSelect.getId ());
      for (final VPIfType aIf : aSelect.getIf ())
      {
        final DDDMappingPath aPath = aParentPath == null ? DDDMappingPath.of (sSyntaxID, eField, aIf.getValue ())
                                                         : aParentPath.getWithCondition (eField, aIf.getValue ());
        if (VPJaxbHelper.isLeaf (aIf))
          aTarget.add (_createRow (aPath, aIf));
        else
          _collectRowsRecursive (sSyntaxID, aPath, aIf.getSelect (), aTarget);
      }
    }
  }

  /**
   * @return The live JAXB object that is edited. Never <code>null</code>.
   */
  @NonNull
  @ReturnsMutableObject
  public ValueProvidersType getJaxb ()
  {
    return m_aJaxb;
  }

  /**
   * @return All mappings as flat rows, in file order. Never <code>null</code>.
   * @throws IllegalStateException
   *         if the tree contains unknown field IDs
   */
  @NonNull
  @ReturnsMutableCopy
  public ICommonsList <DDDMappingRow> getAllRows ()
  {
    final ICommonsList <DDDMappingRow> ret = new CommonsArrayList <> ();
    for (final VPSyntaxType aSyntax : m_aJaxb.getSyntax ())
      _collectRowsRecursive (aSyntax.getId (), null, aSyntax.getSelect (), ret);
    return ret;
  }

  /**
   * @param sSyntaxID
   *        The syntax ID to filter. May be <code>null</code>.
   * @return All mappings of the provided syntax as flat rows, in file order. Never
   *         <code>null</code>.
   */
  @NonNull
  @ReturnsMutableCopy
  public ICommonsList <DDDMappingRow> getAllRowsOfSyntax (@Nullable final String sSyntaxID)
  {
    final ICommonsList <DDDMappingRow> ret = new CommonsArrayList <> ();
    final VPSyntaxType aSyntax = VPJaxbHelper.findSyntax (m_aJaxb, sSyntaxID);
    if (aSyntax != null)
      _collectRowsRecursive (aSyntax.getId (), null, aSyntax.getSelect (), ret);
    return ret;
  }

  /**
   * @param sVESID
   *        The VESID to search. May be <code>null</code>.
   * @return All rows that determine exactly this VESID. Never <code>null</code>.
   */
  @NonNull
  @ReturnsMutableCopy
  public ICommonsList <DDDMappingRow> findRowsWithVESID (@Nullable final String sVESID)
  {
    return getAllRows ().getAll (x -> sVESID != null && sVESID.equals (x.getValue (EDDDDeterminedField.VESID)));
  }

  /**
   * @param aPath
   *        The path to search. May not be <code>null</code>.
   * @return The row at the end of the path or <code>null</code> if there is none.
   */
  @Nullable
  public DDDMappingRow getRow (@NonNull final DDDMappingPath aPath)
  {
    ValueEnforcer.notNull (aPath, "Path");
    final VPIfType aIf = VPJaxbHelper.findLeafIf (m_aJaxb, aPath);
    return aIf == null ? null : _createRow (aPath, aIf);
  }

  /**
   * Set a mapping. The <code>syntax</code>, <code>select</code> and <code>if</code> elements of
   * the path are created as needed. If the leaf already exists, its determined values and flags are
   * replaced by the ones of the row.
   *
   * @param aRow
   *        The row to set. May not be <code>null</code>.
   * @return {@link EChange}
   * @throws IllegalArgumentException
   *         if the path runs through an existing leaf, or ends at an existing condition that has
   *         nested selects
   */
  @NonNull
  public EChange setRow (@NonNull final DDDMappingRow aRow)
  {
    ValueEnforcer.notNull (aRow, "Row");

    final DDDMappingPath aPath = aRow.getPath ();
    final String sSyntaxID = aPath.getSyntaxID ();
    VPSyntaxType aSyntax = VPJaxbHelper.findSyntax (m_aJaxb, sSyntaxID);
    if (aSyntax == null)
    {
      aSyntax = new VPSyntaxType ();
      aSyntax.setId (sSyntaxID);
      m_aJaxb.getSyntax ().add (aSyntax);
    }

    final ICommonsList <Map.Entry <EDDDSourceField, String>> aConditions = new CommonsArrayList <> (aPath.getConditions ()
                                                                                                         .entrySet ());
    List <VPSelectType> aSelects = aSyntax.getSelect ();
    VPIfType aIf = null;
    for (int i = 0; i < aConditions.size (); ++i)
    {
      final Map.Entry <EDDDSourceField, String> aEntry = aConditions.get (i);
      if (aIf != null && VPJaxbHelper.isLeaf (aIf) && (aIf.hasSetEntries () || aIf.hasFlagEntries ()))
        throw new IllegalArgumentException ("Syntax '" +
                                            sSyntaxID +
                                            "', path " +
                                            aPath.getConditionsAsString () +
                                            ": the condition '" +
                                            aIf.getValue () +
                                            "' already has determined values or flags and cannot have nested selects");

      VPSelectType aSelect = VPJaxbHelper.findSelect (aSelects, aEntry.getKey ().getID ());
      if (aSelect == null)
      {
        aSelect = new VPSelectType ();
        aSelect.setId (aEntry.getKey ().getID ());
        aSelects.add (aSelect);
      }
      aIf = VPJaxbHelper.findIf (aSelect, aEntry.getValue ());
      if (aIf == null)
      {
        aIf = new VPIfType ();
        aIf.setValue (aEntry.getValue ());
        aSelect.getIf ().add (aIf);
      }
      aSelects = aIf.getSelect ();
    }

    if (!VPJaxbHelper.isLeaf (aIf))
      throw new IllegalArgumentException ("Syntax '" +
                                          sSyntaxID +
                                          "', path " +
                                          aPath.getConditionsAsString () +
                                          ": the last condition has nested selects and cannot have determined values or flags");

    final ICommonsList <VPSetType> aNewSets = new CommonsArrayList <> ();
    for (final Map.Entry <EDDDDeterminedField, String> aEntry : aRow.getValues ().entrySet ())
    {
      final VPSetType aSet = new VPSetType ();
      aSet.setId (aEntry.getKey ().getID ());
      aSet.setValue (aEntry.getValue ());
      aNewSets.add (aSet);
    }
    final ICommonsList <String> aNewFlags = new CommonsArrayList <> (aRow.getFlags ());
    if (aIf.getSet ().equals (aNewSets) && aIf.getFlag ().equals (aNewFlags))
      return EChange.UNCHANGED;

    aIf.getSet ().clear ();
    aIf.getSet ().addAll (aNewSets);
    aIf.getFlag ().clear ();
    aIf.getFlag ().addAll (aNewFlags);
    return EChange.CHANGED;
  }

  /**
   * Remove a mapping and prune all <code>if</code>, <code>select</code> and <code>syntax</code>
   * elements that are empty afterwards.
   *
   * @param aPath
   *        The path to remove. May not be <code>null</code>.
   * @return {@link EChange#CHANGED} if the mapping was found and removed.
   */
  @NonNull
  public EChange removeRow (@NonNull final DDDMappingPath aPath)
  {
    ValueEnforcer.notNull (aPath, "Path");
    return EChange.valueOf (VPJaxbHelper.removeLeaf (m_aJaxb, aPath));
  }

  /**
   * Set the <code>lastmod</code> attribute.
   *
   * @param aLastMod
   *        The new last modification date. May not be <code>null</code>.
   */
  public void touch (@NonNull final LocalDate aLastMod)
  {
    ValueEnforcer.notNull (aLastMod, "LastMod");
    m_aJaxb.setLastmod (XMLOffsetDate.of (aLastMod));
  }

  /**
   * Write the edited value provider list in the standard format. The output is validated against
   * the XML Schema.
   *
   * @param aRes
   *        The resource to write to. May not be <code>null</code>.
   * @return {@link ESuccess}
   */
  @NonNull
  public ESuccess write (@NonNull final IWritableResource aRes)
  {
    ValueEnforcer.notNull (aRes, "Resource");
    return new ValueProviderListMarshaller ().setFormattedOutput (true).write (m_aJaxb, aRes);
  }

  @Override
  public String toString ()
  {
    return new ToStringGenerator (null).append ("Jaxb", m_aJaxb).getToString ();
  }

  /**
   * Read a value provider list file, validating it against the XML Schema.
   *
   * @param aRes
   *        The resource to read. May not be <code>null</code>.
   * @param aErrorList
   *        The error list to be filled with the XML Schema errors. May not be <code>null</code>.
   * @return <code>null</code> if reading failed.
   */
  @Nullable
  public static DDDValueProviderListEditor read (@NonNull final IReadableResource aRes,
                                                 @NonNull final ErrorList aErrorList)
  {
    ValueEnforcer.notNull (aRes, "Resource");
    ValueEnforcer.notNull (aErrorList, "ErrorList");

    final ValueProvidersType aJaxb = new ValueProviderListMarshaller ().setCollectErrors (aErrorList).read (aRes);
    return aJaxb == null ? null : new DDDValueProviderListEditor (aJaxb);
  }

  /**
   * Read a value provider list file, validating it against the XML Schema.
   *
   * @param aRes
   *        The resource to read. May not be <code>null</code>.
   * @return The editor and never <code>null</code>.
   * @throws IllegalArgumentException
   *         if the resource cannot be read or is invalid
   */
  @NonNull
  public static DDDValueProviderListEditor read (@NonNull final IReadableResource aRes)
  {
    final ErrorList aErrorList = new ErrorList ();
    final DDDValueProviderListEditor ret = read (aRes, aErrorList);
    if (ret == null)
      throw new IllegalArgumentException ("Failed to read DDD value provider list from '" +
                                          aRes.getPath () +
                                          "':\n" +
                                          aErrorList);
    return ret;
  }

  /**
   * Create a new editor for an empty value provider list. Note: an empty value provider list
   * cannot be written because the XML Schema requires at least one syntax.
   *
   * @param aLastMod
   *        The last modification date. May not be <code>null</code>.
   * @return The new editor and never <code>null</code>.
   */
  @NonNull
  public static DDDValueProviderListEditor createEmpty (@NonNull final LocalDate aLastMod)
  {
    ValueEnforcer.notNull (aLastMod, "LastMod");
    final ValueProvidersType aJaxb = new ValueProvidersType ();
    aJaxb.setLastmod (XMLOffsetDate.of (aLastMod));
    return new DDDValueProviderListEditor (aJaxb);
  }
}

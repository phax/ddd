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
import java.util.Locale;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.string.StringImplode;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.CommonsHashMap;
import com.helger.collection.commons.ICommonsList;
import com.helger.collection.commons.ICommonsMap;
import com.helger.datetime.xml.XMLOffsetDate;
import com.helger.ddd.model.DDDSyntax;
import com.helger.ddd.model.DDDSyntaxList;
import com.helger.ddd.model.DDDValueProviderList;
import com.helger.ddd.model.DDDValueProviderPerSyntax;
import com.helger.ddd.model.jaxb.SyntaxListMarshaller;
import com.helger.ddd.model.jaxb.ValueProviderListMarshaller;
import com.helger.ddd.model.jaxb.syntax1.SyntaxType;
import com.helger.ddd.model.jaxb.syntax1.SyntaxesType;
import com.helger.ddd.model.jaxb.vp1.VPIfType;
import com.helger.ddd.model.jaxb.vp1.VPSelectType;
import com.helger.ddd.model.jaxb.vp1.VPSetType;
import com.helger.ddd.model.jaxb.vp1.VPSyntaxType;
import com.helger.ddd.model.jaxb.vp1.ValueProvidersType;
import com.helger.diagnostics.error.SingleError;
import com.helger.diagnostics.error.list.ErrorList;
import com.helger.io.resource.IReadableResource;

/**
 * Applies a {@link DDDCustomization} to its base. The merge happens on the JAXB trees, before any
 * runtime object exists, in a fixed order: base, removals, syntaxes, value providers, lastmod and
 * finally the creation of the runtime lists via <code>createFromJaxb</code>, so that all existing
 * consistency checks apply to the final state.
 *
 * @author Philip Helger
 * @since 1.0.0
 */
@NotThreadSafe
public final class DDDCustomizer
{
  private final DDDCustomization m_aCustom;
  private final EDDDConflictPolicy m_eConflictPolicy;
  private final ErrorList m_aErrorList;
  private final ICommonsList <DDDCustomChange> m_aChanges = new CommonsArrayList <> ();

  private DDDCustomizer (@NonNull final DDDCustomization aCustom, @NonNull final ErrorList aErrorList)
  {
    m_aCustom = aCustom;
    m_eConflictPolicy = aCustom.getConflictPolicy ();
    m_aErrorList = aErrorList;
  }

  @NonNull
  private static String _getText (@Nullable final String sSyntaxID,
                                  @Nullable final String sPath,
                                  @NonNull final String sMsg)
  {
    final StringBuilder aSB = new StringBuilder ();
    if (sSyntaxID != null)
    {
      aSB.append ("Syntax '").append (sSyntaxID).append ('\'');
      if (sPath != null)
        aSB.append (", path ").append (sPath);
      aSB.append (": ");
    }
    return aSB.append (sMsg).toString ();
  }

  private void _error (@Nullable final IReadableResource aRes,
                       @Nullable final String sSyntaxID,
                       @Nullable final String sPath,
                       @NonNull final String sMsg,
                       @Nullable final Throwable t)
  {
    m_aErrorList.add (SingleError.builderError ()
                                 .errorLocation (aRes == null ? null : aRes.getPath ())
                                 .errorFieldName (sSyntaxID)
                                 .errorText (_getText (sSyntaxID, sPath, sMsg))
                                 .linkedException (t)
                                 .build ());
  }

  private void _info (@Nullable final IReadableResource aRes,
                      @Nullable final String sSyntaxID,
                      @Nullable final String sPath,
                      @NonNull final String sMsg)
  {
    m_aErrorList.add (SingleError.builderInfo ()
                                 .errorLocation (aRes == null ? null : aRes.getPath ())
                                 .errorFieldName (sSyntaxID)
                                 .errorText (_getText (sSyntaxID, sPath, sMsg))
                                 .build ());
  }

  private void _change (@NonNull final EDDDCustomChangeType eType,
                        @NonNull final String sSyntaxID,
                        @Nullable final String sPath,
                        @NonNull final String sMsg)
  {
    m_aChanges.add (new DDDCustomChange (eType, sSyntaxID, sPath == null ? sMsg : sPath + ": " + sMsg));
  }

  @Nullable
  private SyntaxesType _readSyntaxes (@NonNull final IReadableResource aRes)
  {
    final ErrorList aReadErrors = new ErrorList ();
    final SyntaxesType ret = new SyntaxListMarshaller ().setCollectErrors (aReadErrors).read (aRes);
    for (final var aError : aReadErrors)
      m_aErrorList.add (SingleError.builder (aError).errorLocation (aRes.getPath ()).build ());
    if (ret == null && aReadErrors.containsNoError ())
      _error (aRes, null, null, "Failed to read the syntax list", null);
    return ret;
  }

  @Nullable
  private ValueProvidersType _readValueProviders (@NonNull final IReadableResource aRes)
  {
    final ErrorList aReadErrors = new ErrorList ();
    final ValueProvidersType ret = new ValueProviderListMarshaller ().setCollectErrors (aReadErrors).read (aRes);
    for (final var aError : aReadErrors)
      m_aErrorList.add (SingleError.builder (aError).errorLocation (aRes.getPath ()).build ());
    if (ret == null && aReadErrors.containsNoError ())
      _error (aRes, null, null, "Failed to read the value provider list", null);
    return ret;
  }

  private void _checkCustomSyntaxes (@NonNull final IReadableResource aRes, @NonNull final SyntaxesType aCustom)
  {
    for (final SyntaxType aSyntax : aCustom.getSyntax ())
      try
      {
        // Checks field IDs, mandatory getters, non-empty name and compiles all XPaths
        DDDSyntax.createFromJaxb (aSyntax);
      }
      catch (final RuntimeException ex)
      {
        _error (aRes, aSyntax.getId (), null, "Invalid syntax definition: " + ex.getMessage (), ex);
      }
  }

  private void _checkCustomValueProviders (@NonNull final IReadableResource aRes,
                                           @NonNull final ValueProvidersType aCustom)
  {
    for (final VPSyntaxType aSyntax : aCustom.getSyntax ())
      try
      {
        // Checks select and set IDs, duplicate conditions and the if content
        DDDValueProviderPerSyntax.createFromJaxb (aSyntax);
      }
      catch (final RuntimeException ex)
      {
        _error (aRes, aSyntax.getId (), null, "Invalid value provider definition: " + ex.getMessage (), ex);
      }
  }

  private void _applyRemovals (@NonNull final SyntaxesType aSyntaxes, @NonNull final ValueProvidersType aVPs)
  {
    for (final String sSyntaxID : m_aCustom.getAllRemovedSyntaxIDs ())
    {
      final boolean bSyntaxRemoved = aSyntaxes.getSyntax ().removeIf (x -> x.getId ().equals (sSyntaxID));
      final boolean bVPRemoved = aVPs.getSyntax ().removeIf (x -> x.getId ().equals (sSyntaxID));
      if (bSyntaxRemoved || bVPRemoved)
        _change (EDDDCustomChangeType.REMOVED, sSyntaxID, null, "Syntax removed");
      else
        _error (null, sSyntaxID, null, "Cannot remove the syntax, because the base does not contain it", null);
    }

    for (final DDDMappingPath aPath : m_aCustom.getAllRemovedMappings ())
    {
      final String sPath = aPath.getConditionsAsString ();
      if (VPJaxbHelper.removeLeaf (aVPs, aPath))
        _change (EDDDCustomChangeType.REMOVED, aPath.getSyntaxID (), sPath, "Mapping removed");
      else
        _error (null,
                aPath.getSyntaxID (),
                sPath,
                "Cannot remove the mapping, because the base does not contain it",
                null);
    }
  }

  private void _mergeSyntaxes (@NonNull final IReadableResource aRes,
                               @NonNull final SyntaxesType aBase,
                               @NonNull final SyntaxesType aCustom)
  {
    final List <SyntaxType> aBaseList = aBase.getSyntax ();
    for (final SyntaxType aCustomSyntax : aCustom.getSyntax ())
    {
      final String sSyntaxID = aCustomSyntax.getId ();
      int nIndex = -1;
      for (int i = 0; i < aBaseList.size (); ++i)
        if (aBaseList.get (i).getId ().equals (sSyntaxID))
        {
          nIndex = i;
          break;
        }

      if (nIndex < 0)
      {
        aBaseList.add (aCustomSyntax.clone ());
        _change (EDDDCustomChangeType.ADDED, sSyntaxID, null, "Syntax added");
      }
      else
        if (m_eConflictPolicy == EDDDConflictPolicy.FAIL)
          _error (aRes, sSyntaxID, null, "The syntax is already contained in the base", null);
        else
        {
          aBaseList.set (nIndex, aCustomSyntax.clone ());
          _info (aRes, sSyntaxID, null, "The syntax of the base is replaced");
          _change (EDDDCustomChangeType.REPLACED, sSyntaxID, null, "Syntax replaced");
        }
    }
  }

  @NonNull
  private static String _getChildPath (@Nullable final String sParentPath,
                                       @NonNull final String sFieldID,
                                       @NonNull final String sValue)
  {
    final String sCondition = "[" + sFieldID + "=" + sValue + "]";
    return sParentPath == null ? sCondition : sParentPath + " > " + sCondition;
  }

  private void _mergeLeafIfs (@NonNull final IReadableResource aRes,
                              @NonNull final String sSyntaxID,
                              @NonNull final String sPath,
                              @NonNull final VPIfType aBaseIf,
                              @NonNull final VPIfType aCustomIf)
  {
    for (final VPSetType aCustomSet : aCustomIf.getSet ())
    {
      final String sFieldID = aCustomSet.getId ();
      final VPSetType aBaseSet = VPJaxbHelper.findSet (aBaseIf, sFieldID);
      if (aBaseSet == null)
      {
        aBaseIf.getSet ().add (aCustomSet.clone ());
        _change (EDDDCustomChangeType.ADDED, sSyntaxID, sPath, "Value '" + sFieldID + "' added");
      }
      else
        if (aBaseSet.getValue ().trim ().equals (aCustomSet.getValue ().trim ()))
        {
          if (m_eConflictPolicy == EDDDConflictPolicy.FAIL)
            _info (aRes, sSyntaxID, sPath, "The value '" + sFieldID + "' is identical to the base");
        }
        else
          if (m_eConflictPolicy == EDDDConflictPolicy.FAIL)
            _error (aRes,
                    sSyntaxID,
                    sPath,
                    "The value '" +
                           sFieldID +
                           "' is different from the base ('" +
                           aCustomSet.getValue ().trim () +
                           "' vs. '" +
                           aBaseSet.getValue ().trim () +
                           "')",
                    null);
          else
          {
            final String sMsg = "Value '" +
                                sFieldID +
                                "' overridden from '" +
                                aBaseSet.getValue ().trim () +
                                "' to '" +
                                aCustomSet.getValue ().trim () +
                                "'";
            aBaseSet.setValue (aCustomSet.getValue ());
            _info (aRes, sSyntaxID, sPath, sMsg);
            _change (EDDDCustomChangeType.OVERRIDDEN, sSyntaxID, sPath, sMsg);
          }
    }

    // Flags are always united
    for (final String sFlag : aCustomIf.getFlag ())
    {
      final String sTrimmedFlag = sFlag.trim ();
      if (!aBaseIf.getFlag ().stream ().anyMatch (x -> x.trim ().equals (sTrimmedFlag)))
      {
        aBaseIf.getFlag ().add (sFlag);
        _change (EDDDCustomChangeType.ADDED, sSyntaxID, sPath, "Flag '" + sTrimmedFlag + "' added");
      }
    }
  }

  private void _mergeSelectsRecursive (@NonNull final IReadableResource aRes,
                                       @NonNull final String sSyntaxID,
                                       @Nullable final String sParentPath,
                                       @NonNull final List <VPSelectType> aBaseSelects,
                                       @NonNull final List <VPSelectType> aCustomSelects)
  {
    for (final VPSelectType aCustomSelect : aCustomSelects)
    {
      final String sFieldID = aCustomSelect.getId ();
      final VPSelectType aBaseSelect = VPJaxbHelper.findSelect (aBaseSelects, sFieldID);
      if (aBaseSelect == null)
      {
        aBaseSelects.add (aCustomSelect.clone ());
        _change (EDDDCustomChangeType.ADDED,
                 sSyntaxID,
                 sParentPath,
                 "Select on '" + sFieldID + "' with " + aCustomSelect.getIfCount () + " condition(s) added");
        continue;
      }

      final List <VPIfType> aBaseIfs = aBaseSelect.getIf ();
      for (final VPIfType aCustomIf : aCustomSelect.getIf ())
      {
        final String sPath = _getChildPath (sParentPath, sFieldID, aCustomIf.getValue ());
        final VPIfType aBaseIf = VPJaxbHelper.findIf (aBaseSelect, aCustomIf.getValue ());
        if (aBaseIf == null)
        {
          aBaseIfs.add (aCustomIf.clone ());
          _change (EDDDCustomChangeType.ADDED, sSyntaxID, sPath, "Condition added");
          continue;
        }

        final boolean bBaseLeaf = VPJaxbHelper.isLeaf (aBaseIf);
        final boolean bCustomLeaf = VPJaxbHelper.isLeaf (aCustomIf);
        if (bBaseLeaf && bCustomLeaf)
          _mergeLeafIfs (aRes, sSyntaxID, sPath, aBaseIf, aCustomIf);
        else
          if (!bBaseLeaf && !bCustomLeaf)
            _mergeSelectsRecursive (aRes, sSyntaxID, sPath, aBaseIf.getSelect (), aCustomIf.getSelect ());
          else
            if (m_eConflictPolicy == EDDDConflictPolicy.FAIL)
              _error (aRes,
                      sSyntaxID,
                      sPath,
                      "Cannot merge a condition with determined values or flags with a condition with nested selects",
                      null);
            else
            {
              aBaseIfs.set (aBaseIfs.indexOf (aBaseIf), aCustomIf.clone ());
              _info (aRes, sSyntaxID, sPath, "The condition of the base is replaced as a whole");
              _change (EDDDCustomChangeType.REPLACED, sSyntaxID, sPath, "Condition replaced");
            }
      }
    }
  }

  private void _mergeValueProviders (@NonNull final IReadableResource aRes,
                                     @NonNull final ValueProvidersType aBase,
                                     @NonNull final ValueProvidersType aCustom)
  {
    for (final VPSyntaxType aCustomSyntax : aCustom.getSyntax ())
    {
      final String sSyntaxID = aCustomSyntax.getId ();
      final VPSyntaxType aBaseSyntax = VPJaxbHelper.findSyntax (aBase, sSyntaxID);
      if (aBaseSyntax == null)
      {
        aBase.getSyntax ().add (aCustomSyntax.clone ());
        _change (EDDDCustomChangeType.ADDED, sSyntaxID, null, "Value providers added");
      }
      else
        _mergeSelectsRecursive (aRes, sSyntaxID, null, aBaseSyntax.getSelect (), aCustomSyntax.getSelect ());
    }
  }

  @Nullable
  private static LocalDate _getLater (@Nullable final XMLOffsetDate aDate1, @Nullable final XMLOffsetDate aDate2)
  {
    final LocalDate a1 = aDate1 == null ? null : aDate1.toLocalDate ();
    final LocalDate a2 = aDate2 == null ? null : aDate2.toLocalDate ();
    if (a1 == null)
      return a2;
    if (a2 == null)
      return a1;
    return a1.isAfter (a2) ? a1 : a2;
  }

  private void _checkEffective (@NonNull final SyntaxesType aSyntaxes,
                                @NonNull final DDDSyntaxList aSyntaxList,
                                @NonNull final DDDValueProviderList aVPList)
  {
    // Every value provider syntax ID must exist
    for (final String sSyntaxID : aVPList.valueProvidersPerSyntaxes ().keySet ())
      if (aSyntaxList.getSyntaxOfID (sSyntaxID) == null)
        _error (null,
                sSyntaxID,
                null,
                "The value providers reference a syntax that is not contained in the effective syntax list",
                null);

    // findMatchingSyntax returns the first hit, so a duplicate would silently hide one syntax
    final ICommonsMap <String, String> aNsRootToID = new CommonsHashMap <> ();
    for (final SyntaxType aSyntax : aSyntaxes.getSyntax ())
    {
      final String sKey = aSyntax.getNsuri ().trim () + "#" + aSyntax.getRoot ().trim ();
      final String sOtherID = aNsRootToID.get (sKey);
      if (sOtherID != null)
        _error (null,
                aSyntax.getId (),
                null,
                "The namespace URI '" +
                                     aSyntax.getNsuri ().trim () +
                                     "' and root element '" +
                                     aSyntax.getRoot ().trim () +
                                     "' are also used by syntax '" +
                                     sOtherID +
                                     "'",
                null);
      else
        aNsRootToID.put (sKey, aSyntax.getId ());
    }
  }

  @Nullable
  private DDDCustomResult _apply ()
  {
    // Base
    final IReadableResource aBaseSyntaxRes = m_aCustom.getEffectiveBaseSyntaxResource ();
    final SyntaxesType aSyntaxes = aBaseSyntaxRes == null ? new SyntaxesType () : _readSyntaxes (aBaseSyntaxRes);
    final IReadableResource aBaseVPRes = m_aCustom.getEffectiveBaseValueProviderResource ();
    final ValueProvidersType aVPs = aBaseVPRes == null ? new ValueProvidersType () : _readValueProviders (aBaseVPRes);

    // Custom files
    final IReadableResource aCustomSyntaxRes = m_aCustom.getSyntaxResource ();
    final SyntaxesType aCustomSyntaxes = aCustomSyntaxRes == null ? null : _readSyntaxes (aCustomSyntaxRes);
    final IReadableResource aCustomVPRes = m_aCustom.getValueProviderResource ();
    final ValueProvidersType aCustomVPs = aCustomVPRes == null ? null : _readValueProviders (aCustomVPRes);

    // Report all reading errors at once
    if (m_aErrorList.containsAtLeastOneError ())
      return null;

    // Each custom entry on its own
    if (aCustomSyntaxes != null)
      _checkCustomSyntaxes (aCustomSyntaxRes, aCustomSyntaxes);
    if (aCustomVPs != null)
      _checkCustomValueProviders (aCustomVPRes, aCustomVPs);
    if (m_aErrorList.containsAtLeastOneError ())
      return null;

    // Removals
    _applyRemovals (aSyntaxes, aVPs);

    // Syntaxes
    if (aCustomSyntaxes != null)
      _mergeSyntaxes (aCustomSyntaxRes, aSyntaxes, aCustomSyntaxes);

    // Value providers
    if (aCustomVPs != null)
      _mergeValueProviders (aCustomVPRes, aVPs, aCustomVPs);

    // lastmod
    LocalDate aSyntaxLastMod = _getLater (aSyntaxes.getLastmod (),
                                          aCustomSyntaxes == null ? null : aCustomSyntaxes.getLastmod ());
    LocalDate aVPLastMod = _getLater (aVPs.getLastmod (), aCustomVPs == null ? null : aCustomVPs.getLastmod ());
    // Only with an empty base and without a custom file of that kind
    if (aSyntaxLastMod == null)
      aSyntaxLastMod = aVPLastMod;
    if (aVPLastMod == null)
      aVPLastMod = aSyntaxLastMod;
    if (aSyntaxLastMod == null)
    {
      _error (null, null, null, "Neither a base nor a custom file is present, so no 'lastmod' can be determined", null);
      return null;
    }
    aSyntaxes.setLastmod (XMLOffsetDate.of (aSyntaxLastMod));
    aVPs.setLastmod (XMLOffsetDate.of (aVPLastMod));

    if (m_aErrorList.containsAtLeastOneError ())
      return null;

    // Build
    final DDDSyntaxList aSyntaxList;
    final DDDValueProviderList aVPList;
    try
    {
      aSyntaxList = DDDSyntaxList.createFromJaxb (aSyntaxes);
      aVPList = DDDValueProviderList.createFromJaxb (aVPs);
    }
    catch (final RuntimeException ex)
    {
      _error (null, null, null, "Failed to create the effective lists: " + ex.getMessage (), ex);
      return null;
    }

    _checkEffective (aSyntaxes, aSyntaxList, aVPList);
    if (m_aErrorList.containsAtLeastOneError ())
      return null;

    return new DDDCustomResult (aSyntaxes, aVPs, aSyntaxList, aVPList, m_aChanges);
  }

  /**
   * Apply a customization to its base, collecting all errors.
   *
   * @param aCustom
   *        The customization to apply. May not be <code>null</code>.
   * @param aErrorList
   *        The error list to fill. Receives errors and, for informational purposes, the entries
   *        that were overridden. May not be <code>null</code>.
   * @return <code>null</code> if at least one error occurred.
   */
  @Nullable
  public static DDDCustomResult apply (@NonNull final DDDCustomization aCustom, @NonNull final ErrorList aErrorList)
  {
    ValueEnforcer.notNull (aCustom, "Custom");
    ValueEnforcer.notNull (aErrorList, "ErrorList");

    return new DDDCustomizer (aCustom, aErrorList)._apply ();
  }

  /**
   * Apply a customization to its base.
   *
   * @param aCustom
   *        The customization to apply. May not be <code>null</code>.
   * @return The result and never <code>null</code>.
   * @throws IllegalStateException
   *         if the customization cannot be applied. The message contains all errors.
   */
  @NonNull
  public static DDDCustomResult apply (@NonNull final DDDCustomization aCustom)
  {
    final ErrorList aErrorList = new ErrorList ();
    final DDDCustomResult ret = apply (aCustom, aErrorList);
    if (ret == null)
      throw new IllegalStateException ("Failed to apply the DDD customization:\n" +
                                       StringImplode.imploder ()
                                                    .source (aErrorList.getAllFailures (),
                                                             x -> x.getAsString (Locale.ROOT))
                                                    .separator ('\n')
                                                    .build ());
    return ret;
  }
}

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

import java.util.function.Predicate;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.ddd.model.EDDDDeterminedField;
import com.helger.diagnostics.error.SingleError;
import com.helger.diagnostics.error.list.ErrorList;
import com.helger.io.resource.IReadableResource;

/**
 * Validates a {@link DDDCustomization} before it is used. The checks are:
 * <ol>
 * <li>XML Schema validity of all files</li>
 * <li>Each custom syntax can be converted (field IDs, mandatory getters, non-empty name, all XPath
 * expressions compile)</li>
 * <li>Each custom value provider syntax can be converted (select and set IDs, conditions)</li>
 * <li>Removal targets exist in the base</li>
 * <li>Conflicts with the base: errors under {@link EDDDConflictPolicy#FAIL}, listed as info under
 * {@link EDDDConflictPolicy#CUSTOM_WINS}</li>
 * <li>The effective lists can be created, every value provider syntax ID exists in the effective
 * syntax list, and no two effective syntaxes share the namespace URI and root element name</li>
 * <li>Optionally, every VESID in the custom value provider file is known to the provided
 * checker</li>
 * </ol>
 * Error messages name the file (as the error location), the syntax ID (as the error field name)
 * and, where applicable, the condition path.
 *
 * @author Philip Helger
 * @since 0.9.5
 */
@NotThreadSafe
public class DDDCustomValidator
{
  private Predicate <String> m_aVESIDChecker;

  public DDDCustomValidator ()
  {}

  private void _checkVESIDs (@NonNull final IReadableResource aRes, @NonNull final ErrorList aErrorList)
  {
    // Was already read successfully before
    final DDDValueProviderListEditor aEditor = DDDValueProviderListEditor.read (aRes, new ErrorList ());
    if (aEditor == null)
      return;

    for (final DDDMappingRow aRow : aEditor.getAllRows ())
    {
      final String sVESID = aRow.getValue (EDDDDeterminedField.VESID);
      if (sVESID != null && !m_aVESIDChecker.test (sVESID.trim ()))
        aErrorList.add (SingleError.builderError ()
                                   .errorLocation (aRes.getPath ())
                                   .errorFieldName (aRow.getPath ().getSyntaxID ())
                                   .errorText ("Syntax '" +
                                               aRow.getPath ().getSyntaxID () +
                                               "', path " +
                                               aRow.getPath ().getConditionsAsString () +
                                               ": the VESID '" +
                                               sVESID.trim () +
                                               "' is unknown")
                                   .build ());
    }
  }

  /**
   * @return The VESID checker. May be <code>null</code>.
   */
  @Nullable
  public Predicate <String> getVESIDChecker ()
  {
    return m_aVESIDChecker;
  }

  /**
   * Set an optional VESID checker, e.g. based on a phive validation executor set registry. This
   * keeps phive out of the dependencies of this module.
   *
   * @param aVESIDChecker
   *        A predicate that returns <code>true</code> if the provided VESID is known. May be
   *        <code>null</code> to disable the check.
   * @return this for chaining
   */
  @NonNull
  public DDDCustomValidator setVESIDChecker (@Nullable final Predicate <String> aVESIDChecker)
  {
    m_aVESIDChecker = aVESIDChecker;
    return this;
  }

  /**
   * Validate a customization and return the result if it is valid.
   *
   * @param aCustom
   *        The customization to validate. May not be <code>null</code>.
   * @param aErrorList
   *        The error list to fill. May not be <code>null</code>.
   * @return The result of applying the customization, or <code>null</code> if at least one error
   *         occurred.
   */
  @Nullable
  public DDDCustomResult validate (@NonNull final DDDCustomization aCustom, @NonNull final ErrorList aErrorList)
  {
    ValueEnforcer.notNull (aCustom, "Custom");
    ValueEnforcer.notNull (aErrorList, "ErrorList");

    final DDDCustomResult ret = DDDCustomizer.apply (aCustom, aErrorList);
    if (ret == null)
      return null;

    if (m_aVESIDChecker != null && aCustom.getValueProviderResource () != null)
    {
      final int nOldErrors = aErrorList.getAllErrors ().size ();
      _checkVESIDs (aCustom.getValueProviderResource (), aErrorList);
      if (aErrorList.getAllErrors ().size () > nOldErrors)
        return null;
    }
    return ret;
  }

  /**
   * Validate a customization.
   *
   * @param aCustom
   *        The customization to validate. May not be <code>null</code>.
   * @return The list with all errors and infos. Never <code>null</code>.
   */
  @NonNull
  public ErrorList validate (@NonNull final DDDCustomization aCustom)
  {
    final ErrorList ret = new ErrorList ();
    validate (aCustom, ret);
    return ret;
  }
}

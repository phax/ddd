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

import java.io.File;
import java.util.Map;

import org.jspecify.annotations.NonNull;

import com.helger.base.string.StringImplode;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.ICommonsList;
import com.helger.ddd.model.DDDSyntax;
import com.helger.ddd.model.DDDSyntaxList;
import com.helger.ddd.model.DDDValueProviderList;
import com.helger.ddd.model.DDDValueProviderPerSyntax.ISelectorCallback;
import com.helger.ddd.model.EDDDDeterminedField;
import com.helger.ddd.model.VPSourceValue;
import com.helger.io.file.FileOperationManager;
import com.helger.io.resource.ClassPathResource;
import com.helger.io.resource.IReadableResource;

/**
 * Test helper: comparable representations of the runtime lists, which have no
 * <code>equals</code>.
 *
 * @author Philip Helger
 */
final class DDDCustomTestHelper
{
  static final IReadableResource CUSTOM_SYNTAXES = new ClassPathResource ("external/custom/custom-syntaxes.xml");
  static final IReadableResource CUSTOM_VPS = new ClassPathResource ("external/custom/custom-value-providers.xml");
  static final IReadableResource OVERRIDE_SYNTAXES = new ClassPathResource ("external/custom/override-syntaxes.xml");
  static final IReadableResource OVERRIDE_VPS = new ClassPathResource ("external/custom/override-value-providers.xml");

  private DDDCustomTestHelper ()
  {}

  @NonNull
  private static String _getSourceValues (@NonNull final ICommonsList <VPSourceValue> aSourceValues)
  {
    return StringImplode.imploder ()
                        .source (aSourceValues, x -> x.getSourceField ().getID () + "=" + x.getSourceValue ())
                        .separator (" > ")
                        .build ();
  }

  /**
   * @param aVPL
   *        The value provider list. May not be <code>null</code>.
   * @return All determined values and flags as sorted lines.
   */
  @NonNull
  static ICommonsList <String> getFlattened (@NonNull final DDDValueProviderList aVPL)
  {
    final ICommonsList <String> ret = new CommonsArrayList <> ();
    for (final var aEntry : aVPL.valueProvidersPerSyntaxes ().entrySet ())
    {
      final String sSyntaxID = aEntry.getKey ();
      aEntry.getValue ().forEachSelector (new ISelectorCallback ()
      {
        public void acceptDeterminedValue (final ICommonsList <VPSourceValue> aSourceValues,
                                           final EDDDDeterminedField eDeterminedField,
                                           final String sDeterminedValue)
        {
          ret.add (sSyntaxID +
                   " | " +
                   _getSourceValues (aSourceValues) +
                   " | " +
                   eDeterminedField.getID () +
                   "=" +
                   sDeterminedValue);
        }

        public void acceptFlag (final ICommonsList <VPSourceValue> aSourceValues, final String sFlag)
        {
          ret.add (sSyntaxID + " | " + _getSourceValues (aSourceValues) + " | flag=" + sFlag);
        }
      });
    }
    return ret.getSortedInline (String::compareTo);
  }

  /**
   * @param aSL
   *        The syntax list. May not be <code>null</code>.
   * @return All syntaxes as sorted lines.
   */
  @NonNull
  static ICommonsList <String> getFlattened (@NonNull final DDDSyntaxList aSL)
  {
    final ICommonsList <String> ret = new CommonsArrayList <> ();
    for (final Map.Entry <String, DDDSyntax> aEntry : aSL.getAllSyntaxes ().entrySet ())
    {
      final DDDSyntax aSyntax = aEntry.getValue ();
      final StringBuilder aSB = new StringBuilder ();
      aSB.append (aEntry.getKey ())
         .append (" | ")
         .append (aSyntax.getRootElementNamespaceURI ())
         .append (" | ")
         .append (aSyntax.getRootElementLocalName ())
         .append (" | ")
         .append (aSyntax.getName ())
         .append (" | ")
         .append (aSyntax.getVersion ());
      for (final var aGetter : aSyntax.getAllGetters ().getSortedByKey (Enum::compareTo).entrySet ())
        aSB.append (" | ").append (aGetter.getKey ().getID ()).append ('=').append (aGetter.getValue ());
      ret.add (aSB.toString ());
    }
    return ret.getSortedInline (String::compareTo);
  }

  /**
   * @param sName
   *        The local directory name below <code>target</code>.
   * @return A new empty directory. Never <code>null</code>.
   */
  @NonNull
  static File getEmptyTargetDir (@NonNull final String sName)
  {
    final File aDir = new File ("target/" + sName);
    FileOperationManager.INSTANCE.deleteDirRecursiveIfExisting (aDir);
    FileOperationManager.INSTANCE.createDirRecursive (aDir);
    return aDir;
  }
}

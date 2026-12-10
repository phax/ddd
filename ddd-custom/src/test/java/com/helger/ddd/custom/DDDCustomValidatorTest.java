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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Locale;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.junit.Test;

import com.helger.diagnostics.error.IError;
import com.helger.diagnostics.error.list.ErrorList;
import com.helger.diagnostics.error.list.IErrorList;
import com.helger.io.resource.ClassPathResource;

/**
 * Test class for class {@link DDDCustomValidator}. One bad fixture per check.
 *
 * @author Philip Helger
 */
public final class DDDCustomValidatorTest
{
  @NonNull
  private static ClassPathResource _bad (@NonNull final String sFilename)
  {
    return new ClassPathResource ("external/custom/bad/" + sFilename);
  }

  /**
   * Check that there is exactly one error, located in the provided file, naming the syntax ID and
   * containing the provided text.
   */
  private static void _assertSingleError (@NonNull final ErrorList aErrorList,
                                          @NonNull final String sFilename,
                                          @Nullable final String sSyntaxID,
                                          @NonNull final String sTextPart)
  {
    final IErrorList aErrors = aErrorList.getAllErrors ();
    assertEquals (aErrorList.toString (), 1, aErrors.size ());
    final IError aError = aErrors.getFirstOrNull ();
    assertTrue (aError.toString (), aError.getErrorLocation ().getResourceID ().endsWith (sFilename));
    final String sText = aError.getErrorText (Locale.ROOT);
    if (sSyntaxID != null)
    {
      assertEquals (sSyntaxID, aError.getErrorFieldName ());
      assertTrue (sText, sText.contains ("Syntax '" + sSyntaxID + "'"));
    }
    assertTrue (sText, sText.contains (sTextPart));
  }

  @Test
  public void testValid ()
  {
    final ErrorList aErrors = new DDDCustomValidator ().validate (new DDDCustomization ().setSyntaxResource (DDDCustomTestHelper.CUSTOM_SYNTAXES)
                                                                                         .setValueProviderResource (DDDCustomTestHelper.CUSTOM_VPS));
    assertTrue (aErrors.toString (), aErrors.containsNoError ());
  }

  @Test
  public void testXSDInvalid ()
  {
    final ErrorList aErrors = new DDDCustomValidator ().validate (new DDDCustomization ().setSyntaxResource (_bad ("invalid-xsd-syntaxes.xml")));
    assertTrue (aErrors.containsAtLeastOneError ());
    for (final IError aError : aErrors.getAllErrors ())
      assertTrue (aError.toString (),
                  aError.getErrorLocation ().getResourceID ().endsWith ("invalid-xsd-syntaxes.xml"));
  }

  @Test
  public void testUnknownGetter ()
  {
    final ErrorList aErrors = new DDDCustomValidator ().validate (new DDDCustomization ().setSyntaxResource (_bad ("unknown-getter-syntaxes.xml")));
    _assertSingleError (aErrors, "unknown-getter-syntaxes.xml", "acme-invoice", "SellerTaxID");
  }

  @Test
  public void testInvalidXPath ()
  {
    final ErrorList aErrors = new DDDCustomValidator ().validate (new DDDCustomization ().setSyntaxResource (_bad ("invalid-xpath-syntaxes.xml")));
    _assertSingleError (aErrors, "invalid-xpath-syntaxes.xml", "acme-invoice", "XPath");
  }

  @Test
  public void testDuplicateNamespaceAndRoot ()
  {
    final ErrorList aErrors = new DDDCustomValidator ().validate (new DDDCustomization ().setSyntaxResource (_bad ("duplicate-nsroot-syntaxes.xml")));
    final IErrorList aFailures = aErrors.getAllErrors ();
    assertEquals (aErrors.toString (), 1, aFailures.size ());
    final String sText = aFailures.getFirstOrNull ().getErrorText (Locale.ROOT);
    assertTrue (sText, sText.contains ("acme-ubl-invoice"));
    assertTrue (sText, sText.contains ("ubl2-invoice"));
  }

  @Test
  public void testUnknownValueProviderSyntax ()
  {
    final ErrorList aErrors = new DDDCustomValidator ().validate (new DDDCustomization ().setValueProviderResource (_bad ("unknown-syntax-value-providers.xml")));
    final IErrorList aFailures = aErrors.getAllErrors ();
    assertEquals (aErrors.toString (), 1, aFailures.size ());
    assertEquals ("does-not-exist", aFailures.getFirstOrNull ().getErrorFieldName ());
  }

  @Test
  public void testUnknownSetID ()
  {
    final ErrorList aErrors = new DDDCustomValidator ().validate (new DDDCustomization ().setValueProviderResource (_bad ("unknown-set-value-providers.xml")));
    _assertSingleError (aErrors, "unknown-set-value-providers.xml", "ubl2-invoice", "ValidationID");
  }

  @Test
  public void testConflictUnderFail ()
  {
    final ErrorList aErrors = new DDDCustomValidator ().validate (new DDDCustomization ().setValueProviderResource (DDDCustomTestHelper.OVERRIDE_VPS));
    final IErrorList aFailures = aErrors.getAllErrors ();
    assertEquals (aErrors.toString (), 2, aFailures.size ());
    final String sText = aFailures.findFirst (x -> "cii".equals (x.getErrorFieldName ())).getErrorText (Locale.ROOT);
    assertTrue (sText,
                sText.contains ("path [CustomizationID=urn:cen.eu:en16931:2017#compliant#urn:fdc:peppol.eu:2017:poacc:billing:3.0]"));
    assertTrue (sText, sText.contains ("de.xrechnung:cii:3.0.2"));

    // The same file is fine with CUSTOM_WINS, and the overrides are listed as info
    final ErrorList aErrors2 = new DDDCustomValidator ().validate (new DDDCustomization ().setValueProviderResource (DDDCustomTestHelper.OVERRIDE_VPS)
                                                                                          .setConflictPolicy (EDDDConflictPolicy.CUSTOM_WINS));
    assertTrue (aErrors2.toString (), aErrors2.containsNoError ());
    assertEquals (aErrors2.toString (), 2, aErrors2.size ());
  }

  @Test
  public void testMissingRemovalTarget ()
  {
    final ErrorList aErrors = new DDDCustomValidator ().validate (new DDDCustomization ().removeSyntax ("does-not-exist"));
    final IErrorList aFailures = aErrors.getAllErrors ();
    assertEquals (aErrors.toString (), 1, aFailures.size ());
    assertEquals ("does-not-exist", aFailures.getFirstOrNull ().getErrorFieldName ());
  }

  @Test
  public void testVESIDChecker ()
  {
    final DDDCustomValidator aValidator = new DDDCustomValidator ().setVESIDChecker (x -> !x.startsWith ("com.acme:"));
    final ErrorList aErrors = aValidator.validate (new DDDCustomization ().setValueProviderResource (_bad ("unknown-vesid-value-providers.xml")));
    _assertSingleError (aErrors,
                        "unknown-vesid-value-providers.xml",
                        "ubl2-invoice",
                        "path [CustomizationID=urn:acme:invoice:basic]: the VESID 'com.acme:does-not-exist:1.0' is unknown");

    // Without checker it is fine
    assertTrue (new DDDCustomValidator ().validate (new DDDCustomization ().setValueProviderResource (_bad ("unknown-vesid-value-providers.xml")))
                                         .containsNoError ());
  }
}

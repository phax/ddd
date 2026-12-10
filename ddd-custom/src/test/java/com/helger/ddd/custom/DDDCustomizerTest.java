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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.time.LocalDate;
import java.util.Map;

import org.jspecify.annotations.NonNull;
import org.junit.Test;

import com.helger.collection.commons.CommonsHashMap;
import com.helger.collection.commons.ICommonsMap;
import com.helger.ddd.model.DDDSyntaxList;
import com.helger.ddd.model.DDDValueProviderList;
import com.helger.ddd.model.DDDValueProviderPerSyntax;
import com.helger.ddd.model.EDDDDeterminedField;
import com.helger.ddd.model.EDDDSourceField;
import com.helger.ddd.model.VPDeterminedFlags;
import com.helger.ddd.model.VPDeterminedValues;
import com.helger.ddd.model.jaxb.SyntaxListMarshaller;
import com.helger.ddd.model.jaxb.ValueProviderListMarshaller;
import com.helger.diagnostics.error.list.ErrorList;
import com.helger.io.resource.FileSystemResource;

/**
 * Test class for class {@link DDDCustomizer}.
 *
 * @author Philip Helger
 */
public final class DDDCustomizerTest
{
  private static final String PEPPOL_CII = "urn:cen.eu:en16931:2017#compliant#urn:fdc:peppol.eu:2017:poacc:billing:3.0";
  private static final String EHF_ORDER = "urn:fdc:peppol.eu:poacc:trns:order:3:extended:urn:fdc:anskaffelser.no:2019:ehf:spec:3.0";

  @NonNull
  private static VPDeterminedValues _determine (@NonNull final DDDValueProviderList aVPL,
                                                @NonNull final String sSyntaxID,
                                                @NonNull final Map <EDDDSourceField, String> aSourceValues,
                                                @NonNull final VPDeterminedFlags aFlags)
  {
    final DDDValueProviderPerSyntax aVPPS = aVPL.getValueProviderPerSyntax (sSyntaxID);
    assertNotNull (aVPPS);
    final VPDeterminedValues ret = new VPDeterminedValues ();
    aVPPS.forAllDeducedValues (aSourceValues::get, ret, aFlags);
    return ret;
  }

  @Test
  public void testEmptyCustomizationEqualsBuiltIn ()
  {
    final DDDCustomResult aRes = DDDCustomizer.apply (new DDDCustomization ());
    assertTrue (aRes.getAllChanges ().isEmpty ());
    assertEquals (DDDCustomTestHelper.getFlattened (DDDSyntaxList.getDefaultSyntaxList ()),
                  DDDCustomTestHelper.getFlattened (aRes.getSyntaxList ()));
    assertEquals (DDDCustomTestHelper.getFlattened (DDDValueProviderList.getDefaultValueProviderList ()),
                  DDDCustomTestHelper.getFlattened (aRes.getValueProviderList ()));
    assertEquals (DDDSyntaxList.getDefaultSyntaxList ().getLastModification (),
                  aRes.getSyntaxList ().getLastModification ());
  }

  @Test
  public void testFailEqualsCreateMerged ()
  {
    final DDDCustomResult aRes = DDDCustomizer.apply (new DDDCustomization ().setSyntaxResource (DDDCustomTestHelper.CUSTOM_SYNTAXES)
                                                                             .setValueProviderResource (DDDCustomTestHelper.CUSTOM_VPS));

    final DDDSyntaxList aMergedSL = DDDSyntaxList.createMergedSyntaxList (DDDSyntaxList.getDefaultSyntaxList (),
                                                                          DDDSyntaxList.readFromXML (DDDCustomTestHelper.CUSTOM_SYNTAXES));
    final DDDValueProviderList aMergedVPL = DDDValueProviderList.createMergedValueProviderList (DDDValueProviderList.getDefaultValueProviderList (),
                                                                                               DDDValueProviderList.readFromXML (DDDCustomTestHelper.CUSTOM_VPS));
    assertEquals (DDDCustomTestHelper.getFlattened (aMergedSL), DDDCustomTestHelper.getFlattened (aRes.getSyntaxList ()));
    assertEquals (DDDCustomTestHelper.getFlattened (aMergedVPL),
                  DDDCustomTestHelper.getFlattened (aRes.getValueProviderList ()));
    assertEquals (aMergedSL.getLastModification (), aRes.getSyntaxList ().getLastModification ());
    assertEquals (aMergedVPL.getLastModification (), aRes.getValueProviderList ().getLastModification ());

    assertTrue (aRes.getAllChanges ().containsAny (x -> x.getType () == EDDDCustomChangeType.ADDED &&
                                                        x.getSyntaxID ().equals ("acme-invoice")));
    assertFalse (aRes.getAllChanges ().containsAny (x -> x.getType () != EDDDCustomChangeType.ADDED));
  }

  @Test
  public void testFailRejectsOverrides ()
  {
    final ErrorList aErrors = new ErrorList ();
    final DDDCustomResult aRes = DDDCustomizer.apply (new DDDCustomization ().setSyntaxResource (DDDCustomTestHelper.OVERRIDE_SYNTAXES)
                                                                             .setValueProviderResource (DDDCustomTestHelper.OVERRIDE_VPS),
                                                      aErrors);
    assertNull (aRes);
    // Syntax 'zugferd1', the different VESID for 'cii' and the leaf vs. nested conflict for
    // 'ubl2-order'
    assertEquals (aErrors.toString (), 3, aErrors.getAllErrors ().size ());
  }

  @Test
  public void testCustomWins ()
  {
    final ErrorList aErrors = new ErrorList ();
    final DDDCustomResult aRes = DDDCustomizer.apply (new DDDCustomization ().setSyntaxResource (DDDCustomTestHelper.OVERRIDE_SYNTAXES)
                                                                             .setValueProviderResource (DDDCustomTestHelper.OVERRIDE_VPS)
                                                                             .setConflictPolicy (EDDDConflictPolicy.CUSTOM_WINS),
                                                      aErrors);
    assertNotNull (aErrors.toString (), aRes);
    assertTrue (aErrors.containsNoError ());
    // The overrides are listed as info
    assertTrue (aErrors.size () >= 3);

    // Whole syntax replaced
    assertEquals ("ZUGFeRD 1.0 (custom)", aRes.getSyntaxList ().getSyntaxOfID ("zugferd1").getName ());
    assertEquals (1, aRes.getSyntaxList ().getSyntaxOfID ("zugferd1").getAllGetters ().size ());

    // Value overridden, unlisted value kept, flag added
    final ICommonsMap <EDDDSourceField, String> aSrc = new CommonsHashMap <> ();
    aSrc.put (EDDDSourceField.CUSTOMIZATION_ID, PEPPOL_CII);
    VPDeterminedFlags aFlags = new VPDeterminedFlags ();
    VPDeterminedValues aValues = _determine (aRes.getValueProviderList (), "cii", aSrc, aFlags);
    assertEquals ("de.xrechnung:cii:3.0.2", aValues.get (EDDDDeterminedField.VESID));
    assertEquals ("Peppol BIS Billing CII Invoice V3", aValues.get (EDDDDeterminedField.PROFILE_NAME));
    assertTrue (aFlags.contains ("IsEN16931-2017CIUS"));

    // Nested condition replaced by a leaf
    aSrc.clear ();
    aSrc.put (EDDDSourceField.CUSTOMIZATION_ID, EHF_ORDER);
    aFlags = new VPDeterminedFlags ();
    aValues = _determine (aRes.getValueProviderList (), "ubl2-order", aSrc, aFlags);
    assertEquals ("no.ehf.g3:order:latest", aValues.get (EDDDDeterminedField.VESID));
    assertEquals ("EHF Order V3 (any process)", aValues.get (EDDDDeterminedField.PROFILE_NAME));

    assertTrue (aRes.getAllChanges ().containsAny (x -> x.getType () == EDDDCustomChangeType.REPLACED &&
                                                        x.getSyntaxID ().equals ("zugferd1")));
    assertTrue (aRes.getAllChanges ().containsAny (x -> x.getType () == EDDDCustomChangeType.OVERRIDDEN &&
                                                        x.getSyntaxID ().equals ("cii")));
    assertTrue (aRes.getAllChanges ().containsAny (x -> x.getType () == EDDDCustomChangeType.REPLACED &&
                                                        x.getSyntaxID ().equals ("ubl2-order")));
    assertEquals (LocalDate.of (2026, 12, 11), aRes.getSyntaxList ().getLastModification ());
  }

  @Test
  public void testRemovals ()
  {
    final DDDMappingPath aPath = DDDMappingPath.of ("ubl2-order", EDDDSourceField.CUSTOMIZATION_ID, EHF_ORDER)
                                               .getWithCondition (EDDDSourceField.PROCESS_ID,
                                                                  "urn:fdc:anskaffelser.no:2019:ehf:postaward:g3:02:1.0");
    final DDDCustomResult aRes = DDDCustomizer.apply (new DDDCustomization ().removeSyntax ("zugferd1")
                                                                             .removeMapping (aPath));
    assertNull (aRes.getSyntaxList ().getSyntaxOfID ("zugferd1"));
    assertNull (aRes.getValueProviderList ().getValueProviderPerSyntax ("zugferd1"));
    assertNull (new DDDValueProviderListEditor (aRes.getEffectiveValueProvidersJaxb ()).getRow (aPath));
    assertEquals (2, aRes.getAllChanges ().getCount (x -> x.getType () == EDDDCustomChangeType.REMOVED));

    // Remove and add back in one customization
    final DDDCustomResult aRes2 = DDDCustomizer.apply (new DDDCustomization ().removeSyntax ("zugferd1")
                                                                              .setSyntaxResource (DDDCustomTestHelper.OVERRIDE_SYNTAXES));
    assertEquals ("ZUGFeRD 1.0 (custom)", aRes2.getSyntaxList ().getSyntaxOfID ("zugferd1").getName ());
    // The value providers of the removed syntax are gone as well
    assertNull (aRes2.getValueProviderList ().getValueProviderPerSyntax ("zugferd1"));

    // Removal targets must exist
    final ErrorList aErrors = new ErrorList ();
    assertNull (DDDCustomizer.apply (new DDDCustomization ().removeSyntax ("does-not-exist")
                                                            .removeMapping (DDDMappingPath.of ("cii",
                                                                                               EDDDSourceField.CUSTOMIZATION_ID,
                                                                                               "does-not-exist")),
                                     aErrors));
    assertEquals (aErrors.toString (), 2, aErrors.getAllErrors ().size ());
  }

  @Test
  public void testBaseNone ()
  {
    final DDDCustomResult aRes = DDDCustomizer.apply (new DDDCustomization ().setBase (EDDDCustomBase.NONE)
                                                                             .setSyntaxResource (DDDCustomTestHelper.CUSTOM_SYNTAXES));
    assertEquals (1, aRes.getSyntaxList ().getAllSyntaxes ().size ());
    assertNotNull (aRes.getSyntaxList ().getSyntaxOfID ("acme-invoice"));
    assertTrue (aRes.getValueProviderList ().getAllValueProvidersPerSyntaxes ().isEmpty ());
    assertEquals (LocalDate.of (2026, 12, 10), aRes.getValueProviderList ().getLastModification ());

    // The custom value providers also reference the built-in 'ubl2-invoice'
    final ErrorList aErrors = new ErrorList ();
    assertNull (DDDCustomizer.apply (new DDDCustomization ().setBase (EDDDCustomBase.NONE)
                                                            .setSyntaxResource (DDDCustomTestHelper.CUSTOM_SYNTAXES)
                                                            .setValueProviderResource (DDDCustomTestHelper.CUSTOM_VPS),
                                     aErrors));
    assertEquals (aErrors.toString (), 1, aErrors.getAllErrors ().size ());
    assertEquals ("ubl2-invoice", aErrors.getAllErrors ().getFirstOrNull ().getErrorFieldName ());

    // Nothing at all
    assertNull (DDDCustomizer.apply (new DDDCustomization ().setBase (EDDDCustomBase.NONE), new ErrorList ()));
  }

  @Test
  public void testLayered ()
  {
    final File aDir = DDDCustomTestHelper.getEmptyTargetDir ("layered");
    final File aSyntaxFile = new File (aDir, "effective-syntaxes.xml");
    final File aVPFile = new File (aDir, "effective-value-providers.xml");

    // First layer, written as standard files
    final DDDCustomResult aRes1 = DDDCustomizer.apply (new DDDCustomization ().setSyntaxResource (DDDCustomTestHelper.CUSTOM_SYNTAXES)
                                                                              .setValueProviderResource (DDDCustomTestHelper.CUSTOM_VPS));
    assertTrue (aRes1.writeEffective (new FileSystemResource (aSyntaxFile), new FileSystemResource (aVPFile))
                     .isSuccess ());
    assertNotNull (new SyntaxListMarshaller ().read (aSyntaxFile));
    assertNotNull (new ValueProviderListMarshaller ().read (aVPFile));

    // Second layer on top of the first one
    final DDDCustomResult aRes2 = DDDCustomizer.apply (new DDDCustomization ().setBaseSyntaxResource (new FileSystemResource (aSyntaxFile))
                                                                              .setBaseValueProviderResource (new FileSystemResource (aVPFile))
                                                                              .setSyntaxResource (DDDCustomTestHelper.OVERRIDE_SYNTAXES)
                                                                              .setValueProviderResource (DDDCustomTestHelper.OVERRIDE_VPS)
                                                                              .setConflictPolicy (EDDDConflictPolicy.CUSTOM_WINS));
    assertNotNull (aRes2.getSyntaxList ().getSyntaxOfID ("acme-invoice"));
    assertNotNull (aRes2.getValueProviderList ().getValueProviderPerSyntax ("acme-invoice"));
    assertEquals ("ZUGFeRD 1.0 (custom)", aRes2.getSyntaxList ().getSyntaxOfID ("zugferd1").getName ());
  }
}

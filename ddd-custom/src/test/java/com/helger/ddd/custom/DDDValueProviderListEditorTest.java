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
import static org.junit.Assert.fail;

import org.junit.Test;

import com.helger.collection.commons.CommonsLinkedHashMap;
import com.helger.collection.commons.ICommonsList;
import com.helger.collection.commons.ICommonsOrderedMap;
import com.helger.ddd.model.DDDValueProviderList;
import com.helger.ddd.model.EDDDDeterminedField;
import com.helger.ddd.model.EDDDSourceField;
import com.helger.ddd.model.jaxb.ValueProviderListMarshaller;
import com.helger.ddd.model.jaxb.vp1.VPSyntaxType;

/**
 * Test class for class {@link DDDValueProviderListEditor}.
 *
 * @author Philip Helger
 */
public final class DDDValueProviderListEditorTest
{
  private static final String EHF_ORDER = "urn:fdc:peppol.eu:poacc:trns:order:3:extended:urn:fdc:anskaffelser.no:2019:ehf:spec:3.0";
  private static final String EHF_PROCESS_02 = "urn:fdc:anskaffelser.no:2019:ehf:postaward:g3:02:1.0";
  private static final String EHF_PROCESS_09 = "urn:fdc:anskaffelser.no:2019:ehf:postaward:g3:09:1.0";

  private static DDDMappingPath _ehfOrderPath (final String sProcessID)
  {
    return DDDMappingPath.of ("ubl2-order", EDDDSourceField.CUSTOMIZATION_ID, EHF_ORDER)
                         .getWithCondition (EDDDSourceField.PROCESS_ID, sProcessID);
  }

  @Test
  public void testRowsRebuildBuiltInTree ()
  {
    final DDDValueProviderListEditor aEditor = DDDValueProviderListEditor.read (DDDValueProviderList.DEFAULT_VALUE_PROVIDER_LIST_RES);
    final ICommonsList <DDDMappingRow> aRows = aEditor.getAllRows ();
    assertTrue (aRows.size () > 100);

    // Rebuild from the rows only
    final DDDValueProviderListEditor aRebuilt = DDDValueProviderListEditor.createEmpty (aEditor.getJaxb ()
                                                                                               .getLastmod ()
                                                                                               .toLocalDate ());
    for (final DDDMappingRow aRow : aRows)
      aRebuilt.setRow (aRow);

    // Same serialized XML proves the row view against every real rule
    final ValueProviderListMarshaller aMarshaller = new ValueProviderListMarshaller ();
    assertEquals (aMarshaller.getAsString (aEditor.getJaxb ()), aMarshaller.getAsString (aRebuilt.getJaxb ()));
    assertEquals (aRows, aRebuilt.getAllRows ());

    // And the runtime model is identical
    assertEquals (DDDCustomTestHelper.getFlattened (DDDValueProviderList.getDefaultValueProviderList ()),
                  DDDCustomTestHelper.getFlattened (DDDValueProviderList.createFromJaxb (aRebuilt.getJaxb ())));
  }

  @Test
  public void testGetAndSetRow ()
  {
    final DDDValueProviderListEditor aEditor = DDDValueProviderListEditor.read (DDDValueProviderList.DEFAULT_VALUE_PROVIDER_LIST_RES);
    final DDDMappingRow aRow = aEditor.getRow (_ehfOrderPath (EHF_PROCESS_02));
    assertNotNull (aRow);
    assertEquals ("no.ehf.g3:order:latest", aRow.getValue (EDDDDeterminedField.VESID));
    assertTrue (aEditor.setRow (aRow).isUnchanged ());

    // Not a leaf
    assertNull (aEditor.getRow (DDDMappingPath.of ("ubl2-order", EDDDSourceField.CUSTOMIZATION_ID, EHF_ORDER)));
    assertNull (aEditor.getRow (DDDMappingPath.of ("does-not-exist", EDDDSourceField.CUSTOMIZATION_ID, "x")));

    // Change a value
    final ICommonsOrderedMap <EDDDDeterminedField, String> aValues = aRow.getValues ();
    aValues.put (EDDDDeterminedField.PROFILE_NAME, "Changed");
    assertTrue (aEditor.setRow (new DDDMappingRow (aRow.getPath (), aValues, aRow.getFlags ())).isChanged ());
    assertEquals ("Changed", aEditor.getRow (aRow.getPath ()).getValue (EDDDDeterminedField.PROFILE_NAME));

    assertTrue (aEditor.findRowsWithVESID ("no.ehf.g3:order:latest").isNotEmpty ());
    assertTrue (aEditor.findRowsWithVESID ("com.acme:none:1.0").isEmpty ());
    assertEquals (2, aEditor.getAllRowsOfSyntax ("ubl2-order").getAll (x -> x.getPath ().getConditionCount () == 2).size ());
  }

  @Test
  public void testSetRowConflicts ()
  {
    final DDDValueProviderListEditor aEditor = DDDValueProviderListEditor.read (DDDValueProviderList.DEFAULT_VALUE_PROVIDER_LIST_RES);
    final ICommonsOrderedMap <EDDDDeterminedField, String> aValues = new CommonsLinkedHashMap <> ();
    aValues.put (EDDDDeterminedField.VESID, "com.acme:x:1.0");

    // Ends at a condition with nested selects
    try
    {
      aEditor.setRow (new DDDMappingRow (DDDMappingPath.of ("ubl2-order", EDDDSourceField.CUSTOMIZATION_ID, EHF_ORDER),
                                         aValues,
                                         null));
      fail ();
    }
    catch (final IllegalArgumentException ex)
    {
      // expected
    }

    // Runs through an existing leaf
    try
    {
      aEditor.setRow (new DDDMappingRow (DDDMappingPath.of ("cii",
                                                            EDDDSourceField.CUSTOMIZATION_ID,
                                                            "urn:cen.eu:en16931:2017")
                                                        .getWithCondition (EDDDSourceField.PROCESS_ID, "x"),
                                         aValues,
                                         null));
      fail ();
    }
    catch (final IllegalArgumentException ex)
    {
      // expected
    }

    // A path may contain a source field only once
    try
    {
      DDDMappingPath.of ("cii", EDDDSourceField.CUSTOMIZATION_ID, "a")
                    .getWithCondition (EDDDSourceField.CUSTOMIZATION_ID, "b");
      fail ();
    }
    catch (final IllegalArgumentException ex)
    {
      // expected
    }
  }

  @Test
  public void testRemoveRowPrunesEmptyParents ()
  {
    final DDDValueProviderListEditor aEditor = DDDValueProviderListEditor.read (DDDValueProviderList.DEFAULT_VALUE_PROVIDER_LIST_RES);
    final DDDMappingPath aParent = DDDMappingPath.of ("ubl2-order", EDDDSourceField.CUSTOMIZATION_ID, EHF_ORDER);

    assertTrue (aEditor.removeRow (_ehfOrderPath (EHF_PROCESS_02)).isChanged ());
    assertTrue (aEditor.removeRow (_ehfOrderPath (EHF_PROCESS_02)).isUnchanged ());
    // A condition with nested selects is not a row
    assertTrue (aEditor.removeRow (aParent).isUnchanged ());
    assertNotNull (aEditor.getRow (_ehfOrderPath (EHF_PROCESS_09)));

    // Removing the last nested row prunes the parent condition
    assertTrue (aEditor.removeRow (_ehfOrderPath (EHF_PROCESS_09)).isChanged ());
    final VPSyntaxType aSyntax = VPJaxbHelper.findSyntax (aEditor.getJaxb (), "ubl2-order");
    assertNotNull (aSyntax);
    assertNull (VPJaxbHelper.findIf (aSyntax.getSelect ().getFirst (), EHF_ORDER));

    // Removing all rows of a syntax prunes the syntax
    for (final DDDMappingRow aRow : aEditor.getAllRowsOfSyntax ("ubl2-order"))
      assertTrue (aEditor.removeRow (aRow.getPath ()).isChanged ());
    assertNull (VPJaxbHelper.findSyntax (aEditor.getJaxb (), "ubl2-order"));
    assertFalse (aEditor.getAllRows ().containsAny (x -> x.getPath ().getSyntaxID ().equals ("ubl2-order")));

    // Still valid for the runtime model
    assertNotNull (DDDValueProviderList.createFromJaxb (aEditor.getJaxb ()));
  }
}

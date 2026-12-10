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

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.time.LocalDate;

import org.junit.Test;

import com.helger.collection.commons.CommonsArrayList;
import com.helger.ddd.model.DDDGetterXPath;
import com.helger.ddd.model.DDDSyntaxList;
import com.helger.ddd.model.DDDValueProviderList;
import com.helger.ddd.model.EDDDSourceField;
import com.helger.ddd.model.IDDDGetter;
import com.helger.ddd.model.jaxb.SyntaxListMarshaller;
import com.helger.ddd.model.jaxb.ValueProviderListMarshaller;
import com.helger.ddd.model.jaxb.syntax1.SyntaxType;
import com.helger.diagnostics.error.list.ErrorList;
import com.helger.io.file.SimpleFileIO;
import com.helger.io.resource.FileSystemResource;

/**
 * Read - write - read round trips of both editors.
 *
 * @author Philip Helger
 */
public final class DDDEditorRoundTripTest
{
  @Test
  public void testSyntaxListRoundTrip ()
  {
    final File aDir = DDDCustomTestHelper.getEmptyTargetDir ("roundtrip-syntaxes");
    final File aFile1 = new File (aDir, "syntaxes1.xml");
    final File aFile2 = new File (aDir, "syntaxes2.xml");

    final DDDSyntaxListEditor aEditor = DDDSyntaxListEditor.read (DDDSyntaxList.DEFAULT_SYNTAX_LIST_RES);
    assertTrue (aEditor.write (new FileSystemResource (aFile1)).isSuccess ());

    // Reading validates against the XML Schema
    final ErrorList aErrors = new ErrorList ();
    final DDDSyntaxListEditor aEditor2 = DDDSyntaxListEditor.read (new FileSystemResource (aFile1), aErrors);
    assertNotNull (aErrors.toString (), aEditor2);
    assertTrue (aErrors.toString (), aErrors.containsNoError ());

    final SyntaxListMarshaller aMarshaller = new SyntaxListMarshaller ();
    assertEquals (aMarshaller.getAsString (aEditor.getJaxb ()), aMarshaller.getAsString (aEditor2.getJaxb ()));

    // A second write is byte-identical
    assertTrue (aEditor2.write (new FileSystemResource (aFile2)).isSuccess ());
    assertArrayEquals (SimpleFileIO.getAllFileBytes (aFile1), SimpleFileIO.getAllFileBytes (aFile2));

    // Same runtime model
    assertEquals (DDDCustomTestHelper.getFlattened (DDDSyntaxList.getDefaultSyntaxList ()),
                  DDDCustomTestHelper.getFlattened (DDDSyntaxList.createFromJaxb (aEditor2.getJaxb ())));
  }

  @Test
  public void testValueProviderListRoundTrip ()
  {
    final File aDir = DDDCustomTestHelper.getEmptyTargetDir ("roundtrip-vps");
    final File aFile1 = new File (aDir, "vps1.xml");
    final File aFile2 = new File (aDir, "vps2.xml");

    final DDDValueProviderListEditor aEditor = DDDValueProviderListEditor.read (DDDValueProviderList.DEFAULT_VALUE_PROVIDER_LIST_RES);
    assertTrue (aEditor.write (new FileSystemResource (aFile1)).isSuccess ());

    final ErrorList aErrors = new ErrorList ();
    final DDDValueProviderListEditor aEditor2 = DDDValueProviderListEditor.read (new FileSystemResource (aFile1),
                                                                                 aErrors);
    assertNotNull (aErrors.toString (), aEditor2);
    assertTrue (aErrors.toString (), aErrors.containsNoError ());

    final ValueProviderListMarshaller aMarshaller = new ValueProviderListMarshaller ();
    assertEquals (aMarshaller.getAsString (aEditor.getJaxb ()), aMarshaller.getAsString (aEditor2.getJaxb ()));
    assertEquals (aEditor.getAllRows (), aEditor2.getAllRows ());

    assertTrue (aEditor2.write (new FileSystemResource (aFile2)).isSuccess ());
    assertArrayEquals (SimpleFileIO.getAllFileBytes (aFile1), SimpleFileIO.getAllFileBytes (aFile2));
  }

  @Test
  public void testSyntaxEditing ()
  {
    final File aDir = DDDCustomTestHelper.getEmptyTargetDir ("edit-syntaxes");
    final File aFile = new File (aDir, "syntaxes.xml");

    final DDDSyntaxListEditor aBuiltIn = DDDSyntaxListEditor.read (DDDSyntaxList.DEFAULT_SYNTAX_LIST_RES);
    final DDDSyntaxListEditor aEditor = DDDSyntaxListEditor.createEmpty (LocalDate.of (2026, 12, 10));

    // Start from a copy of a built-in syntax and change a getter
    final SyntaxType aCopy = aEditor.copyFrom (aBuiltIn, "cii");
    assertNotNull (aCopy);
    assertTrue (aEditor.setXPaths ("cii", EDDDSourceField.SENDER_NAME, new CommonsArrayList <> ("*[local-name()='X']/text()"))
                       .isChanged ());
    assertTrue (aEditor.setXPaths ("cii", EDDDSourceField.SENDER_NAME, new CommonsArrayList <> ("*[local-name()='X']/text()"))
                       .isUnchanged ());
    assertTrue (aEditor.setXPaths ("cii", EDDDSourceField.RECEIVER_NAME, null).isChanged ());
    // The built-in source is not changed
    assertEquals (aBuiltIn.getSyntax ("cii").getGetCount (), aEditor.getSyntax ("cii").getGetCount () + 1);

    aEditor.touch (LocalDate.of (2026, 12, 11));
    assertTrue (aEditor.write (new FileSystemResource (aFile)).isSuccess ());

    final DDDSyntaxList aSL = DDDSyntaxList.readFromXML (new FileSystemResource (aFile));
    assertEquals (LocalDate.of (2026, 12, 11), aSL.getLastModification ());
    final IDDDGetter aGetter = aSL.getSyntaxOfID ("cii")
                                  .getAllGetters ()
                                  .get (EDDDSourceField.SENDER_NAME)
                                  .getFirstOrNull ();
    assertTrue (aGetter instanceof final DDDGetterXPath aXPathGetter &&
                aXPathGetter.getXPath ().equals ("*[local-name()='X']/text()"));
    assertNull (aSL.getSyntaxOfID ("cii").getAllGetters ().get (EDDDSourceField.RECEIVER_NAME));

    assertTrue (aEditor.removeSyntax ("cii").isChanged ());
    assertTrue (aEditor.removeSyntax ("cii").isUnchanged ());
  }
}

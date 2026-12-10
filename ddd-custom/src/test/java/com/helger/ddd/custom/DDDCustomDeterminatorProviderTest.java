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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;

import org.jspecify.annotations.NonNull;
import org.junit.Test;
import org.w3c.dom.Document;

import com.helger.base.numeric.mutable.MutableInt;
import com.helger.base.string.StringHelper;
import com.helger.base.string.StringReplace;
import com.helger.ddd.DocumentDetails;
import com.helger.ddd.DocumentDetailsDeterminator;
import com.helger.io.file.SimpleFileIO;
import com.helger.io.resource.FileSystemResource;
import com.helger.xml.serialize.read.DOMReader;

/**
 * Test class for class {@link DDDCustomDeterminatorProvider}.
 *
 * @author Philip Helger
 */
public final class DDDCustomDeterminatorProviderTest
{
  private static final String ACME_INVOICE = "<Invoice xmlns='urn:acme:invoice:1'><Profile>urn:acme:invoice:basic</Profile></Invoice>";

  private static void _write (@NonNull final File aFile, @NonNull final String sContent, final long nLastModified)
  {
    assertTrue (SimpleFileIO.writeFile (aFile, sContent, StandardCharsets.UTF_8).isSuccess ());
    // Explicit modification times, independent of the file system granularity
    assertTrue (aFile.setLastModified (nLastModified));
  }

  @NonNull
  private static String _getProfileName (@NonNull final DDDCustomDeterminatorProvider aProvider)
  {
    final Document aDoc = DOMReader.readXMLDOM (ACME_INVOICE);
    assertNotNull (aDoc);
    final DocumentDetails aDD = aProvider.getDeterminator ().findDocumentDetails (aDoc.getDocumentElement ());
    assertNotNull (aDD);
    return aDD.getProfileName ();
  }

  @Test
  public void testReload ()
  {
    final File aDir = DDDCustomTestHelper.getEmptyTargetDir ("provider");
    final File aSyntaxFile = new File (aDir, "custom-syntaxes.xml");
    final File aVPFile = new File (aDir, "custom-value-providers.xml");

    final String sVPs = StringHelper.getNotNull (SimpleFileIO.getFileAsString (DDDCustomTestHelper.CUSTOM_VPS.getAsFile (),
                                                                               StandardCharsets.UTF_8));
    final long nBaseTime = 1_700_000_000_000L;
    _write (aSyntaxFile,
            SimpleFileIO.getFileAsString (DDDCustomTestHelper.CUSTOM_SYNTAXES.getAsFile (), StandardCharsets.UTF_8),
            nBaseTime);
    _write (aVPFile, sVPs, nBaseTime);

    final MutableInt aConfigured = new MutableInt (0);
    final DDDCustomDeterminatorProvider aProvider = new DDDCustomDeterminatorProvider (new DDDCustomization ().setSyntaxResource (new FileSystemResource (aSyntaxFile))
                                                                                                              .setValueProviderResource (new FileSystemResource (aVPFile)),
                                                                                       null,
                                                                                       x -> aConfigured.inc ());
    assertEquals (1, aConfigured.intValue ());
    assertEquals ("ACME Basic Invoice", _getProfileName (aProvider));
    assertTrue (aProvider.checkForChanges ().isUnchanged ());

    // A broken file keeps the last good determinator
    final DocumentDetailsDeterminator aOldDDD = aProvider.getDeterminator ();
    _write (aVPFile, "<vps xmlns='urn:com:helger:ddd:value-providers:v1.0'>broken", nBaseTime + 2000);
    assertTrue (aProvider.checkForChanges ().isUnchanged ());
    assertSame (aOldDDD, aProvider.getDeterminator ());
    assertEquals ("ACME Basic Invoice", _getProfileName (aProvider));
    // Not retried while unchanged
    assertTrue (aProvider.checkForChanges ().isUnchanged ());

    // A fixed file is picked up
    _write (aVPFile, StringReplace.replaceAll (sVPs, "ACME Basic Invoice", "ACME Basic Invoice V2"), nBaseTime + 4000);
    assertTrue (aProvider.checkForChanges ().isChanged ());
    assertEquals ("ACME Basic Invoice V2", _getProfileName (aProvider));
    assertEquals (2, aConfigured.intValue ());
  }
}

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
import static org.junit.Assert.assertTrue;

import java.io.File;

import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Document;

import com.helger.ddd.DocumentDetails;
import com.helger.ddd.DocumentDetailsDeterminator;
import com.helger.ddd.model.DDDSyntaxList;
import com.helger.ddd.model.DDDValueProviderList;
import com.helger.io.file.FileSystemRecursiveIterator;
import com.helger.xml.serialize.read.DOMReader;

/**
 * An empty customization must give identical results to the built-in lists for all test files of
 * the <code>ddd</code> module. The files are referenced by relative path.
 *
 * @author Philip Helger
 */
public final class DDDCustomRegressionTest
{
  private static final Logger LOGGER = LoggerFactory.getLogger (DDDCustomRegressionTest.class);
  private static final File TEST_FILES_DIR = new File ("../ddd/src/test/resources/external");

  @Test
  public void testEmptyCustomizationGivesIdenticalResults ()
  {
    assertTrue (TEST_FILES_DIR.getAbsolutePath (), TEST_FILES_DIR.isDirectory ());

    final DocumentDetailsDeterminator aDefaultDDD = new DocumentDetailsDeterminator (DDDSyntaxList.getDefaultSyntaxList (),
                                                                                     DDDValueProviderList.getDefaultValueProviderList ());
    final DDDCustomResult aRes = DDDCustomizer.apply (new DDDCustomization ());
    final DocumentDetailsDeterminator aCustomDDD = new DocumentDetailsDeterminator (aRes.getSyntaxList (),
                                                                                    aRes.getValueProviderList ());

    int nFiles = 0;
    for (final File aFile : new FileSystemRecursiveIterator (TEST_FILES_DIR))
      if (aFile.isFile () && aFile.getName ().endsWith (".xml") && aFile.getParentFile ().getName ().equals ("good"))
      {
        final Document aDoc = DOMReader.readXMLDOM (aFile);
        assertNotNull (aFile.getPath (), aDoc);

        final DocumentDetails aExpected = aDefaultDDD.findDocumentDetails (aDoc.getDocumentElement ());
        final DocumentDetails aActual = aCustomDDD.findDocumentDetails (aDoc.getDocumentElement ());
        assertEquals (aFile.getPath (), aExpected, aActual);
        nFiles++;
      }
    LOGGER.info ("Compared " + nFiles + " files");
    assertTrue (nFiles > 50);
  }
}

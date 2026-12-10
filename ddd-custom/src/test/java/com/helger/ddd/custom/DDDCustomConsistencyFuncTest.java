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

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.helger.diagnostics.error.list.ErrorList;
import com.helger.diver.api.coord.DVRCoordinate;
import com.helger.phive.api.executorset.ValidationExecutorSetRegistry;
import com.helger.phive.rules.all.PhiveRulesValidation;
import com.helger.phive.xml.source.IValidationSourceXML;

/**
 * Check that the VESIDs in the sample custom files resolve with phive-rules, mirroring
 * <code>DDDConsistencyFuncTest</code> of the <code>ddd</code> module.
 *
 * @author Philip Helger
 */
public final class DDDCustomConsistencyFuncTest
{
  @Test
  public void testAllCustomVESIDsAreKnown ()
  {
    final ValidationExecutorSetRegistry <IValidationSourceXML> aVesRegistry = new ValidationExecutorSetRegistry <> ();
    PhiveRulesValidation.initPhiveRules (aVesRegistry);

    final DDDCustomValidator aValidator = new DDDCustomValidator ().setVESIDChecker (sVESID -> aVesRegistry.getOfID (DVRCoordinate.parseOrNull (sVESID)) !=
                                                                                                null);

    ErrorList aErrors = aValidator.validate (new DDDCustomization ().setSyntaxResource (DDDCustomTestHelper.CUSTOM_SYNTAXES)
                                                                    .setValueProviderResource (DDDCustomTestHelper.CUSTOM_VPS));
    assertTrue (aErrors.toString (), aErrors.containsNoError ());

    aErrors = aValidator.validate (new DDDCustomization ().setSyntaxResource (DDDCustomTestHelper.OVERRIDE_SYNTAXES)
                                                          .setValueProviderResource (DDDCustomTestHelper.OVERRIDE_VPS)
                                                          .setConflictPolicy (EDDDConflictPolicy.CUSTOM_WINS));
    assertTrue (aErrors.toString (), aErrors.containsNoError ());
  }
}

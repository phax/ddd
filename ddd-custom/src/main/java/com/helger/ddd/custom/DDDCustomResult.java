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

import java.util.List;

import org.jspecify.annotations.NonNull;

import com.helger.annotation.concurrent.Immutable;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.state.ESuccess;
import com.helger.base.tostring.ToStringGenerator;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.ICommonsList;
import com.helger.ddd.model.DDDSyntaxList;
import com.helger.ddd.model.DDDValueProviderList;
import com.helger.ddd.model.jaxb.SyntaxListMarshaller;
import com.helger.ddd.model.jaxb.ValueProviderListMarshaller;
import com.helger.ddd.model.jaxb.syntax1.SyntaxesType;
import com.helger.ddd.model.jaxb.vp1.ValueProvidersType;
import com.helger.io.resource.IWritableResource;

/**
 * The result of {@link DDDCustomizer#apply(DDDCustomization)}: the effective syntax list and value
 * provider list, and a report of what was changed compared to the base.
 *
 * @author Philip Helger
 * @since 1.0.0
 */
@Immutable
public final class DDDCustomResult
{
  private final SyntaxesType m_aEffectiveSyntaxesJaxb;
  private final ValueProvidersType m_aEffectiveVPsJaxb;
  private final DDDSyntaxList m_aSyntaxList;
  private final DDDValueProviderList m_aValueProviderList;
  private final ICommonsList <DDDCustomChange> m_aChanges;

  public DDDCustomResult (@NonNull final SyntaxesType aEffectiveSyntaxesJaxb,
                          @NonNull final ValueProvidersType aEffectiveVPsJaxb,
                          @NonNull final DDDSyntaxList aSyntaxList,
                          @NonNull final DDDValueProviderList aValueProviderList,
                          @NonNull final List <DDDCustomChange> aChanges)
  {
    ValueEnforcer.notNull (aEffectiveSyntaxesJaxb, "EffectiveSyntaxesJaxb");
    ValueEnforcer.notNull (aEffectiveVPsJaxb, "EffectiveVPsJaxb");
    ValueEnforcer.notNull (aSyntaxList, "SyntaxList");
    ValueEnforcer.notNull (aValueProviderList, "ValueProviderList");
    ValueEnforcer.notNullNoNullValue (aChanges, "Changes");
    // Copies, so that later changes of the JAXB objects don't affect this result
    m_aEffectiveSyntaxesJaxb = aEffectiveSyntaxesJaxb.clone ();
    m_aEffectiveVPsJaxb = aEffectiveVPsJaxb.clone ();
    m_aSyntaxList = aSyntaxList;
    m_aValueProviderList = aValueProviderList;
    m_aChanges = new CommonsArrayList <> (aChanges);
  }

  /**
   * @return The effective syntax list to be used in the
   *         <code>DocumentDetailsDeterminator</code>. Never <code>null</code>.
   */
  @NonNull
  public DDDSyntaxList getSyntaxList ()
  {
    return m_aSyntaxList;
  }

  /**
   * @return The effective value provider list to be used in the
   *         <code>DocumentDetailsDeterminator</code>. Never <code>null</code>.
   */
  @NonNull
  public DDDValueProviderList getValueProviderList ()
  {
    return m_aValueProviderList;
  }

  /**
   * @return A copy of the effective syntax list as JAXB object. Never <code>null</code>.
   */
  @NonNull
  @ReturnsMutableCopy
  public SyntaxesType getEffectiveSyntaxesJaxb ()
  {
    return m_aEffectiveSyntaxesJaxb.clone ();
  }

  /**
   * @return A copy of the effective value provider list as JAXB object. Never <code>null</code>.
   */
  @NonNull
  @ReturnsMutableCopy
  public ValueProvidersType getEffectiveValueProvidersJaxb ()
  {
    return m_aEffectiveVPsJaxb.clone ();
  }

  /**
   * @return All changes made to the base, in the order they were applied. Never
   *         <code>null</code>.
   */
  @NonNull
  @ReturnsMutableCopy
  public ICommonsList <DDDCustomChange> getAllChanges ()
  {
    return m_aChanges.getClone ();
  }

  /**
   * Write the merged state as two standard files. This helps to understand what is effectively
   * used, e.g. in support cases. Note: the XML Schemas require at least one syntax per file, so an
   * empty list cannot be written.
   *
   * @param aSyntaxRes
   *        The resource to write the effective syntax list to. May not be <code>null</code>.
   * @param aValueProviderRes
   *        The resource to write the effective value provider list to. May not be
   *        <code>null</code>.
   * @return {@link ESuccess#SUCCESS} if both files were written.
   */
  @NonNull
  public ESuccess writeEffective (@NonNull final IWritableResource aSyntaxRes,
                                  @NonNull final IWritableResource aValueProviderRes)
  {
    ValueEnforcer.notNull (aSyntaxRes, "SyntaxRes");
    ValueEnforcer.notNull (aValueProviderRes, "ValueProviderRes");

    if (new SyntaxListMarshaller ().setFormattedOutput (true).write (m_aEffectiveSyntaxesJaxb, aSyntaxRes).isFailure ())
      return ESuccess.FAILURE;
    return new ValueProviderListMarshaller ().setFormattedOutput (true).write (m_aEffectiveVPsJaxb, aValueProviderRes);
  }

  @Override
  public String toString ()
  {
    return new ToStringGenerator (null).append ("SyntaxList", m_aSyntaxList)
                                       .append ("ValueProviderList", m_aValueProviderList)
                                       .append ("Changes", m_aChanges)
                                       .getToString ();
  }
}

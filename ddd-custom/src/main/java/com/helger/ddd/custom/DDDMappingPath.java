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

import java.util.Map;

import org.jspecify.annotations.NonNull;

import com.helger.annotation.Nonempty;
import com.helger.annotation.Nonnegative;
import com.helger.annotation.concurrent.Immutable;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.hashcode.HashCodeGenerator;
import com.helger.base.string.StringImplode;
import com.helger.base.tostring.ToStringGenerator;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.CommonsLinkedHashMap;
import com.helger.collection.commons.ICommonsOrderedMap;
import com.helger.ddd.model.EDDDSourceField;

/**
 * The path to a single mapping in a value provider list: the syntax ID plus the ordered list of
 * conditions (source field and value) that lead to it. The order of the conditions is the nesting
 * order of the <code>select</code>/<code>if</code> elements. A source field may occur only once per
 * path.
 *
 * @author Philip Helger
 * @since 0.9.5
 */
@Immutable
public final class DDDMappingPath
{
  private final String m_sSyntaxID;
  private final ICommonsOrderedMap <EDDDSourceField, String> m_aConditions;

  /**
   * Constructor
   *
   * @param sSyntaxID
   *        The syntax ID. May neither be <code>null</code> nor empty.
   * @param aConditions
   *        The ordered conditions. May neither be <code>null</code> nor empty and may not contain
   *        empty values. The iteration order of the map is the nesting order.
   */
  public DDDMappingPath (@NonNull @Nonempty final String sSyntaxID,
                         @NonNull @Nonempty final Map <EDDDSourceField, String> aConditions)
  {
    ValueEnforcer.notEmpty (sSyntaxID, "SyntaxID");
    ValueEnforcer.notEmpty (aConditions, "Conditions");
    for (final String sValue : aConditions.values ())
      ValueEnforcer.notEmpty (sValue, "ConditionValue");
    m_sSyntaxID = sSyntaxID;
    m_aConditions = new CommonsLinkedHashMap <> (aConditions);
  }

  /**
   * @return The syntax ID. Neither <code>null</code> nor empty.
   */
  @NonNull
  @Nonempty
  public String getSyntaxID ()
  {
    return m_sSyntaxID;
  }

  /**
   * @return A copy of the ordered conditions. Never <code>null</code> nor empty.
   */
  @NonNull
  @Nonempty
  @ReturnsMutableCopy
  public ICommonsOrderedMap <EDDDSourceField, String> getConditions ()
  {
    return m_aConditions.getClone ();
  }

  /**
   * @return The number of conditions. Always &gt; 0.
   */
  @Nonnegative
  public int getConditionCount ()
  {
    return m_aConditions.size ();
  }

  /**
   * Create a new path that has one more nested condition at the end.
   *
   * @param eSourceField
   *        The source field of the nested select. May not be <code>null</code> and may not be
   *        contained in this path yet.
   * @param sValue
   *        The condition value. May neither be <code>null</code> nor empty.
   * @return A new path and never <code>null</code>.
   */
  @NonNull
  public DDDMappingPath getWithCondition (@NonNull final EDDDSourceField eSourceField,
                                          @NonNull @Nonempty final String sValue)
  {
    ValueEnforcer.notNull (eSourceField, "SourceField");
    ValueEnforcer.isFalse ( () -> m_aConditions.containsKey (eSourceField),
                            () -> "The source field '" + eSourceField.getID () + "' is already part of the path");
    final ICommonsOrderedMap <EDDDSourceField, String> aConditions = m_aConditions.getClone ();
    aConditions.put (eSourceField, sValue);
    return new DDDMappingPath (m_sSyntaxID, aConditions);
  }

  /**
   * @return The conditions in a readable form like
   *         <code>[CustomizationID=a] &gt; [ProcessID=b]</code>. Never <code>null</code>.
   */
  @NonNull
  public String getConditionsAsString ()
  {
    return StringImplode.imploder ()
                        .source (m_aConditions.entrySet (), x -> "[" + x.getKey ().getID () + "=" + x.getValue () + "]")
                        .separator (" > ")
                        .build ();
  }

  @Override
  public boolean equals (final Object o)
  {
    if (o == this)
      return true;
    if (o == null || !getClass ().equals (o.getClass ()))
      return false;
    final DDDMappingPath rhs = (DDDMappingPath) o;
    // The order of the conditions is relevant
    return m_sSyntaxID.equals (rhs.m_sSyntaxID) &&
           new CommonsArrayList <> (m_aConditions.entrySet ()).equals (new CommonsArrayList <> (rhs.m_aConditions.entrySet ()));
  }

  @Override
  public int hashCode ()
  {
    return new HashCodeGenerator (this).append (m_sSyntaxID).append (m_aConditions).getHashCode ();
  }

  @Override
  public String toString ()
  {
    return new ToStringGenerator (null).append ("SyntaxID", m_sSyntaxID)
                                       .append ("Conditions", m_aConditions)
                                       .getToString ();
  }

  /**
   * Create a path with a single condition.
   *
   * @param sSyntaxID
   *        The syntax ID. May neither be <code>null</code> nor empty.
   * @param eSourceField
   *        The source field of the top-level select. May not be <code>null</code>.
   * @param sValue
   *        The condition value. May neither be <code>null</code> nor empty.
   * @return The new path and never <code>null</code>.
   */
  @NonNull
  public static DDDMappingPath of (@NonNull @Nonempty final String sSyntaxID,
                                   @NonNull final EDDDSourceField eSourceField,
                                   @NonNull @Nonempty final String sValue)
  {
    ValueEnforcer.notNull (eSourceField, "SourceField");
    final ICommonsOrderedMap <EDDDSourceField, String> aConditions = new CommonsLinkedHashMap <> ();
    aConditions.put (eSourceField, sValue);
    return new DDDMappingPath (sSyntaxID, aConditions);
  }
}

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

import java.util.Collection;
import java.util.Map;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.concurrent.Immutable;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.hashcode.HashCodeGenerator;
import com.helger.base.tostring.ToStringGenerator;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.CommonsLinkedHashMap;
import com.helger.collection.commons.CommonsLinkedHashSet;
import com.helger.collection.commons.ICommonsOrderedMap;
import com.helger.collection.commons.ICommonsOrderedSet;
import com.helger.ddd.model.EDDDDeterminedField;

/**
 * A single flattened mapping of a value provider list: the path of conditions plus the determined
 * values and flags at its end. This is the "row view" over the value provider tree.
 *
 * @author Philip Helger
 * @since 0.9.5
 */
@Immutable
public final class DDDMappingRow
{
  private final DDDMappingPath m_aPath;
  private final ICommonsOrderedMap <EDDDDeterminedField, String> m_aValues;
  private final ICommonsOrderedSet <String> m_aFlags;

  /**
   * Constructor
   *
   * @param aPath
   *        The path of the mapping. May not be <code>null</code>.
   * @param aValues
   *        The determined values in the order to be written. May not be <code>null</code>.
   * @param aFlags
   *        The flags in the order to be written. May be <code>null</code>.
   */
  public DDDMappingRow (@NonNull final DDDMappingPath aPath,
                        @NonNull final Map <EDDDDeterminedField, String> aValues,
                        @Nullable final Collection <String> aFlags)
  {
    ValueEnforcer.notNull (aPath, "Path");
    ValueEnforcer.notNullNoNullValue (aValues, "Values");
    m_aPath = aPath;
    m_aValues = new CommonsLinkedHashMap <> (aValues);
    m_aFlags = new CommonsLinkedHashSet <> (aFlags);
    ValueEnforcer.isTrue (m_aValues.isNotEmpty () || m_aFlags.isNotEmpty (),
                          "A mapping row needs at least one determined value or flag");
  }

  /**
   * @return The path of conditions. Never <code>null</code>.
   */
  @NonNull
  public DDDMappingPath getPath ()
  {
    return m_aPath;
  }

  /**
   * @return A copy of the ordered determined values. Never <code>null</code>.
   */
  @NonNull
  @ReturnsMutableCopy
  public ICommonsOrderedMap <EDDDDeterminedField, String> getValues ()
  {
    return m_aValues.getClone ();
  }

  /**
   * @param eField
   *        The determined field to query. May be <code>null</code>.
   * @return The value of that field or <code>null</code> if it is not set.
   */
  @Nullable
  public String getValue (@Nullable final EDDDDeterminedField eField)
  {
    return m_aValues.get (eField);
  }

  /**
   * @return A copy of the ordered flags. Never <code>null</code>.
   */
  @NonNull
  @ReturnsMutableCopy
  public ICommonsOrderedSet <String> getFlags ()
  {
    return m_aFlags.getClone ();
  }

  @Override
  public boolean equals (final Object o)
  {
    if (o == this)
      return true;
    if (o == null || !getClass ().equals (o.getClass ()))
      return false;
    final DDDMappingRow rhs = (DDDMappingRow) o;
    // The order of values and flags is relevant, because it is the order in the file
    return m_aPath.equals (rhs.m_aPath) &&
           new CommonsArrayList <> (m_aValues.entrySet ()).equals (new CommonsArrayList <> (rhs.m_aValues.entrySet ())) &&
           new CommonsArrayList <> (m_aFlags).equals (new CommonsArrayList <> (rhs.m_aFlags));
  }

  @Override
  public int hashCode ()
  {
    return new HashCodeGenerator (this).append (m_aPath).append (m_aValues).append (m_aFlags).getHashCode ();
  }

  @Override
  public String toString ()
  {
    return new ToStringGenerator (null).append ("Path", m_aPath)
                                       .append ("Values", m_aValues)
                                       .append ("Flags", m_aFlags)
                                       .getToString ();
  }
}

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

import org.jspecify.annotations.NonNull;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.Immutable;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.tostring.ToStringGenerator;

/**
 * A single change that a customization made to the base, as part of {@link DDDCustomResult}.
 *
 * @author Philip Helger
 * @since 1.0.0
 */
@Immutable
public final class DDDCustomChange
{
  private final EDDDCustomChangeType m_eType;
  private final String m_sSyntaxID;
  private final String m_sDescription;

  public DDDCustomChange (@NonNull final EDDDCustomChangeType eType,
                          @NonNull @Nonempty final String sSyntaxID,
                          @NonNull @Nonempty final String sDescription)
  {
    ValueEnforcer.notNull (eType, "Type");
    ValueEnforcer.notEmpty (sSyntaxID, "SyntaxID");
    ValueEnforcer.notEmpty (sDescription, "Description");
    m_eType = eType;
    m_sSyntaxID = sSyntaxID;
    m_sDescription = sDescription;
  }

  /**
   * @return The kind of change. Never <code>null</code>.
   */
  @NonNull
  public EDDDCustomChangeType getType ()
  {
    return m_eType;
  }

  /**
   * @return The ID of the syntax the change applies to. Neither <code>null</code> nor empty.
   */
  @NonNull
  @Nonempty
  public String getSyntaxID ()
  {
    return m_sSyntaxID;
  }

  /**
   * @return A human readable description of the change. Neither <code>null</code> nor empty.
   */
  @NonNull
  @Nonempty
  public String getDescription ()
  {
    return m_sDescription;
  }

  @Override
  public String toString ()
  {
    return new ToStringGenerator (null).append ("Type", m_eType)
                                       .append ("SyntaxID", m_sSyntaxID)
                                       .append ("Description", m_sDescription)
                                       .getToString ();
  }
}

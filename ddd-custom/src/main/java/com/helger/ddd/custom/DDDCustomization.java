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
import org.jspecify.annotations.Nullable;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.tostring.ToStringGenerator;
import com.helger.collection.commons.CommonsLinkedHashSet;
import com.helger.collection.commons.ICommonsOrderedSet;
import com.helger.ddd.model.DDDSyntaxList;
import com.helger.ddd.model.DDDValueProviderList;
import com.helger.io.resource.IReadableResource;

/**
 * Describes what to apply: the custom syntax list file and value provider list file (each
 * optional), the base, the conflict policy and the syntaxes and mappings to remove from the base.
 * Both custom files use the existing DDD 1.1 XML Schemas unchanged.
 *
 * @author Philip Helger
 * @since 1.0.0
 */
@NotThreadSafe
public class DDDCustomization
{
  public static final EDDDCustomBase DEFAULT_BASE = EDDDCustomBase.DEFAULT;
  public static final EDDDConflictPolicy DEFAULT_CONFLICT_POLICY = EDDDConflictPolicy.FAIL;

  private IReadableResource m_aSyntaxRes;
  private IReadableResource m_aValueProviderRes;
  private EDDDCustomBase m_eBase = DEFAULT_BASE;
  private IReadableResource m_aBaseSyntaxRes;
  private IReadableResource m_aBaseValueProviderRes;
  private EDDDConflictPolicy m_eConflictPolicy = DEFAULT_CONFLICT_POLICY;
  private final ICommonsOrderedSet <String> m_aRemovedSyntaxIDs = new CommonsLinkedHashSet <> ();
  private final ICommonsOrderedSet <DDDMappingPath> m_aRemovedMappings = new CommonsLinkedHashSet <> ();

  public DDDCustomization ()
  {}

  /**
   * @return The custom syntax list resource. May be <code>null</code>.
   */
  @Nullable
  public IReadableResource getSyntaxResource ()
  {
    return m_aSyntaxRes;
  }

  /**
   * Set the custom syntax list. Security note: a syntax list is trusted code. Its XPath expressions
   * are evaluated as they are and, when Saxon is used, can read local files and URLs (e.g. via
   * <code>doc</code> or <code>unparsed-text</code>). Never use a syntax list from an untrusted
   * source.
   *
   * @param aRes
   *        The custom syntax list resource. May be <code>null</code>.
   * @return this for chaining
   */
  @NonNull
  public DDDCustomization setSyntaxResource (@Nullable final IReadableResource aRes)
  {
    m_aSyntaxRes = aRes;
    return this;
  }

  /**
   * @return The custom value provider list resource. May be <code>null</code>.
   */
  @Nullable
  public IReadableResource getValueProviderResource ()
  {
    return m_aValueProviderRes;
  }

  /**
   * @param aRes
   *        The custom value provider list resource. May be <code>null</code>.
   * @return this for chaining
   */
  @NonNull
  public DDDCustomization setValueProviderResource (@Nullable final IReadableResource aRes)
  {
    m_aValueProviderRes = aRes;
    return this;
  }

  /**
   * @return The base to apply the customization to, if no explicit base resource is set. Never
   *         <code>null</code>. Defaults to {@link #DEFAULT_BASE}.
   */
  @NonNull
  public EDDDCustomBase getBase ()
  {
    return m_eBase;
  }

  /**
   * @param eBase
   *        The base to apply the customization to. May not be <code>null</code>.
   * @return this for chaining
   */
  @NonNull
  public DDDCustomization setBase (@NonNull final EDDDCustomBase eBase)
  {
    ValueEnforcer.notNull (eBase, "Base");
    m_eBase = eBase;
    return this;
  }

  /**
   * @return The explicit base syntax list resource. If set, it takes precedence over
   *         {@link #getBase()}. May be <code>null</code>.
   */
  @Nullable
  public IReadableResource getBaseSyntaxResource ()
  {
    return m_aBaseSyntaxRes;
  }

  /**
   * Set an explicit base syntax list, e.g. the effective output of another customization, to layer
   * several customizations.
   *
   * @param aRes
   *        The explicit base syntax list resource. May be <code>null</code>.
   * @return this for chaining
   */
  @NonNull
  public DDDCustomization setBaseSyntaxResource (@Nullable final IReadableResource aRes)
  {
    m_aBaseSyntaxRes = aRes;
    return this;
  }

  /**
   * @return The explicit base value provider list resource. If set, it takes precedence over
   *         {@link #getBase()}. May be <code>null</code>.
   */
  @Nullable
  public IReadableResource getBaseValueProviderResource ()
  {
    return m_aBaseValueProviderRes;
  }

  /**
   * Set an explicit base value provider list, e.g. the effective output of another customization,
   * to layer several customizations.
   *
   * @param aRes
   *        The explicit base value provider list resource. May be <code>null</code>.
   * @return this for chaining
   */
  @NonNull
  public DDDCustomization setBaseValueProviderResource (@Nullable final IReadableResource aRes)
  {
    m_aBaseValueProviderRes = aRes;
    return this;
  }

  /**
   * @return The effective base syntax list resource to use. <code>null</code> means "start from an
   *         empty list".
   */
  @Nullable
  public IReadableResource getEffectiveBaseSyntaxResource ()
  {
    if (m_aBaseSyntaxRes != null)
      return m_aBaseSyntaxRes;
    return m_eBase == EDDDCustomBase.DEFAULT ? DDDSyntaxList.DEFAULT_SYNTAX_LIST_RES : null;
  }

  /**
   * @return The effective base value provider list resource to use. <code>null</code> means "start
   *         from an empty list".
   */
  @Nullable
  public IReadableResource getEffectiveBaseValueProviderResource ()
  {
    if (m_aBaseValueProviderRes != null)
      return m_aBaseValueProviderRes;
    return m_eBase == EDDDCustomBase.DEFAULT ? DDDValueProviderList.DEFAULT_VALUE_PROVIDER_LIST_RES : null;
  }

  /**
   * @return The conflict policy. Never <code>null</code>. Defaults to
   *         {@link #DEFAULT_CONFLICT_POLICY}.
   */
  @NonNull
  public EDDDConflictPolicy getConflictPolicy ()
  {
    return m_eConflictPolicy;
  }

  /**
   * @param eConflictPolicy
   *        The conflict policy for the whole customization. May not be <code>null</code>.
   * @return this for chaining
   */
  @NonNull
  public DDDCustomization setConflictPolicy (@NonNull final EDDDConflictPolicy eConflictPolicy)
  {
    ValueEnforcer.notNull (eConflictPolicy, "ConflictPolicy");
    m_eConflictPolicy = eConflictPolicy;
    return this;
  }

  /**
   * @return The IDs of the base syntaxes to remove, in the order they were added. Never
   *         <code>null</code>.
   */
  @NonNull
  @ReturnsMutableCopy
  public ICommonsOrderedSet <String> getAllRemovedSyntaxIDs ()
  {
    return m_aRemovedSyntaxIDs.getClone ();
  }

  /**
   * Remove a syntax from the base. The value providers of that syntax are removed as well.
   *
   * @param sSyntaxID
   *        The ID of the syntax to remove. May neither be <code>null</code> nor empty.
   * @return this for chaining
   */
  @NonNull
  public DDDCustomization removeSyntax (@NonNull @Nonempty final String sSyntaxID)
  {
    ValueEnforcer.notEmpty (sSyntaxID, "SyntaxID");
    m_aRemovedSyntaxIDs.add (sSyntaxID);
    return this;
  }

  /**
   * @return The paths of the base mappings to remove, in the order they were added. Never
   *         <code>null</code>.
   */
  @NonNull
  @ReturnsMutableCopy
  public ICommonsOrderedSet <DDDMappingPath> getAllRemovedMappings ()
  {
    return m_aRemovedMappings.getClone ();
  }

  /**
   * Remove a single mapping from the base. Elements that are empty afterwards are pruned.
   *
   * @param aPath
   *        The path of the mapping to remove. May not be <code>null</code>.
   * @return this for chaining
   */
  @NonNull
  public DDDCustomization removeMapping (@NonNull final DDDMappingPath aPath)
  {
    ValueEnforcer.notNull (aPath, "Path");
    m_aRemovedMappings.add (aPath);
    return this;
  }

  @Override
  public String toString ()
  {
    return new ToStringGenerator (null).append ("SyntaxRes", m_aSyntaxRes)
                                       .append ("ValueProviderRes", m_aValueProviderRes)
                                       .append ("Base", m_eBase)
                                       .append ("BaseSyntaxRes", m_aBaseSyntaxRes)
                                       .append ("BaseValueProviderRes", m_aBaseValueProviderRes)
                                       .append ("ConflictPolicy", m_eConflictPolicy)
                                       .append ("RemovedSyntaxIDs", m_aRemovedSyntaxIDs)
                                       .append ("RemovedMappings", m_aRemovedMappings)
                                       .getToString ();
  }
}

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

import java.io.File;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.helger.annotation.concurrent.GuardedBy;
import com.helger.annotation.concurrent.ThreadSafe;
import com.helger.base.concurrent.SimpleLock;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.state.EChange;
import com.helger.base.string.StringImplode;
import com.helger.ddd.DocumentDetailsDeterminator;
import com.helger.diagnostics.error.list.ErrorList;
import com.helger.io.resource.IReadableResource;

/**
 * Holds a {@link DocumentDetailsDeterminator} that is built from a {@link DDDCustomization} and
 * rebuilt when one of the custom files changes. The library starts no threads: the application
 * calls {@link #checkForChanges()} from its own scheduler. If a changed file is invalid, the errors
 * are logged and the last good determinator stays active.<br>
 * Only file based resources (where <code>getAsFile ()</code> returns a file) are watched.
 *
 * @author Philip Helger
 * @since 0.9.5
 */
@ThreadSafe
public class DDDCustomDeterminatorProvider
{
  private static final Logger LOGGER = LoggerFactory.getLogger (DDDCustomDeterminatorProvider.class);

  private final DDDCustomization m_aCustom;
  private final DDDCustomValidator m_aValidator;
  private final Consumer <? super DocumentDetailsDeterminator> m_aConfigurator;
  private final SimpleLock m_aLock = new SimpleLock ();
  private final AtomicReference <DDDCustomResult> m_aResult = new AtomicReference <> ();
  private final AtomicReference <DocumentDetailsDeterminator> m_aDDD = new AtomicReference <> ();
  @GuardedBy ("m_aLock")
  private long m_nSyntaxLastModified;
  @GuardedBy ("m_aLock")
  private long m_nValueProviderLastModified;

  /**
   * Constructor. The determinator is built immediately.
   *
   * @param aCustom
   *        The customization to apply. Must not be changed afterwards. May not be
   *        <code>null</code>.
   * @param aValidator
   *        The validator to use, e.g. with a VESID checker. May be <code>null</code> to use a
   *        default validator.
   * @param aConfigurator
   *        An optional callback to configure each newly created determinator (unwrappers, log
   *        handler, identifier factory etc.). May be <code>null</code>.
   * @throws IllegalStateException
   *         if the customization is invalid initially
   */
  public DDDCustomDeterminatorProvider (@NonNull final DDDCustomization aCustom,
                                        @Nullable final DDDCustomValidator aValidator,
                                        @Nullable final Consumer <? super DocumentDetailsDeterminator> aConfigurator)
  {
    ValueEnforcer.notNull (aCustom, "Custom");
    m_aCustom = aCustom;
    m_aValidator = aValidator != null ? aValidator : new DDDCustomValidator ();
    m_aConfigurator = aConfigurator;

    final ErrorList aErrorList = m_aLock.lockedGet (this::_rebuild);
    if (aErrorList.containsAtLeastOneError ())
      throw new IllegalStateException ("The initial DDD customization is invalid:\n" + _getErrorText (aErrorList));
  }

  @NonNull
  private static String _getErrorText (@NonNull final ErrorList aErrorList)
  {
    return StringImplode.imploder ()
                        .source (aErrorList.getAllFailures (), x -> x.getAsString (Locale.ROOT))
                        .separator ('\n')
                        .build ();
  }

  private static long _getLastModified (@Nullable final IReadableResource aRes)
  {
    if (aRes == null)
      return 0;
    final File aFile = aRes.getAsFile ();
    return aFile == null ? 0 : aFile.lastModified ();
  }

  /**
   * Rebuild the determinator. Must be called inside the lock.
   *
   * @return The errors and infos of the build. Never <code>null</code>.
   */
  @NonNull
  private ErrorList _rebuild ()
  {
    m_nSyntaxLastModified = _getLastModified (m_aCustom.getSyntaxResource ());
    m_nValueProviderLastModified = _getLastModified (m_aCustom.getValueProviderResource ());

    final ErrorList aErrorList = new ErrorList ();
    final DDDCustomResult aResult = m_aValidator.validate (m_aCustom, aErrorList);
    if (aResult != null)
    {
      final DocumentDetailsDeterminator aDDD = new DocumentDetailsDeterminator (aResult.getSyntaxList (),
                                                                                aResult.getValueProviderList ());
      if (m_aConfigurator != null)
        m_aConfigurator.accept (aDDD);
      m_aResult.set (aResult);
      m_aDDD.set (aDDD);
    }
    return aErrorList;
  }

  /**
   * @return The currently active determinator. Never <code>null</code>.
   */
  @NonNull
  public DocumentDetailsDeterminator getDeterminator ()
  {
    return m_aDDD.get ();
  }

  /**
   * @return The customization result the active determinator was built from. Never
   *         <code>null</code>.
   */
  @NonNull
  public DDDCustomResult getCustomResult ()
  {
    return m_aResult.get ();
  }

  /**
   * Rebuild the determinator unconditionally. If the customization is invalid, the errors are
   * logged and the last good determinator stays active.
   *
   * @return {@link EChange#CHANGED} if a new determinator is active.
   */
  @NonNull
  public EChange reload ()
  {
    final ErrorList aErrorList = m_aLock.lockedGet (this::_rebuild);
    if (aErrorList.containsAtLeastOneError ())
    {
      LOGGER.error ("Failed to reload the DDD customization - keeping the last good state:\n" +
                    _getErrorText (aErrorList));
      return EChange.UNCHANGED;
    }
    LOGGER.info ("Successfully reloaded the DDD customization");
    return EChange.CHANGED;
  }

  /**
   * Check if the modification time of one of the custom files changed and, if so, rebuild the
   * determinator. Call this regularly from the application's scheduler.
   *
   * @return {@link EChange#CHANGED} if a new determinator is active.
   */
  @NonNull
  public EChange checkForChanges ()
  {
    final boolean bChanged = m_aLock.lockedBoolean ( () -> _getLastModified (m_aCustom.getSyntaxResource ()) !=
                                                           m_nSyntaxLastModified ||
                                                           _getLastModified (m_aCustom.getValueProviderResource ()) !=
                                                                                     m_nValueProviderLastModified);
    if (!bChanged)
      return EChange.UNCHANGED;
    return reload ();
  }
}

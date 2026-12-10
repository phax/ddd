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
package com.helger.ddd;

import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;

import javax.xml.namespace.QName;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Element;

import com.helger.annotation.misc.ChangeNextMajorRelease;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.log.ILogHandler;
import com.helger.base.string.StringHelper;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.ICommonsList;
import com.helger.ddd.model.DDDSyntax;
import com.helger.ddd.model.DDDSyntaxList;
import com.helger.ddd.model.DDDValueProviderList;
import com.helger.ddd.model.DDDValueProviderPerSyntax;
import com.helger.ddd.model.EDDDSourceField;
import com.helger.ddd.model.VPDeterminedFlags;
import com.helger.ddd.model.VPDeterminedValues;
import com.helger.ddd.unwrap.DDDDocumentUnwrapperSBDH;
import com.helger.ddd.unwrap.DDDDocumentUnwrapperXHE;
import com.helger.diagnostics.error.list.ErrorList;
import com.helger.peppolid.IDocumentTypeIdentifier;
import com.helger.peppolid.IParticipantIdentifier;
import com.helger.peppolid.IProcessIdentifier;
import com.helger.peppolid.factory.IIdentifierFactory;
import com.helger.peppolid.factory.PeppolIdentifierFactory;
import com.helger.peppolid.factory.SimpleIdentifierFactory;
import com.helger.peppolid.peppol.PeppolIdentifierHelper;
import com.helger.peppolid.peppol.doctype.PeppolDocumentTypeIdentifierParts;
import com.helger.xml.XMLHelper;

/**
 * Determine the document details from the payload.
 *
 * @author Philip Helger
 */
public final class DocumentDetailsDeterminator
{
  public static final String DEFAULT_PARTICIPANT_ID_SCHEME = PeppolIdentifierHelper.PARTICIPANT_SCHEME_ISO6523_ACTORID_UPIS;

  private static final Logger LOGGER = LoggerFactory.getLogger (DocumentDetailsDeterminator.class);

  /**
   * A log handler that redirects a single level to a legacy handler and delegates everything else
   * to another log handler. Needed for the deprecated separate setters only.
   */
  @ChangeNextMajorRelease ("Remove again in 0.10.0+")
  private static final class LegacyLevelLogHandler implements ILogHandler
  {
    private final ILogHandler m_aDelegate;
    private final Consumer <String> m_aInfoHdl;
    private final Consumer <String> m_aWarnHdl;
    private final Consumer <String> m_aErrorHdl;

    LegacyLevelLogHandler (@NonNull final ILogHandler aDelegate,
                           @Nullable final Consumer <String> aInfoHdl,
                           @Nullable final Consumer <String> aWarnHdl,
                           @Nullable final Consumer <String> aErrorHdl)
    {
      m_aDelegate = aDelegate;
      m_aInfoHdl = aInfoHdl;
      m_aWarnHdl = aWarnHdl;
      m_aErrorHdl = aErrorHdl;
    }

    @Override
    public void trace (@NonNull final String sMsg, @Nullable final Throwable aThrowable)
    {
      m_aDelegate.trace (sMsg, aThrowable);
    }

    @Override
    public void debug (@NonNull final String sMsg, @Nullable final Throwable aThrowable)
    {
      m_aDelegate.debug (sMsg, aThrowable);
    }

    @Override
    public void info (@NonNull final String sMsg, @Nullable final Throwable aThrowable)
    {
      if (m_aInfoHdl != null)
        m_aInfoHdl.accept (sMsg);
      else
        m_aDelegate.info (sMsg, aThrowable);
    }

    @Override
    public void warn (@NonNull final String sMsg, @Nullable final Throwable aThrowable)
    {
      if (m_aWarnHdl != null)
        m_aWarnHdl.accept (sMsg);
      else
        m_aDelegate.warn (sMsg, aThrowable);
    }

    @Override
    public void error (@NonNull final String sMsg, @Nullable final Throwable aThrowable)
    {
      if (m_aErrorHdl != null)
        m_aErrorHdl.accept (sMsg);
      else
        m_aDelegate.error (sMsg, aThrowable);
    }
  }

  private final DDDSyntaxList m_aSyntaxList;
  private final DDDValueProviderList m_aValueProviderList;
  private IIdentifierFactory m_aIF = SimpleIdentifierFactory.INSTANCE;
  private IParticipantIdentifier m_aFallbackSenderID;
  private IParticipantIdentifier m_aFallbackReceiverID;
  private String m_sParticipantIDScheme = DEFAULT_PARTICIPANT_ID_SCHEME;
  private Function <String, String> m_aDocTypeIDSchemeDeterminator = PeppolIdentifierFactory.INSTANCE::getDefaultDocumentTypeIdentifierScheme;
  private Function <String, String> m_aProcessIDSchemeDeterminator = x -> PeppolIdentifierHelper.DEFAULT_PROCESS_SCHEME;
  private final ICommonsList <IDDDDocumentUnwrapper> m_aUnwrappers = new CommonsArrayList <> ();
  private ILogHandler m_aLogHandler = ILogHandler.createForLogger (LOGGER);

  public DocumentDetailsDeterminator (@NonNull final DDDSyntaxList aSyntaxList,
                                      @NonNull final DDDValueProviderList aValueProviderList)
  {
    ValueEnforcer.notNull (aSyntaxList, "SyntaxList");
    ValueEnforcer.notNull (aValueProviderList, "ValueProviderList");
    m_aSyntaxList = aSyntaxList;
    m_aValueProviderList = aValueProviderList;
  }

  /**
   * @return The syntax list provided in the constructor. Never <code>null</code>.
   * @since 0.3.3
   */
  @NonNull
  public DDDSyntaxList getSyntaxList ()
  {
    return m_aSyntaxList;
  }

  /**
   * @return The value provider list provided in the constructor. Never <code>null</code>.
   * @since 0.3.3
   */
  @NonNull
  public DDDValueProviderList getValueProviderList ()
  {
    return m_aValueProviderList;
  }

  /**
   * @return The Identifier Factory used internally to created structured IDs. Never
   *         <code>null</code>.
   */
  @NonNull
  public IIdentifierFactory getIdentifierFactory ()
  {
    return m_aIF;
  }

  /**
   * Set the Identifier Factory to be used. By default the {@link SimpleIdentifierFactory} is used.
   *
   * @param aIF
   *        The Identifier Factory to use. May not be <code>null</code>.
   * @return this for chaining
   */
  @NonNull
  public DocumentDetailsDeterminator setIdentifierFactory (@NonNull final IIdentifierFactory aIF)
  {
    ValueEnforcer.notNull (aIF, "IdentifierFactory");
    m_aIF = aIF;
    return this;
  }

  /**
   * @return The fallback sending participant ID in case non could be determined from the payload.
   *         May be <code>null</code>.
   */
  @Nullable
  public IParticipantIdentifier getFallbackSenderID ()
  {
    return m_aFallbackSenderID;
  }

  @NonNull
  public DocumentDetailsDeterminator setFallbackSenderID (@Nullable final IParticipantIdentifier aFallbackSenderID)
  {
    m_aFallbackSenderID = aFallbackSenderID;
    return this;
  }

  /**
   * @return The fallback receiving participant ID in case non could be determined from the payload.
   *         May be <code>null</code>.
   */
  @Nullable
  public IParticipantIdentifier getFallbackReceiverID ()
  {
    return m_aFallbackReceiverID;
  }

  @NonNull
  public DocumentDetailsDeterminator setFallbackReceiverID (@Nullable final IParticipantIdentifier aFallbackReceiverID)
  {
    m_aFallbackReceiverID = aFallbackReceiverID;
    return this;
  }

  /**
   * @return The Participant Identifier Scheme to be used. Defaults to the Peppol one. May be
   *         <code>null</code>.
   * @since 0.1.3
   */
  @Nullable
  public String getParticipantIDScheme ()
  {
    return m_sParticipantIDScheme;
  }

  @NonNull
  public DocumentDetailsDeterminator setParticipantIDScheme (@Nullable final String sParticipantIDScheme)
  {
    m_sParticipantIDScheme = sParticipantIDScheme;
    return this;
  }

  /**
   * @return The Document Type Identifier Scheme determinator to be used. Defaults to using the
   *         Peppol schemes. Never <code>null</code>.
   */
  @NonNull
  public Function <String, String> getDocTypeIDSchemeDeterminator ()
  {
    return m_aDocTypeIDSchemeDeterminator;
  }

  @NonNull
  public DocumentDetailsDeterminator setDocTypeIDSchemeDeterminator (@NonNull final Function <String, String> a)
  {
    ValueEnforcer.notNull (a, "DocTypeIDSchemeDeterminator");
    m_aDocTypeIDSchemeDeterminator = a;
    return this;
  }

  /**
   * @return The Process Identifier Scheme determinator to be used. Defaults to using the Peppol
   *         scheme. Never <code>null</code>.
   */
  @NonNull
  public Function <String, String> getProcessIDSchemeDeterminator ()
  {
    return m_aProcessIDSchemeDeterminator;
  }

  @NonNull
  public DocumentDetailsDeterminator setProcessIDSchemeDeterminator (@NonNull final Function <String, String> a)
  {
    ValueEnforcer.notNull (a, "ProcessIDSchemeDeterminator");
    m_aProcessIDSchemeDeterminator = a;
    return this;
  }

  /**
   * @return The log handler that receives the info, warning and error messages that occurred during
   *         document detail determination. Default is to log to the logger of this class. Never
   *         <code>null</code>.
   * @since 0.9.1
   */
  @NonNull
  public ILogHandler getLogHandler ()
  {
    return m_aLogHandler;
  }

  /**
   * Set the log handler that receives all info, warning and error messages that occur during
   * document detail determination. This replaces any handler set by the deprecated level specific
   * setters. Use for example {@link ILogHandler#createForLogger(Logger)},
   * {@link ILogHandler#createForConsumer(Consumer)} or <code>ErrorListLogHandler</code> to collect
   * the messages.
   *
   * @param aLogHandler
   *        The log handler to be used. May not be <code>null</code>.
   * @return this for chaining
   * @since 0.9.1
   */
  @NonNull
  public DocumentDetailsDeterminator setLogHandler (@NonNull final ILogHandler aLogHandler)
  {
    ValueEnforcer.notNull (aLogHandler, "LogHandler");
    m_aLogHandler = aLogHandler;
    return this;
  }

  /**
   * @return The handler for "information" messages that occurred during document detail
   *         determination. Never <code>null</code>.
   * @deprecated Since 0.9.1; use {@link #getLogHandler()} instead.
   */
  @NonNull
  @Deprecated (since = "0.9.1")
  public Consumer <String> getInfoHdl ()
  {
    return m_aLogHandler::info;
  }

  /**
   * @param aInfoHdl
   *        The handler for "information" messages. May not be <code>null</code>.
   * @return this for chaining
   * @deprecated Since 0.9.1; use {@link #setLogHandler(ILogHandler)} instead.
   */
  @NonNull
  @Deprecated (since = "0.9.1")
  public DocumentDetailsDeterminator setInfoHdl (@NonNull final Consumer <String> aInfoHdl)
  {
    ValueEnforcer.notNull (aInfoHdl, "InfoHdl");
    m_aLogHandler = new LegacyLevelLogHandler (m_aLogHandler, aInfoHdl, null, null);
    return this;
  }

  /**
   * @return The handler for "warning" messages that occurred during document detail determination.
   *         Never <code>null</code>.
   * @deprecated Since 0.9.1; use {@link #getLogHandler()} instead.
   */
  @NonNull
  @Deprecated (since = "0.9.1")
  public Consumer <String> getWarnHdl ()
  {
    return m_aLogHandler::warn;
  }

  /**
   * @param aWarnHdl
   *        The handler for "warning" messages. May not be <code>null</code>.
   * @return this for chaining
   * @deprecated Since 0.9.1; use {@link #setLogHandler(ILogHandler)} instead.
   */
  @NonNull
  @Deprecated (since = "0.9.1")
  public DocumentDetailsDeterminator setWarnHdl (@NonNull final Consumer <String> aWarnHdl)
  {
    ValueEnforcer.notNull (aWarnHdl, "WarnHdl");
    m_aLogHandler = new LegacyLevelLogHandler (m_aLogHandler, null, aWarnHdl, null);
    return this;
  }

  /**
   * @return The handler for "error" messages that occurred during document detail determination.
   *         Never <code>null</code>.
   * @deprecated Since 0.9.1; use {@link #getLogHandler()} instead.
   */
  @NonNull
  @Deprecated (since = "0.9.1")
  public Consumer <String> getErrorHdl ()
  {
    return m_aLogHandler::error;
  }

  /**
   * @param aErrorHdl
   *        The handler for "error" messages. May not be <code>null</code>.
   * @return this for chaining
   * @deprecated Since 0.9.1; use {@link #setLogHandler(ILogHandler)} instead.
   */
  @NonNull
  @Deprecated (since = "0.9.1")
  public DocumentDetailsDeterminator setErrorHdl (@NonNull final Consumer <String> aErrorHdl)
  {
    ValueEnforcer.notNull (aErrorHdl, "ErrorHdl");
    m_aLogHandler = new LegacyLevelLogHandler (m_aLogHandler, null, null, aErrorHdl);
    return this;
  }

  /**
   * Add a single document unwrapper for detecting and extracting payloads from envelope formats.
   *
   * @param aUnwrapper
   *        The unwrapper to add. May not be <code>null</code>.
   * @return this for chaining
   * @since 0.8.4
   */
  @NonNull
  public DocumentDetailsDeterminator addUnwrapper (@NonNull final IDDDDocumentUnwrapper aUnwrapper)
  {
    ValueEnforcer.notNull (aUnwrapper, "Unwrapper");
    m_aUnwrappers.add (aUnwrapper);
    return this;
  }

  /**
   * Add the default unwrappers for SBDH and XHE envelope detection.
   *
   * @return this for chaining
   * @since 0.8.4
   */
  @NonNull
  public DocumentDetailsDeterminator addDefaultUnwrappers ()
  {
    m_aUnwrappers.add (DDDDocumentUnwrapperSBDH.INSTANCE);
    m_aUnwrappers.add (DDDDocumentUnwrapperXHE.INSTANCE);
    return this;
  }

  @Nullable
  private IParticipantIdentifier _createPID (@Nullable final String sSchemeID, @Nullable final String sValue)
  {
    final String sRealSchemeID = StringHelper.trim (sSchemeID);
    final String sRealValue = StringHelper.trim (sValue);

    final String sPIDValue;
    if (StringHelper.isEmpty (sRealSchemeID))
    {
      if (StringHelper.isEmpty (sRealValue))
        return null;
      sPIDValue = sRealValue;
    }
    else
    {
      if (StringHelper.isEmpty (sRealValue))
        sPIDValue = sRealSchemeID;
      else
        sPIDValue = sRealSchemeID + ":" + sRealValue;
    }

    // Participant ID Scheme: iso6523-actorid-upis
    // Scheme is e.g. "0088"
    return m_aIF.createParticipantIdentifier (m_sParticipantIDScheme, sPIDValue);
  }

  /**
   * Find the document details from the provided XML root element. This is the main entry point.
   *
   * @param aRootElement
   *        The root element of the XML document. May not be <code>null</code>.
   * @return The document details or <code>null</code> if the document type could not be determined.
   * @see #findDocumentDetails(Element, IDDDDocumentUnwrappingCallback, Consumer)
   */
  @Nullable
  public DocumentDetails findDocumentDetails (@NonNull final Element aRootElement)
  {
    return findDocumentDetails (aRootElement, null, null);
  }

  /**
   * Find the document details from the provided XML root element and provide a consumer to capture
   * any potentially unwrapped inner element.
   *
   * @param aRootElement
   *        The root element of the XML document. May not be <code>null</code>.
   * @param aUnwrappingCallback
   *        The unwrapping callback to be invoked for each unwrapping level. May be
   *        <code>null</code> (since 0.8.10).
   * @param aEffectiveElementConsumer
   *        An optional consumer that receives the effective (potentially unwrapped) element that
   *        was used for document detail determination. May be <code>null</code>.
   * @return The document details or <code>null</code> if the document type could not be determined.
   * @since 0.8.5
   */
  @Nullable
  public DocumentDetails findDocumentDetails (@NonNull final Element aRootElement,
                                              @Nullable final IDDDDocumentUnwrappingCallback aUnwrappingCallback,
                                              @Nullable final Consumer <Element> aEffectiveElementConsumer)
  {
    ValueEnforcer.notNull (aRootElement, "RootElement");

    // Try to unwrap envelope formats (potentially recursive: SBDH -> XHE -> business doc)
    // Theoretically an unwrapper may allow to be used self-recursively
    Element aEffectiveElement = aRootElement;
    final ICommonsList <String> aWrappingTypes = new CommonsArrayList <> ();
    boolean bUnwrapped;
    do
    {
      bUnwrapped = false;
      for (final IDDDDocumentUnwrapper aUnwrapper : m_aUnwrappers)
      {
        final Element aInnerElement = aUnwrapper.unwrap (aEffectiveElement);
        if (aInnerElement != null)
        {
          // Invoke callback
          if (aUnwrappingCallback != null)
            aUnwrappingCallback.onUnwrap (aUnwrapper, aEffectiveElement, aInnerElement);

          m_aLogHandler.info ("Unwrapped envelope of type '" + aUnwrapper.getWrappingType () + "'");
          aEffectiveElement = aInnerElement;
          aWrappingTypes.add (aUnwrapper.getWrappingType ());
          bUnwrapped = true;
          break;
        }
      }
    } while (bUnwrapped);

    // Notify consumer about the effective element
    if (aEffectiveElementConsumer != null)
      aEffectiveElementConsumer.accept (aEffectiveElement);

    // Get the qualified name of the root element
    final QName aQName = XMLHelper.getQName (aEffectiveElement);
    m_aLogHandler.info ("Searching document details for " + aQName.toString ());

    // First find the matching syntax from the root element
    final DDDSyntax aSyntax = m_aSyntaxList.findMatchingSyntax (aEffectiveElement);
    if (aSyntax == null)
    {
      m_aLogHandler.error ("Unsupported Document Type syntax " + aQName.toString ());
      return null;
    }

    // Find the value provider for the selected syntax
    final DDDValueProviderPerSyntax aValueProvider = m_aValueProviderList.getValueProviderPerSyntax (aSyntax.getID ());
    if (aValueProvider == null)
    {
      m_aLogHandler.error ("The value provider has no mapping for syntax with ID '" + aSyntax.getID () + "'");
      return null;
    }

    // Get all the values from the source XML
    final ErrorList aErrorList = new ErrorList ();
    final String sCustomizationID = aSyntax.getValue (EDDDSourceField.CUSTOMIZATION_ID, aEffectiveElement, aErrorList);
    // optional
    String sProcessID = aSyntax.getValue (EDDDSourceField.PROCESS_ID, aEffectiveElement, aErrorList);
    final String sSenderIDScheme = aSyntax.getValue (EDDDSourceField.SENDER_ID_SCHEME, aEffectiveElement, aErrorList);
    final String sSenderIDValue = aSyntax.getValue (EDDDSourceField.SENDER_ID_VALUE, aEffectiveElement, aErrorList);
    IParticipantIdentifier aSenderID = _createPID (sSenderIDScheme, sSenderIDValue);
    final String sReceiverIDScheme = aSyntax.getValue (EDDDSourceField.RECEIVER_ID_SCHEME,
                                                       aEffectiveElement,
                                                       aErrorList);
    final String sReceiverIDValue = aSyntax.getValue (EDDDSourceField.RECEIVER_ID_VALUE, aEffectiveElement, aErrorList);
    IParticipantIdentifier aReceiverID = _createPID (sReceiverIDScheme, sReceiverIDValue);
    final String sBusinessDocumentID = aSyntax.getValue (EDDDSourceField.BUSINESS_DOCUMENT_ID,
                                                         aEffectiveElement,
                                                         aErrorList);
    final String sSenderName = aSyntax.getValue (EDDDSourceField.SENDER_NAME, aEffectiveElement, aErrorList);
    final String sSenderCountryCode = aSyntax.getValue (EDDDSourceField.SENDER_COUNTRY_CODE,
                                                        aEffectiveElement,
                                                        aErrorList);
    final String sReceiverName = aSyntax.getValue (EDDDSourceField.RECEIVER_NAME, aEffectiveElement, aErrorList);
    final String sReceiverCountryCode = aSyntax.getValue (EDDDSourceField.RECEIVER_COUNTRY_CODE,
                                                          aEffectiveElement,
                                                          aErrorList);
    // optional value
    String sSyntaxVersion = aSyntax.getVersion ();
    String sVESID = null;

    // Debug log specific value found while retrieving certain values
    if (LOGGER.isDebugEnabled ())
      aErrorList.getAllFailures ().forEach (x -> LOGGER.debug (x.getAsString (Locale.US)));

    // Handle fallbacks (if any)
    if (aSenderID == null && m_aFallbackSenderID != null)
    {
      m_aLogHandler.warn ("Falling back to the default sender ID '" + m_aFallbackSenderID.getURIEncoded () + "'");
      aSenderID = m_aFallbackSenderID;
    }
    if (aReceiverID == null && m_aFallbackReceiverID != null)
    {
      m_aLogHandler.warn ("Falling back to the default receiver ID '" + m_aFallbackReceiverID.getURIEncoded () + "'");
      aReceiverID = m_aFallbackReceiverID;
    }

    // Source value provider
    final String sSourceProcessID = sProcessID;
    final Function <EDDDSourceField, String> fctFieldProvider = field -> (switch (field)
    {
      case CUSTOMIZATION_ID -> sCustomizationID;
      case PROCESS_ID -> sSourceProcessID;
      case BUSINESS_DOCUMENT_ID -> sBusinessDocumentID;
      case SENDER_ID_SCHEME -> sSenderIDScheme;
      case SENDER_ID_VALUE -> sSenderIDValue;
      case SENDER_NAME -> sSenderName;
      case SENDER_COUNTRY_CODE -> sSenderCountryCode;
      case RECEIVER_ID_SCHEME -> sReceiverIDScheme;
      case RECEIVER_ID_VALUE -> sReceiverIDValue;
      case RECEIVER_NAME -> sReceiverName;
      case RECEIVER_COUNTRY_CODE -> sReceiverCountryCode;
    });

    // Target value setter
    final VPDeterminedValues aDeterminedMatches = new VPDeterminedValues ();
    final VPDeterminedFlags aDeterminedFlags = new VPDeterminedFlags ();
    aValueProvider.forAllDeducedValues (fctFieldProvider, aDeterminedMatches, aDeterminedFlags);

    String sProfileName = null;
    for (final var aEntry : aDeterminedMatches)
    {
      final String sNewValue = aEntry.getValue ();
      // "case null" makes this an enhanced switch statement, so the compiler checks that all
      // determined fields are handled
      switch (aEntry.getKey ())
      {
        case PROCESS_ID -> sProcessID = sNewValue;
        case SYNTAX_VERSION -> sSyntaxVersion = sNewValue;
        case VESID -> sVESID = sNewValue;
        case PROFILE_NAME -> sProfileName = sNewValue;
        case null -> throw new IllegalStateException ("The determined field is null");
      }
    }

    // Assemble Document Type ID
    final IDocumentTypeIdentifier aDocTypeID;
    if (StringHelper.isNotEmpty (sCustomizationID) && StringHelper.isNotEmpty (sSyntaxVersion))
    {
      final String sDocTypeIDValue = new PeppolDocumentTypeIdentifierParts (aEffectiveElement.getNamespaceURI (),
                                                                            aEffectiveElement.getLocalName (),
                                                                            sCustomizationID,
                                                                            sSyntaxVersion).getAsDocumentTypeIdentifierValue ();
      final String sDocTypeIDScheme = m_aDocTypeIDSchemeDeterminator.apply (sDocTypeIDValue);
      aDocTypeID = m_aIF.createDocumentTypeIdentifier (sDocTypeIDScheme, sDocTypeIDValue);
    }
    else
      aDocTypeID = null;

    // Assemble Process ID
    final IProcessIdentifier aProcessID;
    if (StringHelper.isNotEmpty (sProcessID))
    {
      final String sProcessIDScheme = m_aProcessIDSchemeDeterminator.apply (sProcessID);
      aProcessID = m_aIF.createProcessIdentifier (sProcessIDScheme, sProcessID);
    }
    else
      aProcessID = null;

    // Swap sender and receiver for self-billing?
    // Don't keep this action in the resulting flags
    final boolean bSwapSenderAndReceiver = aDeterminedFlags.remove ("Action-SwapSenderAndReceiver").isChanged ();

    // All elements are optional
    return DocumentDetails.builder ()
                          .syntaxID (aSyntax.getID ())
                          .senderID (bSwapSenderAndReceiver ? aReceiverID : aSenderID)
                          .receiverID (bSwapSenderAndReceiver ? aSenderID : aReceiverID)
                          .documentTypeID (aDocTypeID)
                          .customizationID (sCustomizationID)
                          .syntaxVersion (sSyntaxVersion)
                          .processID (aProcessID)
                          .businessDocumentID (sBusinessDocumentID)
                          .senderName (bSwapSenderAndReceiver ? sReceiverName : sSenderName)
                          .senderCountryCode (bSwapSenderAndReceiver ? sReceiverCountryCode : sSenderCountryCode)
                          .receiverName (bSwapSenderAndReceiver ? sSenderName : sReceiverName)
                          .receiverCountryCode (bSwapSenderAndReceiver ? sSenderCountryCode : sReceiverCountryCode)
                          .vesid (sVESID)
                          .profileName (sProfileName)
                          .flags (aDeterminedFlags.getAsSet ())
                          .wrappers (aWrappingTypes)
                          .build ();
  }
}

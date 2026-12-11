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
package com.helger.ddd.model;

import javax.xml.namespace.QName;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathExpression;
import javax.xml.xpath.XPathExpressionException;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.Immutable;
import com.helger.base.concurrent.SimpleLock;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.string.StringHelper;
import com.helger.base.tostring.ToStringGenerator;
import com.helger.diagnostics.error.SingleError;
import com.helger.diagnostics.error.list.IErrorList;
import com.helger.xml.XMLHelper;

/**
 * Specific implementation of {@link IDDDGetter} based on XPath
 *
 * @author Philip Helger
 */
@Immutable
public class DDDGetterXPath implements IDDDGetter
{
  private final String m_sXPath;
  // Status variable
  private final XPathExpression m_aXPathExpr;
  // XPathExpression is neither thread-safe nor reentrant
  private final SimpleLock m_aLock = new SimpleLock ();

  public DDDGetterXPath (@NonNull @Nonempty final String sXPath)
  {
    ValueEnforcer.notEmpty (sXPath, "XPath");
    m_sXPath = sXPath;

    // Compile once in the constructor
    try
    {
      m_aXPathExpr = XPathHelper.XPATH_FACTORY_LOCK.lockedGetThrowing (() -> XPathHelper.XPATH_FACTORY.newXPath ()
                                                                                                      .compile (sXPath));
    }
    catch (final XPathExpressionException ex)
    {
      throw new IllegalArgumentException ("The provided XPath expression '" + sXPath + "' is invalid", ex);
    }
  }

  /**
   * @return The XPath expression as a String as provided in the constructor. Neither
   *         <code>null</code> nor empty.
   * @since 0.3.1
   */
  @NonNull
  @Nonempty
  public final String getXPath ()
  {
    return m_sXPath;
  }

  @Nullable
  private Object _evaluate (@NonNull final Node aSourceNode,
                            @NonNull final QName aReturnType) throws XPathExpressionException
  {
    return m_aLock.lockedGetThrowing (() -> m_aXPathExpr.evaluate (aSourceNode, aReturnType));
  }

  @Nullable
  public String getValue (@NonNull final Node aSourceNode, @NonNull final IErrorList aErrorList)
  {
    ValueEnforcer.notNull (aSourceNode, "SourceNode");
    ValueEnforcer.notNull (aErrorList, "ErrorList");

    try
    {
      // Try evaluating result as a node set
      final NodeList aNL = (NodeList) _evaluate (aSourceNode, XPathConstants.NODESET);
      final int nSize = aNL.getLength ();
      if (nSize == 1)
      {
        final Node aNode = aNL.item (0);
        if (aNode instanceof final Element aElement && XMLHelper.hasChildElementNodes (aElement))
        {
          // Avoid concatenating the text of a structured element
          aErrorList.add (SingleError.builderError ()
                                     .errorText ("The XPath expression '" +
                                                 m_sXPath +
                                                 "' selected the element " +
                                                 XMLHelper.getQName (aElement) +
                                                 " which has child elements")
                                     .build ());
          return null;
        }
        // Works for attributes, text nodes and simple elements
        return aNode.getTextContent ();
      }

      if (nSize == 0)
      {
        // Fall back to STRING evaluation - allows literal-string XPath
        // expressions like "constant" to return a constant value
        final String sStringResult = (String) _evaluate (aSourceNode, XPathConstants.STRING);
        if (StringHelper.isNotEmpty (sStringResult))
          return sStringResult;
      }

      aErrorList.add (SingleError.builderError ()
                                 .errorText ("The XPath expression '" +
                                             m_sXPath +
                                             "' returned " +
                                             (nSize == 0 ? "an empty NodeSet"
                                                         : "a NodeSet with " + nSize + " elements"))
                                 .build ());
    }
    catch (final Exception ex)
    {
      // NODESET evaluation may throw for literal-string XPath expressions -
      // try STRING evaluation as a fallback
      try
      {
        final String sStringResult = (String) _evaluate (aSourceNode, XPathConstants.STRING);
        if (StringHelper.isNotEmpty (sStringResult))
          return sStringResult;
      }
      catch (final Exception ex2)
      {
        // Ignore and fall through to the error report
      }

      aErrorList.add (SingleError.builderError ()
                                 .errorText ("Failed to apply XPath expression '" + m_sXPath + "' on XML node")
                                 .linkedException (ex)
                                 .build ());
    }

    // Fallback for everything
    return null;
  }

  @Override
  public String toString ()
  {
    return new ToStringGenerator (null).append ("XPath", m_sXPath).getToString ();
  }
}

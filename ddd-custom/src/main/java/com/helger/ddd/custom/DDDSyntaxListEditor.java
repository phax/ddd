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

import java.time.LocalDate;
import java.util.List;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.annotation.style.ReturnsMutableObject;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.state.EChange;
import com.helger.base.state.ESuccess;
import com.helger.base.tostring.ToStringGenerator;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.ICommonsList;
import com.helger.datetime.xml.XMLOffsetDate;
import com.helger.ddd.model.EDDDSourceField;
import com.helger.ddd.model.jaxb.SyntaxListMarshaller;
import com.helger.ddd.model.jaxb.syntax1.GetType;
import com.helger.ddd.model.jaxb.syntax1.SyntaxType;
import com.helger.ddd.model.jaxb.syntax1.SyntaxesType;
import com.helger.diagnostics.error.list.ErrorList;
import com.helger.io.resource.IReadableResource;
import com.helger.io.resource.IWritableResource;

/**
 * Editor for a DDD syntax list file. It wraps the mutable generated JAXB root object, so the order
 * of the elements in the file is kept. New elements are appended at the end of their parent. Note:
 * XML comments are not retained when writing.
 *
 * @author Philip Helger
 * @since 0.9.5
 */
@NotThreadSafe
public class DDDSyntaxListEditor
{
  private final SyntaxesType m_aJaxb;

  /**
   * Constructor
   *
   * @param aJaxb
   *        The JAXB object to edit. It is used directly and not copied. May not be
   *        <code>null</code>.
   */
  public DDDSyntaxListEditor (@NonNull final SyntaxesType aJaxb)
  {
    ValueEnforcer.notNull (aJaxb, "Jaxb");
    m_aJaxb = aJaxb;
  }

  @Nullable
  private GetType _findGet (@NonNull final SyntaxType aSyntax, @NonNull final EDDDSourceField eField)
  {
    for (final GetType aGet : aSyntax.getGet ())
      if (eField.getID ().equals (aGet.getId ()))
        return aGet;
    return null;
  }

  private int _getSyntaxIndex (@Nullable final String sID)
  {
    final List <SyntaxType> aList = m_aJaxb.getSyntax ();
    for (int i = 0; i < aList.size (); ++i)
      if (aList.get (i).getId ().equals (sID))
        return i;
    return -1;
  }

  /**
   * @return The live JAXB object that is edited. Never <code>null</code>.
   */
  @NonNull
  @ReturnsMutableObject
  public SyntaxesType getJaxb ()
  {
    return m_aJaxb;
  }

  /**
   * @return The IDs of all contained syntaxes in file order. Never <code>null</code>.
   */
  @NonNull
  @ReturnsMutableCopy
  public ICommonsList <String> getAllSyntaxIDs ()
  {
    return new CommonsArrayList <> (m_aJaxb.getSyntax (), SyntaxType::getId);
  }

  /**
   * @param sID
   *        The syntax ID to search. May be <code>null</code>.
   * @return The live JAXB syntax or <code>null</code> if no such syntax is contained.
   */
  @Nullable
  @ReturnsMutableObject
  public SyntaxType getSyntax (@Nullable final String sID)
  {
    final int nIndex = _getSyntaxIndex (sID);
    return nIndex < 0 ? null : m_aJaxb.getSyntax ().get (nIndex);
  }

  /**
   * @param sID
   *        The syntax ID to check. May be <code>null</code>.
   * @return <code>true</code> if a syntax with that ID is contained.
   */
  public boolean containsSyntax (@Nullable final String sID)
  {
    return _getSyntaxIndex (sID) >= 0;
  }

  /**
   * Add a new syntax at the end.
   *
   * @param aSyntax
   *        The syntax to add. May not be <code>null</code>.
   * @throws IllegalArgumentException
   *         if a syntax with the same ID is already contained
   */
  public void addSyntax (@NonNull final SyntaxType aSyntax)
  {
    ValueEnforcer.notNull (aSyntax, "Syntax");
    if (containsSyntax (aSyntax.getId ()))
      throw new IllegalArgumentException ("A syntax with ID '" + aSyntax.getId () + "' is already contained");
    m_aJaxb.getSyntax ().add (aSyntax);
  }

  /**
   * Replace an existing syntax with the same ID, keeping its position.
   *
   * @param aSyntax
   *        The new syntax. May not be <code>null</code>.
   * @throws IllegalArgumentException
   *         if no syntax with the same ID is contained
   */
  public void replaceSyntax (@NonNull final SyntaxType aSyntax)
  {
    ValueEnforcer.notNull (aSyntax, "Syntax");
    final int nIndex = _getSyntaxIndex (aSyntax.getId ());
    if (nIndex < 0)
      throw new IllegalArgumentException ("No syntax with ID '" + aSyntax.getId () + "' is contained");
    m_aJaxb.getSyntax ().set (nIndex, aSyntax);
  }

  /**
   * Remove the syntax with the provided ID.
   *
   * @param sID
   *        The syntax ID to remove. May be <code>null</code>.
   * @return {@link EChange#CHANGED} if it was removed.
   */
  @NonNull
  public EChange removeSyntax (@Nullable final String sID)
  {
    final int nIndex = _getSyntaxIndex (sID);
    if (nIndex < 0)
      return EChange.UNCHANGED;
    m_aJaxb.getSyntax ().remove (nIndex);
    return EChange.CHANGED;
  }

  /**
   * Set the XPath expressions of a single source field of a syntax. An existing <code>get</code>
   * element is changed in place, otherwise a new one is appended.
   *
   * @param sSyntaxID
   *        The ID of the syntax to change. May not be <code>null</code>.
   * @param eField
   *        The source field. May not be <code>null</code>.
   * @param aXPaths
   *        The XPath expressions in the order to try. If empty or <code>null</code>, the
   *        <code>get</code> element is removed.
   * @return {@link EChange}
   * @throws IllegalArgumentException
   *         if no syntax with that ID is contained
   */
  @NonNull
  public EChange setXPaths (@NonNull final String sSyntaxID,
                            @NonNull final EDDDSourceField eField,
                            @Nullable final List <String> aXPaths)
  {
    ValueEnforcer.notNull (eField, "Field");
    final SyntaxType aSyntax = getSyntax (sSyntaxID);
    if (aSyntax == null)
      throw new IllegalArgumentException ("No syntax with ID '" + sSyntaxID + "' is contained");

    final GetType aGet = _findGet (aSyntax, eField);
    if (aXPaths == null || aXPaths.isEmpty ())
    {
      if (aGet == null)
        return EChange.UNCHANGED;
      aSyntax.getGet ().remove (aGet);
      return EChange.CHANGED;
    }

    if (aGet != null)
    {
      if (aGet.getXpath ().equals (aXPaths))
        return EChange.UNCHANGED;
      aGet.getXpath ().clear ();
      aGet.getXpath ().addAll (aXPaths);
    }
    else
    {
      final GetType aNewGet = new GetType ();
      aNewGet.setId (eField.getID ());
      aNewGet.getXpath ().addAll (aXPaths);
      aSyntax.getGet ().add (aNewGet);
    }
    return EChange.CHANGED;
  }

  /**
   * Copy a syntax from another editor (e.g. the built-in list) into this editor. If this editor
   * already contains a syntax with the same ID, it is replaced in place, otherwise the copy is
   * appended.
   *
   * @param aSource
   *        The source editor. May not be <code>null</code>.
   * @param sID
   *        The ID of the syntax to copy. May neither be <code>null</code> nor empty.
   * @return The live copy in this editor, to be changed further. Never <code>null</code>.
   * @throws IllegalArgumentException
   *         if the source does not contain a syntax with that ID
   */
  @NonNull
  @ReturnsMutableObject
  public SyntaxType copyFrom (@NonNull final DDDSyntaxListEditor aSource, @NonNull @Nonempty final String sID)
  {
    ValueEnforcer.notNull (aSource, "Source");
    final SyntaxType aSrcSyntax = aSource.getSyntax (sID);
    if (aSrcSyntax == null)
      throw new IllegalArgumentException ("The source contains no syntax with ID '" + sID + "'");

    final SyntaxType aCopy = aSrcSyntax.clone ();
    if (containsSyntax (sID))
      replaceSyntax (aCopy);
    else
      addSyntax (aCopy);
    return aCopy;
  }

  /**
   * Set the <code>lastmod</code> attribute.
   *
   * @param aLastMod
   *        The new last modification date. May not be <code>null</code>.
   */
  public void touch (@NonNull final LocalDate aLastMod)
  {
    ValueEnforcer.notNull (aLastMod, "LastMod");
    m_aJaxb.setLastmod (XMLOffsetDate.of (aLastMod));
  }

  /**
   * Write the edited syntax list in the standard format. The output is validated against the XML
   * Schema.
   *
   * @param aRes
   *        The resource to write to. May not be <code>null</code>.
   * @return {@link ESuccess}
   */
  @NonNull
  public ESuccess write (@NonNull final IWritableResource aRes)
  {
    ValueEnforcer.notNull (aRes, "Resource");
    return new SyntaxListMarshaller ().setFormattedOutput (true).write (m_aJaxb, aRes);
  }

  @Override
  public String toString ()
  {
    return new ToStringGenerator (null).append ("Jaxb", m_aJaxb).getToString ();
  }

  /**
   * Read a syntax list file, validating it against the XML Schema.
   *
   * @param aRes
   *        The resource to read. May not be <code>null</code>.
   * @param aErrorList
   *        The error list to be filled with the XML Schema errors. May not be <code>null</code>.
   * @return <code>null</code> if reading failed.
   */
  @Nullable
  public static DDDSyntaxListEditor read (@NonNull final IReadableResource aRes, @NonNull final ErrorList aErrorList)
  {
    ValueEnforcer.notNull (aRes, "Resource");
    ValueEnforcer.notNull (aErrorList, "ErrorList");

    final SyntaxesType aJaxb = new SyntaxListMarshaller ().setCollectErrors (aErrorList).read (aRes);
    return aJaxb == null ? null : new DDDSyntaxListEditor (aJaxb);
  }

  /**
   * Read a syntax list file, validating it against the XML Schema.
   *
   * @param aRes
   *        The resource to read. May not be <code>null</code>.
   * @return The editor and never <code>null</code>.
   * @throws IllegalArgumentException
   *         if the resource cannot be read or is invalid
   */
  @NonNull
  public static DDDSyntaxListEditor read (@NonNull final IReadableResource aRes)
  {
    final ErrorList aErrorList = new ErrorList ();
    final DDDSyntaxListEditor ret = read (aRes, aErrorList);
    if (ret == null)
      throw new IllegalArgumentException ("Failed to read DDD syntax list from '" +
                                          aRes.getPath () +
                                          "':\n" +
                                          aErrorList);
    return ret;
  }

  /**
   * Create a new editor for an empty syntax list. Note: an empty syntax list cannot be written
   * because the XML Schema requires at least one syntax.
   *
   * @param aLastMod
   *        The last modification date. May not be <code>null</code>.
   * @return The new editor and never <code>null</code>.
   */
  @NonNull
  public static DDDSyntaxListEditor createEmpty (@NonNull final LocalDate aLastMod)
  {
    ValueEnforcer.notNull (aLastMod, "LastMod");
    final SyntaxesType aJaxb = new SyntaxesType ();
    aJaxb.setLastmod (XMLOffsetDate.of (aLastMod));
    return new DDDSyntaxListEditor (aJaxb);
  }
}

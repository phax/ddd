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

import org.jspecify.annotations.NonNull;

import com.helger.annotation.concurrent.Immutable;
import com.helger.base.exception.InitializationException;
import com.helger.base.version.BuildVersionInfo;

/**
 * DDD version constants
 *
 * @author Philip Helger
 */
@Immutable
public final class DDDVersion
{
  public static final String DDD_VERSION_FILENAME = "ddd-version.properties";

  /**
   * The version number of DDD read from the internal properties file. Never <code>null</code>.
   *
   * @since 1.0.1
   */
  public static final String BUILD_VERSION;
  /**
   * The build timestamp of DDD read from the internal properties file. Never <code>null</code>.
   *
   * @since 1.0.1
   */
  public static final String BUILD_TIMESTAMP;

  static
  {
    final BuildVersionInfo aInfo = BuildVersionInfo.readFromClassPath (DDDVersion.class, DDD_VERSION_FILENAME);

    BUILD_VERSION = aInfo.getVersion ();
    if (BuildVersionInfo.UNDEFINED.equals (BUILD_VERSION))
      throw new InitializationException ("Error determining DDD version number!");

    BUILD_TIMESTAMP = aInfo.getTimestamp ();
    if (BuildVersionInfo.UNDEFINED.equals (BUILD_TIMESTAMP))
      throw new InitializationException ("Error determining DDD build timestamp!");
  }

  private DDDVersion ()
  {}

  /**
   * @return The version number of DDD read from the internal properties file. Never
   *         <code>null</code>.
   * @deprecated Use {@link #BUILD_VERSION} instead
   */
  @NonNull
  @Deprecated (forRemoval = true, since = "1.0.1")
  public static String getVersionNumber ()
  {
    return BUILD_VERSION;
  }

  /**
   * @return The build timestamp of DDD read from the internal properties file. Never
   *         <code>null</code>.
   * @deprecated Use {@link #BUILD_TIMESTAMP} instead
   */
  @NonNull
  @Deprecated (forRemoval = true, since = "1.0.1")
  public static String getBuildTimestamp ()
  {
    return BUILD_TIMESTAMP;
  }
}

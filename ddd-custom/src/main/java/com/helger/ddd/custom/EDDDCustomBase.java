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

/**
 * Defines what a customization is applied to, if no explicit base resource is provided.
 *
 * @author Philip Helger
 * @since 1.0.0
 */
public enum EDDDCustomBase
{
  /**
   * Use the built-in syntax list and value provider list of DDD as the base.
   */
  DEFAULT,
  /**
   * Start from an empty syntax list and an empty value provider list, so that only the custom
   * files are used.
   */
  NONE;
}

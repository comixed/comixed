/*
 * ComiXed - A digital comic book library management application.
 * Copyright (C) 2026, The ComiXed Project.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses>
 */

package org.comixedproject.opds.model;

import java.util.Objects;
import lombok.Getter;
import tools.jackson.dataformat.xml.annotation.JacksonXmlProperty;

public class OpenSearchQuery {
  @Getter
  @JacksonXmlProperty(localName = "role", isAttribute = true)
  private final String role;

  @Getter
  @JacksonXmlProperty(localName = "searchTerms", isAttribute = true)
  private final String searchTerms;

  public OpenSearchQuery(String role, String searchTerms) {
    this.role = Objects.requireNonNull(role);
    this.searchTerms = Objects.requireNonNull(searchTerms);
  }
}

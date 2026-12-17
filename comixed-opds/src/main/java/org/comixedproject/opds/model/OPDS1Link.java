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

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import tools.jackson.dataformat.xml.annotation.JacksonXmlProperty;

@Log4j2
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OPDS1Link(
    @NonNull @JacksonXmlProperty(localName = "rel", isAttribute = true) String relation,
    @NonNull @JacksonXmlProperty(localName = "href", isAttribute = true) String href,
    @JacksonXmlProperty(localName = "type", isAttribute = true) String mediaType,
    @JacksonXmlProperty(localName = "title", isAttribute = true) String title,
    @JacksonXmlProperty(localName = "length", isAttribute = true) Long length) {

  public OPDS1Link(String relation, String href, String mediaType, String title) {
    this(relation, href, mediaType, title, null);
  }
}

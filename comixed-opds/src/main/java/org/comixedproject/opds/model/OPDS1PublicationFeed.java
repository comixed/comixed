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
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.fasterxml.jackson.annotation.JsonRootName;
import java.util.List;
import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import tools.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import tools.jackson.dataformat.xml.annotation.JacksonXmlProperty;

@Log4j2
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonPropertyOrder({"id", "title", "updated", "author", "links", "entries"})
@JsonRootName(value = "feed", namespace = OPDS1Feed.ATOM_NAMESPACE)
public record OPDS1PublicationFeed(
    @NonNull @JacksonXmlProperty(localName = "id", namespace = OPDS1Feed.ATOM_NAMESPACE) String id,
    @NonNull @JacksonXmlProperty(localName = "title", namespace = OPDS1Feed.ATOM_NAMESPACE)
        String title,
    @NonNull @JacksonXmlProperty(localName = "updated", namespace = OPDS1Feed.ATOM_NAMESPACE)
        String updated,
    @NonNull @JacksonXmlProperty(localName = "author", namespace = OPDS1Feed.ATOM_NAMESPACE)
        OPDS1Author author,
    @NonNull
        @JacksonXmlElementWrapper(useWrapping = false)
        @JacksonXmlProperty(localName = "link", namespace = OPDS1Feed.ATOM_NAMESPACE)
        List<OPDS1Link> links,
    @NonNull
        @JacksonXmlElementWrapper(useWrapping = false)
        @JacksonXmlProperty(localName = "entry", namespace = OPDS1Feed.ATOM_NAMESPACE)
        List<OPDS1PublicationEntry> entries) {

  public static final String MEDIA_TYPE =
      "application/atom+xml;profile=opds-catalog;kind=acquisition";

  public OPDS1PublicationFeed {
    links = List.copyOf(links);
    entries = List.copyOf(entries);
  }
}

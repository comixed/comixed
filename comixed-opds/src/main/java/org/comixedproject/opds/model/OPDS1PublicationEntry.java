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
@JsonRootName(value = "entry", namespace = OPDS1Feed.ATOM_NAMESPACE)
@JsonPropertyOrder({
  "id",
  "title",
  "updated",
  "summary",
  "publisher",
  "series",
  "identifier",
  "links"
})
public record OPDS1PublicationEntry(
    @NonNull @JacksonXmlProperty(localName = "id", namespace = OPDS1Feed.ATOM_NAMESPACE) String id,
    @NonNull @JacksonXmlProperty(localName = "title", namespace = OPDS1Feed.ATOM_NAMESPACE)
        String title,
    @NonNull @JacksonXmlProperty(localName = "updated", namespace = OPDS1Feed.ATOM_NAMESPACE)
        String updated,
    @JacksonXmlProperty(localName = "summary", namespace = OPDS1Feed.ATOM_NAMESPACE)
        OPDS1Summary summary,
    @JacksonXmlProperty(localName = "publisher", namespace = DC_NAMESPACE) String publisher,
    @JacksonXmlProperty(localName = "isPartOf", namespace = DC_NAMESPACE) String series,
    @JacksonXmlProperty(localName = "identifier", namespace = DC_NAMESPACE) String identifier,
    @NonNull
        @JacksonXmlElementWrapper(useWrapping = false)
        @JacksonXmlProperty(localName = "link", namespace = OPDS1Feed.ATOM_NAMESPACE)
        List<OPDS1Link> links) {

  public static final String DC_NAMESPACE = "http://purl.org/dc/terms/";
  public static final String MEDIA_TYPE = "application/atom+xml;type=entry;profile=opds-catalog";

  public OPDS1PublicationEntry {
    links = List.copyOf(links);
  }
}

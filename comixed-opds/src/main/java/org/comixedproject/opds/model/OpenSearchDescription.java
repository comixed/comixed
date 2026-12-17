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

import java.util.List;
import java.util.Objects;
import lombok.Getter;
import tools.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import tools.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import tools.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

/**
 * <code>OpenSearchDescription</code>
 *
 * @author Darryl L. Pierce
 */
@JacksonXmlRootElement(
    localName = "OpenSearchDescription",
    namespace = OpenSearchDescription.NAMESPACE)
public class OpenSearchDescription {
  public static final String NAMESPACE = "http://a9.com/-/spec/opensearch/1.1/";
  public static final String MEDIA_TYPE = "application/opensearchdescription+xml";

  @Getter
  @JacksonXmlProperty(localName = "ShortName", namespace = NAMESPACE)
  private final String shortName;

  @Getter
  @JacksonXmlProperty(localName = "Description", namespace = NAMESPACE)
  private final String description;

  @Getter
  @JacksonXmlElementWrapper(useWrapping = false)
  @JacksonXmlProperty(localName = "Url", namespace = NAMESPACE)
  private final List<OpenSearchUrl> urls;

  @Getter
  @JacksonXmlElementWrapper(useWrapping = false)
  @JacksonXmlProperty(localName = "Query", namespace = NAMESPACE)
  private final List<OpenSearchQuery> queries;

  public OpenSearchDescription(
      String shortName,
      String description,
      List<OpenSearchUrl> urls,
      List<OpenSearchQuery> queries) {
    this.shortName = Objects.requireNonNull(shortName);
    this.description = Objects.requireNonNull(description);
    this.urls = List.copyOf(urls);
    this.queries = List.copyOf(queries);
  }
}

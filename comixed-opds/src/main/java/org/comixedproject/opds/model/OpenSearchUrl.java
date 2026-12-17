/*
 * ComiXed - A digital comic book library management application.
 * Copyright (C) 2022, The ComiXed Project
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

/**
 * <code>OpenSearchUrl</code> represents a URL template in an OpenSearch description.
 *
 * @author Darryl L. Pierce
 */
public class OpenSearchUrl {
  public static final String COMIXED_NAMESPACE = "https://comixedproject.org/ns/opensearch/1.0/";

  @Getter
  @JacksonXmlProperty(localName = "type", isAttribute = true)
  private final String type;

  @Getter
  @JacksonXmlProperty(localName = "template", isAttribute = true)
  private final String template;

  @Getter
  @JacksonXmlProperty(localName = "pageOffset", isAttribute = true)
  private final String pageOffset = "0";

  @Getter
  @JacksonXmlProperty(
      localName = "comixed",
      namespace = "http://www.w3.org/2000/xmlns/",
      isAttribute = true)
  private final String comixedNamespace = COMIXED_NAMESPACE;

  public OpenSearchUrl(String type, String template) {
    this.type = Objects.requireNonNull(type);
    this.template = Objects.requireNonNull(template);
  }
}

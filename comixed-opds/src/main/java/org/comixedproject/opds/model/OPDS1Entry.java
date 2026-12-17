/*
 * Copyright (C) 2026 Darryl L. Pierce
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package org.comixedproject.opds.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.util.List;
import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import tools.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import tools.jackson.dataformat.xml.annotation.JacksonXmlProperty;

@Log4j2
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonPropertyOrder({"id", "title", "updated", "content", "links"})
public record OPDS1Entry(
    @NonNull @JacksonXmlProperty(localName = "id", namespace = OPDS1Feed.ATOM_NAMESPACE) String id,
    @NonNull @JacksonXmlProperty(localName = "title", namespace = OPDS1Feed.ATOM_NAMESPACE)
        String title,
    @NonNull @JacksonXmlProperty(localName = "updated", namespace = OPDS1Feed.ATOM_NAMESPACE)
        String updated,
    @JacksonXmlProperty(localName = "content", namespace = OPDS1Feed.ATOM_NAMESPACE)
        OPDS1Content content,
    @NonNull
        @JacksonXmlElementWrapper(useWrapping = false)
        @JacksonXmlProperty(localName = "link", namespace = OPDS1Feed.ATOM_NAMESPACE)
        List<OPDS1Link> links) {

  public OPDS1Entry {
    links = List.copyOf(links);
  }
}

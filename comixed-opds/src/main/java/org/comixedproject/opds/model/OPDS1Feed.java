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
import com.fasterxml.jackson.annotation.JsonRootName;
import java.util.List;
import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import tools.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import tools.jackson.dataformat.xml.annotation.JacksonXmlProperty;

@Log4j2
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonRootName(value = "feed", namespace = OPDS1Feed.ATOM_NAMESPACE)
@JsonPropertyOrder({"id", "title", "updated", "author", "links", "entries"})
public record OPDS1Feed(
    @NonNull @JacksonXmlProperty(localName = "id", namespace = ATOM_NAMESPACE) String id,
    @NonNull @JacksonXmlProperty(localName = "title", namespace = ATOM_NAMESPACE) String title,
    @NonNull @JacksonXmlProperty(localName = "updated", namespace = ATOM_NAMESPACE) String updated,
    @NonNull @JacksonXmlProperty(localName = "author", namespace = ATOM_NAMESPACE)
        OPDS1Author author,
    @NonNull
        @JacksonXmlElementWrapper(useWrapping = false)
        @JacksonXmlProperty(localName = "link", namespace = ATOM_NAMESPACE)
        List<OPDS1Link> links,
    @NonNull
        @JacksonXmlElementWrapper(useWrapping = false)
        @JacksonXmlProperty(localName = "entry", namespace = ATOM_NAMESPACE)
        List<OPDS1Entry> entries) {

  public static final String ATOM_NAMESPACE = "http://www.w3.org/2005/Atom";
  public static final String MEDIA_TYPE =
      "application/atom+xml;profile=opds-catalog;kind=navigation";

  public OPDS1Feed {
    links = List.copyOf(links);
    entries = List.copyOf(entries);
  }
}

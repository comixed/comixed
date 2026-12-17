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

package org.comixedproject.opds.service;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.comixedproject.opds.model.*;
import org.springframework.stereotype.Component;

/**
 * <code>OPDS1NavigationFeedMapper</code>
 *
 * @author Darryl L. Pierce
 */
@Component
@Log4j2
public class OPDS1NavigationFeedMapper {
  private static final String AUTHOR_NAME = "ComiXed";
  private static final String SELF_RELATION = "self";
  private static final String START_RELATION = "start";
  private static final String SEARCH_RELATION = "search";
  private static final String SEARCH_HREF = "/opds/catalog/search.xml";
  private static final String SEARCH_MEDIA_TYPE = "application/opensearchdescription+xml";
  private static final String SUBSECTION_RELATION = "subsection";
  private static final String TEXT_CONTENT_TYPE = "text";

  public OPDS1Feed map(
      @NonNull final CatalogNavigation navigation,
      @NonNull final String selfHref,
      @NonNull final String rootHref,
      @NonNull final Instant updated) {
    log.debug("Mapping catalog navigation to an OPDS 1.2 feed: {}", navigation.title());

    final String updatedValue = DateTimeFormatter.ISO_INSTANT.format(updated);

    final List<OPDS1Entry> entries =
        navigation.entries().stream()
            .map(entry -> mapEntry(navigation, entry, updatedValue))
            .toList();

    final List<OPDS1Link> links = new ArrayList<>();
    links.add(new OPDS1Link(SELF_RELATION, selfHref, OPDS1Feed.MEDIA_TYPE, null));
    links.add(new OPDS1Link(START_RELATION, rootHref, OPDS1Feed.MEDIA_TYPE, null));

    if ("root".equals(navigation.id())) {
      links.add(new OPDS1Link(SEARCH_RELATION, SEARCH_HREF, SEARCH_MEDIA_TYPE, null));
    }

    return new OPDS1Feed(
        createId("feed:" + navigation.id()),
        navigation.title(),
        updatedValue,
        new OPDS1Author(AUTHOR_NAME),
        links,
        entries);
  }

  private OPDS1Entry mapEntry(
      CatalogNavigation navigation, CatalogNavigationEntry entry, String updated) {
    final List<OPDS1Link> links = entry.links().stream().map(this::mapLink).toList();

    final OPDS1Content content =
        entry.summary() == null ? null : new OPDS1Content(TEXT_CONTENT_TYPE, entry.summary());

    return new OPDS1Entry(
        createId("entry:" + navigation.id() + ":" + entry.id()),
        entry.title(),
        updated,
        content,
        links);
  }

  private OPDS1Link mapLink(CatalogNavigationLink link) {
    final String relation =
        "children".equals(link.relation()) ? SUBSECTION_RELATION : link.relation();

    final String mediaType = getMediaType(link);

    return new OPDS1Link(relation, link.href(), mediaType, link.title());
  }

  private String getMediaType(CatalogNavigationLink link) {
    if (!OPDS2NavigationFeed.MEDIA_TYPE.equals(link.mediaType())) {
      return link.mediaType();
    }

    return switch (link.targetType()) {
      case NAVIGATION -> OPDS1Feed.MEDIA_TYPE;
      case PUBLICATIONS -> OPDS1PublicationFeed.MEDIA_TYPE;
    };
  }

  private String createId(String value) {
    return "urn:uuid:" + UUID.nameUUIDFromBytes(value.getBytes(StandardCharsets.UTF_8));
  }
}

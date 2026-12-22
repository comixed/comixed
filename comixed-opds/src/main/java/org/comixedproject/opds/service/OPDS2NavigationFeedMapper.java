/*
 * ComiXed - A digital comic book library management application.
 * Copyright (C) 2026, The ComiXed Project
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

import java.util.ArrayList;
import java.util.List;
import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.comixedproject.opds.model.CatalogNavigation;
import org.comixedproject.opds.model.OPDS2FeedMetadata;
import org.comixedproject.opds.model.OPDS2Link;
import org.comixedproject.opds.model.OPDS2NavigationFeed;
import org.springframework.stereotype.Component;

/**
 * <code>OPDS2NavigationFeedMapper</code>
 *
 * @author Darryl L. Pierce
 */
@Component
@Log4j2
public class OPDS2NavigationFeedMapper {
  private static final String SELF_RELATION = "self";
  private static final String SEARCH_RELATION = "search";
  private static final String SEARCH_TEMPLATE = "/opds/catalog/search{?query}";

  public OPDS2NavigationFeed map(
      @NonNull final CatalogNavigation navigation, @NonNull final String selfHref) {
    log.debug("Mapping catalog navigation to an OPDS 2.0 navigation feed: {}", navigation.title());

    final List<OPDS2Link> navigationLinks =
        navigation.entries().stream()
            .flatMap(
                entry ->
                    entry.links().stream()
                        .map(
                            link ->
                                new OPDS2Link(
                                    link.href(), link.relation(), link.mediaType(), entry.title())))
            .toList();

    final List<OPDS2Link> links = new ArrayList<>();
    links.add(new OPDS2Link(selfHref, SELF_RELATION, OPDS2NavigationFeed.MEDIA_TYPE, null));

    if ("root".equals(navigation.id())) {
      links.add(
          new OPDS2Link(
              SEARCH_TEMPLATE, SEARCH_RELATION, OPDS2NavigationFeed.MEDIA_TYPE, null, true));
    }

    return new OPDS2NavigationFeed(
        new OPDS2FeedMetadata(navigation.title()), links, navigationLinks);
  }
}

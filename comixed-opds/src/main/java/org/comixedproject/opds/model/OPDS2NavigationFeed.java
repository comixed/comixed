/*
 * ComiXed - A digital comic book library management application.
 * Copyright (C) 2026, The ComiXed Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License, either version 3
 * of the License, or (at your option) any later version.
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
import lombok.NonNull;
import lombok.extern.log4j.Log4j2;

@Log4j2
public record OPDS2NavigationFeed(
    @NonNull OPDS2FeedMetadata metadata,
    @NonNull List<OPDS2Link> links,
    @NonNull List<OPDS2Link> navigation) {

  public static final String MEDIA_TYPE = "application/opds+json";

  public OPDS2NavigationFeed {
    links = List.copyOf(links);
    navigation = List.copyOf(navigation);
  }
}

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
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.comixedproject.opds.model.*;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * <code>OPDS1PublicationFeedMapper</code>
 *
 * @author Darryl L. Pierce
 */
@Component
@Log4j2
public class OPDS1PublicationFeedMapper {
  private static final String AUTHOR_NAME = "ComiXed";

  private static final String SELF_RELATION = "self";
  private static final String START_RELATION = "start";
  private static final String FIRST_RELATION = "first";
  private static final String LAST_RELATION = "last";
  private static final String PREVIOUS_RELATION = "previous";
  private static final String NEXT_RELATION = "next";

  private static final String ACQUISITION_RELATION = "http://opds-spec.org/acquisition";
  private static final String IMAGE_RELATION = "http://opds-spec.org/image";
  private static final String TEXT_CONTENT_TYPE = "text";

  private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ISO_INSTANT;

  private static final String SEARCH_RELATION = "search";
  private static final String SEARCH_DESCRIPTION_HREF = "/opds/catalog/search.xml";
  private static final String SEARCH_DESCRIPTION_MEDIA_TYPE =
      "application/opensearchdescription+xml";

  public OPDS1PublicationFeed map(
      @NonNull final Page<Publication> page,
      @NonNull final String title,
      @NonNull final String selfHref,
      @NonNull final String startHref,
      @NonNull final Instant updated,
      @NonNull final Map<UUID, PublicationAcquisition> acquisitions) {
    log.debug("Mapping publications to an OPDS 1.2 publication feed: {}", title);

    final String updatedValue = DATE_TIME_FORMATTER.format(updated);
    final int pageNumber = page.getNumber();
    final int pageSize = page.getSize();
    final int totalPages = page.getTotalPages();

    final List<OPDS1Link> feedLinks =
        createFeedLinks(selfHref, startHref, pageNumber, pageSize, totalPages);

    final List<OPDS1PublicationEntry> entries =
        page.getContent().stream()
            .map(publication ->
                mapEntry(publication, requireAcquisition(publication, acquisitions), updatedValue))
            .toList();

    return new OPDS1PublicationFeed(
        createId("feed:" + selfHref),
        title,
        updatedValue,
        new OPDS1Author(AUTHOR_NAME),
        feedLinks,
        entries);
  }

  public OPDS1PublicationEntry map(
      @NonNull final Publication publication,
      @NonNull final Instant updated,
      @NonNull final PublicationAcquisition acquisition) {
    log.debug("Mapping publication to an OPDS 1.2 publication entry: {}", publication.id());

    return mapEntry(publication, acquisition, DATE_TIME_FORMATTER.format(updated));
  }

  private PublicationAcquisition requireAcquisition(
      Publication publication, Map<UUID, PublicationAcquisition> acquisitions) {
    return Objects.requireNonNull(
        acquisitions.get(publication.id()),
        () -> "Missing acquisition for publication: " + publication.id());
  }

  private List<OPDS1Link> createFeedLinks(
      String selfHref, String startHref, int pageNumber, int pageSize, int totalPages) {
    final List<OPDS1Link> links = new ArrayList<>();

    links.add(
        new OPDS1Link(
            SELF_RELATION,
            pageHref(selfHref, pageNumber, pageSize),
            OPDS1PublicationFeed.MEDIA_TYPE,
            null));

    links.add(new OPDS1Link(START_RELATION, startHref, OPDS1Feed.MEDIA_TYPE, null));
    links.add(
        new OPDS1Link(
            SEARCH_RELATION, SEARCH_DESCRIPTION_HREF, SEARCH_DESCRIPTION_MEDIA_TYPE, null));

    if (totalPages > 0) {
      links.add(
          new OPDS1Link(
              FIRST_RELATION,
              pageHref(selfHref, 0, pageSize),
              OPDS1PublicationFeed.MEDIA_TYPE,
              null));

      links.add(
          new OPDS1Link(
              LAST_RELATION,
              pageHref(selfHref, totalPages - 1, pageSize),
              OPDS1PublicationFeed.MEDIA_TYPE,
              null));

      if (pageNumber > 0) {
        links.add(
            new OPDS1Link(
                PREVIOUS_RELATION,
                pageHref(selfHref, pageNumber - 1, pageSize),
                OPDS1PublicationFeed.MEDIA_TYPE,
                null));
      }

      if (pageNumber + 1 < totalPages) {
        links.add(
            new OPDS1Link(
                NEXT_RELATION,
                pageHref(selfHref, pageNumber + 1, pageSize),
                OPDS1PublicationFeed.MEDIA_TYPE,
                null));
      }
    }

    return links;
  }

  private String pageHref(String baseHref, int pageNumber, int pageSize) {
    return UriComponentsBuilder.fromUriString(baseHref)
        .replaceQueryParam("page", pageNumber)
        .replaceQueryParam("size", pageSize)
        .build()
        .toUriString();
  }

  private OPDS1PublicationEntry mapEntry(
      Publication publication, PublicationAcquisition acquisition, String feedUpdated) {
    final String updated =
        publication.lastModifiedDate() == null
            ? feedUpdated
            : DATE_TIME_FORMATTER.format(publication.lastModifiedDate().toInstant());

    final OPDS1Summary summary =
        publication.description() == null
            ? null
            : new OPDS1Summary(TEXT_CONTENT_TYPE, publication.description());

    final List<OPDS1Link> links = new ArrayList<>();
    links.add(createCoverLink(publication.id()));
    links.add(createAcquisitionLink(acquisition));

    return new OPDS1PublicationEntry(
        createId("publication:" + publication.id()),
        publication.title(),
        updated,
        summary,
        publication.publisher(),
        publication.series() == null ? null : effectiveSeriesName(publication),
        publication.id().toString(),
        links);
  }

  private String effectiveSeriesName(Publication publication) {
    if (publication.volume() == null || publication.volume().isBlank()) {
      return publication.series();
    }

    return publication.series() + " V" + publication.volume().trim();
  }

  private OPDS1Link createCoverLink(UUID publicationId) {
    return new OPDS1Link(
        IMAGE_RELATION, "/opds/publications/" + publicationId + "/cover", null, null);
  }

  private OPDS1Link createAcquisitionLink(PublicationAcquisition acquisition) {
    return new OPDS1Link(
        ACQUISITION_RELATION,
        "/opds/publications/" + acquisition.publicationId() + "/file",
        acquisition.mediaType(),
        acquisition.filename(),
        acquisition.contentLength());
  }

  private String createId(String value) {
    return "urn:uuid:" + UUID.nameUUIDFromBytes(value.getBytes(StandardCharsets.UTF_8));
  }
}

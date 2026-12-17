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

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;
import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.comixedproject.opds.model.*;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * <code>OPDS2PublicationFeedMapper</code>
 *
 * @author Darryl L. Pierce
 */
@Component
@Log4j2
public class OPDS2PublicationFeedMapper {
  private static final String SELF_RELATION = "self";
  private static final String START_RELATION = "start";
  private static final String FIRST_RELATION = "first";
  private static final String LAST_RELATION = "last";
  private static final String PREVIOUS_RELATION = "previous";
  private static final String NEXT_RELATION = "next";

  private static final String ACQUISITION_RELATION = "http://opds-spec.org/acquisition";
  private static final String IMAGE_RELATION = "http://opds-spec.org/image";

  private static final DateTimeFormatter DATE_TIME_FORMATTER =
      DateTimeFormatter.ISO_INSTANT.withZone(ZoneOffset.UTC);

  public OPDS2PublicationFeed map(
      @NonNull final Page<Publication> page,
      @NonNull final String title,
      @NonNull final String selfHref,
      @NonNull final String startHref,
      @NonNull final Map<UUID, PublicationAcquisition> acquisitions) {
    log.debug("Mapping publications to an OPDS 2.0 publication feed: {}", title);

    final int pageNumber = page.getNumber();
    final int pageSize = page.getSize();
    final int totalPages = page.getTotalPages();

    final List<OPDS2Link> feedLinks =
        createFeedLinks(selfHref, startHref, pageNumber, pageSize, totalPages);

    final List<OPDS2Publication> publications =
        page.getContent().stream()
            .map(publication ->
                map(
                    publication,
                    Objects.requireNonNull(
                        acquisitions.get(publication.id()),
                        "An acquisition is required for OPDS 2 publication " + publication.id())))
            .toList();

    return new OPDS2PublicationFeed(
        new OPDS2PublicationFeedMetadata(title, page.getTotalElements(), pageSize, pageNumber + 1),
        feedLinks,
        publications);
  }

  public OPDS2Publication map(
      @NonNull final Publication publication, @NonNull final PublicationAcquisition acquisition) {
    log.debug("Mapping publication to an OPDS 2.0 publication: {}", publication.id());

    final OPDS2PublicationMetadata metadata =
        new OPDS2PublicationMetadata(
            publication.title(),
            publication.id().toString(),
            publication.description(),
            publication.publisher() == null ? null : new OPDS2Contributor(publication.publisher()),
            publication.series() == null ? null : new OPDS2Series(effectiveSeriesName(publication)),
            publication.issueNumber(),
            publication.lastModifiedDate() == null
                ? null
                : DATE_TIME_FORMATTER.format(publication.lastModifiedDate().toInstant()));

    final List<OPDS2PublicationLink> links = new ArrayList<>();

    links.add(
        new OPDS2PublicationLink(
            "/opds/catalog/publications/" + publication.id(),
            SELF_RELATION,
            OPDS2Publication.MEDIA_TYPE,
            null,
            null));

    links.add(
        new OPDS2PublicationLink(
            "/opds/publications/" + publication.id() + "/cover",
            IMAGE_RELATION,
            "image/*",
            null,
            null));

    links.add(createAcquisitionLink(acquisition));

    return new OPDS2Publication(metadata, links);
  }

  private List<OPDS2Link> createFeedLinks(
      String selfHref, String startHref, int pageNumber, int pageSize, int totalPages) {
    final List<OPDS2Link> links = new ArrayList<>();

    links.add(
        new OPDS2Link(
            pageHref(selfHref, pageNumber, pageSize),
            SELF_RELATION,
            OPDS2PublicationFeed.MEDIA_TYPE,
            null));

    links.add(new OPDS2Link(startHref, START_RELATION, OPDS2NavigationFeed.MEDIA_TYPE, null));

    if (totalPages > 0) {
      links.add(
          new OPDS2Link(
              pageHref(selfHref, 0, pageSize),
              FIRST_RELATION,
              OPDS2PublicationFeed.MEDIA_TYPE,
              null));

      links.add(
          new OPDS2Link(
              pageHref(selfHref, totalPages - 1, pageSize),
              LAST_RELATION,
              OPDS2PublicationFeed.MEDIA_TYPE,
              null));

      if (pageNumber > 0) {
        links.add(
            new OPDS2Link(
                pageHref(selfHref, pageNumber - 1, pageSize),
                PREVIOUS_RELATION,
                OPDS2PublicationFeed.MEDIA_TYPE,
                null));
      }

      if (pageNumber + 1 < totalPages) {
        links.add(
            new OPDS2Link(
                pageHref(selfHref, pageNumber + 1, pageSize),
                NEXT_RELATION,
                OPDS2PublicationFeed.MEDIA_TYPE,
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

  private String effectiveSeriesName(Publication publication) {
    final String series = publication.series();
    final String volume = publication.volume();

    if (volume == null || volume.isBlank()) {
      return series;
    }

    return series + " V" + volume;
  }

  private OPDS2PublicationLink createAcquisitionLink(PublicationAcquisition acquisition) {
    return new OPDS2PublicationLink(
        "/opds/publications/" + acquisition.publicationId() + "/file",
        ACQUISITION_RELATION,
        acquisition.mediaType(),
        acquisition.filename(),
        acquisition.contentLength());
  }
}

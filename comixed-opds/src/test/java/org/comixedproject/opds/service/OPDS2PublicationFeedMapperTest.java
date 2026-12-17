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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.comixedproject.model.archives.ArchiveType;
import org.comixedproject.opds.model.OPDS2Publication;
import org.comixedproject.opds.model.OPDS2PublicationFeed;
import org.comixedproject.opds.model.OPDS2PublicationLink;
import org.comixedproject.opds.model.OPDS2PublicationMetadata;
import org.comixedproject.opds.model.Publication;
import org.comixedproject.opds.model.PublicationAcquisition;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

class OPDS2PublicationFeedMapperTest {
  private static final String SELF_RELATION = "self";
  private static final String START_RELATION = "start";
  private static final String FIRST_RELATION = "first";
  private static final String LAST_RELATION = "last";
  private static final String PREVIOUS_RELATION = "previous";
  private static final String NEXT_RELATION = "next";
  private static final String ACQUISITION_RELATION = "http://opds-spec.org/acquisition";
  private static final String IMAGE_RELATION = "http://opds-spec.org/image";

  private static final String PUBLICATION_HREF_PREFIX = "/opds/catalog/publications/";
  private static final String ACQUISITION_HREF_PREFIX = "/opds/publications/";
  private static final String COVER_HREF_PREFIX = "/opds/publications/";

  private static final Instant UPDATED = Instant.parse("2026-12-18T12:00:00Z");

  private final OPDS2PublicationFeedMapper mapper = new OPDS2PublicationFeedMapper();

  @Test
  void mapPublicationPage() {
    Publication publication = createPublication();
    UUID publicationId = publication.id();

    Page<Publication> page = new PageImpl<>(List.of(publication), PageRequest.of(0, 20), 1);

    PublicationAcquisition acquisition =
        new PublicationAcquisition(
            publicationId,
            new File("farkle-001.cbz"),
            "farkle-001.cbz",
            "application/vnd.comicbook+zip",
            123456L);

    OPDS2PublicationFeed feed =
        mapper.map(
            page,
            "Farkle",
            "/opds/catalog/publishers/Marvel/series/Farkle",
            "/opds/catalog",
            Map.of(publicationId, acquisition));

    assertEquals("Farkle", feed.metadata().title());
    assertEquals(1, feed.metadata().numberOfItems());
    assertEquals(20, feed.metadata().itemsPerPage());
    assertEquals(1, feed.metadata().currentPage());

    assertEquals(1, feed.publications().size());

    OPDS2Publication mappedPublication = feed.publications().getFirst();
    OPDS2PublicationMetadata metadata = mappedPublication.metadata();

    assertEquals("Farkle #1", metadata.title());
    assertEquals(publicationId.toString(), metadata.identifier());
    assertEquals("The first issue of Farkle.", metadata.description());
    assertEquals("Marvel", metadata.publisher().name());
    assertEquals("Farkle V2026", metadata.series().name());
    assertEquals("1", metadata.issueNumber());
    assertEquals("2026-12-17T12:30:00Z", metadata.modified());

    assertEquals(3, mappedPublication.links().size());

    OPDS2PublicationLink selfLink = mappedPublication.links().getFirst();

    assertEquals(PUBLICATION_HREF_PREFIX + publicationId, selfLink.href());
    assertEquals(SELF_RELATION, selfLink.rel());
    assertEquals(OPDS2Publication.MEDIA_TYPE, selfLink.type());
    assertEquals(null, selfLink.size());

    OPDS2PublicationLink coverLink = mappedPublication.links().get(1);

    assertEquals(COVER_HREF_PREFIX + publicationId + "/cover", coverLink.href());
    assertEquals(IMAGE_RELATION, coverLink.rel());
    assertEquals("image/*", coverLink.type());
    assertEquals(null, coverLink.size());

    OPDS2PublicationLink acquisitionLink = mappedPublication.links().get(2);

    assertEquals(ACQUISITION_HREF_PREFIX + publicationId + "/file", acquisitionLink.href());
    assertEquals(ACQUISITION_RELATION, acquisitionLink.rel());
    assertEquals("application/vnd.comicbook+zip", acquisitionLink.type());
    assertEquals("farkle-001.cbz", acquisitionLink.title());
    assertEquals(123456L, acquisitionLink.size());

    assertTrue(hasPublicationLink(mappedPublication.links(), IMAGE_RELATION));
  }

  @Test
  void mapPaginationLinksForMiddlePage() {
    Publication first = createPublication();
    Publication second = createPublication();

    Page<Publication> page = new PageImpl<>(List.of(first, second), PageRequest.of(1, 2), 5);

    OPDS2PublicationFeed feed =
        mapper.map(
            page,
            "Farkle",
            "/opds/catalog/publishers/Marvel/series/Farkle",
            "/opds/catalog",
            createAcquisitions(first, second));

    assertEquals(5, feed.metadata().numberOfItems());
    assertEquals(2, feed.metadata().itemsPerPage());
    assertEquals(2, feed.metadata().currentPage());

    assertEquals(6, feed.links().size());

    assertEquals(SELF_RELATION, feed.links().get(0).rel());
    assertEquals(START_RELATION, feed.links().get(1).rel());
    assertEquals(FIRST_RELATION, feed.links().get(2).rel());
    assertEquals(LAST_RELATION, feed.links().get(3).rel());
    assertEquals(PREVIOUS_RELATION, feed.links().get(4).rel());
  }

  @Test
  void mapPaginationLinksForFirstPage() {
    Publication first = createPublication();
    Publication second = createPublication();

    Page<Publication> page = new PageImpl<>(List.of(first, second), PageRequest.of(0, 2), 5);

    OPDS2PublicationFeed feed =
        mapper.map(
            page,
            "Farkle",
            "/opds/catalog/publishers/Marvel/series/Farkle",
            "/opds/catalog",
            createAcquisitions(first, second));

    assertEquals(5, feed.links().size());
    assertEquals(SELF_RELATION, feed.links().get(0).rel());
    assertEquals(START_RELATION, feed.links().get(1).rel());
    assertEquals(FIRST_RELATION, feed.links().get(2).rel());
    assertEquals(LAST_RELATION, feed.links().get(3).rel());
    assertEquals(NEXT_RELATION, feed.links().get(4).rel());
  }

  @Test
  void mapPaginationLinksForLastPage() {
    Publication first = createPublication();

    Page<Publication> page = new PageImpl<>(List.of(first), PageRequest.of(2, 2), 5);

    OPDS2PublicationFeed feed =
        mapper.map(
            page,
            "Farkle",
            "/opds/catalog/publishers/Marvel/series/Farkle",
            "/opds/catalog",
            createAcquisitions(first));

    assertEquals(5, feed.links().size());
    assertEquals(SELF_RELATION, feed.links().get(0).rel());
    assertEquals(START_RELATION, feed.links().get(1).rel());
    assertEquals(FIRST_RELATION, feed.links().get(2).rel());
    assertEquals(LAST_RELATION, feed.links().get(3).rel());
  }

  @Test
  void mapEmptyPage() {
    Page<Publication> page = new PageImpl<>(List.of(), PageRequest.of(0, 20), 0);

    OPDS2PublicationFeed feed =
        mapper.map(
            page,
            "Farkle",
            "/opds/catalog/publishers/Marvel/series/Farkle",
            "/opds/catalog",
            Map.of());

    assertEquals(0, feed.metadata().numberOfItems());
    assertEquals(20, feed.metadata().itemsPerPage());
    assertEquals(1, feed.metadata().currentPage());
    assertTrue(feed.publications().isEmpty());

    assertEquals(2, feed.links().size());
    assertEquals(SELF_RELATION, feed.links().get(0).rel());
    assertEquals(START_RELATION, feed.links().get(1).rel());
  }

  @Test
  void mapPublicationWithoutAcquisition() {
    Publication first = createPublication();
    Publication missing = createPublication();

    Page<Publication> page = new PageImpl<>(List.of(first, missing), PageRequest.of(0, 20), 2);

    Map<UUID, PublicationAcquisition> acquisitions = Map.of(first.id(), createAcquisition(first));

    NullPointerException exception =
        assertThrows(
            NullPointerException.class,
            () ->
                mapper.map(
                    page,
                    "Farkle",
                    "/opds/catalog/publishers/Marvel/series/Farkle",
                    "/opds/catalog",
                    acquisitions));

    assertTrue(exception.getMessage().contains(missing.id().toString()));
  }

  @Test
  void mapPublicationWithoutVolume() {
    Publication publication =
        new Publication(
            UUID.randomUUID(),
            "Farkle #1",
            "The first issue of Farkle.",
            "Marvel",
            null,
            "Farkle",
            null,
            "1",
            null,
            null,
            null,
            null,
            Date.from(UPDATED),
            null,
            null,
            Map.of());

    PublicationAcquisition acquisition = createAcquisition(publication);

    OPDS2Publication mapped = mapper.map(publication, acquisition);

    assertEquals("Farkle", mapped.metadata().series().name());
  }

  @Test
  void mapPublicationWithoutSeries() {
    Publication publication =
        new Publication(
            UUID.randomUUID(),
            "Farkle #1",
            "The first issue of Farkle.",
            "Marvel",
            null,
            null,
            null,
            "1",
            null,
            null,
            null,
            null,
            Date.from(UPDATED),
            null,
            null,
            Map.of());

    PublicationAcquisition acquisition = createAcquisition(publication);

    OPDS2Publication mapped = mapper.map(publication, acquisition);

    assertEquals(null, mapped.metadata().series());
  }

  @Test
  void mapPublicationWithoutModificationDate() {
    Publication publication =
        new Publication(
            UUID.randomUUID(),
            "Farkle #1",
            "The first issue of Farkle.",
            "Marvel",
            null,
            "Farkle",
            "2026",
            "1",
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            Map.of());

    PublicationAcquisition acquisition = createAcquisition(publication);

    OPDS2Publication mapped = mapper.map(publication, acquisition);

    assertEquals(null, mapped.metadata().modified());
  }

  @Test
  void mapSinglePublicationWithAcquisition() {
    Publication publication = createPublication();
    PublicationAcquisition acquisition = createAcquisition(publication);

    OPDS2Publication mapped = mapper.map(publication, acquisition);

    assertEquals(3, mapped.links().size());

    OPDS2PublicationLink coverLink =
        mapped.links().stream()
            .filter(link -> IMAGE_RELATION.equals(link.rel()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("Missing cover link"));

    assertEquals(COVER_HREF_PREFIX + publication.id() + "/cover", coverLink.href());
    assertEquals("image/*", coverLink.type());

    OPDS2PublicationLink acquisitionLink =
        mapped.links().stream()
            .filter(link -> ACQUISITION_RELATION.equals(link.rel()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("Missing acquisition link"));

    assertEquals(ACQUISITION_HREF_PREFIX + publication.id() + "/file", acquisitionLink.href());
    assertEquals(ACQUISITION_RELATION, acquisitionLink.rel());
    assertEquals("application/vnd.comicbook+zip", acquisitionLink.type());
    assertEquals("farkle-001.cbz", acquisitionLink.title());
    assertEquals(123456L, acquisitionLink.size());
  }

  private PublicationAcquisition createAcquisition(Publication publication) {
    return new PublicationAcquisition(
        publication.id(),
        new File("farkle-001.cbz"),
        "farkle-001.cbz",
        "application/vnd.comicbook+zip",
        123456L);
  }

  private Map<UUID, PublicationAcquisition> createAcquisitions(Publication... publications) {
    return java.util.Arrays.stream(publications)
        .collect(java.util.stream.Collectors.toMap(Publication::id, this::createAcquisition));
  }

  private boolean hasPublicationLink(List<OPDS2PublicationLink> links, String relation) {
    return links.stream().anyMatch(link -> relation.equals(link.rel()));
  }

  private Publication createPublication() {
    return new Publication(
        UUID.randomUUID(),
        "Farkle #1",
        "The first issue of Farkle.",
        "Marvel",
        null,
        "Farkle",
        "2026",
        "1",
        null,
        null,
        null,
        null,
        Date.from(Instant.parse("2026-12-17T12:30:00Z")),
        ArchiveType.CBZ,
        32,
        Map.of());
  }
}

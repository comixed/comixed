/*
 * ComiXed - A digital comic book library management application.
 * Copyright (C) 2026, The ComiXed Project.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License
 * as published by the Free Software Foundation, either version 3 of the License,
 * or (at your option) any later version.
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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.comixedproject.model.archives.ArchiveType;
import org.comixedproject.model.comicbooks.Comic;
import org.comixedproject.model.comicbooks.PublisherSummary;
import org.comixedproject.model.comicbooks.SeriesSummary;
import org.comixedproject.opds.model.Publication;
import org.comixedproject.repositories.comicbooks.projection.ComicSummary;
import org.comixedproject.service.comicbooks.ComicService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class PublicationCatalogServiceTest {
  private static final String TEST_EMAIL = "reader@comixedproject.org";
  private static final int TEST_PAGE_NUMBER = 1;
  private static final int TEST_PAGE_SIZE = 10;
  private static final String TEST_PUBLISHER = "dc comics";

  @Mock private ComicService comicService;
  @Mock private PublicationMapper publicationMapper;

  @InjectMocks private PublicationCatalogService publicationCatalogService;

  private Pageable pageable;
  private Comic firstComic;
  private Comic secondComic;
  private Publication firstPublication;
  private Publication secondPublication;

  @BeforeEach
  void setUp() {
    this.pageable = PageRequest.of(TEST_PAGE_NUMBER, TEST_PAGE_SIZE);
    this.firstComic = new Comic("first.cbz", ArchiveType.CBZ);
    this.secondComic = new Comic("second.cbz", ArchiveType.CBZ);
    this.firstPublication =
        new Publication(
            this.firstComic.getUuid(),
            "First",
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            java.util.Map.of());
    this.secondPublication =
        new Publication(
            this.secondComic.getUuid(),
            "Second",
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            java.util.Map.of());
  }

  @Test
  void findById() {
    when(this.comicService.findByUuid(this.firstComic.getUuid()))
        .thenReturn(Optional.of(this.firstComic));
    when(this.publicationMapper.map(this.firstComic)).thenReturn(this.firstPublication);

    final Optional<Publication> result =
        this.publicationCatalogService.findById(this.firstComic.getUuid());

    assertEquals(Optional.of(this.firstPublication), result);

    verify(this.comicService).findByUuid(this.firstComic.getUuid());
    verify(this.publicationMapper).map(this.firstComic);
  }

  @Test
  void findByIdWhenNotFound() {
    when(this.comicService.findByUuid(this.firstComic.getUuid())).thenReturn(Optional.empty());

    final Optional<Publication> result =
        this.publicationCatalogService.findById(this.firstComic.getUuid());

    assertEquals(Optional.empty(), result);

    verify(this.comicService).findByUuid(this.firstComic.getUuid());
  }

  @Test
  void findAll() {
    final List<ComicSummary> summaries =
        List.of(summary(this.firstComic), summary(this.secondComic));
    final Page<ComicSummary> summaryPage = new PageImpl<>(summaries, this.pageable, 25);

    when(this.comicService.findAllSummaries(this.pageable)).thenReturn(summaryPage);
    when(this.comicService.findAllWithTagsByUuid(
            List.of(this.firstComic.getUuid(), this.secondComic.getUuid())))
        .thenReturn(List.of(this.secondComic, this.firstComic));
    when(this.publicationMapper.map(this.firstComic)).thenReturn(this.firstPublication);
    when(this.publicationMapper.map(this.secondComic)).thenReturn(this.secondPublication);

    final Page<Publication> result = this.publicationCatalogService.findAll(this.pageable);

    assertEquals(List.of(this.firstPublication, this.secondPublication), result.getContent());
    assertEquals(25, result.getTotalElements());
    assertEquals(TEST_PAGE_NUMBER, result.getNumber());
    assertEquals(TEST_PAGE_SIZE, result.getSize());

    verify(this.comicService).findAllSummaries(this.pageable);
    verify(this.comicService)
        .findAllWithTagsByUuid(List.of(this.firstComic.getUuid(), this.secondComic.getUuid()));
  }

  @Test
  void findUnread() {
    final List<ComicSummary> summaries = List.of(summary(this.firstComic));
    final Page<ComicSummary> summaryPage = new PageImpl<>(summaries, this.pageable, 20);

    when(this.comicService.findUnreadSummaries(TEST_EMAIL, this.pageable)).thenReturn(summaryPage);
    when(this.comicService.findAllWithTagsByUuid(List.of(this.firstComic.getUuid())))
        .thenReturn(List.of(this.firstComic));
    when(this.publicationMapper.map(this.firstComic)).thenReturn(this.firstPublication);

    final Page<Publication> result =
        this.publicationCatalogService.findUnread(TEST_EMAIL, this.pageable);

    assertEquals(List.of(this.firstPublication), result.getContent());
    assertEquals(20, result.getTotalElements());

    verify(this.comicService).findUnreadSummaries(TEST_EMAIL, this.pageable);
    verify(this.comicService).findAllWithTagsByUuid(List.of(this.firstComic.getUuid()));
  }

  @Test
  void findAllWhenPageIsEmpty() {
    final Page<ComicSummary> summaryPage = new PageImpl<>(List.of(), this.pageable, 0);
    when(this.comicService.findAllSummaries(this.pageable)).thenReturn(summaryPage);

    final Page<Publication> result = this.publicationCatalogService.findAll(this.pageable);

    assertEquals(0, result.getTotalElements());
    assertEquals(TEST_PAGE_NUMBER, result.getNumber());
    assertEquals(TEST_PAGE_SIZE, result.getSize());
    assertSame(this.pageable, result.getPageable());
  }

  @Test
  void findAllWhenComicDisappearsBetweenQueries() {
    final Page<ComicSummary> summaryPage =
        new PageImpl<>(List.of(summary(this.firstComic)), this.pageable, 11);

    when(this.comicService.findAllSummaries(this.pageable)).thenReturn(summaryPage);
    when(this.comicService.findAllWithTagsByUuid(List.of(this.firstComic.getUuid())))
        .thenReturn(List.of());

    final Page<Publication> result = this.publicationCatalogService.findAll(this.pageable);

    assertEquals(0, result.getNumberOfElements());
    assertEquals(11, result.getTotalElements());
  }

  @Test
  void findAllPublishers() {
    final List<PublisherSummary> expected =
        List.of(
            new PublisherSummary("dc comics", "DC Comics"),
            new PublisherSummary("marvel", "MARVEL"));

    when(this.comicService.findAllPublishers()).thenReturn(expected);

    final List<PublisherSummary> result = this.publicationCatalogService.findAllPublishers();

    assertSame(expected, result);
    verify(this.comicService).findAllPublishers();
  }

  @Test
  void findUnreadPublishers() {
    final List<PublisherSummary> expected =
        List.of(
            new PublisherSummary("dc comics", "DC Comics"),
            new PublisherSummary("marvel", "MARVEL"));

    when(this.comicService.findUnreadPublishers(TEST_EMAIL)).thenReturn(expected);

    final List<PublisherSummary> result =
        this.publicationCatalogService.findUnreadPublishers(TEST_EMAIL);

    assertSame(expected, result);
    verify(this.comicService).findUnreadPublishers(TEST_EMAIL);
  }

  @Test
  void findSeriesByPublisher() {
    final PublisherSummary publisher = new PublisherSummary("dc comics", "DC Comics");
    final List<SeriesSummary> expected =
        List.of(new SeriesSummary("batman", "Batman"), new SeriesSummary("superman", "Superman"));

    when(this.comicService.findSeriesByPublisher("dc comics")).thenReturn(expected);

    final List<SeriesSummary> result =
        this.publicationCatalogService.findSeriesByPublisher(publisher);

    assertSame(expected, result);
    verify(this.comicService).findSeriesByPublisher("dc comics");
  }

  @Test
  void findAllSeries() {
    final List<SeriesSummary> expected =
        List.of(
            new SeriesSummary("batman v2026", "Batman V2026"),
            new SeriesSummary("superman", "Superman"));

    when(this.comicService.findAllSeries()).thenReturn(expected);

    final List<SeriesSummary> result = this.publicationCatalogService.findAllSeries();

    assertSame(expected, result);
    verify(this.comicService).findAllSeries();
  }

  @Test
  void findUnreadSeries() {
    final List<SeriesSummary> expected = List.of(new SeriesSummary("batman v2026", "Batman V2026"));

    when(this.comicService.findUnreadSeries(TEST_EMAIL)).thenReturn(expected);

    final List<SeriesSummary> result = this.publicationCatalogService.findUnreadSeries(TEST_EMAIL);

    assertSame(expected, result);
    verify(this.comicService).findUnreadSeries(TEST_EMAIL);
  }

  @Test
  void findSeriesByName() {
    final SeriesSummary expected = new SeriesSummary("batman v2026", "Batman V2026");

    when(this.comicService.findAllSeries()).thenReturn(List.of(expected));

    final Optional<SeriesSummary> result =
        this.publicationCatalogService.findSeriesByName(" BATMAN V2026 ");

    assertEquals(Optional.of(expected), result);
    verify(this.comicService).findAllSeries();
  }

  @Test
  void findSeriesByNameWhenNotFound() {
    when(this.comicService.findAllSeries()).thenReturn(List.of());

    final Optional<SeriesSummary> result =
        this.publicationCatalogService.findSeriesByName("unknown");

    assertEquals(Optional.empty(), result);
    verify(this.comicService).findAllSeries();
  }

  @Test
  void findUnreadSeriesByName() {
    final SeriesSummary expected = new SeriesSummary("batman v2026", "Batman V2026");

    when(this.comicService.findUnreadSeries(TEST_EMAIL)).thenReturn(List.of(expected));

    final Optional<SeriesSummary> result =
        this.publicationCatalogService.findUnreadSeriesByName(TEST_EMAIL, " BATMAN V2026 ");

    assertEquals(Optional.of(expected), result);
    verify(this.comicService).findUnreadSeries(TEST_EMAIL);
  }

  @Test
  void findUnreadSeriesByNameWhenNotFound() {
    when(this.comicService.findUnreadSeries(TEST_EMAIL)).thenReturn(List.of());

    final Optional<SeriesSummary> result =
        this.publicationCatalogService.findUnreadSeriesByName(TEST_EMAIL, "unknown");

    assertEquals(Optional.empty(), result);
    verify(this.comicService).findUnreadSeries(TEST_EMAIL);
  }

  @Test
  void findByPublisherAndSeries() {
    final PublisherSummary publisher = new PublisherSummary("dc comics", "DC Comics");
    final SeriesSummary series = new SeriesSummary("batman v2026", "Batman V2026");

    final List<ComicSummary> summaries =
        List.of(summary(this.firstComic), summary(this.secondComic));
    final Page<ComicSummary> summaryPage = new PageImpl<>(summaries, this.pageable, 15);

    when(this.comicService.findSummariesByPublisherAndSeries(
            "dc comics", "batman v2026", this.pageable))
        .thenReturn(summaryPage);
    when(this.comicService.findAllWithTagsByUuid(
            List.of(this.firstComic.getUuid(), this.secondComic.getUuid())))
        .thenReturn(List.of(this.secondComic, this.firstComic));
    when(this.publicationMapper.map(this.firstComic)).thenReturn(this.firstPublication);
    when(this.publicationMapper.map(this.secondComic)).thenReturn(this.secondPublication);

    final Page<Publication> result =
        this.publicationCatalogService.findByPublisherAndSeries(publisher, series, this.pageable);

    assertEquals(List.of(this.firstPublication, this.secondPublication), result.getContent());
    assertEquals(12, result.getTotalElements());
    assertEquals(TEST_PAGE_NUMBER, result.getNumber());
    assertEquals(TEST_PAGE_SIZE, result.getSize());

    verify(this.comicService)
        .findSummariesByPublisherAndSeries("dc comics", "batman v2026", this.pageable);
    verify(this.comicService)
        .findAllWithTagsByUuid(List.of(this.firstComic.getUuid(), this.secondComic.getUuid()));
  }

  @Test
  void findBySeries() {
    final SeriesSummary series = new SeriesSummary("batman v2026", "Batman V2026");
    final List<ComicSummary> summaries =
        List.of(summary(this.firstComic), summary(this.secondComic));
    final Page<ComicSummary> summaryPage = new PageImpl<>(summaries, this.pageable, 15);

    when(this.comicService.findSummariesBySeries("batman v2026", this.pageable))
        .thenReturn(summaryPage);
    when(this.comicService.findAllWithTagsByUuid(
            List.of(this.firstComic.getUuid(), this.secondComic.getUuid())))
        .thenReturn(List.of(this.secondComic, this.firstComic));
    when(this.publicationMapper.map(this.firstComic)).thenReturn(this.firstPublication);
    when(this.publicationMapper.map(this.secondComic)).thenReturn(this.secondPublication);

    final Page<Publication> result =
        this.publicationCatalogService.findBySeries(series, this.pageable);

    assertEquals(List.of(this.firstPublication, this.secondPublication), result.getContent());
    assertEquals(12, result.getTotalElements());
    assertEquals(TEST_PAGE_NUMBER, result.getNumber());
    assertEquals(TEST_PAGE_SIZE, result.getSize());

    verify(this.comicService).findSummariesBySeries("batman v2026", this.pageable);
    verify(this.comicService)
        .findAllWithTagsByUuid(List.of(this.firstComic.getUuid(), this.secondComic.getUuid()));
  }

  @Test
  void findUnreadBySeries() {
    final SeriesSummary series = new SeriesSummary("batman v2026", "Batman V2026");
    final List<ComicSummary> summaries = List.of(summary(this.secondComic));
    final Page<ComicSummary> summaryPage = new PageImpl<>(summaries, this.pageable, 12);

    when(this.comicService.findUnreadSummariesBySeries(TEST_EMAIL, "batman v2026", this.pageable))
        .thenReturn(summaryPage);
    when(this.comicService.findAllWithTagsByUuid(List.of(this.secondComic.getUuid())))
        .thenReturn(List.of(this.secondComic));
    when(this.publicationMapper.map(this.secondComic)).thenReturn(this.secondPublication);

    final Page<Publication> result =
        this.publicationCatalogService.findUnreadBySeries(TEST_EMAIL, series, this.pageable);

    assertEquals(List.of(this.secondPublication), result.getContent());
    assertEquals(11, result.getTotalElements());
    assertEquals(TEST_PAGE_NUMBER, result.getNumber());
    assertEquals(TEST_PAGE_SIZE, result.getSize());

    verify(this.comicService)
        .findUnreadSummariesBySeries(TEST_EMAIL, "batman v2026", this.pageable);
    verify(this.comicService).findAllWithTagsByUuid(List.of(this.secondComic.getUuid()));
  }

  @Test
  void findPublisherByName() {
    final PublisherSummary expected = new PublisherSummary("dc comics", "DC Comics");

    when(this.comicService.findAllPublishers()).thenReturn(List.of(expected));

    final Optional<PublisherSummary> result =
        this.publicationCatalogService.findPublisherByName(" DC COMICS ");

    assertEquals(Optional.of(expected), result);
    verify(this.comicService).findAllPublishers();
  }

  @Test
  void findPublisherByNameWhenNotFound() {
    when(this.comicService.findAllPublishers()).thenReturn(List.of());

    final Optional<PublisherSummary> result =
        this.publicationCatalogService.findPublisherByName("unknown");

    assertEquals(Optional.empty(), result);
    verify(this.comicService).findAllPublishers();
  }

  @Test
  void findSeriesByNameForPublisher() {
    final PublisherSummary publisher = new PublisherSummary("dc comics", "DC Comics");
    final SeriesSummary expected = new SeriesSummary("batman v2026", "Batman V2026");

    when(this.comicService.findSeriesByPublisher("dc comics")).thenReturn(List.of(expected));

    final Optional<SeriesSummary> result =
        this.publicationCatalogService.findSeriesByName(publisher, " BATMAN V2026 ");

    assertEquals(Optional.of(expected), result);
    verify(this.comicService).findSeriesByPublisher("dc comics");
  }

  @Test
  void findSeriesByNameForPublisherWhenNotFound() {
    final PublisherSummary publisher = new PublisherSummary("dc comics", "DC Comics");

    when(this.comicService.findSeriesByPublisher("dc comics")).thenReturn(List.of());

    final Optional<SeriesSummary> result =
        this.publicationCatalogService.findSeriesByName(publisher, "unknown");

    assertEquals(Optional.empty(), result);
    verify(this.comicService).findSeriesByPublisher("dc comics");
  }

  @Test
  void search() {
    final List<ComicSummary> summaries =
        List.of(summary(this.firstComic), summary(this.secondComic));
    final Page<ComicSummary> summaryPage = new PageImpl<>(summaries, this.pageable, 25);

    when(this.comicService.findSummariesBySearchTerm("spider", this.pageable))
        .thenReturn(summaryPage);
    when(this.comicService.findAllWithTagsByUuid(
            List.of(this.firstComic.getUuid(), this.secondComic.getUuid())))
        .thenReturn(List.of(this.secondComic, this.firstComic));
    when(this.publicationMapper.map(this.firstComic)).thenReturn(this.firstPublication);
    when(this.publicationMapper.map(this.secondComic)).thenReturn(this.secondPublication);

    final Page<Publication> result = this.publicationCatalogService.search("spider", this.pageable);

    assertEquals(List.of(this.firstPublication, this.secondPublication), result.getContent());
    assertEquals(25, result.getTotalElements());
    assertEquals(TEST_PAGE_NUMBER, result.getNumber());
    assertEquals(TEST_PAGE_SIZE, result.getSize());

    verify(this.comicService).findSummariesBySearchTerm("spider", this.pageable);
  }

  @Test
  void searchUnread() {
    final List<ComicSummary> summaries = List.of(summary(this.secondComic));
    final Page<ComicSummary> summaryPage = new PageImpl<>(summaries, this.pageable, 12);

    when(this.comicService.findUnreadSummariesBySearchTerm(TEST_EMAIL, "batman", this.pageable))
        .thenReturn(summaryPage);
    when(this.comicService.findAllWithTagsByUuid(List.of(this.secondComic.getUuid())))
        .thenReturn(List.of(this.secondComic));
    when(this.publicationMapper.map(this.secondComic)).thenReturn(this.secondPublication);

    final Page<Publication> result =
        this.publicationCatalogService.searchUnread(TEST_EMAIL, "batman", this.pageable);

    assertEquals(List.of(this.secondPublication), result.getContent());
    assertEquals(11, result.getTotalElements());

    verify(this.comicService).findUnreadSummariesBySearchTerm(TEST_EMAIL, "batman", this.pageable);
  }

  private ComicSummary summary(final Comic comic) {
    return new ComicSummary(
        comic.getUuid(),
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null);
  }
}

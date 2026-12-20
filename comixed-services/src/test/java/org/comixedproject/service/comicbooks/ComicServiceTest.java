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

package org.comixedproject.service.comicbooks;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.comixedproject.model.comicbooks.Comic;
import org.comixedproject.model.comicbooks.PublisherSummary;
import org.comixedproject.model.comicbooks.SeriesSummary;
import org.comixedproject.repositories.comicbooks.ComicRepository;
import org.comixedproject.repositories.comicbooks.projection.ComicSeriesVolume;
import org.comixedproject.repositories.comicbooks.projection.ComicSummary;
import org.comixedproject.service.comicpages.ComicPageException;
import org.comixedproject.service.comicpages.PageCacheService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

@ExtendWith(MockitoExtension.class)
class ComicServiceTest {
  private static final UUID TEST_UUID = UUID.fromString("ced8fc94-8060-4cc7-a930-87e54340d9c6");
  private static final long TEST_COMIC_ID = 10000L;
  private static final String TEST_EMAIL = "reader@comixedproject.org";

  @InjectMocks private ComicService comicService;
  @Mock private ComicRepository comicRepository;
  @Mock private PageCacheService pageCacheService;

  private Comic comic;

  @BeforeEach
  void setUp() {
    this.comic = new Comic();
  }

  @Test
  void findByUuid() {
    when(this.comicRepository.findByUuid(TEST_UUID)).thenReturn(Optional.of(this.comic));

    final Optional<Comic> result = this.comicService.findByUuid(TEST_UUID);

    assertEquals(Optional.of(this.comic), result);
    verify(this.comicRepository).findByUuid(TEST_UUID);
  }

  @Test
  void getCoverPageContent() throws ComicPageException {
    final ResponseEntity<byte[]> expected = ResponseEntity.ok(new byte[] {1, 2, 3});

    final Comic comic = mock(Comic.class);
    when(comic.getComicId()).thenReturn(TEST_COMIC_ID);
    when(this.comicRepository.findByUuid(TEST_UUID)).thenReturn(Optional.of(comic));
    when(this.pageCacheService.getCoverPageContent(
            TEST_COMIC_ID, PageCacheService.MISSING_COMIC_COVER_FILENAME))
        .thenReturn(expected);

    final Optional<ResponseEntity<byte[]>> result =
        this.comicService.getCoverPageContent(TEST_UUID);

    assertTrue(result.isPresent());
    assertSame(expected, result.get());
    verify(this.comicRepository).findByUuid(TEST_UUID);
    verify(this.pageCacheService)
        .getCoverPageContent(TEST_COMIC_ID, PageCacheService.MISSING_COMIC_COVER_FILENAME);
  }

  @Test
  void getCoverPageContent_comicNotFound() throws ComicPageException {
    when(this.comicRepository.findByUuid(TEST_UUID)).thenReturn(Optional.empty());

    final Optional<ResponseEntity<byte[]>> result =
        this.comicService.getCoverPageContent(TEST_UUID);

    assertTrue(result.isEmpty());
    verify(this.comicRepository).findByUuid(TEST_UUID);
    verifyNoInteractions(this.pageCacheService);
  }

  @Test
  void getCoverPageContent_propagatesException() throws ComicPageException {
    final Comic comic = mock(Comic.class);
    when(comic.getComicId()).thenReturn(TEST_COMIC_ID);
    when(this.comicRepository.findByUuid(TEST_UUID)).thenReturn(Optional.of(comic));

    final ComicPageException expected = new ComicPageException("Cover retrieval failed");

    when(this.pageCacheService.getCoverPageContent(
            TEST_COMIC_ID, PageCacheService.MISSING_COMIC_COVER_FILENAME))
        .thenThrow(expected);

    final ComicPageException result =
        assertThrows(
            ComicPageException.class, () -> this.comicService.getCoverPageContent(TEST_UUID));

    assertSame(expected, result);
  }

  @Test
  void findById() {
    when(this.comicRepository.findByComicId(TEST_COMIC_ID)).thenReturn(Optional.of(this.comic));

    final Optional<Comic> result = this.comicService.findById(TEST_COMIC_ID);

    assertEquals(Optional.of(this.comic), result);
    verify(this.comicRepository).findByComicId(TEST_COMIC_ID);
  }

  @Test
  void findAllSummaries() {
    final List<ComicSummary> expected = List.of(mock(ComicSummary.class));
    when(this.comicRepository.findAllSummaries()).thenReturn(expected);

    final List<ComicSummary> result = this.comicService.findAllSummaries();

    assertSame(expected, result);
    verify(this.comicRepository).findAllSummaries();
  }

  @Test
  void findUnreadSummaries() {
    final List<ComicSummary> expected = List.of(mock(ComicSummary.class));
    when(this.comicRepository.findUnreadSummaries(TEST_EMAIL)).thenReturn(expected);

    final List<ComicSummary> result = this.comicService.findUnreadSummaries(TEST_EMAIL);

    assertSame(expected, result);
    verify(this.comicRepository).findUnreadSummaries(TEST_EMAIL);
  }

  @Test
  void findAllWithTagsByUuid() {
    final List<UUID> uuids = List.of(TEST_UUID);
    final List<Comic> expected = List.of(this.comic);
    when(this.comicRepository.findAllWithTagsByUuidIn(uuids)).thenReturn(expected);

    final List<Comic> result = this.comicService.findAllWithTagsByUuid(uuids);

    assertSame(expected, result);
    verify(this.comicRepository).findAllWithTagsByUuidIn(uuids);
  }

  @Test
  void findAllPublishers() {
    when(this.comicRepository.findAllPublishers())
        .thenReturn(List.of("marvel", "DC Comics", "Marvel", "MARVEL", "dc comics"));

    final List<PublisherSummary> result = this.comicService.findAllPublishers();

    assertEquals(
        List.of(
            new PublisherSummary("dc comics", "DC Comics"),
            new PublisherSummary("marvel", "MARVEL")),
        result);
    verify(this.comicRepository).findAllPublishers();
  }

  @Test
  void findSeriesByPublisher() {
    when(this.comicRepository.findSeriesAndVolumesByPublisher("dc comics"))
        .thenReturn(
            List.of(
                new ComicSeriesVolume("Farkle", "2026"),
                new ComicSeriesVolume("FARKLE", "2026"),
                new ComicSeriesVolume("Farkle", "2027"),
                new ComicSeriesVolume("Another Series", null),
                new ComicSeriesVolume("Another Series", "")));

    final List<SeriesSummary> result = this.comicService.findSeriesByPublisher(" DC COMICS ");

    assertEquals(
        List.of(
            new SeriesSummary("another series", "Another Series"),
            new SeriesSummary("farkle v2026", "FARKLE V2026"),
            new SeriesSummary("farkle v2027", "Farkle V2027")),
        result);
    verify(this.comicRepository).findSeriesAndVolumesByPublisher("dc comics");
  }

  @Test
  void findSummariesByPublisherAndSeries() {
    final List<ComicSummary> expected = List.of(mock(ComicSummary.class));

    when(this.comicRepository.findSummariesByPublisherAndSeries("dc comics", "farkle v2026"))
        .thenReturn(expected);

    final List<ComicSummary> result =
        this.comicService.findSummariesByPublisherAndSeries(" DC COMICS ", " FARKLE V2026 ");

    assertSame(expected, result);

    verify(this.comicRepository).findSummariesByPublisherAndSeries("dc comics", "farkle v2026");
  }

  @Test
  void findSummariesBySeries() {
    final List<ComicSummary> expected = List.of(mock(ComicSummary.class));

    when(this.comicRepository.findSummariesBySeries("farkle v2026")).thenReturn(expected);

    final List<ComicSummary> result = this.comicService.findSummariesBySeries(" FARKLE V2026 ");

    assertSame(expected, result);
    verify(this.comicRepository).findSummariesBySeries("farkle v2026");
  }

  @Test
  void findUnreadSummariesBySeries() {
    final List<ComicSummary> expected = List.of(mock(ComicSummary.class));

    when(this.comicRepository.findUnreadSummariesBySeries(TEST_EMAIL, "farkle v2026"))
        .thenReturn(expected);

    final List<ComicSummary> result =
        this.comicService.findUnreadSummariesBySeries(TEST_EMAIL, " FARKLE V2026 ");

    assertSame(expected, result);
    verify(this.comicRepository).findUnreadSummariesBySeries(TEST_EMAIL, "farkle v2026");
  }

  @Test
  void findSummariesBySearchTerm() {
    final String searchTerm = "  AMAZING SPIDER-MAN  ";
    final String normalizedSearchTerm = "amazing spider-man";
    final List<ComicSummary> expected = List.of(mock(ComicSummary.class));

    when(this.comicRepository.findSummariesBySearchTerm(normalizedSearchTerm)).thenReturn(expected);

    final List<ComicSummary> result = this.comicService.findSummariesBySearchTerm(searchTerm);

    assertSame(expected, result);
    verify(this.comicRepository).findSummariesBySearchTerm(normalizedSearchTerm);
  }

  @Test
  void findSummariesBySearchTerm_trimsSearchTerm() {
    final List<ComicSummary> expected = List.of(mock(ComicSummary.class));

    when(this.comicRepository.findSummariesBySearchTerm("batman")).thenReturn(expected);

    final List<ComicSummary> result = this.comicService.findSummariesBySearchTerm("  batman  ");

    assertSame(expected, result);
    verify(this.comicRepository).findSummariesBySearchTerm("batman");
  }

  @Test
  void findSummariesBySearchTerm_rejectsEmptySearchTerm() {
    assertThrows(
        IllegalArgumentException.class, () -> this.comicService.findSummariesBySearchTerm(""));

    verifyNoInteractions(this.comicRepository);
  }

  @Test
  void findSummariesBySearchTerm_rejectsWhitespaceOnlySearchTerm() {
    assertThrows(
        IllegalArgumentException.class, () -> this.comicService.findSummariesBySearchTerm(" \t "));

    verifyNoInteractions(this.comicRepository);
  }

  @Test
  void findSummariesBySearchTerm_returnsAllMatchingResults() {
    final List<ComicSummary> expected =
        List.of(mock(ComicSummary.class), mock(ComicSummary.class), mock(ComicSummary.class));

    when(this.comicRepository.findSummariesBySearchTerm("spider")).thenReturn(expected);

    final List<ComicSummary> result = this.comicService.findSummariesBySearchTerm("Spider");

    assertSame(expected, result);
    assertEquals(3, result.size());
    verify(this.comicRepository).findSummariesBySearchTerm("spider");
  }
}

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

import java.util.*;
import org.comixedproject.adaptors.comicbooks.ComicFileAdaptor;
import org.comixedproject.model.archives.ArchiveType;
import org.comixedproject.model.batch.OrganizingLibraryEvent;
import org.comixedproject.model.batch.RecreateComicFilesEvent;
import org.comixedproject.model.batch.UpdateMetadataEvent;
import org.comixedproject.model.collections.CollectionEntry;
import org.comixedproject.model.collections.SeriesDetail;
import org.comixedproject.model.comicbooks.*;
import org.comixedproject.model.net.library.PublisherAndYearSegment;
import org.comixedproject.model.net.library.RemoteLibrarySegmentState;
import org.comixedproject.repositories.comicbooks.ComicRepository;
import org.comixedproject.repositories.comicbooks.projection.ComicSeriesVolume;
import org.comixedproject.repositories.comicbooks.projection.ComicSummary;
import org.comixedproject.state.comicbooks.ComicEvent;
import org.comixedproject.state.comicbooks.ComicStateAdaptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class ComicServiceTest {
  private static final UUID TEST_UUID = UUID.fromString("ced8fc94-8060-4cc7-a930-87e54340d9c6");
  private static final long TEST_COMIC_ID = 10000L;
  private static final String TEST_EMAIL = "reader@comixedproject.org";
  public static final String TEST_SORT_FIELD = "added-date";
  public static final String TEST_VETTER_SORT_FIELD = "sort-field";
  private static final String TEST_PUBLISHER = "the.publisher";
  private static final String TEST_SERIES = "the.series";
  private static final String TEST_VOLUME = "2026";
  private static final String TEST_COMIC_FILENAME = "the.filename";
  private static final String TEST_STANDARDIZED_FILENAME = "the.standardized-filename";
  private static final ComicTagType TEST_TAG_TYPE = ComicTagType.CHARACTER;
  private static final String TEST_TAG_VALUE = "tag.value";
  private static final String TEST_FILTER_TEXT = "The filtering text";
  private static final int TEST_COLLECTION_PAGE_SIZE = 10;
  private static final int TEST_COLLECTION_PAGE_INDEX = 3;
  private static final String TEST_COLLECTION_SORT_DIRECTION = "asc";
  private static final int TEST_BATCH_SIZE = 100;
  private static final long TEST_TOTAL_COMIC_COUNT = 42L;
  private static final Long TEST_READING_LIST_ID = 717L;

  @InjectMocks private ComicService service;
  @Mock private ComicRepository comicRepository;
  @Mock private SortFieldAdaptor sortFieldAdaptor;
  @Mock private ComicFileAdaptor comicFileAdaptor;
  @Mock private Set<Long> comicIdSet;
  @Mock private CollectionEntry collectionEntry;
  @Mock private ComicStateAdaptor comicStateAdaptor;
  @Mock private ApplicationEventPublisher applicationEventPublisher;

  @Captor private ArgumentCaptor<Pageable> pageableArgumentCaptor;

  private List<Comic> comicList = new ArrayList<>();
  private final List<CollectionEntry> collectionEntryList = new ArrayList<>();

  private Comic comic;

  @BeforeEach
  void setUp() {
    this.comic = new Comic();
  }

  @Test
  void findByUuid() {
    when(this.comicRepository.findByUuid(TEST_UUID)).thenReturn(Optional.of(this.comic));

    final Optional<Comic> result = this.service.findByUuid(TEST_UUID);

    assertEquals(Optional.of(this.comic), result);
    verify(this.comicRepository).findByUuid(TEST_UUID);
  }

  @Test
  void findById() throws ComicException {
    when(this.comicRepository.findByComicId(TEST_COMIC_ID)).thenReturn(Optional.of(this.comic));

    final Comic result = this.service.getById(TEST_COMIC_ID);

    assertEquals(this.comic, result);
    verify(this.comicRepository).findByComicId(TEST_COMIC_ID);
  }

  @Test
  void findAllSummaries() {
    final List<ComicSummary> expected = List.of(mock(ComicSummary.class));
    when(this.comicRepository.findAllSummaries()).thenReturn(expected);

    final List<ComicSummary> result = this.service.findAllSummaries();

    assertSame(expected, result);
    verify(this.comicRepository).findAllSummaries();
  }

  @Test
  void findUnreadSummaries() {
    final List<ComicSummary> expected = List.of(mock(ComicSummary.class));
    when(this.comicRepository.findUnreadSummaries(TEST_EMAIL)).thenReturn(expected);

    final List<ComicSummary> result = this.service.findUnreadSummaries(TEST_EMAIL);

    assertSame(expected, result);
    verify(this.comicRepository).findUnreadSummaries(TEST_EMAIL);
  }

  @Test
  void findAllWithTagsByUuid() {
    final List<UUID> uuids = List.of(TEST_UUID);
    final List<Comic> expected = List.of(this.comic);
    when(this.comicRepository.findAllWithTagsByUuidIn(uuids)).thenReturn(expected);

    final List<Comic> result = this.service.findAllWithTagsByUuid(uuids);

    assertSame(expected, result);
    verify(this.comicRepository).findAllWithTagsByUuidIn(uuids);
  }

  @Test
  void findAllPublishers() {
    when(this.comicRepository.findAllPublishers())
        .thenReturn(List.of("marvel", "DC Comics", "Marvel", "MARVEL", "dc comics"));

    final List<PublisherSummary> result = this.service.findAllPublishers();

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

    final List<SeriesSummary> result = this.service.findSeriesByPublisher(" DC COMICS ");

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
        this.service.findSummariesByPublisherAndSeries(" DC COMICS ", " FARKLE V2026 ");

    assertSame(expected, result);

    verify(this.comicRepository).findSummariesByPublisherAndSeries("dc comics", "farkle v2026");
  }

  @Test
  void findSummariesBySeries() {
    final List<ComicSummary> expected = List.of(mock(ComicSummary.class));

    when(this.comicRepository.findSummariesBySeries("farkle v2026")).thenReturn(expected);

    final List<ComicSummary> result = this.service.findSummariesBySeries(" FARKLE V2026 ");

    assertSame(expected, result);
    verify(this.comicRepository).findSummariesBySeries("farkle v2026");
  }

  @Test
  void findUnreadSummariesBySeries() {
    final List<ComicSummary> expected = List.of(mock(ComicSummary.class));

    when(this.comicRepository.findUnreadSummariesBySeries(TEST_EMAIL, "farkle v2026"))
        .thenReturn(expected);

    final List<ComicSummary> result =
        this.service.findUnreadSummariesBySeries(TEST_EMAIL, " FARKLE V2026 ");

    assertSame(expected, result);
    verify(this.comicRepository).findUnreadSummariesBySeries(TEST_EMAIL, "farkle v2026");
  }

  @Test
  void findSummariesBySearchTerm() {
    final String searchTerm = "  AMAZING SPIDER-MAN  ";
    final String normalizedSearchTerm = "amazing spider-man";
    final List<ComicSummary> expected = List.of(mock(ComicSummary.class));

    when(this.comicRepository.findSummariesBySearchTerm(normalizedSearchTerm)).thenReturn(expected);

    final List<ComicSummary> result = this.service.findSummariesBySearchTerm(searchTerm);

    assertSame(expected, result);
    verify(this.comicRepository).findSummariesBySearchTerm(normalizedSearchTerm);
  }

  @Test
  void findSummariesBySearchTerm_trimsSearchTerm() {
    final List<ComicSummary> expected = List.of(mock(ComicSummary.class));

    when(this.comicRepository.findSummariesBySearchTerm("batman")).thenReturn(expected);

    final List<ComicSummary> result = this.service.findSummariesBySearchTerm("  batman  ");

    assertSame(expected, result);
    verify(this.comicRepository).findSummariesBySearchTerm("batman");
  }

  @Test
  void findSummariesBySearchTerm_rejectsEmptySearchTerm() {
    assertThrows(IllegalArgumentException.class, () -> this.service.findSummariesBySearchTerm(""));

    verifyNoInteractions(this.comicRepository);
  }

  @Test
  void findSummariesBySearchTerm_rejectsWhitespaceOnlySearchTerm() {
    assertThrows(
        IllegalArgumentException.class, () -> this.service.findSummariesBySearchTerm(" \t "));

    verifyNoInteractions(this.comicRepository);
  }

  @Test
  void findSummariesBySearchTerm_returnsAllMatchingResults() {
    final List<ComicSummary> expected =
        List.of(mock(ComicSummary.class), mock(ComicSummary.class), mock(ComicSummary.class));

    when(this.comicRepository.findSummariesBySearchTerm("spider")).thenReturn(expected);

    final List<ComicSummary> result = this.service.findSummariesBySearchTerm("Spider");

    assertSame(expected, result);
    assertEquals(3, result.size());
    verify(this.comicRepository).findSummariesBySearchTerm("spider");
  }

  @Test
  void loadComicsById() {
    when(comicRepository.loadComicsById(anySet(), pageableArgumentCaptor.capture()))
        .thenReturn(comicList);
    when(sortFieldAdaptor.fieldFor(anyString())).thenReturn(TEST_VETTER_SORT_FIELD);

    final Set<Long> comicIdList = new HashSet<>();

    final List<Comic> result =
        this.service.loadComicsById(10, 3, TEST_SORT_FIELD, "asc", comicIdList);

    assertNotNull(result);
    assertSame(comicList, result);

    final Pageable pageable = pageableArgumentCaptor.getValue();
    assertEquals(10, pageable.getPageSize());
    assertEquals(3, pageable.getPageNumber());

    verify(comicRepository).loadComicsById(comicIdList, pageable);
    verify(sortFieldAdaptor).fieldFor(TEST_SORT_FIELD);
  }

  @Test
  void loadComicsByTagTypeAndValue() {
    final List<Comic> expected = List.of(this.comic);

    when(this.sortFieldAdaptor.fieldFor(TEST_SORT_FIELD)).thenReturn("addedDate");
    when(this.comicRepository.loadComicsByTagTypeAndValue(
            eq(TEST_TAG_TYPE), eq(TEST_TAG_VALUE), this.pageableArgumentCaptor.capture()))
        .thenReturn(expected);

    final List<Comic> result =
        this.service.loadComicsByTagTypeAndValue(
            TEST_COLLECTION_PAGE_SIZE,
            TEST_COLLECTION_PAGE_INDEX,
            TEST_TAG_TYPE,
            TEST_TAG_VALUE,
            TEST_SORT_FIELD,
            TEST_COLLECTION_SORT_DIRECTION);

    assertSame(expected, result);

    final Pageable pageable = this.pageableArgumentCaptor.getValue();
    assertEquals(TEST_COLLECTION_PAGE_INDEX, pageable.getPageNumber());
    assertEquals(TEST_COLLECTION_PAGE_SIZE, pageable.getPageSize());

    verify(this.comicRepository)
        .loadComicsByTagTypeAndValue(TEST_TAG_TYPE, TEST_TAG_VALUE, pageable);
    verify(this.sortFieldAdaptor).fieldFor(TEST_SORT_FIELD);
  }

  @Test
  void getComicCountForTagTypeAndValue() {
    when(this.comicRepository.getComicCountForTagTypeAndValue(TEST_TAG_TYPE, TEST_TAG_VALUE))
        .thenReturn(TEST_TOTAL_COMIC_COUNT);

    final long result = this.service.getComicCountForTagTypeAndValue(TEST_TAG_TYPE, TEST_TAG_VALUE);

    assertEquals(TEST_TOTAL_COMIC_COUNT, result);
    verify(this.comicRepository).getComicCountForTagTypeAndValue(TEST_TAG_TYPE, TEST_TAG_VALUE);
  }

  @Test
  void loadUnreadComics() {
    final List<Comic> expected = List.of(this.comic);

    when(this.sortFieldAdaptor.fieldFor(TEST_SORT_FIELD)).thenReturn("addedDate");
    when(this.comicRepository.loadUnreadComics(
            eq(TEST_EMAIL), this.pageableArgumentCaptor.capture()))
        .thenReturn(expected);

    final List<Comic> result =
        this.service.loadUnreadComics(
            TEST_EMAIL,
            TEST_COLLECTION_PAGE_SIZE,
            TEST_COLLECTION_PAGE_INDEX,
            TEST_SORT_FIELD,
            TEST_COLLECTION_SORT_DIRECTION);

    assertSame(expected, result);

    final Pageable pageable = this.pageableArgumentCaptor.getValue();
    assertEquals(TEST_COLLECTION_PAGE_INDEX, pageable.getPageNumber());
    assertEquals(TEST_COLLECTION_PAGE_SIZE, pageable.getPageSize());

    verify(this.comicRepository).loadUnreadComics(TEST_EMAIL, pageable);
    verify(this.sortFieldAdaptor).fieldFor(TEST_SORT_FIELD);
  }

  @Test
  void loadComicsForList() {
    final List<Comic> expected = List.of(this.comic);

    when(this.sortFieldAdaptor.fieldFor(TEST_SORT_FIELD)).thenReturn("addedDate");
    when(this.comicRepository.loadComicsForList(
            eq(TEST_READING_LIST_ID), this.pageableArgumentCaptor.capture()))
        .thenReturn(expected);

    final List<Comic> result =
        this.service.loadComicsForList(
            TEST_READING_LIST_ID,
            TEST_COLLECTION_PAGE_SIZE,
            TEST_COLLECTION_PAGE_INDEX,
            TEST_SORT_FIELD,
            TEST_COLLECTION_SORT_DIRECTION);

    assertSame(expected, result);

    final Pageable pageable = this.pageableArgumentCaptor.getValue();
    assertEquals(TEST_COLLECTION_PAGE_INDEX, pageable.getPageNumber());
    assertEquals(TEST_COLLECTION_PAGE_SIZE, pageable.getPageSize());

    verify(this.comicRepository).loadComicsForList(TEST_READING_LIST_ID, pageable);
    verify(this.sortFieldAdaptor).fieldFor(TEST_SORT_FIELD);
  }

  @Test
  void getIdsByPublisher() {
    when(comicRepository.getIdsByPublisher(anyString())).thenReturn(comicIdSet);

    final Set<Long> result = service.getIdsByPublisher(TEST_PUBLISHER);

    assertNotNull(result);
    assertSame(comicIdSet, result);

    verify(comicRepository).getIdsByPublisher(TEST_PUBLISHER);
  }

  @Test
  void GetIdsByPublisherAndSeriesAndVolume() {
    when(comicRepository.getIdsByPublisherSeriesAndVolume(anyString(), anyString(), anyString()))
        .thenReturn(comicIdSet);

    final Set<Long> result =
        this.service.getIdsByPublisherSeriesAndVolume(TEST_PUBLISHER, TEST_SERIES, TEST_VOLUME);

    assertNotNull(result);
    assertSame(comicIdSet, result);

    verify(comicRepository)
        .getIdsByPublisherSeriesAndVolume(TEST_PUBLISHER, TEST_SERIES, TEST_VOLUME);
  }

  @Test
  void filenameFound_caseInsensitive() {
    when(comicFileAdaptor.standardizeFilename(anyString())).thenReturn(TEST_STANDARDIZED_FILENAME);
    when(comicFileAdaptor.isCaseSensitiveFilenames()).thenReturn(false);

    when(comicRepository.existsByFilenameIgnoreCase(anyString())).thenReturn(true);

    assertTrue(service.filenameFound(TEST_COMIC_FILENAME));

    verify(comicFileAdaptor).standardizeFilename(TEST_COMIC_FILENAME);
    verify(comicRepository).existsByFilenameIgnoreCase(TEST_STANDARDIZED_FILENAME);
  }

  @Test
  void filenameFound_caseSensitive() {
    when(comicFileAdaptor.standardizeFilename(anyString())).thenReturn(TEST_STANDARDIZED_FILENAME);
    when(comicFileAdaptor.isCaseSensitiveFilenames()).thenReturn(true);

    when(comicRepository.existsByFilename(anyString())).thenReturn(true);

    assertTrue(service.filenameFound(TEST_COMIC_FILENAME));

    verify(comicFileAdaptor).standardizeFilename(TEST_COMIC_FILENAME);
    verify(comicRepository).existsByFilename(TEST_STANDARDIZED_FILENAME);
  }

  @Test
  void getAllIds() {
    comicList.add(comic);
    when(comicRepository.getAllIds()).thenReturn(comicIdSet);

    final Set<Long> result = service.getAllIds();

    assertNotNull(result);
    assertSame(comicIdSet, result);

    verify(comicRepository).getAllIds();
  }

  // Collection browsing

  @Test
  void loadCollectionEntries_unsorted() {
    this.collectionEntryList.add(this.collectionEntry);
    when(this.comicRepository.loadCollectionEntries(
            eq(TEST_TAG_TYPE), this.pageableArgumentCaptor.capture()))
        .thenReturn(this.collectionEntryList);

    final List<CollectionEntry> result =
        this.service.loadCollectionEntries(
            TEST_TAG_TYPE,
            "",
            TEST_COLLECTION_PAGE_SIZE,
            TEST_COLLECTION_PAGE_INDEX,
            "",
            TEST_COLLECTION_SORT_DIRECTION);

    assertSame(this.collectionEntryList, result);
    final Pageable pageable = this.pageableArgumentCaptor.getValue();
    assertEquals(TEST_COLLECTION_PAGE_SIZE, pageable.getPageSize());
    assertEquals(TEST_COLLECTION_PAGE_INDEX, pageable.getPageNumber());
    assertTrue(pageable.getSort().isUnsorted());
    verify(this.comicRepository).loadCollectionEntries(TEST_TAG_TYPE, pageable);
  }

  @Test
  void loadCollectionEntries_tagValueSort() {
    this.collectionEntryList.add(this.collectionEntry);
    when(this.comicRepository.loadCollectionEntries(
            eq(TEST_TAG_TYPE), this.pageableArgumentCaptor.capture()))
        .thenReturn(this.collectionEntryList);

    final List<CollectionEntry> result =
        this.service.loadCollectionEntries(
            TEST_TAG_TYPE,
            "",
            TEST_COLLECTION_PAGE_SIZE,
            TEST_COLLECTION_PAGE_INDEX,
            "tag-value",
            TEST_COLLECTION_SORT_DIRECTION);

    assertSame(this.collectionEntryList, result);
    final Pageable pageable = this.pageableArgumentCaptor.getValue();
    assertEquals(TEST_COLLECTION_PAGE_SIZE, pageable.getPageSize());
    assertEquals(TEST_COLLECTION_PAGE_INDEX, pageable.getPageNumber());
    assertTrue(pageable.getSort().getOrderFor("id.tagValue").isAscending());
    verify(this.comicRepository).loadCollectionEntries(TEST_TAG_TYPE, pageable);
  }

  @Test
  void loadCollectionEntries_comicCountSort() {
    this.collectionEntryList.add(this.collectionEntry);
    when(this.comicRepository.loadCollectionEntries(
            eq(TEST_TAG_TYPE), this.pageableArgumentCaptor.capture()))
        .thenReturn(this.collectionEntryList);

    final List<CollectionEntry> result =
        this.service.loadCollectionEntries(
            TEST_TAG_TYPE,
            "",
            TEST_COLLECTION_PAGE_SIZE,
            TEST_COLLECTION_PAGE_INDEX,
            "comic-count",
            TEST_COLLECTION_SORT_DIRECTION);

    assertSame(this.collectionEntryList, result);
    final Pageable pageable = this.pageableArgumentCaptor.getValue();
    assertTrue(pageable.getSort().getOrderFor("comicCount").isAscending());
    verify(this.comicRepository).loadCollectionEntries(TEST_TAG_TYPE, pageable);
  }

  @Test
  void loadCollectionEntries_withFiltering() {
    this.collectionEntryList.add(this.collectionEntry);
    when(this.comicRepository.loadCollectionEntriesWithFiltering(
            eq(TEST_TAG_TYPE),
            eq("%" + TEST_FILTER_TEXT + "%"),
            this.pageableArgumentCaptor.capture()))
        .thenReturn(this.collectionEntryList);

    final List<CollectionEntry> result =
        this.service.loadCollectionEntries(
            TEST_TAG_TYPE,
            TEST_FILTER_TEXT,
            TEST_COLLECTION_PAGE_SIZE,
            TEST_COLLECTION_PAGE_INDEX,
            "tag-value",
            TEST_COLLECTION_SORT_DIRECTION);

    assertSame(this.collectionEntryList, result);
    final Pageable pageable = this.pageableArgumentCaptor.getValue();
    assertEquals(TEST_COLLECTION_PAGE_SIZE, pageable.getPageSize());
    assertEquals(TEST_COLLECTION_PAGE_INDEX, pageable.getPageNumber());
    assertTrue(pageable.getSort().getOrderFor("id.tagValue").isAscending());
    verify(this.comicRepository)
        .loadCollectionEntriesWithFiltering(TEST_TAG_TYPE, "%" + TEST_FILTER_TEXT + "%", pageable);
  }

  @Test
  void loadCollectionEntries_withFilteringAndComicCountSort() {
    this.collectionEntryList.add(this.collectionEntry);
    when(this.comicRepository.loadCollectionEntriesWithFiltering(
            eq(TEST_TAG_TYPE),
            eq("%" + TEST_FILTER_TEXT + "%"),
            this.pageableArgumentCaptor.capture()))
        .thenReturn(this.collectionEntryList);

    this.service.loadCollectionEntries(
        TEST_TAG_TYPE,
        TEST_FILTER_TEXT,
        TEST_COLLECTION_PAGE_SIZE,
        TEST_COLLECTION_PAGE_INDEX,
        "comic-count",
        TEST_COLLECTION_SORT_DIRECTION);

    final Pageable pageable = this.pageableArgumentCaptor.getValue();
    assertTrue(pageable.getSort().getOrderFor("comicCount").isAscending());
    verify(this.comicRepository)
        .loadCollectionEntriesWithFiltering(TEST_TAG_TYPE, "%" + TEST_FILTER_TEXT + "%", pageable);
  }

  @Test
  void loadCollectionTotalEntries_withoutFiltering() {
    when(this.comicRepository.getFilterCount(TEST_TAG_TYPE)).thenReturn(TEST_TOTAL_COMIC_COUNT);

    final long result = this.service.loadCollectionTotalEntries(TEST_TAG_TYPE, "");

    assertEquals(TEST_TOTAL_COMIC_COUNT, result);
    verify(this.comicRepository).getFilterCount(TEST_TAG_TYPE);
    verify(this.comicRepository, never())
        .getFilterCountWithFiltering(any(ComicTagType.class), anyString());
  }

  @Test
  void loadCollectionTotalEntries_withFiltering() {
    when(this.comicRepository.getFilterCountWithFiltering(
            TEST_TAG_TYPE, "%" + TEST_FILTER_TEXT + "%"))
        .thenReturn(TEST_TOTAL_COMIC_COUNT);

    final long result = this.service.loadCollectionTotalEntries(TEST_TAG_TYPE, TEST_FILTER_TEXT);

    assertEquals(TEST_TOTAL_COMIC_COUNT, result);
    verify(this.comicRepository)
        .getFilterCountWithFiltering(TEST_TAG_TYPE, "%" + TEST_FILTER_TEXT + "%");
    verify(this.comicRepository, never()).getFilterCount(any(ComicTagType.class));
  }

  // Metadata and batch processing

  @Test
  void prepareForMetadataUpdate() {
    this.service.prepareForMetadataUpdate(this.comicIdSet);

    verify(this.comicRepository).prepareForMetadataUpdate(this.comicIdSet);
  }

  @Test
  void getBatchScrapingCount() {
    when(this.comicRepository.getBatchScrapingCount()).thenReturn(TEST_TOTAL_COMIC_COUNT);

    final long result = this.service.getBatchScrapingCount();

    assertEquals(TEST_TOTAL_COMIC_COUNT, result);
    verify(this.comicRepository).getBatchScrapingCount();
  }

  @Test
  void findBatchScrapingComics() {
    when(this.comicRepository.findBatchScrapingComics(this.pageableArgumentCaptor.capture()))
        .thenReturn(this.comicList);

    final List<Comic> result = this.service.findBatchScrapingComics(TEST_BATCH_SIZE);

    assertSame(this.comicList, result);
    final Pageable pageable = this.pageableArgumentCaptor.getValue();
    assertEquals(0, pageable.getPageNumber());
    assertEquals(TEST_BATCH_SIZE, pageable.getPageSize());
    verify(this.comicRepository).findBatchScrapingComics(pageable);
  }

  @Test
  void findComicsWithCreateMetadataFlagSet() {
    when(this.comicRepository.findUnprocessedComicsWithCreateMetadataFlagSet(
            this.pageableArgumentCaptor.capture()))
        .thenReturn(this.comicList);

    final List<Comic> result = this.service.findComicsWithCreateMetadataFlagSet(TEST_BATCH_SIZE);

    assertSame(this.comicList, result);
    final Pageable pageable = this.pageableArgumentCaptor.getValue();
    assertEquals(0, pageable.getPageNumber());
    assertEquals(TEST_BATCH_SIZE, pageable.getPageSize());
    verify(this.comicRepository).findUnprocessedComicsWithCreateMetadataFlagSet(pageable);
  }

  @Test
  void findComicsWithMetadataToUpdate() {
    when(this.comicRepository.findComicsWithMetadataToUpdate(this.pageableArgumentCaptor.capture()))
        .thenReturn(this.comicList);

    final List<Comic> result = this.service.findComicsWithMetadataToUpdate(TEST_BATCH_SIZE);

    assertSame(this.comicList, result);
    final Pageable pageable = this.pageableArgumentCaptor.getValue();
    assertEquals(0, pageable.getPageNumber());
    assertEquals(TEST_BATCH_SIZE, pageable.getPageSize());
    verify(this.comicRepository).findComicsWithMetadataToUpdate(pageable);
  }

  @Test
  void findComicsWithUnhashedPages() {
    when(this.comicRepository.findComicsWithUnhashedPages(this.pageableArgumentCaptor.capture()))
        .thenReturn(this.comicList);

    final List<Comic> result = this.service.findComicsWithUnhashedPages(TEST_BATCH_SIZE);

    assertSame(this.comicList, result);
    final Pageable pageable = this.pageableArgumentCaptor.getValue();
    assertEquals(0, pageable.getPageNumber());
    assertEquals(TEST_BATCH_SIZE, pageable.getPageSize());
    verify(this.comicRepository).findComicsWithUnhashedPages(pageable);
  }

  @Test
  void getSeriesCountForPublisher() {
    when(this.comicRepository.getSeriesCountForPublisher(TEST_PUBLISHER))
        .thenReturn(TEST_TOTAL_COMIC_COUNT);

    final long result = this.service.getSeriesCountForPublisher(TEST_PUBLISHER);

    assertEquals(TEST_TOTAL_COMIC_COUNT, result);
    verify(this.comicRepository).getSeriesCountForPublisher(TEST_PUBLISHER);
  }

  @Test
  void getComicsToBeRecreated() {
    when(this.comicRepository.getComicsToBeRecreated(this.pageableArgumentCaptor.capture()))
        .thenReturn(this.comicList);

    final List<Comic> result = this.service.getComicsToBeRecreated(TEST_BATCH_SIZE);

    assertSame(this.comicList, result);
    final Pageable pageable = this.pageableArgumentCaptor.getValue();
    assertEquals(0, pageable.getPageNumber());
    assertEquals(TEST_BATCH_SIZE, pageable.getPageSize());
    verify(this.comicRepository).getComicsToBeRecreated(pageable);
  }

  @Test
  void findComicsForBatchMetadataUpdate() {
    when(this.comicRepository.findComicsForBatchMetadataUpdate(
            this.pageableArgumentCaptor.capture()))
        .thenReturn(this.comicList);

    final List<Comic> result = this.service.findComicsForBatchMetadataUpdate(TEST_BATCH_SIZE);

    assertSame(this.comicList, result);
    final Pageable pageable = this.pageableArgumentCaptor.getValue();
    assertEquals(0, pageable.getPageNumber());
    assertEquals(TEST_BATCH_SIZE, pageable.getPageSize());
    verify(this.comicRepository).findComicsForBatchMetadataUpdate(pageable);
  }

  @Test
  void findComicsWithContentToLoad() {
    when(this.comicRepository.findComicsWithContentToLoad(this.pageableArgumentCaptor.capture()))
        .thenReturn(this.comicList);

    final List<Comic> result = this.service.findComicsWithContentToLoad(TEST_BATCH_SIZE);

    assertSame(this.comicList, result);
    final Pageable pageable = this.pageableArgumentCaptor.getValue();
    assertEquals(0, pageable.getPageNumber());
    assertEquals(TEST_BATCH_SIZE, pageable.getPageSize());
    verify(this.comicRepository).findComicsWithContentToLoad(pageable);
  }

  @Test
  void findComicsWithEditDetails() {
    when(this.comicRepository.findComicsWithEditDetails(this.pageableArgumentCaptor.capture()))
        .thenReturn(this.comicList);

    final List<Comic> result = this.service.findComicsWithEditDetails(TEST_BATCH_SIZE);

    assertSame(this.comicList, result);
    final Pageable pageable = this.pageableArgumentCaptor.getValue();
    assertEquals(0, pageable.getPageNumber());
    assertEquals(TEST_BATCH_SIZE, pageable.getPageSize());
    verify(this.comicRepository).findComicsWithEditDetails(pageable);
  }

  @Test
  void findComicsToBePurged() {
    when(this.comicRepository.findComicsMarkedForPurging(this.pageableArgumentCaptor.capture()))
        .thenReturn(this.comicList);

    final List<Comic> result = this.service.findComicsToBePurged(TEST_BATCH_SIZE);

    assertSame(this.comicList, result);
    final Pageable pageable = this.pageableArgumentCaptor.getValue();
    assertEquals(0, pageable.getPageNumber());
    assertEquals(TEST_BATCH_SIZE, pageable.getPageSize());
    verify(this.comicRepository).findComicsMarkedForPurging(pageable);
  }

  @Test
  void getAllPublishersForStory() {
    final String storyName = "The story";
    final Set<String> expected = Set.of("Publisher A", "Publisher B");
    when(this.comicRepository.findDistinctPublishersForStory(storyName)).thenReturn(expected);

    final Set<String> result = this.service.getAllPublishersForStory(storyName);

    assertSame(expected, result);
    verify(this.comicRepository).findDistinctPublishersForStory(storyName);
  }

  // Remote library state

  @Test
  void getPublishersState() {
    final List<RemoteLibrarySegmentState> expected = List.of(mock(RemoteLibrarySegmentState.class));
    when(this.comicRepository.getPublishersState()).thenReturn(expected);

    final List<RemoteLibrarySegmentState> result = this.service.getPublishersState();

    assertSame(expected, result);
    verify(this.comicRepository).getPublishersState();
  }

  @Test
  void getSeriesState() {
    final List<RemoteLibrarySegmentState> expected = List.of(mock(RemoteLibrarySegmentState.class));
    when(this.comicRepository.getSeriesState()).thenReturn(expected);

    final List<RemoteLibrarySegmentState> result = this.service.getSeriesState();

    assertSame(expected, result);
    verify(this.comicRepository).getSeriesState();
  }

  @Test
  void getCharactersState() {
    final List<RemoteLibrarySegmentState> expected = List.of(mock(RemoteLibrarySegmentState.class));
    when(this.comicRepository.getCharactersState()).thenReturn(expected);

    final List<RemoteLibrarySegmentState> result = this.service.getCharactersState();

    assertSame(expected, result);
    verify(this.comicRepository).getCharactersState();
  }

  @Test
  void getTeamsState() {
    final List<RemoteLibrarySegmentState> expected = List.of(mock(RemoteLibrarySegmentState.class));
    when(this.comicRepository.getTeamsState()).thenReturn(expected);

    final List<RemoteLibrarySegmentState> result = this.service.getTeamsState();

    assertSame(expected, result);
    verify(this.comicRepository).getTeamsState();
  }

  @Test
  void getLocationsState() {
    final List<RemoteLibrarySegmentState> expected = List.of(mock(RemoteLibrarySegmentState.class));
    when(this.comicRepository.getLocationsState()).thenReturn(expected);

    final List<RemoteLibrarySegmentState> result = this.service.getLocationsState();

    assertSame(expected, result);
    verify(this.comicRepository).getLocationsState();
  }

  @Test
  void getStoriesState() {
    final List<RemoteLibrarySegmentState> expected = List.of(mock(RemoteLibrarySegmentState.class));
    when(this.comicRepository.getStoriesState()).thenReturn(expected);

    final List<RemoteLibrarySegmentState> result = this.service.getStoriesState();

    assertSame(expected, result);
    verify(this.comicRepository).getStoriesState();
  }

  @Test
  void getComicsState() {
    final List<RemoteLibrarySegmentState> expected = List.of(mock(RemoteLibrarySegmentState.class));
    when(this.comicRepository.getComicsState()).thenReturn(expected);

    final List<RemoteLibrarySegmentState> result = this.service.getComicsState();

    assertSame(expected, result);
    verify(this.comicRepository).getComicsState();
  }

  @Test
  void getComicArchiveTypes() {
    final List<RemoteLibrarySegmentState> expected = List.of(mock(RemoteLibrarySegmentState.class));
    when(this.comicRepository.getComicArchiveTypes()).thenReturn(expected);

    final List<RemoteLibrarySegmentState> result = this.service.getComicArchiveTypes();

    assertSame(expected, result);
    verify(this.comicRepository).getComicArchiveTypes();
  }

  @Test
  void getByPublisherAndYear() {
    final List<PublisherAndYearSegment> expected = List.of(mock(PublisherAndYearSegment.class));
    when(this.comicRepository.getByPublisherAndYear()).thenReturn(expected);

    final List<PublisherAndYearSegment> result = this.service.getByPublisherAndYear();

    assertSame(expected, result);
    verify(this.comicRepository).getByPublisherAndYear();
  }

  @Test
  void getDeletedComicCount() {
    when(this.comicRepository.findForStateCount(ComicState.DELETED))
        .thenReturn(TEST_TOTAL_COMIC_COUNT);

    final long result = this.service.getDeletedComicCount();

    assertEquals(TEST_TOTAL_COMIC_COUNT, result);
    verify(this.comicRepository).findForStateCount(ComicState.DELETED);
  }

  // Library counts and lookups

  @Test
  void getComicsWithoutContentCount() {
    final int expectedCount = 42;
    when(this.comicRepository.findUnprocessedComicsWithoutContentCount()).thenReturn(expectedCount);

    final long result = this.service.getComicsWithoutContentCount();

    assertEquals(expectedCount, result);
    verify(this.comicRepository).findUnprocessedComicsWithoutContentCount();
  }

  @Test
  void getComicCount() {
    when(this.comicRepository.count()).thenReturn(TEST_TOTAL_COMIC_COUNT);

    final long result = this.service.getComicCount();

    assertEquals(TEST_TOTAL_COMIC_COUNT, result);
    verify(this.comicRepository).count();
  }

  @Test
  void findComicsForBatchMetadataUpdateCount() {
    when(this.comicRepository.findComicsForBatchMetadataUpdateCount())
        .thenReturn(TEST_TOTAL_COMIC_COUNT);

    final long result = this.service.findComicsForBatchMetadataUpdateCount();

    assertEquals(TEST_TOTAL_COMIC_COUNT, result);
    verify(this.comicRepository).findComicsForBatchMetadataUpdateCount();
  }

  @Test
  void getRecreatingCount() {
    when(this.comicRepository.getRecreatingCount()).thenReturn(TEST_TOTAL_COMIC_COUNT);

    final long result = this.service.getRecreatingCount();

    assertEquals(TEST_TOTAL_COMIC_COUNT, result);
    verify(this.comicRepository).getRecreatingCount();
  }

  @Test
  void findComicsToPurgeCount() {
    when(this.comicRepository.findComicsToPurgeCount()).thenReturn(TEST_TOTAL_COMIC_COUNT);

    final long result = this.service.findComicsToPurgeCount();

    assertEquals(TEST_TOTAL_COMIC_COUNT, result);
    verify(this.comicRepository).findComicsToPurgeCount();
  }

  @Test
  void getForPublisherAndSeriesAndVolumeAndIssueNumber() {
    final String issueNumber = "1";
    final List<Comic> expected = List.of(this.comic);

    when(this.comicRepository.getForPublisherAndSeriesAndVolumeAndIssueNumber(
            TEST_PUBLISHER, TEST_SERIES, TEST_VOLUME, issueNumber))
        .thenReturn(expected);

    final List<Comic> result =
        this.service.getForPublisherAndSeriesAndVolumeAndIssueNumber(
            TEST_PUBLISHER, TEST_SERIES, TEST_VOLUME, issueNumber);

    assertSame(expected, result);
    verify(this.comicRepository)
        .getForPublisherAndSeriesAndVolumeAndIssueNumber(
            TEST_PUBLISHER, TEST_SERIES, TEST_VOLUME, issueNumber);
  }

  @Test
  void loadComicsForDuplicateGroup_withCoverDate() {
    final String publisher = "Marvel";
    final String series = "Amazing Spider-Man";
    final String volume = "1";
    final String issueNumber = "1";
    final Date coverDate = new Date();
    final int pageIndex = 0;
    final int pageSize = 10;
    final String sortBy = "issueNumber";
    final String sortDirection = "ASC";
    final List<Comic> expected = List.of(comic);

    when(comicRepository.loadComicsForDuplicateGroupWithCoverDate(
            eq(publisher),
            eq(series),
            eq(volume),
            eq(issueNumber),
            eq(coverDate),
            any(Pageable.class)))
        .thenReturn(expected);

    final List<Comic> result =
        service.loadComicsForDuplicateGroup(
            publisher,
            series,
            volume,
            issueNumber,
            coverDate,
            pageIndex,
            pageSize,
            sortBy,
            sortDirection);

    assertEquals(expected, result);

    verify(comicRepository)
        .loadComicsForDuplicateGroupWithCoverDate(
            eq(publisher),
            eq(series),
            eq(volume),
            eq(issueNumber),
            eq(coverDate),
            any(Pageable.class));
  }

  @Test
  void loadComicsForDuplicateGroup_withNullCoverDate() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            service.loadComicsForDuplicateGroup(
                "Marvel", "Amazing Spider-Man", "1", "1", null, 0, 10, "issueNumber", "ASC"));

    verifyNoInteractions(comicRepository);
  }

  @Test
  void getDuplicateGroupComicCount() {
    final String issueNumber = "1";
    final Date coverDate = new Date();

    when(this.comicRepository.getDuplicateGroupComicCount(
            TEST_PUBLISHER, TEST_SERIES, TEST_VOLUME, issueNumber, coverDate))
        .thenReturn(TEST_TOTAL_COMIC_COUNT);

    final long result =
        this.service.getDuplicateGroupComicCount(
            TEST_PUBLISHER, TEST_SERIES, TEST_VOLUME, issueNumber, coverDate);

    assertEquals(TEST_TOTAL_COMIC_COUNT, result);
    verify(this.comicRepository)
        .getDuplicateGroupComicCount(
            TEST_PUBLISHER, TEST_SERIES, TEST_VOLUME, issueNumber, coverDate);
  }

  @Test
  void getDuplicateGroupComicCount_withNullCoverDate() {
    final String issueNumber = "1";

    assertThrows(
        IllegalArgumentException.class,
        () ->
            this.service.getDuplicateGroupComicCount(
                TEST_PUBLISHER, TEST_SERIES, TEST_VOLUME, issueNumber, null));

    verifyNoInteractions(this.comicRepository);
  }

  @Test
  void loadComicsByFilter() {
    final List<Comic> expected = List.of(this.comic);

    when(this.sortFieldAdaptor.fieldFor(TEST_SORT_FIELD)).thenReturn("addedDate");
    when(this.comicRepository.loadComicsByFilter(
            eq(null),
            eq(null),
            eq(null),
            eq(null),
            eq(null),
            eq(null),
            eq(null),
            eq(null),
            eq(TEST_PUBLISHER),
            eq(null),
            eq(null),
            eq(null),
            this.pageableArgumentCaptor.capture()))
        .thenReturn(expected);

    final List<Comic> result =
        this.service.loadComicsByFilter(
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            TEST_PUBLISHER,
            null,
            null,
            null,
            TEST_COLLECTION_PAGE_INDEX,
            TEST_COLLECTION_PAGE_SIZE,
            TEST_SORT_FIELD,
            TEST_COLLECTION_SORT_DIRECTION);

    assertSame(expected, result);

    final Pageable pageable = this.pageableArgumentCaptor.getValue();
    assertEquals(TEST_COLLECTION_PAGE_INDEX, pageable.getPageNumber());
    assertEquals(TEST_COLLECTION_PAGE_SIZE, pageable.getPageSize());
    final Sort.Order order = pageable.getSort().getOrderFor("addedDate");
    assertNotNull(order);
    assertEquals(Sort.Direction.ASC, order.getDirection());

    verify(this.comicRepository)
        .loadComicsByFilter(
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            TEST_PUBLISHER,
            null,
            null,
            null,
            pageable);
  }

  @Test
  void getComicCountForFilter() {
    when(this.comicRepository.countComicsByFilter(
            null, null, null, null, null, null, null, null, TEST_PUBLISHER, null, null, null))
        .thenReturn(TEST_TOTAL_COMIC_COUNT);

    final long result =
        this.service.getComicCountForFilter(
            null, null, null, null, null, null, null, null, TEST_PUBLISHER, null, null, null);

    assertEquals(TEST_TOTAL_COMIC_COUNT, result);
    verify(this.comicRepository)
        .countComicsByFilter(
            null, null, null, null, null, null, null, null, TEST_PUBLISHER, null, null, null);
  }

  @Test
  void getCoverYearsForFilter() {
    final List<Integer> expected = List.of(2024, 2025, 2026);

    when(this.comicRepository.findCoverYearsByFilter(
            null, null, null, null, null, null, TEST_PUBLISHER, null, null, null))
        .thenReturn(expected);

    final List<Integer> result =
        this.service.getCoverYearsForFilter(
            null, null, null, null, null, null, TEST_PUBLISHER, null, null, null);

    assertSame(expected, result);
    verify(this.comicRepository)
        .findCoverYearsByFilter(
            null, null, null, null, null, null, TEST_PUBLISHER, null, null, null);
  }

  @Test
  void getCoverMonthsForFilter() {
    final List<Integer> expected = List.of(1, 2, 3);

    when(this.comicRepository.findCoverMonthsByFilter(
            null, null, null, null, null, null, TEST_PUBLISHER, null, null, null))
        .thenReturn(expected);

    final List<Integer> result =
        this.service.getCoverMonthsForFilter(
            null, null, null, null, null, null, TEST_PUBLISHER, null, null, null);

    assertSame(expected, result);
    verify(this.comicRepository)
        .findCoverMonthsByFilter(
            null, null, null, null, null, null, TEST_PUBLISHER, null, null, null);
  }

  // State changes and event publication

  @Test
  void markComicsForBatchScraping() {
    this.service.markComicsForBatchScraping(this.comicIdSet);

    verify(this.comicRepository).prepareForBatchScraping(this.comicIdSet);
  }

  @Test
  void prepareForRecreation() {
    this.service.prepareForRecreation(this.comicIdSet, ArchiveType.CBZ);

    verify(this.comicRepository).markForRecreationById(this.comicIdSet, ArchiveType.CBZ);
    verify(this.applicationEventPublisher).publishEvent(RecreateComicFilesEvent.instance);
  }

  @Test
  void prepareForOrganization() {
    this.service.prepareForOrganization(this.comicIdSet);

    verify(this.comicRepository).markForOrganizationById(this.comicIdSet);
    verify(this.applicationEventPublisher).publishEvent(OrganizingLibraryEvent.instance);
  }

  @Test
  void prepareAllForOrganization() {
    this.service.prepareAllForOrganization();

    verify(this.comicRepository).markAllForOrganization();
    verify(this.applicationEventPublisher).publishEvent(OrganizingLibraryEvent.instance);
  }

  @Test
  void prepareComicsForDeleting() {
    this.service.prepareComicsForDeleting();

    verify(this.comicRepository).prepareComicsForDeleting();
  }

  // Comic state transitions

  @Test
  void updateMultipleComics() throws ComicException {
    final Set<Long> ids = Set.of(TEST_COMIC_ID);
    when(this.comicRepository.findByComicId(TEST_COMIC_ID)).thenReturn(Optional.of(this.comic));

    this.service.updateMultipleComics(ids);

    verify(this.comicRepository).findByComicId(TEST_COMIC_ID);
    verify(this.comicStateAdaptor).fireEvent(this.comic, ComicEvent.prepareComicsForBatchEditing);
  }

  @Test
  void updateMultipleComics_invalidId() {
    when(this.comicRepository.findByComicId(TEST_COMIC_ID)).thenReturn(Optional.empty());

    final ComicException exception =
        assertThrows(
            ComicException.class, () -> this.service.updateMultipleComics(Set.of(TEST_COMIC_ID)));

    assertEquals("No such comic: id=10000", exception.getMessage());
    verifyNoInteractions(this.comicStateAdaptor);
  }

  @Test
  void prepareForRescan() throws ComicException {
    final Set<Long> ids = Set.of(TEST_COMIC_ID);
    when(this.comicRepository.findByComicId(TEST_COMIC_ID)).thenReturn(Optional.of(this.comic));

    this.service.prepareForRescan(ids);

    verify(this.comicRepository).findByComicId(TEST_COMIC_ID);
    verify(this.comicStateAdaptor).fireEvent(this.comic, ComicEvent.rescanComicFile);
  }

  @Test
  void prepareForRescan_invalidId() {
    when(this.comicRepository.findByComicId(TEST_COMIC_ID)).thenReturn(Optional.empty());

    final ComicException exception =
        assertThrows(
            ComicException.class, () -> this.service.prepareForRescan(Set.of(TEST_COMIC_ID)));

    assertEquals("No such comic: id=10000", exception.getMessage());
    verifyNoInteractions(this.comicStateAdaptor);
  }

  @Test
  void markComicAsFound_caseSensitive() {
    when(this.comicFileAdaptor.standardizeFilename(TEST_COMIC_FILENAME))
        .thenReturn(TEST_STANDARDIZED_FILENAME);
    when(this.comicFileAdaptor.isCaseSensitiveFilenames()).thenReturn(true);
    when(this.comicRepository.findByFilename(TEST_STANDARDIZED_FILENAME)).thenReturn(this.comic);

    this.service.markComicAsFound(TEST_COMIC_FILENAME);

    verify(this.comicRepository).findByFilename(TEST_STANDARDIZED_FILENAME);
    verify(this.comicStateAdaptor).fireEvent(this.comic, ComicEvent.comicFileFound);
  }

  @Test
  void markComicAsFound_caseInsensitive() {
    when(this.comicFileAdaptor.standardizeFilename(TEST_COMIC_FILENAME))
        .thenReturn(TEST_STANDARDIZED_FILENAME);
    when(this.comicFileAdaptor.isCaseSensitiveFilenames()).thenReturn(false);
    when(this.comicRepository.findByFilenameCaseInsensitive(TEST_STANDARDIZED_FILENAME))
        .thenReturn(this.comic);

    this.service.markComicAsFound(TEST_COMIC_FILENAME);

    verify(this.comicRepository).findByFilenameCaseInsensitive(TEST_STANDARDIZED_FILENAME);
    verify(this.comicStateAdaptor).fireEvent(this.comic, ComicEvent.comicFileFound);
  }

  @Test
  void markComicAsFound_caseSensitive_noRecordFound() {
    when(this.comicFileAdaptor.standardizeFilename(TEST_COMIC_FILENAME))
        .thenReturn(TEST_STANDARDIZED_FILENAME);
    when(this.comicFileAdaptor.isCaseSensitiveFilenames()).thenReturn(true);
    when(this.comicRepository.findByFilename(TEST_STANDARDIZED_FILENAME)).thenReturn(null);

    this.service.markComicAsFound(TEST_COMIC_FILENAME);

    verify(this.comicRepository).findByFilename(TEST_STANDARDIZED_FILENAME);
    verifyNoInteractions(this.comicStateAdaptor);
  }

  @Test
  void markComicAsFound_caseInsensitive_noRecordFound() {
    when(this.comicFileAdaptor.standardizeFilename(TEST_COMIC_FILENAME))
        .thenReturn(TEST_STANDARDIZED_FILENAME);
    when(this.comicFileAdaptor.isCaseSensitiveFilenames()).thenReturn(false);
    when(this.comicRepository.findByFilenameCaseInsensitive(TEST_STANDARDIZED_FILENAME))
        .thenReturn(null);

    this.service.markComicAsFound(TEST_COMIC_FILENAME);

    verify(this.comicRepository).findByFilenameCaseInsensitive(TEST_STANDARDIZED_FILENAME);
    verifyNoInteractions(this.comicStateAdaptor);
  }

  @Test
  void markComicAsMissing_caseSensitive() {
    when(this.comicFileAdaptor.standardizeFilename(TEST_COMIC_FILENAME))
        .thenReturn(TEST_STANDARDIZED_FILENAME);
    when(this.comicFileAdaptor.isCaseSensitiveFilenames()).thenReturn(true);
    when(this.comicRepository.findByFilename(TEST_STANDARDIZED_FILENAME)).thenReturn(this.comic);

    this.service.markComicAsMissing(TEST_COMIC_FILENAME);

    verify(this.comicRepository).findByFilename(TEST_STANDARDIZED_FILENAME);
    verify(this.comicStateAdaptor).fireEvent(this.comic, ComicEvent.comicFileMissing);
  }

  @Test
  void markComicAsMissing_caseInsensitive() {
    when(this.comicFileAdaptor.standardizeFilename(TEST_COMIC_FILENAME))
        .thenReturn(TEST_STANDARDIZED_FILENAME);
    when(this.comicFileAdaptor.isCaseSensitiveFilenames()).thenReturn(false);
    when(this.comicRepository.findByFilenameCaseInsensitive(TEST_STANDARDIZED_FILENAME))
        .thenReturn(this.comic);

    this.service.markComicAsMissing(TEST_COMIC_FILENAME);

    verify(this.comicRepository).findByFilenameCaseInsensitive(TEST_STANDARDIZED_FILENAME);
    verify(this.comicStateAdaptor).fireEvent(this.comic, ComicEvent.comicFileMissing);
  }

  @Test
  void markComicAsMissing_caseSensitive_noRecordFound() {
    when(this.comicFileAdaptor.standardizeFilename(TEST_COMIC_FILENAME))
        .thenReturn(TEST_STANDARDIZED_FILENAME);
    when(this.comicFileAdaptor.isCaseSensitiveFilenames()).thenReturn(true);
    when(this.comicRepository.findByFilename(TEST_STANDARDIZED_FILENAME)).thenReturn(null);

    this.service.markComicAsMissing(TEST_COMIC_FILENAME);

    verify(this.comicRepository).findByFilename(TEST_STANDARDIZED_FILENAME);
    verifyNoInteractions(this.comicStateAdaptor);
  }

  @Test
  void markComicAsMissing_caseInsensitive_noRecordFound() {
    when(this.comicFileAdaptor.standardizeFilename(TEST_COMIC_FILENAME))
        .thenReturn(TEST_STANDARDIZED_FILENAME);
    when(this.comicFileAdaptor.isCaseSensitiveFilenames()).thenReturn(false);
    when(this.comicRepository.findByFilenameCaseInsensitive(TEST_STANDARDIZED_FILENAME))
        .thenReturn(null);

    this.service.markComicAsMissing(TEST_COMIC_FILENAME);

    verify(this.comicRepository).findByFilenameCaseInsensitive(TEST_STANDARDIZED_FILENAME);
    verifyNoInteractions(this.comicStateAdaptor);
  }

  @Test
  void markComicsForBatchMetadataUpdate() throws ComicException {
    final Set<Long> ids = Set.of(TEST_COMIC_ID);
    when(this.comicRepository.findByComicId(TEST_COMIC_ID)).thenReturn(Optional.of(this.comic));

    this.service.markComicsForBatchMetadataUpdate(ids);

    verify(this.comicRepository).findByComicId(TEST_COMIC_ID);
    verify(this.comicRepository).save(this.comic);
    verify(this.applicationEventPublisher).publishEvent(UpdateMetadataEvent.instance);
    assertTrue(this.comic.isBatchUpdatingMetadata());
  }

  @Test
  void markComicsForBatchMetadataUpdate_invalidId() {
    when(this.comicRepository.findByComicId(TEST_COMIC_ID)).thenReturn(Optional.empty());

    final ComicException exception =
        assertThrows(
            ComicException.class,
            () -> this.service.markComicsForBatchMetadataUpdate(Set.of(TEST_COMIC_ID)));

    assertEquals("No such comic: id=10000", exception.getMessage());
    verify(this.comicRepository, never()).save(any());
    verifyNoInteractions(this.applicationEventPublisher);
  }

  // Publisher detail

  @Test
  void getPublisherDetail_unsorted() {
    final List<SeriesDetail> expected = List.of();

    when(this.comicRepository.getAllSeriesAndVolumesForPublisher(
            eq(TEST_PUBLISHER), this.pageableArgumentCaptor.capture()))
        .thenReturn(expected);

    final List<SeriesDetail> result =
        this.service.getPublisherDetail(TEST_PUBLISHER, 3, 10, null, null);

    assertSame(expected, result);

    final Pageable pageable = this.pageableArgumentCaptor.getValue();
    assertEquals(3, pageable.getPageNumber());
    assertEquals(10, pageable.getPageSize());
    assertFalse(pageable.getSort().isSorted());
  }

  @Test
  void getPublisherDetail_ascendingNameSort() {
    final List<SeriesDetail> expected = List.of();

    when(this.comicRepository.getAllSeriesAndVolumesForPublisher(
            eq(TEST_PUBLISHER), this.pageableArgumentCaptor.capture()))
        .thenReturn(expected);

    final List<SeriesDetail> result =
        this.service.getPublisherDetail(TEST_PUBLISHER, 3, 10, "series-name", "asc");

    assertSame(expected, result);

    final Pageable pageable = this.pageableArgumentCaptor.getValue();
    final Sort.Order order = pageable.getSort().getOrderFor("id.series");
    assertNotNull(order);
    assertEquals(Sort.Direction.ASC, order.getDirection());
  }

  @Test
  void getPublisherDetail_descendingNameSort() {
    final List<SeriesDetail> expected = List.of();

    when(this.comicRepository.getAllSeriesAndVolumesForPublisher(
            eq(TEST_PUBLISHER), this.pageableArgumentCaptor.capture()))
        .thenReturn(expected);

    final List<SeriesDetail> result =
        this.service.getPublisherDetail(TEST_PUBLISHER, 3, 10, "series-name", "desc");

    assertSame(expected, result);

    final Pageable pageable = this.pageableArgumentCaptor.getValue();
    final Sort.Order order = pageable.getSort().getOrderFor("id.series");
    assertNotNull(order);
    assertEquals(Sort.Direction.DESC, order.getDirection());
  }

  @Test
  void getPublisherDetail_ascendingVolumeSort() {
    final List<SeriesDetail> expected = List.of();

    when(this.comicRepository.getAllSeriesAndVolumesForPublisher(
            eq(TEST_PUBLISHER), this.pageableArgumentCaptor.capture()))
        .thenReturn(expected);

    final List<SeriesDetail> result =
        this.service.getPublisherDetail(TEST_PUBLISHER, 3, 10, "series-volume", "asc");

    assertSame(expected, result);

    final Pageable pageable = this.pageableArgumentCaptor.getValue();
    final Sort.Order order = pageable.getSort().getOrderFor("id.volume");
    assertNotNull(order);
    assertEquals(Sort.Direction.ASC, order.getDirection());
  }

  @Test
  void getPublisherDetail_descendingVolumeSort() {
    final List<SeriesDetail> expected = List.of();

    when(this.comicRepository.getAllSeriesAndVolumesForPublisher(
            eq(TEST_PUBLISHER), this.pageableArgumentCaptor.capture()))
        .thenReturn(expected);

    final List<SeriesDetail> result =
        this.service.getPublisherDetail(TEST_PUBLISHER, 3, 10, "series-volume", "desc");

    assertSame(expected, result);

    final Pageable pageable = this.pageableArgumentCaptor.getValue();
    final Sort.Order order = pageable.getSort().getOrderFor("id.volume");
    assertNotNull(order);
    assertEquals(Sort.Direction.DESC, order.getDirection());
  }

  // Counts and missing-file information

  @Test
  void getUnscrapedComicCount() {
    when(this.comicRepository.getUnscrapedComicCount()).thenReturn(TEST_TOTAL_COMIC_COUNT);

    final long result = this.service.getUnscrapedComicCount();

    assertEquals(TEST_TOTAL_COMIC_COUNT, result);
    verify(this.comicRepository).getUnscrapedComicCount();
  }

  @Test
  void getUnprocessedComicCount() {
    when(this.comicRepository.getUnprocessedComicCount()).thenReturn(TEST_TOTAL_COMIC_COUNT);

    final long result = this.service.getUnprocessedComicCount();

    assertEquals(TEST_TOTAL_COMIC_COUNT, result);
    verify(this.comicRepository).getUnprocessedComicCount();
  }

  @Test
  void getUpdateMetadataCount() {
    when(this.comicRepository.getUpdateMetadataCount()).thenReturn(TEST_TOTAL_COMIC_COUNT);

    final long result = this.service.getUpdateMetadataCount();

    assertEquals(TEST_TOTAL_COMIC_COUNT, result);
    verify(this.comicRepository).getUpdateMetadataCount();
  }

  @Test
  void getAllComicsByMissingFlag_missing() {
    final Set<String> expected = Set.of(TEST_COMIC_FILENAME);
    when(this.comicRepository.getAllComicsByMissingFlag(true)).thenReturn(expected);

    final Set<String> result = this.service.getAllComicsByMissingFlag(true);

    assertSame(expected, result);
    verify(this.comicRepository).getAllComicsByMissingFlag(true);
  }

  @Test
  void hasComicsWithUnhashedPages() {
    when(this.comicRepository.findComicsWithUnhashedPagesCount()).thenReturn(1L);

    assertTrue(this.service.hasComicsWithUnhashedPages());

    verify(this.comicRepository).findComicsWithUnhashedPagesCount();
  }

  @Test
  void hasComicsWithUnhashedPages_noneFound() {
    when(this.comicRepository.findComicsWithUnhashedPagesCount()).thenReturn(0L);

    assertFalse(this.service.hasComicsWithUnhashedPages());

    verify(this.comicRepository).findComicsWithUnhashedPagesCount();
  }

  @Test
  void findComicsWithUnhashedPagesCount() {
    when(this.comicRepository.findComicsWithUnhashedPagesCount())
        .thenReturn(TEST_TOTAL_COMIC_COUNT);

    final long result = this.service.findComicsWithUnhashedPagesCount();

    assertEquals(TEST_TOTAL_COMIC_COUNT, result);
    verify(this.comicRepository).findComicsWithUnhashedPagesCount();
  }

  @Test
  void getForPublisherAndSeriesAndVolumeAndIssueNumber_notFound() {
    final String issueNumber = "1";

    when(this.comicRepository.getForPublisherAndSeriesAndVolumeAndIssueNumber(
            TEST_PUBLISHER, TEST_SERIES, TEST_VOLUME, issueNumber))
        .thenReturn(Collections.emptyList());

    final List<Comic> result =
        this.service.getForPublisherAndSeriesAndVolumeAndIssueNumber(
            TEST_PUBLISHER, TEST_SERIES, TEST_VOLUME, issueNumber);

    assertNotNull(result);
    assertTrue(result.isEmpty());
    verify(this.comicRepository)
        .getForPublisherAndSeriesAndVolumeAndIssueNumber(
            TEST_PUBLISHER, TEST_SERIES, TEST_VOLUME, issueNumber);
  }

  @Test
  void getAllComicsByMissingFlag_notMissing() {
    final Set<String> expected = Set.of(TEST_COMIC_FILENAME);
    when(this.comicRepository.getAllComicsByMissingFlag(false)).thenReturn(expected);

    final Set<String> result = this.service.getAllComicsByMissingFlag(false);

    assertSame(expected, result);
    verify(this.comicRepository).getAllComicsByMissingFlag(false);
  }
}

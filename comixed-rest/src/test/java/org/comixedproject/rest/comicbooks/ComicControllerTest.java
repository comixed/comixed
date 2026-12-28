/*
 * ComiXed - A digital comic book library management application.
 * Copyright (C) 2018, The ComiXed Project.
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

package org.comixedproject.rest.comicbooks;

import static org.comixedproject.rest.comicbooks.ComicController.MISSING_COMIC_COVER_FILENAME;
import static org.comixedproject.rest.comicbooks.ComicSelectionController.LIBRARY_SELECTIONS;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import jakarta.servlet.http.HttpSession;
import java.security.Principal;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import org.comixedproject.model.archives.ArchiveType;
import org.comixedproject.model.comicbooks.Comic;
import org.comixedproject.model.comicbooks.ComicDataSet;
import org.comixedproject.model.comicbooks.ComicState;
import org.comixedproject.model.comicbooks.ComicTagType;
import org.comixedproject.model.comicbooks.ComicType;
import org.comixedproject.model.lists.ReadingList;
import org.comixedproject.model.net.DownloadDocument;
import org.comixedproject.model.net.comicbooks.PageOrderEntry;
import org.comixedproject.model.net.comicbooks.SavePageOrderRequest;
import org.comixedproject.model.net.comicbooks.UpdateComicRequest;
import org.comixedproject.model.net.library.LoadComicForListRequest;
import org.comixedproject.model.net.library.LoadComicsByFilterRequest;
import org.comixedproject.model.net.library.LoadComicsByReadStateRequest;
import org.comixedproject.model.net.library.LoadComicsByTagTypeAndValueRequest;
import org.comixedproject.model.net.library.LoadComicsResponse;
import org.comixedproject.model.net.library.LoadSelectedComicsRequest;
import org.comixedproject.model.user.ComiXedUser;
import org.comixedproject.service.comicbooks.ComicDataService;
import org.comixedproject.service.comicbooks.ComicException;
import org.comixedproject.service.comicbooks.ComicSelectionException;
import org.comixedproject.service.comicbooks.ComicSelectionService;
import org.comixedproject.service.comicbooks.ComicService;
import org.comixedproject.service.comicpages.ComicPageException;
import org.comixedproject.service.comicpages.PageCacheService;
import org.comixedproject.service.lists.ReadingListException;
import org.comixedproject.service.lists.ReadingListService;
import org.comixedproject.service.user.ComiXedUserException;
import org.comixedproject.service.user.UserService;
import org.comixedproject.state.comicbooks.ComicStateAdaptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.ResponseEntity;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ComicControllerTest {
  private static final long TEST_COMIC_ID = 129;
  private static final Object TEST_ENCODED_SELECTIONS = "The encoded selection ids";
  private static final String TEST_REENCODED_SELECTIONS = "The re-encoded selection ids";
  private static final String TEST_EMAIL = "user@comixedproject.org";
  private static final ComicType TEST_COMIC_TYPE = ComicType.TRADEPAPERBACK;
  private static final String TEST_PUBLISHER = "The Publisher";
  private static final String TEST_SERIES = "The Series";
  private static final String TEST_VOLUME = "2025";
  private static final String TEST_ISSUE_NUMBER = "20";
  private static final String TEST_IMPRINT = "The Imprint";
  private static final String TEST_SORTABLE_NAME = "The Sortable Name";
  private static final String TEST_TITLE = "The Title";
  private static final Date TEST_COVER_DATE = new Date();
  private static final Date TEST_STORE_DATE = new Date();

  private static final Integer TEST_PAGE_SIZE = 25;
  private static final Integer TEST_PAGE_INDEX = 3;
  private static final Integer TEST_COVER_YEAR = 2025;
  private static final Integer TEST_COVER_MONTH = 3;
  private static final ArchiveType TEST_ARCHIVE_TYPE = ArchiveType.CBZ;
  private static final ComicType TEST_FILTER_COMIC_TYPE = ComicType.MANGA;
  private static final ComicState TEST_COMIC_STATE = ComicState.STABLE;
  private static final Boolean TEST_UNSCRAPED_STATE = ThreadLocalRandom.current().nextBoolean();
  private static final Boolean TEST_MISSING_STATE = ThreadLocalRandom.current().nextBoolean();
  private static final String TEST_SEARCH_TEXT = "The search text";
  private static final Integer TEST_PAGE_COUNT = 5;
  private static final String TEST_SORT_BY = "series";
  private static final String TEST_SORT_DIRECTION = "asc";
  private static final long TEST_FILTERED_COUNT = 3237L;
  private static final long TEST_COMIC_COUNT = 32567L;
  private static final int TEST_SELECTED_SIZE = 9237;
  private static final ComicTagType TEST_TAG_TYPE =
      ComicTagType.values()[ThreadLocalRandom.current().nextInt(ComicTagType.values().length)];
  private static final String TEST_TAG_VALUE = "tag.value";
  private static final String TEST_READER_EMAIL = "reader@comixedproject.org";
  private static final int TEST_READ_COMIC_COUNT = 275;
  private static final long TEST_READING_LIST_ID = 293L;

  private static final ComicController.TagTypeAndValue TEST_TAG_VALUE_AND_TYPE_KEY =
      new ComicController.TagTypeAndValue(
          TEST_TAG_TYPE,
          TEST_TAG_VALUE,
          TEST_PAGE_SIZE,
          TEST_PAGE_INDEX,
          TEST_SORT_BY,
          TEST_SORT_DIRECTION);

  @InjectMocks private ComicController controller;

  @Mock private ComicDataService comicDataService;
  @Mock private PageCacheService pageCacheService;
  @Mock private ComicSelectionService comicSelectionService;
  @Mock private ComicService comicService;
  @Mock private UserService userService;
  @Mock private ReadingListService readingListService;
  @Mock private ComicStateAdaptor comicStateAdaptor;

  @Mock private List<PageOrderEntry> pageOrderEntryList;
  @Mock private HttpSession httpSession;
  @Mock private Principal principal;
  @Mock private DownloadDocument comicContent;
  @Mock private ResponseEntity<byte[]> responseEntity;
  @Mock private ComicDataSet comicData;

  @Mock private LoadComicsByFilterRequest filteredRequest;
  @Mock private List<Comic> comicList;
  @Mock private List<Integer> coverYears;
  @Mock private List<Integer> coverMonths;
  @Mock private LoadSelectedComicsRequest selectedRequest;
  @Mock private Set<Long> selectedIdList;
  @Mock private ComiXedUser user;
  @Mock private Set<Long> comicsRead;
  @Mock private LoadComicsResponse loadComicsResponse;
  @Mock private Comic comic;
  @Mock private ReadingList readingList;

  private Set<Long> selectedComicIds = new HashSet<>();

  @BeforeEach
  void setUp() throws Exception {
    when(filteredRequest.getSize()).thenReturn(TEST_PAGE_SIZE);
    when(filteredRequest.getIndex()).thenReturn(TEST_PAGE_INDEX);
    when(filteredRequest.getCoverYear()).thenReturn(TEST_COVER_YEAR);
    when(filteredRequest.getCoverMonth()).thenReturn(TEST_COVER_MONTH);
    when(filteredRequest.getArchiveType()).thenReturn(TEST_ARCHIVE_TYPE);
    when(filteredRequest.getComicType()).thenReturn(TEST_FILTER_COMIC_TYPE);
    when(filteredRequest.getComicState()).thenReturn(TEST_COMIC_STATE);
    when(filteredRequest.getUnscrapedState()).thenReturn(TEST_UNSCRAPED_STATE);
    when(filteredRequest.getMissing()).thenReturn(TEST_MISSING_STATE);
    when(filteredRequest.getSearchText()).thenReturn(TEST_SEARCH_TEXT);
    when(filteredRequest.getPublisher()).thenReturn(TEST_PUBLISHER);
    when(filteredRequest.getSeries()).thenReturn(TEST_SERIES);
    when(filteredRequest.getVolume()).thenReturn(TEST_VOLUME);
    when(filteredRequest.getPageCount()).thenReturn(TEST_PAGE_COUNT);
    when(filteredRequest.getSortBy()).thenReturn(TEST_SORT_BY);
    when(filteredRequest.getSortDirection()).thenReturn(TEST_SORT_DIRECTION);

    when(selectedRequest.getSize()).thenReturn(TEST_PAGE_SIZE);
    when(selectedRequest.getIndex()).thenReturn(TEST_PAGE_INDEX);
    when(selectedRequest.getSortBy()).thenReturn(TEST_SORT_BY);
    when(selectedRequest.getSortDirection()).thenReturn(TEST_SORT_DIRECTION);

    when(httpSession.getAttribute(LIBRARY_SELECTIONS)).thenReturn(TEST_ENCODED_SELECTIONS);
    when(comicSelectionService.decodeSelections(any())).thenReturn(selectedIdList);
    when(selectedIdList.size()).thenReturn(TEST_SELECTED_SIZE);

    when(principal.getName()).thenReturn(TEST_READER_EMAIL);
    when(userService.findByEmail(anyString())).thenReturn(user);
    when(user.getReadComics()).thenReturn(comicsRead);
    when(comicsRead.size()).thenReturn(TEST_READ_COMIC_COUNT);
    when(comicService.getComicCount()).thenReturn(TEST_COMIC_COUNT);
  }

  @Test
  void afterPropertiesSet() {
    controller.afterPropertiesSet();

    verify(comicStateAdaptor).addListener(controller);
  }

  @Test
  void onComicStateChanged() {
    controller.filterCache.put(filteredRequest, loadComicsResponse);
    controller.tagAndValueCache.put(TEST_TAG_VALUE_AND_TYPE_KEY, loadComicsResponse);

    controller.onComicStateChanged(comic);

    assertTrue(controller.filterCache.isEmpty());
    assertTrue(controller.tagAndValueCache.isEmpty());
  }

  @Test
  void getComic_exceptionThrown() throws ComicException {
    when(comicDataService.getComic(anyLong())).thenThrow(ComicException.class);

    assertThrows(ComicException.class, () -> controller.getComic(TEST_COMIC_ID));

    verify(comicDataService).getComic(TEST_COMIC_ID);
  }

  @Test
  void getComic() throws ComicException {
    when(comicDataService.getComic(anyLong())).thenReturn(comicData);

    ComicDataSet result = controller.getComic(TEST_COMIC_ID);

    assertNotNull(result);
    assertSame(comicData, result);

    verify(comicDataService).getComic(TEST_COMIC_ID);
  }

  @Test
  void downloadComic_fileServiceException() throws ComicException {
    when(comicDataService.getComicContent(anyLong())).thenThrow(ComicException.class);

    assertThrows(ComicException.class, () -> controller.downloadComic(TEST_COMIC_ID));

    verify(comicDataService).getComicContent(TEST_COMIC_ID);
  }

  @Test
  void downloadComic() throws ComicException {
    when(comicDataService.getComicContent(anyLong())).thenReturn(comicContent);

    final DownloadDocument result = controller.downloadComic(TEST_COMIC_ID);

    assertNotNull(result);
    assertSame(comicContent, result);

    verify(comicDataService).getComicContent(TEST_COMIC_ID);
  }

  @Test
  void getCachedCoverImage() throws ComicPageException {
    when(pageCacheService.getCoverPageContent(anyLong(), anyString())).thenReturn(responseEntity);

    final ResponseEntity<byte[]> result = controller.getCoverImage(TEST_COMIC_ID);

    assertNotNull(result);
    assertSame(responseEntity, result);

    verify(pageCacheService).getCoverPageContent(TEST_COMIC_ID, MISSING_COMIC_COVER_FILENAME);
  }

  @Test
  void savePageOrder_exceptionThrown() throws ComicException {
    doThrow(ComicException.class).when(comicDataService).savePageOrder(anyLong(), anyList());

    assertThrows(
        ComicException.class,
        () ->
            controller.savePageOrder(TEST_COMIC_ID, new SavePageOrderRequest(pageOrderEntryList)));

    verify(comicDataService).savePageOrder(TEST_COMIC_ID, pageOrderEntryList);
  }

  @Test
  void savePageOrder() throws ComicException {
    controller.savePageOrder(TEST_COMIC_ID, new SavePageOrderRequest(pageOrderEntryList));

    verify(comicDataService).savePageOrder(TEST_COMIC_ID, pageOrderEntryList);
  }

  @Test
  void updateComic() throws ComicException {
    when(comicDataService.updateComic(
            anyLong(),
            any(ComicType.class),
            anyString(),
            anyString(),
            anyString(),
            anyString(),
            anyString(),
            anyString(),
            anyString(),
            any(Date.class),
            any(Date.class)))
        .thenReturn(comicData);

    final ComicDataSet result =
        controller.updateComic(
            TEST_COMIC_ID,
            new UpdateComicRequest(
                TEST_COMIC_TYPE,
                TEST_PUBLISHER,
                TEST_SERIES,
                TEST_VOLUME,
                TEST_ISSUE_NUMBER,
                TEST_IMPRINT,
                TEST_SORTABLE_NAME,
                TEST_TITLE,
                TEST_COVER_DATE,
                TEST_STORE_DATE));

    assertNotNull(result);
    assertSame(comicData, result);

    verify(comicDataService)
        .updateComic(
            TEST_COMIC_ID,
            TEST_COMIC_TYPE,
            TEST_PUBLISHER,
            TEST_SERIES,
            TEST_VOLUME,
            TEST_ISSUE_NUMBER,
            TEST_IMPRINT,
            TEST_SORTABLE_NAME,
            TEST_TITLE,
            TEST_COVER_DATE,
            TEST_STORE_DATE);
  }

  @Test
  void deleteComic_exceptionThrown() throws ComicException {
    doThrow(ComicException.class).when(comicDataService).deleteComic(anyLong());

    assertThrows(ComicException.class, () -> controller.deleteComic(TEST_COMIC_ID));

    verify(comicDataService).deleteComic(TEST_COMIC_ID);
  }

  @Test
  void deleteComic() throws ComicException {
    doNothing().when(comicDataService).deleteComic(anyLong());

    controller.deleteComic(TEST_COMIC_ID);

    verify(comicDataService).deleteComic(TEST_COMIC_ID);
  }

  @Test
  void undeleteComic() throws ComicException {
    doNothing().when(comicDataService).undeleteComic(anyLong());

    controller.undeleteComic(TEST_COMIC_ID);

    verify(comicDataService).undeleteComic(TEST_COMIC_ID);
  }

  @Test
  void undeleteComic_exceptionThrown() throws ComicException {
    doThrow(ComicException.class).when(comicDataService).undeleteComic(anyLong());

    assertThrows(ComicException.class, () -> controller.undeleteComic(TEST_COMIC_ID));

    verify(comicDataService).undeleteComic(TEST_COMIC_ID);
  }

  @Test
  void deleteSelectedComics_exceptionOnDecode() throws ComicException, ComicSelectionException {
    when(principal.getName()).thenReturn(TEST_EMAIL);
    when(comicSelectionService.decodeSelections(any())).thenThrow(ComicSelectionException.class);

    assertThrows(
        ComicException.class, () -> controller.deleteSelectedComics(httpSession, principal));

    verify(comicSelectionService).decodeSelections(TEST_ENCODED_SELECTIONS);
    verify(comicDataService, never()).deleteComicsById(anySet());
  }

  @Test
  void deleteSelectedComics_exceptionOnEncode() throws ComicException, ComicSelectionException {
    when(principal.getName()).thenReturn(TEST_EMAIL);
    when(comicSelectionService.decodeSelections(any())).thenReturn(selectedComicIds);
    when(comicSelectionService.encodeSelections(anySet())).thenThrow(ComicSelectionException.class);

    assertThrows(
        ComicException.class, () -> controller.deleteSelectedComics(httpSession, principal));

    verify(comicSelectionService).decodeSelections(TEST_ENCODED_SELECTIONS);
    verify(comicDataService).deleteComicsById(selectedComicIds);
    verify(comicSelectionService).clearSelectedComics(TEST_EMAIL, selectedComicIds);
    verify(comicSelectionService).encodeSelections(selectedComicIds);
    verify(httpSession, never()).setAttribute(anyString(), any());
  }

  @Test
  void deleteSelectedComics() throws ComicException, ComicSelectionException {
    when(principal.getName()).thenReturn(TEST_EMAIL);
    when(comicSelectionService.decodeSelections(any())).thenReturn(selectedComicIds);
    when(comicSelectionService.encodeSelections(anySet())).thenReturn(TEST_REENCODED_SELECTIONS);

    controller.deleteSelectedComics(httpSession, principal);

    verify(comicSelectionService).decodeSelections(TEST_ENCODED_SELECTIONS);
    verify(comicDataService).deleteComicsById(selectedComicIds);
    verify(comicSelectionService).clearSelectedComics(TEST_EMAIL, selectedComicIds);
    verify(comicSelectionService).encodeSelections(selectedComicIds);
    verify(httpSession).setAttribute(LIBRARY_SELECTIONS, TEST_REENCODED_SELECTIONS);
  }

  @Test
  void undeleteSelectedComics_exceptionOnDecode() throws Exception {
    when(principal.getName()).thenReturn(TEST_EMAIL);
    when(comicSelectionService.decodeSelections(any())).thenThrow(ComicSelectionException.class);

    assertThrows(
        ComicException.class, () -> controller.undeleteSelectedComics(httpSession, principal));

    verify(comicSelectionService).decodeSelections(TEST_ENCODED_SELECTIONS);
    verify(comicDataService, never()).undeleteComicsById(anySet());
  }

  @Test
  void undeleteSelectedComics_exceptionOnEncode() throws Exception {
    when(principal.getName()).thenReturn(TEST_EMAIL);
    when(comicSelectionService.decodeSelections(any())).thenReturn(selectedComicIds);
    when(comicSelectionService.encodeSelections(anySet())).thenThrow(ComicSelectionException.class);

    assertThrows(
        ComicException.class, () -> controller.undeleteSelectedComics(httpSession, principal));

    verify(comicSelectionService).decodeSelections(TEST_ENCODED_SELECTIONS);
    verify(comicDataService).undeleteComicsById(selectedComicIds);
    verify(comicSelectionService).clearSelectedComics(TEST_EMAIL, selectedComicIds);
    verify(comicSelectionService).encodeSelections(selectedComicIds);
    verify(httpSession, never()).setAttribute(anyString(), any());
  }

  @Test
  void undeleteSelectedComics() throws Exception {
    when(principal.getName()).thenReturn(TEST_EMAIL);
    when(comicSelectionService.decodeSelections(any())).thenReturn(selectedComicIds);
    when(comicSelectionService.encodeSelections(anySet())).thenReturn(TEST_REENCODED_SELECTIONS);

    controller.undeleteSelectedComics(httpSession, principal);

    verify(comicSelectionService).decodeSelections(TEST_ENCODED_SELECTIONS);
    verify(comicDataService).undeleteComicsById(selectedComicIds);
    verify(comicSelectionService).clearSelectedComics(TEST_EMAIL, selectedComicIds);
    verify(comicSelectionService).encodeSelections(selectedComicIds);
    verify(httpSession).setAttribute(LIBRARY_SELECTIONS, TEST_REENCODED_SELECTIONS);
  }

  @Test
  void loadComicsByFilter() {
    when(comicService.loadComicsByFilter(
            any(),
            any(),
            any(),
            any(),
            any(),
            any(),
            any(),
            any(),
            any(),
            any(),
            any(),
            any(),
            anyInt(),
            anyInt(),
            anyString(),
            anyString()))
        .thenReturn(comicList);
    when(comicService.getCoverYearsForFilter(
            any(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
        .thenReturn(coverYears);
    when(comicService.getCoverMonthsForFilter(
            any(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
        .thenReturn(coverMonths);
    when(comicService.getComicCountForFilter(
            any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
        .thenReturn(TEST_FILTERED_COUNT);

    final LoadComicsResponse result = controller.loadComicsByFilter(filteredRequest);

    assertNotNull(result);
    assertSame(comicList, result.getComics());
    assertSame(coverYears, result.getCoverYears());
    assertSame(coverMonths, result.getCoverMonths());
    assertEquals(TEST_FILTERED_COUNT, result.getFilterTotal());
    assertEquals(TEST_COMIC_COUNT, result.getTotal());

    verify(comicService)
        .loadComicsByFilter(
            TEST_COVER_YEAR,
            TEST_COVER_MONTH,
            TEST_ARCHIVE_TYPE,
            TEST_FILTER_COMIC_TYPE,
            TEST_COMIC_STATE,
            TEST_UNSCRAPED_STATE,
            TEST_MISSING_STATE,
            TEST_SEARCH_TEXT,
            TEST_PUBLISHER,
            TEST_SERIES,
            TEST_VOLUME,
            TEST_PAGE_COUNT,
            TEST_PAGE_INDEX,
            TEST_PAGE_SIZE,
            TEST_SORT_BY,
            TEST_SORT_DIRECTION);
    verify(comicService).getComicCount();
  }

  @Test
  void loadComicsByFilter_cached() {
    controller.filterCache.put(filteredRequest, loadComicsResponse);

    final LoadComicsResponse result = controller.loadComicsByFilter(filteredRequest);

    assertNotNull(result);
    assertSame(loadComicsResponse, result);

    verify(comicService, never())
        .loadComicsByFilter(
            any(),
            any(),
            any(),
            any(),
            any(),
            any(),
            any(),
            any(),
            any(),
            any(),
            any(),
            any(),
            anyInt(),
            anyInt(),
            anyString(),
            anyString());
  }

  @Test
  void loadComicsBySelectedState() throws ComicSelectionException {
    when(comicService.loadComicsById(anyInt(), anyInt(), anyString(), anyString(), anySet()))
        .thenReturn(comicList);

    final LoadComicsResponse result =
        controller.loadComicsBySelectedState(httpSession, selectedRequest);

    assertNotNull(result);
    assertSame(comicList, result.getComics());
    assertEquals(Collections.emptyList(), result.getCoverYears());
    assertEquals(Collections.emptyList(), result.getCoverMonths());
    assertEquals(TEST_SELECTED_SIZE, result.getFilterTotal());
    assertEquals(TEST_SELECTED_SIZE, result.getTotal());

    verify(comicService)
        .loadComicsById(
            TEST_PAGE_SIZE, TEST_PAGE_INDEX, TEST_SORT_BY, TEST_SORT_DIRECTION, selectedIdList);
  }

  @Test
  void loadComicsByTagTypeAndValue() {
    when(comicService.loadComicsByTagTypeAndValue(
            anyInt(), anyInt(), any(ComicTagType.class), anyString(), anyString(), anyString()))
        .thenReturn(comicList);
    when(comicService.getComicCountForTagTypeAndValue(any(ComicTagType.class), anyString()))
        .thenReturn(TEST_FILTERED_COUNT);

    final LoadComicsResponse result =
        controller.loadComicsByTagTypeAndValue(
            new LoadComicsByTagTypeAndValueRequest(
                TEST_PAGE_SIZE, TEST_PAGE_INDEX, TEST_SORT_BY, TEST_SORT_DIRECTION),
            TEST_TAG_TYPE,
            TEST_TAG_VALUE);

    assertNotNull(result);
    assertSame(comicList, result.getComics());
    assertEquals(Collections.emptyList(), result.getCoverYears());
    assertEquals(Collections.emptyList(), result.getCoverMonths());
    assertEquals(TEST_FILTERED_COUNT, result.getFilterTotal());
    assertEquals(TEST_FILTERED_COUNT, result.getTotal());

    verify(comicService)
        .loadComicsByTagTypeAndValue(
            TEST_PAGE_SIZE,
            TEST_PAGE_INDEX,
            TEST_TAG_TYPE,
            TEST_TAG_VALUE,
            TEST_SORT_BY,
            TEST_SORT_DIRECTION);
    verify(comicService).getComicCountForTagTypeAndValue(TEST_TAG_TYPE, TEST_TAG_VALUE);
  }

  @Test
  void loadComicsByTagTypeAndValue_cached() {
    controller.tagAndValueCache.put(TEST_TAG_VALUE_AND_TYPE_KEY, loadComicsResponse);

    final LoadComicsResponse result =
        controller.loadComicsByTagTypeAndValue(
            new LoadComicsByTagTypeAndValueRequest(
                TEST_PAGE_SIZE, TEST_PAGE_INDEX, TEST_SORT_BY, TEST_SORT_DIRECTION),
            TEST_TAG_TYPE,
            TEST_TAG_VALUE);

    assertNotNull(result);
    assertSame(loadComicsResponse, result);

    verify(comicService, never())
        .loadComicsByTagTypeAndValue(anyInt(), anyInt(), any(), any(), any(), any());
    verify(comicService, never()).getComicCountForTagTypeAndValue(any(), any());
  }

  @Test
  void loadUnreadComics() throws ComiXedUserException {
    when(comicService.loadUnreadComics(anyString(), anyInt(), anyInt(), anyString(), anyString()))
        .thenReturn(comicList);

    final LoadComicsResponse result =
        controller.loadUnreadComics(
            principal,
            new LoadComicsByReadStateRequest(
                TEST_PAGE_SIZE, TEST_PAGE_INDEX, TEST_SORT_BY, TEST_SORT_DIRECTION));

    assertNotNull(result);
    assertSame(comicList, result.getComics());
    assertEquals(Collections.emptyList(), result.getCoverYears());
    assertEquals(Collections.emptyList(), result.getCoverMonths());
    assertEquals(TEST_COMIC_COUNT - TEST_READ_COMIC_COUNT, result.getFilterTotal());
    assertEquals(TEST_COMIC_COUNT - TEST_READ_COMIC_COUNT, result.getTotal());

    verify(userService).findByEmail(TEST_READER_EMAIL);
    verify(comicService)
        .loadUnreadComics(
            TEST_READER_EMAIL, TEST_PAGE_SIZE, TEST_PAGE_INDEX, TEST_SORT_BY, TEST_SORT_DIRECTION);
  }

  @Test
  void loadUnreadComics_userNotFound() throws ComiXedUserException {
    when(userService.findByEmail(TEST_READER_EMAIL)).thenThrow(ComiXedUserException.class);

    assertThrows(
        ComiXedUserException.class,
        () ->
            controller.loadUnreadComics(
                principal,
                new LoadComicsByReadStateRequest(
                    TEST_PAGE_SIZE, TEST_PAGE_INDEX, TEST_SORT_BY, TEST_SORT_DIRECTION)));
  }

  @Test
  void loadReadComics() throws ComiXedUserException {
    when(comicService.loadComicsById(anyInt(), anyInt(), anyString(), anyString(), anySet()))
        .thenReturn(comicList);

    final LoadComicsResponse result =
        controller.loadReadComics(
            principal,
            new LoadComicsByReadStateRequest(
                TEST_PAGE_SIZE, TEST_PAGE_INDEX, TEST_SORT_BY, TEST_SORT_DIRECTION));

    assertNotNull(result);
    assertSame(comicList, result.getComics());
    assertEquals(Collections.emptyList(), result.getCoverYears());
    assertEquals(Collections.emptyList(), result.getCoverMonths());
    assertEquals(TEST_READ_COMIC_COUNT, result.getFilterTotal());
    assertEquals(TEST_READ_COMIC_COUNT, result.getTotal());

    verify(userService).findByEmail(TEST_READER_EMAIL);
    verify(comicService)
        .loadComicsById(
            TEST_PAGE_SIZE, TEST_PAGE_INDEX, TEST_SORT_BY, TEST_SORT_DIRECTION, comicsRead);
  }

  @Test
  void loadReadComics_userNotFound() throws ComiXedUserException {
    when(userService.findByEmail(TEST_READER_EMAIL)).thenThrow(ComiXedUserException.class);

    assertThrows(
        ComiXedUserException.class,
        () ->
            controller.loadReadComics(
                principal,
                new LoadComicsByReadStateRequest(
                    TEST_PAGE_SIZE, TEST_PAGE_INDEX, TEST_SORT_BY, TEST_SORT_DIRECTION)));
  }

  @Test
  void loadComicsForList_readingListException() throws ReadingListException {
    when(readingListService.loadReadingListForUser(TEST_READER_EMAIL, TEST_READING_LIST_ID))
        .thenThrow(ReadingListException.class);

    assertThrows(
        ReadingListException.class,
        () ->
            controller.loadComicsForList(
                principal,
                new LoadComicForListRequest(
                    TEST_PAGE_SIZE, TEST_PAGE_INDEX, TEST_SORT_BY, TEST_SORT_DIRECTION),
                TEST_READING_LIST_ID));
  }

  @Test
  void loadComicsForList() throws ReadingListException {
    final List<Long> entryIds = List.of(101L, 102L, 103L);
    when(readingListService.loadReadingListForUser(TEST_READER_EMAIL, TEST_READING_LIST_ID))
        .thenReturn(readingList);
    when(readingList.getEntryIds()).thenReturn(entryIds);
    when(comicService.loadComicsById(anyInt(), anyInt(), anyString(), anyString(), anySet()))
        .thenReturn(comicList);

    final LoadComicsResponse result =
        controller.loadComicsForList(
            principal,
            new LoadComicForListRequest(
                TEST_PAGE_SIZE, TEST_PAGE_INDEX, TEST_SORT_BY, TEST_SORT_DIRECTION),
            TEST_READING_LIST_ID);

    assertNotNull(result);
    assertSame(comicList, result.getComics());
    assertEquals(entryIds.size(), result.getFilterTotal());
    assertEquals(entryIds.size(), result.getTotal());

    verify(readingListService).loadReadingListForUser(TEST_READER_EMAIL, TEST_READING_LIST_ID);
    verify(comicService)
        .loadComicsById(
            TEST_PAGE_SIZE,
            TEST_PAGE_INDEX,
            TEST_SORT_BY,
            TEST_SORT_DIRECTION,
            Set.copyOf(entryIds));
  }
}

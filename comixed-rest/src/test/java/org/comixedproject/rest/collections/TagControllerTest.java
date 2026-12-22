/*
 * ComiXed - A digital comic book library management application.
 * Copyright (C) 2023, The ComiXed Project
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

package org.comixedproject.rest.collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.comixedproject.model.collections.CollectionEntry;
import org.comixedproject.model.comicbooks.ComicTagType;
import org.comixedproject.model.net.collections.LoadCollectionEntriesRequest;
import org.comixedproject.model.net.collections.LoadCollectionEntriesResponse;
import org.comixedproject.service.comicbooks.OldComicService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TagControllerTest {
  private static final String TEST_FILTER_TEXT = "the filter text";
  private static final int TEST_PAGE_SIZE = 10;
  private static final int TEST_PAGE_INDEX = 12;
  private static final String TEST_SORT_BY = "comic-count";
  private static final String TEST_SORT_DIRECTION = "asc";
  private static final ComicTagType TEST_TAG_TYPE =
      ComicTagType.values()[ThreadLocalRandom.current().nextInt(ComicTagType.values().length)];
  private static final long TEST_COMIC_COUNT = ThreadLocalRandom.current().nextLong();

  @InjectMocks private TagController controller;
  @Mock private OldComicService comicService;
  @Mock private List<CollectionEntry> collectionEntryList;

  @Test
  void localCollection() {
    when(comicService.loadCollectionEntries(
            any(ComicTagType.class), anyString(), anyInt(), anyInt(), anyString(), anyString()))
        .thenReturn(collectionEntryList);
    when(comicService.loadCollectionTotalEntries(any(ComicTagType.class), anyString()))
        .thenReturn(TEST_COMIC_COUNT);

    final LoadCollectionEntriesResponse result =
        controller.loadCollectionList(
            new LoadCollectionEntriesRequest(
                TEST_FILTER_TEXT,
                TEST_PAGE_SIZE,
                TEST_PAGE_INDEX,
                TEST_SORT_BY,
                TEST_SORT_DIRECTION),
            TEST_TAG_TYPE);

    assertNotNull(result);
    assertSame(collectionEntryList, result.getEntries());
    assertEquals(TEST_COMIC_COUNT, result.getTotal());

    verify(comicService)
        .loadCollectionEntries(
            TEST_TAG_TYPE,
            TEST_FILTER_TEXT,
            TEST_PAGE_SIZE,
            TEST_PAGE_INDEX,
            TEST_SORT_BY,
            TEST_SORT_DIRECTION);
    verify(comicService).loadCollectionTotalEntries(TEST_TAG_TYPE, TEST_FILTER_TEXT);
  }
}

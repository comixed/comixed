/*
 * ComiXed - A digital comic book library management application.
 * Copyright (C) 2019, The ComiXed Project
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

package org.comixedproject.service.comicpages;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.apache.commons.io.FileUtils;
import org.comixedproject.adaptors.AdaptorException;
import org.comixedproject.adaptors.GenericUtilitiesAdaptor;
import org.comixedproject.adaptors.comicbooks.ComicAdaptor;
import org.comixedproject.adaptors.file.FileTypeAdaptor;
import org.comixedproject.model.comicbooks.Comic;
import org.comixedproject.model.comicpages.ComicPage;
import org.comixedproject.service.comicbooks.ComicService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.ResponseEntity;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PageCacheServiceTest {
  private static final String TEST_MISSING_PAGE_HASH = "4C6DD238138491B89A3DB9BC6E3A3E2D";
  private static final String TEST_PAGE_HASH = "D5397C1B6053B093CB133CA3B7081C9E";
  private static final Integer TEST_PAGE_NUMBER = 17;
  private static final long TEST_PAGE_ID = 717L;
  private static final String TEST_PAGE_BASE_FILENAME = "page-7.jpg";
  private static final String TEST_PAGE_FILENAME = "src/test/resources/" + TEST_PAGE_BASE_FILENAME;
  private static final String TEST_MISSING_FILENAME = "/example.jpg";
  private static final String TEST_COMIC_FILENAME = "example-comic.cbz";
  private static final String TEST_CONTENT_TYPE = "application";
  private static final String TEST_CONTENT_SUBTYPE = "binary";
  private static final UUID TEST_COMIC_UUID =
      UUID.fromString("ced8fc94-8060-4cc7-a930-87e54340d9c6");

  @Spy @InjectMocks private PageCacheService service;
  @TempDir Path tempDir;
  @Mock private ComicPageService comicPageService;
  @Mock private ComicService comicService;
  @Mock private ComicAdaptor comicAdaptor;
  @Mock private FileTypeAdaptor fileTypeAdaptor;
  @Mock private GenericUtilitiesAdaptor genericUtilitiesAdaptor;
  @Mock private Comic comic;
  @Mock private ComicPage page;
  @Mock private ComicPage savedPage;

  @Captor private ArgumentCaptor<byte[]> contentArgumentCaptor;
  @Captor private ArgumentCaptor<InputStream> inputStreamArgumentCaptor;

  private byte[] pageContent;
  private Set<String> pageHashList = new HashSet<>();

  @BeforeEach
  void setUp() throws ComicPageException, AdaptorException, IOException {
    service.cacheDirectory = tempDir.resolve("image-cache").toString();

    when(page.getHash()).thenReturn(TEST_PAGE_HASH);
    when(page.getComic()).thenReturn(comic);
    when(page.getPageNumber()).thenReturn(TEST_PAGE_NUMBER);
    when(fileTypeAdaptor.getType(inputStreamArgumentCaptor.capture()))
        .thenReturn(TEST_CONTENT_TYPE);
    when(fileTypeAdaptor.getSubtype(inputStreamArgumentCaptor.capture()))
        .thenReturn(TEST_CONTENT_SUBTYPE);

    pageContent = FileUtils.readFileToByteArray(new File(TEST_PAGE_FILENAME));
    service.saveByHash(TEST_PAGE_HASH, pageContent);

    when(comicPageService.getOneForHash(anyString())).thenReturn(page);
    when(comicAdaptor.loadPageContent(any(Comic.class), anyInt())).thenReturn(pageContent);
    when(savedPage.getHash()).thenReturn(TEST_PAGE_HASH);
    when(savedPage.getFilename()).thenReturn(TEST_PAGE_BASE_FILENAME);
    when(page.getFilename()).thenReturn(TEST_PAGE_BASE_FILENAME);
    when(comicPageService.getComicFilenameForPage(anyLong())).thenReturn(TEST_COMIC_FILENAME);
    when(comicPageService.getPageFilename(anyLong())).thenReturn(TEST_PAGE_FILENAME);
  }

  @Test
  void findByHash_invalidHash() {
    final byte[] result = service.findByHash(TEST_MISSING_PAGE_HASH.substring(1));

    assertNull(result);
  }

  @Test
  void findByHash_notCached() {
    final byte[] result =
        service.findByHash(new StringBuilder(TEST_MISSING_PAGE_HASH).reverse().toString());

    assertNull(result);
  }

  @Test
  void findByHash() {
    final byte[] result = service.findByHash(TEST_PAGE_HASH);

    assertNotNull(result);
  }

  @Test
  void saveByHash() {
    service.saveByHash(TEST_MISSING_PAGE_HASH, TEST_MISSING_PAGE_HASH.getBytes());

    assertTrue(service.getFileForHash(TEST_MISSING_PAGE_HASH).exists());
  }

  @Test
  void saveByHash_withoutHash() {
    when(genericUtilitiesAdaptor.createHash(any(byte[].class))).thenReturn(TEST_PAGE_HASH);

    service.saveByHash(null, TEST_MISSING_PAGE_HASH.getBytes());

    assertTrue(service.getFileForHash(TEST_PAGE_HASH).exists());
  }

  @Test
  void addPageToCache_comicAdaptorException() throws AdaptorException {
    when(page.getHash()).thenReturn(TEST_MISSING_PAGE_HASH);
    when(comicAdaptor.loadPageContent(any(Comic.class), anyInt()))
        .thenThrow(AdaptorException.class);

    service.addPageToCache(page);

    verify(comicAdaptor).loadPageContent(comic, TEST_PAGE_NUMBER);
  }

  @Test
  void addPageToCache() throws AdaptorException {
    when(page.getHash()).thenReturn(TEST_MISSING_PAGE_HASH);
    when(comicAdaptor.loadPageContent(any(Comic.class), anyInt()))
        .thenReturn(TEST_MISSING_PAGE_HASH.getBytes());

    service.addPageToCache(page);

    assertTrue(service.getFileForHash(TEST_MISSING_PAGE_HASH).exists());

    verify(comicAdaptor).loadPageContent(comic, TEST_PAGE_NUMBER);
  }

  @Test
  void prepareCoverPagesWithoutCacheEntries() {
    final String missingHash = new StringBuilder(TEST_PAGE_HASH).reverse().toString();
    final File file = service.getFileForHash(missingHash);
    if (file.exists()) {
      file.delete();
    }

    pageHashList.clear();
    pageHashList.add(TEST_PAGE_HASH);
    pageHashList.add(missingHash);

    when(comicPageService.findAllCoverPageHashes()).thenReturn(pageHashList);

    service.prepareCoverPagesWithoutCacheEntries();

    verify(comicPageService).markCoverPagesToHaveCacheEntryCreated(missingHash);
    verify(comicPageService, never()).markCoverPagesToHaveCacheEntryCreated(TEST_PAGE_HASH);
  }

  @Test
  void getPageContent_foundInPageCache() throws ComicPageException {
    final ResponseEntity<byte[]> result =
        service.getPageContent(TEST_PAGE_ID, TEST_MISSING_FILENAME);

    assertNotNull(result);

    this.doCommonChecks(result, pageContent);
  }

  @Test
  void getPageContent_pageNotFoundInCache() throws ComicPageException {
    final ResponseEntity<byte[]> result =
        service.getPageContent(TEST_PAGE_ID, TEST_MISSING_FILENAME);

    assertNotNull(result);

    this.doCommonChecks(result, pageContent);
  }

  @Test
  void getPageContentForPageHashAdaptorException() throws AdaptorException {
    when(page.getHash()).thenReturn(null);
    when(comicAdaptor.loadPageContent(any(Comic.class), anyInt()))
        .thenThrow(AdaptorException.class);

    assertThrows(
        ComicPageException.class,
        () -> service.getPageContent(TEST_PAGE_HASH, TEST_MISSING_FILENAME));
  }

  @Test
  void getPageContentForPageHashNotFound() {
    when(comicPageService.getOneForHash(anyString())).thenReturn(null);

    assertThrows(
        ComicPageException.class,
        () -> service.getPageContent(TEST_PAGE_HASH, TEST_MISSING_FILENAME));
  }

  @Test
  void getPageContent_pageHashInCache() throws ComicPageException {
    final ResponseEntity<byte[]> result =
        service.getPageContent(TEST_PAGE_HASH, TEST_MISSING_FILENAME);

    assertNotNull(result);

    verify(comicPageService).getOneForHash(TEST_PAGE_HASH);
  }

  @Test
  void getPageContent_pageHashNotInCache() throws ComicPageException {
    when(page.getHash()).thenReturn(null);
    when(comicPageService.updatePageContent(any(ComicPage.class), contentArgumentCaptor.capture()))
        .thenReturn(savedPage);

    final ResponseEntity<byte[]> result =
        service.getPageContent(TEST_PAGE_HASH, TEST_MISSING_FILENAME);

    assertNotNull(result);

    final byte[] content = contentArgumentCaptor.getValue();

    this.doCommonChecks(result, content);

    verify(comicPageService).getOneForHash(TEST_PAGE_HASH);
    verify(comicPageService).updatePageContent(page, content);
  }

  @Test
  void getPageContent_adaptorThrowsException() throws AdaptorException {
    when(comicAdaptor.loadPageContent(anyString(), anyString())).thenThrow(AdaptorException.class);

    assertThrows(
        ComicPageException.class,
        () -> service.getPageContent(TEST_PAGE_ID, TEST_MISSING_FILENAME));
  }

  @Test
  void getPageContent_pageAdaptorLoadsNothing() throws ComicPageException, AdaptorException {
    when(comicAdaptor.loadPageContent(anyString(), anyString())).thenReturn(null);

    try {
      service.getPageContent(TEST_PAGE_ID, TEST_MISSING_FILENAME);
    } finally {
      verify(comicPageService, never()).updatePageContent(any(), any());
    }
  }

  @Test
  void getPageContent_pageAdaptoReturnsNull_missingPageIsInvalid() throws AdaptorException {
    when(comicAdaptor.loadPageContent(anyString(), anyString())).thenReturn(null);

    assertThrows(
        ComicPageException.class,
        () -> service.getPageContent(TEST_PAGE_ID, TEST_MISSING_FILENAME.substring(1)));
  }

  private void doCommonChecks(final ResponseEntity<byte[]> result, final byte[] content) {
    assertEquals(content.length, result.getBody().length);
    assertNotEquals(
        -1, result.getHeaders().get("Content-Disposition").get(0).indexOf(TEST_PAGE_BASE_FILENAME));
  }

  @Test
  void getCoverPageContent_comicNotFound() throws ComicPageException {
    when(comicService.findByUuid(TEST_COMIC_UUID)).thenReturn(Optional.empty());

    final Optional<ResponseEntity<byte[]>> result = service.getCoverPageContent(TEST_COMIC_UUID);

    assertTrue(result.isEmpty());
    verify(comicService).findByUuid(TEST_COMIC_UUID);
  }

  @Test
  void getCoverPageContent_comicFound() throws ComicPageException {
    final ResponseEntity<byte[]> expected = ResponseEntity.ok(new byte[] {1, 2, 3});

    when(comic.getComicId()).thenReturn(TEST_PAGE_ID);
    when(comicService.findByUuid(TEST_COMIC_UUID)).thenReturn(Optional.of(comic));
    doReturn(expected)
        .when(service)
        .getCoverPageContent(TEST_PAGE_ID, PageCacheService.MISSING_COMIC_COVER_FILENAME);

    final Optional<ResponseEntity<byte[]>> result = service.getCoverPageContent(TEST_COMIC_UUID);

    assertTrue(result.isPresent());
    assertSame(expected, result.get());

    verify(comicService).findByUuid(TEST_COMIC_UUID);
    verify(service)
        .getCoverPageContent(TEST_PAGE_ID, PageCacheService.MISSING_COMIC_COVER_FILENAME);
  }
}

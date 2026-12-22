/*
 * ComiXed - A digital comic book library management application.
 * Copyright (C) 2021, The ComiXed Project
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

package org.comixedproject.adaptors.comicbooks;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.FilenameUtils;
import org.comixedproject.adaptors.AdaptorException;
import org.comixedproject.adaptors.GenericUtilitiesAdaptor;
import org.comixedproject.adaptors.archive.ArchiveAdaptor;
import org.comixedproject.adaptors.archive.ArchiveAdaptorException;
import org.comixedproject.adaptors.archive.model.ArchiveEntryType;
import org.comixedproject.adaptors.archive.model.ArchiveReadHandle;
import org.comixedproject.adaptors.archive.model.ArchiveWriteHandle;
import org.comixedproject.adaptors.archive.model.ComicArchiveEntry;
import org.comixedproject.adaptors.content.*;
import org.comixedproject.adaptors.file.FileAdaptor;
import org.comixedproject.adaptors.file.FileTypeAdaptor;
import org.comixedproject.model.archives.ArchiveType;
import org.comixedproject.model.comicbooks.Comic;
import org.comixedproject.model.comicpages.ComicPage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ComicAdaptorTest {
  private static final String TEST_COMIC_FILENAME =
      new File("src/test/comic.cbz").getAbsolutePath();
  private static final String TEST_PAGE_EXTENSION = "jpg";
  private static final String TEST_ENTRY_FILENAME = "Entry filename." + TEST_PAGE_EXTENSION;
  private static final byte[] TEST_ARCHIVE_ENTRY_CONTENT = "Some data".getBytes();
  private static final ArchiveType TEST_ARCHIVE_TYPE = ArchiveType.CBZ;
  private static final String TEST_FINAL_FILENAME = "The final filename";
  private static final byte[] TEST_COMICINFO_XML_CONTENT = "ComicInfo.xml content".getBytes();
  private static final int TEST_PAGE_INDEX = 0;
  private static final String TEST_MISSING_FILE = "farkle.png";
  private static final String TEST_EXISTING_FILE = "ComicInfo.xml";
  private static final String TEST_IMAGE_FILE = "src/test/resources/example.jpg";
  private static final byte[] TEST_IMAGE_DATA;
  private static final String TEST_RENAME_RULE = "PAGE-$INDEX";
  private static final String TEST_RENAMED_PAGE = "The renamed page filename";

  static {
    try {
      TEST_IMAGE_DATA = FileUtils.readFileToByteArray(new File(TEST_IMAGE_FILE));
    } catch (IOException error) {
      throw new RuntimeException(error);
    }
  }

  @InjectMocks private ComicAdaptor adaptor;
  @Mock private FileTypeAdaptor fileTypeAdaptor;
  @Mock private ArchiveAdaptor readableArchiveAdaptor;
  @Mock private ArchiveAdaptor writeableArchiveAdaptor;
  @Mock private Comic comic;
  @Mock private ComicPage page;
  @Mock private ArchiveReadHandle readHandle;
  @Mock private ArchiveWriteHandle writeHandle;
  @Mock private ContentAdaptor contentAdaptor;
  @Mock private GenericUtilitiesAdaptor genericUtilitiesAdaptor;
  @Mock private ComicArchiveEntry archiveEntry;
  @Mock private ComicArchiveEntry archiveSubdirEntry;
  @Mock private ComicFileAdaptor comicFileAdaptor;
  @Mock private ComicPageAdaptor comicPageAdaptor;
  @Mock private ComicMetadataWriter comicMetadataWriter;
  @Mock private FileAdaptor fileAdaptor;

  @Captor private ArgumentCaptor<File> moveSourceFile;
  @Captor private ArgumentCaptor<File> moveDestinationFile;
  @Captor private ArgumentCaptor<String> temporaryArchiveFile;
  @Captor private ArgumentCaptor<File> deleteFileArgumentCaptor;
  @Captor private ArgumentCaptor<ArchiveReadHandle> archiveReadHandleArgumentCaptor;

  @TempDir Path tempDir;
  private File comicFile;
  private List<ComicArchiveEntry> archiveEntryList = new ArrayList<>();
  private List<ComicPage> pageList = new ArrayList<>();
  private String testRealComicFile;
  private String testRealComicMetadataFile;

  @BeforeEach
  void setUp()
      throws ArchiveAdaptorException, AdaptorException, ContentAdaptorException, IOException {
    testRealComicFile = tempDir.resolve("example.cbz").toString();
    testRealComicMetadataFile = tempDir.resolve("example.xml").toString();
    comicFile = new File(testRealComicFile);
    when(comic.getFilename()).thenReturn(TEST_COMIC_FILENAME);
    when(comic.getArchiveType()).thenReturn(TEST_ARCHIVE_TYPE);
    when(readableArchiveAdaptor.openArchiveForRead(Mockito.anyString())).thenReturn(readHandle);
    when(writeableArchiveAdaptor.openArchiveForWrite(temporaryArchiveFile.capture()))
        .thenReturn(writeHandle);
    when(fileTypeAdaptor.getArchiveAdaptorFor(Mockito.any(ArchiveType.class)))
        .thenReturn(writeableArchiveAdaptor);
    when(readableArchiveAdaptor.getEntries(Mockito.any(ArchiveReadHandle.class)))
        .thenReturn(archiveEntryList);
    when(fileTypeAdaptor.getContentAdaptorFor(Mockito.anyString(), Mockito.any(byte[].class)))
        .thenReturn(contentAdaptor);
    when(archiveEntry.getFilename()).thenReturn(TEST_ENTRY_FILENAME);
    when(archiveEntry.getSize()).thenReturn((long) TEST_ARCHIVE_ENTRY_CONTENT.length);
    when(archiveSubdirEntry.getSize()).thenReturn(0L);

    when(fileTypeAdaptor.getArchiveAdaptorFor(Mockito.anyString()))
        .thenReturn(readableArchiveAdaptor);
    when(readableArchiveAdaptor.readEntry(
            Mockito.any(ArchiveReadHandle.class), Mockito.anyString()))
        .thenReturn(TEST_ARCHIVE_ENTRY_CONTENT);
    when(comicFileAdaptor.findAvailableFilename(
            Mockito.anyString(), Mockito.anyString(), Mockito.anyInt(), Mockito.anyString()))
        .thenReturn(TEST_FINAL_FILENAME);

    when(comic.getFile()).thenReturn(comicFile);
    when(comic.getPages()).thenReturn(pageList);
    when(page.getFilename()).thenReturn(TEST_ENTRY_FILENAME);
    pageList.add(page);
    when(comicMetadataWriter.createContent(Mockito.any(Comic.class)))
        .thenReturn(TEST_COMICINFO_XML_CONTENT);
    Mockito.doNothing()
        .when(writeableArchiveAdaptor)
        .writeEntry(writeHandle, "ComicInfo.xml", TEST_COMICINFO_XML_CONTENT);
    Mockito.doNothing()
        .when(writeableArchiveAdaptor)
        .writeEntry(writeHandle, TEST_ENTRY_FILENAME, TEST_ARCHIVE_ENTRY_CONTENT);

    Mockito.doNothing()
        .when(fileAdaptor)
        .moveFile(moveSourceFile.capture(), moveDestinationFile.capture());
  }

  @Test
  void createComic_errorGettingArchiveAdaptor() throws AdaptorException {
    when(fileTypeAdaptor.getArchiveAdaptorFor(Mockito.anyString()))
        .thenThrow(AdaptorException.class);

    assertThrows(AdaptorException.class, () -> adaptor.createComic(TEST_COMIC_FILENAME));
  }

  @Test
  void createComic() throws AdaptorException {
    when(fileTypeAdaptor.getArchiveAdaptorFor(Mockito.anyString()))
        .thenReturn(readableArchiveAdaptor);
    when(readableArchiveAdaptor.getArchiveType()).thenReturn(TEST_ARCHIVE_TYPE);

    final Comic result = adaptor.createComic(TEST_COMIC_FILENAME);

    assertNotNull(result);
    assertEquals(TEST_COMIC_FILENAME, result.getFilename());
    assertSame(TEST_ARCHIVE_TYPE, result.getArchiveType());

    verify(fileTypeAdaptor).getArchiveAdaptorFor(TEST_COMIC_FILENAME);
  }

  @Test
  void load_getArchiveAdaptorThrowsException() throws AdaptorException {
    when(fileTypeAdaptor.getArchiveAdaptorFor(Mockito.anyString()))
        .thenThrow(AdaptorException.class);

    assertThrows(AdaptorException.class, () -> adaptor.load(comic));
  }

  @Test
  void load_openArchiveThrowsException() throws ArchiveAdaptorException {
    when(readableArchiveAdaptor.openArchiveForRead(Mockito.anyString()))
        .thenThrow(ArchiveAdaptorException.class);

    assertThrows(AdaptorException.class, () -> adaptor.load(comic));
  }

  @Test
  void load_getEntriesThrowsException() throws ArchiveAdaptorException {
    when(readableArchiveAdaptor.getEntries(Mockito.any(ArchiveReadHandle.class)))
        .thenThrow(ArchiveAdaptorException.class);

    assertThrows(AdaptorException.class, () -> adaptor.load(comic));
  }

  @Test
  void load_readEntryThrowsException() throws ArchiveAdaptorException {

    archiveEntryList.add(archiveEntry);

    when(readableArchiveAdaptor.readEntry(
            Mockito.any(ArchiveReadHandle.class), Mockito.anyString()))
        .thenThrow(ArchiveAdaptorException.class);

    assertThrows(AdaptorException.class, () -> adaptor.load(comic));
  }

  @Test
  void load_noAdaptorForContent() throws AdaptorException, ArchiveAdaptorException {

    archiveEntryList.add(archiveEntry);

    when(fileTypeAdaptor.getContentAdaptorFor(Mockito.anyString(), Mockito.any(byte[].class)))
        .thenReturn(null);

    adaptor.load(comic);

    verify(readableArchiveAdaptor).openArchiveForRead(TEST_COMIC_FILENAME);
    verify(readableArchiveAdaptor).getEntries(readHandle);
    verify(readableArchiveAdaptor).readEntry(readHandle, TEST_ENTRY_FILENAME);
    verify(fileTypeAdaptor).getContentAdaptorFor(TEST_ENTRY_FILENAME, TEST_ARCHIVE_ENTRY_CONTENT);
  }

  @Test
  void load_contentAdaptorThrowsException() throws ContentAdaptorException {

    archiveEntryList.add(archiveEntry);

    doThrow(ContentAdaptorException.class)
        .when(contentAdaptor)
        .loadContent(Mockito.any(Comic.class), Mockito.anyString(), Mockito.any(byte[].class));

    assertThrows(AdaptorException.class, () -> adaptor.load(comic));
  }

  @Test
  void load_noContent() throws AdaptorException, ArchiveAdaptorException, ContentAdaptorException {
    when(readableArchiveAdaptor.readEntry(
            Mockito.any(ArchiveReadHandle.class), Mockito.anyString()))
        .thenReturn(new byte[0]);

    archiveEntryList.add(archiveEntry);

    adaptor.load(comic);

    verify(readableArchiveAdaptor).openArchiveForRead(TEST_COMIC_FILENAME);
    verify(readableArchiveAdaptor).getEntries(readHandle);
    verify(readableArchiveAdaptor).readEntry(readHandle, TEST_ENTRY_FILENAME);
    verify(contentAdaptor, never())
        .loadContent(Mockito.any(Comic.class), Mockito.anyString(), Mockito.any(byte[].class));
    verify(readableArchiveAdaptor).closeArchiveForRead(readHandle);
  }

  @Test
  void load() throws AdaptorException, ArchiveAdaptorException, ContentAdaptorException {
    archiveEntryList.add(archiveEntry);

    adaptor.load(comic);

    verify(readableArchiveAdaptor).openArchiveForRead(TEST_COMIC_FILENAME);
    verify(readableArchiveAdaptor).getEntries(readHandle);
    verify(readableArchiveAdaptor).readEntry(readHandle, TEST_ENTRY_FILENAME);
    verify(fileTypeAdaptor).getContentAdaptorFor(TEST_ENTRY_FILENAME, TEST_ARCHIVE_ENTRY_CONTENT);
    verify(contentAdaptor).loadContent(comic, TEST_ENTRY_FILENAME, TEST_ARCHIVE_ENTRY_CONTENT);
    verify(readableArchiveAdaptor).closeArchiveForRead(readHandle);
  }

  @Test
  void load_comicWithSubdirs()
      throws AdaptorException, ArchiveAdaptorException, ContentAdaptorException {
    archiveEntryList.add(archiveSubdirEntry);
    archiveEntryList.add(archiveEntry);

    adaptor.load(comic);

    verify(readableArchiveAdaptor).openArchiveForRead(TEST_COMIC_FILENAME);
    verify(readableArchiveAdaptor).getEntries(readHandle);
    verify(readableArchiveAdaptor).readEntry(readHandle, TEST_ENTRY_FILENAME);
    verify(fileTypeAdaptor).getContentAdaptorFor(TEST_ENTRY_FILENAME, TEST_ARCHIVE_ENTRY_CONTENT);
    verify(contentAdaptor).loadContent(comic, TEST_ENTRY_FILENAME, TEST_ARCHIVE_ENTRY_CONTENT);
    verify(readableArchiveAdaptor).closeArchiveForRead(readHandle);
  }

  @Test
  void save_exceptionOnGetReadArchiveType() throws AdaptorException {
    when(fileTypeAdaptor.getArchiveAdaptorFor(TEST_COMIC_FILENAME))
        .thenThrow(AdaptorException.class);

    assertThrows(AdaptorException.class, () -> adaptor.save(comic, TEST_ARCHIVE_TYPE, ""));
  }

  @Test
  void save_exceptionOnOpenArchiveForRead() throws ArchiveAdaptorException {
    when(readableArchiveAdaptor.openArchiveForRead(Mockito.anyString()))
        .thenThrow(ArchiveAdaptorException.class);

    assertThrows(AdaptorException.class, () -> adaptor.save(comic, TEST_ARCHIVE_TYPE, ""));
  }

  @Test
  void save_exceptionOnWriteComicInfo() throws ContentAdaptorException {
    when(comicMetadataWriter.createContent(Mockito.any(Comic.class)))
        .thenThrow(ContentAdaptorException.class);

    assertThrows(AdaptorException.class, () -> adaptor.save(comic, TEST_ARCHIVE_TYPE, ""));
  }

  @Test
  void save() throws AdaptorException, ArchiveAdaptorException {
    archiveEntryList.add(archiveEntry);

    when(readableArchiveAdaptor.getEntries(archiveReadHandleArgumentCaptor.capture()))
        .thenReturn(archiveEntryList);
    when(readableArchiveAdaptor.readEntry(
            Mockito.any(ArchiveReadHandle.class), Mockito.anyString()))
        .thenReturn(TEST_IMAGE_DATA);
    when(fileTypeAdaptor.getContentAdaptorFor(Mockito.anyString(), Mockito.any()))
        .thenReturn(contentAdaptor);
    when(contentAdaptor.getArchiveEntryType()).thenReturn(ArchiveEntryType.FILE);

    adaptor.save(comic, TEST_ARCHIVE_TYPE, "");

    verify(writeableArchiveAdaptor).writeEntry(writeHandle, TEST_ENTRY_FILENAME, TEST_IMAGE_DATA);
  }

  @Test
  void save_imageData() throws AdaptorException, ArchiveAdaptorException {
    archiveEntryList.add(archiveEntry);

    when(readableArchiveAdaptor.getEntries(archiveReadHandleArgumentCaptor.capture()))
        .thenReturn(archiveEntryList);
    when(readableArchiveAdaptor.readEntry(
            Mockito.any(ArchiveReadHandle.class), Mockito.anyString()))
        .thenReturn(TEST_IMAGE_DATA);
    when(fileTypeAdaptor.getContentAdaptorFor(Mockito.anyString(), Mockito.any()))
        .thenReturn(contentAdaptor);
    when(contentAdaptor.getArchiveEntryType()).thenReturn(ArchiveEntryType.IMAGE);

    adaptor.save(comic, TEST_ARCHIVE_TYPE, "");

    verify(writeableArchiveAdaptor).writeEntry(writeHandle, TEST_ENTRY_FILENAME, TEST_IMAGE_DATA);
  }

  @Test
  void save_imageData_withRenameRule() throws AdaptorException, ArchiveAdaptorException {
    archiveEntryList.add(archiveEntry);

    when(readableArchiveAdaptor.getEntries(archiveReadHandleArgumentCaptor.capture()))
        .thenReturn(archiveEntryList);
    when(readableArchiveAdaptor.readEntry(
            Mockito.any(ArchiveReadHandle.class), Mockito.anyString()))
        .thenReturn(TEST_IMAGE_DATA);
    when(fileTypeAdaptor.getContentAdaptorFor(Mockito.anyString(), Mockito.any()))
        .thenReturn(contentAdaptor);
    when(page.getFilename()).thenReturn(TEST_ENTRY_FILENAME, TEST_RENAMED_PAGE);
    when(contentAdaptor.getArchiveEntryType()).thenReturn(ArchiveEntryType.IMAGE);
    when(comicPageAdaptor.createFilenameFromRule(
            Mockito.anyString(), Mockito.anyString(), Mockito.anyInt(), Mockito.anyInt()))
        .thenReturn(TEST_RENAMED_PAGE);

    adaptor.save(comic, TEST_ARCHIVE_TYPE, TEST_RENAME_RULE);

    verify(writeableArchiveAdaptor).writeEntry(writeHandle, TEST_RENAMED_PAGE, TEST_IMAGE_DATA);
  }

  @Test
  void saveMetadataFile_metadataAdaptorException() throws ContentAdaptorException {
    when(comic.getFilename()).thenReturn(testRealComicFile);

    when(comicMetadataWriter.createContent(Mockito.any(Comic.class)))
        .thenThrow(ContentAdaptorException.class);

    assertThrows(AdaptorException.class, () -> adaptor.saveMetadataFile(comic));
  }

  @Test
  void saveMetadataFile() throws ContentAdaptorException, AdaptorException {
    when(comic.getFilename()).thenReturn(testRealComicFile);

    when(comicMetadataWriter.createContent(Mockito.any(Comic.class)))
        .thenReturn(TEST_COMICINFO_XML_CONTENT);

    adaptor.saveMetadataFile(comic);

    assertTrue(new File(testRealComicMetadataFile).exists());

    verify(comicMetadataWriter).createContent(comic);
  }

  @Test
  void deleteMetadataFile() {
    Mockito.doNothing().when(fileAdaptor).deleteFile(deleteFileArgumentCaptor.capture());
    adaptor.deleteMetadataFile(comic);

    final File deleteFile = deleteFileArgumentCaptor.getValue();
    assertEquals(
        String.format("%s.xml", FilenameUtils.removeExtension(TEST_COMIC_FILENAME)),
        deleteFile.getAbsolutePath());

    verify(fileAdaptor).deleteFile(deleteFile);
  }

  @Test
  void loadPage_exceptionOnGetArchiveAdaptor() throws AdaptorException {
    when(fileTypeAdaptor.getArchiveAdaptorFor(Mockito.anyString()))
        .thenThrow(AdaptorException.class);

    assertThrows(AdaptorException.class, () -> adaptor.loadPageContent(comic, TEST_PAGE_INDEX));
  }

  @Test
  void loadPage_exceptionOnOpenArchive() throws ArchiveAdaptorException {
    when(readableArchiveAdaptor.openArchiveForRead(Mockito.anyString()))
        .thenThrow(ArchiveAdaptorException.class);

    assertThrows(AdaptorException.class, () -> adaptor.loadPageContent(comic, TEST_PAGE_INDEX));
  }

  @Test
  void loadPage() throws AdaptorException, ArchiveAdaptorException {
    final byte[] result = adaptor.loadPageContent(comic, TEST_PAGE_INDEX);

    assertNotNull(result);
    assertSame(TEST_ARCHIVE_ENTRY_CONTENT, result);

    verify(fileTypeAdaptor).getArchiveAdaptorFor(TEST_COMIC_FILENAME);
    verify(readableArchiveAdaptor).openArchiveForRead(TEST_COMIC_FILENAME);
    verify(readableArchiveAdaptor).readEntry(readHandle, TEST_ENTRY_FILENAME);
    verify(readableArchiveAdaptor).closeArchiveForRead(readHandle);
  }

  @Test
  void loadCover_exceptionOnGetArchiveAdaptor() throws AdaptorException {
    when(fileTypeAdaptor.getArchiveAdaptorFor(Mockito.anyString()))
        .thenThrow(AdaptorException.class);

    assertThrows(AdaptorException.class, () -> adaptor.loadCover(TEST_COMIC_FILENAME));
  }

  @Test
  void loadCover_exceptionOnOpen() throws ArchiveAdaptorException {
    when(readableArchiveAdaptor.openArchiveForRead(Mockito.anyString()))
        .thenThrow(ArchiveAdaptorException.class);

    assertThrows(AdaptorException.class, () -> adaptor.loadCover(TEST_COMIC_FILENAME));
  }

  @Test
  void loadCover_exceptionOnGetEntries() throws ArchiveAdaptorException {
    when(readableArchiveAdaptor.getEntries(Mockito.any(ArchiveReadHandle.class)))
        .thenThrow(ArchiveAdaptorException.class);

    assertThrows(AdaptorException.class, () -> adaptor.loadCover(TEST_COMIC_FILENAME));
  }

  @Test
  void loadCover_noImages() throws AdaptorException, ArchiveAdaptorException {
    when(archiveEntry.getArchiveEntryType()).thenReturn(ArchiveEntryType.FILE);

    archiveEntryList.add(archiveEntry);

    final byte[] result = adaptor.loadCover(TEST_COMIC_FILENAME);

    assertNull(result);

    verify(fileTypeAdaptor).getArchiveAdaptorFor(TEST_COMIC_FILENAME);
    verify(readableArchiveAdaptor).openArchiveForRead(TEST_COMIC_FILENAME);
    verify(readableArchiveAdaptor).getEntries(readHandle);

    verify(readableArchiveAdaptor).closeArchiveForRead(readHandle);
  }

  @Test
  void loadCover() throws AdaptorException, ArchiveAdaptorException {
    when(archiveEntry.getArchiveEntryType()).thenReturn(ArchiveEntryType.IMAGE);
    archiveEntryList.add(archiveEntry);

    final byte[] result = adaptor.loadCover(TEST_COMIC_FILENAME);

    assertNotNull(result);
    assertSame(TEST_ARCHIVE_ENTRY_CONTENT, result);

    verify(fileTypeAdaptor).getArchiveAdaptorFor(TEST_COMIC_FILENAME);
    verify(readableArchiveAdaptor).openArchiveForRead(TEST_COMIC_FILENAME);
    verify(readableArchiveAdaptor).getEntries(readHandle);

    verify(readableArchiveAdaptor).closeArchiveForRead(readHandle);
  }

  @Test
  void loadFileArchive_adaptorException() throws ArchiveAdaptorException {
    when(writeableArchiveAdaptor.openArchiveForRead(Mockito.anyString())).thenReturn(readHandle);
    when(writeableArchiveAdaptor.getEntries(Mockito.any(ArchiveReadHandle.class)))
        .thenThrow(ArchiveAdaptorException.class);

    assertThrows(AdaptorException.class, () -> adaptor.loadFile(comic, TEST_MISSING_FILE));
  }

  @Test
  void loadFile_notFound() throws AdaptorException, ArchiveAdaptorException {
    archiveEntryList.add(archiveEntry);

    when(writeableArchiveAdaptor.getEntries(Mockito.any(ArchiveReadHandle.class)))
        .thenReturn(archiveEntryList);
    when(writeableArchiveAdaptor.openArchiveForRead(Mockito.anyString())).thenReturn(readHandle);
    when(archiveEntry.getFilename()).thenReturn(TEST_EXISTING_FILE);

    final byte[] result = adaptor.loadFile(comic, TEST_MISSING_FILE);

    assertNull(result);

    verify(writeableArchiveAdaptor).getEntries(readHandle);
    verify(writeableArchiveAdaptor).readEntry(readHandle, TEST_EXISTING_FILE);
  }

  @Test
  void loadFile() throws AdaptorException, ArchiveAdaptorException {
    archiveEntryList.add(archiveEntry);

    when(writeableArchiveAdaptor.getEntries(Mockito.any(ArchiveReadHandle.class)))
        .thenReturn(archiveEntryList);
    when(writeableArchiveAdaptor.openArchiveForRead(Mockito.anyString())).thenReturn(readHandle);
    when(archiveEntry.getFilename()).thenReturn(TEST_EXISTING_FILE);
    when(writeableArchiveAdaptor.readEntry(
            Mockito.any(ArchiveReadHandle.class), Mockito.anyString()))
        .thenReturn(TEST_COMICINFO_XML_CONTENT);

    final byte[] result = adaptor.loadFile(comic, TEST_EXISTING_FILE);

    assertNotNull(result);
    assertSame(TEST_COMICINFO_XML_CONTENT, result);

    verify(writeableArchiveAdaptor).getEntries(readHandle);
    verify(writeableArchiveAdaptor).readEntry(readHandle, TEST_EXISTING_FILE);
  }

  @Test
  void sortPages() {
    adaptor.sortPages(comic);

    verify(comic, Mockito.atLeast(pageList.size())).getPages();
  }
}

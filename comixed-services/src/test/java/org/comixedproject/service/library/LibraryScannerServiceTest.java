/*
 * ComiXed - A digital comic book library management application.
 * Copyright (C) 2024, The ComiXed Project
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

package org.comixedproject.service.library;

import static java.nio.file.StandardWatchEventKinds.*;
import static org.comixedproject.service.admin.ConfigurationService.CFG_LIBRARY_ROOT_DIRECTORY;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.io.IOException;
import java.nio.file.*;
import java.util.HashSet;
import java.util.Set;
import org.comixedproject.service.admin.ConfigurationService;
import org.comixedproject.service.comicbooks.OldComicService;
import org.comixedproject.service.comicfiles.ComicFileService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class LibraryScannerServiceTest {
  private static final String TEST_RELATIVE_FILENAME = "example.cbz";

  @InjectMocks private LibraryScannerService scanner;
  @TempDir Path tempDir;
  @Mock private ConfigurationService configurationService;
  @Mock private OldComicService comicService;
  @Mock private ComicFileService comicFileService;
  @Mock private WatchService watchService;
  @Mock private WatchKey key;
  @Mock private Path watchEventPath;
  @Mock private WatchEvent<Path> watchEvent;
  @Mock private Path keyWatchablePath;
  @Mock private Path resolvedPath;

  private Set<String> missingComicSet = new HashSet<>();
  private Set<String> notMissingComicSet = new HashSet<>();

  private String testRootDirectory;
  private String testComicFilename;
  private String testMissingComicFilename;

  @BeforeEach
  void setUp() throws IOException {
    testRootDirectory = tempDir.toAbsolutePath().toString();
    testComicFilename = tempDir.resolve("example.cbz").toAbsolutePath().toString();
    testMissingComicFilename = testComicFilename + "-not-found";

    Files.createFile(Path.of(testComicFilename));

    when(configurationService.getOptionValue(anyString())).thenReturn(testRootDirectory);

    missingComicSet.add(testComicFilename);
    missingComicSet.add(testMissingComicFilename);
    when(comicService.getAllComicsByMissingFlag(true)).thenReturn(missingComicSet);

    notMissingComicSet.add(testComicFilename);
    notMissingComicSet.add(testMissingComicFilename);
    when(comicService.getAllComicsByMissingFlag(false)).thenReturn(notMissingComicSet);

    when(resolvedPath.toString()).thenReturn(testComicFilename);
    when(keyWatchablePath.resolve(any(Path.class))).thenReturn(resolvedPath);
    when(key.watchable()).thenReturn(keyWatchablePath);
    when(watchEventPath.toString()).thenReturn(TEST_RELATIVE_FILENAME);
    when(watchEvent.context()).thenReturn(watchEventPath);
    when(comicService.filenameFound(anyString())).thenReturn(true);
  }

  @AfterEach
  void tearDown() throws IOException {
    if (scanner.watchService != null) {
      scanner.stopWatching();
    }
  }

  @Test
  void afterPropertiesSet() throws Exception {
    scanner.afterPropertiesSet();

    assertNotNull(scanner.watchService);

    verify(configurationService).addConfigurationChangedListener(scanner);
  }

  @Test
  void optionChanged_directoryIsEmpty() {
    scanner.rootDirectory = null;

    scanner.optionChanged(CFG_LIBRARY_ROOT_DIRECTORY, "");

    assertNull(scanner.rootDirectory);
    assertNull(scanner.watchService);

    verify(comicService, never()).markComicAsFound(anyString());
    verify(comicService, never()).markComicAsMissing(anyString());
  }

  @Test
  void optionChanged_fileNotDirectory() {
    scanner.rootDirectory = null;

    scanner.optionChanged(CFG_LIBRARY_ROOT_DIRECTORY, testComicFilename);

    assertNull(scanner.rootDirectory);
    assertNull(scanner.watchService);

    verify(comicService, never()).markComicAsFound(anyString());
    verify(comicService, never()).markComicAsMissing(anyString());
  }

  @Test
  void optionChanged() {
    scanner.rootDirectory = null;

    scanner.optionChanged(CFG_LIBRARY_ROOT_DIRECTORY, testRootDirectory);

    assertEquals(testRootDirectory, scanner.rootDirectory);
    assertNotNull(scanner.watchService);

    verify(comicService).markComicAsFound(testComicFilename);
    verify(comicService).markComicAsMissing(testMissingComicFilename);
  }

  @Test
  void watchDirectory_fileNotDirectory() throws IOException, InterruptedException {
    scanner.watchService = watchService;

    scanner.watchDirectory(testRootDirectory.substring(0, testRootDirectory.length() - 1));

    assertNull(scanner.watchService);

    verify(watchService).close();
  }

  @Test
  void processWatchEvent_entrycreate_notInLibrary() throws IOException {
    when(watchEvent.kind()).thenReturn(ENTRY_CREATE);
    when(comicService.filenameFound(anyString())).thenReturn(false);

    scanner.processWatchEvent(key, watchEvent);

    verify(comicService).filenameFound(testComicFilename);
    verify(comicFileService).discoverComicFile(testComicFilename);
  }

  @Test
  void processWatchEvent_entrycreate_inLibrary() throws IOException {
    when(watchEvent.kind()).thenReturn(ENTRY_CREATE);
    when(comicService.filenameFound(anyString())).thenReturn(true);

    scanner.processWatchEvent(key, watchEvent);

    verify(comicService).filenameFound(testComicFilename);
    verify(comicService).markComicAsFound(testComicFilename);
  }

  @Test
  void processWatchEvent_fileDeleted() throws IOException {
    when(watchEvent.kind()).thenReturn(ENTRY_DELETE);

    scanner.processWatchEvent(key, watchEvent);

    verify(comicService).markComicAsMissing(testComicFilename);
  }

  @Test
  void processWatchEvent_fileModified() throws IOException {
    when(watchEvent.kind()).thenReturn(ENTRY_MODIFY);

    scanner.processWatchEvent(key, watchEvent);

    verify(comicService).filenameFound(testComicFilename);
    verify(comicService).markComicAsFound(testComicFilename);
  }

  @Test
  void processWatchEvent_fileCreated() throws IOException {
    when(watchEvent.kind()).thenReturn(ENTRY_CREATE);

    scanner.processWatchEvent(key, watchEvent);

    verify(comicService).filenameFound(testComicFilename);
    verify(comicService).markComicAsFound(testComicFilename);
  }
}

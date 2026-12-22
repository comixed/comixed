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

package org.comixedproject.adaptors.file;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class FileAdaptorTest {
  @TempDir Path tempDir;

  private File testDeletableFile;
  private File testFile1;
  private File testFile1NameUpperCase;
  private File testNotFile1;

  @InjectMocks private FileAdaptor adaptor;

  @BeforeEach
  void setUp() throws IOException {
    testDeletableFile = tempDir.resolve("deletable-file").toFile();
    testFile1 = tempDir.resolve("test-file-1.txt").toFile();
    testFile1NameUpperCase = new File(testFile1.getAbsolutePath().toUpperCase());
    testNotFile1 = new File(testFile1.getAbsolutePath());

    Files.writeString(testDeletableFile.toPath(), "Here is some content");
  }

  @Test
  void testDeleteFile() {
    adaptor.deleteFile(testDeletableFile);

    assertFalse(testDeletableFile.exists());
  }

  @Test
  void testSameFile() {
    assertTrue(adaptor.sameFile(testFile1, testFile1));
  }

  @Test
  void testSameFileNotSameFile() {
    assertTrue(adaptor.sameFile(testFile1, testNotFile1));
  }

  @Test
  void testSameFileForWindows() {
    // since windows is case insensitive, this test ensures that both Windows and *nix are doing
    // what we expect
    final boolean result = adaptor.sameFile(testFile1, testFile1NameUpperCase);

    if (File.separatorChar == '\\') {
      assertTrue(result);
    } else {
      assertFalse(result);
    }
  }
}

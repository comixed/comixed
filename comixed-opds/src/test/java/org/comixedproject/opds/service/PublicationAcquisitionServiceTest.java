/*
 * ComiXed - A digital comic book library management application.
 * Copyright (C) 2026, The ComiXed Project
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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.File;
import java.util.Optional;
import java.util.UUID;
import org.comixedproject.model.archives.ArchiveType;
import org.comixedproject.model.comicbooks.Comic;
import org.comixedproject.opds.model.PublicationAcquisition;
import org.comixedproject.service.comicbooks.ComicService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PublicationAcquisitionServiceTest {
  private static final UUID TEST_PUBLICATION_ID =
      UUID.fromString("b1f05a17-8a5b-4d92-9e4a-000000000001");
  private static final String TEST_FILENAME = "Test Comic.cbz";
  private static final long TEST_CONTENT_LENGTH = 12345L;

  @InjectMocks private PublicationAcquisitionService service;
  @Mock private ComicService comicService;
  @Mock private Comic comic;
  @Mock private File file;

  @Test
  void findByPublicationId_found() {
    when(comicService.findByUuid(TEST_PUBLICATION_ID)).thenReturn(Optional.of(comic));
    when(comic.getUuid()).thenReturn(TEST_PUBLICATION_ID);
    when(comic.getFile()).thenReturn(file);
    when(comic.getBaseFilename()).thenReturn(TEST_FILENAME);
    when(comic.getArchiveType()).thenReturn(ArchiveType.CBZ);
    when(file.length()).thenReturn(TEST_CONTENT_LENGTH);

    final Optional<PublicationAcquisition> result =
        service.findByPublicationId(TEST_PUBLICATION_ID);

    assertTrue(result.isPresent());

    final PublicationAcquisition acquisition = result.get();
    assertEquals(TEST_PUBLICATION_ID, acquisition.publicationId());
    assertSame(file, acquisition.file());
    assertEquals(TEST_FILENAME, acquisition.filename());
    assertEquals(ArchiveType.CBZ.getMimeType(), acquisition.mediaType());
    assertEquals(TEST_CONTENT_LENGTH, acquisition.contentLength());

    verify(comicService).findByUuid(TEST_PUBLICATION_ID);
  }

  @Test
  void findByPublicationId_notFound() {
    when(comicService.findByUuid(TEST_PUBLICATION_ID)).thenReturn(Optional.empty());

    final Optional<PublicationAcquisition> result =
        service.findByPublicationId(TEST_PUBLICATION_ID);

    assertTrue(result.isEmpty());

    verify(comicService).findByUuid(TEST_PUBLICATION_ID);
  }
}

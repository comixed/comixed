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

package org.comixedproject.opds.rest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

import java.io.File;
import java.nio.file.Files;
import java.util.Optional;
import java.util.UUID;
import org.comixedproject.opds.model.PublicationAcquisition;
import org.comixedproject.opds.service.PublicationAcquisitionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class PublicationAcquisitionControllerTest {
  private static final UUID PUBLICATION_ID =
      UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");

  private static final String FILENAME = "batman-001.cbz";
  private static final String MEDIA_TYPE = "application/vnd.comicbook+zip";

  @Mock private PublicationAcquisitionService publicationAcquisitionService;

  @InjectMocks private PublicationAcquisitionController controller;

  @TempDir File temporaryDirectory;

  @Test
  void getPublicationFile() throws Exception {
    final File archive = new File(this.temporaryDirectory, FILENAME);
    Files.write(archive.toPath(), new byte[] {1, 2, 3, 4});

    final PublicationAcquisition acquisition =
        new PublicationAcquisition(PUBLICATION_ID, archive, FILENAME, MEDIA_TYPE, archive.length());

    when(this.publicationAcquisitionService.findByPublicationId(PUBLICATION_ID))
        .thenReturn(Optional.of(acquisition));

    final ResponseEntity<?> response = this.controller.getPublicationFile(PUBLICATION_ID);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertInstanceOf(FileSystemResource.class, response.getBody());
    assertEquals(MEDIA_TYPE, response.getHeaders().getContentType().toString());
    assertEquals(4L, response.getHeaders().getContentLength());
    assertEquals(
        FILENAME,
        ContentDisposition.parse(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION))
            .getFilename());
  }

  @Test
  void getPublicationFileWhenPublicationDoesNotExist() {
    when(this.publicationAcquisitionService.findByPublicationId(PUBLICATION_ID))
        .thenReturn(Optional.empty());

    final ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class,
            () -> this.controller.getPublicationFile(PUBLICATION_ID));

    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
  }

  @Test
  void getPublicationFileWhenArchiveDoesNotExist() {
    final File archive = new File(this.temporaryDirectory, FILENAME);
    final PublicationAcquisition acquisition =
        new PublicationAcquisition(PUBLICATION_ID, archive, FILENAME, MEDIA_TYPE, 100L);

    when(this.publicationAcquisitionService.findByPublicationId(PUBLICATION_ID))
        .thenReturn(Optional.of(acquisition));

    final ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class,
            () -> this.controller.getPublicationFile(PUBLICATION_ID));

    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
  }
}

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

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import lombok.extern.log4j.Log4j2;
import org.comixedproject.opds.model.PublicationAcquisition;
import org.comixedproject.opds.service.PublicationAcquisitionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;

/**
 * <code>PublicationAcquisitionController</code> provides publication archive downloads.
 *
 * @author Darryl L. Pierce
 */
@Controller
@Log4j2
@RequestMapping("/opds/publications")
public class PublicationAcquisitionController {
  @Autowired private PublicationAcquisitionService publicationAcquisitionService;

  @GetMapping("/{publicationId}/file")
  public ResponseEntity<Resource> getPublicationFile(@PathVariable UUID publicationId) {
    final PublicationAcquisition acquisition =
        this.publicationAcquisitionService
            .findByPublicationId(publicationId)
            .orElseThrow(
                () ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Publication not found: " + publicationId));

    if (!acquisition.file().isFile() || !acquisition.file().canRead()) {
      throw new ResponseStatusException(
          HttpStatus.NOT_FOUND, "Publication archive not found: " + publicationId);
    }

    final HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.parseMediaType(acquisition.mediaType()));
    headers.setContentLength(acquisition.contentLength());
    headers.setContentDisposition(
        ContentDisposition.attachment()
            .filename(acquisition.filename(), StandardCharsets.UTF_8)
            .build());

    return ResponseEntity.ok().headers(headers).body(new FileSystemResource(acquisition.file()));
  }
}

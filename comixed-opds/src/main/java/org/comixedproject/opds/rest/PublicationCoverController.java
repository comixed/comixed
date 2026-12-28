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

import java.util.UUID;
import lombok.extern.log4j.Log4j2;
import org.comixedproject.service.comicpages.ComicPageException;
import org.comixedproject.service.comicpages.PageCacheService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;

/**
 * <code>PublicationCoverController</code> provides publication cover images.
 *
 * @author Darryl L. Pierce
 */
@Controller
@Log4j2
@RequestMapping("/opds/publications")
public class PublicationCoverController {
  @Autowired private PageCacheService pageCacheService;

  @GetMapping("/{publicationId}/cover")
  public ResponseEntity<byte[]> getPublicationCover(@PathVariable UUID publicationId)
      throws ComicPageException {
    log.debug("Getting publication cover: {}", publicationId);

    return this.pageCacheService
        .getCoverPageContent(publicationId)
        .orElseThrow(
            () ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Publication not found: " + publicationId));
  }
}

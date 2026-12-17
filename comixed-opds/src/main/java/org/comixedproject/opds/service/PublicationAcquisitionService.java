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

import java.util.Optional;
import java.util.UUID;
import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.comixedproject.model.comicbooks.Comic;
import org.comixedproject.opds.model.PublicationAcquisition;
import org.comixedproject.service.comicbooks.ComicService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * <code>PublicationAcquisitionService</code> provides methods for providing publications to feeds.
 *
 * @author Darryl L. Pierce
 */
@Service
@Log4j2
@Transactional(readOnly = true)
public class PublicationAcquisitionService {
  @Autowired private ComicService comicService;

  public Optional<PublicationAcquisition> findByPublicationId(@NonNull final UUID publicationId) {
    return this.comicService.findByUuid(publicationId).map(this::createAcquisition);
  }

  private PublicationAcquisition createAcquisition(final Comic comic) {
    return new PublicationAcquisition(
        comic.getUuid(),
        comic.getFile(),
        comic.getBaseFilename(),
        comic.getArchiveType().getMimeType(),
        comic.getFile().length());
  }
}

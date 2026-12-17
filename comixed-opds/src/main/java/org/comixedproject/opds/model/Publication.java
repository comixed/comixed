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

package org.comixedproject.opds.model;

import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.extern.log4j.Log4j2;
import org.comixedproject.model.archives.ArchiveType;

@Log4j2
public record Publication(
    UUID id,
    String title,
    String description,
    String publisher,
    String imprint,
    String series,
    String volume,
    String issueNumber,
    String sortName,
    Date coverDate,
    Date storeDate,
    Date addedDate,
    Date lastModifiedDate,
    ArchiveType archiveType,
    Integer pageCount,
    Map<String, List<String>> metadata) {

  public Publication {
    Objects.requireNonNull(id);
    Objects.requireNonNull(metadata);

    final Map<String, List<String>> immutableMetadata = new LinkedHashMap<>();
    metadata.forEach((key, values) -> immutableMetadata.put(key, List.copyOf(values)));

    metadata = Collections.unmodifiableMap(immutableMetadata);
  }
}

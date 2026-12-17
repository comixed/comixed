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

package org.comixedproject.opds.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.comixedproject.model.comicbooks.Comic;
import org.comixedproject.model.comicbooks.ComicTag;
import org.comixedproject.model.comicbooks.ComicTagType;
import org.comixedproject.opds.model.Publication;
import org.springframework.stereotype.Component;

@Component
@Log4j2
public class PublicationMapper {
  public Publication map(@NonNull final Comic comic) {
    final String title =
        isBlank(comic.getTitle()) ? comic.getBaseFilename() : comic.getTitle().trim();

    return new Publication(
        comic.getUuid(),
        title,
        comic.getDescription(),
        normalize(comic.getPublisher()),
        normalize(comic.getImprint()),
        normalize(comic.getSeries()),
        normalize(comic.getVolume()),
        normalize(comic.getIssueNumber()),
        normalize(comic.getSortName()),
        comic.getCoverDate(),
        comic.getStoreDate(),
        comic.getAddedDate(),
        comic.getLastModifiedDate(),
        comic.getArchiveType(),
        comic.getPageCount(),
        mapMetadata(comic.getTags()));
  }

  private String normalize(final String value) {
    return isBlank(value) ? null : value.trim();
  }

  private boolean isBlank(final String value) {
    return value == null || value.isBlank();
  }

  private Map<String, List<String>> mapMetadata(final Iterable<ComicTag> tags) {
    final Map<ComicTagType, TreeSet<String>> groupedTags = new EnumMap<>(ComicTagType.class);

    for (final ComicTag tag : tags) {
      groupedTags.computeIfAbsent(tag.getType(), ignored -> new TreeSet<>()).add(tag.getValue());
    }

    final Map<String, List<String>> result = new LinkedHashMap<>();

    for (final ComicTagType type : ComicTagType.values()) {
      final TreeSet<String> values = groupedTags.get(type);
      if (values != null) {
        result.put(type.getOpdsValue(), new ArrayList<>(values));
      }
    }

    return Collections.unmodifiableMap(result);
  }
}

/*
 * ComiXed - A digital comic book library management application.
 * Copyright (C) 2026 The ComiXed Project.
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

package org.comixedproject.service.comicbooks;

import java.util.HashMap;
import java.util.Map;
import lombok.extern.log4j.Log4j2;
import org.comixedproject.model.library.DisplayableComic;
import org.springframework.stereotype.Component;

@Component
@Log4j2
public class SortFieldAdaptor {
  final Map<String, String> sortFields = new HashMap<>();

  public SortFieldAdaptor() {
    this.sortFields.put("archive-type", DisplayableComic.FIELD_NAME_ARCHIVE_TYPE);
    this.sortFields.put("comic-state", DisplayableComic.FIELD_NAME_COMIC_STATE);
    this.sortFields.put("comic-type", DisplayableComic.FIELD_NAME_COMIC_TYPE);
    this.sortFields.put("publisher", DisplayableComic.FIELD_NAME_PUBLISHER);
    this.sortFields.put("series", DisplayableComic.FIELD_NAME_SERIES);
    this.sortFields.put("volume", DisplayableComic.FIELD_NAME_VOLUME);
    this.sortFields.put("issue-number", DisplayableComic.FIELD_NAME_SORTABLE_ISSUE_NUMBER);
    this.sortFields.put("page-count", DisplayableComic.FIELD_NAME_PAGE_COUNT);
    this.sortFields.put("added-date", DisplayableComic.FIELD_NAME_ADDED_DATE);
    this.sortFields.put("cover-date", DisplayableComic.FIELD_NAME_COVER_DATE);
    this.sortFields.put("comic-count", DisplayableComic.FIELD_NAME_COMIC_COUNT);
    this.sortFields.put("tag-value", DisplayableComic.FIELD_NAME_TAG_VALUE);
    this.sortFields.put("store-date", DisplayableComic.FIELD_NAME_STORE_DATE);
  }

  /**
   * Returns the field name for the given sort field alias.
   *
   * @param sortField the alias
   * @return the field, or <code>null</code>
   */
  public String fieldFor(final String sortField) {
    return this.sortFields.get(sortField);
  }
}

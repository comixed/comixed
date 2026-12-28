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
import org.springframework.stereotype.Component;

@Component
@Log4j2
public class SortFieldAdaptor {
  final Map<String, String> sortFields = new HashMap<>();

  public SortFieldAdaptor() {
    this.sortFields.put("archive-type", "archiveType");
    this.sortFields.put("comic-state", "state");
    this.sortFields.put("comic-type", "comicType");
    this.sortFields.put("publisher", "publisher");
    this.sortFields.put("series", "series");
    this.sortFields.put("volume", "volume");
    this.sortFields.put("issue-number", "sortableIssueNumber");
    this.sortFields.put("page-count", "pageCount");
    this.sortFields.put("added-date", "addedDate");
    this.sortFields.put("cover-date", "coverDate");
    this.sortFields.put("store-date", "storeDate");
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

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

package org.comixedproject.opds.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

class CatalogNavigationEntryTest {

  @Test
  void createsEntryWithLinks() {
    final CatalogNavigationLink link =
        new CatalogNavigationLink(
            "children",
            "/opds/catalog/publishers",
            "application/opds+json",
            "Publishers",
            CatalogNavigationLink.TargetType.NAVIGATION);

    final CatalogNavigationEntry entry =
        new CatalogNavigationEntry("publishers", "Publishers", null, List.of(link));

    assertEquals("publishers", entry.id());
    assertEquals("Publishers", entry.title());
    assertEquals(List.of(link), entry.links());
  }

  @Test
  void rejectsEntryWithoutLinks() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new CatalogNavigationEntry("publishers", "Publishers", null, List.of()));
  }
}

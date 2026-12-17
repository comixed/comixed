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

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.comixedproject.opds.model.CatalogNavigation;
import org.comixedproject.opds.model.CatalogNavigationEntry;
import org.comixedproject.opds.model.CatalogNavigationLink;
import org.comixedproject.opds.model.OPDS2NavigationFeed;
import org.junit.jupiter.api.Test;

class OPDS2NavigationFeedMapperTest {
  private static final String TEST_TITLE = "Publishers";
  private static final String TEST_SELF_HREF = "/opds/catalog/publishers";
  private static final String TEST_PUBLISHER_HREF = "/opds/catalog/publishers/dc%20comics/series";
  private static final String TEST_PUBLISHER_TITLE = "DC Comics";

  private final OPDS2NavigationFeedMapper mapper = new OPDS2NavigationFeedMapper();

  @Test
  void map() {
    final CatalogNavigation navigation =
        new CatalogNavigation(
            "publishers",
            TEST_TITLE,
            List.of(
                new CatalogNavigationEntry(
                    "dc comics",
                    TEST_PUBLISHER_TITLE,
                    null,
                    List.of(
                        new CatalogNavigationLink(
                            "children",
                            TEST_PUBLISHER_HREF,
                            OPDS2NavigationFeed.MEDIA_TYPE,
                            TEST_PUBLISHER_TITLE,
                            CatalogNavigationLink.TargetType.NAVIGATION)))));

    final OPDS2NavigationFeed result = this.mapper.map(navigation, TEST_SELF_HREF);

    assertEquals(TEST_TITLE, result.metadata().title());
    assertEquals(1, result.links().size());
    assertEquals("self", result.links().getFirst().rel());
    assertEquals(TEST_SELF_HREF, result.links().getFirst().href());
    assertEquals(OPDS2NavigationFeed.MEDIA_TYPE, result.links().getFirst().type());
    assertEquals(1, result.navigation().size());
    assertEquals(TEST_PUBLISHER_HREF, result.navigation().getFirst().href());
    assertEquals("children", result.navigation().getFirst().rel());
    assertEquals(OPDS2NavigationFeed.MEDIA_TYPE, result.navigation().getFirst().type());
    assertEquals(TEST_PUBLISHER_TITLE, result.navigation().getFirst().title());
  }

  @Test
  void mapWhenNavigationIsEmpty() {
    final CatalogNavigation navigation = new CatalogNavigation("publishers", TEST_TITLE, List.of());

    final OPDS2NavigationFeed result = this.mapper.map(navigation, TEST_SELF_HREF);

    assertEquals(TEST_TITLE, result.metadata().title());
    assertEquals(1, result.links().size());
    assertEquals(0, result.navigation().size());
  }

  @Test
  void mapWhenEntryHasMultipleLinks() {
    final CatalogNavigation navigation =
        new CatalogNavigation(
            "publishers",
            TEST_TITLE,
            List.of(
                new CatalogNavigationEntry(
                    "dc comics",
                    TEST_PUBLISHER_TITLE,
                    null,
                    List.of(
                        new CatalogNavigationLink(
                            "children",
                            TEST_PUBLISHER_HREF,
                            OPDS2NavigationFeed.MEDIA_TYPE,
                            TEST_PUBLISHER_TITLE,
                            CatalogNavigationLink.TargetType.NAVIGATION),
                        new CatalogNavigationLink(
                            "alternate",
                            "/alternate",
                            "application/json",
                            TEST_PUBLISHER_TITLE,
                            CatalogNavigationLink.TargetType.NAVIGATION)))));

    final OPDS2NavigationFeed result = this.mapper.map(navigation, TEST_SELF_HREF);

    assertEquals(2, result.navigation().size());
    assertEquals("children", result.navigation().get(0).rel());
    assertEquals("alternate", result.navigation().get(1).rel());
  }

  @Test
  void mapRootIncludesSearchLink() {
    final CatalogNavigation navigation = new CatalogNavigation("root", "Catalog", List.of());

    final OPDS2NavigationFeed result = this.mapper.map(navigation, "/opds/catalog");

    assertEquals(2, result.links().size());
    assertEquals("search", result.links().get(1).rel());
    assertEquals("/opds/catalog/search{?query}", result.links().get(1).href());
    assertEquals(OPDS2NavigationFeed.MEDIA_TYPE, result.links().get(1).type());
    assertEquals(Boolean.TRUE, result.links().get(1).templated());
  }

  @Test
  void mapNonRootDoesNotIncludeSearchLink() {
    final CatalogNavigation navigation = new CatalogNavigation("publishers", TEST_TITLE, List.of());

    final OPDS2NavigationFeed result = this.mapper.map(navigation, TEST_SELF_HREF);

    assertEquals(1, result.links().size());
  }
}

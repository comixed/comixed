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

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.List;
import org.comixedproject.opds.model.CatalogNavigation;
import org.comixedproject.opds.model.CatalogNavigationEntry;
import org.comixedproject.opds.model.CatalogNavigationLink;
import org.comixedproject.opds.model.CatalogNavigationLink.TargetType;
import org.comixedproject.opds.model.OPDS1Feed;
import org.comixedproject.opds.model.OPDS1PublicationFeed;
import org.comixedproject.opds.model.OPDS2NavigationFeed;
import org.junit.jupiter.api.Test;

class OPDS1NavigationFeedMapperTest {
  private static final String TEST_TITLE = "Publishers";
  private static final String TEST_SELF_HREF = "/opds/catalog/publishers";
  private static final String TEST_ROOT_HREF = "/opds/catalog";
  private static final String TEST_PUBLISHER_HREF = "/opds/catalog/publishers/dc%20comics/series";
  private static final String TEST_SERIES_HREF =
      "/opds/catalog/publishers/dc%20comics/series/amazing-spider-man";
  private static final Instant TEST_UPDATED = Instant.parse("2026-12-17T20:00:00Z");

  private final OPDS1NavigationFeedMapper mapper = new OPDS1NavigationFeedMapper();

  @Test
  void map() {
    final CatalogNavigation navigation =
        new CatalogNavigation(
            "publishers",
            TEST_TITLE,
            List.of(
                new CatalogNavigationEntry(
                    "dc comics",
                    "DC Comics",
                    "Browse DC Comics series",
                    List.of(
                        new CatalogNavigationLink(
                            "children",
                            TEST_PUBLISHER_HREF,
                            OPDS2NavigationFeed.MEDIA_TYPE,
                            "DC Comics",
                            TargetType.NAVIGATION)))));

    final OPDS1Feed result =
        this.mapper.map(navigation, TEST_SELF_HREF, TEST_ROOT_HREF, TEST_UPDATED);

    assertEquals(TEST_TITLE, result.title());
    assertEquals(TEST_UPDATED.toString(), result.updated());
    assertEquals("urn:uuid:", result.id().substring(0, 9));
    assertEquals("ComiXed", result.author().name());

    assertEquals(2, result.links().size());
    assertEquals("self", result.links().get(0).relation());
    assertEquals(TEST_SELF_HREF, result.links().get(0).href());
    assertEquals("start", result.links().get(1).relation());
    assertEquals(TEST_ROOT_HREF, result.links().get(1).href());

    assertEquals(OPDS1Feed.MEDIA_TYPE, result.links().get(0).mediaType());
    assertEquals(OPDS1Feed.MEDIA_TYPE, result.links().get(1).mediaType());

    assertEquals(1, result.entries().size());
    assertEquals("DC Comics", result.entries().getFirst().title());
    assertEquals(TEST_UPDATED.toString(), result.entries().getFirst().updated());
    assertEquals("Browse DC Comics series", result.entries().getFirst().content().value());

    assertEquals("subsection", result.entries().getFirst().links().getFirst().relation());
    assertEquals(TEST_PUBLISHER_HREF, result.entries().getFirst().links().getFirst().href());
    assertEquals(OPDS1Feed.MEDIA_TYPE, result.entries().getFirst().links().getFirst().mediaType());
  }

  @Test
  void mapSeriesNavigationUsesNavigationFeedMediaTypeForChildren() {
    final CatalogNavigation navigation =
        new CatalogNavigation(
            "dc comics",
            "DC Comics",
            List.of(
                new CatalogNavigationEntry(
                    "amazing-spider-man",
                    "Amazing Spider-Man",
                    null,
                    List.of(
                        new CatalogNavigationLink(
                            "children",
                            TEST_SERIES_HREF,
                            OPDS2NavigationFeed.MEDIA_TYPE,
                            "Amazing Spider-Man",
                            TargetType.NAVIGATION)))));

    final OPDS1Feed result =
        this.mapper.map(navigation, TEST_PUBLISHER_HREF, TEST_ROOT_HREF, TEST_UPDATED);

    final var link = result.entries().getFirst().links().getFirst();

    assertEquals("subsection", link.relation());
    assertEquals(TEST_SERIES_HREF, link.href());
    assertEquals(OPDS1Feed.MEDIA_TYPE, link.mediaType());

    assertEquals(OPDS1Feed.MEDIA_TYPE, result.links().get(0).mediaType());
    assertEquals(OPDS1Feed.MEDIA_TYPE, result.links().get(1).mediaType());
  }

  @Test
  void mapPublicationTargetUsesAcquisitionFeedMediaType() {
    final CatalogNavigation navigation =
        new CatalogNavigation(
            "all-series",
            "All Comics Series",
            List.of(
                new CatalogNavigationEntry(
                    "amazing-spider-man",
                    "Amazing Spider-Man",
                    null,
                    List.of(
                        new CatalogNavigationLink(
                            "children",
                            TEST_SERIES_HREF,
                            OPDS2NavigationFeed.MEDIA_TYPE,
                            "Amazing Spider-Man",
                            TargetType.PUBLICATIONS)))));

    final OPDS1Feed result =
        this.mapper.map(navigation, "/opds/catalog/all/series", TEST_ROOT_HREF, TEST_UPDATED);

    final var link = result.entries().getFirst().links().getFirst();

    assertEquals("subsection", link.relation());
    assertEquals(TEST_SERIES_HREF, link.href());
    assertEquals(OPDS1PublicationFeed.MEDIA_TYPE, link.mediaType());
  }

  @Test
  void mapWhenNavigationIsEmpty() {
    final CatalogNavigation navigation = new CatalogNavigation("publishers", TEST_TITLE, List.of());

    final OPDS1Feed result =
        this.mapper.map(navigation, TEST_SELF_HREF, TEST_ROOT_HREF, TEST_UPDATED);

    assertEquals(TEST_TITLE, result.title());
    assertTrue(result.entries().isEmpty());

    assertEquals(2, result.links().size());
    assertEquals("self", result.links().get(0).relation());
    assertEquals(TEST_SELF_HREF, result.links().get(0).href());
    assertEquals(OPDS1Feed.MEDIA_TYPE, result.links().get(0).mediaType());

    assertEquals("start", result.links().get(1).relation());
    assertEquals(TEST_ROOT_HREF, result.links().get(1).href());
    assertEquals(OPDS1Feed.MEDIA_TYPE, result.links().get(1).mediaType());
  }

  @Test
  void mapWhenEntryHasNoSummary() {
    final CatalogNavigation navigation =
        new CatalogNavigation(
            "publishers",
            TEST_TITLE,
            List.of(
                new CatalogNavigationEntry(
                    "dc comics",
                    "DC Comics",
                    null,
                    List.of(
                        new CatalogNavigationLink(
                            "children",
                            TEST_PUBLISHER_HREF,
                            OPDS2NavigationFeed.MEDIA_TYPE,
                            "DC Comics",
                            TargetType.NAVIGATION)))));

    final OPDS1Feed result =
        this.mapper.map(navigation, TEST_SELF_HREF, TEST_ROOT_HREF, TEST_UPDATED);

    assertNull(result.entries().getFirst().content());
  }

  @Test
  void mapGeneratesStableIds() {
    final CatalogNavigation navigation = new CatalogNavigation("publishers", TEST_TITLE, List.of());

    final OPDS1Feed first =
        this.mapper.map(navigation, TEST_SELF_HREF, TEST_ROOT_HREF, TEST_UPDATED);
    final OPDS1Feed second =
        this.mapper.map(navigation, TEST_SELF_HREF, TEST_ROOT_HREF, TEST_UPDATED);

    assertNotNull(first.id());
    assertEquals(first.id(), second.id());
  }

  @Test
  void mapRootIncludesSearchLink() {
    final CatalogNavigation navigation = new CatalogNavigation("root", "Catalog", List.of());

    final OPDS1Feed result =
        this.mapper.map(navigation, TEST_ROOT_HREF, TEST_ROOT_HREF, TEST_UPDATED);

    assertEquals(3, result.links().size());

    assertEquals("self", result.links().get(0).relation());
    assertEquals(OPDS1Feed.MEDIA_TYPE, result.links().get(0).mediaType());

    assertEquals("start", result.links().get(1).relation());
    assertEquals(OPDS1Feed.MEDIA_TYPE, result.links().get(1).mediaType());

    assertEquals("search", result.links().get(2).relation());
    assertEquals("/opds/catalog/search.xml", result.links().get(2).href());
    assertEquals("application/opensearchdescription+xml", result.links().get(2).mediaType());
  }

  @Test
  void mapNonRootDoesNotIncludeSearchLink() {
    final CatalogNavigation navigation = new CatalogNavigation("publishers", TEST_TITLE, List.of());

    final OPDS1Feed result =
        this.mapper.map(navigation, TEST_SELF_HREF, TEST_ROOT_HREF, TEST_UPDATED);

    assertEquals(2, result.links().size());
  }
}

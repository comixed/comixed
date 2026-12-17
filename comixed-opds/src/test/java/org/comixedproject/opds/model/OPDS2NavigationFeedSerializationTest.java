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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class OPDS2NavigationFeedSerializationTest {
  private static final String SEARCH_TEMPLATE = "/opds/catalog/search{?query}";
  private static final String SELF_HREF = "/opds/catalog";
  private static final String PUBLISHER_HREF = "/opds/catalog/publishers/dc%20comics/series";

  @Test
  void writeValueAsString() throws Exception {
    final OPDS2NavigationFeed feed =
        new OPDS2NavigationFeed(
            new OPDS2FeedMetadata("Catalog"),
            List.of(
                new OPDS2Link(SELF_HREF, "self", OPDS2NavigationFeed.MEDIA_TYPE, null),
                new OPDS2Link(
                    SEARCH_TEMPLATE, "search", OPDS2NavigationFeed.MEDIA_TYPE, null, true)),
            List.of(
                new OPDS2Link(
                    PUBLISHER_HREF, "children", OPDS2NavigationFeed.MEDIA_TYPE, "DC Comics")));

    final JsonMapper mapper = JsonMapper.builder().build();
    final String json = mapper.writeValueAsString(feed);
    final JsonNode root = mapper.readTree(json);

    final JsonNode links = root.get("links");
    assertNotNull(links);
    assertEquals(2, links.size());

    final JsonNode selfLink = links.get(0);
    assertEquals(SELF_HREF, selfLink.get("href").asString());
    assertEquals("self", selfLink.get("rel").asString());
    assertEquals(OPDS2NavigationFeed.MEDIA_TYPE, selfLink.get("type").asString());
    assertFalse(selfLink.has("templated"));

    final JsonNode searchLink = links.get(1);
    assertEquals(SEARCH_TEMPLATE, searchLink.get("href").asString());
    assertEquals("search", searchLink.get("rel").asString());
    assertEquals(OPDS2NavigationFeed.MEDIA_TYPE, searchLink.get("type").asString());
    assertEquals(true, searchLink.get("templated").asBoolean());

    final JsonNode navigation = root.get("navigation");
    assertNotNull(navigation);
    assertEquals(1, navigation.size());

    final JsonNode publisherLink = navigation.get(0);
    assertEquals(PUBLISHER_HREF, publisherLink.get("href").asString());
    assertEquals("children", publisherLink.get("rel").asString());
    assertEquals("DC Comics", publisherLink.get("title").asString());
    assertFalse(publisherLink.has("templated"));
  }
}

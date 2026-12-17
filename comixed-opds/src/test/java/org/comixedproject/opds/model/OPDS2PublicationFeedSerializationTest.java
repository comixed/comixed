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

class OPDS2PublicationFeedSerializationTest {
  private static final String TEST_PUBLICATION_UUID = "123e4567-e89b-12d3-a456-426614174001";
  private static final String TEST_PUBLICATION_ID = "urn:uuid:" + TEST_PUBLICATION_UUID;
  private static final String TEST_PUBLICATION_HREF =
      "/opds/catalog/publications/" + TEST_PUBLICATION_UUID;
  private static final String TEST_ACQUISITION_HREF =
      "/opds/publications/" + TEST_PUBLICATION_UUID + "/file";
  private static final String TEST_MEDIA_TYPE = "application/vnd.comicbook+zip";
  private static final String TEST_FILENAME = "amazing-spider-man-001.cbz";
  private static final long TEST_LENGTH = 102400L;

  @Test
  void writeValueAsString() throws Exception {
    final var feed =
        new OPDS2PublicationFeed(
            new OPDS2PublicationFeedMetadata("Marvel - Amazing Spider-Man V2026", 45, 20, 1),
            List.of(
                new OPDS2Link(
                    "/opds/catalog/publishers/Marvel/series/Amazing%20Spider-Man%20V2026",
                    "self", OPDS2PublicationFeed.MEDIA_TYPE, null),
                new OPDS2Link("/opds/catalog", "start", OPDS2NavigationFeed.MEDIA_TYPE, null),
                new OPDS2Link(
                    "/opds/catalog/publishers/Marvel/series/Amazing%20Spider-Man%20V2026?page=2",
                    "next", OPDS2PublicationFeed.MEDIA_TYPE, null)),
            List.of(
                new OPDS2Publication(
                    new OPDS2PublicationMetadata(
                        "Amazing Spider-Man #1",
                        TEST_PUBLICATION_ID,
                        "The beginning of a new adventure.",
                        new OPDS2Contributor("Marvel"),
                        new OPDS2Series("Amazing Spider-Man V2026"),
                        "1",
                        "2026-12-17T12:00:00Z"),
                    List.of(
                        new OPDS2PublicationLink(
                            TEST_PUBLICATION_HREF, "self", OPDS2Publication.MEDIA_TYPE, null, null),
                        new OPDS2PublicationLink(
                            TEST_ACQUISITION_HREF,
                            "http://opds-spec.org/acquisition",
                            TEST_MEDIA_TYPE,
                            TEST_FILENAME,
                            TEST_LENGTH)))));

    final JsonMapper mapper = JsonMapper.builder().build();
    final String json = mapper.writeValueAsString(feed);
    final JsonNode root = mapper.readTree(json);

    final JsonNode metadata = root.get("metadata");
    assertNotNull(metadata);
    assertEquals("Marvel - Amazing Spider-Man V2026", metadata.get("title").asString());
    assertEquals(45, metadata.get("numberOfItems").asInt());
    assertEquals(20, metadata.get("itemsPerPage").asInt());
    assertEquals(1, metadata.get("currentPage").asInt());

    final JsonNode feedLinks = root.get("links");
    assertNotNull(feedLinks);
    assertEquals(3, feedLinks.size());

    assertEquals("self", feedLinks.get(0).get("rel").asString());
    assertEquals(OPDS2PublicationFeed.MEDIA_TYPE, feedLinks.get(0).get("type").asString());
    assertEquals("next", feedLinks.get(2).get("rel").asString());

    final JsonNode publications = root.get("publications");
    assertNotNull(publications);
    assertEquals(1, publications.size());

    final JsonNode publication = publications.get(0);
    final JsonNode publicationMetadata = publication.get("metadata");
    assertNotNull(publicationMetadata);

    assertEquals("Amazing Spider-Man #1", publicationMetadata.get("title").asString());
    assertEquals(TEST_PUBLICATION_ID, publicationMetadata.get("identifier").asString());
    assertEquals(
        "The beginning of a new adventure.", publicationMetadata.get("description").asString());
    assertEquals("Marvel", publicationMetadata.get("publisher").get("name").asString());
    assertEquals(
        "Amazing Spider-Man V2026", publicationMetadata.get("series").get("name").asString());
    assertEquals("1", publicationMetadata.get("issueNumber").asString());
    assertEquals("2026-12-17T12:00:00Z", publicationMetadata.get("modified").asString());

    final JsonNode publicationLinks = publication.get("links");
    assertNotNull(publicationLinks);
    assertEquals(2, publicationLinks.size());

    final JsonNode selfLink = publicationLinks.get(0);
    assertEquals(TEST_PUBLICATION_HREF, selfLink.get("href").asString());
    assertEquals("self", selfLink.get("rel").asString());
    assertEquals(OPDS2Publication.MEDIA_TYPE, selfLink.get("type").asString());
    assertFalse(selfLink.has("size"));

    final JsonNode acquisitionLink = publicationLinks.get(1);
    assertEquals(TEST_ACQUISITION_HREF, acquisitionLink.get("href").asString());
    assertEquals("http://opds-spec.org/acquisition", acquisitionLink.get("rel").asString());
    assertEquals(TEST_MEDIA_TYPE, acquisitionLink.get("type").asString());
    assertEquals(TEST_FILENAME, acquisitionLink.get("title").asString());
    assertEquals(TEST_LENGTH, acquisitionLink.get("size").asLong());
    assertFalse(acquisitionLink.has("properties"));

    assertFalse(publicationMetadata.has("imprint"));
  }
}

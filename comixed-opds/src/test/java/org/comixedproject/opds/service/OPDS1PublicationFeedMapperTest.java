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

import java.io.File;
import java.io.StringReader;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import javax.xml.parsers.DocumentBuilderFactory;
import org.comixedproject.opds.model.OPDS1Feed;
import org.comixedproject.opds.model.OPDS1Link;
import org.comixedproject.opds.model.OPDS1PublicationEntry;
import org.comixedproject.opds.model.OPDS1PublicationFeed;
import org.comixedproject.opds.model.Publication;
import org.comixedproject.opds.model.PublicationAcquisition;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import tools.jackson.dataformat.xml.XmlMapper;

class OPDS1PublicationFeedMapperTest {
  private static final String ATOM_NAMESPACE = OPDS1Feed.ATOM_NAMESPACE;
  private static final String DC_NAMESPACE = OPDS1PublicationEntry.DC_NAMESPACE;

  private static final String SELF_HREF = "/opds/catalog/publishers/Marvel/series/Farkle";
  private static final String START_HREF = "/opds/catalog";
  private static final Instant UPDATED = Instant.parse("2026-12-17T12:00:00Z");

  private static final String IMAGE_RELATION = "http://opds-spec.org/image";
  private static final String ACQUISITION_RELATION = "http://opds-spec.org/acquisition";
  private static final String ARCHIVE_MEDIA_TYPE = "application/vnd.comicbook+zip";

  private final OPDS1PublicationFeedMapper mapper = new OPDS1PublicationFeedMapper();
  private final XmlMapper xmlMapper = XmlMapper.builder().build();

  @Test
  void mapPublicationMetadataAndAcquisition() {
    UUID publicationId = UUID.randomUUID();
    Instant modified = Instant.parse("2026-12-17T12:30:00Z");

    Publication publication =
        new Publication(
            publicationId,
            "Farkle #1",
            "The first issue of Farkle.",
            "Marvel",
            "Marvel Knights",
            "Farkle",
            "2026",
            "1",
            "Farkle 1",
            null,
            null,
            null,
            Date.from(modified),
            null,
            32,
            Map.of("characters", List.of("Farkle")));

    PublicationAcquisition acquisition = createAcquisition(publicationId);

    Page<Publication> page = new PageImpl<>(List.of(publication), PageRequest.of(0, 20), 1);

    OPDS1PublicationFeed feed =
        mapper.map(
            page, "Farkle", SELF_HREF, START_HREF, UPDATED, Map.of(publicationId, acquisition));

    assertNotNull(feed);
    assertTrue(feed.id().startsWith("urn:uuid:"));
    assertEquals("Farkle", feed.title());
    assertEquals(UPDATED.toString(), feed.updated());
    assertEquals("ComiXed", feed.author().name());

    assertEquals(1, feed.entries().size());

    OPDS1PublicationEntry entry = feed.entries().getFirst();

    assertTrue(entry.id().startsWith("urn:uuid:"));
    assertEquals("Farkle #1", entry.title());
    assertEquals("2026-12-17T12:30:00Z", entry.updated());
    assertEquals("The first issue of Farkle.", entry.summary().value());
    assertEquals("text", entry.summary().type());
    assertEquals("Marvel", entry.publisher());
    assertEquals("Farkle V2026", entry.series());
    assertEquals(publicationId.toString(), entry.identifier());

    assertEquals(2, entry.links().size());

    OPDS1Link coverLink = entry.links().getFirst();

    assertEquals("/opds/publications/" + publicationId + "/cover", coverLink.href());
    assertEquals(IMAGE_RELATION, coverLink.relation());
    assertNull(coverLink.mediaType());

    OPDS1Link acquisitionLink = entry.links().get(1);

    assertEquals("/opds/publications/" + publicationId + "/file", acquisitionLink.href());
    assertEquals(ACQUISITION_RELATION, acquisitionLink.relation());
    assertEquals(ARCHIVE_MEDIA_TYPE, acquisitionLink.mediaType());
    assertEquals(publicationId + ".cbz", acquisitionLink.title());
    assertEquals(123456L, acquisitionLink.length());
  }

  @Test
  void mapPaginationLinksForFirstPage() {
    List<Publication> publications = List.of(createPublication(), createPublication());
    Page<Publication> page = new PageImpl<>(publications, PageRequest.of(0, 2), 5);

    OPDS1PublicationFeed feed =
        mapper.map(
            page, "Farkle", SELF_HREF, START_HREF, UPDATED, createAcquisitions(publications));

    assertLink(feed.links(), "self", "page=0");
    assertLink(feed.links(), "first", "page=0");
    assertLink(feed.links(), "next", "page=1");
    assertLink(feed.links(), "last", "page=2");
    assertLink(feed.links(), "search", "/opds/catalog/search.xml");
    assertLinkMediaType(feed.links(), "search", "application/opensearchdescription+xml");

    assertFalse(hasLink(feed.links(), "previous"));

    assertLinkMediaType(feed.links(), "self", OPDS1PublicationFeed.MEDIA_TYPE);
    assertLinkMediaType(feed.links(), "start", OPDS1Feed.MEDIA_TYPE);
    assertLinkMediaType(feed.links(), "first", OPDS1PublicationFeed.MEDIA_TYPE);
    assertLinkMediaType(feed.links(), "next", OPDS1PublicationFeed.MEDIA_TYPE);
    assertLinkMediaType(feed.links(), "last", OPDS1PublicationFeed.MEDIA_TYPE);
  }

  @Test
  void mapPaginationLinksForMiddlePage() {
    List<Publication> publications = List.of(createPublication(), createPublication());
    Page<Publication> page = new PageImpl<>(publications, PageRequest.of(1, 2), 5);

    OPDS1PublicationFeed feed =
        mapper.map(
            page, "Farkle", SELF_HREF, START_HREF, UPDATED, createAcquisitions(publications));

    assertEquals(5, page.getTotalElements());

    assertLink(feed.links(), "self", "page=1");
    assertLink(feed.links(), "start", START_HREF);
    assertLink(feed.links(), "first", "page=0");
    assertLink(feed.links(), "previous", "page=0");
    assertLink(feed.links(), "next", "page=2");
    assertLink(feed.links(), "last", "page=2");

    assertLinkMediaType(feed.links(), "self", OPDS1PublicationFeed.MEDIA_TYPE);
    assertLinkMediaType(feed.links(), "start", OPDS1Feed.MEDIA_TYPE);
    assertLinkMediaType(feed.links(), "first", OPDS1PublicationFeed.MEDIA_TYPE);
    assertLinkMediaType(feed.links(), "previous", OPDS1PublicationFeed.MEDIA_TYPE);
    assertLinkMediaType(feed.links(), "next", OPDS1PublicationFeed.MEDIA_TYPE);
    assertLinkMediaType(feed.links(), "last", OPDS1PublicationFeed.MEDIA_TYPE);
  }

  @Test
  void mapPaginationLinksForLastPage() {
    List<Publication> publications = List.of(createPublication());
    Page<Publication> page = new PageImpl<>(publications, PageRequest.of(2, 2), 5);

    OPDS1PublicationFeed feed =
        mapper.map(
            page, "Farkle", SELF_HREF, START_HREF, UPDATED, createAcquisitions(publications));

    assertLink(feed.links(), "self", "page=2");
    assertLink(feed.links(), "previous", "page=1");
    assertLink(feed.links(), "last", "page=2");

    assertFalse(hasLink(feed.links(), "next"));

    assertLinkMediaType(feed.links(), "self", OPDS1PublicationFeed.MEDIA_TYPE);
    assertLinkMediaType(feed.links(), "start", OPDS1Feed.MEDIA_TYPE);
    assertLinkMediaType(feed.links(), "previous", OPDS1PublicationFeed.MEDIA_TYPE);
    assertLinkMediaType(feed.links(), "last", OPDS1PublicationFeed.MEDIA_TYPE);
  }

  @Test
  void mapPaginationLinksForEmptyPage() {
    Page<Publication> page = new PageImpl<>(List.of(), PageRequest.of(0, 20), 0);

    OPDS1PublicationFeed feed =
        mapper.map(page, "Farkle", SELF_HREF, START_HREF, UPDATED, Map.of());

    assertTrue(feed.entries().isEmpty());

    assertLink(feed.links(), "self", "page=0");
    assertLink(feed.links(), "start", START_HREF);

    assertFalse(hasLink(feed.links(), "first"));
    assertFalse(hasLink(feed.links(), "last"));
    assertFalse(hasLink(feed.links(), "previous"));
    assertFalse(hasLink(feed.links(), "next"));

    assertLinkMediaType(feed.links(), "self", OPDS1PublicationFeed.MEDIA_TYPE);
    assertLinkMediaType(feed.links(), "start", OPDS1Feed.MEDIA_TYPE);
  }

  @Test
  void mapPaginationLinksPreserveSearchParameters() {
    String searchHref = "/opds/catalog/search?q=Farkle&unread=true";

    List<Publication> publications = List.of(createPublication(), createPublication());
    Page<Publication> page = new PageImpl<>(publications, PageRequest.of(1, 2), 5);

    OPDS1PublicationFeed feed =
        mapper.map(
            page,
            "Search results",
            searchHref,
            START_HREF,
            UPDATED,
            createAcquisitions(publications));

    assertPaginationHref(feed.links(), "self", 1);
    assertPaginationHref(feed.links(), "first", 0);
    assertPaginationHref(feed.links(), "previous", 0);
    assertPaginationHref(feed.links(), "next", 2);
    assertPaginationHref(feed.links(), "last", 2);

    assertLink(feed.links(), "start", START_HREF);
  }

  @Test
  void mapPublicationWithoutModificationDate() {
    Publication publication = createPublication();
    PublicationAcquisition acquisition = createAcquisition(publication.id());

    Page<Publication> page = new PageImpl<>(List.of(publication), PageRequest.of(0, 20), 1);

    OPDS1PublicationFeed feed =
        mapper.map(
            page, "Farkle", SELF_HREF, START_HREF, UPDATED, Map.of(publication.id(), acquisition));

    OPDS1PublicationEntry entry = feed.entries().getFirst();

    assertEquals(UPDATED.toString(), entry.updated());
    assertEquals(2, entry.links().size());
    assertTrue(hasLink(entry.links(), IMAGE_RELATION));
    assertTrue(hasLink(entry.links(), ACQUISITION_RELATION));
  }

  @Test
  void mapPublicationWithoutAcquisitionThrowsException() {
    Publication firstPublication = createPublication();
    Publication missingPublication = createPublication();

    Page<Publication> page =
        new PageImpl<>(List.of(firstPublication, missingPublication), PageRequest.of(0, 20), 2);

    Map<UUID, PublicationAcquisition> acquisitions =
        Map.of(firstPublication.id(), createAcquisition(firstPublication.id()));

    NullPointerException exception =
        assertThrows(
            NullPointerException.class,
            () -> mapper.map(page, "Farkle", SELF_HREF, START_HREF, UPDATED, acquisitions));

    assertTrue(exception.getMessage().contains(missingPublication.id().toString()));
  }

  @Test
  void serializeMappedPublicationFeed() throws Exception {
    UUID publicationId = UUID.randomUUID();

    Publication publication =
        new Publication(
            publicationId,
            "Farkle #1",
            "The first issue of Farkle.",
            "Marvel",
            null,
            "Farkle",
            "2026",
            "1",
            "Farkle 1",
            null,
            null,
            null,
            Date.from(UPDATED),
            null,
            32,
            Map.of());

    PublicationAcquisition acquisition = createAcquisition(publicationId);

    Page<Publication> page = new PageImpl<>(List.of(publication), PageRequest.of(0, 20), 1);

    OPDS1PublicationFeed feed =
        mapper.map(
            page, "Farkle", SELF_HREF, START_HREF, UPDATED, Map.of(publicationId, acquisition));

    String xml = xmlMapper.writeValueAsString(feed);
    Document document = parse(xml);

    Element root = document.getDocumentElement();

    assertEquals("feed", root.getLocalName());
    assertEquals(ATOM_NAMESPACE, root.getNamespaceURI());
    assertEquals(feed.id(), textOf(root, ATOM_NAMESPACE, "id"));
    assertEquals("Farkle", textOf(root, ATOM_NAMESPACE, "title"));
    assertEquals(UPDATED.toString(), textOf(root, ATOM_NAMESPACE, "updated"));

    Element author = firstChild(root, ATOM_NAMESPACE, "author");
    assertNotNull(author);
    assertEquals("ComiXed", textOf(author, ATOM_NAMESPACE, "name"));

    List<Element> entries = directChildren(root, ATOM_NAMESPACE, "entry");
    assertEquals(1, entries.size());

    Element entry = entries.getFirst();

    assertEquals("Farkle #1", textOf(entry, ATOM_NAMESPACE, "title"));
    assertEquals("The first issue of Farkle.", textOf(entry, ATOM_NAMESPACE, "summary"));
    assertEquals("Marvel", textOf(entry, DC_NAMESPACE, "publisher"));
    assertEquals("Farkle V2026", textOf(entry, DC_NAMESPACE, "isPartOf"));
    assertEquals(publicationId.toString(), textOf(entry, DC_NAMESPACE, "identifier"));

    List<Element> publicationLinks = directChildren(entry, ATOM_NAMESPACE, "link");
    assertEquals(2, publicationLinks.size());

    Element coverLink = publicationLinks.getFirst();

    assertEquals(IMAGE_RELATION, coverLink.getAttribute("rel"));
    assertEquals("/opds/publications/" + publicationId + "/cover", coverLink.getAttribute("href"));
    assertFalse(coverLink.hasAttribute("type"));

    Element acquisitionLink = publicationLinks.get(1);

    assertEquals(ACQUISITION_RELATION, acquisitionLink.getAttribute("rel"));
    assertEquals(
        "/opds/publications/" + publicationId + "/file", acquisitionLink.getAttribute("href"));
    assertEquals(ARCHIVE_MEDIA_TYPE, acquisitionLink.getAttribute("type"));
    assertEquals(publicationId + ".cbz", acquisitionLink.getAttribute("title"));
    assertEquals("123456", acquisitionLink.getAttribute("length"));

    List<Element> feedLinks = directChildren(root, ATOM_NAMESPACE, "link");
    assertEquals(5, feedLinks.size());
    assertEquals("search", feedLinks.get(2).getAttribute("rel"));
    assertEquals("/opds/catalog/search.xml", feedLinks.get(2).getAttribute("href"));
    assertEquals("application/opensearchdescription+xml", feedLinks.get(2).getAttribute("type"));
    assertEquals("self", feedLinks.get(0).getAttribute("rel"));
    assertEquals(OPDS1PublicationFeed.MEDIA_TYPE, feedLinks.get(0).getAttribute("type"));
    assertEquals("start", feedLinks.get(1).getAttribute("rel"));
    assertEquals(OPDS1Feed.MEDIA_TYPE, feedLinks.get(1).getAttribute("type"));
  }

  @Test
  void mapSinglePublicationWithAcquisition() {
    final Publication publication = createPublication();
    final PublicationAcquisition acquisition = createAcquisition(publication.id());

    final OPDS1PublicationEntry result = this.mapper.map(publication, UPDATED, acquisition);

    assertNotNull(result);
    assertEquals("Farkle #1", result.title());
    assertEquals("Marvel", result.publisher());
    assertEquals("Farkle", result.series());

    assertEquals(2, result.links().size());
    assertTrue(hasLink(result.links(), IMAGE_RELATION));

    OPDS1Link acquisitionLink =
        result.links().stream()
            .filter(link -> ACQUISITION_RELATION.equals(link.relation()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("Missing acquisition link"));

    assertEquals("/opds/publications/" + publication.id() + "/file", acquisitionLink.href());
    assertEquals(ARCHIVE_MEDIA_TYPE, acquisitionLink.mediaType());
    assertEquals(publication.id() + ".cbz", acquisitionLink.title());
    assertEquals(123456L, acquisitionLink.length());
  }

  @Test
  void mapSinglePublicationWithoutAcquisitionThrowsException() {
    final Publication publication = createPublication();

    assertThrows(NullPointerException.class, () -> this.mapper.map(publication, UPDATED, null));
  }

  private Publication createPublication() {
    return new Publication(
        UUID.randomUUID(),
        "Farkle #1",
        "The first issue of Farkle.",
        "Marvel",
        null,
        "Farkle",
        null,
        "1",
        "Farkle 1",
        null,
        null,
        null,
        null,
        null,
        32,
        Map.of());
  }

  private PublicationAcquisition createAcquisition(UUID publicationId) {
    return new PublicationAcquisition(
        publicationId,
        new File("/tmp/" + publicationId + ".cbz"),
        publicationId + ".cbz",
        ARCHIVE_MEDIA_TYPE,
        123456L);
  }

  private Map<UUID, PublicationAcquisition> createAcquisitions(List<Publication> publications) {
    return publications.stream()
        .collect(
            Collectors.toMap(Publication::id, publication -> createAcquisition(publication.id())));
  }

  private void assertLink(List<OPDS1Link> links, String relation, String expectedHrefPart) {
    OPDS1Link link =
        links.stream()
            .filter(candidate -> relation.equals(candidate.relation()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("Missing link relation: " + relation));

    assertTrue(
        link.href().contains(expectedHrefPart),
        () ->
            "Expected href to contain '%s' but was '%s'".formatted(expectedHrefPart, link.href()));
  }

  private void assertLinkMediaType(
      List<OPDS1Link> links, String relation, String expectedMediaType) {
    OPDS1Link link =
        links.stream()
            .filter(candidate -> relation.equals(candidate.relation()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("Missing link relation: " + relation));

    assertEquals(expectedMediaType, link.mediaType(), "Unexpected media type for " + relation);
  }

  private void assertPaginationHref(List<OPDS1Link> links, String relation, int pageNumber) {
    OPDS1Link link =
        links.stream()
            .filter(candidate -> relation.equals(candidate.relation()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("Missing link relation: " + relation));

    assertTrue(link.href().contains("q=Farkle"), "Search query was not preserved: " + link.href());
    assertTrue(
        link.href().contains("unread=true"), "Unread filter was not preserved: " + link.href());
    assertTrue(
        link.href().contains("page=" + pageNumber),
        "Expected page " + pageNumber + " but was " + link.href());
    assertEquals(OPDS1PublicationFeed.MEDIA_TYPE, link.mediaType());
  }

  private boolean hasLink(List<OPDS1Link> links, String relation) {
    return links.stream().anyMatch(link -> relation.equals(link.relation()));
  }

  private Document parse(String xml) throws Exception {
    DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
    factory.setNamespaceAware(true);

    return factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
  }

  private String textOf(Element parent, String namespace, String localName) {
    Element element = firstChild(parent, namespace, localName);
    return element == null ? null : element.getTextContent();
  }

  private Element firstChild(Element parent, String namespace, String localName) {
    NodeList children = parent.getChildNodes();

    for (int index = 0; index < children.getLength(); index++) {
      Node child = children.item(index);

      if (child instanceof Element element
          && namespace.equals(element.getNamespaceURI())
          && localName.equals(element.getLocalName())) {
        return element;
      }
    }

    return null;
  }

  private List<Element> directChildren(Element parent, String namespace, String localName) {
    List<Element> result = new ArrayList<>();
    NodeList children = parent.getChildNodes();

    for (int index = 0; index < children.getLength(); index++) {
      Node child = children.item(index);

      if (child instanceof Element element
          && namespace.equals(element.getNamespaceURI())
          && localName.equals(element.getLocalName())) {
        result.add(element);
      }
    }

    return result;
  }
}

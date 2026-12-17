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

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import tools.jackson.dataformat.xml.XmlMapper;

class OPDS1PublicationFeedSerializationTest {
  private static final String ATOM_NAMESPACE = OPDS1Feed.ATOM_NAMESPACE;
  private static final String DC_NAMESPACE = OPDS1PublicationEntry.DC_NAMESPACE;

  private static final String TEST_FEED_ID = "urn:uuid:123e4567-e89b-12d3-a456-426614174000";
  private static final String TEST_ENTRY_ID = "urn:uuid:123e4567-e89b-12d3-a456-426614174001";
  private static final String TEST_COVER_HREF =
      "/opds/publications/123e4567-e89b-12d3-a456-426614174001/cover";
  private static final String TEST_ACQUISITION_HREF =
      "/opds/publications/123e4567-e89b-12d3-a456-426614174000/file";
  private static final String TEST_MEDIA_TYPE = "application/vnd.comicbook+zip";
  private static final String TEST_FILENAME = "amazing-spider-man-001.cbz";
  private static final long TEST_LENGTH = 102400L;

  @Test
  void writeValueAsString() throws Exception {
    final var feed =
        new OPDS1PublicationFeed(
            TEST_FEED_ID,
            "Marvel - Amazing Spider-Man V2026",
            "2026-12-17T12:00:00Z",
            new OPDS1Author("ComiXed"),
            List.of(
                new OPDS1Link(
                    "self",
                    "/opds/catalog/publishers/Marvel/series/Amazing%20Spider-Man%20V2026",
                    OPDS1PublicationFeed.MEDIA_TYPE,
                    null),
                new OPDS1Link("start", "/opds/catalog", OPDS1Feed.MEDIA_TYPE, null),
                new OPDS1Link(
                    "next",
                    "/opds/catalog/publishers/Marvel/series/Amazing%20Spider-Man%20V2026?page=1",
                    OPDS1PublicationFeed.MEDIA_TYPE,
                    null)),
            List.of(
                new OPDS1PublicationEntry(
                    TEST_ENTRY_ID,
                    "Amazing Spider-Man #1",
                    "2026-12-17T12:00:00Z",
                    new OPDS1Summary("text", "The beginning of a new adventure."),
                    "Marvel",
                    "Amazing Spider-Man V2026",
                    TEST_ENTRY_ID,
                    List.of(
                        new OPDS1Link("http://opds-spec.org/image", TEST_COVER_HREF, null, null),
                        new OPDS1Link(
                            "http://opds-spec.org/acquisition",
                            TEST_ACQUISITION_HREF,
                            TEST_MEDIA_TYPE,
                            TEST_FILENAME,
                            TEST_LENGTH)))));

    final XmlMapper mapper = XmlMapper.builder().build();
    final String xml = mapper.writeValueAsString(feed);
    final Document document = parse(xml);

    final Element root = document.getDocumentElement();
    assertEquals("feed", root.getLocalName());
    assertEquals(ATOM_NAMESPACE, root.getNamespaceURI());

    assertEquals(TEST_FEED_ID, textOf(root, ATOM_NAMESPACE, "id"));
    assertEquals("Marvel - Amazing Spider-Man V2026", textOf(root, ATOM_NAMESPACE, "title"));
    assertEquals("2026-12-17T12:00:00Z", textOf(root, ATOM_NAMESPACE, "updated"));

    final Element author = firstChild(root, ATOM_NAMESPACE, "author");
    assertNotNull(author);
    assertEquals("ComiXed", textOf(author, ATOM_NAMESPACE, "name"));

    final var entries = root.getElementsByTagNameNS(ATOM_NAMESPACE, "entry");
    assertEquals(1, entries.getLength());

    final Element entry = (Element) entries.item(0);
    assertEquals(TEST_ENTRY_ID, textOf(entry, ATOM_NAMESPACE, "id"));
    assertEquals("Amazing Spider-Man #1", textOf(entry, ATOM_NAMESPACE, "title"));
    assertEquals("2026-12-17T12:00:00Z", textOf(entry, ATOM_NAMESPACE, "updated"));
    assertEquals("The beginning of a new adventure.", textOf(entry, ATOM_NAMESPACE, "summary"));

    assertEquals("Marvel", textOf(entry, DC_NAMESPACE, "publisher"));
    assertEquals("Amazing Spider-Man V2026", textOf(entry, DC_NAMESPACE, "isPartOf"));
    assertEquals(TEST_ENTRY_ID, textOf(entry, DC_NAMESPACE, "identifier"));

    final var publicationLinks = directChildren(entry, ATOM_NAMESPACE, "link");
    assertEquals(2, publicationLinks.size());

    final Element coverLink = publicationLinks.get(0);
    assertEquals("http://opds-spec.org/image", coverLink.getAttribute("rel"));
    assertEquals(TEST_COVER_HREF, coverLink.getAttribute("href"));
    assertFalse(coverLink.hasAttribute("type"));

    final Element acquisitionLink = publicationLinks.get(1);
    assertEquals("http://opds-spec.org/acquisition", acquisitionLink.getAttribute("rel"));
    assertEquals(TEST_ACQUISITION_HREF, acquisitionLink.getAttribute("href"));
    assertEquals(TEST_MEDIA_TYPE, acquisitionLink.getAttribute("type"));
    assertEquals(TEST_FILENAME, acquisitionLink.getAttribute("title"));
    assertEquals(Long.toString(TEST_LENGTH), acquisitionLink.getAttribute("length"));

    final var feedLinks = directChildren(root, ATOM_NAMESPACE, "link");
    assertEquals(3, feedLinks.size());

    final Element selfLink = feedLinks.get(0);
    assertEquals("self", selfLink.getAttribute("rel"));
    assertEquals(OPDS1PublicationFeed.MEDIA_TYPE, selfLink.getAttribute("type"));

    final Element startLink = feedLinks.get(1);
    assertEquals("start", startLink.getAttribute("rel"));
    assertEquals("/opds/catalog", startLink.getAttribute("href"));
    assertEquals(OPDS1Feed.MEDIA_TYPE, startLink.getAttribute("type"));

    final Element nextLink = feedLinks.get(2);
    assertEquals("next", nextLink.getAttribute("rel"));
    assertEquals(OPDS1PublicationFeed.MEDIA_TYPE, nextLink.getAttribute("type"));
  }

  private Document parse(String xml) throws Exception {
    final DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
    factory.setNamespaceAware(true);

    return factory
        .newDocumentBuilder()
        .parse(new org.xml.sax.InputSource(new java.io.StringReader(xml)));
  }

  private String textOf(Element parent, String namespace, String localName) {
    final Element element = firstChild(parent, namespace, localName);
    return element == null ? null : element.getTextContent();
  }

  private Element firstChild(Element parent, String namespace, String localName) {
    final NodeList children = parent.getChildNodes();

    for (int index = 0; index < children.getLength(); index++) {
      final Node child = children.item(index);

      if (child instanceof Element element
          && namespace.equals(element.getNamespaceURI())
          && localName.equals(element.getLocalName())) {
        return element;
      }
    }

    return null;
  }

  private List<Element> directChildren(Element parent, String namespace, String localName) {
    final List<Element> result = new ArrayList<>();
    final NodeList children = parent.getChildNodes();

    for (int index = 0; index < children.getLength(); index++) {
      final Node child = children.item(index);

      if (child instanceof Element element
          && namespace.equals(element.getNamespaceURI())
          && localName.equals(element.getLocalName())) {
        result.add(element);
      }
    }

    return result;
  }
}

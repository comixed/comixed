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
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import tools.jackson.dataformat.xml.XmlMapper;

class OPDS1FeedXmlSerializationTest {
  private static final String ATOM_NAMESPACE = OPDS1Feed.ATOM_NAMESPACE;
  private static final String TEST_FEED_ID = "urn:uuid:feed-id";
  private static final String TEST_ENTRY_ID = "urn:uuid:entry-id";
  private static final String TEST_TITLE = "Publishers";
  private static final String TEST_UPDATED = "2026-12-17T20:00:00Z";
  private static final String TEST_HREF = "/opds/catalog/publishers/dc-comics/series";

  private final XmlMapper xmlMapper = XmlMapper.builder().build();

  @Test
  void writeValueAsString() throws Exception {
    final OPDS1Feed feed =
        new OPDS1Feed(
            TEST_FEED_ID,
            TEST_TITLE,
            TEST_UPDATED,
            new OPDS1Author("ComiXed"),
            List.of(
                new OPDS1Link("self", "/opds/catalog/publishers", OPDS1Feed.MEDIA_TYPE, null),
                new OPDS1Link("start", "/opds/catalog", OPDS1Feed.MEDIA_TYPE, null)),
            List.of(
                new OPDS1Entry(
                    TEST_ENTRY_ID,
                    "DC Comics",
                    TEST_UPDATED,
                    new OPDS1Content("text", "Browse DC Comics series"),
                    List.of(
                        new OPDS1Link(
                            "subsection", TEST_HREF, OPDS1Feed.MEDIA_TYPE, "DC Comics")))));

    final String xml = this.xmlMapper.writeValueAsString(feed);
    final Document document = parse(xml);

    final Element root = document.getDocumentElement();
    assertEquals("feed", root.getLocalName());
    assertEquals(ATOM_NAMESPACE, root.getNamespaceURI());

    assertEquals(TEST_FEED_ID, textOf(root, "id"));
    assertEquals(TEST_TITLE, textOf(root, "title"));
    assertEquals(TEST_UPDATED, textOf(root, "updated"));

    final var authors = root.getElementsByTagNameNS(ATOM_NAMESPACE, "author");
    assertEquals(1, authors.getLength());

    final Element author = (Element) authors.item(0);
    assertEquals("ComiXed", textOf(author, "name"));

    final List<Element> feedLinks = directChildren(root, "link");
    assertEquals(2, feedLinks.size());

    final Element selfLink = feedLinks.get(0);
    assertEquals("self", selfLink.getAttribute("rel"));
    assertEquals("/opds/catalog/publishers", selfLink.getAttribute("href"));
    assertEquals(OPDS1Feed.MEDIA_TYPE, selfLink.getAttribute("type"));

    final Element startLink = feedLinks.get(1);
    assertEquals("start", startLink.getAttribute("rel"));
    assertEquals("/opds/catalog", startLink.getAttribute("href"));
    assertEquals(OPDS1Feed.MEDIA_TYPE, startLink.getAttribute("type"));

    final var entries = root.getElementsByTagNameNS(ATOM_NAMESPACE, "entry");
    assertEquals(1, entries.getLength());

    final Element entry = (Element) entries.item(0);
    assertEquals(TEST_ENTRY_ID, textOf(entry, "id"));
    assertEquals("DC Comics", textOf(entry, "title"));
    assertEquals(TEST_UPDATED, textOf(entry, "updated"));

    final Element content =
        (Element) entry.getElementsByTagNameNS(ATOM_NAMESPACE, "content").item(0);
    assertNotNull(content);
    assertEquals("text", content.getAttribute("type"));
    assertEquals("Browse DC Comics series", content.getTextContent());

    final List<Element> entryLinks = directChildren(entry, "link");
    assertEquals(1, entryLinks.size());

    final Element entryLink = entryLinks.getFirst();
    assertEquals("subsection", entryLink.getAttribute("rel"));
    assertEquals(TEST_HREF, entryLink.getAttribute("href"));
    assertEquals(OPDS1Feed.MEDIA_TYPE, entryLink.getAttribute("type"));
    assertEquals("DC Comics", entryLink.getAttribute("title"));
  }

  private Document parse(String xml) throws Exception {
    final DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
    factory.setNamespaceAware(true);

    return factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
  }

  private String textOf(Element parent, String localName) {
    final var children = parent.getChildNodes();

    for (int index = 0; index < children.getLength(); index++) {
      final var child = children.item(index);

      if (child instanceof Element element
          && ATOM_NAMESPACE.equals(element.getNamespaceURI())
          && localName.equals(element.getLocalName())) {
        return element.getTextContent();
      }
    }

    throw new AssertionError("Expected exactly one direct child element: " + localName);
  }

  private List<Element> directChildren(Element parent, String localName) {
    final List<Element> result = new ArrayList<>();
    final NodeList children = parent.getChildNodes();

    for (int index = 0; index < children.getLength(); index++) {
      final Node child = children.item(index);

      if (child instanceof Element element
          && ATOM_NAMESPACE.equals(element.getNamespaceURI())
          && localName.equals(element.getLocalName())) {
        result.add(element);
      }
    }

    return result;
  }
}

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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringReader;
import java.util.List;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.xml.sax.InputSource;
import tools.jackson.dataformat.xml.XmlMapper;

class OpenSearchDescriptionSerializationTest {
  private static final String OPENSEARCH_NAMESPACE = OpenSearchDescription.NAMESPACE;

  private final XmlMapper mapper = XmlMapper.builder().build();

  @Test
  void serializesOpenSearchDescription() throws Exception {
    final String template =
        "/opds/catalog/search?q={searchTerms}&size={count?}&page={startPage?}"
            + "&unread={comixed:unread?}";

    final OpenSearchDescription description =
        new OpenSearchDescription(
            "ComiXed",
            "Search the ComiXed comic book catalog",
            List.of(new OpenSearchUrl(OPDS1PublicationFeed.MEDIA_TYPE, template)),
            List.of(new OpenSearchQuery("example", "batman")));

    final String xml = this.mapper.writeValueAsString(description);
    final Document document = parseXml(xml);

    final Element root = document.getDocumentElement();

    assertEquals("OpenSearchDescription", root.getLocalName());
    assertEquals(OPENSEARCH_NAMESPACE, root.getNamespaceURI());

    final Element shortName = firstChild(root, OPENSEARCH_NAMESPACE, "ShortName");
    assertNotNull(shortName);
    assertEquals("ComiXed", shortName.getTextContent());

    final Element descriptionElement = firstChild(root, OPENSEARCH_NAMESPACE, "Description");
    assertNotNull(descriptionElement);
    assertEquals("Search the ComiXed comic book catalog", descriptionElement.getTextContent());

    final Element url = firstChild(root, OPENSEARCH_NAMESPACE, "Url");
    assertNotNull(url);
    assertEquals(OPDS1PublicationFeed.MEDIA_TYPE, url.getAttribute("type"));
    assertEquals(template, url.getAttribute("template"));
    assertEquals("0", url.getAttribute("pageOffset"));
    assertFalse(url.hasAttribute("method"));

    assertEquals(OpenSearchUrl.COMIXED_NAMESPACE, url.lookupNamespaceURI("comixed"));
    assertTrue(url.getAttribute("template").contains("{comixed:unread?}"));

    final Element query = firstChild(root, OPENSEARCH_NAMESPACE, "Query");
    assertNotNull(query);
    assertEquals("example", query.getAttribute("role"));
    assertEquals("batman", query.getAttribute("searchTerms"));

    assertEquals(1, description.getUrls().size());
    assertEquals(OPDS1PublicationFeed.MEDIA_TYPE, description.getUrls().getFirst().getType());

    assertEquals(1, description.getQueries().size());
    assertEquals("example", description.getQueries().getFirst().getRole());
    assertEquals("batman", description.getQueries().getFirst().getSearchTerms());

    assertFalse(xml.contains(OPDS2PublicationFeed.MEDIA_TYPE));
  }

  private static Document parseXml(String xml) throws Exception {
    final DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
    factory.setNamespaceAware(true);
    factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
    factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
    factory.setXIncludeAware(false);
    factory.setExpandEntityReferences(false);

    return factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
  }

  private static Element firstChild(Element parent, String namespace, String localName) {
    for (int index = 0; index < parent.getChildNodes().getLength(); index++) {
      if (parent.getChildNodes().item(index) instanceof Element child
          && namespace.equals(child.getNamespaceURI())
          && localName.equals(child.getLocalName())) {
        return child;
      }
    }

    return null;
  }
}

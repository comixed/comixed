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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.comixedproject.model.comicbooks.ComicTagType;
import org.comixedproject.model.comicbooks.PublisherSummary;
import org.comixedproject.model.comicbooks.SeriesSummary;
import org.comixedproject.opds.model.CatalogNavigation;
import org.comixedproject.opds.model.CatalogNavigationEntry;
import org.comixedproject.opds.model.CatalogNavigationLink;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CatalogNavigationServiceTest {
  private static final String TEST_PUBLISHER_ID = "dc comics";
  private static final String TEST_PUBLISHER_NAME = "DC Comics";

  @InjectMocks private CatalogNavigationService catalogNavigationService;
  @Mock private PublicationCatalogService publicationCatalogService;
  @Mock private CatalogUrlUtils catalogUrlUtils;

  @Test
  void findRoot() {
    final CatalogNavigation result = this.catalogNavigationService.findRoot();

    assertNotNull(result);
    assertEquals("root", result.id());
    assertEquals("Catalog", result.title());
    assertEquals(3, result.entries().size());

    assertRootEntry(result.entries().get(0), "all", "All Comics", "/opds/catalog/all");
    assertRootEntry(result.entries().get(1), "unread", "Unread Comics", "/opds/catalog/unread");
    assertRootEntry(
        result.entries().get(2), "reading-lists", "Reading Lists", "/opds/catalog/reading-lists");
  }

  @Test
  void findCategoriesForAllComics() {
    final CatalogNavigation result = this.catalogNavigationService.findCategories("all");

    assertNotNull(result);
    assertEquals("all", result.id());
    assertEquals("All Comics", result.title());
    assertEquals(6, result.entries().size());

    assertCategoryEntry(
        result.entries().get(0), "publishers", "Publishers", "/opds/catalog/all/publishers");
    assertCategoryEntry(result.entries().get(1), "series", "Series", "/opds/catalog/all/series");
    assertCategoryEntry(
        result.entries().get(2), "characters", "Characters", "/opds/catalog/all/characters");
    assertCategoryEntry(result.entries().get(3), "teams", "Teams", "/opds/catalog/all/teams");
    assertCategoryEntry(
        result.entries().get(4), "locations", "Locations", "/opds/catalog/all/locations");
    assertCategoryEntry(result.entries().get(5), "stories", "Stories", "/opds/catalog/all/stories");

    verifyNoCatalogDataAccess();
  }

  @Test
  void findCategoriesForUnreadComics() {
    final CatalogNavigation result = this.catalogNavigationService.findCategories("unread");

    assertNotNull(result);
    assertEquals("unread", result.id());
    assertEquals("Unread Comics", result.title());
    assertEquals(6, result.entries().size());

    assertCategoryEntry(
        result.entries().get(0), "publishers", "Publishers", "/opds/catalog/unread/publishers");
    assertCategoryEntry(result.entries().get(1), "series", "Series", "/opds/catalog/unread/series");
    assertCategoryEntry(
        result.entries().get(2), "characters", "Characters", "/opds/catalog/unread/characters");
    assertCategoryEntry(result.entries().get(3), "teams", "Teams", "/opds/catalog/unread/teams");
    assertCategoryEntry(
        result.entries().get(4), "locations", "Locations", "/opds/catalog/unread/locations");
    assertCategoryEntry(
        result.entries().get(5), "stories", "Stories", "/opds/catalog/unread/stories");

    verifyNoCatalogDataAccess();
  }

  @Test
  void findCategoriesWithUnsupportedScope() {
    assertThrows(
        IllegalArgumentException.class,
        () -> this.catalogNavigationService.findCategories("unknown"));
  }

  @Test
  void findSeriesForAllComics() {
    final List<SeriesSummary> series =
        List.of(
            new SeriesSummary("batman v2", "Batman V2"), new SeriesSummary("superman", "Superman"));

    when(this.publicationCatalogService.findAllSeries()).thenReturn(series);
    when(this.catalogUrlUtils.encodePathSegment("batman v2")).thenReturn("batman%20v2");
    when(this.catalogUrlUtils.encodePathSegment("superman")).thenReturn("superman");

    final CatalogNavigation result = this.catalogNavigationService.findSeries("all", null);

    assertNotNull(result);
    assertEquals("all-series", result.id());
    assertEquals("All Comics Series", result.title());
    assertEquals(2, result.entries().size());

    final CatalogNavigationEntry firstEntry = result.entries().getFirst();
    assertEquals("batman v2", firstEntry.id());
    assertEquals("Batman V2", firstEntry.title());
    assertEquals(1, firstEntry.links().size());

    final CatalogNavigationLink firstLink = firstEntry.links().getFirst();
    assertEquals("children", firstLink.relation());
    assertEquals("/opds/catalog/all/series/batman%20v2", firstLink.href());
    assertEquals("application/opds+json", firstLink.mediaType());
    assertEquals("Batman V2", firstLink.title());
    assertEquals(CatalogNavigationLink.TargetType.PUBLICATIONS, firstLink.targetType());

    final CatalogNavigationEntry secondEntry = result.entries().get(1);
    assertEquals("superman", secondEntry.id());
    assertEquals("Superman", secondEntry.title());
    assertEquals("/opds/catalog/all/series/superman", secondEntry.links().getFirst().href());

    verify(this.publicationCatalogService).findAllSeries();
    verify(this.catalogUrlUtils).encodePathSegment("batman v2");
    verify(this.catalogUrlUtils).encodePathSegment("superman");
  }

  @Test
  void findSeriesForUnreadComics() {
    final String email = "reader@example.com";
    final List<SeriesSummary> series = List.of(new SeriesSummary("batman v2", "Batman V2"));

    when(this.publicationCatalogService.findUnreadSeries(email)).thenReturn(series);
    when(this.catalogUrlUtils.encodePathSegment("batman v2")).thenReturn("batman%20v2");

    final CatalogNavigation result = this.catalogNavigationService.findSeries("unread", email);

    assertNotNull(result);
    assertEquals("unread-series", result.id());
    assertEquals("Unread Comics Series", result.title());
    assertEquals(1, result.entries().size());

    final CatalogNavigationEntry entry = result.entries().getFirst();
    assertEquals("batman v2", entry.id());
    assertEquals("Batman V2", entry.title());
    assertEquals("/opds/catalog/unread/series/batman%20v2", entry.links().getFirst().href());

    verify(this.publicationCatalogService).findUnreadSeries(email);
    verify(this.catalogUrlUtils).encodePathSegment("batman v2");
  }

  @Test
  void findSeriesWithUnsupportedScope() {
    assertThrows(
        IllegalArgumentException.class,
        () -> this.catalogNavigationService.findSeries("unknown", null));

    verifyNoCatalogDataAccess();
  }

  @Test
  void findTagValuesForAllComics() {
    final List<String> tagValues = List.of("Batman", "Superman");

    when(this.publicationCatalogService.findAllTagValuesByType(ComicTagType.CHARACTER))
        .thenReturn(tagValues);
    when(this.catalogUrlUtils.encodePathSegment("batman")).thenReturn("batman");
    when(this.catalogUrlUtils.encodePathSegment("superman")).thenReturn("superman");

    final CatalogNavigation result =
        this.catalogNavigationService.findTagValues(
            "all", "characters", null, ComicTagType.CHARACTER);

    assertNotNull(result);
    assertEquals("all-characters", result.id());
    assertEquals("All Comics Characters", result.title());
    assertEquals(2, result.entries().size());

    final CatalogNavigationEntry firstEntry = result.entries().getFirst();
    assertEquals("batman", firstEntry.id());
    assertEquals("Batman", firstEntry.title());

    final CatalogNavigationLink firstLink = firstEntry.links().getFirst();
    assertEquals("children", firstLink.relation());
    assertEquals("/opds/catalog/all/characters/batman", firstLink.href());
    assertEquals("application/opds+json", firstLink.mediaType());
    assertEquals("Batman", firstLink.title());
    assertEquals(CatalogNavigationLink.TargetType.PUBLICATIONS, firstLink.targetType());

    final CatalogNavigationEntry secondEntry = result.entries().get(1);
    assertEquals("superman", secondEntry.id());
    assertEquals("Superman", secondEntry.title());
    assertEquals("/opds/catalog/all/characters/superman", secondEntry.links().getFirst().href());

    verify(this.publicationCatalogService).findAllTagValuesByType(ComicTagType.CHARACTER);
    verify(this.catalogUrlUtils).encodePathSegment("batman");
    verify(this.catalogUrlUtils).encodePathSegment("superman");
  }

  @Test
  void findTagValuesForUnreadComics() {
    final String email = "reader@example.com";
    final List<String> tagValues = List.of("Batman");

    when(this.publicationCatalogService.findUnreadTagValuesByType(email, ComicTagType.CHARACTER))
        .thenReturn(tagValues);
    when(this.catalogUrlUtils.encodePathSegment("batman")).thenReturn("batman");

    final CatalogNavigation result =
        this.catalogNavigationService.findTagValues(
            "unread", "characters", email, ComicTagType.CHARACTER);

    assertNotNull(result);
    assertEquals("unread-characters", result.id());
    assertEquals("Unread Comics Characters", result.title());
    assertEquals(1, result.entries().size());

    final CatalogNavigationEntry entry = result.entries().getFirst();
    assertEquals("batman", entry.id());
    assertEquals("Batman", entry.title());
    assertEquals("/opds/catalog/unread/characters/batman", entry.links().getFirst().href());

    verify(this.publicationCatalogService).findUnreadTagValuesByType(email, ComicTagType.CHARACTER);
    verify(this.catalogUrlUtils).encodePathSegment("batman");
  }

  @Test
  void findTagValuesWithUnsupportedCategory() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            this.catalogNavigationService.findTagValues(
                "all", "publishers", null, ComicTagType.CHARACTER));

    verifyNoCatalogDataAccess();
  }

  @Test
  void findPublishers() {
    final List<PublisherSummary> publishers =
        List.of(new PublisherSummary(TEST_PUBLISHER_ID, TEST_PUBLISHER_NAME));

    when(this.publicationCatalogService.findAllPublishers()).thenReturn(publishers);
    when(this.catalogUrlUtils.encodePathSegment(TEST_PUBLISHER_ID)).thenReturn("dc%20comics");

    final CatalogNavigation result = this.catalogNavigationService.findPublishers();

    assertNotNull(result);
    assertEquals("publishers", result.id());
    assertEquals("Publishers", result.title());
    assertEquals(1, result.entries().size());

    final CatalogNavigationEntry entry = result.entries().getFirst();
    assertEquals(TEST_PUBLISHER_ID, entry.id());
    assertEquals(TEST_PUBLISHER_NAME, entry.title());
    assertEquals(1, entry.links().size());

    final CatalogNavigationLink link = entry.links().getFirst();
    assertEquals("children", link.relation());
    assertEquals("/opds/catalog/publishers/dc%20comics/series", link.href());
    assertEquals("application/opds+json", link.mediaType());
    assertEquals(TEST_PUBLISHER_NAME, link.title());

    verify(this.publicationCatalogService).findAllPublishers();
    verify(this.catalogUrlUtils).encodePathSegment(TEST_PUBLISHER_ID);
  }

  @Test
  void findPublishersWhenEmpty() {
    when(this.publicationCatalogService.findAllPublishers()).thenReturn(List.of());

    final CatalogNavigation result = this.catalogNavigationService.findPublishers();

    assertEquals("publishers", result.id());
    assertEquals("Publishers", result.title());
    assertEquals(0, result.entries().size());

    verify(this.publicationCatalogService).findAllPublishers();
  }

  @Test
  void findSeriesByPublisher() {
    final PublisherSummary publisher = new PublisherSummary(TEST_PUBLISHER_ID, TEST_PUBLISHER_NAME);
    final List<SeriesSummary> series =
        List.of(new SeriesSummary("batman", "Batman"), new SeriesSummary("superman", "Superman"));

    when(this.publicationCatalogService.findSeriesByPublisher(publisher)).thenReturn(series);
    when(this.catalogUrlUtils.encodePathSegment(TEST_PUBLISHER_ID)).thenReturn("dc%20comics");
    when(this.catalogUrlUtils.encodePathSegment("batman")).thenReturn("batman");
    when(this.catalogUrlUtils.encodePathSegment("superman")).thenReturn("superman");

    final CatalogNavigation result = this.catalogNavigationService.findSeriesByPublisher(publisher);

    assertNotNull(result);
    assertEquals(TEST_PUBLISHER_ID, result.id());
    assertEquals(TEST_PUBLISHER_NAME, result.title());
    assertEquals(2, result.entries().size());

    final CatalogNavigationEntry firstEntry = result.entries().getFirst();
    assertEquals("batman", firstEntry.id());
    assertEquals("Batman", firstEntry.title());
    assertEquals(1, firstEntry.links().size());

    final CatalogNavigationLink firstLink = firstEntry.links().getFirst();
    assertEquals("children", firstLink.relation());
    assertEquals("/opds/catalog/publishers/dc%20comics/series/batman", firstLink.href());
    assertEquals("application/opds+json", firstLink.mediaType());
    assertEquals("Batman", firstLink.title());
    assertEquals(CatalogNavigationLink.TargetType.PUBLICATIONS, firstLink.targetType());

    final CatalogNavigationEntry secondEntry = result.entries().get(1);
    assertEquals("superman", secondEntry.id());
    assertEquals("Superman", secondEntry.title());
    assertEquals(
        "/opds/catalog/publishers/dc%20comics/series/superman",
        secondEntry.links().getFirst().href());

    verify(this.publicationCatalogService).findSeriesByPublisher(publisher);
    verify(this.catalogUrlUtils).encodePathSegment(TEST_PUBLISHER_ID);
    verify(this.catalogUrlUtils).encodePathSegment("batman");
    verify(this.catalogUrlUtils).encodePathSegment("superman");
  }

  @Test
  void findSeriesByPublisherWhenEmpty() {
    final PublisherSummary publisher = new PublisherSummary(TEST_PUBLISHER_ID, TEST_PUBLISHER_NAME);

    when(this.publicationCatalogService.findSeriesByPublisher(publisher)).thenReturn(List.of());

    final CatalogNavigation result = this.catalogNavigationService.findSeriesByPublisher(publisher);

    assertEquals(TEST_PUBLISHER_ID, result.id());
    assertEquals(TEST_PUBLISHER_NAME, result.title());
    assertEquals(0, result.entries().size());

    verify(this.publicationCatalogService).findSeriesByPublisher(publisher);
  }

  @Test
  void findSeriesByPublisherForAllComics() {
    final PublisherSummary publisher = new PublisherSummary(TEST_PUBLISHER_ID, TEST_PUBLISHER_NAME);
    final List<SeriesSummary> series = List.of(new SeriesSummary("batman", "Batman"));

    when(this.publicationCatalogService.findSeriesByPublisher(publisher)).thenReturn(series);
    when(this.catalogUrlUtils.encodePathSegment(TEST_PUBLISHER_ID)).thenReturn("dc%20comics");
    when(this.catalogUrlUtils.encodePathSegment("batman")).thenReturn("batman");

    final CatalogNavigation result =
        this.catalogNavigationService.findSeriesByPublisher("all", null, publisher);

    assertNotNull(result);
    assertEquals(TEST_PUBLISHER_ID, result.id());
    assertEquals(TEST_PUBLISHER_NAME, result.title());
    assertEquals(1, result.entries().size());

    final CatalogNavigationEntry entry = result.entries().getFirst();
    assertEquals("batman", entry.id());
    assertEquals("Batman", entry.title());
    assertEquals(
        "/opds/catalog/all/publishers/dc%20comics/series/batman", entry.links().getFirst().href());

    verify(this.publicationCatalogService).findSeriesByPublisher(publisher);
    verify(this.catalogUrlUtils).encodePathSegment(TEST_PUBLISHER_ID);
    verify(this.catalogUrlUtils).encodePathSegment("batman");
  }

  @Test
  void findSeriesByPublisherForUnreadComics() {
    final String email = "reader@example.com";
    final PublisherSummary publisher = new PublisherSummary(TEST_PUBLISHER_ID, TEST_PUBLISHER_NAME);
    final List<SeriesSummary> series = List.of(new SeriesSummary("batman", "Batman"));

    when(this.publicationCatalogService.findUnreadSeriesByPublisher(email, publisher))
        .thenReturn(series);
    when(this.catalogUrlUtils.encodePathSegment(TEST_PUBLISHER_ID)).thenReturn("dc%20comics");
    when(this.catalogUrlUtils.encodePathSegment("batman")).thenReturn("batman");

    final CatalogNavigation result =
        this.catalogNavigationService.findSeriesByPublisher("unread", email, publisher);

    assertNotNull(result);
    assertEquals(TEST_PUBLISHER_ID, result.id());
    assertEquals(TEST_PUBLISHER_NAME, result.title());
    assertEquals(1, result.entries().size());

    final CatalogNavigationEntry entry = result.entries().getFirst();
    assertEquals("batman", entry.id());
    assertEquals("Batman", entry.title());
    assertEquals(
        "/opds/catalog/unread/publishers/dc%20comics/series/batman",
        entry.links().getFirst().href());

    verify(this.publicationCatalogService).findUnreadSeriesByPublisher(email, publisher);
    verify(this.catalogUrlUtils).encodePathSegment(TEST_PUBLISHER_ID);
    verify(this.catalogUrlUtils).encodePathSegment("batman");
  }

  @Test
  void findSeriesByPublisherWithUnsupportedScope() {
    final PublisherSummary publisher = new PublisherSummary(TEST_PUBLISHER_ID, TEST_PUBLISHER_NAME);

    assertThrows(
        IllegalArgumentException.class,
        () -> this.catalogNavigationService.findSeriesByPublisher("unknown", null, publisher));

    verifyNoCatalogDataAccess();
  }

  private void assertRootEntry(
      final CatalogNavigationEntry entry, final String id, final String title, final String href) {
    assertEquals(id, entry.id());
    assertEquals(title, entry.title());
    assertEquals(1, entry.links().size());

    final CatalogNavigationLink link = entry.links().getFirst();
    assertEquals("children", link.relation());
    assertEquals(href, link.href());
    assertEquals("application/opds+json", link.mediaType());
    assertEquals(title, link.title());
    assertEquals(CatalogNavigationLink.TargetType.NAVIGATION, link.targetType());
  }

  private void assertCategoryEntry(
      final CatalogNavigationEntry entry, final String id, final String title, final String href) {
    assertRootEntry(entry, id, title, href);
  }

  private void verifyNoCatalogDataAccess() {
    org.mockito.Mockito.verifyNoInteractions(this.publicationCatalogService, this.catalogUrlUtils);
  }
}

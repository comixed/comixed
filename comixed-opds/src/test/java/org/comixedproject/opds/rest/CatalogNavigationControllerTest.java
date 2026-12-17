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

package org.comixedproject.opds.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.comixedproject.model.comicbooks.PublisherSummary;
import org.comixedproject.model.comicbooks.SeriesSummary;
import org.comixedproject.opds.model.*;
import org.comixedproject.opds.service.CatalogNavigationService;
import org.comixedproject.opds.service.OPDS1NavigationFeedMapper;
import org.comixedproject.opds.service.OPDS1PublicationFeedMapper;
import org.comixedproject.opds.service.OPDS2NavigationFeedMapper;
import org.comixedproject.opds.service.OPDS2PublicationFeedMapper;
import org.comixedproject.opds.service.PublicationAcquisitionService;
import org.comixedproject.opds.service.PublicationCatalogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class CatalogNavigationControllerTest {
  private static final String ROOT_HREF = "/opds/catalog";
  private static final String PUBLISHERS_HREF = "/opds/catalog/publishers";
  private static final String SERIES_HREF = "/opds/catalog/publishers/marvel/series";
  private static final String PUBLICATIONS_HREF =
      "/opds/catalog/publishers/marvel/series/batman-v2026";
  private static final String SEARCH_HREF = "/opds/catalog/search";

  private static final String PUBLISHER_NAME = "marvel";
  private static final String SERIES_NAME = "batman-v2026";
  private static final String SEARCH_TERM = "batman";

  private static final int PAGE_NUMBER = 1;
  private static final int PAGE_SIZE = 10;

  private static final UUID PUBLICATION_ID =
      UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");

  @Mock private CatalogNavigationService catalogNavigationService;
  @Mock private PublicationCatalogService publicationCatalogService;
  @Mock private PublicationAcquisitionService publicationAcquisitionService;
  @Mock private OPDS1NavigationFeedMapper opds1NavigationFeedMapper;
  @Mock private OPDS2NavigationFeedMapper opds2NavigationFeedMapper;
  @Mock private OPDS1PublicationFeedMapper opds1PublicationFeedMapper;
  @Mock private OPDS2PublicationFeedMapper opds2PublicationFeedMapper;
  @Mock private HttpServletRequest request;

  @InjectMocks private CatalogNavigationController controller;

  private PublisherSummary publisher;
  private SeriesSummary series;
  private Publication publication;
  private Page<Publication> publicationPage;

  @BeforeEach
  void setUp() {
    this.publisher = new PublisherSummary(PUBLISHER_NAME, "Marvel");
    this.series = new SeriesSummary(SERIES_NAME, "Batman V2026");

    this.publication =
        new Publication(
            PUBLICATION_ID,
            "Batman #1",
            null,
            "Marvel",
            null,
            "Batman",
            "2026",
            "1",
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            Map.of());

    this.publicationPage =
        new PageImpl<>(List.of(this.publication), PageRequest.of(PAGE_NUMBER, PAGE_SIZE), 21);
  }

  @Test
  void getRootCatalogAsOPDS1() {
    final CatalogNavigation navigation = new CatalogNavigation("root", "Catalog", List.of());
    final OPDS1Feed expected = mock(OPDS1Feed.class);

    when(this.request.getRequestURI()).thenReturn(ROOT_HREF);
    when(this.catalogNavigationService.findRoot()).thenReturn(navigation);
    when(this.opds1NavigationFeedMapper.map(
            eq(navigation), eq(ROOT_HREF), eq(ROOT_HREF), any(Instant.class)))
        .thenReturn(expected);

    assertSame(expected, this.controller.getRootCatalogAsOPDS1(this.request));

    verify(this.catalogNavigationService).findRoot();
  }

  @Test
  void getRootCatalogAsOPDS2() {
    final CatalogNavigation navigation = new CatalogNavigation("root", "Catalog", List.of());
    final OPDS2NavigationFeed expected = mock(OPDS2NavigationFeed.class);

    when(this.request.getRequestURI()).thenReturn(ROOT_HREF);
    when(this.catalogNavigationService.findRoot()).thenReturn(navigation);
    when(this.opds2NavigationFeedMapper.map(navigation, ROOT_HREF)).thenReturn(expected);

    assertSame(expected, this.controller.getRootCatalogAsOPDS2(this.request));

    verify(this.catalogNavigationService).findRoot();
  }

  @Test
  void getPublishersAsOPDS1() {
    final CatalogNavigation navigation =
        new CatalogNavigation("publishers", "Publishers", List.of());
    final OPDS1Feed expected = mock(OPDS1Feed.class);

    when(this.request.getRequestURI()).thenReturn(PUBLISHERS_HREF);
    when(this.catalogNavigationService.findPublishers()).thenReturn(navigation);
    when(this.opds1NavigationFeedMapper.map(
            eq(navigation), eq(PUBLISHERS_HREF), eq(ROOT_HREF), any(Instant.class)))
        .thenReturn(expected);

    assertSame(expected, this.controller.getPublishersAsOPDS1(this.request));

    verify(this.catalogNavigationService).findPublishers();
  }

  @Test
  void getPublishersAsOPDS2() {
    final CatalogNavigation navigation =
        new CatalogNavigation("publishers", "Publishers", List.of());
    final OPDS2NavigationFeed expected = mock(OPDS2NavigationFeed.class);

    when(this.request.getRequestURI()).thenReturn(PUBLISHERS_HREF);
    when(this.catalogNavigationService.findPublishers()).thenReturn(navigation);
    when(this.opds2NavigationFeedMapper.map(navigation, PUBLISHERS_HREF)).thenReturn(expected);

    assertSame(expected, this.controller.getPublishersAsOPDS2(this.request));

    verify(this.catalogNavigationService).findPublishers();
  }

  @Test
  void getPublisherSeriesAsOPDS1() {
    final CatalogNavigation navigation = new CatalogNavigation(PUBLISHER_NAME, "Marvel", List.of());
    final OPDS1Feed expected = mock(OPDS1Feed.class);

    when(this.request.getRequestURI()).thenReturn(SERIES_HREF);
    when(this.publicationCatalogService.findPublisherByName(PUBLISHER_NAME))
        .thenReturn(Optional.of(this.publisher));
    when(this.catalogNavigationService.findSeriesByPublisher(this.publisher))
        .thenReturn(navigation);
    when(this.opds1NavigationFeedMapper.map(
            eq(navigation), eq(SERIES_HREF), eq(ROOT_HREF), any(Instant.class)))
        .thenReturn(expected);

    assertSame(expected, this.controller.getPublisherSeriesAsOPDS1(PUBLISHER_NAME, this.request));

    verify(this.catalogNavigationService).findSeriesByPublisher(this.publisher);
  }

  @Test
  void getPublisherSeriesAsOPDS2() {
    final CatalogNavigation navigation = new CatalogNavigation(PUBLISHER_NAME, "Marvel", List.of());
    final OPDS2NavigationFeed expected = mock(OPDS2NavigationFeed.class);

    when(this.request.getRequestURI()).thenReturn(SERIES_HREF);
    when(this.publicationCatalogService.findPublisherByName(PUBLISHER_NAME))
        .thenReturn(Optional.of(this.publisher));
    when(this.catalogNavigationService.findSeriesByPublisher(this.publisher))
        .thenReturn(navigation);
    when(this.opds2NavigationFeedMapper.map(navigation, SERIES_HREF)).thenReturn(expected);

    assertSame(expected, this.controller.getPublisherSeriesAsOPDS2(PUBLISHER_NAME, this.request));

    verify(this.catalogNavigationService).findSeriesByPublisher(this.publisher);
  }

  @Test
  void getSeriesPublicationsAsOPDS1() {
    final OPDS1PublicationFeed expected = mock(OPDS1PublicationFeed.class);

    when(this.request.getRequestURI()).thenReturn(PUBLICATIONS_HREF);
    stubPublisherAndSeries();
    stubPublications();
    when(this.publicationAcquisitionService.findByPublicationId(PUBLICATION_ID))
        .thenReturn(Optional.empty());
    when(this.opds1PublicationFeedMapper.map(
            argThat(page -> page.getContent().isEmpty()),
            eq(this.series.displayName()),
            eq(PUBLICATIONS_HREF),
            eq(ROOT_HREF),
            any(Instant.class),
            eq(Map.of())))
        .thenReturn(expected);

    assertSame(
        expected,
        this.controller.getSeriesPublicationsAsOPDS1(
            PUBLISHER_NAME, SERIES_NAME, PAGE_NUMBER, PAGE_SIZE, this.request));

    verify(this.publicationCatalogService)
        .findByPublisherAndSeries(
            this.publisher, this.series, PageRequest.of(PAGE_NUMBER, PAGE_SIZE));
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  void getSeriesPublicationsAsOPDS2() {
    final OPDS2PublicationFeed expected = mock(OPDS2PublicationFeed.class);

    when(this.request.getRequestURI()).thenReturn(PUBLICATIONS_HREF);
    stubPublisherAndSeries();
    stubPublications();
    when(this.publicationAcquisitionService.findByPublicationId(PUBLICATION_ID))
        .thenReturn(Optional.empty());
    when(this.opds2PublicationFeedMapper.map(
            argThat(page -> page.getContent().isEmpty()),
            eq(this.series.displayName()),
            eq(PUBLICATIONS_HREF),
            eq(ROOT_HREF),
            eq(Map.of())))
        .thenReturn(expected);

    assertSame(
        expected,
        this.controller.getSeriesPublicationsAsOPDS2(
            PUBLISHER_NAME, SERIES_NAME, PAGE_NUMBER, PAGE_SIZE, this.request));

    verify(this.publicationCatalogService)
        .findByPublisherAndSeries(
            this.publisher, this.series, PageRequest.of(PAGE_NUMBER, PAGE_SIZE));
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  void getSeriesPublicationsWhenPublisherDoesNotExist() {
    when(this.publicationCatalogService.findPublisherByName(PUBLISHER_NAME))
        .thenReturn(Optional.empty());

    final ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class,
            () ->
                this.controller.getSeriesPublicationsAsOPDS2(
                    PUBLISHER_NAME, SERIES_NAME, PAGE_NUMBER, PAGE_SIZE, this.request));

    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
  }

  @Test
  void getSeriesPublicationsWhenSeriesDoesNotExist() {
    when(this.publicationCatalogService.findPublisherByName(PUBLISHER_NAME))
        .thenReturn(Optional.of(this.publisher));
    when(this.publicationCatalogService.findSeriesByName(this.publisher, SERIES_NAME))
        .thenReturn(Optional.empty());

    final ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class,
            () ->
                this.controller.getSeriesPublicationsAsOPDS2(
                    PUBLISHER_NAME, SERIES_NAME, PAGE_NUMBER, PAGE_SIZE, this.request));

    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
  }

  @Test
  void getSeriesPublicationsWhenPageIsNegative() {
    stubPublisherAndSeries();

    final ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class,
            () ->
                this.controller.getSeriesPublicationsAsOPDS2(
                    PUBLISHER_NAME, SERIES_NAME, -1, PAGE_SIZE, this.request));

    assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
  }

  @Test
  void getSeriesPublicationsWhenPageSizeIsNotPositive() {
    stubPublisherAndSeries();

    final ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class,
            () ->
                this.controller.getSeriesPublicationsAsOPDS2(
                    PUBLISHER_NAME, SERIES_NAME, PAGE_NUMBER, 0, this.request));

    assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
  }

  @Test
  void searchAsOPDS1() {
    final OPDS1PublicationFeed expected = mock(OPDS1PublicationFeed.class);

    when(this.request.getRequestURI()).thenReturn(SEARCH_HREF);
    when(this.request.getQueryString()).thenReturn("q=batman&page=1&size=10");
    when(this.publicationCatalogService.search(SEARCH_TERM, PageRequest.of(PAGE_NUMBER, PAGE_SIZE)))
        .thenReturn(this.publicationPage);
    when(this.publicationAcquisitionService.findByPublicationId(PUBLICATION_ID))
        .thenReturn(Optional.empty());
    when(this.opds1PublicationFeedMapper.map(
            argThat(page -> page.getContent().isEmpty()),
            eq("Search results: " + SEARCH_TERM),
            eq(SEARCH_HREF + "?q=batman&page=1&size=10"),
            eq(ROOT_HREF),
            any(Instant.class),
            eq(Map.of())))
        .thenReturn(expected);

    assertSame(
        expected,
        this.controller.searchAsOPDS1(
            SEARCH_TERM, false, PAGE_NUMBER, PAGE_SIZE, null, this.request));

    verify(this.publicationCatalogService)
        .search(SEARCH_TERM, PageRequest.of(PAGE_NUMBER, PAGE_SIZE));
    verify(this.publicationAcquisitionService).findByPublicationId(PUBLICATION_ID);
  }

  @Test
  void searchAsOPDS2() {
    final OPDS2PublicationFeed expected = mock(OPDS2PublicationFeed.class);

    when(this.request.getRequestURI()).thenReturn(SEARCH_HREF);
    when(this.request.getQueryString()).thenReturn("q=batman&page=1&size=10");
    when(this.publicationCatalogService.search(SEARCH_TERM, PageRequest.of(PAGE_NUMBER, PAGE_SIZE)))
        .thenReturn(this.publicationPage);
    when(this.publicationAcquisitionService.findByPublicationId(PUBLICATION_ID))
        .thenReturn(Optional.empty());
    when(this.opds2PublicationFeedMapper.map(
            argThat(page -> page.getContent().isEmpty()),
            eq("Search results: " + SEARCH_TERM),
            eq(SEARCH_HREF + "?q=batman&page=1&size=10"),
            eq(ROOT_HREF),
            eq(Map.of())))
        .thenReturn(expected);

    assertSame(
        expected,
        this.controller.searchAsOPDS2(
            SEARCH_TERM, false, PAGE_NUMBER, PAGE_SIZE, null, this.request));

    verify(this.publicationCatalogService)
        .search(SEARCH_TERM, PageRequest.of(PAGE_NUMBER, PAGE_SIZE));
  }

  @Test
  void searchUnreadAsOPDS1UsesAuthenticatedPrincipal() {
    final Principal principal = mock(Principal.class);
    final OPDS1PublicationFeed expected = mock(OPDS1PublicationFeed.class);

    when(principal.getName()).thenReturn("reader@comixedproject.org");
    when(this.request.getRequestURI()).thenReturn(SEARCH_HREF);
    when(this.request.getQueryString()).thenReturn("q=batman&unread=true&page=1&size=10");
    when(this.publicationCatalogService.searchUnread(
            "reader@comixedproject.org", SEARCH_TERM, PageRequest.of(PAGE_NUMBER, PAGE_SIZE)))
        .thenReturn(this.publicationPage);
    when(this.publicationAcquisitionService.findByPublicationId(PUBLICATION_ID))
        .thenReturn(Optional.empty());
    when(this.opds1PublicationFeedMapper.map(
            argThat(page -> page.getContent().isEmpty()),
            eq("Search results: " + SEARCH_TERM),
            eq(SEARCH_HREF + "?q=batman&unread=true&page=1&size=10"),
            eq(ROOT_HREF),
            any(Instant.class),
            eq(Map.of())))
        .thenReturn(expected);

    assertSame(
        expected,
        this.controller.searchAsOPDS1(
            SEARCH_TERM, true, PAGE_NUMBER, PAGE_SIZE, principal, this.request));

    verify(this.publicationCatalogService)
        .searchUnread(
            "reader@comixedproject.org", SEARCH_TERM, PageRequest.of(PAGE_NUMBER, PAGE_SIZE));
  }

  @Test
  void searchUnreadAsOPDS2UsesAuthenticatedPrincipal() {
    final Principal principal = mock(Principal.class);
    final OPDS2PublicationFeed expected = mock(OPDS2PublicationFeed.class);

    when(principal.getName()).thenReturn("reader@comixedproject.org");
    when(this.request.getRequestURI()).thenReturn(SEARCH_HREF);
    when(this.request.getQueryString()).thenReturn("q=batman&unread=true");
    when(this.publicationCatalogService.searchUnread(
            "reader@comixedproject.org", SEARCH_TERM, PageRequest.of(0, 20)))
        .thenReturn(this.publicationPage);
    when(this.publicationAcquisitionService.findByPublicationId(PUBLICATION_ID))
        .thenReturn(Optional.empty());
    when(this.opds2PublicationFeedMapper.map(
            argThat(page -> page.getContent().isEmpty()),
            eq("Search results: " + SEARCH_TERM),
            eq(SEARCH_HREF + "?q=batman&unread=true"),
            eq(ROOT_HREF),
            eq(Map.of())))
        .thenReturn(expected);

    assertSame(
        expected, this.controller.searchAsOPDS2(SEARCH_TERM, true, 0, 20, principal, this.request));

    verify(this.publicationCatalogService)
        .searchUnread("reader@comixedproject.org", SEARCH_TERM, PageRequest.of(0, 20));
  }

  @Test
  void searchWhenSearchTermIsEmpty() {
    final ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class,
            () -> this.controller.searchAsOPDS2("  ", false, 0, 20, null, this.request));

    assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
  }

  @Test
  void searchWhenPageIsNegative() {
    final ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class,
            () ->
                this.controller.searchAsOPDS2(
                    SEARCH_TERM, false, -1, PAGE_SIZE, null, this.request));

    assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
  }

  @Test
  void searchWhenPageSizeIsNotPositive() {
    final ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class,
            () -> this.controller.searchAsOPDS2(SEARCH_TERM, false, 0, 0, null, this.request));

    assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
  }

  @Test
  void searchUnreadWhenPrincipalIsMissing() {
    final ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class,
            () -> this.controller.searchAsOPDS2(SEARCH_TERM, true, 0, 20, null, this.request));

    assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
  }

  @Test
  void getSearchDescription() {
    final OpenSearchDescription result = this.controller.getSearchDescription();

    assertEquals("ComiXed", result.getShortName());
    assertEquals("Search the ComiXed comic book catalog", result.getDescription());
    assertEquals(1, result.getUrls().size());

    assertEquals(OPDS1PublicationFeed.MEDIA_TYPE, result.getUrls().get(0).getType());
    assertEquals(
        "/opds/catalog/search?q={searchTerms}&size={count?}&page={startPage?}&unread={comixed:unread?}",
        result.getUrls().get(0).getTemplate());
    assertEquals("0", result.getUrls().get(0).getPageOffset());
    assertEquals(OpenSearchUrl.COMIXED_NAMESPACE, result.getUrls().get(0).getComixedNamespace());
    assertEquals(1, result.getQueries().size());
    assertEquals("example", result.getQueries().getFirst().getRole());
    assertEquals("batman", result.getQueries().getFirst().getSearchTerms());
  }

  private void stubPublisherAndSeries() {
    when(this.publicationCatalogService.findPublisherByName(PUBLISHER_NAME))
        .thenReturn(Optional.of(this.publisher));
    when(this.publicationCatalogService.findSeriesByName(this.publisher, SERIES_NAME))
        .thenReturn(Optional.of(this.series));
  }

  private void stubPublications() {
    when(this.publicationCatalogService.findByPublisherAndSeries(
            this.publisher, this.series, PageRequest.of(PAGE_NUMBER, PAGE_SIZE)))
        .thenReturn(this.publicationPage);
  }
}

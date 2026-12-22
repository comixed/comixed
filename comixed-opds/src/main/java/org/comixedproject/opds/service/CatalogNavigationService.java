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

import java.util.List;
import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.comixedproject.model.comicbooks.ComicTagType;
import org.comixedproject.model.comicbooks.PublisherSummary;
import org.comixedproject.model.comicbooks.SeriesSummary;
import org.comixedproject.opds.model.CatalogNavigation;
import org.comixedproject.opds.model.CatalogNavigationEntry;
import org.comixedproject.opds.model.CatalogNavigationLink;
import org.comixedproject.opds.model.CatalogNavigationLink.TargetType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * <code>CatalogNavigationService</code> provides methods for navigation through the library via
 * OPDS.
 *
 * @author Darryl L. Pierce
 */
@Service
@Log4j2
@Transactional(readOnly = true)
public class CatalogNavigationService {
  private static final String ROOT_NAVIGATION_ID = "root";
  private static final String ROOT_NAVIGATION_TITLE = "Catalog";
  private static final String ALL_COMICS_NAVIGATION_ID = "all";
  private static final String ALL_COMICS_NAVIGATION_TITLE = "All Comics";
  private static final String UNREAD_COMICS_NAVIGATION_ID = "unread";
  private static final String UNREAD_COMICS_NAVIGATION_TITLE = "Unread Comics";
  private static final String READING_LISTS_NAVIGATION_ID = "reading-lists";
  private static final String READING_LISTS_NAVIGATION_TITLE = "Reading Lists";
  private static final String CATEGORIES_NAVIGATION_URL = "/opds/catalog/%s";
  private static final String CATEGORY_NAVIGATION_URL = "/opds/catalog/%s/%s";
  private static final String PUBLISHERS_NAVIGATION_ID = "publishers";
  private static final String PUBLISHERS_NAVIGATION_TITLE = "Publishers";
  private static final String SCOPED_PUBLISHERS_NAVIGATION_URL =
      "/opds/catalog/%s/publishers/%s/series";
  private static final String SCOPED_SERIES_NAVIGATION_URL =
      "/opds/catalog/%s/publishers/%s/series/%s";
  private static final String SCOPED_GLOBAL_SERIES_NAVIGATION_URL = "/opds/catalog/%s/series/%s";
  private static final String SCOPED_TAG_NAVIGATION_URL = "/opds/catalog/%s/%s/%s";
  private static final String SERIES_NAVIGATION_URL = "/opds/catalog/publishers/%s/series";
  private static final String PUBLICATIONS_NAVIGATION_URL = "/opds/catalog/publishers/%s/series/%s";
  private static final String CHILDREN_RELATION = "children";
  private static final String OPDS_JSON_MEDIA_TYPE = "application/opds+json";

  private static final List<String> CATEGORY_IDS =
      List.of("publishers", "series", "characters", "teams", "locations", "stories");

  private static final List<String> CATEGORY_TITLES =
      List.of("Publishers", "Series", "Characters", "Teams", "Locations", "Stories");

  @Autowired private PublicationCatalogService publicationCatalogService;
  @Autowired private CatalogUrlUtils catalogUrlUtils;

  public CatalogNavigation findRoot() {
    log.debug("Building root catalog navigation");

    final CatalogNavigationEntry allComicsEntry =
        createRootEntry(
            ALL_COMICS_NAVIGATION_ID,
            ALL_COMICS_NAVIGATION_TITLE,
            String.format(CATEGORIES_NAVIGATION_URL, ALL_COMICS_NAVIGATION_ID));

    final CatalogNavigationEntry unreadComicsEntry =
        createRootEntry(
            UNREAD_COMICS_NAVIGATION_ID,
            UNREAD_COMICS_NAVIGATION_TITLE,
            String.format(CATEGORIES_NAVIGATION_URL, UNREAD_COMICS_NAVIGATION_ID));

    final CatalogNavigationEntry readingListsEntry =
        createRootEntry(
            READING_LISTS_NAVIGATION_ID,
            READING_LISTS_NAVIGATION_TITLE,
            "/opds/catalog/reading-lists");

    return new CatalogNavigation(
        ROOT_NAVIGATION_ID,
        ROOT_NAVIGATION_TITLE,
        List.of(allComicsEntry, unreadComicsEntry, readingListsEntry));
  }

  public CatalogNavigation findCategories(@NonNull final String scope) {
    if (!ALL_COMICS_NAVIGATION_ID.equals(scope) && !UNREAD_COMICS_NAVIGATION_ID.equals(scope)) {
      throw new IllegalArgumentException("Unsupported catalog scope: " + scope);
    }

    log.debug("Building catalog categories for scope: {}", scope);

    final List<CatalogNavigationEntry> entries =
        java.util.stream.IntStream.range(0, CATEGORY_IDS.size())
            .mapToObj(
                index ->
                    createCategoryEntry(scope, CATEGORY_IDS.get(index), CATEGORY_TITLES.get(index)))
            .toList();

    final String title =
        ALL_COMICS_NAVIGATION_ID.equals(scope)
            ? ALL_COMICS_NAVIGATION_TITLE
            : UNREAD_COMICS_NAVIGATION_TITLE;

    return new CatalogNavigation(scope, title, entries);
  }

  public CatalogNavigation findTagValues(
      @NonNull final String scope,
      @NonNull final String category,
      final String email,
      @NonNull final ComicTagType type) {
    if (!ALL_COMICS_NAVIGATION_ID.equals(scope) && !UNREAD_COMICS_NAVIGATION_ID.equals(scope)) {
      throw new IllegalArgumentException("Unsupported catalog scope: " + scope);
    }

    if (!CATEGORY_IDS.contains(category)
        || "publishers".equals(category)
        || "series".equals(category)) {
      throw new IllegalArgumentException("Unsupported tag category: " + category);
    }

    log.debug("Building {} navigation for scope: {}", category, scope);

    final List<String> tagValues =
        ALL_COMICS_NAVIGATION_ID.equals(scope)
            ? this.publicationCatalogService.findAllTagValuesByType(type)
            : this.publicationCatalogService.findUnreadTagValuesByType(
                java.util.Objects.requireNonNull(email, "Email is required for unread tag values"),
                type);

    final List<CatalogNavigationEntry> entries =
        tagValues.stream()
            .map(
                value -> {
                  final String normalizedValue = value.toLowerCase(java.util.Locale.ROOT);
                  final String href =
                      String.format(
                          SCOPED_TAG_NAVIGATION_URL,
                          scope,
                          category,
                          this.catalogUrlUtils.encodePathSegment(normalizedValue));

                  return new CatalogNavigationEntry(
                      normalizedValue,
                      value,
                      null,
                      List.of(
                          new CatalogNavigationLink(
                              CHILDREN_RELATION,
                              href,
                              OPDS_JSON_MEDIA_TYPE,
                              value,
                              TargetType.PUBLICATIONS)));
                })
            .toList();

    final String scopeTitle =
        ALL_COMICS_NAVIGATION_ID.equals(scope)
            ? ALL_COMICS_NAVIGATION_TITLE
            : UNREAD_COMICS_NAVIGATION_TITLE;

    final String categoryTitle = CATEGORY_TITLES.get(CATEGORY_IDS.indexOf(category));

    return new CatalogNavigation(scope + "-" + category, scopeTitle + " " + categoryTitle, entries);
  }

  public CatalogNavigation findSeries(@NonNull final String scope, final String email) {
    if (!ALL_COMICS_NAVIGATION_ID.equals(scope) && !UNREAD_COMICS_NAVIGATION_ID.equals(scope)) {
      throw new IllegalArgumentException("Unsupported catalog scope: " + scope);
    }

    log.debug("Building global series navigation for scope: {}", scope);

    final List<SeriesSummary> series =
        ALL_COMICS_NAVIGATION_ID.equals(scope)
            ? this.publicationCatalogService.findAllSeries()
            : this.publicationCatalogService.findUnreadSeries(
                java.util.Objects.requireNonNull(email, "Email is required for unread series"));

    final List<CatalogNavigationEntry> entries =
        series.stream()
            .map(
                item -> {
                  final String href =
                      String.format(
                          SCOPED_GLOBAL_SERIES_NAVIGATION_URL,
                          scope,
                          this.catalogUrlUtils.encodePathSegment(item.normalizedName()));

                  return new CatalogNavigationEntry(
                      item.normalizedName(),
                      item.displayName(),
                      null,
                      List.of(
                          new CatalogNavigationLink(
                              CHILDREN_RELATION,
                              href,
                              OPDS_JSON_MEDIA_TYPE,
                              item.displayName(),
                              TargetType.PUBLICATIONS)));
                })
            .toList();

    final String title =
        ALL_COMICS_NAVIGATION_ID.equals(scope)
            ? ALL_COMICS_NAVIGATION_TITLE
            : UNREAD_COMICS_NAVIGATION_TITLE;

    return new CatalogNavigation(scope + "-series", title + " Series", entries);
  }

  public CatalogNavigation findPublishers() {
    log.debug("Building publisher navigation");

    final List<CatalogNavigationEntry> entries =
        this.publicationCatalogService.findAllPublishers().stream()
            .map(this::createPublisherEntry)
            .toList();

    return new CatalogNavigation(PUBLISHERS_NAVIGATION_ID, PUBLISHERS_NAVIGATION_TITLE, entries);
  }

  public CatalogNavigation findPublishers(@NonNull final String scope, final String email) {
    if (!ALL_COMICS_NAVIGATION_ID.equals(scope) && !UNREAD_COMICS_NAVIGATION_ID.equals(scope)) {
      throw new IllegalArgumentException("Unsupported catalog scope: " + scope);
    }

    log.debug("Building publisher navigation for scope: {}", scope);

    final List<PublisherSummary> publishers =
        ALL_COMICS_NAVIGATION_ID.equals(scope)
            ? this.publicationCatalogService.findAllPublishers()
            : this.publicationCatalogService.findUnreadPublishers(
                java.util.Objects.requireNonNull(email, "Email is required for unread publishers"));

    final List<CatalogNavigationEntry> entries =
        publishers.stream().map(publisher -> createScopedPublisherEntry(scope, publisher)).toList();

    final String title =
        ALL_COMICS_NAVIGATION_ID.equals(scope)
            ? ALL_COMICS_NAVIGATION_TITLE
            : UNREAD_COMICS_NAVIGATION_TITLE;

    return new CatalogNavigation(scope + "-publishers", title + " Publishers", entries);
  }

  public CatalogNavigation findSeriesByPublisher(@NonNull final PublisherSummary publisher) {
    log.debug("Building series navigation for publisher: {}", publisher.displayName());

    final String encodedPublisher =
        this.catalogUrlUtils.encodePathSegment(publisher.normalizedName());

    final List<CatalogNavigationEntry> entries =
        this.publicationCatalogService.findSeriesByPublisher(publisher).stream()
            .map(series -> createSeriesEntry(encodedPublisher, series))
            .toList();

    return new CatalogNavigation(publisher.normalizedName(), publisher.displayName(), entries);
  }

  public CatalogNavigation findSeriesByPublisher(
      @NonNull final String scope, final String email, @NonNull final PublisherSummary publisher) {
    if (!ALL_COMICS_NAVIGATION_ID.equals(scope) && !UNREAD_COMICS_NAVIGATION_ID.equals(scope)) {
      throw new IllegalArgumentException("Unsupported catalog scope: " + scope);
    }

    log.debug(
        "Building series navigation for publisher: {} (scope: {})", publisher.displayName(), scope);

    final String encodedPublisher =
        this.catalogUrlUtils.encodePathSegment(publisher.normalizedName());

    final List<SeriesSummary> series =
        ALL_COMICS_NAVIGATION_ID.equals(scope)
            ? this.publicationCatalogService.findSeriesByPublisher(publisher)
            : this.publicationCatalogService.findUnreadSeriesByPublisher(
                java.util.Objects.requireNonNull(email, "Email is required for unread series"),
                publisher);

    final List<CatalogNavigationEntry> entries =
        series.stream()
            .map(
                item -> {
                  final String href =
                      String.format(
                          SCOPED_SERIES_NAVIGATION_URL,
                          scope,
                          encodedPublisher,
                          this.catalogUrlUtils.encodePathSegment(item.normalizedName()));

                  return new CatalogNavigationEntry(
                      item.normalizedName(),
                      item.displayName(),
                      null,
                      List.of(
                          new CatalogNavigationLink(
                              CHILDREN_RELATION,
                              href,
                              OPDS_JSON_MEDIA_TYPE,
                              item.displayName(),
                              TargetType.PUBLICATIONS)));
                })
            .toList();

    return new CatalogNavigation(publisher.normalizedName(), publisher.displayName(), entries);
  }

  private CatalogNavigationEntry createRootEntry(
      final String id, final String title, final String href) {
    return new CatalogNavigationEntry(
        id,
        title,
        null,
        List.of(
            new CatalogNavigationLink(
                CHILDREN_RELATION, href, OPDS_JSON_MEDIA_TYPE, title, TargetType.NAVIGATION)));
  }

  private CatalogNavigationEntry createCategoryEntry(
      final String scope, final String categoryId, final String categoryTitle) {
    final String href = String.format(CATEGORY_NAVIGATION_URL, scope, categoryId);

    return createRootEntry(categoryId, categoryTitle, href);
  }

  private CatalogNavigationEntry createPublisherEntry(final PublisherSummary publisher) {
    final String href =
        String.format(
            SERIES_NAVIGATION_URL,
            this.catalogUrlUtils.encodePathSegment(publisher.normalizedName()));

    return new CatalogNavigationEntry(
        publisher.normalizedName(),
        publisher.displayName(),
        null,
        List.of(
            new CatalogNavigationLink(
                CHILDREN_RELATION,
                href,
                OPDS_JSON_MEDIA_TYPE,
                publisher.displayName(),
                TargetType.NAVIGATION)));
  }

  private CatalogNavigationEntry createScopedPublisherEntry(
      final String scope, final PublisherSummary publisher) {
    final String href =
        String.format(
            SCOPED_PUBLISHERS_NAVIGATION_URL,
            scope,
            this.catalogUrlUtils.encodePathSegment(publisher.normalizedName()));

    return new CatalogNavigationEntry(
        publisher.normalizedName(),
        publisher.displayName(),
        null,
        List.of(
            new CatalogNavigationLink(
                CHILDREN_RELATION,
                href,
                OPDS_JSON_MEDIA_TYPE,
                publisher.displayName(),
                TargetType.NAVIGATION)));
  }

  private CatalogNavigationEntry createSeriesEntry(
      final String encodedPublisher, final SeriesSummary series) {
    final String href =
        String.format(
            PUBLICATIONS_NAVIGATION_URL,
            encodedPublisher,
            this.catalogUrlUtils.encodePathSegment(series.normalizedName()));

    return new CatalogNavigationEntry(
        series.normalizedName(),
        series.displayName(),
        null,
        List.of(
            new CatalogNavigationLink(
                CHILDREN_RELATION,
                href,
                OPDS_JSON_MEDIA_TYPE,
                series.displayName(),
                TargetType.PUBLICATIONS)));
  }
}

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

import java.util.*;
import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.comixedproject.model.comicbooks.Comic;
import org.comixedproject.model.comicbooks.ComicTagType;
import org.comixedproject.model.comicbooks.PublisherSummary;
import org.comixedproject.model.comicbooks.SeriesSummary;
import org.comixedproject.opds.model.Publication;
import org.comixedproject.repositories.comicbooks.projection.ComicSummary;
import org.comixedproject.service.comicbooks.ComicService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * <code>PublicationCatalogService</code>
 *
 * @author Darryl L. Pierce
 */
@Service
@Log4j2
@Transactional(readOnly = true)
public class PublicationCatalogService {
  @Autowired private ComicService comicService;
  @Autowired private PublicationMapper publicationMapper;

  public List<Publication> findAll() {
    log.debug("Finding all publications");
    return mapSummaries(this.comicService.findAllSummaries());
  }

  public List<Publication> findUnread(@NonNull final String email) {
    log.debug("Finding all unread publications: {}", email);
    return mapSummaries(this.comicService.findUnreadSummaries(email));
  }

  public Optional<Publication> findById(@NonNull final UUID publicationId) {
    log.debug("Finding publication by UUID: {}", publicationId);

    return this.comicService.findByUuid(publicationId).map(this.publicationMapper::map);
  }

  public List<PublisherSummary> findAllPublishers() {
    log.debug("Finding all publishers");
    return this.comicService.findAllPublishers();
  }

  public List<PublisherSummary> findUnreadPublishers(@NonNull final String email) {
    log.debug("Finding unread publishers for: {}", email);
    return this.comicService.findUnreadPublishers(email);
  }

  public List<String> findAllTagValuesByType(@NonNull final ComicTagType type) {
    log.debug("Finding all tag values for type: {}", type);
    return this.comicService.findAllTagValuesByType(type);
  }

  public List<String> findUnreadTagValuesByType(
      @NonNull final String email, @NonNull final ComicTagType type) {
    log.debug("Finding unread tag values for type: {} ({})", type, email);
    return this.comicService.findUnreadTagValuesByType(email, type);
  }

  public List<Publication> findByTagValue(
      @NonNull final ComicTagType type, @NonNull final String value) {
    log.debug("Finding publications for tag type: {}, value: {}", type, value);

    return this.mapSummaries(this.comicService.findSummariesByTagValue(type, value));
  }

  public List<Publication> findUnreadByTagValue(
      @NonNull final String email, @NonNull final ComicTagType type, @NonNull final String value) {
    log.debug("Finding unread publications for tag type: {}, value: {} ({})", type, value, email);

    return this.mapSummaries(this.comicService.findUnreadSummariesByTagValue(email, type, value));
  }

  public Optional<PublisherSummary> findPublisherByName(@NonNull final String normalizedName) {
    log.debug("Finding publisher by name: {}", normalizedName);

    final String normalized = normalizedName.trim().toLowerCase(Locale.ROOT);

    return this.findAllPublishers().stream()
        .filter(publisher -> publisher.normalizedName().equals(normalized))
        .findFirst();
  }

  public Optional<SeriesSummary> findSeriesByName(
      @NonNull final PublisherSummary publisher, @NonNull final String normalizedName) {
    log.debug(
        "Finding series by name for publisher: {}, series: {}",
        publisher.displayName(),
        normalizedName);

    final String normalized = normalizedName.trim().toLowerCase(Locale.ROOT);

    return this.findSeriesByPublisher(publisher).stream()
        .filter(series -> series.normalizedName().equals(normalized))
        .findFirst();
  }

  public List<SeriesSummary> findSeriesByPublisher(@NonNull final PublisherSummary publisher) {
    log.debug("Finding series for publisher: {}", publisher.displayName());
    return this.comicService.findSeriesByPublisher(publisher.normalizedName());
  }

  public List<SeriesSummary> findUnreadSeriesByPublisher(
      @NonNull final String email, @NonNull final PublisherSummary publisher) {
    log.debug("Finding unread series for publisher: {} ({})", publisher.displayName(), email);
    return this.comicService.findUnreadSeriesByPublisher(email, publisher.normalizedName());
  }

  public List<SeriesSummary> findAllSeries() {
    log.debug("Finding all series");
    return this.comicService.findAllSeries();
  }

  public List<SeriesSummary> findUnreadSeries(@NonNull final String email) {
    log.debug("Finding unread series for: {}", email);
    return this.comicService.findUnreadSeries(email);
  }

  public Optional<SeriesSummary> findSeriesByName(@NonNull final String normalizedName) {
    log.debug("Finding series by name: {}", normalizedName);

    final String normalized = normalizedName.trim().toLowerCase(Locale.ROOT);

    return this.findAllSeries().stream()
        .filter(series -> series.normalizedName().equals(normalized))
        .findFirst();
  }

  public Optional<SeriesSummary> findUnreadSeriesByName(
      @NonNull final String email, @NonNull final String normalizedName) {
    log.debug("Finding unread series by name for {}: {}", email, normalizedName);

    final String normalized = normalizedName.trim().toLowerCase(Locale.ROOT);

    return this.findUnreadSeries(email).stream()
        .filter(series -> series.normalizedName().equals(normalized))
        .findFirst();
  }

  public List<Publication> findBySeries(@NonNull final SeriesSummary series) {
    log.debug("Finding publications for series: {}", series.displayName());

    return this.mapSummaries(this.comicService.findSummariesBySeries(series.normalizedName()));
  }

  public List<Publication> findUnreadBySeries(
      @NonNull final String email, @NonNull final SeriesSummary series) {
    log.debug("Finding unread publications for series: {} ({})", series.displayName(), email);

    return this.mapSummaries(
        this.comicService.findUnreadSummariesBySeries(email, series.normalizedName()));
  }

  public List<Publication> findByPublisherAndSeries(
      @NonNull final PublisherSummary publisher, @NonNull final SeriesSummary series) {
    log.debug(
        "Finding publications for publisher: {}, series: {}",
        publisher.displayName(),
        series.displayName());

    return mapSummaries(
        this.comicService.findSummariesByPublisherAndSeries(
            publisher.normalizedName(), series.normalizedName()));
  }

  public List<Publication> findUnreadByPublisherAndSeries(
      @NonNull final String email,
      @NonNull final PublisherSummary publisher,
      @NonNull final SeriesSummary series) {
    log.debug(
        "Finding unread publications for publisher: {}, series: {} ({})",
        publisher.displayName(),
        series.displayName(),
        email);

    return this.mapSummaries(
        this.comicService.findUnreadSummariesByPublisherAndSeries(
            email, publisher.normalizedName(), series.normalizedName()));
  }

  public List<Publication> search(@NonNull final String searchTerm) {
    log.debug("Searching publications: {}", searchTerm);
    return mapSummaries(this.comicService.findSummariesBySearchTerm(searchTerm));
  }

  public List<Publication> searchUnread(
      @NonNull final String email, @NonNull final String searchTerm) {
    log.debug("Searching unread publications for {}: {}", email, searchTerm);
    return mapSummaries(this.comicService.findUnreadSummariesBySearchTerm(email, searchTerm));
  }

  private List<Publication> mapSummaries(final List<ComicSummary> summaries) {
    if (summaries.isEmpty()) {
      return List.of();
    }

    final List<UUID> uuids = summaries.stream().map(ComicSummary::uuid).toList();
    final List<Comic> comics = this.comicService.findAllWithTagsByUuid(uuids);

    final Map<UUID, Comic> comicsByUuid = new HashMap<>();
    for (final Comic comic : comics) {
      comicsByUuid.put(comic.getUuid(), comic);
    }

    return summaries.stream()
        .map(ComicSummary::uuid)
        .map(comicsByUuid::get)
        .filter(Objects::nonNull)
        .map(this.publicationMapper::map)
        .toList();
  }
}

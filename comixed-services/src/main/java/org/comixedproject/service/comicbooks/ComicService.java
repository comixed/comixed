/*
 * ComiXed - A digital comic book library management application.
 * Copyright (C) 2026 The ComiXed Project.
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

package org.comixedproject.service.comicbooks;

import java.util.*;
import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.comixedproject.model.comicbooks.Comic;
import org.comixedproject.model.comicbooks.ComicTagType;
import org.comixedproject.model.comicbooks.PublisherSummary;
import org.comixedproject.model.comicbooks.SeriesSummary;
import org.comixedproject.model.library.DisplayableComic;
import org.comixedproject.repositories.comicbooks.ComicRepository;
import org.comixedproject.repositories.comicbooks.projection.ComicSeriesVolume;
import org.comixedproject.repositories.comicbooks.projection.ComicSummary;
import org.comixedproject.service.comicpages.ComicPageException;
import org.comixedproject.service.comicpages.PageCacheService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Log4j2
@Transactional(readOnly = true)
public class ComicService {
  @Autowired private ComicRepository comicRepository;
  @Autowired private PageCacheService pageCacheService;
  @Autowired private SortFieldAdaptor sortFieldAdaptor;

  public Optional<Comic> findByUuid(@NonNull final UUID uuid) {
    log.debug("Finding comic by UUID: {}", uuid);
    return this.comicRepository.findByUuid(uuid);
  }

  public Optional<ResponseEntity<byte[]>> getCoverPageContent(@NonNull final UUID uuid)
      throws ComicPageException {
    log.debug("Getting comic cover by UUID: {}", uuid);

    final Optional<Comic> comic = this.findByUuid(uuid);
    if (comic.isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(
        this.pageCacheService.getCoverPageContent(
            comic.get().getComicId(), PageCacheService.MISSING_COMIC_COVER_FILENAME));
  }

  public Comic getById(final long id) throws ComicException {
    log.debug("Finding comic by id: {}", id);
    final Optional<Comic> result = this.comicRepository.findByComicId(id);
    if (result.isEmpty()) {
      throw new ComicException(String.format("No such comic: id=%d", id));
    }
    return result.get();
  }

  public List<ComicSummary> findAllSummaries() {
    log.debug("Finding all summaries");
    return this.comicRepository.findAllSummaries();
  }

  public List<ComicSummary> findUnreadSummaries(@NonNull final String email) {
    log.debug("Finding unread summaries: {}", email);
    return this.comicRepository.findUnreadSummaries(email);
  }

  public List<PublisherSummary> findAllPublishers() {
    log.debug("Finding all publishers");

    final Map<String, String> publishersByNormalizedName = new TreeMap<>();

    for (final String publisher : this.comicRepository.findAllPublishers()) {
      final String normalizedName = publisher.toLowerCase(Locale.ROOT);

      publishersByNormalizedName.merge(
          normalizedName,
          publisher,
          (existing, candidate) -> existing.compareTo(candidate) <= 0 ? existing : candidate);
    }

    return publishersByNormalizedName.entrySet().stream()
        .map(entry -> new PublisherSummary(entry.getKey(), entry.getValue()))
        .toList();
  }

  public List<PublisherSummary> findUnreadPublishers(@NonNull final String email) {
    log.debug("Finding unread publishers: {}", email);

    final Map<String, String> publishersByNormalizedName = new TreeMap<>();

    for (final String publisher : this.comicRepository.findUnreadPublishers(email)) {
      final String normalizedName = publisher.toLowerCase(Locale.ROOT);

      publishersByNormalizedName.merge(
          normalizedName,
          publisher,
          (existing, candidate) -> existing.compareTo(candidate) <= 0 ? existing : candidate);
    }

    return publishersByNormalizedName.entrySet().stream()
        .map(entry -> new PublisherSummary(entry.getKey(), entry.getValue()))
        .toList();
  }

  public List<String> findAllTagValuesByType(@NonNull final ComicTagType type) {
    log.debug("Finding all tag values for type: {}", type);

    return this.mapTagValues(this.comicRepository.findAllTagValuesByType(type));
  }

  public List<String> findUnreadTagValuesByType(
      @NonNull final String email, @NonNull final ComicTagType type) {
    log.debug("Finding unread tag values for type: {} ({})", type, email);

    return this.mapTagValues(this.comicRepository.findUnreadTagValuesByType(email, type));
  }

  public List<ComicSummary> findSummariesByTagValue(
      @NonNull final ComicTagType type, @NonNull final String value) {
    final String normalizedValue = value.trim().toLowerCase(Locale.ROOT);

    log.debug("Finding comics for tag type: {}, value: {}", type, normalizedValue);

    return this.comicRepository.findSummariesByTagValue(type, normalizedValue);
  }

  public List<ComicSummary> findUnreadSummariesByTagValue(
      @NonNull final String email, @NonNull final ComicTagType type, @NonNull final String value) {
    final String normalizedValue = value.trim().toLowerCase(Locale.ROOT);

    log.debug(
        "Finding unread comics for tag type: {}, value: {} ({})", type, normalizedValue, email);

    return this.comicRepository.findUnreadSummariesByTagValue(email, type, normalizedValue);
  }

  private List<String> mapTagValues(@NonNull final List<String> tagValues) {
    final Map<String, String> valuesByNormalizedName = new TreeMap<>();

    for (final String tagValue : tagValues) {
      final String displayName = tagValue.trim();
      final String normalizedName = displayName.toLowerCase(Locale.ROOT);

      valuesByNormalizedName.merge(
          normalizedName,
          displayName,
          (existing, candidate) -> existing.compareTo(candidate) <= 0 ? existing : candidate);
    }

    return valuesByNormalizedName.values().stream().toList();
  }

  public List<SeriesSummary> findAllSeries() {
    log.debug("Finding all series");
    return this.mapSeriesSummaries(this.comicRepository.findAllSeriesAndVolumes());
  }

  public List<SeriesSummary> findUnreadSeries(@NonNull final String email) {
    log.debug("Finding unread series: {}", email);
    return this.mapSeriesSummaries(this.comicRepository.findUnreadSeriesAndVolumes(email));
  }

  public List<SeriesSummary> findSeriesByPublisher(@NonNull final String publisher) {
    log.debug("Finding series for publisher: {}", publisher);

    return this.mapSeriesSummaries(
        this.comicRepository.findSeriesAndVolumesByPublisher(
            publisher.trim().toLowerCase(Locale.ROOT)));
  }

  public List<SeriesSummary> findUnreadSeriesByPublisher(
      @NonNull final String email, @NonNull final String publisher) {
    log.debug("Finding unread series for publisher: {} ({})", publisher, email);

    return this.mapSeriesSummaries(
        this.comicRepository.findUnreadSeriesAndVolumesByPublisher(
            email, publisher.trim().toLowerCase(Locale.ROOT)));
  }

  private List<SeriesSummary> mapSeriesSummaries(
      @NonNull final List<ComicSeriesVolume> seriesVolumes) {
    final Map<String, String> seriesByNormalizedName = new TreeMap<>();

    for (final ComicSeriesVolume seriesVolume : seriesVolumes) {
      final String series = seriesVolume.series().trim();
      final String volume = seriesVolume.volume() == null ? "" : seriesVolume.volume().trim();

      final String displayName =
          volume.isEmpty() ? series : String.format("%s V%s", series, volume);
      final String normalizedName = displayName.toLowerCase(Locale.ROOT);

      seriesByNormalizedName.merge(
          normalizedName,
          displayName,
          (existing, candidate) -> existing.compareTo(candidate) <= 0 ? existing : candidate);
    }

    return seriesByNormalizedName.entrySet().stream()
        .map(entry -> new SeriesSummary(entry.getKey(), entry.getValue()))
        .toList();
  }

  public List<Comic> findAllWithTagsByUuid(@NonNull final Collection<UUID> uuids) {
    log.debug("Finding all comics with tag");
    return this.comicRepository.findAllWithTagsByUuidIn(uuids);
  }

  public List<ComicSummary> findSummariesByPublisherAndSeries(
      @NonNull final String publisher, @NonNull final String series) {
    log.debug("Finding summaries for publisher: {}, series: {}", publisher, series);

    return this.comicRepository.findSummariesByPublisherAndSeries(
        publisher.trim().toLowerCase(Locale.ROOT), series.trim().toLowerCase(Locale.ROOT));
  }

  public List<ComicSummary> findUnreadSummariesByPublisherAndSeries(
      @NonNull final String email, @NonNull final String publisher, @NonNull final String series) {
    log.debug(
        "Finding unread summaries for publisher: {}, series: {} ({})", publisher, series, email);

    return this.comicRepository.findUnreadSummariesByPublisherAndSeries(
        email, publisher.trim().toLowerCase(Locale.ROOT), series.trim().toLowerCase(Locale.ROOT));
  }

  public List<ComicSummary> findSummariesBySeries(@NonNull final String series) {
    log.debug("Finding comics for series: {}", series);
    return this.comicRepository.findSummariesBySeries(series.trim().toLowerCase(Locale.ROOT));
  }

  public List<ComicSummary> findUnreadSummariesBySeries(
      @NonNull final String email, @NonNull final String series) {
    log.debug("Finding unread comics for series: {} ({})", series, email);
    return this.comicRepository.findUnreadSummariesBySeries(
        email, series.trim().toLowerCase(Locale.ROOT));
  }

  public List<ComicSummary> findSummariesBySearchTerm(@NonNull final String searchTerm) {
    final String normalizedSearchTerm = searchTerm.trim().toLowerCase(Locale.ROOT);

    if (normalizedSearchTerm.isEmpty()) {
      throw new IllegalArgumentException("Search term cannot be empty");
    }

    log.debug("Searching comic summaries: {}", normalizedSearchTerm);

    return this.comicRepository.findSummariesBySearchTerm(normalizedSearchTerm);
  }

  public List<ComicSummary> findUnreadSummariesBySearchTerm(
      @NonNull final String email, @NonNull final String searchTerm) {
    final String normalizedSearchTerm = searchTerm.trim().toLowerCase(Locale.ROOT);

    if (normalizedSearchTerm.isEmpty()) {
      throw new IllegalArgumentException("Search term cannot be empty");
    }

    log.debug("Searching unread comic summaries for {}: {}", email, normalizedSearchTerm);

    return this.comicRepository.findUnreadSummariesBySearchTerm(email, normalizedSearchTerm);
  }

  public List<Comic> loadComicsById(
      final int size,
      final int index,
      final String sortBy,
      final String sortDirection,
      final Set<Long> comicIds) {
    return this.comicRepository.loadComicsById(
        comicIds, PageRequest.of(index, size, this.doCreateSort(sortBy, sortDirection)));
  }

  Sort doCreateSort(final String sortField, final String sortDirection) {
    String fieldName = this.sortFieldAdaptor.fieldFor(sortField);
    if (!StringUtils.hasLength(fieldName)) fieldName = DisplayableComic.FIELD_NAME_COMIC_ID;

    Sort.Direction direction = Sort.Direction.DESC;
    if (StringUtils.hasLength(sortDirection) && (sortDirection.equals("asc"))) {
      direction = Sort.Direction.ASC;
    }

    if (fieldName.equalsIgnoreCase(DisplayableComic.FIELD_NAME_COMIC_ID)) {
      return Sort.by(direction, fieldName);
    } else {
      return Sort.by(direction, fieldName, DisplayableComic.FIELD_NAME_COMIC_ID);
    }
  }

  public Comic save(final Comic comic) {
    log.debug("Saving comic: {}", comic.getBaseFilename());
    return this.comicRepository.save(comic);
  }

  public Set<Long> getIdsByPublisher(final String publisher) {
    log.debug("Getting comic ids for publisher: {}", publisher);
    return this.comicRepository.getIdsByPublisher(publisher);
  }

  public Set<Long> getIdsByPublisherSeriesAndVolume(
      final String publisher, final String series, final String volume) {
    log.debug(
        "Getting comic ids for pbulisher, series, and volume: {} {} {}", publisher, series, volume);
    return this.comicRepository.getIdsByPublisherSeriesAndVolume(publisher, series, volume);
  }
}

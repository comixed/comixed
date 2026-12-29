/*
 * ComiXed - A digital comic book library management application.
 *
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

package org.comixedproject.service.comicbooks;

import java.util.*;
import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.comixedproject.adaptors.comicbooks.ComicFileAdaptor;
import org.comixedproject.model.archives.ArchiveType;
import org.comixedproject.model.batch.OrganizingLibraryEvent;
import org.comixedproject.model.batch.RecreateComicFilesEvent;
import org.comixedproject.model.batch.UpdateMetadataEvent;
import org.comixedproject.model.collections.CollectionEntry;
import org.comixedproject.model.collections.SeriesDetail;
import org.comixedproject.model.comicbooks.*;
import org.comixedproject.model.net.library.PublisherAndYearSegment;
import org.comixedproject.model.net.library.RemoteLibrarySegmentState;
import org.comixedproject.repositories.comicbooks.ComicRepository;
import org.comixedproject.repositories.comicbooks.projection.ComicSeriesVolume;
import org.comixedproject.repositories.comicbooks.projection.ComicSummary;
import org.comixedproject.state.comicbooks.ComicEvent;
import org.comixedproject.state.comicbooks.ComicStateAdaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Log4j2
@Transactional(readOnly = true)
public class ComicService {
  @Autowired private ComicRepository comicRepository;
  @Autowired private SortFieldAdaptor sortFieldAdaptor;
  @Autowired private ComicFileAdaptor comicFileAdaptor;
  @Autowired private ComicStateAdaptor comicStateAdaptor;
  @Autowired private ApplicationEventPublisher applicationEventPublisher;

  public Optional<Comic> findByUuid(@NonNull final UUID uuid) {
    log.debug("Finding comic by UUID: {}", uuid);
    return this.comicRepository.findByUuid(uuid);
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

  public List<Comic> loadComicsByTagTypeAndValue(
      final int size,
      final int index,
      final ComicTagType tagType,
      final String tagValue,
      final String sortBy,
      final String sortDirection) {
    log.debug("Loading comics for tag: {}={}", tagType, tagValue);

    return this.comicRepository.loadComicsByTagTypeAndValue(
        tagType, tagValue, PageRequest.of(index, size, this.doCreateSort(sortBy, sortDirection)));
  }

  public long getComicCountForTagTypeAndValue(final ComicTagType tagType, final String tagValue) {
    log.debug("Getting comic count for tag: {}={}", tagType, tagValue);

    return this.comicRepository.getComicCountForTagTypeAndValue(tagType, tagValue);
  }

  public List<Comic> loadUnreadComics(
      final String email,
      final int size,
      final int index,
      final String sortBy,
      final String sortDirection) {
    log.debug("Loading unread comics for: {}", email);

    return this.comicRepository.loadUnreadComics(
        email, PageRequest.of(index, size, this.doCreateSort(sortBy, sortDirection)));
  }

  public List<Comic> loadComicsForList(
      final long readingListId,
      final int size,
      final int index,
      final String sortBy,
      final String sortDirection) {
    log.debug("Loading comics for reading list: {}", readingListId);

    return this.comicRepository.loadComicsForList(
        readingListId, PageRequest.of(index, size, this.doCreateSort(sortBy, sortDirection)));
  }

  Sort doCreateSort(final String sortField, final String sortDirection) {
    String fieldName = this.sortFieldAdaptor.fieldFor(sortField);
    if (!StringUtils.hasLength(fieldName)) {
      fieldName = "comicId";
    }

    Sort.Direction direction = Sort.Direction.DESC;
    if (StringUtils.hasLength(sortDirection) && sortDirection.equals("asc")) {
      direction = Sort.Direction.ASC;
    }

    if (fieldName.equalsIgnoreCase("comicId")) {
      return Sort.by(direction, fieldName);
    } else {
      return Sort.by(direction, fieldName, "comicId");
    }
  }

  @Transactional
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
        "Getting comic ids for publisher, series, and volume: {} {} {}", publisher, series, volume);
    return this.comicRepository.getIdsByPublisherSeriesAndVolume(publisher, series, volume);
  }

  public boolean filenameFound(final String filename) {
    log.debug("Checking for existing filename: {}", filename);
    final String standardizedFilename = this.comicFileAdaptor.standardizeFilename(filename);
    if (this.comicFileAdaptor.isCaseSensitiveFilenames()) {
      return this.comicRepository.existsByFilename(standardizedFilename);
    } else {
      return this.comicRepository.existsByFilenameIgnoreCase(standardizedFilename);
    }
  }

  public Set<Long> getAllIds() {
    log.debug("Getting the list of all comic detail ids");
    return this.comicRepository.getAllIds();
  }

  public List<Comic> getAllComicsForPublisherAndSeriesAndVolume(
      final String publisher,
      final String series,
      final String volume,
      final String email,
      final boolean unread) {
    if (unread) {
      log.debug(
          "Loading unread comics: publisher={} series={} volume={} email={}",
          publisher,
          series,
          volume,
          email);
      return this.comicRepository.getAllUnreadForPublisherAndSeriesAndVolume(
          publisher, series, volume, email);
    }

    log.debug(
        "Loading comics: publisher={} series={} volume={} email={}",
        publisher,
        series,
        volume,
        email);
    return this.comicRepository.getAllForPublisherAndSeriesAndVolume(publisher, series, volume);
  }

  @Transactional
  public void deleteComic(final Comic comic) {
    log.debug("Deleting comic record: comicId={}", comic.getComicId());
    this.comicRepository.delete(comic);
  }

  // Collection browsing

  public List<CollectionEntry> loadCollectionEntries(
      final ComicTagType tagType,
      final String filterText,
      final int size,
      final int index,
      final String sortBy,
      final String sortDirection) {
    final Sort sort = this.doCreateCollectionSort(sortBy, sortDirection);
    final PageRequest pageRequest = PageRequest.of(index, size, sort);

    if (StringUtils.hasLength(filterText)) {
      return this.comicRepository.loadCollectionEntriesWithFiltering(
          tagType, "%" + filterText + "%", pageRequest);
    }

    return this.comicRepository.loadCollectionEntries(tagType, pageRequest);
  }

  public long loadCollectionTotalEntries(final ComicTagType tagType, final String filterText) {
    if (StringUtils.hasLength(filterText)) {
      return this.comicRepository.getFilterCountWithFiltering(tagType, "%" + filterText + "%");
    }

    return this.comicRepository.getFilterCount(tagType);
  }

  private Sort doCreateCollectionSort(final String sortBy, final String sortDirection) {
    if (!StringUtils.hasLength(sortBy) || !StringUtils.hasLength(sortDirection)) {
      return Sort.unsorted();
    }

    final String fieldName =
        switch (sortBy) {
          case "tag-value" -> "id.tagValue";
          case "comic-count" -> "comicCount";
          default -> "id.tagValue";
        };

    Sort.Direction direction = Sort.Direction.DESC;
    if (sortDirection.equals("asc")) {
      direction = Sort.Direction.ASC;
    }

    return Sort.by(direction, fieldName);
  }

  // Metadata and batch processing

  @Transactional
  public void prepareForMetadataUpdate(final Set<Long> ids) {
    this.comicRepository.prepareForMetadataUpdate(ids);
  }

  public long getBatchScrapingCount() {
    return this.comicRepository.getBatchScrapingCount();
  }

  public List<Comic> findBatchScrapingComics(final int chunkSize) {
    return this.comicRepository.findBatchScrapingComics(PageRequest.of(0, chunkSize));
  }

  public List<Comic> findComicsWithCreateMetadataFlagSet(final int chunkSize) {
    log.trace("Loading unprocessed comics that need to have their contents loaded");
    return this.comicRepository.findUnprocessedComicsWithCreateMetadataFlagSet(
        PageRequest.of(0, chunkSize));
  }

  public List<Comic> findComicsWithMetadataToUpdate(final int count) {
    log.trace("Getting comics that are ready to have their metadata updated");
    return this.comicRepository.findComicsWithMetadataToUpdate(PageRequest.of(0, count));
  }

  public List<Comic> findComicsWithUnhashedPages(final int size) {
    log.debug("Loading pages without a hash");
    return this.comicRepository.findComicsWithUnhashedPages(PageRequest.of(0, size));
  }

  public long getSeriesCountForPublisher(final String name) {
    log.debug("Loading the number of series for publisher={}", name);
    return this.comicRepository.getSeriesCountForPublisher(name);
  }

  public List<Comic> getComicsToBeRecreated(final int count) {
    log.trace("Finding all comics to be recreated");
    return this.comicRepository.getComicsToBeRecreated(PageRequest.of(0, count));
  }

  public List<Comic> findComicsForBatchMetadataUpdate(final int count) {
    log.trace("Getting comics that are flagged for batch metadata update");
    return this.comicRepository.findComicsForBatchMetadataUpdate(PageRequest.of(0, count));
  }

  public List<Comic> findComicsWithContentToLoad(final int batchSize) {
    return this.comicRepository.findComicsWithContentToLoad(PageRequest.of(0, batchSize));
  }

  public List<Comic> findComicsWithEditDetails(final int count) {
    log.debug("Loading up to {} comics with edit flag set", count);
    return this.comicRepository.findComicsWithEditDetails(PageRequest.of(0, count));
  }

  public List<Comic> findComicsToBePurged(final int count) {
    return this.comicRepository.findComicsMarkedForPurging(PageRequest.of(0, count));
  }

  public Set<String> getAllPublishersForStory(final String name) {
    log.trace("Returning all publishers for a given story");
    return this.comicRepository.findDistinctPublishersForStory(name);
  }

  // Remote library state

  public List<RemoteLibrarySegmentState> getPublishersState() {
    log.trace("Getting the publishers state");
    return this.comicRepository.getPublishersState();
  }

  public List<RemoteLibrarySegmentState> getSeriesState() {
    log.trace("Getting the series state");
    return this.comicRepository.getSeriesState();
  }

  public List<RemoteLibrarySegmentState> getCharactersState() {
    log.trace("Getting the characters state");
    return this.comicRepository.getCharactersState();
  }

  public List<RemoteLibrarySegmentState> getTeamsState() {
    log.trace("Getting the teams state");
    return this.comicRepository.getTeamsState();
  }

  public List<RemoteLibrarySegmentState> getLocationsState() {
    log.trace("Getting the locations state");
    return this.comicRepository.getLocationsState();
  }

  public List<RemoteLibrarySegmentState> getStoriesState() {
    log.trace("Getting the stories state");
    return this.comicRepository.getStoriesState();
  }

  public List<RemoteLibrarySegmentState> getComicsState() {
    log.trace("Getting the comics state");
    return this.comicRepository.getComicsState();
  }

  public List<RemoteLibrarySegmentState> getComicArchiveTypes() {
    log.trace("Getting the archive types state");
    return this.comicRepository.getComicArchiveTypes();
  }

  public List<PublisherAndYearSegment> getByPublisherAndYear() {
    log.trace("Getting counts by publisher and year");
    return this.comicRepository.getByPublisherAndYear();
  }

  public long getDeletedComicCount() {
    log.trace("Getting the deleted comic count");
    return this.comicRepository.findForStateCount(ComicState.DELETED);
  }

  public List<Comic> getForPublisherAndSeriesAndVolumeAndIssueNumber(
      final String publisher, final String series, final String volume, final String issueNumber) {
    log.trace(
        "Finding comic: publisher={} series={} volume={} issue #={}",
        publisher,
        series,
        volume,
        issueNumber);
    return this.comicRepository.getForPublisherAndSeriesAndVolumeAndIssueNumber(
        publisher, series, volume, issueNumber);
  }

  @Transactional(readOnly = true)
  public List<Comic> loadComicsForDuplicateGroup(
      final String publisher,
      final String series,
      final String volume,
      final String issueNumber,
      final Date coverDate,
      final int pageIndex,
      final int pageSize,
      final String sortBy,
      final String sortDirection) {

    log.trace(
        "Loading duplicate group: publisher={} series={} volume={} issue #={} cover date={}",
        publisher,
        series,
        volume,
        issueNumber,
        coverDate);

    if (coverDate == null) {
      throw new IllegalArgumentException("Cover date cannot be null");
    }

    final Pageable pageable =
        PageRequest.of(pageIndex, pageSize, this.doCreateSort(sortBy, sortDirection));

    return this.comicRepository.loadComicsForDuplicateGroupWithCoverDate(
        publisher, series, volume, issueNumber, coverDate, pageable);
  }

  public long getDuplicateGroupComicCount(
      final String publisher,
      final String series,
      final String volume,
      final String issueNumber,
      final Date coverDate) {
    log.trace(
        "Getting duplicate group comic count: publisher={} series={} volume={} issue #={} cover date={}",
        publisher,
        series,
        volume,
        issueNumber,
        coverDate);

    if (coverDate == null) {
      throw new IllegalArgumentException("Cover date cannot be null");
    }

    return this.comicRepository.getDuplicateGroupComicCount(
        publisher, series, volume, issueNumber, coverDate);
  }

  public List<Comic> loadComicsByFilter(
      final Integer coverYear,
      final Integer coverMonth,
      final ArchiveType archiveType,
      final ComicType comicType,
      final ComicState comicState,
      final Boolean unscrapedState,
      final Boolean missing,
      final String searchText,
      final String publisher,
      final String series,
      final String volume,
      final Integer pageCount,
      final int pageIndex,
      final int pageSize,
      final String sortBy,
      final String sortDirection) {
    log.debug("Loading comics by filter");

    return this.comicRepository.loadComicsByFilter(
        coverYear,
        coverMonth,
        archiveType,
        comicType,
        comicState,
        unscrapedState,
        missing,
        searchText,
        publisher,
        series,
        volume,
        pageCount,
        PageRequest.of(pageIndex, pageSize, this.doCreateSort(sortBy, sortDirection)));
  }

  public long getComicCountForFilter(
      final Integer coverYear,
      final Integer coverMonth,
      final ArchiveType archiveType,
      final ComicType comicType,
      final ComicState comicState,
      final Boolean unscrapedState,
      final Boolean missing,
      final String searchText,
      final String publisher,
      final String series,
      final String volume,
      final Integer pageCount) {
    log.debug("Getting comic count by filter");

    return this.comicRepository.countComicsByFilter(
        coverYear,
        coverMonth,
        archiveType,
        comicType,
        comicState,
        unscrapedState,
        missing,
        searchText,
        publisher,
        series,
        volume,
        pageCount);
  }

  public List<Integer> getCoverYearsForFilter(
      final ArchiveType archiveType,
      final ComicType comicType,
      final ComicState comicState,
      final Boolean unscrapedState,
      final Boolean missing,
      final String searchText,
      final String publisher,
      final String series,
      final String volume,
      final Integer pageCount) {
    log.debug("Getting cover years by filter");

    return this.comicRepository.findCoverYearsByFilter(
        archiveType,
        comicType,
        comicState,
        unscrapedState,
        missing,
        searchText,
        publisher,
        series,
        volume,
        pageCount);
  }

  public List<Integer> getCoverMonthsForFilter(
      final ArchiveType archiveType,
      final ComicType comicType,
      final ComicState comicState,
      final Boolean unscrapedState,
      final Boolean missing,
      final String searchText,
      final String publisher,
      final String series,
      final String volume,
      final Integer pageCount) {
    log.debug("Getting cover months by filter");

    return this.comicRepository.findCoverMonthsByFilter(
        archiveType,
        comicType,
        comicState,
        unscrapedState,
        missing,
        searchText,
        publisher,
        series,
        volume,
        pageCount);
  }

  public long getComicsWithoutContentCount() {
    log.trace("Getting the number of unprocessed comics without content");
    return this.comicRepository.findUnprocessedComicsWithoutContentCount();
  }

  @Transactional(isolation = Isolation.READ_UNCOMMITTED)
  public long getComicCount() {
    log.trace("Getting total comics count");
    return this.comicRepository.count();
  }

  public long findComicsForBatchMetadataUpdateCount() {
    log.trace("Getting number of comics that are flagged for batch metadata update");
    return this.comicRepository.findComicsForBatchMetadataUpdateCount();
  }

  // Updates and state transitions

  @Transactional
  public void markComicsForBatchScraping(final Set<Long> ids) {
    this.comicRepository.prepareForBatchScraping(ids);
  }

  @Transactional
  public void prepareForRecreation(final Set<Long> ids, final ArchiveType archiveType) {
    log.trace("Marking comics for recreation");
    this.comicRepository.markForRecreationById(ids, archiveType);
    this.applicationEventPublisher.publishEvent(RecreateComicFilesEvent.instance);
  }

  public long getRecreatingCount() {
    log.debug("Getting the recreating count");
    return this.comicRepository.getRecreatingCount();
  }

  public long findComicsToPurgeCount() {
    log.trace("Finding the count of comics to be purged");
    return this.comicRepository.findComicsToPurgeCount();
  }

  public void updateMultipleComics(final Set<Long> comicIds) throws ComicException {
    log.debug("Updating details for {} comic{}", comicIds.size(), comicIds.size() == 1 ? "" : "s");
    for (final long comicId : comicIds) {
      log.trace("Loading comic: id={}", comicId);
      final Comic comic = this.getById(comicId);
      this.comicStateAdaptor.fireEvent(comic, ComicEvent.prepareComicsForBatchEditing);
    }
  }

  public void prepareForRescan(final Set<Long> comicIdList) throws ComicException {
    for (final Long comicId : comicIdList) {
      log.trace("Loading comic: id={}", comicId);
      final Comic comic = this.getById(comicId);
      log.trace("Firing event: rescan comic");
      this.comicStateAdaptor.fireEvent(comic, ComicEvent.rescanComicFile);
    }
  }

  @Transactional
  public void markComicAsFound(final String filename) {
    final String standardizedFilename = this.comicFileAdaptor.standardizeFilename(filename);
    final Comic comic =
        this.comicFileAdaptor.isCaseSensitiveFilenames()
            ? this.comicRepository.findByFilename(standardizedFilename)
            : this.comicRepository.findByFilenameCaseInsensitive(standardizedFilename);

    if (comic != null) {
      log.debug("Marking comic book as found: id={}", comic.getComicId());
      this.comicStateAdaptor.fireEvent(comic, ComicEvent.comicFileFound);
    }
  }

  @Transactional
  public void markComicAsMissing(final String filename) {
    final String standardizedFilename = this.comicFileAdaptor.standardizeFilename(filename);
    final Comic comic =
        this.comicFileAdaptor.isCaseSensitiveFilenames()
            ? this.comicRepository.findByFilename(standardizedFilename)
            : this.comicRepository.findByFilenameCaseInsensitive(standardizedFilename);

    if (comic != null) {
      log.debug("Marking comic book as missing: id={}", comic.getComicId());
      this.comicStateAdaptor.fireEvent(comic, ComicEvent.comicFileMissing);
    }
  }

  @Transactional(rollbackFor = Throwable.class)
  public void markComicsForBatchMetadataUpdate(final Set<Long> ids) throws ComicException {
    for (final Long id : ids) {
      log.trace("Loading comic book: id={}", id);
      final Comic comic = this.getById(id);
      log.trace("Setting batch metadata update flag");
      comic.setBatchUpdatingMetadata(true);
      this.comicRepository.save(comic);
    }
    this.applicationEventPublisher.publishEvent(UpdateMetadataEvent.instance);
  }

  @Transactional
  public void prepareForOrganization(final Set<Long> ids) {
    log.trace("Marking comics for organization");
    this.comicRepository.markForOrganizationById(ids);
    this.applicationEventPublisher.publishEvent(OrganizingLibraryEvent.instance);
  }

  @Transactional
  public void prepareAllForOrganization() {
    log.trace("Marking all comics for organization");
    this.comicRepository.markAllForOrganization();
    this.applicationEventPublisher.publishEvent(OrganizingLibraryEvent.instance);
  }

  @Transactional
  public void prepareComicsForDeleting() {
    log.trace("Marking all deleted comics for purging");
    this.comicRepository.prepareComicsForDeleting();
  }

  // Publisher details

  public List<SeriesDetail> getPublisherDetail(
      final String name,
      final int pageIndex,
      final int pageSize,
      final String sortBy,
      final String sortDirection) {
    log.debug("Getting detail for one publisher: name={}", name);
    return this.comicRepository.getAllSeriesAndVolumesForPublisher(
        name,
        PageRequest.of(pageIndex, pageSize, this.doCreatePublisherSort(sortBy, sortDirection)));
  }

  private Sort doCreatePublisherSort(final String sortBy, final String sortDirection) {
    if (!StringUtils.hasLength(sortBy) || !StringUtils.hasLength(sortDirection)) {
      return Sort.unsorted();
    }

    final String fieldName =
        switch (sortBy) {
          case "series-name" -> "id.series";
          case "series-volume" -> "id.volume";
          case "in-library" -> "inLibrary";
          case "total-issues" -> "totalIssues";
          default -> "comic.series";
        };

    Sort.Direction direction = Sort.Direction.DESC;
    if (sortDirection.equals("asc")) {
      direction = Sort.Direction.ASC;
    }
    return Sort.by(direction, fieldName);
  }

  // Counts and missing-file information

  public long getUnscrapedComicCount() {
    log.debug("Getting the count of unprocessed comics");
    return this.comicRepository.getUnscrapedComicCount();
  }

  public long getUnprocessedComicCount() {
    log.debug("Loading unprocessed comic books");
    return this.comicRepository.getUnprocessedComicCount();
  }

  public long getUpdateMetadataCount() {
    log.debug("Getting the update metadata count");
    return this.comicRepository.getUpdateMetadataCount();
  }

  public Set<String> getAllComicsByMissingFlag(final boolean missing) {
    return this.comicRepository.getAllComicsByMissingFlag(missing);
  }

  public boolean hasComicsWithUnhashedPages() {
    return this.comicRepository.findComicsWithUnhashedPagesCount() > 0L;
  }

  public long findComicsWithUnhashedPagesCount() {
    return this.comicRepository.findComicsWithUnhashedPagesCount();
  }

  public List<Long> getIdsByFilter(
      final Integer coverYear,
      final Integer coverMonth,
      final ArchiveType archiveType,
      final ComicType comicType,
      final ComicState comicState,
      final Boolean unscrapedState,
      final Boolean missing,
      final Integer pageCount,
      final String searchText) {
    log.debug("Getting comic ids by filter");

    return this.comicRepository.getIdsByFilter(
        coverYear,
        coverMonth,
        archiveType,
        comicType,
        comicState,
        unscrapedState,
        missing,
        pageCount,
        searchText);
  }

  public Set<Long> getIdsByTagTypeAndValue(final ComicTagType tagType, final String tagValue) {
    log.debug("Getting comic ids for tag: {}={}", tagType, tagValue);

    return this.comicRepository.getIdsByTagTypeAndValue(tagType, tagValue);
  }
}

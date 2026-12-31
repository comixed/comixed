/*
 * ComiXed - A digital comic book library management application.
 *
 * Copyright (C) 2026, The ComiXed Project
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

package org.comixedproject.repositories.comicbooks;

import java.util.*;
import org.comixedproject.model.archives.ArchiveType;
import org.comixedproject.model.collections.CollectionEntry;
import org.comixedproject.model.collections.SeriesDetail;
import org.comixedproject.model.comicbooks.Comic;
import org.comixedproject.model.comicbooks.ComicState;
import org.comixedproject.model.comicbooks.ComicTagType;
import org.comixedproject.model.comicbooks.ComicType;
import org.comixedproject.model.net.library.PublisherAndYearSegment;
import org.comixedproject.model.net.library.RemoteLibrarySegmentState;
import org.comixedproject.repositories.comicbooks.projection.ComicSeriesVolume;
import org.comixedproject.repositories.comicbooks.projection.ComicSummary;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ComicRepository extends JpaRepository<Comic, Long> {
  Optional<Comic> findByUuid(UUID uuid);

  Optional<Comic> findByComicId(Long comicId);

  @Query(
      "SELECT new org.comixedproject.repositories.comicbooks.projection.ComicSummary(c.uuid, c.title, c.description, c.publisher, c.imprint, c.series, c.volume, c.issueNumber, c.sortName, c.coverDate, c.storeDate, c.addedDate, c.lastModifiedDate, c.archiveType, c.pageCount) FROM Comic c")
  List<ComicSummary> findAllSummaries();

  @Query(
      "SELECT new org.comixedproject.repositories.comicbooks.projection.ComicSummary(c.uuid, c.title, c.description, c.publisher, c.imprint, c.series, c.volume, c.issueNumber, c.sortName, c.coverDate, c.storeDate, c.addedDate, c.lastModifiedDate, c.archiveType, c.pageCount) FROM Comic c WHERE NOT EXISTS (SELECT rc FROM ComiXedUser u JOIN u.readComics rc WHERE u.email = :email AND rc = c.comicId)")
  List<ComicSummary> findUnreadSummaries(@Param("email") String email);

  @Query(
      "SELECT DISTINCT TRIM(c.publisher) FROM Comic c WHERE c.publisher IS NOT NULL AND TRIM(c.publisher) <> ''")
  List<String> findAllPublishers();

  @Query(
      "SELECT DISTINCT TRIM(c.publisher) FROM Comic c WHERE c.publisher IS NOT NULL AND TRIM(c.publisher) <> '' AND NOT EXISTS (SELECT rc FROM ComiXedUser u JOIN u.readComics rc WHERE u.email = :email AND rc = c.comicId)")
  List<String> findUnreadPublishers(@Param("email") String email);

  @Query(
      "SELECT DISTINCT TRIM(tag.value) FROM ComicTag tag WHERE tag.type = :type AND tag.value IS NOT NULL AND TRIM(tag.value) <> ''")
  List<String> findAllTagValuesByType(@Param("type") ComicTagType type);

  @Query(
      "SELECT DISTINCT TRIM(tag.value) FROM ComicTag tag WHERE tag.type = :type AND tag.value IS NOT NULL AND TRIM(tag.value) <> '' AND NOT EXISTS (SELECT rc FROM ComiXedUser u JOIN u.readComics rc WHERE u.email = :email AND rc = tag.comic.comicId)")
  List<String> findUnreadTagValuesByType(
      @Param("email") String email, @Param("type") ComicTagType type);

  @Query(
      "SELECT new org.comixedproject.repositories.comicbooks.projection.ComicSummary(c.uuid, c.title, c.description, c.publisher, c.imprint, c.series, c.volume, c.issueNumber, c.sortName, c.coverDate, c.storeDate, c.addedDate, c.lastModifiedDate, c.archiveType, c.pageCount) FROM Comic c WHERE EXISTS (SELECT tag FROM ComicTag tag WHERE tag.comic = c AND tag.type = :type AND LOWER(TRIM(tag.value)) = :value)")
  List<ComicSummary> findSummariesByTagValue(
      @Param("type") ComicTagType type, @Param("value") String value);

  @Query(
      "SELECT new org.comixedproject.repositories.comicbooks.projection.ComicSummary(c.uuid, c.title, c.description, c.publisher, c.imprint, c.series, c.volume, c.issueNumber, c.sortName, c.coverDate, c.storeDate, c.addedDate, c.lastModifiedDate, c.archiveType, c.pageCount) FROM Comic c WHERE EXISTS (SELECT tag FROM ComicTag tag WHERE tag.comic = c AND tag.type = :type AND LOWER(TRIM(tag.value)) = :value) AND NOT EXISTS (SELECT rc FROM ComiXedUser u JOIN u.readComics rc WHERE u.email = :email AND rc = c.comicId)")
  List<ComicSummary> findUnreadSummariesByTagValue(
      @Param("email") String email, @Param("type") ComicTagType type, @Param("value") String value);

  @Query(
      "SELECT DISTINCT new org.comixedproject.repositories.comicbooks.projection.ComicSeriesVolume(TRIM(c.series), TRIM(c.volume)) FROM Comic c WHERE c.series IS NOT NULL AND TRIM(c.series) <> ''")
  List<ComicSeriesVolume> findAllSeriesAndVolumes();

  @Query(
      "SELECT DISTINCT new org.comixedproject.repositories.comicbooks.projection.ComicSeriesVolume(TRIM(c.series), TRIM(c.volume)) FROM Comic c WHERE c.series IS NOT NULL AND TRIM(c.series) <> '' AND NOT EXISTS (SELECT rc FROM ComiXedUser u JOIN u.readComics rc WHERE u.email = :email AND rc = c.comicId)")
  List<ComicSeriesVolume> findUnreadSeriesAndVolumes(@Param("email") String email);

  @Query("SELECT DISTINCT c FROM Comic c LEFT JOIN FETCH c.tags WHERE c.uuid IN :uuids")
  List<Comic> findAllWithTagsByUuidIn(@Param("uuids") Collection<UUID> uuids);

  @Query(
      "SELECT DISTINCT new org.comixedproject.repositories.comicbooks.projection.ComicSeriesVolume(TRIM(c.series), TRIM(c.volume)) FROM Comic c WHERE LOWER(TRIM(c.publisher)) = :publisher AND c.series IS NOT NULL AND TRIM(c.series) <> ''")
  List<ComicSeriesVolume> findSeriesAndVolumesByPublisher(@Param("publisher") String publisher);

  @Query(
      "SELECT DISTINCT new org.comixedproject.repositories.comicbooks.projection.ComicSeriesVolume(TRIM(c.series), TRIM(c.volume)) FROM Comic c WHERE LOWER(TRIM(c.publisher)) = :publisher AND c.series IS NOT NULL AND TRIM(c.series) <> '' AND NOT EXISTS (SELECT rc FROM ComiXedUser u JOIN u.readComics rc WHERE u.email = :email AND rc = c.comicId)")
  List<ComicSeriesVolume> findUnreadSeriesAndVolumesByPublisher(
      @Param("email") String email, @Param("publisher") String publisher);

  @Query(
      "SELECT new org.comixedproject.repositories.comicbooks.projection.ComicSummary(c.uuid, c.title, c.description, c.publisher, c.imprint, c.series, c.volume, c.issueNumber, c.sortName, c.coverDate, c.storeDate, c.addedDate, c.lastModifiedDate, c.archiveType, c.pageCount) FROM Comic c WHERE LOWER(TRIM(c.publisher)) = :publisher AND LOWER(CONCAT(TRIM(c.series), CASE WHEN c.volume IS NULL OR TRIM(c.volume) = '' THEN '' ELSE CONCAT(' V', TRIM(c.volume)) END)) = :series")
  List<ComicSummary> findSummariesByPublisherAndSeries(
      @Param("publisher") String publisher, @Param("series") String series);

  @Query(
      "SELECT new org.comixedproject.repositories.comicbooks.projection.ComicSummary(c.uuid, c.title, c.description, c.publisher, c.imprint, c.series, c.volume, c.issueNumber, c.sortName, c.coverDate, c.storeDate, c.addedDate, c.lastModifiedDate, c.archiveType, c.pageCount) FROM Comic c WHERE LOWER(TRIM(c.publisher)) = :publisher AND LOWER(CONCAT(TRIM(c.series), CASE WHEN c.volume IS NULL OR TRIM(c.volume) = '' THEN '' ELSE CONCAT(' V', TRIM(c.volume)) END)) = :series AND NOT EXISTS (SELECT rc FROM ComiXedUser u JOIN u.readComics rc WHERE u.email = :email AND rc = c.comicId)")
  List<ComicSummary> findUnreadSummariesByPublisherAndSeries(
      @Param("email") String email,
      @Param("publisher") String publisher,
      @Param("series") String series);

  @Query(
      "SELECT new org.comixedproject.repositories.comicbooks.projection.ComicSummary(c.uuid, c.title, c.description, c.publisher, c.imprint, c.series, c.volume, c.issueNumber, c.sortName, c.coverDate, c.storeDate, c.addedDate, c.lastModifiedDate, c.archiveType, c.pageCount) FROM Comic c WHERE LOWER(CONCAT(TRIM(c.series), CASE WHEN c.volume IS NULL OR TRIM(c.volume) = '' THEN '' ELSE CONCAT(' V', TRIM(c.volume)) END)) = :series")
  List<ComicSummary> findSummariesBySeries(@Param("series") String series);

  @Query(
      "SELECT new org.comixedproject.repositories.comicbooks.projection.ComicSummary(c.uuid, c.title, c.description, c.publisher, c.imprint, c.series, c.volume, c.issueNumber, c.sortName, c.coverDate, c.storeDate, c.addedDate, c.lastModifiedDate, c.archiveType, c.pageCount) FROM Comic c WHERE LOWER(CONCAT(TRIM(c.series), CASE WHEN c.volume IS NULL OR TRIM(c.volume) = '' THEN '' ELSE CONCAT(' V', TRIM(c.volume)) END)) = :series AND NOT EXISTS (SELECT rc FROM ComiXedUser u JOIN u.readComics rc WHERE u.email = :email AND rc = c.comicId)")
  List<ComicSummary> findUnreadSummariesBySeries(
      @Param("email") String email, @Param("series") String series);

  @Query(
      "SELECT new org.comixedproject.repositories.comicbooks.projection.ComicSummary(c.uuid, c.title, c.description, c.publisher, c.imprint, c.series, c.volume, c.issueNumber, c.sortName, c.coverDate, c.storeDate, c.addedDate, c.lastModifiedDate, c.archiveType, c.pageCount) FROM Comic c WHERE LOWER(COALESCE(c.title, '')) LIKE CONCAT('%', LOWER(:searchTerm), '%') OR LOWER(COALESCE(c.description, '')) LIKE CONCAT('%', LOWER(:searchTerm), '%') OR LOWER(COALESCE(c.publisher, '')) LIKE CONCAT('%', LOWER(:searchTerm), '%') OR LOWER(COALESCE(c.series, '')) LIKE CONCAT('%', LOWER(:searchTerm), '%') OR LOWER(COALESCE(c.issueNumber, '')) LIKE CONCAT('%', LOWER(:searchTerm), '%') OR EXISTS (SELECT tag FROM ComicTag tag WHERE tag.comic = c AND LOWER(tag.value) LIKE CONCAT('%', LOWER(:searchTerm), '%'))")
  List<ComicSummary> findSummariesBySearchTerm(@Param("searchTerm") String searchTerm);

  @Query(
      "SELECT new org.comixedproject.repositories.comicbooks.projection.ComicSummary(c.uuid, c.title, c.description, c.publisher, c.imprint, c.series, c.volume, c.issueNumber, c.sortName, c.coverDate, c.storeDate, c.addedDate, c.lastModifiedDate, c.archiveType, c.pageCount) FROM Comic c WHERE NOT EXISTS (SELECT rc FROM ComiXedUser u JOIN u.readComics rc WHERE u.email = :email AND rc = c.comicId) AND (LOWER(COALESCE(c.title, '')) LIKE CONCAT('%', LOWER(:searchTerm), '%') OR LOWER(COALESCE(c.description, '')) LIKE CONCAT('%', LOWER(:searchTerm), '%') OR LOWER(COALESCE(c.publisher, '')) LIKE CONCAT('%', LOWER(:searchTerm), '%') OR LOWER(COALESCE(c.series, '')) LIKE CONCAT('%', LOWER(:searchTerm), '%') OR LOWER(COALESCE(c.issueNumber, '')) LIKE CONCAT('%', LOWER(:searchTerm), '%') OR EXISTS (SELECT tag FROM ComicTag tag WHERE tag.comic = c AND LOWER(tag.value) LIKE CONCAT('%', LOWER(:searchTerm), '%')))")
  List<ComicSummary> findUnreadSummariesBySearchTerm(
      @Param("email") String email, @Param("searchTerm") String searchTerm);

  @Query("SELECT d FROM Comic d WHERE d.comicId IN :comicIdList")
  List<Comic> loadComicsById(@Param("comicIdList") Set<Long> comicIdList, Pageable pageable);

  @Query(
      "SELECT c FROM Comic c WHERE EXISTS (SELECT t FROM ComicTag t WHERE t.comic = c AND t.type = :tagType AND t.value = :tagValue)")
  List<Comic> loadComicsByTagTypeAndValue(
      @Param("tagType") ComicTagType tagType,
      @Param("tagValue") String tagValue,
      Pageable pageable);

  @Query(
      "SELECT COUNT(c) FROM Comic c WHERE EXISTS (SELECT t FROM ComicTag t WHERE t.comic = c AND t.type = :tagType AND t.value = :tagValue)")
  long getComicCountForTagTypeAndValue(
      @Param("tagType") ComicTagType tagType, @Param("tagValue") String tagValue);

  @Query(
      "SELECT c FROM Comic c WHERE NOT EXISTS (SELECT u FROM ComiXedUser u JOIN u.readComics rc WHERE u.email = :email AND rc = c.comicId)")
  List<Comic> loadUnreadComics(@Param("email") String email, Pageable pageable);

  @Query(
      "SELECT c FROM Comic c WHERE c.comicId IN (SELECT l.entryIds FROM ReadingList l WHERE l.readingListId = :listId)")
  List<Comic> loadComicsForList(@Param("listId") Long listId, Pageable pageable);

  @Query("SELECT d.comicId FROM Comic d WHERE d.publisher = :publisher")
  Set<Long> getIdsByPublisher(@Param("publisher") String publisher);

  @Query(
      "SELECT d.comicId FROM Comic d WHERE d.publisher = :publisher AND d.series = :series AND d.volume = :volume")
  Set<Long> getIdsByPublisherSeriesAndVolume(
      @Param("publisher") String publisher,
      @Param("series") String series,
      @Param("volume") String volume);

  boolean existsByFilename(@Param("filename") String filename);

  boolean existsByFilenameIgnoreCase(@Param("filename") String filename);

  @Query("SELECT c.comicId FROM Comic c")
  Set<Long> getAllIds();

  @Query(
      "SELECT d FROM Comic d WHERE d.publisher = :publisher AND d.series = :series AND d.volume = :volume AND d.comicId NOT IN (SELECT rcb FROM ComiXedUser u INNER JOIN u.readComics rcb WHERE u.email = :email) ORDER BY d.coverDate")
  List<Comic> getAllUnreadForPublisherAndSeriesAndVolume(
      @Param("publisher") String publisher,
      @Param("series") String series,
      @Param("volume") String volume,
      @Param("email") String email);

  @Query(
      "SELECT d FROM Comic d WHERE d.publisher = :publisher AND d.series = :series AND d.volume = :volume ORDER BY d.coverDate")
  List<Comic> getAllForPublisherAndSeriesAndVolume(
      @Param("publisher") String publisher,
      @Param("series") String series,
      @Param("volume") String volume);

  // Collection browsing

  @Query("SELECT DISTINCT c FROM CollectionEntry c WHERE c.id.tagType = :tagType")
  List<CollectionEntry> loadCollectionEntries(
      @Param("tagType") ComicTagType tagType, Pageable pageable);

  @Query(
      "SELECT c FROM CollectionEntry c WHERE c.id.tagType = :tagType AND c.id.tagValue ILIKE :filterText")
  List<CollectionEntry> loadCollectionEntriesWithFiltering(
      @Param("tagType") ComicTagType tagType,
      @Param("filterText") String filterText,
      Pageable pageable);

  @Query("SELECT COUNT(DISTINCT t.value) FROM ComicTag t WHERE t.type = :tagType")
  long getFilterCount(@Param("tagType") ComicTagType tagType);

  @Query(
      "SELECT COUNT(DISTINCT t.value) FROM ComicTag t WHERE t.type = :tagType AND t.value ILIKE :filterText")
  long getFilterCountWithFiltering(
      @Param("tagType") ComicTagType tagType, @Param("filterText") String filterText);

  // Comic and tag counts

  @Query(
      "SELECT COUNT(DISTINCT d.series, d.volume) FROM Comic d WHERE LENGTH(d.publisher) > 0 AND d.publisher = :name")
  long getSeriesCountForPublisher(@Param("name") String name);

  // Metadata and batch processing

  @Modifying
  @Query(
      "UPDATE Comic d SET d.updatingMetadata = TRUE WHERE d.comicId IN (:ids) AND d.updatingMetadata IS FALSE")
  void prepareForMetadataUpdate(@Param("ids") Set<Long> ids);

  @Modifying
  @Query(
      "UPDATE Comic c SET c.batchScraping = TRUE WHERE c.comicId IN (:ids) AND c.batchScraping IS FALSE AND c.metadata IS NOT NULL")
  void prepareForBatchScraping(@Param("ids") Set<Long> ids);

  @Query("SELECT COUNT(c) FROM Comic c WHERE c.batchScraping IS TRUE AND c.metadata IS NOT NULL")
  long getBatchScrapingCount();

  @Query("SELECT c FROM Comic c WHERE c.batchScraping IS TRUE AND c.metadata IS NOT NULL")
  List<Comic> findBatchScrapingComics(Pageable pageable);

  @Query("SELECT c FROM Comic c WHERE c.state = 'UNPROCESSED'")
  List<Comic> findUnprocessedComicsWithCreateMetadataFlagSet(Pageable pageable);

  @Query("SELECT c FROM Comic c WHERE c.loadingFileContents IS TRUE")
  List<Comic> findComicsWithContentToLoad(Pageable pageable);

  @Query(
      "SELECT COUNT(c) FROM Comic c WHERE c.state = 'UNPROCESSED' OR c.loadingFileContents IS TRUE")
  int findUnprocessedComicsWithoutContentCount();

  @Query("SELECT c FROM Comic c WHERE c.updatingMetadata = TRUE")
  List<Comic> findComicsWithMetadataToUpdate(Pageable pageable);

  @Query("SELECT c FROM Comic c WHERE c.batchUpdatingMetadata = TRUE")
  List<Comic> findComicsForBatchMetadataUpdate(Pageable pageable);

  @Query("SELECT COUNT(c) FROM Comic c WHERE c.batchUpdatingMetadata = TRUE")
  long findComicsForBatchMetadataUpdateCount();

  @Query("SELECT c FROM Comic c WHERE c.editingMetadata = TRUE")
  List<Comic> findComicsWithEditDetails(Pageable pageable);

  // Purging and organization

  @Query("SELECT c FROM Comic c WHERE c.purging IS TRUE")
  List<Comic> findComicsMarkedForPurging(Pageable pageable);

  @Query("SELECT COUNT(c) FROM Comic c WHERE c.purging IS TRUE")
  long findComicsToPurgeCount();

  @Modifying
  @Query(
      "UPDATE Comic c SET c.organizing = TRUE WHERE c.comicId IN (:ids) AND c.organizing IS FALSE")
  void markForOrganizationById(@Param("ids") Set<Long> ids);

  @Modifying
  @Query("UPDATE Comic c SET c.organizing = TRUE")
  void markAllForOrganization();

  @Modifying
  @Query("UPDATE Comic c SET c.purging = TRUE WHERE c.state = 'DELETED'")
  void prepareComicsForDeleting();

  /**
   * Updates the filename for the given comic detail.
   *
   * @param comicId the comic detail id
   * @param updatedFilename the updated filename
   */
  @Modifying
  @Query("UPDATE Comic c SET c.filename = :updatedFilename WHERE c.comicId = :comicId")
  void updateFilename(
      @Param("comicId") Long comicId, @Param("updatedFilename") String updatedFilename);

  @Modifying
  @Query("UPDATE Comic c SET c.organizing = FALSE WHERE c.comicId = :comicId")
  void clearOrganizingFlag(@Param("comicId") Long comicId);

  // Recreation

  @Modifying
  @Query("UPDATE Comic c SET c.targetArchiveType = :archiveType WHERE c.comicId IN (:ids)")
  void markForRecreationById(
      @Param("ids") Set<Long> ids, @Param("archiveType") ArchiveType archiveType);

  @Query("SELECT COUNT(c) FROM Comic c WHERE c.targetArchiveType IS NOT NULL")
  long getRecreatingCount();

  @Query("SELECT c FROM Comic c WHERE c.targetArchiveType IS NOT NULL")
  List<Comic> getComicsToBeRecreated(Pageable pageable);

  // Filename lookups

  @Query("SELECT c FROM Comic c WHERE c.filename = :filename")
  Comic findByFilename(@Param("filename") String filename);

  @Query("SELECT c FROM Comic c WHERE c.filename ILIKE :filename")
  Comic findByFilenameCaseInsensitive(@Param("filename") String filename);

  // Library statistics and state

  @Query(
      "SELECT c FROM Comic c WHERE c.publisher = :publisher AND c.series = :series AND c.volume = :volume AND c.issueNumber = :issueNumber ORDER BY c.coverDate, c.issueNumber ASC")
  List<Comic> getForPublisherAndSeriesAndVolumeAndIssueNumber(
      @Param("publisher") String publisher,
      @Param("series") String series,
      @Param("volume") String volume,
      @Param("issueNumber") String issueNumber);

  @Query(
      """
    SELECT c
    FROM Comic c
    WHERE c.publisher = :publisher
      AND c.series = :series
      AND c.volume = :volume
      AND c.issueNumber = :issueNumber
      AND c.coverDate = :coverDate
    """)
  List<Comic> loadComicsForDuplicateGroupWithCoverDate(
      @Param("publisher") String publisher,
      @Param("series") String series,
      @Param("volume") String volume,
      @Param("issueNumber") String issueNumber,
      @Param("coverDate") Date coverDate,
      Pageable pageable);

  @Query(
      """
          SELECT COUNT(c)
          FROM Comic c
          WHERE c.publisher = :publisher
            AND c.series = :series
            AND c.volume = :volume
            AND c.issueNumber = :issueNumber
            AND c.coverDate = :coverDate
          """)
  long getDuplicateGroupComicCount(
      @Param("publisher") String publisher,
      @Param("series") String series,
      @Param("volume") String volume,
      @Param("issueNumber") String issueNumber,
      @Param("coverDate") Date coverDate);

  @Query(
      "SELECT DISTINCT d.publisher FROM Comic d WHERE d.comicId IN (SELECT t.comic.comicId FROM ComicTag t WHERE t.type = 'STORY' AND t.value = :name)")
  Set<String> findDistinctPublishersForStory(@Param("name") String name);

  @Query("SELECT COUNT(c) FROM Comic c WHERE c.state = :state")
  long findForStateCount(@Param("state") ComicState state);

  @Query(
      "SELECT new org.comixedproject.model.net.library.RemoteLibrarySegmentState(d.publisher, COUNT(d)) FROM Comic d WHERE d.publisher IS NOT NULL GROUP BY d.publisher")
  List<RemoteLibrarySegmentState> getPublishersState();

  @Query(
      "SELECT new org.comixedproject.model.net.library.RemoteLibrarySegmentState(d.series, COUNT(d)) FROM Comic d WHERE d.series IS NOT NULL GROUP BY d.series")
  List<RemoteLibrarySegmentState> getSeriesState();

  @Query(
      "SELECT new org.comixedproject.model.net.library.RemoteLibrarySegmentState(t.value, COUNT(t)) FROM ComicTag t WHERE t.type = 'CHARACTER' GROUP BY t.value")
  List<RemoteLibrarySegmentState> getCharactersState();

  @Query(
      "SELECT new org.comixedproject.model.net.library.RemoteLibrarySegmentState(t.value, COUNT(t)) FROM ComicTag t WHERE t.type = 'TEAM' GROUP BY t.value")
  List<RemoteLibrarySegmentState> getTeamsState();

  @Query(
      "SELECT new org.comixedproject.model.net.library.RemoteLibrarySegmentState(t.value, COUNT(t)) FROM ComicTag t WHERE t.type = 'LOCATION' GROUP BY t.value")
  List<RemoteLibrarySegmentState> getLocationsState();

  @Query(
      "SELECT new org.comixedproject.model.net.library.RemoteLibrarySegmentState(t.value, COUNT(t)) FROM ComicTag t WHERE t.type = 'STORY' GROUP BY t.value")
  List<RemoteLibrarySegmentState> getStoriesState();

  @Query(
      "SELECT new org.comixedproject.model.net.library.RemoteLibrarySegmentState(TRIM(CAST(d.state AS string)), COUNT(d)) FROM Comic d GROUP BY d.state")
  List<RemoteLibrarySegmentState> getComicsState();

  @Query(
      "SELECT new org.comixedproject.model.net.library.RemoteLibrarySegmentState(TRIM(CAST(d.archiveType AS string)), COUNT(d)) FROM Comic d GROUP BY d.archiveType")
  List<RemoteLibrarySegmentState> getComicArchiveTypes();

  @Query(
      "SELECT new org.comixedproject.model.net.library.PublisherAndYearSegment(d.publisher, YEAR(d.coverDate), COUNT(d)) FROM Comic d WHERE d.publisher IS NOT NULL AND d.coverDate IS NOT NULL GROUP BY d.publisher, YEAR(d.coverDate)")
  List<PublisherAndYearSegment> getByPublisherAndYear();

  @Query(
      "SELECT s FROM SeriesDetail s WHERE s.id.publisher = :name AND LENGTH(s.id.series) > 0 and s.id.volume IS NOT NULL GROUP BY s.id.publisher, s.id.series, s.id.volume, s.inLibrary, s.totalIssues")
  List<SeriesDetail> getAllSeriesAndVolumesForPublisher(
      @Param("name") String name, Pageable pageable);

  @Query(
      "SELECT COUNT(c) FROM Comic c WHERE c.comicId NOT IN (SELECT s.comic.comicId FROM ComicMetadataSource s)")
  long getUnscrapedComicCount();

  @Query("SELECT COUNT(c) FROM Comic c WHERE c.loadingFileContents IS TRUE")
  long getUnprocessedComicCount();

  @Query("SELECT COUNT(c) FROM Comic c WHERE c.updatingMetadata IS TRUE")
  long getUpdateMetadataCount();

  @Query("SELECT d.filename FROM Comic d WHERE d.missing = :missing")
  Set<String> getAllComicsByMissingFlag(@Param("missing") boolean missing);

  @Query(
      "SELECT c FROM Comic c WHERE c.comicId IN (SELECT p.comic.comicId FROM ComicPage p WHERE p.hash IS NULL OR LENGTH(p.hash) = 0)")
  List<Comic> findComicsWithUnhashedPages(Pageable pageable);

  @Query(
      "SELECT COUNT(c) FROM Comic c WHERE c.comicId IN (SELECT p.comic.comicId FROM ComicPage p WHERE p.hash IS NULL OR LENGTH(p.hash) = 0)")
  long findComicsWithUnhashedPagesCount();

  @Query(
      """
              SELECT c FROM Comic c WHERE
                    (NULLIF(TRIM(:searchText), '') IS NOT NULL AND (
                        LOWER(COALESCE(c.publisher, '')) LIKE CONCAT('%', LOWER(TRIM(:searchText)), '%') OR
                        LOWER(COALESCE(c.series, '')) LIKE CONCAT('%', LOWER(TRIM(:searchText)), '%') OR
                        LOWER(COALESCE(c.title, '')) LIKE CONCAT('%', LOWER(TRIM(:searchText)), '%') OR
                        LOWER(COALESCE(c.notes, '')) LIKE CONCAT('%', LOWER(TRIM(:searchText)), '%') OR
                        LOWER(COALESCE(c.description, '')) LIKE CONCAT('%', LOWER(TRIM(:searchText)), '%')
                    ))
                    OR
                    (NULLIF(TRIM(:searchText), '') IS NULL AND
                        (:coverYear IS NULL OR c.yearPublished = :coverYear) AND
                        (:coverMonth IS NULL OR c.monthPublished = :coverMonth) AND
                        (:archiveType IS NULL OR c.archiveType = :archiveType) AND
                        (:comicType IS NULL OR c.comicType = :comicType) AND
                        (:comicState IS NULL OR c.state = :comicState) AND
                        (:unscrapedState IS NULL OR :unscrapedState = FALSE OR c.unscraped = TRUE) AND
                        (:missing IS NULL OR :missing = FALSE OR c.missing = TRUE) AND
                        (:publisher IS NULL OR :publisher = '' OR c.publisher = :publisher) AND
                        (:series IS NULL OR :series = '' OR c.series = :series) AND
                        (:volume IS NULL OR :volume = '' OR c.volume = :volume) AND
                        (:pageCount IS NULL OR :pageCount < 0 OR c.pageCount = :pageCount)
                    )
                    """)
  List<Comic> loadComicsByFilter(
      @Param("coverYear") Integer coverYear,
      @Param("coverMonth") Integer coverMonth,
      @Param("archiveType") ArchiveType archiveType,
      @Param("comicType") ComicType comicType,
      @Param("comicState") ComicState comicState,
      @Param("unscrapedState") Boolean unscrapedState,
      @Param("missing") Boolean missing,
      @Param("searchText") String searchText,
      @Param("publisher") String publisher,
      @Param("series") String series,
      @Param("volume") String volume,
      @Param("pageCount") Integer pageCount,
      Pageable pageable);

  @Query(
      """
            SELECT COUNT(c) FROM Comic c WHERE
            (NULLIF(TRIM(:searchText), '') IS NOT NULL AND (
                LOWER(COALESCE(c.publisher, '')) LIKE CONCAT('%', LOWER(:searchText), '%') OR
                LOWER(COALESCE(c.series, '')) LIKE CONCAT('%', LOWER(:searchText), '%') OR
                LOWER(COALESCE(c.title, '')) LIKE CONCAT('%', LOWER(:searchText), '%') OR
                LOWER(COALESCE(c.notes, '')) LIKE CONCAT('%', LOWER(:searchText), '%') OR
                LOWER(COALESCE(c.description, '')) LIKE CONCAT('%', LOWER(:searchText), '%')
            ))
            OR
            (NULLIF(TRIM(:searchText), '') IS NULL AND
                (:coverYear IS NULL OR c.yearPublished = :coverYear) AND
                (:coverMonth IS NULL OR c.monthPublished = :coverMonth) AND
                (:archiveType IS NULL OR c.archiveType = :archiveType) AND
                (:comicType IS NULL OR c.comicType = :comicType) AND
                (:comicState IS NULL OR c.state = :comicState) AND
                (:unscrapedState IS NULL OR :unscrapedState = FALSE OR c.unscraped = TRUE) AND
                (:missing IS NULL OR :missing = FALSE OR c.missing = TRUE) AND
                (:publisher IS NULL OR :publisher = '' OR c.publisher = :publisher) AND
                (:series IS NULL OR :series = '' OR c.series = :series) AND
                (:volume IS NULL OR :volume = '' OR c.volume = :volume) AND
                (:pageCount IS NULL OR :pageCount < 0 OR c.pageCount = :pageCount)
            )
            """)
  long countComicsByFilter(
      @Param("coverYear") Integer coverYear,
      @Param("coverMonth") Integer coverMonth,
      @Param("archiveType") ArchiveType archiveType,
      @Param("comicType") ComicType comicType,
      @Param("comicState") ComicState comicState,
      @Param("unscrapedState") Boolean unscrapedState,
      @Param("missing") Boolean missing,
      @Param("searchText") String searchText,
      @Param("publisher") String publisher,
      @Param("series") String series,
      @Param("volume") String volume,
      @Param("pageCount") Integer pageCount);

  @Query(
      """
      SELECT DISTINCT c.yearPublished FROM Comic c WHERE
      (NULLIF(TRIM(:searchText), '') IS NOT NULL AND (
          LOWER(COALESCE(c.publisher, '')) LIKE CONCAT('%', LOWER(:searchText), '%') OR
          LOWER(COALESCE(c.series, '')) LIKE CONCAT('%', LOWER(:searchText), '%') OR
          LOWER(COALESCE(c.title, '')) LIKE CONCAT('%', LOWER(:searchText), '%') OR
          LOWER(COALESCE(c.notes, '')) LIKE CONCAT('%', LOWER(:searchText), '%') OR
          LOWER(COALESCE(c.description, '')) LIKE CONCAT('%', LOWER(:searchText), '%')
      ))
      OR
      (NULLIF(TRIM(:searchText), '') IS NULL AND
          (:archiveType IS NULL OR c.archiveType = :archiveType) AND
          (:comicType IS NULL OR c.comicType = :comicType) AND
          (:comicState IS NULL OR c.state = :comicState) AND
          (:unscrapedState IS NULL OR :unscrapedState = FALSE OR c.unscraped = TRUE) AND
          (:missing IS NULL OR :missing = FALSE OR c.missing = TRUE) AND
          (:publisher IS NULL OR :publisher = '' OR c.publisher = :publisher) AND
          (:series IS NULL OR :series = '' OR c.series = :series) AND
          (:volume IS NULL OR :volume = '' OR c.volume = :volume) AND
          (:pageCount IS NULL OR :pageCount < 0 OR c.pageCount = :pageCount)
      )
      """)
  List<Integer> findCoverYearsByFilter(
      @Param("archiveType") ArchiveType archiveType,
      @Param("comicType") ComicType comicType,
      @Param("comicState") ComicState comicState,
      @Param("unscrapedState") Boolean unscrapedState,
      @Param("missing") Boolean missing,
      @Param("searchText") String searchText,
      @Param("publisher") String publisher,
      @Param("series") String series,
      @Param("volume") String volume,
      @Param("pageCount") Integer pageCount);

  @Query(
      """
      SELECT DISTINCT c.monthPublished FROM Comic c WHERE
      (NULLIF(TRIM(:searchText), '') IS NOT NULL AND (
          LOWER(COALESCE(c.publisher, '')) LIKE CONCAT('%', LOWER(:searchText), '%') OR
          LOWER(COALESCE(c.series, '')) LIKE CONCAT('%', LOWER(:searchText), '%') OR
          LOWER(COALESCE(c.title, '')) LIKE CONCAT('%', LOWER(:searchText), '%') OR
          LOWER(COALESCE(c.notes, '')) LIKE CONCAT('%', LOWER(:searchText), '%') OR
          LOWER(COALESCE(c.description, '')) LIKE CONCAT('%', LOWER(:searchText), '%')
      ))
      OR
      (NULLIF(TRIM(:searchText), '') IS NULL AND
          (:archiveType IS NULL OR c.archiveType = :archiveType) AND
          (:comicType IS NULL OR c.comicType = :comicType) AND
          (:comicState IS NULL OR c.state = :comicState) AND
          (:unscrapedState IS NULL OR :unscrapedState = FALSE OR c.unscraped = TRUE) AND
          (:missing IS NULL OR :missing = FALSE OR c.missing = TRUE) AND
          (:publisher IS NULL OR :publisher = '' OR c.publisher = :publisher) AND
          (:series IS NULL OR :series = '' OR c.series = :series) AND
          (:volume IS NULL OR :volume = '' OR c.volume = :volume) AND
          (:pageCount IS NULL OR :pageCount < 0 OR c.pageCount = :pageCount)
      )
      """)
  List<Integer> findCoverMonthsByFilter(
      @Param("archiveType") ArchiveType archiveType,
      @Param("comicType") ComicType comicType,
      @Param("comicState") ComicState comicState,
      @Param("unscrapedState") Boolean unscrapedState,
      @Param("missing") Boolean missing,
      @Param("searchText") String searchText,
      @Param("publisher") String publisher,
      @Param("series") String series,
      @Param("volume") String volume,
      @Param("pageCount") Integer pageCount);

  @Query(
      """
          SELECT c.comicId FROM Comic c WHERE
          (NULLIF(TRIM(:searchText), '') IS NOT NULL AND (
              LOWER(COALESCE(c.publisher, '')) LIKE CONCAT('%', LOWER(:searchText), '%') OR
              LOWER(COALESCE(c.series, '')) LIKE CONCAT('%', LOWER(:searchText), '%') OR
              LOWER(COALESCE(c.title, '')) LIKE CONCAT('%', LOWER(:searchText), '%') OR
              LOWER(COALESCE(c.notes, '')) LIKE CONCAT('%', LOWER(:searchText), '%') OR
              LOWER(COALESCE(c.description, '')) LIKE CONCAT('%', LOWER(:searchText), '%')
          ))
          OR
          (NULLIF(TRIM(:searchText), '') IS NULL AND
              (:coverYear IS NULL OR c.yearPublished = :coverYear) AND
              (:coverMonth IS NULL OR c.monthPublished = :coverMonth) AND
              (:archiveType IS NULL OR c.archiveType = :archiveType) AND
              (:comicType IS NULL OR c.comicType = :comicType) AND
              (:comicState IS NULL OR c.state = :comicState) AND
              (:unscrapedState IS NULL OR :unscrapedState = FALSE OR c.unscraped = TRUE) AND
              (:missing IS NULL OR :missing = FALSE OR c.missing = TRUE) AND
              (:pageCount IS NULL OR :pageCount < 0 OR c.pageCount = :pageCount)
          )
          """)
  List<Long> getIdsByFilter(
      @Param("coverYear") Integer coverYear,
      @Param("coverMonth") Integer coverMonth,
      @Param("archiveType") ArchiveType archiveType,
      @Param("comicType") ComicType comicType,
      @Param("comicState") ComicState comicState,
      @Param("unscrapedState") Boolean unscrapedState,
      @Param("missing") Boolean missing,
      @Param("pageCount") Integer pageCount,
      @Param("searchText") String searchText);

  @Query(
      "SELECT DISTINCT c.comicId FROM Comic c WHERE EXISTS (SELECT t FROM ComicTag t WHERE t.comic = c AND t.type = :tagType AND t.value = :tagValue)")
  Set<Long> getIdsByTagTypeAndValue(
      @Param("tagType") ComicTagType tagType, @Param("tagValue") String tagValue);
}

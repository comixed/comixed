/*
 * ComiXed - A digital comic book library management application.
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
import org.comixedproject.model.comicbooks.Comic;
import org.comixedproject.model.comicbooks.ComicTagType;
import org.comixedproject.repositories.comicbooks.projection.ComicSeriesVolume;
import org.comixedproject.repositories.comicbooks.projection.ComicSummary;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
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

  @Query("SELECT d.comicId from Comic d WHERE d.publisher = :publisher")
  Set<Long> getIdsByPublisher(@Param("publisher") String publisher);

  @Query(
      "SELECT d.comicId From Comic d WHERE d.publisher = :publisher AND d.series = :series AND d.volume = :volume")
  Set<Long> getIdsByPublisherSeriesAndVolume(
      @Param("publisher") String publisher,
      @Param("series") String series,
      @Param("volume") String volume);
}

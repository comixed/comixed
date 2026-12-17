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

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.comixedproject.model.archives.ArchiveType;
import org.comixedproject.model.comicbooks.Comic;
import org.comixedproject.repositories.AbstractRepositoryTest;
import org.comixedproject.repositories.RepositoryTestApp;
import org.comixedproject.repositories.comicbooks.projection.ComicSeriesVolume;
import org.comixedproject.repositories.comicbooks.projection.ComicSummary;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ContextConfiguration;

@DataJpaTest
@ContextConfiguration(classes = RepositoryTestApp.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ComicRepositoryTest extends AbstractRepositoryTest {
  private static final UUID TEST_COMIC_UUID =
      UUID.fromString("ced8fc94-8060-4cc7-a930-87e54340d9c6");

  private static final UUID SECOND_COMIC_UUID =
      UUID.fromString("b1f05a17-8a5b-4d92-9e4a-000000000001");

  @Autowired private ComicRepository repository;

  @Test
  void findByUuid_unknownUuid() {
    final Optional<Comic> result = repository.findByUuid(UUID.randomUUID());

    assertTrue(result.isEmpty());
  }

  @Test
  void findByUuid() {
    final Optional<Comic> result = repository.findByUuid(TEST_COMIC_UUID);

    assertTrue(result.isPresent());
    assertEquals(TEST_COMIC_UUID, result.get().getUuid());
  }

  @Test
  void findAllSummaries() {
    final Page<ComicSummary> result =
        repository.findAllSummaries(PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "uuid")));

    assertEquals(3, result.getTotalElements());
    assertEquals(1, result.getTotalPages());
    assertEquals(3, result.getContent().size());

    final ComicSummary summary =
        result.getContent().stream()
            .filter(item -> item.uuid().equals(TEST_COMIC_UUID))
            .findFirst()
            .orElseThrow();

    assertEquals("The Publisher", summary.publisher());
    assertEquals("The Series", summary.series());
    assertEquals("2026", summary.volume());
    assertEquals("1", summary.issueNumber());
    assertEquals(ArchiveType.CBZ, summary.archiveType());
  }

  @Test
  void findUnreadSummaries() {
    final Page<ComicSummary> result =
        repository.findUnreadSummaries(
            "reader@comixedproject.org", PageRequest.of(0, 10, Sort.by("uuid")));

    assertEquals(2, result.getTotalElements());
    assertEquals(2, result.getContent().size());
    assertTrue(
        result.getContent().stream().noneMatch(summary -> summary.uuid().equals(TEST_COMIC_UUID)));
  }

  @Test
  void findUnreadSummaries_readStateIsUserSpecific() {
    final Page<ComicSummary> result =
        repository.findUnreadSummaries(
            "reader2@comixedproject.org", PageRequest.of(0, 10, Sort.by("uuid")));

    assertEquals(2, result.getTotalElements());
    assertTrue(
        result.getContent().stream().anyMatch(summary -> summary.uuid().equals(TEST_COMIC_UUID)));
    assertFalse(
        result.getContent().stream().anyMatch(summary -> summary.uuid().equals(SECOND_COMIC_UUID)));
  }

  @Test
  void findUnreadSummaries_paginatesAfterFiltering() {
    final Page<ComicSummary> firstPage =
        repository.findUnreadSummaries(
            "reader@comixedproject.org", PageRequest.of(0, 1, Sort.by("uuid")));

    assertEquals(2, firstPage.getTotalElements());
    assertEquals(1, firstPage.getContent().size());
    assertEquals(2, firstPage.getTotalPages());

    final Page<ComicSummary> secondPage =
        repository.findUnreadSummaries(
            "reader@comixedproject.org", PageRequest.of(1, 1, Sort.by("uuid")));

    assertEquals(2, secondPage.getTotalElements());
    assertEquals(1, secondPage.getContent().size());
    assertNotEquals(
        firstPage.getContent().getFirst().uuid(), secondPage.getContent().getFirst().uuid());
  }

  @Test
  void findAllPublishers() {
    final List<String> result = repository.findAllPublishers();

    assertEquals(List.of("The Publisher"), result);
  }

  @Test
  void findSeriesAndVolumesByPublisher() {
    final List<ComicSeriesVolume> result =
        repository.findSeriesAndVolumesByPublisher("the publisher");

    assertEquals(List.of(new ComicSeriesVolume("The Series", "2026")), result);
  }

  @Test
  void findSummariesByPublisherAndSeries() {
    final Page<ComicSummary> result =
        repository.findSummariesByPublisherAndSeries(
            "the publisher", "the series v2026", PageRequest.of(0, 10));

    assertEquals(3, result.getTotalElements());
    assertEquals(3, result.getContent().size());

    assertTrue(
        result.getContent().stream()
            .allMatch(summary ->
                summary.publisher().equals("The Publisher")
                    && summary.series().equals("The Series")
                    && summary.volume().equals("2026")));
  }

  @Test
  void findSummariesBySeries() {
    final Page<ComicSummary> result =
        repository.findSummariesBySeries("the series v2026", PageRequest.of(0, 10));

    assertEquals(3, result.getTotalElements());
    assertEquals(3, result.getContent().size());
    assertTrue(
        result.getContent().stream()
            .allMatch(summary ->
                summary.series().equals("The Series") && summary.volume().equals("2026")));
  }

  @Test
  void findUnreadSummariesBySeries() {
    final Page<ComicSummary> result =
        repository.findUnreadSummariesBySeries(
            "reader@comixedproject.org", "the series v2026", PageRequest.of(0, 10));

    assertEquals(2, result.getTotalElements());
    assertEquals(2, result.getContent().size());
    assertTrue(
        result.getContent().stream().noneMatch(summary -> summary.uuid().equals(TEST_COMIC_UUID)));
  }

  @Test
  void findUnreadSummariesBySeries_readStateIsUserSpecific() {
    final Page<ComicSummary> result =
        repository.findUnreadSummariesBySeries(
            "reader2@comixedproject.org", "the series v2026", PageRequest.of(0, 10));

    assertEquals(2, result.getTotalElements());
    assertTrue(
        result.getContent().stream().anyMatch(summary -> summary.uuid().equals(TEST_COMIC_UUID)));
    assertFalse(
        result.getContent().stream().anyMatch(summary -> summary.uuid().equals(SECOND_COMIC_UUID)));
  }

  @Test
  void findSummariesBySearchTerm_matchesTitle() {
    final Page<ComicSummary> result =
        repository.findSummariesBySearchTerm("Amazing Spider-Man", PageRequest.of(0, 10));

    assertEquals(1, result.getTotalElements());
    assertEquals("Amazing Spider-Man", result.getContent().getFirst().title());
  }

  @Test
  void findSummariesBySearchTerm_matchesDescription() {
    final Page<ComicSummary> result =
        repository.findSummariesBySearchTerm("new adventure", PageRequest.of(0, 10));

    assertEquals(1, result.getTotalElements());
    assertEquals(TEST_COMIC_UUID, result.getContent().getFirst().uuid());
  }

  @Test
  void findSummariesBySearchTerm_matchesPublisher() {
    final Page<ComicSummary> result =
        repository.findSummariesBySearchTerm("publisher", PageRequest.of(0, 10));

    assertEquals(3, result.getTotalElements());
  }

  @Test
  void findSummariesBySearchTerm_matchesSeries() {
    final Page<ComicSummary> result =
        repository.findSummariesBySearchTerm("series", PageRequest.of(0, 10));

    assertEquals(3, result.getTotalElements());
  }

  @Test
  void findSummariesBySearchTerm_matchesIssueNumber() {
    final Page<ComicSummary> result =
        repository.findSummariesBySearchTerm("2", PageRequest.of(0, 10));

    assertEquals(1, result.getTotalElements());
    assertEquals("2", result.getContent().getFirst().issueNumber());
  }

  @Test
  void findSummariesBySearchTerm_matchesCharacterTag() {
    final Page<ComicSummary> result =
        repository.findSummariesBySearchTerm("spider-man", PageRequest.of(0, 10));

    assertEquals(1, result.getTotalElements());
    assertEquals(TEST_COMIC_UUID, result.getContent().getFirst().uuid());
  }

  @Test
  void findSummariesBySearchTerm_matchesTeamTag() {
    final Page<ComicSummary> result =
        repository.findSummariesBySearchTerm("avengers", PageRequest.of(0, 10));

    assertEquals(1, result.getTotalElements());
    assertEquals(TEST_COMIC_UUID, result.getContent().getFirst().uuid());
  }

  @Test
  void findSummariesBySearchTerm_matchesLocationTag() {
    final Page<ComicSummary> result =
        repository.findSummariesBySearchTerm("gotham", PageRequest.of(0, 10));

    assertEquals(1, result.getTotalElements());
    assertEquals("Batman", result.getContent().getFirst().title());
  }

  @Test
  void findSummariesBySearchTerm_matchesStoryTag() {
    final Page<ComicSummary> result =
        repository.findSummariesBySearchTerm("dark knight", PageRequest.of(0, 10));

    assertEquals(1, result.getTotalElements());
    assertEquals("Batman", result.getContent().getFirst().title());
  }

  @Test
  void findSummariesBySearchTerm_matchesWriterTag() {
    final Page<ComicSummary> result =
        repository.findSummariesBySearchTerm("stan lee", PageRequest.of(0, 10));

    assertEquals(1, result.getTotalElements());
    assertEquals(TEST_COMIC_UUID, result.getContent().getFirst().uuid());
  }

  @Test
  void findSummariesBySearchTerm_doesNotDuplicateComicsMatchingMultipleFields() {
    final Page<ComicSummary> result =
        repository.findSummariesBySearchTerm("new", PageRequest.of(0, 10));

    assertEquals(2, result.getTotalElements());
    assertEquals(2, result.getContent().size());
  }

  @Test
  void findSummariesBySearchTerm_isCaseInsensitive() {
    final Page<ComicSummary> result =
        repository.findSummariesBySearchTerm("THE PUBLISHER", PageRequest.of(0, 10));

    assertEquals(3, result.getTotalElements());
  }

  @Test
  void findSummariesBySearchTerm_matchesPartialTerms() {
    final Page<ComicSummary> result =
        repository.findSummariesBySearchTerm("publish", PageRequest.of(0, 10));

    assertEquals(3, result.getTotalElements());
  }

  @Test
  void findSummariesBySearchTerm_paginatesResults() {
    final Page<ComicSummary> firstPage =
        repository.findSummariesBySearchTerm("publisher", PageRequest.of(0, 2));

    assertEquals(3, firstPage.getTotalElements());
    assertEquals(2, firstPage.getContent().size());
    assertEquals(2, firstPage.getTotalPages());

    final Page<ComicSummary> secondPage =
        repository.findSummariesBySearchTerm("publisher", PageRequest.of(1, 2));

    assertEquals(3, secondPage.getTotalElements());
    assertEquals(1, secondPage.getContent().size());
    assertNotEquals(
        firstPage.getContent().getFirst().uuid(), secondPage.getContent().getFirst().uuid());
  }

  @Test
  void findSummariesBySearchTerm_returnsEmptyPageWhenNoMatches() {
    final Page<ComicSummary> result =
        repository.findSummariesBySearchTerm("no matching comic", PageRequest.of(0, 10));

    assertTrue(result.isEmpty());
    assertEquals(0, result.getTotalElements());
  }

  @Test
  void findSummariesBySearchTerm_matchesOtherTag() {
    final Page<ComicSummary> result =
        repository.findSummariesBySearchTerm("gotham gazette", PageRequest.of(0, 10));

    assertEquals(1, result.getTotalElements());
    assertEquals("Batman", result.getContent().getFirst().title());
  }
}

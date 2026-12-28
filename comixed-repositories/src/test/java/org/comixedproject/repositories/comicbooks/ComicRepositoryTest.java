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
import org.springframework.data.domain.PageRequest;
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
    final List<ComicSummary> result = repository.findAllSummaries();

    assertEquals(3, result.size());

    final ComicSummary summary =
        result.stream()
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
    final List<ComicSummary> result = repository.findUnreadSummaries("reader@comixedproject.org");

    assertEquals(2, result.size());
    assertTrue(result.stream().noneMatch(summary -> summary.uuid().equals(TEST_COMIC_UUID)));
  }

  @Test
  void findUnreadSummaries_readStateIsUserSpecific() {
    final List<ComicSummary> result = repository.findUnreadSummaries("reader2@comixedproject.org");

    assertEquals(2, result.size());
    assertTrue(result.stream().anyMatch(summary -> summary.uuid().equals(TEST_COMIC_UUID)));
    assertFalse(result.stream().anyMatch(summary -> summary.uuid().equals(SECOND_COMIC_UUID)));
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
    final List<ComicSummary> result =
        repository.findSummariesByPublisherAndSeries("the publisher", "the series v2026");

    assertEquals(3, result.size());

    assertTrue(
        result.stream()
            .allMatch(
                summary ->
                    summary.publisher().equals("The Publisher")
                        && summary.series().equals("The Series")
                        && summary.volume().equals("2026")));
  }

  @Test
  void findSummariesBySeries() {
    final List<ComicSummary> result = repository.findSummariesBySeries("the series v2026");

    assertEquals(3, result.size());
    assertTrue(
        result.stream()
            .allMatch(
                summary ->
                    summary.series().equals("The Series") && summary.volume().equals("2026")));
  }

  @Test
  void findUnreadSummariesBySeries() {
    final List<ComicSummary> result =
        repository.findUnreadSummariesBySeries("reader@comixedproject.org", "the series v2026");

    assertEquals(2, result.size());
    assertTrue(result.stream().noneMatch(summary -> summary.uuid().equals(TEST_COMIC_UUID)));
  }

  @Test
  void findUnreadSummariesBySeries_readStateIsUserSpecific() {
    final List<ComicSummary> result =
        repository.findUnreadSummariesBySeries("reader2@comixedproject.org", "the series v2026");

    assertEquals(2, result.size());
    assertTrue(result.stream().anyMatch(summary -> summary.uuid().equals(TEST_COMIC_UUID)));
    assertFalse(result.stream().anyMatch(summary -> summary.uuid().equals(SECOND_COMIC_UUID)));
  }

  @Test
  void findSummariesBySearchTerm_matchesTitle() {
    final List<ComicSummary> result = repository.findSummariesBySearchTerm("Amazing Spider-Man");

    assertEquals(1, result.size());
    assertEquals("Amazing Spider-Man", result.getFirst().title());
  }

  @Test
  void findSummariesBySearchTerm_matchesDescription() {
    final List<ComicSummary> result = repository.findSummariesBySearchTerm("new adventure");

    assertEquals(1, result.size());
    assertEquals(TEST_COMIC_UUID, result.getFirst().uuid());
  }

  @Test
  void findSummariesBySearchTerm_matchesPublisher() {
    final List<ComicSummary> result = repository.findSummariesBySearchTerm("publisher");

    assertEquals(3, result.size());
  }

  @Test
  void findSummariesBySearchTerm_matchesSeries() {
    final List<ComicSummary> result = repository.findSummariesBySearchTerm("series");

    assertEquals(3, result.size());
  }

  @Test
  void findSummariesBySearchTerm_matchesIssueNumber() {
    final List<ComicSummary> result = repository.findSummariesBySearchTerm("2");

    assertEquals(1, result.size());
    assertEquals("2", result.getFirst().issueNumber());
  }

  @Test
  void findSummariesBySearchTerm_matchesCharacterTag() {
    final List<ComicSummary> result = repository.findSummariesBySearchTerm("spider-man");

    assertEquals(1, result.size());
    assertEquals(TEST_COMIC_UUID, result.getFirst().uuid());
  }

  @Test
  void findSummariesBySearchTerm_matchesTeamTag() {
    final List<ComicSummary> result = repository.findSummariesBySearchTerm("avengers");

    assertEquals(1, result.size());
    assertEquals(TEST_COMIC_UUID, result.getFirst().uuid());
  }

  @Test
  void findSummariesBySearchTerm_matchesLocationTag() {
    final List<ComicSummary> result = repository.findSummariesBySearchTerm("gotham");

    assertEquals(1, result.size());
    assertEquals("Batman", result.getFirst().title());
  }

  @Test
  void findSummariesBySearchTerm_matchesStoryTag() {
    final List<ComicSummary> result = repository.findSummariesBySearchTerm("dark knight");

    assertEquals(1, result.size());
    assertEquals("Batman", result.getFirst().title());
  }

  @Test
  void findSummariesBySearchTerm_matchesWriterTag() {
    final List<ComicSummary> result = repository.findSummariesBySearchTerm("stan lee");

    assertEquals(1, result.size());
    assertEquals(TEST_COMIC_UUID, result.getFirst().uuid());
  }

  @Test
  void findSummariesBySearchTerm_doesNotDuplicateComicsMatchingMultipleFields() {
    final List<ComicSummary> result = repository.findSummariesBySearchTerm("new");

    assertEquals(2, result.size());
  }

  @Test
  void findSummariesBySearchTerm_isCaseInsensitive() {
    final List<ComicSummary> result = repository.findSummariesBySearchTerm("THE PUBLISHER");

    assertEquals(3, result.size());
  }

  @Test
  void findSummariesBySearchTerm_matchesPartialTerms() {
    final List<ComicSummary> result = repository.findSummariesBySearchTerm("publish");

    assertEquals(3, result.size());
  }

  @Test
  void findSummariesBySearchTerm_returnsAllMatchingResults() {
    final List<ComicSummary> result = repository.findSummariesBySearchTerm("publisher");

    assertEquals(3, result.size());
  }

  @Test
  void findSummariesBySearchTerm_returnsEmptyListWhenNoMatches() {
    final List<ComicSummary> result = repository.findSummariesBySearchTerm("no matching comic");

    assertTrue(result.isEmpty());
  }

  @Test
  void findSummariesBySearchTerm_matchesOtherTag() {
    final List<ComicSummary> result = repository.findSummariesBySearchTerm("gotham gazette");

    assertEquals(1, result.size());
    assertEquals("Batman", result.getFirst().title());
  }

  @Test
  void loadComicsByFilter_searchTextTakesPrecedenceOverOtherFilters() {
    final List<Comic> result =
        repository.loadComicsByFilter(
            null,
            null,
            null,
            null,
            null,
            false,
            false,
            "spider",
            "A publisher that does not exist",
            null,
            null,
            null,
            PageRequest.of(0, 25));

    assertEquals(1, result.size());
    assertEquals("Amazing Spider-Man", result.getFirst().getTitle());
  }

  @Test
  void loadComicsByFilter_filtersByPublisher() {
    final List<Comic> result =
        repository.loadComicsByFilter(
            null,
            null,
            null,
            null,
            null,
            false,
            false,
            null,
            "The Publisher",
            null,
            null,
            null,
            PageRequest.of(0, 25));

    assertEquals(3, result.size());
    assertTrue(result.stream().allMatch(comic -> "The Publisher".equals(comic.getPublisher())));
  }

  @Test
  void loadComicsByFilter_filtersByTitleCaseInsensitively() {
    final List<Comic> result =
        repository.loadComicsByFilter(
            null,
            null,
            null,
            null,
            null,
            false,
            false,
            "AMAZING SPIDER-MAN",
            null,
            null,
            null,
            null,
            PageRequest.of(0, 25));

    assertEquals(1, result.size());
    assertEquals("Amazing Spider-Man", result.getFirst().getTitle());
  }

  @Test
  void countComicsByFilter_filtersByPublisher() {
    final long result =
        repository.countComicsByFilter(
            null, null, null, null, null, false, false, null, "The Publisher", null, null, null);

    assertEquals(3L, result);
  }
}

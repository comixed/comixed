/*
 * ComiXed - A digital comic book library management application.
 * Copyright (C) 2022, The ComiXed Project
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

package org.comixedproject.service.collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.List;
import org.comixedproject.model.collections.Issue;
import org.comixedproject.model.comicbooks.Comic;
import org.comixedproject.repositories.collections.IssueRepository;
import org.comixedproject.service.comicbooks.ComicService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class IssueServiceTest {
  private static final String TEST_PUBLISHER = "The Publisher Name";
  private static final String TEST_SERIES = "The Series Name";
  private static final String TEST_VOLUME = "2022";
  private static final String TEST_ISSUE_NUMBER = "237";
  private static final long TEST_COUNT = 417L;

  @InjectMocks private IssueService service;
  @Mock private IssueRepository issueRepository;
  @Mock private ComicService comicService;
  @Mock private List<Issue> savedIssueList;
  @Mock private Comic comic;

  private List<Issue> issueList = new ArrayList<>();
  private List<Comic> comicList = new ArrayList<>();

  @BeforeEach
  void setUp() {
    final Issue issue = new Issue();
    issue.setSeries(TEST_SERIES);
    issue.setVolume(TEST_VOLUME);
    issueList.add(issue);

    when(comic.getPublisher()).thenReturn(TEST_PUBLISHER);
    when(comic.getSeries()).thenReturn(TEST_SERIES);
    when(comic.getVolume()).thenReturn(TEST_VOLUME);
    when(comic.getIssueNumber()).thenReturn(TEST_ISSUE_NUMBER);
    comicList.add(comic);
  }

  @Test
  void getCountForSeriesAndVolume() {
    when(issueRepository.getCountForSeriesAndVolume(anyString(), anyString()))
        .thenReturn(TEST_COUNT);

    final long result = service.getCountForSeriesAndVolume(TEST_SERIES, TEST_VOLUME);

    assertEquals(TEST_COUNT, result);

    verify(issueRepository).getCountForSeriesAndVolume(TEST_SERIES, TEST_VOLUME);
  }

  @Test
  void getAllForSeriesAndVolume() {
    when(issueRepository.getAll(anyString(), anyString(), anyString())).thenReturn(issueList);

    final List<Issue> result = service.getAll(TEST_PUBLISHER, TEST_SERIES, TEST_VOLUME);

    assertNotNull(result);
    assertSame(issueList, result);

    verify(issueRepository).getAll(TEST_PUBLISHER, TEST_SERIES, TEST_VOLUME);
  }

  @Test
  void getAllForSeriesAndVolume_noneFound() {
    when(issueRepository.getAll(anyString(), anyString(), anyString()))
        .thenReturn(new ArrayList<>());
    when(comicService.getAllComicsForPublisherAndSeriesAndVolume(
            anyString(), anyString(), anyString(), anyString(), anyBoolean()))
        .thenReturn(comicList);

    final List<Issue> result = service.getAll(TEST_PUBLISHER, TEST_SERIES, TEST_VOLUME);

    assertNotNull(result);
    assertFalse(result.isEmpty());
    assertEquals(TEST_PUBLISHER, result.get(0).getPublisher());
    assertEquals(TEST_SERIES, result.get(0).getSeries());
    assertEquals(TEST_VOLUME, result.get(0).getVolume());
    assertEquals(TEST_ISSUE_NUMBER, result.get(0).getIssueNumber());

    verify(issueRepository).getAll(TEST_PUBLISHER, TEST_SERIES, TEST_VOLUME);
    verify(comicService)
        .getAllComicsForPublisherAndSeriesAndVolume(
            TEST_PUBLISHER, TEST_SERIES, TEST_VOLUME, "", false);
  }

  @Test
  void saveIssues() {
    doNothing().when(issueRepository).deleteSeriesAndVolume(anyString(), anyString());
    when(issueRepository.saveAll(anyList())).thenReturn(savedIssueList);

    final List<Issue> result = service.saveAll(issueList);

    assertNotNull(result);
    assertSame(savedIssueList, result);

    verify(issueRepository).deleteSeriesAndVolume(TEST_SERIES, TEST_VOLUME);
    verify(issueRepository).saveAll(issueList);
  }

  @Test
  void deleteForSeriesAndVolume() {
    doNothing().when(issueRepository).deleteSeriesAndVolume(anyString(), anyString());

    service.deleteSeriesAndVolume(TEST_SERIES, TEST_VOLUME);

    verify(issueRepository).deleteSeriesAndVolume(TEST_SERIES, TEST_VOLUME);
  }
}

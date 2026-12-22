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

package org.comixedproject.service.comicbooks;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import org.comixedproject.messaging.PublishingException;
import org.comixedproject.messaging.comicbooks.PublishComicSelectionStateAction;
import org.comixedproject.model.archives.ArchiveType;
import org.comixedproject.model.comicbooks.Comic;
import org.comixedproject.model.comicbooks.ComicState;
import org.comixedproject.model.comicbooks.ComicTagType;
import org.comixedproject.model.comicbooks.ComicType;
import org.comixedproject.model.messaging.comicbooks.ComicSelectionEvent;
import org.comixedproject.model.user.ComiXedUser;
import org.comixedproject.service.library.DisplayableComicService;
import org.comixedproject.service.user.ComiXedUserException;
import org.comixedproject.service.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class ComicSelectionServiceTest {
  private static final Long TEST_COMIC_ID = 717L;
  private static final Object TEST_ENCODED_SELECTIONS = "The encoded selections";
  private static final ComicTagType TEST_TAG_TYPE = ComicTagType.STORY;
  private static final String TEST_TAG_VALUE = "Age Of Ultron";
  private static final Integer TEST_YEAR = 2025;
  private static final Integer TEST_MONTH = 1;
  private static final ArchiveType TEST_ARCHIVE_TYPE =
      ArchiveType.values()[ThreadLocalRandom.current().nextInt(ArchiveType.values().length)];
  private static final ComicType TEST_COMIC_TYPE =
      ComicType.values()[ThreadLocalRandom.current().nextInt(ComicType.values().length)];
  private static final ComicState TEST_COMIC_STATE =
      ComicState.values()[ThreadLocalRandom.current().nextInt(ComicState.values().length)];
  private static final String TEST_SEARCH_TEXT = "The search text";
  private static final Integer TEST_PAGE_COUNT = 72;
  private static final String TEST_EMAIL = "user@comixedproject.org";

  private final Set<Long> selectedIds = new HashSet<>();
  private final Set<Long> storedSelectedIds = new HashSet<>();
  private final List<Comic> comicList = new ArrayList<>();

  @InjectMocks private ComicSelectionService service;
  @Mock private DisplayableComicService displayableComicService;
  @Mock private UserService userService;
  @Mock private ObjectMapper objectMapper;
  @Mock private PublishComicSelectionStateAction publishComicSelectionStateAction;
  @Mock private Comic comic;
  @Mock private ComiXedUser user;

  @Captor private ArgumentCaptor<ComicSelectionService.ListOfIds> idsArgumentCaptor;
  @Captor private ArgumentCaptor<ComicSelectionEvent> eventArgumentCaptor;

  @BeforeEach
  void setUp() throws ComiXedUserException, PublishingException {
    comicList.add(comic);
    lenient().when(userService.findByEmail(anyString())).thenReturn(user);
    lenient()
        .doNothing()
        .when(publishComicSelectionStateAction)
        .publish(eventArgumentCaptor.capture());
  }

  @Test
  void addComicSelectionForUer_alreadySelected() throws PublishingException {
    selectedIds.add(TEST_COMIC_ID);

    service.addComicSelectionForUser(TEST_EMAIL, selectedIds, TEST_COMIC_ID);

    verify(publishComicSelectionStateAction, never()).publish(any(ComicSelectionEvent.class));
  }

  @Test
  void addComicSelectionForUser() throws PublishingException {
    selectedIds.clear();

    service.addComicSelectionForUser(TEST_EMAIL, selectedIds, TEST_COMIC_ID);

    final ComicSelectionEvent event = eventArgumentCaptor.getValue();
    assertSame(user, event.getUser());
    assertTrue(event.getComicIds().contains(TEST_COMIC_ID));

    verify(publishComicSelectionStateAction).publish(event);
  }

  @Test
  void addComicSelectionForUser_publishingEception() throws PublishingException {
    doThrow(PublishingException.class)
        .when(publishComicSelectionStateAction)
        .publish(eventArgumentCaptor.capture());

    selectedIds.clear();

    service.addComicSelectionForUser(TEST_EMAIL, selectedIds, TEST_COMIC_ID);

    assertTrue(selectedIds.contains(TEST_COMIC_ID));

    final ComicSelectionEvent event = eventArgumentCaptor.getValue();
    assertSame(user, event.getUser());
    assertSame(selectedIds, event.getComicIds());

    verify(publishComicSelectionStateAction).publish(event);
  }

  @Test
  void removeComicSelectionFromUser_notSelected() throws PublishingException {
    selectedIds.clear();

    service.removeComicSelectionFromUser(TEST_EMAIL, selectedIds, TEST_COMIC_ID);

    verify(publishComicSelectionStateAction, never()).publish(any(ComicSelectionEvent.class));
  }

  @Test
  void removeComicSelectionFromUser() throws PublishingException {
    selectedIds.add(TEST_COMIC_ID);

    service.removeComicSelectionFromUser(TEST_EMAIL, selectedIds, TEST_COMIC_ID);

    assertFalse(selectedIds.contains(TEST_COMIC_ID));

    final ComicSelectionEvent event = eventArgumentCaptor.getValue();
    assertSame(user, event.getUser());
    assertSame(selectedIds, event.getComicIds());

    verify(publishComicSelectionStateAction).publish(event);
  }

  @Test
  void removeComicSelectionFromUser_publishingException() throws PublishingException {
    doThrow(PublishingException.class)
        .when(publishComicSelectionStateAction)
        .publish(eventArgumentCaptor.capture());

    selectedIds.add(TEST_COMIC_ID);

    service.removeComicSelectionFromUser(TEST_EMAIL, selectedIds, TEST_COMIC_ID);

    final ComicSelectionEvent event = eventArgumentCaptor.getValue();
    assertSame(user, event.getUser());
    assertFalse(event.getComicIds().contains(TEST_COMIC_ID));

    verify(publishComicSelectionStateAction).publish(event);
  }

  @Test
  void addingMultipleComics() throws PublishingException {
    final List<Long> comicIds = new ArrayList<>();
    comicIds.add(TEST_COMIC_ID);

    when(displayableComicService.getIdsByFilter(
            anyInt(),
            anyInt(),
            any(ArchiveType.class),
            any(ComicType.class),
            any(ComicState.class),
            anyBoolean(),
            anyBoolean(),
            anyInt(),
            anyString()))
        .thenReturn(comicIds);

    selectedIds.clear();

    service.selectByFilter(
        TEST_EMAIL,
        selectedIds,
        TEST_YEAR,
        TEST_MONTH,
        TEST_ARCHIVE_TYPE,
        TEST_COMIC_TYPE,
        TEST_COMIC_STATE,
        false,
        false,
        TEST_PAGE_COUNT,
        TEST_SEARCH_TEXT,
        true);

    assertFalse(selectedIds.isEmpty());
    assertTrue(selectedIds.contains(TEST_COMIC_ID));

    final ComicSelectionEvent event = eventArgumentCaptor.getValue();
    assertSame(user, event.getUser());
    assertSame(selectedIds, event.getComicIds());

    verify(publishComicSelectionStateAction, times(comicList.size())).publish(event);

    verify(displayableComicService)
        .getIdsByFilter(
            TEST_YEAR,
            TEST_MONTH,
            TEST_ARCHIVE_TYPE,
            TEST_COMIC_TYPE,
            TEST_COMIC_STATE,
            false,
            false,
            TEST_PAGE_COUNT,
            TEST_SEARCH_TEXT);
  }

  @Test
  void removeMultipleComics() throws PublishingException {
    final List<Long> comicIds = new ArrayList<>();
    comicIds.add(TEST_COMIC_ID);
    selectedIds.add(TEST_COMIC_ID);

    when(displayableComicService.getIdsByFilter(
            anyInt(),
            anyInt(),
            any(ArchiveType.class),
            any(ComicType.class),
            any(ComicState.class),
            anyBoolean(),
            anyBoolean(),
            anyInt(),
            anyString()))
        .thenReturn(comicIds);

    service.selectByFilter(
        TEST_EMAIL,
        selectedIds,
        TEST_YEAR,
        TEST_MONTH,
        TEST_ARCHIVE_TYPE,
        TEST_COMIC_TYPE,
        TEST_COMIC_STATE,
        false,
        false,
        TEST_PAGE_COUNT,
        TEST_SEARCH_TEXT,
        false);

    assertTrue(selectedIds.isEmpty());

    final ComicSelectionEvent event = eventArgumentCaptor.getValue();
    assertSame(user, event.getUser());
    assertSame(selectedIds, event.getComicIds());

    verify(publishComicSelectionStateAction, times(comicList.size())).publish(event);

    verify(displayableComicService)
        .getIdsByFilter(
            TEST_YEAR,
            TEST_MONTH,
            TEST_ARCHIVE_TYPE,
            TEST_COMIC_TYPE,
            TEST_COMIC_STATE,
            false,
            false,
            TEST_PAGE_COUNT,
            TEST_SEARCH_TEXT);
  }

  @Test
  void clearSelectedComics() throws PublishingException {
    for (long id = 0; id < 1000L; id++) selectedIds.add(id);

    service.clearSelectedComics(TEST_EMAIL, selectedIds);

    assertTrue(selectedIds.isEmpty());

    final ComicSelectionEvent event = eventArgumentCaptor.getValue();
    assertSame(user, event.getUser());
    assertSame(selectedIds, event.getComicIds());

    verify(publishComicSelectionStateAction).publish(event);
  }

  @Test
  void decodeSelections_withNull() throws ComicSelectionException {
    final Set<Long> result = service.decodeSelections(null);

    assertNotNull(result);
    assertTrue(result.isEmpty());
  }

  @Test
  void decodeSelectionsWithJsonException() throws JacksonException {
    when(objectMapper.readValue(anyString(), any(Class.class))).thenThrow(JacksonException.class);

    assertThrows(
        ComicSelectionException.class, () -> service.decodeSelections(TEST_ENCODED_SELECTIONS));
  }

  @Test
  void decodeSelections() throws ComicSelectionException, JacksonException {
    final ComicSelectionService.ListOfIds encodedIds =
        new ComicSelectionService.ListOfIds(storedSelectedIds);
    storedSelectedIds.add(TEST_COMIC_ID);

    when(objectMapper.readValue(anyString(), any(Class.class))).thenReturn(encodedIds);

    final Set<Long> result = service.decodeSelections(TEST_ENCODED_SELECTIONS);

    assertNotNull(result);
    assertEquals(storedSelectedIds.size(), result.size());
    assertTrue(result.contains(TEST_COMIC_ID));

    verify(objectMapper)
        .readValue(TEST_ENCODED_SELECTIONS.toString(), ComicSelectionService.ListOfIds.class);
  }

  @Test
  void encodeSelections() throws JacksonException, ComicSelectionException {
    when(objectMapper.writeValueAsString(idsArgumentCaptor.capture()))
        .thenReturn(TEST_ENCODED_SELECTIONS.toString());

    final String result = service.encodeSelections(selectedIds);

    assertNotNull(result);
    assertEquals(TEST_ENCODED_SELECTIONS.toString(), result);

    final ComicSelectionService.ListOfIds ids = idsArgumentCaptor.getValue();
    assertNotNull(ids);
    assertEquals(selectedIds, ids.getIds().stream().collect(Collectors.toSet()));

    verify(objectMapper).writeValueAsString(ids);
  }

  @Test
  void encodeSelectionsWithJsonProcessException() throws JacksonException {
    when(objectMapper.writeValueAsString(idsArgumentCaptor.capture()))
        .thenThrow(JacksonException.class);

    assertThrows(ComicSelectionException.class, () -> service.encodeSelections(selectedIds));
  }

  @Test
  void publishSelections() throws PublishingException {
    service.publishSelections(TEST_EMAIL, selectedIds);

    final ComicSelectionEvent event = eventArgumentCaptor.getValue();
    assertSame(user, event.getUser());
    assertSame(selectedIds, event.getComicIds());

    verify(publishComicSelectionStateAction).publish(event);
  }

  @Test
  void addByTagTypeAndValue() {
    final Set<Long> existingIds = new HashSet<>();
    existingIds.add(TEST_COMIC_ID);

    when(displayableComicService.getIdsByTagTypeAndValue(any(ComicTagType.class), anyString()))
        .thenReturn(existingIds);

    final Set<Long> emptyIds = new HashSet<>();

    service.addByTagTypeAndValue(emptyIds, TEST_TAG_TYPE, TEST_TAG_VALUE);

    assertTrue(emptyIds.contains(TEST_COMIC_ID));

    verify(displayableComicService).getIdsByTagTypeAndValue(TEST_TAG_TYPE, TEST_TAG_VALUE);
  }

  @Test
  void removeByTagTypeAndValue() {
    final Set<Long> existingIds = new HashSet<>();
    existingIds.add(TEST_COMIC_ID);

    when(displayableComicService.getIdsByTagTypeAndValue(any(ComicTagType.class), anyString()))
        .thenReturn(existingIds);

    final Set<Long> emptyIds = new HashSet();
    emptyIds.add(TEST_COMIC_ID);
    emptyIds.add(TEST_COMIC_ID * 2L);

    service.removeByTagTypeAndValue(emptyIds, TEST_TAG_TYPE, TEST_TAG_VALUE);

    assertFalse(emptyIds.contains(TEST_COMIC_ID));
    assertFalse(emptyIds.isEmpty());

    verify(displayableComicService).getIdsByTagTypeAndValue(TEST_TAG_TYPE, TEST_TAG_VALUE);
  }
}

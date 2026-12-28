/*
 * ComiXed - A digital comic book library management application.
 * Copyright (C) 2024, The ComiXed Project.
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
import static org.mockito.Mockito.*;

import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.comixedproject.messaging.PublishingException;
import org.comixedproject.messaging.comicbooks.PublishComicRemovalAction;
import org.comixedproject.messaging.comicbooks.PublishComicUpdateAction;
import org.comixedproject.model.comicbooks.*;
import org.comixedproject.model.comicpages.ComicPage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ComicStateChangeAdaptorTest {
  private static final ComicState TEST_STATE = ComicState.CHANGED;
  private static final long TEST_COMIC_ID = 710129L;

  @InjectMocks private ComicStateChangeAdaptor adaptor;
  @Mock private org.comixedproject.state.comicbooks.ComicStateAdaptor comicStateAdaptor;
  @Mock private ComicService comicService;
  @Mock private PublishComicUpdateAction comicUpdatePublishAction;
  @Mock private PublishComicRemovalAction comicRemovalPublishAction;
  @Mock private Comic comic;
  @Mock private Comic savedComic;
  @Mock private ComicMetadataSource comicMetadataSource;
  @Mock private List<ComicPage> pageList;

  @Captor private ArgumentCaptor<ComicDataSet> comicDataArgumentCaptor;

  private Set<ComicTag> comicTagList = new HashSet<>();

  @Test
  void afterPropertiesSet() throws Exception {
    adaptor.afterPropertiesSet();

    verify(comicStateAdaptor).addListener(adaptor);
  }

  @Test
  void onComicStateChange_comicDeleted() throws PublishingException, ComicException {
    when(comic.getState()).thenReturn(ComicState.REMOVED);
    when(comic.getComicId()).thenReturn(TEST_COMIC_ID);
    when(comicService.getById(TEST_COMIC_ID)).thenReturn(comic);

    adaptor.onComicStateChanged(comic);

    verify(comicService).getById(TEST_COMIC_ID);
    verify(comicRemovalPublishAction).publish(comic);
  }

  @Test
  void onComicStateChange_comicDeleted_publishingException()
      throws PublishingException, ComicException {
    when(comic.getState()).thenReturn(ComicState.REMOVED);
    when(comic.getComicId()).thenReturn(TEST_COMIC_ID);
    when(comicService.getById(TEST_COMIC_ID)).thenReturn(comic);
    doThrow(PublishingException.class).when(comicRemovalPublishAction).publish(any(Comic.class));

    adaptor.onComicStateChanged(comic);

    verify(comicService).getById(TEST_COMIC_ID);
    verify(comicRemovalPublishAction).publish(comic);
  }

  @Test
  void onComicStateChange() throws PublishingException {
    when(comic.getState()).thenReturn(TEST_STATE);
    when(comicService.save(any(Comic.class))).thenReturn(savedComic);
    when(savedComic.getMetadata()).thenReturn(comicMetadataSource);
    when(savedComic.getPages()).thenReturn(pageList);
    when(savedComic.getTags()).thenReturn(comicTagList);
    doNothing().when(comicUpdatePublishAction).publish(comicDataArgumentCaptor.capture());

    adaptor.onComicStateChanged(comic);

    final ComicDataSet comicDataSet = comicDataArgumentCaptor.getValue();
    assertNotNull(comicDataSet);

    verify(comic).setLastModifiedDate(any(Date.class));
    verify(comicService).save(comic);
    verify(comicUpdatePublishAction).publish(comicDataSet);
  }

  @Test
  void onComicStateChange_publishingError() throws PublishingException {
    when(comic.getState()).thenReturn(TEST_STATE);
    when(comicService.save(any(Comic.class))).thenReturn(savedComic);
    when(savedComic.getMetadata()).thenReturn(comicMetadataSource);
    when(savedComic.getPages()).thenReturn(pageList);
    when(savedComic.getTags()).thenReturn(comicTagList);
    doThrow(PublishingException.class)
        .when(comicUpdatePublishAction)
        .publish(comicDataArgumentCaptor.capture());

    adaptor.onComicStateChanged(comic);

    final ComicDataSet comicDataSet = comicDataArgumentCaptor.getValue();
    assertNotNull(comicDataSet);
    assertSame(savedComic, comicDataSet.getComic());
    assertSame(comicMetadataSource, comicDataSet.getMetadata());
    assertSame(pageList, comicDataSet.getPages());
    assertEquals(comicTagList.stream().toList(), comicDataSet.getTags());

    verify(comic).setLastModifiedDate(any(Date.class));
    verify(comicService).save(comic);
    verify(comicUpdatePublishAction).publish(comicDataSet);
  }
}

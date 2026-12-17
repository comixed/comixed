/*
 * ComiXed - A digital comic book library management application.
 * Copyright (C) 2024, The ComiXed Project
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

package org.comixedproject.adaptors.content;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.comixedproject.model.comicbooks.Comic;
import org.comixedproject.model.comicbooks.ComicMetadataSource;
import org.comixedproject.model.comicbooks.ComicTag;
import org.comixedproject.model.comicbooks.ComicTagType;
import org.comixedproject.model.comicpages.ComicPage;
import org.comixedproject.model.metadata.ComicInfo;
import org.comixedproject.model.metadata.MetadataSource;
import org.comixedproject.model.metadata.PageType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.core.JacksonException;
import tools.jackson.dataformat.xml.XmlMapper;

class ComicMetadataWriterTest {
  private static final String TEST_METADATA_SOURCE_NAME = "ComicVine";
  private static final String TEST_METADATA_REFERENCE_ID = "12971";
  private static final Date TEST_COVER_DATE = new Date();
  private static final Date TEST_LAST_SCRAPED_DATE = new Date();

  private final ComicMetadataWriter writer = new ComicMetadataWriter();

  private Comic comic;
  private ComicMetadataSource comicMetadataSource;
  private byte[] contentByte;
  private Set<ComicTag> tags;
  private List<ComicPage> comicPages;

  @BeforeEach
  void setUp() {
    this.writer.afterPropertiesSet();

    this.comic = mock(Comic.class);
    this.comicMetadataSource = mock(ComicMetadataSource.class);
    this.contentByte = "The encoded content".getBytes();
    this.tags = new HashSet<>();
    this.comicPages = new ArrayList<>();

    when(this.comic.getCoverDate()).thenReturn(TEST_COVER_DATE);

    for (int index = 0; index < ComicTagType.values().length; index++) {
      this.tags.add(new ComicTag(this.comic, ComicTagType.values()[index], "Tag Value " + index));
    }

    when(this.comic.getTags()).thenReturn(this.tags);

    final MetadataSource metadataSource = mock(MetadataSource.class);
    when(metadataSource.getAdaptorName()).thenReturn(TEST_METADATA_SOURCE_NAME);
    when(this.comicMetadataSource.getMetadataSource()).thenReturn(metadataSource);
    when(this.comicMetadataSource.getReferenceId()).thenReturn(TEST_METADATA_REFERENCE_ID);
    when(this.comicMetadataSource.getLastScrapedDate()).thenReturn(TEST_LAST_SCRAPED_DATE);

    for (int index = 0; index < PageType.values().length; index++) {
      final ComicPage page = mock(ComicPage.class);
      when(page.getPageNumber()).thenReturn(index);
      when(page.getPageType()).thenReturn(PageType.values()[index].getComicPageType());
      when(page.getWidth()).thenReturn(index * 2048);
      when(page.getHeight()).thenReturn(index * 1024);
      when(page.getHash()).thenReturn(Integer.toString(index));
      this.comicPages.add(page);
    }

    when(this.comic.getPages()).thenReturn(this.comicPages);
  }

  @Test
  void afterPropertiesSet() {
    this.writer.afterPropertiesSet();

    assertNotNull(ReflectionTestUtils.getField(this.writer, "xmlMapper"));
  }

  @Test
  void createContent() throws ContentAdaptorException {
    final byte[] result = this.writer.createContent(this.comic);

    assertNotNull(result);
    assertTrue(result.length > 0);
  }

  @Test
  void createContent_metadataContent() throws ContentAdaptorException {
    when(this.comic.getMetadata()).thenReturn(this.comicMetadataSource);

    final byte[] result = this.writer.createContent(this.comic);

    assertNotNull(result);
    assertTrue(result.length > 0);
  }

  @Test
  void createContent_objectWriterException() {
    final XmlMapper xmlMapper = mock(XmlMapper.class);
    when(xmlMapper.writeValueAsBytes(any(ComicInfo.class))).thenThrow(mock(JacksonException.class));

    ReflectionTestUtils.setField(this.writer, "xmlMapper", xmlMapper);

    assertThrows(ContentAdaptorException.class, () -> this.writer.createContent(this.comic));
  }
}

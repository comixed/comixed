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

package org.comixedproject.opds.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.comixedproject.model.archives.ArchiveType;
import org.comixedproject.model.comicbooks.Comic;
import org.comixedproject.model.comicbooks.ComicTag;
import org.comixedproject.model.comicbooks.ComicTagType;
import org.comixedproject.opds.model.Publication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PublicationMapperTest {
  private PublicationMapper publicationMapper;
  private Comic comic;

  @BeforeEach
  void setUp() {
    this.publicationMapper = new PublicationMapper();
    this.comic = new Comic("test.cbz", ArchiveType.CBZ);
  }

  @Test
  void map() {
    this.comic.setTitle("Test Comic");
    this.comic.setDescription("A test publication.");
    this.comic.setPublisher("Test Publisher");
    this.comic.setImprint("Test Imprint");
    this.comic.setSeries("Test Series");
    this.comic.setVolume("2026");
    this.comic.setIssueNumber("1");
    this.comic.setSortName("Test Comic");

    this.comic.getTags().add(new ComicTag(this.comic, ComicTagType.CHARACTER, "Batman"));
    this.comic.getTags().add(new ComicTag(this.comic, ComicTagType.CHARACTER, "Robin"));
    this.comic.getTags().add(new ComicTag(this.comic, ComicTagType.TEAM, "Justice League"));

    final Publication result = this.publicationMapper.map(this.comic);

    assertEquals(this.comic.getUuid(), result.id());
    assertEquals("Test Comic", result.title());
    assertEquals("A test publication.", result.description());
    assertEquals("Test Publisher", result.publisher());
    assertEquals("Test Imprint", result.imprint());
    assertEquals("Test Series", result.series());
    assertEquals("2026", result.volume());
    assertEquals("1", result.issueNumber());
    assertEquals("Test Comic", result.sortName());
    assertEquals(ArchiveType.CBZ, result.archiveType());

    assertEquals(
        Map.of(
            "CHARACTER", List.of("Batman", "Robin"),
            "TEAM", List.of("Justice League")),
        result.metadata());
  }

  @Test
  void mapUsesBaseFilenameWhenTitleIsNull() {
    this.comic.setTitle(null);

    final Publication result = this.publicationMapper.map(this.comic);

    assertEquals(this.comic.getBaseFilename(), result.title());
  }

  @Test
  void mapUsesBaseFilenameWhenTitleIsBlank() {
    this.comic.setTitle("   ");

    final Publication result = this.publicationMapper.map(this.comic);

    assertEquals(this.comic.getBaseFilename(), result.title());
  }

  @Test
  void mapTrimsTitle() {
    this.comic.setTitle("  Test Comic  ");

    final Publication result = this.publicationMapper.map(this.comic);

    assertEquals("Test Comic", result.title());
  }

  @Test
  void mapNormalizesOptionalStrings() {
    this.comic.setPublisher("  Test Publisher  ");
    this.comic.setImprint("   ");
    this.comic.setSeries(null);
    this.comic.setVolume("  2026  ");
    this.comic.setIssueNumber("");
    this.comic.setSortName("   ");

    final Publication result = this.publicationMapper.map(this.comic);

    assertEquals("Test Publisher", result.publisher());
    assertNull(result.imprint());
    assertNull(result.series());
    assertEquals("2026", result.volume());
    assertNull(result.issueNumber());
    assertNull(result.sortName());
  }

  @Test
  void mapWithoutTags() {
    final Publication result = this.publicationMapper.map(this.comic);

    assertNotNull(result.metadata());
    assertTrue(result.metadata().isEmpty());
  }

  @Test
  void mapMetadataIsImmutable() {
    this.comic.getTags().add(new ComicTag(this.comic, ComicTagType.CHARACTER, "Batman"));

    final Publication result = this.publicationMapper.map(this.comic);

    assertThrows(
        UnsupportedOperationException.class,
        () -> result.metadata().put("TEAM", List.of("Justice League")));

    assertThrows(
        UnsupportedOperationException.class, () -> result.metadata().get("CHARACTER").add("Robin"));
  }
}

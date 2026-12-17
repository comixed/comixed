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

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CatalogUrlUtilsTest {
  private final CatalogUrlUtils catalogUrlUtils = new CatalogUrlUtils();

  @Test
  void encodePathSegment() {
    assertEquals("DC%20Comics", this.catalogUrlUtils.encodePathSegment("DC Comics"));
  }

  @Test
  void encodePathSegmentWithSlash() {
    assertEquals("Vertigo%5C%2FComics", this.catalogUrlUtils.encodePathSegment("Vertigo/Comics"));
  }

  @Test
  void encodePathSegmentWithSpecialCharacters() {
    assertEquals(
        "Spider-Man%3A%20Beyond", this.catalogUrlUtils.encodePathSegment("Spider-Man: Beyond"));
  }

  @Test
  void decodePathSegment() {
    assertEquals("DC Comics", this.catalogUrlUtils.decodePathSegment("DC%20Comics"));
  }

  @Test
  void decodePathSegmentWithSlash() {
    assertEquals("Vertigo/Comics", this.catalogUrlUtils.decodePathSegment("Vertigo%5C%2FComics"));
  }

  @Test
  void encodeAndDecodePathSegment() {
    final String value = "Marvel/Spider-Man: Beyond";

    assertEquals(
        value,
        this.catalogUrlUtils.decodePathSegment(this.catalogUrlUtils.encodePathSegment(value)));
  }

  @Test
  void encodeAndDecodePathSegmentWithLiteralSlashMarker() {
    final String value = "Vertigo[SLASH]Comics";

    assertEquals(
        value,
        this.catalogUrlUtils.decodePathSegment(this.catalogUrlUtils.encodePathSegment(value)));
  }

  @Test
  void encodeAndDecodePathSegmentWithBackslash() {
    final String value = "Vertigo\\Comics";

    assertEquals(
        value,
        this.catalogUrlUtils.decodePathSegment(this.catalogUrlUtils.encodePathSegment(value)));
  }
}

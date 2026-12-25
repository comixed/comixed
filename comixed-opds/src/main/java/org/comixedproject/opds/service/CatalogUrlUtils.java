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

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Component;

/**
 * <code>CatalogUrlUtils</code> provides utility methods for standardizing URLs.
 *
 * @author Darryl L. Pierce
 */
@Component
@Log4j2
public class CatalogUrlUtils {
  private static final String ENCODED_SLASH = "!SLASH!";

  public String encodePathSegment(@NonNull final String value) {
    log.debug("Encoding catalog URL path segment: {}", value);

    return URLEncoder.encode(value.replace("!", "!!"), StandardCharsets.UTF_8)
        .replace("+", "%20")
        .replace("%2F", ENCODED_SLASH);
  }

  /**
   * Decodes a path segment after Spring has performed normal URL decoding.
   *
   * @param value the Spring-decoded path segment
   * @return the original path segment value
   */
  public String decodePathSegment(@NonNull final String value) {
    log.debug("Decoding catalog URL path segment: {}", value);

    final StringBuilder result = new StringBuilder();

    for (int index = 0; index < value.length(); index++) {
      final char current = value.charAt(index);

      if (current == '!') {
        if (value.startsWith(ENCODED_SLASH, index)) {
          result.append('/');
          index += ENCODED_SLASH.length() - 1;
        } else if (index + 1 < value.length() && value.charAt(index + 1) == '!') {
          result.append('!');
          index++;
        } else {
          result.append(current);
        }
      } else {
        result.append(current);
      }
    }

    return result.toString();
  }
}

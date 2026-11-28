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

package org.comixedproject.repositories.rider;

import com.github.database.rider.core.replacers.Replacer;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.dbunit.dataset.ReplacementDataSet;

public class YesterdayTimestampReplacer implements Replacer {

  @Override
  public void addReplacements(ReplacementDataSet dataSet) {
    String yesterday =
        LocalDateTime.now().minusDays(1).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

    dataSet.addReplacementSubstring("[YESTERDAY_TIMESTAMP]", yesterday);
  }
}

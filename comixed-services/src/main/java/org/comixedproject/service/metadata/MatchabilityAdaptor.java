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
 * aLong with this program. If not, see <http://www.gnu.org/licenses>
 */

package org.comixedproject.service.metadata;

import java.util.List;
import java.util.Objects;
import lombok.extern.log4j.Log4j2;
import org.comixedproject.metadata.model.VolumeMetadata;
import org.springframework.stereotype.Component;

/**
 * <code>MatchabilityAdaptor</code> generates a score for each volume, ranking how closely it
 * matches the data requested. The score ranges from 0 (no match) to 7 (exact match).
 *
 * @author Darryl L. Pierce
 */
@Component
@Log4j2
public class MatchabilityAdaptor {
  public void execute(
      final List<VolumeMetadata> result,
      final String publisher,
      final String series,
      final String volume) {
    for (VolumeMetadata volumeMetadata : result) {
      if (Objects.equals(volumeMetadata.getPublisher(), publisher)) {
        volumeMetadata.addToMatchability(1);
      }
      if (Objects.equals(volumeMetadata.getStartYear(), volume)) {
        volumeMetadata.addToMatchability(2);
      }
      if (Objects.equals(volumeMetadata.getName(), series)) {
        volumeMetadata.addToMatchability(4);
      }
    }
  }
}

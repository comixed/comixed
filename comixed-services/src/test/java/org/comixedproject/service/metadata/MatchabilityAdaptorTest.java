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

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.comixedproject.metadata.model.VolumeMetadata;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MatchabilityAdaptorTest {
  private static final String TEST_PUBLISHER = "The Publisher";
  private static final String TEST_SERIES = "The Series";
  private static final String TEST_VOLUME = "2026";

  @InjectMocks private MatchabilityAdaptor adaptor;
  private VolumeMetadata volumeMetadata;
  private List<VolumeMetadata> volumeMetadataList = new ArrayList<>();

  @BeforeEach()
  void setUp() {
    volumeMetadata = new VolumeMetadata();
    volumeMetadata.setPublisher(TEST_PUBLISHER);
    volumeMetadata.setName(TEST_SERIES);
    volumeMetadata.setStartYear(TEST_VOLUME);
    volumeMetadataList.add(volumeMetadata);
  }

  @Test
  void execute_nothingMatches() {
    adaptor.execute(
        volumeMetadataList,
        TEST_PUBLISHER.substring(1),
        TEST_SERIES.substring(1),
        TEST_VOLUME.substring(1));

    assertEquals(0, volumeMetadataList.get(0).getMatchability());
  }

  @Test
  void execute_publisherMatches() {
    adaptor.execute(
        volumeMetadataList, TEST_PUBLISHER, TEST_SERIES.substring(1), TEST_VOLUME.substring(1));

    assertEquals(1, volumeMetadataList.get(0).getMatchability());
  }

  @Test
  void execute_publisherVolumeMatches() {
    adaptor.execute(volumeMetadataList, TEST_PUBLISHER, TEST_SERIES.substring(1), TEST_VOLUME);

    assertEquals(3, volumeMetadataList.get(0).getMatchability());
  }

  @Test
  void execute_publisherSeriesMatches() {
    adaptor.execute(volumeMetadataList, TEST_PUBLISHER, TEST_SERIES, TEST_VOLUME.substring(1));

    assertEquals(5, volumeMetadataList.get(0).getMatchability());
  }

  @Test
  void execute_volumeMatches() {
    adaptor.execute(
        volumeMetadataList, TEST_PUBLISHER.substring(1), TEST_SERIES.substring(1), TEST_VOLUME);

    assertEquals(2, volumeMetadataList.get(0).getMatchability());
  }

  @Test
  void execute_volumeSeriesMatches() {
    adaptor.execute(volumeMetadataList, TEST_PUBLISHER.substring(1), TEST_SERIES, TEST_VOLUME);

    assertEquals(6, volumeMetadataList.get(0).getMatchability());
  }

  @Test
  void execute_seriesMatches() {
    adaptor.execute(
        volumeMetadataList, TEST_PUBLISHER.substring(1), TEST_SERIES, TEST_VOLUME.substring(1));

    assertEquals(4, volumeMetadataList.get(0).getMatchability());
  }

  @Test
  void execute_allMatch() {
    adaptor.execute(volumeMetadataList, TEST_PUBLISHER, TEST_SERIES, TEST_VOLUME);

    assertEquals(7, volumeMetadataList.get(0).getMatchability());
  }
}

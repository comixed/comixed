/*
 * ComiXed - A digital comic book library management application.
 * Copyright (C) 2021, The ComiXed Project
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

package org.comixedproject.batch.library.processors;

import static org.comixedproject.batch.library.OrganizeLibraryConfiguration.ORGANIZE_LIBRARY_JOB_RENAMING_RULE;
import static org.comixedproject.batch.library.OrganizeLibraryConfiguration.ORGANIZE_LIBRARY_JOB_TARGET_DIRECTORY;
import static org.comixedproject.service.admin.ConfigurationService.CFG_DONT_MOVE_UNSCRAPED_COMICS;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.comixedproject.adaptors.comicbooks.ComicAdaptor;
import org.comixedproject.adaptors.comicbooks.ComicFileAdaptor;
import org.comixedproject.adaptors.file.FileAdaptor;
import org.comixedproject.model.archives.ArchiveType;
import org.comixedproject.model.library.OrganizingComic;
import org.comixedproject.model.library.PublicationDetail;
import org.comixedproject.service.admin.ConfigurationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.step.StepExecution;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MoveComicFilesProcessorTest {
  private static final String TEST_TARGET_DIRECTORY = "the target directory";
  private static final String TEST_RENAMING_RULE = "the renaming rule";
  private static final ArchiveType TEST_ARCHIVE_TYPE = ArchiveType.CBZ;

  @InjectMocks private MoveComicFilesProcessor processor;
  @Mock private ConfigurationService configurationService;
  @Mock private JobParameters jobParameters;
  @Mock private JobExecution jobExecution;
  @Mock private StepExecution stepExecution;
  @Mock private FileAdaptor fileAdaptor;
  @Mock private ComicFileAdaptor comicFileAdaptor;
  @Mock private ComicAdaptor comicAdaptor;
  @Mock private OrganizingComic organizingComic;
  @Mock private File comicFile;

  @Captor private ArgumentCaptor<File> moveFileSourceArgumentCaptor;
  @Captor private ArgumentCaptor<File> moveFileTargetArgumentCaptor;

  @TempDir Path tempDir;

  private String testRebuiltFilename;
  private String testRebuiltFilenameFromRule;
  private String testSourceFilename;
  private String testSourceMetadataFilename;
  private String testSourceMetadataFilenameNotExists;
  private String testTargetMetadataFilename;

  @BeforeEach
  void setUp() throws IOException {
    testRebuiltFilename = tempDir.resolve("rebuilt-example.cbz").toAbsolutePath().toString();
    testRebuiltFilenameFromRule = new File(testRebuiltFilename).getName();
    testSourceFilename = tempDir.resolve("example.cbz").toAbsolutePath().toString();
    testSourceMetadataFilename =
        tempDir.resolve("example-metadata.xml").toAbsolutePath().toString();
    testSourceMetadataFilenameNotExists =
        tempDir.resolve("example-metadata-farkle.xml").toAbsolutePath().toString();
    testTargetMetadataFilename =
        tempDir.resolve("example-metadata.xml-out").toAbsolutePath().toString();

    Files.copy(
        Path.of("src/test/resources/example-metadata.xml"), Path.of(testSourceMetadataFilename));
    when(configurationService.isFeatureEnabled(CFG_DONT_MOVE_UNSCRAPED_COMICS)).thenReturn(false);
    when(jobParameters.getString(ORGANIZE_LIBRARY_JOB_TARGET_DIRECTORY))
        .thenReturn(TEST_TARGET_DIRECTORY);
    when(jobParameters.getString(ORGANIZE_LIBRARY_JOB_RENAMING_RULE))
        .thenReturn(TEST_RENAMING_RULE);
    when(organizingComic.getArchiveType()).thenReturn(TEST_ARCHIVE_TYPE);
    when(comicFile.exists()).thenReturn(true);
    when(organizingComic.getFile()).thenReturn(comicFile);
    when(organizingComic.getFilename()).thenReturn(testSourceFilename);
    when(organizingComic.getFilename()).thenReturn(testSourceFilename);
    when(comicFileAdaptor.findAvailableFilename(
            Mockito.anyString(), Mockito.anyString(), Mockito.anyInt(), Mockito.anyString()))
        .thenReturn(testRebuiltFilename);
    when(comicFileAdaptor.standardizeFilename(Mockito.anyString()))
        .thenReturn(testRebuiltFilenameFromRule);
    when(comicFileAdaptor.createFilenameFromRule(
            Mockito.any(PublicationDetail.class),
            Mockito.anyString(),
            Mockito.anyString(),
            Mockito.anyString()))
        .thenReturn(testRebuiltFilenameFromRule);
    when(comicAdaptor.getMetadataFilename(Mockito.anyString()))
        .thenReturn(testSourceMetadataFilenameNotExists);
    when(fileAdaptor.sameFile(Mockito.any(File.class), Mockito.any(File.class)))
        .thenReturn(false, false);

    Mockito.doNothing()
        .when(fileAdaptor)
        .moveFile(moveFileSourceArgumentCaptor.capture(), moveFileTargetArgumentCaptor.capture());
  }

  @Test
  void process_comicbookNotFound() {
    when(comicFile.exists()).thenReturn(false);

    final OrganizingComic result = processor.process(organizingComic);

    assertNotNull(result);
    assertSame(organizingComic, result);

    Mockito.verify(organizingComic, Mockito.never()).setUpdatedFilename(testRebuiltFilename);
  }

  @Test
  void process_comicbookNotScrapedFeatureOn() throws IOException {
    when(configurationService.isFeatureEnabled(CFG_DONT_MOVE_UNSCRAPED_COMICS)).thenReturn(true);
    when(organizingComic.isScraped()).thenReturn(true);

    final OrganizingComic result = processor.process(organizingComic);

    assertNotNull(result);
    assertSame(organizingComic, result);

    List<File> moveFileSources = moveFileSourceArgumentCaptor.getAllValues();
    List<File> moveFileTargets = moveFileTargetArgumentCaptor.getAllValues();

    File comicSourceFile = moveFileSources.get(0);
    assertNotNull(comicSourceFile);
    assertSame(comicFile, comicSourceFile);

    File rebuiltComicFile = moveFileTargets.get(0);
    assertNotNull(rebuiltComicFile);
    assertEquals(testRebuiltFilename, rebuiltComicFile.getAbsolutePath());

    Mockito.verify(fileAdaptor, Mockito.times(1)).moveFile(comicFile, rebuiltComicFile);
    Mockito.verify(comicFileAdaptor, Mockito.times(1)).standardizeFilename(testRebuiltFilename);
  }

  @Test
  void process_comicbookNotScrapedFeatureOnAndNoMetadata() {
    when(configurationService.isFeatureEnabled(CFG_DONT_MOVE_UNSCRAPED_COMICS)).thenReturn(true);
    when(organizingComic.isScraped()).thenReturn(false);

    final OrganizingComic result = processor.process(organizingComic);

    assertNotNull(result);
    assertSame(organizingComic, result);

    Mockito.verify(organizingComic, Mockito.never()).setUpdatedFilename(testRebuiltFilename);
  }

  @Test
  void process() throws IOException {
    processor.process(organizingComic);

    List<File> moveFileSources = moveFileSourceArgumentCaptor.getAllValues();
    List<File> moveFileTargets = moveFileTargetArgumentCaptor.getAllValues();

    File comicSourceFile = moveFileSources.get(0);
    assertNotNull(comicSourceFile);
    assertSame(comicFile, comicSourceFile);

    File rebuiltComicFile = moveFileTargets.get(0);
    assertNotNull(rebuiltComicFile);
    assertEquals(testRebuiltFilename, rebuiltComicFile.getAbsolutePath());

    Mockito.verify(fileAdaptor, Mockito.times(1)).moveFile(comicFile, rebuiltComicFile);
    Mockito.verify(comicFileAdaptor, Mockito.times(1)).standardizeFilename(testRebuiltFilename);
  }

  @Test
  void process_sourceAndComicFileAreTheSame() throws IOException {
    when(fileAdaptor.sameFile(Mockito.any(File.class), Mockito.any(File.class))).thenReturn(true);

    processor.process(organizingComic);

    Mockito.verify(fileAdaptor, Mockito.never())
        .moveFile(Mockito.any(File.class), Mockito.any(File.class));
  }

  @Test
  void process_movingFileThrowsException() throws IOException {
    Mockito.doThrow(IOException.class)
        .when(fileAdaptor)
        .moveFile(moveFileSourceArgumentCaptor.capture(), moveFileTargetArgumentCaptor.capture());

    processor.process(organizingComic);

    List<File> moveFileSources = moveFileSourceArgumentCaptor.getAllValues();
    List<File> moveFileTargets = moveFileTargetArgumentCaptor.getAllValues();

    assertEquals(moveFileTargets.size(), 1);
    assertEquals(moveFileTargets.size(), 1);

    File metadataFileTarget = moveFileTargets.get(0);
    assertEquals(testRebuiltFilename, metadataFileTarget.getAbsolutePath());

    File metadataFileSource = moveFileSources.get(0);
    assertNull(metadataFileSource.getAbsolutePath());

    Mockito.verify(fileAdaptor, Mockito.times(1)).moveFile(metadataFileSource, metadataFileTarget);
    Mockito.verify(comicFileAdaptor, Mockito.never()).standardizeFilename(Mockito.any());
    Mockito.verify(organizingComic, Mockito.never()).setUpdatedFilename(testRebuiltFilename);
  }

  @Test
  void process_metadataFileExists() throws IOException {
    when(comicAdaptor.getMetadataFilename(Mockito.anyString()))
        .thenReturn(testSourceMetadataFilename, testTargetMetadataFilename);
    when(fileAdaptor.sameFile(Mockito.any(File.class), Mockito.any(File.class)))
        .thenReturn(true, false);
    when(organizingComic.getUpdatedFilename()).thenReturn(testRebuiltFilename);

    processor.process(organizingComic);

    List<File> moveFileSources = moveFileSourceArgumentCaptor.getAllValues();
    List<File> moveFileTargets = moveFileTargetArgumentCaptor.getAllValues();

    assertEquals(moveFileTargets.size(), 1);
    assertEquals(moveFileTargets.size(), 1);

    File metadataFileSource = moveFileSources.get(0);
    assertEquals(testSourceMetadataFilename, metadataFileSource.getAbsolutePath());

    File metadataFileTarget = moveFileTargets.get(0);
    assertEquals(testTargetMetadataFilename, metadataFileTarget.getAbsolutePath());

    Mockito.verify(fileAdaptor, Mockito.times(1)).moveFile(metadataFileSource, metadataFileTarget);
    Mockito.verify(comicFileAdaptor, Mockito.never()).standardizeFilename(Mockito.any());
  }

  @Test
  void process_metadataFileExistsAndIsAlreadyInPlace() throws IOException {
    when(fileAdaptor.sameFile(Mockito.any(File.class), Mockito.any(File.class)))
        .thenReturn(true, true);

    processor.process(organizingComic);

    Mockito.verify(fileAdaptor, Mockito.never())
        .moveFile(Mockito.any(File.class), Mockito.any(File.class));
  }

  @Test
  void beforeStep() {
    when(jobExecution.getJobParameters()).thenReturn(jobParameters);
    when(stepExecution.getJobExecution()).thenReturn(jobExecution);

    processor.beforeStep(stepExecution);

    assertNotNull(processor.jobParameters);
    assertSame(jobParameters, processor.jobParameters);
  }

  @Test
  void afterStep() {
    assertNull(processor.afterStep(stepExecution));
  }
}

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

import static org.comixedproject.batch.library.OrganizeLibraryConfiguration.ORGANIZE_LIBRARY_JOB_DELETE_REMOVED_COMIC_FILES;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.io.File;
import org.comixedproject.adaptors.comicbooks.ComicAdaptor;
import org.comixedproject.adaptors.file.FileAdaptor;
import org.comixedproject.model.comicbooks.Comic;
import org.comixedproject.service.comicbooks.OldComicService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.batch.infrastructure.item.ExecutionContext;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RemoveDeletedComicsProcessorTest {
  private static final String TEST_FILENAME = "/Users/comixed/Documents/comics/comic.cbz";

  @InjectMocks private RemoveDeletedComicsProcessor processor;
  @Mock private OldComicService comicService;
  @Mock private FileAdaptor fileAdaptor;
  @Mock private ComicAdaptor comicAdaptor;
  @Mock private StepExecution stepExecution;
  @Mock private JobExecution jobExecution;
  @Mock private ExecutionContext executionContext;
  @Mock private Comic comic;
  @Mock private File file;

  @BeforeEach
  void setUp() {
    when(stepExecution.getJobExecution()).thenReturn(jobExecution);
    when(jobExecution.getExecutionContext()).thenReturn(executionContext);
    processor.beforeStep(stepExecution);
    when(comic.getFile()).thenReturn(file);
    when(comic.getFilename()).thenReturn(TEST_FILENAME);
  }

  @Test
  void process_withDeleteFile() {
    when(executionContext.getString(
            ORGANIZE_LIBRARY_JOB_DELETE_REMOVED_COMIC_FILES, String.valueOf(false)))
        .thenReturn(String.valueOf(true));

    final Comic result = processor.process(comic);

    assertNotNull(result);
    assertSame(comic, result);

    verify(comicService).deleteComic(comic);
    verify(fileAdaptor).deleteFile(file);
    verify(comicAdaptor).deleteMetadataFile(comic);
  }

  @Test
  void process() {
    when(executionContext.getString(
            ORGANIZE_LIBRARY_JOB_DELETE_REMOVED_COMIC_FILES, String.valueOf(false)))
        .thenReturn(String.valueOf(false));

    final Comic result = processor.process(comic);

    assertNotNull(result);
    assertSame(comic, result);

    verify(comicService).deleteComic(comic);
    verify(fileAdaptor, never()).deleteFile(any());
  }

  @Test
  void afterStep() {
    assertNull(processor.afterStep(stepExecution));
  }
}

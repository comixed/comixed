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

package org.comixedproject.batch.listeners;

import lombok.Getter;
import lombok.extern.log4j.Log4j2;
import org.comixedproject.messaging.PublishingException;
import org.comixedproject.messaging.batch.PublishBatchProcessDetailUpdateAction;
import org.comixedproject.messaging.comicbooks.PublishProcessComicsStatusAction;
import org.comixedproject.model.batch.BatchProcessDetail;
import org.comixedproject.model.messaging.batch.ProcessComicsStatus;
import org.comixedproject.service.comicbooks.OldComicService;
import org.jspecify.annotations.Nullable;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.listener.StepExecutionListener;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * <code>AbstractBatchProcessListener</code> provides a foundation for building listeners for batch
 * processes
 *
 * @author Darryl L. Pierce
 */
@Log4j2
public abstract class AbstractBatchProcessListener implements StepExecutionListener {
  @Autowired private PublishProcessComicsStatusAction publishProcessComicsStatusAction;
  @Autowired private PublishBatchProcessDetailUpdateAction publishBatchProcessDetailUpdateAction;
  @Autowired protected OldComicService comicService;

  @Getter private long jobId;

  @Override
  public void beforeStep(final StepExecution stepExecution) {
    this.jobId = stepExecution.getJobExecutionId();
  }

  @Override
  public @Nullable ExitStatus afterStep(final StepExecution stepExecution) {
    // nothing to do
    return null;
  }

  protected void doPublishProcessComicStatus(
      final boolean active,
      final long jobId,
      final String stepName,
      final long total,
      final long processed) {
    final ProcessComicsStatus status = new ProcessComicsStatus();
    status.setJobId(jobId);
    status.setActive(active);
    status.setStepName(stepName);
    status.setTotal(total);
    status.setProcessed(processed);
    log.trace("Publishing add comics to library status");
    try {
      this.publishProcessComicsStatusAction.publish(status);
    } catch (PublishingException error) {
      log.error("Failed to publish add comics to library status", error);
    }
  }

  protected void doPublishBatchProcessDetail(final BatchProcessDetail detail) {
    try {
      this.publishBatchProcessDetailUpdateAction.publish(detail);
    } catch (PublishingException error) {
      log.error("Failed to publish batch process detail", error);
    }
  }

  protected BatchProcessDetail getBatchDetails(final JobExecution jobExecution) {
    return BatchProcessDetail.from(jobExecution);
  }
}

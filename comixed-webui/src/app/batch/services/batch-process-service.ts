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

import { inject, Service } from '@angular/core';
import { LoggerService } from '@angular-ru/cdk/logger';
import { Store } from '@ngrx/store';
import { WebSocketService } from '@app/messaging/services/web-socket-service';
import { selectMessagingStarted } from '@app/messaging/selectors/messaging.selectors';
import {
  BATCH_PROCESS_LIST_UPDATE_TOPIC,
  BATCH_PROCESSING_STATUS_UPDATE_TOPIC,
  DELETE_COMPLETED_BATCH_PROCESSES_URL,
  DELETE_SELECTED_BATCH_PROCESSES_URL,
  LOAD_BATCH_PROCESS_LIST_URL
} from '@app/batch/batch-constants';
import { BatchProcess } from '@app/batch/models/batch-process';
import { BatchProcessListActions } from '@app/batch/actions/batch-process-list.actions';
import { Observable } from 'rxjs';
import { HttpClient } from '@angular/common/http';
import { interpolate } from '@app/app-functions';
import { BatchProcessingStatus } from '@app/batch/models/batch-processing-status';
import { BatchProcessingStatusActions } from '@app/batch/actions/batch-processing-status.actions';
import { DeleteSelectedJobsRequest } from '@app/batch/models/net/delete-selected-jobs-request';

@Service()
class BatchProcessService {
  readonly logger = inject(LoggerService);
  readonly store = inject(Store);
  readonly webSocketService = inject(WebSocketService);
  readonly http = inject(HttpClient);

  constructor() {
    this.store.select(selectMessagingStarted).subscribe({
      next: started => {
        if (started) {
          this.logger.trace('Subscribing to batch process updates');
          this.webSocketService.subscribe<BatchProcess>(
            BATCH_PROCESS_LIST_UPDATE_TOPIC,
            update => {
              this.logger.debug('Batch process update received');
              this.store.dispatch(BatchProcessListActions.update({ update }));
            }
          );
          this.logger.trace('Loading batch process list');
          this.store.dispatch(BatchProcessListActions.load());
          this.logger.trace('Subscribing to batch status updates');
          this.webSocketService.subscribe<BatchProcessingStatus>(
            BATCH_PROCESSING_STATUS_UPDATE_TOPIC,
            update => {
              this.logger.debug('Batch processing statusupdate received');
              this.store.dispatch(
                BatchProcessingStatusActions.updateReceived({ update })
              );
            }
          );
        }
      }
    });
  }

  loadBatchProcessList(): Observable<BatchProcess[]> {
    this.logger.trace('Loading batch process list');
    return this.http.get<BatchProcess[]>(
      interpolate(LOAD_BATCH_PROCESS_LIST_URL)
    );
  }

  deleteCompletedBatchProcesses(): Observable<BatchProcess[]> {
    this.logger.trace('Deleting completed batch processes');
    return this.http.post<BatchProcess[]>(
      interpolate(DELETE_COMPLETED_BATCH_PROCESSES_URL),
      {} as unknown
    );
  }

  deleteSelectedBatchProcesses(args: { jobIds: number[] }) {
    this.logger.trace('Deleting selected processes:', args);
    return this.http.post<BatchProcess[]>(
      interpolate(DELETE_SELECTED_BATCH_PROCESSES_URL),
      { jobIds: args.jobIds } as DeleteSelectedJobsRequest
    );
  }
}

export default BatchProcessService;

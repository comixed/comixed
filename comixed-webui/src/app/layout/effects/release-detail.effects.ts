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

import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { ReleaseDetailActions } from '../actions/release-detail.actions';
import { LoggerService } from '@angular-ru/cdk/logger';
import { ReleaseService } from '@app/layout/services/release-service';
import { AlertService } from '@app/services/alert-service';
import { TranslateService } from '@ngx-translate/core';
import { catchError, map, of, switchMap, tap } from 'rxjs';

@Injectable()
export class ReleaseDetailEffects {
  readonly logger = inject(LoggerService);
  readonly releaseService = inject(ReleaseService);
  readonly alertService = inject(AlertService);
  readonly translateService = inject(TranslateService);

  private actions$ = inject(Actions);

  loadCurrentReleaseDetails$ = createEffect(() => {
    return this.actions$.pipe(
      ofType(ReleaseDetailActions.loadServerDetails),
      tap(() => this.logger.debug('Loading the current release details')),
      switchMap(() =>
        this.releaseService.loadCurrentReleaseDetails().pipe(
          tap(response => this.logger.debug('Response received:', response)),
          map(response =>
            ReleaseDetailActions.loadServerDetailsSuccess({ current: response })
          ),
          catchError(error => {
            this.logger.error('Service failure:', error);
            this.alertService.error(
              this.translateService.instant(
                'release-detail-effects.load-current-release-details.service-failure'
              )
            );
            return of(ReleaseDetailActions.loadServerDetailsFailure());
          })
        )
      ),
      catchError(error => {
        this.logger.error('General failure:', error);
        this.alertService.error(
          this.translateService.instant('app.effects.general-failure')
        );
        return of(ReleaseDetailActions.loadServerDetailsFailure());
      })
    );
  });
}

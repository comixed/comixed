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

import { Component, inject, OnInit } from '@angular/core';
import { LoggerService } from '@angular-ru/cdk/logger';
import { Store } from '@ngrx/store';
import {
  selectReleaseDetailBusy,
  selectReleaseDetailCurrent
} from '@app/layout/selectors/release-detail.selectors';
import { ReleaseDetailActions } from '@app/layout/actions/release-detail.actions';
import { TranslatePipe } from '@ngx-translate/core';
import { ProgressSpinner } from '@openng/optimus-ui/progressspinner';

@Component({
  imports: [TranslatePipe, ProgressSpinner],
  selector: 'app-current-release-details',
  styleUrl: './current-release-details.scss',
  templateUrl: './current-release-details.html'
})
export class CurrentReleaseDetails implements OnInit {
  readonly logger = inject(LoggerService);
  readonly store = inject(Store);
  readonly currentReleaseDetails = this.store.selectSignal(
    selectReleaseDetailCurrent
  );
  readonly currentReleaseDetailsBusy = this.store.selectSignal(
    selectReleaseDetailBusy
  );

  ngOnInit(): void {
    this.logger.debug('Loading current release details');
    this.store.dispatch(ReleaseDetailActions.loadServerDetails());
  }
}

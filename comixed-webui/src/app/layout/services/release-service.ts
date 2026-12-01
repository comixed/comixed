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
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { CurrentRelease } from '@app/layout/models/current-release';
import { CURRENT_RELEASE_DETAILS_URL } from '@app/layout/layout-constants';
import { interpolate } from '@app/app-functions';

@Service()
export class ReleaseService {
  readonly logger = inject(LoggerService);
  readonly http = inject(HttpClient);

  loadCurrentReleaseDetails(): Observable<CurrentRelease> {
    this.logger.debug('Loading current release details');
    return this.http.get<CurrentRelease>(
      interpolate(CURRENT_RELEASE_DETAILS_URL)
    );
  }
}

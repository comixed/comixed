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

import { createFeature, createReducer, on } from '@ngrx/store';
import { ReleaseDetailActions } from '../actions/release-detail.actions';
import { CurrentRelease } from '@app/layout/models/current-release';

export const RELEASE_DETAIL_FEATURE_KEY = 'release_detail_state';

export interface ReleaseDetailState {
  busy: boolean;
  current: CurrentRelease | null;
}

export const initialReleaseDetailState: ReleaseDetailState = {
  busy: false,
  current: null
};

export const releaseDetailReducer = createReducer(
  initialReleaseDetailState,
  on(ReleaseDetailActions.loadServerDetails, state => ({
    ...state,
    busy: true
  })),
  on(ReleaseDetailActions.loadServerDetailsSuccess, (state, action) => ({
    ...state,
    busy: false,
    current: action.current
  })),
  on(ReleaseDetailActions.loadServerDetailsFailure, state => ({
    ...state,
    busy: false
  }))
);

export const releaseDetailFeature = createFeature({
  name: RELEASE_DETAIL_FEATURE_KEY,
  reducer: releaseDetailReducer
});

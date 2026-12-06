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

import { Component, inject, signal } from '@angular/core';
import { Card } from '@openng/optimus-ui/card';
import { Breadcrumb } from '@openng/optimus-ui/breadcrumb';
import { ConfirmationService, MenuItem } from '@openng/optimus-ui/api';
import { LoggerService } from '@angular-ru/cdk/logger';
import { Store } from '@ngrx/store';
import { selectCurrentUserPreferences } from '@app/account/selectors/user.selectors';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { TitleService } from '@app/layout/services/title-service';
import { TableModule } from '@openng/optimus-ui/table';
import { Button } from '@openng/optimus-ui/button';
import { InputGroup } from '@openng/optimus-ui/inputgroup';
import { UserPreference } from '@app/account/models/user-preference';
import { UserActions } from '@app/account/actions/user.actions';

@Component({
  imports: [Card, Breadcrumb, TableModule, TranslatePipe, Button, InputGroup],
  selector: 'app-account-details-page',
  styleUrl: './account-details-page.scss',
  templateUrl: './account-details-page.html'
})
export class AccountDetailsPage {
  readonly logger = inject(LoggerService);
  readonly titleService = inject(TitleService);
  readonly translateService = inject(TranslateService);
  readonly confirmationService = inject(ConfirmationService);
  readonly store = inject(Store);
  readonly currentUserPreferences = this.store.selectSignal(
    selectCurrentUserPreferences
  );
  readonly trail = signal<MenuItem[]>([]);
  readonly home: MenuItem = { icon: 'pi pi-home', routerLink: ['/'] };

  constructor() {
    this.logger.debug('Subscribing to language updates');
    this.translateService.onLangChange
      .pipe(takeUntilDestroyed())
      .subscribe({ next: () => this.doLoadTranslations() });
    this.doLoadTranslations();
  }

  onDeletePreference(preference: UserPreference): void {
    this.confirmationService.confirm({
      header: this.translateService.instant(
        'account-details-page.delete-preference.confirmation-title'
      ),
      message: this.translateService.instant(
        'account-details-page.delete-preference.confirmation-message',
        { preferenceName: preference.name }
      ),
      accept: () => {
        this.logger.info('Deleting preference:', preference);
        this.store.dispatch(
          UserActions.savePreference({ name: preference.name, value: null })
        );
      }
    });
  }

  private doLoadTranslations() {
    this.titleService.setTitle(
      this.translateService.instant('account-details-page.tab-title')
    );
    this.trail.set([
      {
        label: this.translateService.instant('account-details-page.trail-title')
      }
    ]);
  }
}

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

import { Component, inject, Input, signal } from '@angular/core';
import { LoggerService } from '@angular-ru/cdk/logger';
import { Button } from '@openng/optimus-ui/button';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { Tooltip } from '@openng/optimus-ui/tooltip';
import { Store } from '@ngrx/store';
import {
  selectUserAuthenticated,
  selectUserIsAdmin
} from '@app/account/selectors/user.selectors';
import { Menubar } from '@openng/optimus-ui/menubar';
import { ConfirmationService, MenuItem } from '@openng/optimus-ui/api';
import { selectSelectedComicListCount } from '@app/library/selectors/selected-comic-list.selectors';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ReadComicListActions } from '@app/account/actions/read-comic-list.actions';
import { SelectedComicListActions } from '@app/library/actions/selected-comic-list.actions';
import { ArchiveType } from '@app/library/models/archive-type';
import { RecreateComicFilesActions } from '@app/library/actions/recreate-comic-files.actions';
import { BatchScrapeComicsActions } from '@app/library/actions/batch-scrape-comics.actions';
import { LibraryOrganizationActions } from '@app/library/actions/library-organization.actions';
import { ComicRemovalActions } from '@app/library/actions/comic-removal.actions';
import { RescanComicsActions } from '@app/library/actions/rescan-comics.actions';
import { MultiComicScrapingActions } from '@app/metadata/actions/multi-comic-scraping.actions';
import { UserActions } from '@app/account/actions/user.actions';
import { DARK_MODE_PREFERENCE } from '@app/account/account-constants';
import { RouterLink } from '@angular/router';

@Component({
  imports: [Button, TranslatePipe, Tooltip, Menubar, RouterLink],
  selector: 'app-topbar',
  styleUrl: './topbar.scss',
  templateUrl: './topbar.html'
})
export class Topbar {
  readonly logger = inject(LoggerService);
  readonly translateService = inject(TranslateService);
  readonly confirmationService = inject(ConfirmationService);
  readonly store = inject(Store);
  readonly menuitems = signal<MenuItem[]>([]);
  readonly isAuthenticated = signal(false);
  readonly darkMode = signal(false);
  private isAdmin = false;
  private selectedCount = 0;

  constructor() {
    this.store
      .select(selectUserAuthenticated)
      .pipe(takeUntilDestroyed())
      .subscribe({
        next: authenticated => {
          this.isAuthenticated.set(authenticated);
          this.doLoadTranslations();
        }
      });
    this.store
      .select(selectUserIsAdmin)
      .pipe(takeUntilDestroyed())
      .subscribe({
        next: isAdmin => {
          this.isAdmin = isAdmin.passed;
          this.doLoadTranslations();
        }
      });
    this.store
      .select(selectSelectedComicListCount)
      .pipe(takeUntilDestroyed())
      .subscribe({
        next: count => {
          this.selectedCount = count;
          this.doLoadTranslations();
        }
      });
    this.translateService.onLangChange.subscribe({
      next: () => this.doLoadTranslations()
    });
    this.doLoadTranslations();
  }

  @Input() set useDarkMode(darkMode: boolean) {
    this.darkMode.set(darkMode);
  }

  onToggleDarkModel(): void {
    this.store.dispatch(
      UserActions.savePreference({
        name: DARK_MODE_PREFERENCE,
        value: `${this.darkMode() === false}`
      })
    );
  }

  private doLoadTranslations() {
    this.menuitems.set([
      {
        label: this.translateService.instant('topbar.menu.home.item'),
        icon: 'pi pi-chart-bar',
        routerLink: '/',
        visible: this.isAuthenticated()
      },
      {
        label: this.translateService.instant(
          'topbar.menu.selected-comics.item'
        ),
        icon: 'pi pi-filter',
        items: [
          {
            label: this.translateService.instant(
              'topbar.menu.selected-comics.read.item'
            ),
            icon: 'pi pi-bookmark',
            items: [
              {
                id: 'topbar-mark-comics-read',
                label: this.translateService.instant(
                  'topbar.menu.selected-comics.read.mark-read'
                ),
                icon: 'pi pi-bookmark-fill',
                disabled: this.selectedCount === 0,
                command: () => {
                  this.store.dispatch(
                    ReadComicListActions.markSelectedComics({ readState: true })
                  );
                }
              },
              {
                id: 'topbar-mark-comics-unread',
                label: this.translateService.instant(
                  'topbar.menu.selected-comics.read.mark-unread'
                ),
                icon: 'pi pi-bookmark',
                disabled: this.selectedCount === 0,
                command: () => {
                  this.store.dispatch(
                    ReadComicListActions.markSelectedComics({
                      readState: false
                    })
                  );
                }
              }
            ]
          },
          {
            label: this.translateService.instant(
              'topbar.menu.selected-comics.delete.item'
            ),
            icon: 'pi pi-trash',
            items: [
              {
                id: 'topbar-mark-for-removal',
                label: this.translateService.instant(
                  'topbar.menu.selected-comics.delete.mark'
                ),
                icon: 'pi pi-times-circle',
                disabled: this.selectedCount === 0 || !this.isAdmin,
                command: () => this.doMarkSelectedComicsForRemoval(true)
              },
              {
                id: 'topbar-unmark-for-removal',
                label: this.translateService.instant(
                  'topbar.menu.selected-comics.delete.unmark'
                ),
                icon: 'pi pi-ban',
                disabled: this.selectedCount === 0 || !this.isAdmin,
                command: () => this.doMarkSelectedComicsForRemoval(false)
              }
            ]
          },
          {
            visible: this.isAdmin,
            separator: true
          },
          {
            label: this.translateService.instant(
              'topbar.menu.selected-comics.recreate.root'
            ),
            icon: 'pi pi-folder',
            items: [
              {
                id: 'topbar-recreate-as-cbz',
                label: this.translateService.instant(
                  'topbar.menu.selected-comics.recreate.cbz'
                ),
                disabled: this.selectedCount === 0,
                command: () => {
                  this.doConfirmRecreate(ArchiveType.CBZ);
                }
              },
              {
                id: 'topbar-recreate-as-cb7',
                label: this.translateService.instant(
                  'topbar.menu.selected-comics.recreate.cb7'
                ),
                disabled: this.selectedCount === 0,
                command: () => {
                  this.doConfirmRecreate(ArchiveType.CB7);
                }
              }
            ]
          },
          {
            id: 'topbar-start-multi-comic-scraping',
            label: this.translateService.instant(
              'topbar.menu.selected-comics.scrape'
            ),
            icon: 'pi pi-cloud',
            disabled: !this.isAdmin || this.selectedCount === 0,
            visible: this.isAdmin,
            command: () => this.doStartMultiComicScraping()
          },
          {
            id: 'topbar-start-batch-scraping',
            label: this.translateService.instant(
              'topbar.menu.selected-comics.batch-scrape'
            ),
            icon: 'pi pi-database',
            disabled: !this.isAdmin || this.selectedCount === 0,
            visible: this.isAdmin,
            command: () => this.doStartBatchScraping()
          },
          {
            id: 'topbar-rescan-selected-comics',
            label: this.translateService.instant(
              'topbar.menu.selected-comics.rescan'
            ),
            icon: 'pi pi-barcode',
            disabled: !this.isAdmin || this.selectedCount === 0,
            visible: this.isAdmin,
            command: () => this.doRescanComics()
          },
          {
            separator: true,
            disabled: !this.isAdmin,
            visible: this.isAdmin
          },
          {
            label: this.translateService.instant(
              'topbar.menu.selected-comics.organize.root'
            ),
            icon: 'pi pi-folder-plus',
            items: [
              {
                id: 'topbar-organize-selected-comics',
                label: this.translateService.instant(
                  'topbar.menu.selected-comics.organize.selected-comics'
                ),
                disabled: !this.isAdmin || !this.selectedCount,
                visible: this.isAdmin,
                command: () => this.doOrganizeSelectedComics()
              },
              {
                id: 'topbar-organize-all-comics',
                label: this.translateService.instant(
                  'topbar.menu.selected-comics.organize.all-comics'
                ),
                disabled: !this.isAdmin,
                visible: this.isAdmin,
                command: () => this.doOrganizeAllComics()
              }
            ]
          },
          {
            separator: true
          },
          {
            id: 'topbar-clear-selections',
            label: this.translateService.instant(
              'topbar.menu.selected-comics.deselect-all'
            ),
            icon: 'pi pi-filter-slash',
            disabled: this.selectedCount === 0,
            command: () => {
              this.store.dispatch(SelectedComicListActions.clearSelections());
            }
          }
        ]
      },
      {
        label: this.translateService.instant('topbar.menu.admin.item'),
        icon: 'pi pi-key',
        visible: this.isAdmin,
        items: [
          {
            label: this.translateService.instant('topbar.menu.admin.import'),
            icon: 'pi pi-file-import',
            routerLink: 'admin/library/import'
          },
          {
            label: this.translateService.instant(
              'topbar.menu.admin.multi-comic-scraping'
            ),
            icon: 'pi pi-cloud',
            routerLink: 'admin/scraping/multi'
          },
          {
            separator: true,
            visible: this.isAdmin
          },
          {
            label: this.translateService.instant(
              'topbar.menu.admin.settings.item'
            ),
            icon: 'pi pi-cog',
            items: [
              {
                id: 'topbar-library-settings-page',
                label: this.translateService.instant(
                  'topbar.menu.admin.settings.library'
                ),
                icon: 'pi pi-book',
                routerLink: '/admin/settings/library'
              },
              {
                id: 'topbar-metadata-settings-page',
                label: this.translateService.instant(
                  'topbar.menu.admin.settings.metadata'
                ),
                icon: 'pi pi-cloud',
                routerLink: '/admin/settings/metadata'
              },
              {
                id: 'topbar-filename-settings-page',
                label: this.translateService.instant(
                  'topbar.menu.admin.settings.filenames'
                ),
                icon: 'pi pi-cloud',
                routerLink: '/admin/settings/metadata/filenames'
              }
            ]
          }
        ]
      }
    ]);
  }

  private doConfirmRecreate(targetArchiveType: ArchiveType): void {
    const count = this.selectedCount;
    this.confirmationService.confirm({
      header: this.translateService.instant(
        'topbar.recreate-selected-comics.confirmation-title'
      ),
      message: this.translateService.instant(
        'topbar.recreate-selected-comics.confirmation-message',
        { count, targetArchiveType }
      ),
      accept: () => {
        this.logger.debug(
          'Dispatching recreate selected comics action:',
          targetArchiveType
        );
        this.store.dispatch(
          RecreateComicFilesActions.recreateSelectedComics({
            targetArchiveType
          })
        );
      }
    });
  }

  private doStartBatchScraping(): void {
    this.confirmationService.confirm({
      header: this.translateService.instant(
        'topbar.start-batch-scraping.confirmation-title'
      ),
      message: this.translateService.instant(
        'topbar.start-batch-scraping.confirmation-message',
        { count: this.selectedCount }
      ),
      accept: () => {
        this.logger.debug('Initiating batch scraping process');
        this.store.dispatch(BatchScrapeComicsActions.startBatchScraping());
      }
    });
  }

  private doOrganizeSelectedComics() {
    this.confirmationService.confirm({
      header: this.translateService.instant(
        'topbar.organize-selected-comics.confirmation-title'
      ),
      message: this.translateService.instant(
        'topbar.organize-selected-comics.confirmation-message',
        { count: this.selectedCount }
      ),
      accept: () => {
        this.logger.debug('Initiating organizing selected comics');
        this.store.dispatch(
          LibraryOrganizationActions.organizeSelectedComics()
        );
      }
    });
  }

  private doOrganizeAllComics() {
    this.confirmationService.confirm({
      header: this.translateService.instant(
        'topbar.organize-all-comics.confirmation-title'
      ),
      message: this.translateService.instant(
        'topbar.organize-all-comics.confirmation-message',
        { count: this.selectedCount }
      ),
      accept: () => {
        this.logger.debug('Initiating organizing all comics');
        this.store.dispatch(LibraryOrganizationActions.organizeAllComics());
      }
    });
  }

  private doMarkSelectedComicsForRemoval(removal: boolean) {
    this.confirmationService.confirm({
      header: this.translateService.instant(
        'topbar.selected-comic-removal.confirmation-title',
        { removal }
      ),
      message: this.translateService.instant(
        'topbar.selected-comic-removal.confirmation-message',
        {
          count: this.selectedCount,
          removal
        }
      ),
      accept: () => {
        if (removal) {
          this.logger.debug('Marking selected comics for removal');
          this.store.dispatch(ComicRemovalActions.markSelectionsForRemoval());
        } else {
          this.logger.debug('Unmarking selected comics for removal');
          this.store.dispatch(ComicRemovalActions.unmarkSelectionsForRemoval());
        }
      }
    });
  }

  private doRescanComics() {
    this.confirmationService.confirm({
      header: this.translateService.instant(
        'topbar.rescan-comics.confirmation-title'
      ),
      message: this.translateService.instant(
        'topbar.rescan-comics.confirmation-message',
        { count: this.selectedCount }
      ),
      accept: () => {
        this.logger.debug('Initiating rescanning selected comics');
        this.store.dispatch(RescanComicsActions.rescanSelectedComics());
      }
    });
  }

  private doStartMultiComicScraping() {
    this.confirmationService.confirm({
      header: this.translateService.instant(
        'topbar.start-multi-comic-scraping.confirmation-title'
      ),
      message: this.translateService.instant(
        'topbar.start-multi-comic-scraping.confirmation-message',
        { count: this.selectedCount }
      ),
      accept: () => {
        this.logger.debug('Initiating multi-comic scraping');
        this.store.dispatch(
          MultiComicScrapingActions.startScraping({ size: 10 })
        );
      }
    });
  }
}

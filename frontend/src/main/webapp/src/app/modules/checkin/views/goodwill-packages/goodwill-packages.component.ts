import {Component, computed, inject, linkedSignal, signal} from '@angular/core';
import {DatePipe} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {rxResource} from '@angular/core/rxjs-interop';
import {HttpResponse} from '@angular/common/http';
import {MatButtonModule} from '@angular/material/button';
import {MatCardModule} from '@angular/material/card';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {MatPaginatorModule, PageEvent} from '@angular/material/paginator';
import {MatTableModule} from '@angular/material/table';
import {switchMap, timer} from 'rxjs';
import {DistributionApiService, GoodwillPackageListItem} from '../../../../api/distribution-api.service';
import {TafelInfoTooltipComponent} from '../../../../common/components/tafel-info-tooltip/tafel-info-tooltip.component';
import {FileHelperService} from '../../../../common/util/file-helper.service';
import {parseContentDispositionFilename} from '../../../../common/util/content-disposition.util';
import {DEFAULT_PAGE_SIZE, PAGE_SIZE_OPTIONS, PagedResponse} from '../../../../common/api/paged-response';

/** How long typing in the search field has to pause before the list is searched. */
export const GOODWILL_SEARCH_DEBOUNCE_MS = 400;

/**
 * Every goodwill package ("Kulanzpaket") handed out, newest distribution first, searchable by the
 * recipient's name - under "Auswertungen". The name and birth date are gone once the retention
 * period has passed; the package itself stays listed.
 */
@Component({
  selector: 'tafel-goodwill-packages',
  templateUrl: 'goodwill-packages.component.html',
  imports: [
    DatePipe, FormsModule, MatButtonModule, MatCardModule, MatFormFieldModule, MatInputModule, MatPaginatorModule,
    MatTableModule, TafelInfoTooltipComponent
  ]
})
export class GoodwillPackagesComponent {
  private readonly distributionApiService = inject(DistributionApiService);

  private readonly fileHelperService = inject(FileHelperService);

  readonly downloadingPrivacyNotice = signal(false);

  readonly searchInput = signal('');
  private readonly page = signal(1);
  private readonly pageSize = signal(DEFAULT_PAGE_SIZE);

  private lastSearchInput: string | null = null;

  // A new search term cancels the pending stream, so the timer is what debounces the typing; the first
  // load and paging have nothing to wait for.
  private readonly resource = rxResource({
    params: () => ({searchInput: this.searchInput().trim() || null, page: this.page(), pageSize: this.pageSize()}),
    stream: ({params}) => {
      const termChanged = params.searchInput !== this.lastSearchInput;
      this.lastSearchInput = params.searchInput;
      return timer(termChanged ? GOODWILL_SEARCH_DEBOUNCE_MS : 0).pipe(
        switchMap(() => this.distributionApiService.searchGoodwillPackages(params))
      );
    }
  });

  /** The page shown. Kept while the next one loads, so the list does not vanish on every keystroke. */
  readonly data = linkedSignal<PagedResponse<GoodwillPackageListItem> | undefined, PagedResponse<GoodwillPackageListItem> | null>({
    source: () => this.resource.hasValue() ? this.resource.value() : undefined,
    computation: (value, previous) => value ?? previous?.value ?? null
  });

  readonly failed = computed(() => this.resource.status() === 'error');
  readonly initialLoading = computed(() => this.resource.isLoading() && this.data() === null);

  readonly announcement = computed(() => {
    const data = this.data();
    if (!data) {
      return '';
    }
    return data.totalCount === 0
      ? 'Keine Kulanzpakete gefunden'
      : `${data.totalCount} Kulanzpakete gefunden, Seite ${data.currentPage}`;
  });

  protected readonly displayedColumns = ['distributionDate', 'ticketNumber', 'name', 'birthDate', 'persons'];
  protected readonly pageSizeOptions = PAGE_SIZE_OPTIONS;

  onSearchInput(value: string) {
    this.searchInput.set(value);
    this.page.set(1);
  }

  onPage(event: PageEvent) {
    // A new page size starts over at page 1: the old page number means something else at another size.
    if (event.pageSize !== this.pageSize()) {
      this.pageSize.set(event.pageSize);
      this.page.set(1);
    } else {
      this.page.set(event.pageIndex + 1);
    }
  }

  /** The Art. 13 GDPR notice to hand out with a goodwill package - generic, so it can be printed ahead. */
  downloadPrivacyNotice() {
    this.downloadingPrivacyNotice.set(true);
    this.distributionApiService.generateGoodwillPrivacyNotice().subscribe({
      next: (response) => this.processFileResponse(response),
      error: () => this.downloadingPrivacyNotice.set(false),
      complete: () => this.downloadingPrivacyNotice.set(false)
    });
  }

  private processFileResponse(response: HttpResponse<Blob>) {
    const filename = parseContentDispositionFilename(response.headers.get('content-disposition')!);
    this.fileHelperService.downloadFile(filename, response.body!);
  }

  nameOf(item: GoodwillPackageListItem): string | null {
    return item.firstname || item.lastname ? `${item.firstname ?? ''} ${item.lastname ?? ''}`.trim() : null;
  }
}

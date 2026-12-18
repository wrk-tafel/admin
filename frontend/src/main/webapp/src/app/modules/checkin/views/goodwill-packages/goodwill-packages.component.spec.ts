import type {MockedObject} from 'vitest';
import {TestBed} from '@angular/core/testing';
import {HttpHeaders, HttpResponse} from '@angular/common/http';
import {of, throwError} from 'rxjs';
import {GOODWILL_SEARCH_DEBOUNCE_MS, GoodwillPackagesComponent} from './goodwill-packages.component';
import {DistributionApiService, GoodwillPackageListItem} from '../../../../api/distribution-api.service';
import {FileHelperService} from '../../../../common/util/file-helper.service';
import {PagedResponse} from '../../../../common/api/paged-response';

describe('GoodwillPackagesComponent', () => {
  let distributionApiService: MockedObject<DistributionApiService>;
  let fileHelperService: MockedObject<FileHelperService>;

  const named: GoodwillPackageListItem = {
    distributionDate: '2026-12-10', ticketNumber: 4, firstname: 'Max', lastname: 'Muster', birthDate: '1990-05-01',
    personCount: 3, infantCount: 1
  };
  const cleared: GoodwillPackageListItem = {
    distributionDate: '2025-01-10', ticketNumber: 7, firstname: null, lastname: null, birthDate: null, personCount: 1, infantCount: 0
  };

  function page(items: GoodwillPackageListItem[], totalCount = items.length): PagedResponse<GoodwillPackageListItem> {
    return {items, totalCount, currentPage: 1, totalPages: 1, pageSize: 10};
  }

  beforeEach(() => {
    distributionApiService = {
      searchGoodwillPackages: vi.fn().mockName('DistributionApiService.searchGoodwillPackages').mockReturnValue(of(page([named, cleared]))),
      generateGoodwillPrivacyNotice: vi.fn().mockName('DistributionApiService.generateGoodwillPrivacyNotice')
    } as any;
    fileHelperService = {downloadFile: vi.fn().mockName('FileHelperService.downloadFile')} as any;

    TestBed.configureTestingModule({
      providers: [
        {provide: DistributionApiService, useValue: distributionApiService},
        {provide: FileHelperService, useValue: fileHelperService}
      ]
    }).compileComponents();
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it('lists every goodwill package on the first load, with a deleted name marked as such', async () => {
    const fixture = TestBed.createComponent(GoodwillPackagesComponent);
    await fixture.whenStable();
    fixture.detectChanges();

    expect(distributionApiService.searchGoodwillPackages).toHaveBeenCalledWith({searchInput: null, page: 1, pageSize: 10});
    const element: HTMLElement = fixture.nativeElement;
    expect(element.querySelectorAll('[testid="goodwill-row"]').length).toBe(2);
    expect(element.querySelector('[testid="goodwill-name-0"]')?.textContent?.trim()).toBe('Max Muster');
    expect(element.querySelector('[testid="goodwill-persons-0"]')?.textContent?.trim()).toBe('3 (davon 1 unter 3 Jahren)');
    expect(element.querySelector('[testid="goodwill-name-1"]')?.textContent?.trim()).toBe('gelöscht');
    expect(fixture.componentInstance.announcement()).toBe('2 Kulanzpakete gefunden, Seite 1');
  });

  it('searches the name once typing paused, starting over at page 1', async () => {
    vi.useFakeTimers();
    const fixture = TestBed.createComponent(GoodwillPackagesComponent);
    const component = fixture.componentInstance;
    fixture.detectChanges();
    await vi.advanceTimersByTimeAsync(0);
    component.onPage({pageIndex: 1, pageSize: 10, length: 30});
    fixture.detectChanges();
    await vi.advanceTimersByTimeAsync(0);
    distributionApiService.searchGoodwillPackages.mockClear();

    component.onSearchInput(' Muster ');
    fixture.detectChanges();
    await vi.advanceTimersByTimeAsync(GOODWILL_SEARCH_DEBOUNCE_MS - 1);
    expect(distributionApiService.searchGoodwillPackages).not.toHaveBeenCalled();
    await vi.advanceTimersByTimeAsync(1);

    expect(distributionApiService.searchGoodwillPackages).toHaveBeenCalledExactlyOnceWith({searchInput: 'Muster', page: 1, pageSize: 10});
  });

  it('says when a search finds nothing', async () => {
    distributionApiService.searchGoodwillPackages.mockReturnValue(of(page([])));
    const fixture = TestBed.createComponent(GoodwillPackagesComponent);
    fixture.componentInstance.searchInput.set('Niemand');
    await fixture.whenStable();
    fixture.detectChanges();

    const element: HTMLElement = fixture.nativeElement;
    expect(element.querySelector('[testid="goodwill-empty"]')?.textContent?.trim()).toBe('Kein Kulanzpaket für diesen Namen gefunden');
    expect(fixture.componentInstance.announcement()).toBe('Keine Kulanzpakete gefunden');
  });

  it('shows an error when the list cannot be loaded', async () => {
    distributionApiService.searchGoodwillPackages.mockReturnValue(throwError(() => new Error('API Error')));
    const fixture = TestBed.createComponent(GoodwillPackagesComponent);
    await fixture.whenStable();
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).querySelector('[testid="goodwill-error"]')).not.toBeNull();
  });

  it('downloads the privacy notice', async () => {
    const response = new HttpResponse({
      headers: new HttpHeaders({'Content-Disposition': 'inline; filename=datenschutzerklaerung-kulanzpaket.pdf'}),
      body: new Blob()
    });
    distributionApiService.generateGoodwillPrivacyNotice.mockReturnValue(of(response));
    const fixture = TestBed.createComponent(GoodwillPackagesComponent);
    await fixture.whenStable();

    (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('[testid="downloadGoodwillPrivacyNoticeButton"]')!.click();

    expect(fileHelperService.downloadFile).toHaveBeenCalledWith('datenschutzerklaerung-kulanzpaket.pdf', response.body);
    expect(fixture.componentInstance.downloadingPrivacyNotice()).toBe(false);
  });

  it('can be tried again after the privacy notice failed to download', () => {
    distributionApiService.generateGoodwillPrivacyNotice.mockReturnValue(throwError(() => new Error('API Error')));
    const component = TestBed.createComponent(GoodwillPackagesComponent).componentInstance;

    component.downloadPrivacyNotice();

    expect(fileHelperService.downloadFile).not.toHaveBeenCalled();
    expect(component.downloadingPrivacyNotice()).toBe(false);
  });

  it('a new page size starts over at page 1', async () => {
    const fixture = TestBed.createComponent(GoodwillPackagesComponent);
    const component = fixture.componentInstance;
    await fixture.whenStable();
    distributionApiService.searchGoodwillPackages.mockClear();

    component.onPage({pageIndex: 3, pageSize: 25, previousPageIndex: 3, length: 100});
    await fixture.whenStable();

    expect(distributionApiService.searchGoodwillPackages).toHaveBeenCalledWith({searchInput: null, page: 1, pageSize: 25});
  });
});

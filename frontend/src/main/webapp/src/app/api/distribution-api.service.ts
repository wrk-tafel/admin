import {PagedResponse} from '../common/api/paged-response';
import {HttpClient, HttpContext, HttpParams, HttpResponse} from '@angular/common/http';
import {inject, Service} from '@angular/core';
import {Observable} from 'rxjs';

@Service()
export class DistributionApiService {
  private readonly http = inject(HttpClient);

  getDistributions(): Observable<DistributionListResponse> {
    return this.http.get<DistributionListResponse>('/distributions');
  }

  createNewDistribution(): Observable<void> {
    return this.http.post<void>('/distributions/new', null);
  }

  closeDistribution(forceClose: boolean): Observable<DistributionCloseValidationResult | null> {
    let queryParams = new HttpParams();
    if (forceClose) {
      queryParams = queryParams.set('forceClose', forceClose);
    }
    return this.http.post<DistributionCloseValidationResult>('/distributions/close', null, {params: queryParams});
  }

  assignCustomer(customerId: number, ticketNumber: number, context?: HttpContext): Observable<void> {
    // the backend identifies the customer by its household id (same number as before)
    const body: AssignHouseholdRequest = {
      householdId: customerId,
      ticketNumber: ticketNumber,
    };
    return this.http.post<void>('/distributions/households', body, {context});
  }

  /**
   * A goodwill package ("Kulanzpaket"): a ticket for persons who are not a registered customer. It gets
   * no ticket number - goodwill packages are called after every numbered ticket - so the answer carries
   * the id that {@link deleteGoodwillTicket} takes it back by.
   */
  assignGoodwillTicket(request: GoodwillTicketRequest): Observable<GoodwillTicketResponse> {
    return this.http.post<GoodwillTicketResponse>('/distributions/goodwill-tickets', request);
  }

  /**
   * Earlier goodwill packages of one person, newest first - a POST so the name stays out of the URL
   * (and so the access log).
   */
  getGoodwillRecipientHistory(request: GoodwillRecipientSearchRequest): Observable<GoodwillRecipientHistoryResponse> {
    return this.http.post<GoodwillRecipientHistoryResponse>('/distributions/goodwill-tickets/recipient-history', request);
  }

  /** The "Kulanzpakete" list - a search, so the name travels in the body rather than the URL. */
  searchGoodwillPackages(request: GoodwillPackageSearchRequest): Observable<PagedResponse<GoodwillPackageListItem>> {
    return this.http.post<PagedResponse<GoodwillPackageListItem>>('/distributions/goodwill-tickets/search', request);
  }

  /** The Art. 13 GDPR notice to hand to goodwill recipients - the same sheet for everyone. */
  generateGoodwillPrivacyNotice(): Observable<HttpResponse<Blob>> {
    return this.http.get('/distributions/goodwill-tickets/privacy-notice', {responseType: 'blob', observe: 'response'});
  }

  deleteGoodwillTicket(id: number): Observable<void> {
    return this.http.delete<void>(`/distributions/goodwill-tickets/${id}`);
  }

  saveStatistic(employeeCount: number, selectedShelterIds: number[]): Observable<void> {
    const body: SaveDistributionStatisticRequest = {
      employeeCount: employeeCount,
      selectedShelterIds: selectedShelterIds
    };
    return this.http.post<void>('/distributions/statistics', body);
  }

  saveNotes(notes: string): Observable<void> {
    const body: SaveDistributionNotesRequest = {
      notes: notes
    };
    return this.http.post<void>('/distributions/notes', body);
  }

  downloadCustomerList(): Observable<HttpResponse<Blob>> {
    return this.http.get('/distributions/households/generate-pdf',
      {
        responseType: 'blob',
        observe: 'response'
      });
  }

  sendMails(distributionId: number): Observable<void> {
    return this.http.post<void>(`/distributions/${distributionId}/send-mails`, undefined);
  }

}

export interface DistributionListResponse {
  items: DistributionItem[];
}

export interface DistributionItemUpdate {
  distribution: DistributionItem | null;
  /** Households registered for the open distribution so far; absent/`null` while none is open. */
  registeredCustomers?: number | null;
}

export interface DistributionItem {
  id: number;
  startedAt: Date;
  endedAt?: Date;
}

export interface AssignCustomerRequest {
  customerId: number;
  ticketNumber: number;
}

/** Backend wire format for {@link AssignCustomerRequest} - intentionally not exported. */
interface AssignHouseholdRequest {
  householdId: number;
  ticketNumber: number;
}

export interface GoodwillTicketRequest {
  personCount: number;
  infantCount: number;
  firstname: string;
  lastname: string;
  /** `yyyy-MM-dd` */
  birthDate: string;
}

export interface GoodwillTicketResponse {
  id: number;
}

export interface GoodwillRecipientSearchRequest {
  firstname: string;
  lastname: string;
  /** `yyyy-MM-dd` */
  birthDate: string;
}

export interface GoodwillRecipientHistoryResponse {
  /** Earlier goodwill packages, newest first. */
  items: GoodwillPackageItem[];
  /** Registered persons who may be the same person - they should get a normal check-in instead. */
  customers: GoodwillCustomerMatchItem[];
}

export interface GoodwillCustomerMatchItem {
  /** The customer number to check in with. */
  customerId: number;
  firstname: string | null;
  lastname: string | null;
  birthDate: string | null;
  /** The household's main person, rather than a further member of it. */
  mainPerson: boolean;
  /** `yyyy-MM-dd` */
  validUntil: string;
  locked: boolean;
  match: GoodwillPackageMatch;
}

export interface GoodwillPackageItem {
  /** `yyyy-MM-dd`, the day the distribution was started. */
  distributionDate: string;
  firstname: string | null;
  lastname: string | null;
  birthDate: string | null;
  personCount: number;
  match: GoodwillPackageMatch;
}

/**
 * How an earlier package matched: same name and birth date, a similar name (typo, other spelling,
 * first and last name swapped) with the same birth date, or the same name with another birth date.
 */
export type GoodwillPackageMatch = 'SAME' | 'SIMILAR_NAME' | 'OTHER_BIRTH_DATE';

export interface SaveDistributionStatisticRequest {
  employeeCount: number;
  selectedShelterIds: number[];
}

export interface SaveDistributionNotesRequest {
  notes: string;
}

export interface DistributionCloseValidationResult {
  errors: string[];
  warnings: string[];
}

export interface GoodwillPackageSearchRequest {
  searchInput: string | null;
  page: number;
  pageSize: number;
}

export interface GoodwillPackageListItem {
  /** `yyyy-MM-dd`, the day the distribution was started. */
  distributionDate: string;
  /** `null` once the name was deleted after the retention period - likewise `lastname` and `birthDate`. */
  firstname: string | null;
  lastname: string | null;
  birthDate: string | null;
  personCount: number;
  infantCount: number;
}

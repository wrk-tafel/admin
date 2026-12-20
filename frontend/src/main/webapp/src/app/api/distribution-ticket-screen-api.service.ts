import {HttpClient} from '@angular/common/http';
import {inject, Service} from '@angular/core';
import {Observable} from 'rxjs';

@Service()
export class DistributionTicketScreenApiService {
  private readonly http = inject(HttpClient);

  showText(text: string, value: string): Observable<void> {
    const request: TicketScreenShowTextRequest = {
      text: text,
      value: value
    };

    return this.http.post<void>('/distributions/ticket-screen/show-text', request);
  }

  /** Read-only: the current ticket and queue counts, without putting anything on the monitor. */
  getCurrentTicket(): Observable<TicketScreenTicketResponse> {
    return this.http.get<TicketScreenTicketResponse>('/distributions/ticket-screen/current');
  }

  showCurrentTicket(): Observable<TicketScreenTicketResponse> {
    return this.http.post<TicketScreenTicketResponse>('/distributions/ticket-screen/show-current', undefined);
  }

  showPreviousTicket(): Observable<TicketScreenTicketResponse> {
    return this.http.post<TicketScreenTicketResponse>('/distributions/ticket-screen/show-previous', undefined);
  }

  /** `costContributionPaid: null` closes the current ticket while keeping the paid/unpaid decision
   *  already recorded on it - used when re-advancing over a ticket reopened via showPreviousTicket().
   *  `costContributionPaidAmount` records a partial payment and goes with `costContributionPaid: false`:
   *  only the shortfall is charged as pending when the distribution closes. */
  showNextTicket(costContributionPaid: boolean | null, costContributionPaidAmount?: number): Observable<TicketScreenTicketResponse> {
    const request: TicketScreenShowNextTicketRequest = {
      costContributionPaid: costContributionPaid,
      ...(costContributionPaidAmount !== undefined ? {costContributionPaidAmount} : {}),
    };

    return this.http.post<TicketScreenTicketResponse>('/distributions/ticket-screen/show-next', request);
  }

  /** Closes the current ticket without a paid/unpaid decision - its household isn't there. */
  skipTicket(): Observable<TicketScreenTicketResponse> {
    return this.http.post<TicketScreenTicketResponse>('/distributions/ticket-screen/skip', undefined);
  }

}

export interface TicketScreenShowTextRequest {
  text: string;
  value: string;
}

export interface TicketScreenShowNextTicketRequest {
  costContributionPaid: boolean | null;
  costContributionPaidAmount?: number;
}

export interface TicketScreenTicketResponse {
  ticketNumber: number | null;
  householdId: number | null;
  pendingCostContribution: number | null;
  householdName?: string | null;
  processedTicketsCount?: number | null;
  totalTicketsCount?: number | null;
  /** A goodwill package ("Kulanzpaket") - no customer and no ticket number behind it, so `householdId` and `ticketNumber` are `null`. */
  goodwill?: boolean;
  goodwillPersonCount?: number | null;
}

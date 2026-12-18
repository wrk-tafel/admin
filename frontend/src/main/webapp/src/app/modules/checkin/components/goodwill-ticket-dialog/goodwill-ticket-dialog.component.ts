import {Component, computed, ElementRef, inject, signal, viewChild} from '@angular/core';
import {HttpErrorResponse} from '@angular/common/http';
import {rxResource} from '@angular/core/rxjs-interop';
import {MatDialogRef} from '@angular/material/dialog';
import {MatButtonModule} from '@angular/material/button';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {MatDatepicker, MatDatepickerInput, MatDatepickerToggle} from '@angular/material/datepicker';
import {FormsModule} from '@angular/forms';
import {ErrorStateMatcher} from '@angular/material/core';
import {switchMap, timer} from 'rxjs';
import dayjs from 'dayjs';
import {TafelDialogComponent} from '../../../../common/components/tafel-dialog/tafel-dialog.component';
import {TafelAutofocusDirective} from '../../../../common/directive/tafel-autofocus.directive';
import {
  DistributionApiService,
  GoodwillCustomerMatchItem,
  GoodwillPackageItem,
  GoodwillPackageMatch,
  GoodwillRecipientSearchRequest,
  GoodwillTicketRequest
} from '../../../../api/distribution-api.service';
import {provideTafelDateAdapter} from '../../../../common/date/tafel-date-adapter';
import {formatIsoDate} from '../../../../common/date/date-values';
import {extractErrorMessage} from '../../../../common/api/problem-detail';
import {expectedErrorContext} from '../../../../common/http/suppress-client-log-record.token';
import {TafelToastrService} from '../../../../common/components/tafel-toastr/tafel-toastr.service';

/** How long typing has to pause before the earlier packages of the name are looked up. */
export const RECIPIENT_LOOKUP_DEBOUNCE_MS = 400;

/**
 * Asks for what a goodwill package ("Kulanzpaket") needs - who receives it, a ticket number and how
 * many persons it is for - and hands it out. It closes with the {@link GoodwillTicketRequest} that was
 * handed out, or with nothing when cancelled; a failed request leaves it open with everything entered,
 * and a ticket number that is already taken is reported at its field. As soon as name and birth date
 * are entered it shows the earlier packages that person already got - also under a similar name or
 * another birth date, which the backend matches like the household duplicate check - so the desk can
 * tell whether "I was here before" is true. It also shows the registered customers this person may be:
 * someone who already is one gets a normal check-in instead (or, if locked, nothing that would get
 * around the lock). The name is never printed or shown on the ticket monitor, and the backend forgets
 * it after a year.
 */
@Component({
  selector: 'tafel-goodwill-ticket-dialog',
  imports: [
    TafelDialogComponent, TafelAutofocusDirective, MatButtonModule, MatFormFieldModule, MatInputModule, MatDatepicker,
    MatDatepickerInput, MatDatepickerToggle, FormsModule
  ],
  // A dialog is created under the root injector, where the shell route's date adapter is not visible.
  providers: [provideTafelDateAdapter()],
  templateUrl: 'goodwill-ticket-dialog.component.html',
})
export class GoodwillTicketDialogComponent {
  readonly dialogRef = inject(MatDialogRef<GoodwillTicketDialogComponent, GoodwillTicketRequest>);
  private readonly distributionApiService = inject(DistributionApiService);
  private readonly toastr = inject(TafelToastrService);
  private readonly ticketNumberInput = viewChild<ElementRef<HTMLInputElement>>('ticketNumberInput');

  firstname = signal('');
  lastname = signal('');
  birthDate = signal<Date | null>(null);
  ticketNumber = signal<number | null>(null);
  personCount = signal<number | null>(1);
  infantCount = signal<number | null>(0);

  readonly submitting = signal(false);
  /** Why the backend refused the ticket number (it is taken) - until another one is entered. */
  readonly ticketNumberError = signal<string | undefined>(undefined);
  readonly ticketNumberErrorMatcher: ErrorStateMatcher = {isErrorState: () => this.ticketNumberError() !== undefined};

  readonly maxBirthDate = new Date();

  readonly tooManyInfants = computed(() => (this.infantCount() ?? 0) > (this.personCount() ?? 0));

  /** Who to look up - `undefined` (no lookup) until both names and a valid birth date are there. */
  private readonly recipient = computed<GoodwillRecipientSearchRequest | undefined>(() => {
    const firstname = this.firstname().trim();
    const lastname = this.lastname().trim();
    const birthDate = this.birthDate();
    if (!firstname || !lastname || !birthDate || birthDate > this.maxBirthDate) {
      return undefined;
    }
    return {firstname, lastname, birthDate: formatIsoDate(birthDate)};
  });

  // A changed name cancels the pending stream, so the timer is what debounces the typing.
  private readonly history = rxResource({
    params: () => this.recipient(),
    stream: ({params}) => timer(RECIPIENT_LOOKUP_DEBOUNCE_MS).pipe(
      switchMap(() => this.distributionApiService.getGoodwillRecipientHistory(params))
    )
  });

  readonly historyLoading = computed(() => this.history.isLoading());
  /** `undefined` while nothing was looked up (yet), otherwise the earlier packages, newest first. */
  readonly earlierPackages = computed<GoodwillPackageItem[] | undefined>(() =>
    this.history.hasValue() && !this.history.isLoading() ? this.history.value().items : undefined);

  /** `undefined` while nothing was looked up (yet), otherwise the registered persons this may be. */
  readonly matchingCustomers = computed<GoodwillCustomerMatchItem[] | undefined>(() =>
    this.history.hasValue() && !this.history.isLoading() ? this.history.value().customers : undefined);

  isExpired(customer: GoodwillCustomerMatchItem): boolean {
    return dayjs(customer.validUntil).isBefore(dayjs(), 'day');
  }

  readonly valid = computed(() => {
    const ticketNumber = this.ticketNumber();
    const personCount = this.personCount();
    const infantCount = this.infantCount();
    return this.recipient() !== undefined &&
      isWholeNumber(ticketNumber) && ticketNumber > 0 &&
      isWholeNumber(personCount) && personCount > 0 && personCount <= 99 &&
      isWholeNumber(infantCount) && infantCount >= 0 &&
      !this.tooManyInfants();
  });

  readonly matchLabel: Record<GoodwillPackageMatch, string | null> = {
    SAME: null,
    SIMILAR_NAME: 'ähnlicher Name',
    OTHER_BIRTH_DATE: 'gleicher Name, anderes Geburtsdatum'
  };

  formatDate(isoDate: string): string {
    return dayjs(isoDate).format('DD.MM.YYYY');
  }

  changeTicketNumber(ticketNumber: number | null) {
    this.ticketNumber.set(ticketNumber);
    this.ticketNumberError.set(undefined);
  }

  confirm() {
    const recipient = this.recipient();
    if (!this.valid() || !recipient || this.submitting() || this.ticketNumberError()) {
      return;
    }
    const request: GoodwillTicketRequest = {
      ticketNumber: this.ticketNumber()!,
      personCount: this.personCount()!,
      infantCount: this.infantCount()!,
      ...recipient
    };

    this.setSubmitting(true);
    this.distributionApiService.assignGoodwillTicket(request, expectedErrorContext(409)).subscribe({
      next: () => this.dialogRef.close(request),
      error: (error: HttpErrorResponse) => {
        this.setSubmitting(false);
        if (error.status === 409) {
          this.ticketNumberError.set(extractErrorMessage(error));
          this.ticketNumberInput()?.nativeElement.select();
        } else {
          this.toastr.error(extractErrorMessage(error), 'Kulanzpaket konnte nicht ausgegeben werden!');
        }
      }
    });
  }

  /** Closing the dialog while the request runs would hide whether the ticket was handed out. */
  private setSubmitting(submitting: boolean) {
    this.submitting.set(submitting);
    this.dialogRef.disableClose = submitting;
  }
}

function isWholeNumber(value: number | null): value is number {
  return value !== null && Number.isInteger(value);
}

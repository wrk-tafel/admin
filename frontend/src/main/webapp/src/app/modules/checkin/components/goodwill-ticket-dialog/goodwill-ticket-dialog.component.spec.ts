import type {MockedObject} from 'vitest';
import {TestBed} from '@angular/core/testing';
import {MatDialogRef} from '@angular/material/dialog';
import {HttpErrorResponse} from '@angular/common/http';
import {of, Subject, throwError} from 'rxjs';
import {GoodwillTicketDialogComponent, RECIPIENT_LOOKUP_DEBOUNCE_MS} from './goodwill-ticket-dialog.component';
import {DistributionApiService} from '../../../../api/distribution-api.service';
import {TafelToastrService} from '../../../../common/components/tafel-toastr/tafel-toastr.service';

describe('GoodwillTicketDialogComponent', () => {
  let dialogRef: MockedObject<MatDialogRef<GoodwillTicketDialogComponent>>;
  let distributionApiService: MockedObject<DistributionApiService>;
  let toastr: MockedObject<TafelToastrService>;

  beforeEach(() => {
    dialogRef = {
      close: vi.fn().mockName('MatDialogRef.close')
    } as any;
    distributionApiService = {
      getGoodwillRecipientHistory: vi.fn().mockName('DistributionApiService.getGoodwillRecipientHistory')
        .mockReturnValue(of({items: [], customers: []})),
      assignGoodwillTicket: vi.fn().mockName('DistributionApiService.assignGoodwillTicket').mockReturnValue(of(undefined))
    } as any;
    toastr = {
      error: vi.fn().mockName('TafelToastrService.error')
    } as any;

    TestBed.configureTestingModule({
      providers: [
        {provide: MatDialogRef, useValue: dialogRef},
        {provide: DistributionApiService, useValue: distributionApiService},
        {provide: TafelToastrService, useValue: toastr}
      ]
    }).compileComponents();
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  function createWithRecipient() {
    const component = TestBed.createComponent(GoodwillTicketDialogComponent).componentInstance;
    component.firstname.set(' Max ');
    component.lastname.set('Muster');
    component.birthDate.set(new Date(1990, 4, 1));
    return component;
  }

  it('starts with one person, no infants, no name and no ticket number', () => {
    const component = TestBed.createComponent(GoodwillTicketDialogComponent).componentInstance;

    expect(component.firstname()).toBe('');
    expect(component.lastname()).toBe('');
    expect(component.ticketNumber()).toBeNull();
    expect(component.personCount()).toBe(1);
    expect(component.infantCount()).toBe(0);
    expect(component.valid()).toBe(false);
  });

  it('hands out the goodwill package and closes with it once everything is given', () => {
    const component = createWithRecipient();
    component.ticketNumber.set(12);
    component.personCount.set(3);
    component.infantCount.set(1);

    component.confirm();

    const request = {
      ticketNumber: 12, personCount: 3, infantCount: 1, firstname: 'Max', lastname: 'Muster', birthDate: '1990-05-01'
    };
    expect(distributionApiService.assignGoodwillTicket).toHaveBeenCalledExactlyOnceWith(request, expect.anything());
    expect(dialogRef.close).toHaveBeenCalledWith(request);
  });

  it('stays open and marks the ticket number field when the number is taken, until another one is entered', async () => {
    distributionApiService.assignGoodwillTicket.mockReturnValueOnce(throwError(() => new HttpErrorResponse({
      status: 409, error: {detail: 'Ticketnummer 12 bereits vergeben!'}
    })));
    const fixture = TestBed.createComponent(GoodwillTicketDialogComponent);
    const component = fixture.componentInstance;
    component.firstname.set('Max');
    component.lastname.set('Muster');
    component.birthDate.set(new Date(1990, 4, 1));
    component.ticketNumber.set(12);
    await fixture.whenStable();
    const element: HTMLElement = fixture.nativeElement;
    const input = element.querySelector<HTMLInputElement>('[testid="goodwillTicketNumberInput"]')!;

    component.confirm();
    await fixture.whenStable();

    expect(dialogRef.close).not.toHaveBeenCalled();
    expect(toastr.error).not.toHaveBeenCalled();
    expect(element.querySelector('[testid="goodwillTicketNumberError"]')?.textContent).toContain('Ticketnummer 12 bereits vergeben!');
    expect(input.getAttribute('aria-invalid')).toBe('true');
    expect(input.closest('mat-form-field')?.classList).toContain('mat-form-field-invalid');
    expect(component.firstname()).toBe('Max');

    input.value = '13';
    input.dispatchEvent(new Event('input'));
    await fixture.whenStable();

    expect(element.querySelector('[testid="goodwillTicketNumberError"]')).toBeNull();
    expect(input.closest('mat-form-field')?.classList).not.toContain('mat-form-field-invalid');

    component.confirm();
    expect(dialogRef.close).toHaveBeenCalledWith(expect.objectContaining({ticketNumber: 13}));
  });

  it('stays open with a toast when handing out fails for another reason', () => {
    distributionApiService.assignGoodwillTicket.mockReturnValue(throwError(() => new HttpErrorResponse({status: 500})));
    const component = createWithRecipient();
    component.ticketNumber.set(12);

    component.confirm();

    expect(dialogRef.close).not.toHaveBeenCalled();
    expect(component.ticketNumberError()).toBeUndefined();
    expect(component.submitting()).toBe(false);
    expect(dialogRef.disableClose).toBe(false);
    expect(toastr.error).toHaveBeenCalledWith('Interner Serverfehler!', 'Kulanzpaket konnte nicht ausgegeben werden!');
  });

  it('sends one request only and cannot be closed while it runs', () => {
    distributionApiService.assignGoodwillTicket.mockReturnValue(new Subject<void>());
    const component = createWithRecipient();
    component.ticketNumber.set(12);

    component.confirm();
    component.confirm();

    expect(distributionApiService.assignGoodwillTicket).toHaveBeenCalledTimes(1);
    expect(dialogRef.disableClose).toBe(true);
  });

  it('does not close without a name', () => {
    const component = TestBed.createComponent(GoodwillTicketDialogComponent).componentInstance;
    component.firstname.set('Max');
    component.lastname.set('  ');
    component.ticketNumber.set(12);

    component.confirm();

    expect(component.valid()).toBe(false);
    expect(dialogRef.close).not.toHaveBeenCalled();
  });

  it('does not close without a birth date', () => {
    const component = createWithRecipient();
    component.birthDate.set(null);
    component.ticketNumber.set(12);

    component.confirm();

    expect(component.valid()).toBe(false);
    expect(dialogRef.close).not.toHaveBeenCalled();
  });

  it('labels an earlier package found under a similar name or another birth date', () => {
    const component = TestBed.createComponent(GoodwillTicketDialogComponent).componentInstance;

    expect(component.matchLabel.SAME).toBeNull();
    expect(component.matchLabel.SIMILAR_NAME).toBe('ähnlicher Name');
    expect(component.matchLabel.OTHER_BIRTH_DATE).toBe('gleicher Name, anderes Geburtsdatum');
  });

  it('does not close with more infants than persons', () => {
    const component = createWithRecipient();
    component.ticketNumber.set(12);
    component.personCount.set(1);
    component.infantCount.set(2);

    component.confirm();

    expect(component.tooManyInfants()).toBe(true);
    expect(dialogRef.close).not.toHaveBeenCalled();
  });

  it('does not close without persons', () => {
    const component = createWithRecipient();
    component.ticketNumber.set(12);
    component.personCount.set(0);

    component.confirm();

    expect(dialogRef.close).not.toHaveBeenCalled();
  });

  it('does not accept a fractional ticket number', () => {
    const component = createWithRecipient();
    component.ticketNumber.set(1.5);

    expect(component.valid()).toBe(false);
  });

  it('looks up the earlier packages once names and birth date are entered and typing paused', async () => {
    vi.useFakeTimers();
    const earlier = {
      distributionDate: '2026-12-10', ticketNumber: 4, firstname: 'Max', lastname: 'Muster', birthDate: '1990-05-01', personCount: 2,
      match: 'SAME' as const
    };
    const customer = {
      customerId: 100, firstname: 'Max', lastname: 'Muster', birthDate: '1990-05-01', mainPerson: true,
      validUntil: '2000-01-31', locked: false, match: 'SAME' as const
    };
    distributionApiService.getGoodwillRecipientHistory.mockReturnValue(of({items: [earlier], customers: [customer]}));
    const fixture = TestBed.createComponent(GoodwillTicketDialogComponent);
    const component = fixture.componentInstance;
    component.firstname.set('Max');
    component.lastname.set('Muster ');
    fixture.detectChanges();
    await vi.advanceTimersByTimeAsync(RECIPIENT_LOOKUP_DEBOUNCE_MS);
    expect(distributionApiService.getGoodwillRecipientHistory).not.toHaveBeenCalled();

    component.birthDate.set(new Date(1990, 4, 1));
    fixture.detectChanges();
    await vi.advanceTimersByTimeAsync(RECIPIENT_LOOKUP_DEBOUNCE_MS);

    expect(distributionApiService.getGoodwillRecipientHistory).toHaveBeenCalledExactlyOnceWith(
      {firstname: 'Max', lastname: 'Muster', birthDate: '1990-05-01'});
    expect(component.earlierPackages()).toEqual([earlier]);
    expect(component.matchingCustomers()).toEqual([customer]);
    expect(component.isExpired(customer)).toBe(true);
    expect(component.isExpired({...customer, validUntil: '2999-01-01'})).toBe(false);

    const element: HTMLElement = fixture.nativeElement;
    fixture.detectChanges();
    expect(element.querySelector('[testid="goodwillCustomerMatch"]')?.textContent).toContain('Kunde Nr. 100');
    expect(element.querySelector('[testid="goodwillCustomerMatch"]')?.textContent).toContain('abgelaufen seit 31.01.2000');
    expect(component.formatDate(earlier.distributionDate)).toBe('10.12.2026');
  });
});

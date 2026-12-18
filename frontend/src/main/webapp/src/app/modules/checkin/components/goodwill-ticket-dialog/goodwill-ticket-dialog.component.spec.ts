import type {MockedObject} from 'vitest';
import {TestBed} from '@angular/core/testing';
import {MatDialogRef} from '@angular/material/dialog';
import {of} from 'rxjs';
import {GoodwillTicketDialogComponent, RECIPIENT_LOOKUP_DEBOUNCE_MS} from './goodwill-ticket-dialog.component';
import {DistributionApiService} from '../../../../api/distribution-api.service';

describe('GoodwillTicketDialogComponent', () => {
  let dialogRef: MockedObject<MatDialogRef<GoodwillTicketDialogComponent>>;
  let distributionApiService: MockedObject<DistributionApiService>;

  beforeEach(() => {
    dialogRef = {
      close: vi.fn().mockName('MatDialogRef.close')
    } as any;
    distributionApiService = {
      getGoodwillRecipientHistory: vi.fn().mockName('DistributionApiService.getGoodwillRecipientHistory')
        .mockReturnValue(of({items: [], customers: []}))
    } as any;

    TestBed.configureTestingModule({
      providers: [
        {provide: MatDialogRef, useValue: dialogRef},
        {provide: DistributionApiService, useValue: distributionApiService}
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

  it('closes with the goodwill package and its recipient once everything is given', () => {
    const component = createWithRecipient();
    component.ticketNumber.set(12);
    component.personCount.set(3);
    component.infantCount.set(1);

    component.confirm();

    expect(dialogRef.close).toHaveBeenCalledWith({
      ticketNumber: 12, personCount: 3, infantCount: 1, firstname: 'Max', lastname: 'Muster', birthDate: '1990-05-01'
    });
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

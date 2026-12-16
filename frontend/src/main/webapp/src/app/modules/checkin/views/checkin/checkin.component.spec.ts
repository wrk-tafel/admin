import type {MockedObject} from 'vitest';
import {TestBed} from '@angular/core/testing';
import {CheckinComponent, CustomerState, ScanResult} from './checkin.component';
import {CommonModule} from '@angular/common';
import {HttpErrorResponse} from '@angular/common/http';
import {NoopAnimationsModule} from '@angular/platform-browser/animations';
import {CustomerApiService, CustomerData, Gender} from '../../../../api/customer-api.service';
import {EMPTY, of, throwError} from 'rxjs';
import dayjs from 'dayjs';
import {CustomerNoteApiService, CustomerNotesResponse} from '../../../../api/customer-note-api.service';
import {Router} from '@angular/router';
import {DistributionApiService, DistributionItem, GoodwillTicketRequest} from '../../../../api/distribution-api.service';
import {MatDialog} from '@angular/material/dialog';
import {GoodwillTicketDialogComponent} from '../../components/goodwill-ticket-dialog/goodwill-ticket-dialog.component';
import {FormsModule} from '@angular/forms';
import {signal} from '@angular/core';
import {DistributionTicketApiService} from '../../../../api/distribution-ticket-api.service';
import {GlobalStateService} from '../../../../common/state/global-state.service';
import {ScannerApiService, ScannerList} from '../../../../api/scanner-api.service';
import {SseService} from '../../../../common/sse/sse.service';

import {MatCardModule} from '@angular/material/card';
import {MatButtonModule} from '@angular/material/button';
import {MatInputModule} from '@angular/material/input';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatDividerModule} from '@angular/material/divider';
import {MatSelectModule} from '@angular/material/select';
import {TafelAutofocusDirective} from '../../../../common/directive/tafel-autofocus.directive';
import {GenderLabelPipe} from '../../../../common/pipes/gender-label.pipe';
import {BirthdateAgePipe} from '../../../../common/pipes/birthdate-age.pipe';
import {TafelToastrService} from '../../../../common/components/tafel-toastr/tafel-toastr.service';
import {MatSnackBarRef} from '@angular/material/snack-bar';
import {TafelSnackbarComponent} from '../../../../common/components/tafel-snackbar/tafel-snackbar.component';
import {Subject} from 'rxjs';

describe('CheckinComponent', () => {
    let customerApiService: MockedObject<CustomerApiService>;
    let customerNoteApiService: MockedObject<CustomerNoteApiService>;
    let scannerApiService: MockedObject<ScannerApiService>;
    let sseService: MockedObject<SseService>;
    let globalStateService: MockedObject<GlobalStateService>;
    let distributionApiService: MockedObject<DistributionApiService>;
    let distributionTicketApiService: MockedObject<DistributionTicketApiService>;
    let router: MockedObject<Router>;
    let toastr: MockedObject<TafelToastrService>;
    let snackBarOnAction: Subject<void>;
    let dialog: MockedObject<MatDialog>;
    let dialogAfterClosed: Subject<GoodwillTicketRequest | undefined>;

    beforeEach(() => {
        const customerApiServiceSpy = {
            getCustomer: vi.fn().mockName('CustomerApiService.getCustomer')
        };
        const customerNoteApiServiceSpy = {
            getNotesForCustomer: vi.fn().mockName('CustomerNoteApiService.getNotesForCustomer')
        };
        const scannerApiServiceSpy = {
            getScanners: vi.fn().mockName('ScannerApiService.getScanners').mockReturnValue(of({ scannerIds: [] }))
        };
        const sseServiceSpy = {
            topic: vi.fn().mockName('SseService.topic')
        };
        const defaultDistribution: DistributionItem = {
            id: 1,
            startedAt: new Date()
        };
        const globalStateServiceSpy = {
            getCurrentDistribution: vi.fn().mockName('GlobalStateService.getCurrentDistribution')
              .mockReturnValue(signal<DistributionItem>(defaultDistribution).asReadonly()),
            getHasReceivedDistribution: vi.fn().mockName('GlobalStateService.getHasReceivedDistribution')
              .mockReturnValue(signal(true).asReadonly())
        };
        const distributionApiServiceSpy = {
            assignCustomer: vi.fn().mockName('DistributionApiService.assignCustomer'),
            assignGoodwillTicket: vi.fn().mockName('DistributionApiService.assignGoodwillTicket'),
            deleteGoodwillTicket: vi.fn().mockName('DistributionApiService.deleteGoodwillTicket')
        };
        dialogAfterClosed = new Subject<GoodwillTicketRequest | undefined>();
        const dialogSpy = {
            open: vi.fn().mockName('MatDialog.open').mockReturnValue({afterClosed: () => dialogAfterClosed})
        };
        const distributionTicketApiServiceSpy = {
            getCurrentTicketForCustomer: vi.fn().mockName('DistributionTicketApiService.getCurrentTicketForCustomer'),
            deleteCurrentTicketOfCustomer: vi.fn().mockName('DistributionTicketApiService.deleteCurrentTicketOfCustomer')
        };
        const routerSpy = {
            navigate: vi.fn().mockName('Router.navigate')
        };
        snackBarOnAction = new Subject<void>();
        const snackBarRefSpy = {
            onAction: vi.fn().mockName('MatSnackBarRef.onAction').mockReturnValue(snackBarOnAction)
        };
        const toastrSpy = {
            error: vi.fn().mockName('TafelToastrService.error'),
            success: vi.fn().mockName('TafelToastrService.success')
              .mockReturnValue(snackBarRefSpy as unknown as MatSnackBarRef<TafelSnackbarComponent>),
            warning: vi.fn().mockName('TafelToastrService.warning')
        };

        TestBed.configureTestingModule({
            imports: [
                        CommonModule,
                FormsModule,
                NoopAnimationsModule,
                MatCardModule,
                MatButtonModule,
                MatFormFieldModule,
                MatInputModule,
                MatDividerModule,
                MatSelectModule,
                TafelAutofocusDirective,
                GenderLabelPipe,
                BirthdateAgePipe
            ],
            providers: [
                {
                    provide: CustomerApiService,
                    useValue: customerApiServiceSpy
                },
                {
                    provide: CustomerNoteApiService,
                    useValue: customerNoteApiServiceSpy
                },
                {
                    provide: ScannerApiService,
                    useValue: scannerApiServiceSpy
                },
                {
                    provide: SseService,
                    useValue: sseServiceSpy
                },
                {
                    provide: GlobalStateService,
                    useValue: globalStateServiceSpy
                },
                {
                    provide: DistributionApiService,
                    useValue: distributionApiServiceSpy
                },
                {
                    provide: DistributionTicketApiService,
                    useValue: distributionTicketApiServiceSpy
                },
                {
                    provide: Router,
                    useValue: routerSpy
                },
                {
                    provide: TafelToastrService,
                    useValue: toastrSpy
                },
                {
                    provide: MatDialog,
                    useValue: dialogSpy
                }
            ]
        }).compileComponents();

        customerApiService = TestBed.inject(CustomerApiService) as MockedObject<CustomerApiService>;
        customerNoteApiService = TestBed.inject(CustomerNoteApiService) as MockedObject<CustomerNoteApiService>;
        scannerApiService = TestBed.inject(ScannerApiService) as MockedObject<ScannerApiService>;
        sseService = TestBed.inject(SseService) as MockedObject<SseService>;
        globalStateService = TestBed.inject(GlobalStateService) as MockedObject<GlobalStateService>;
        distributionApiService = TestBed.inject(DistributionApiService) as MockedObject<DistributionApiService>;
        distributionTicketApiService = TestBed.inject(DistributionTicketApiService) as MockedObject<DistributionTicketApiService>;
        router = TestBed.inject(Router) as MockedObject<Router>;
        toastr = TestBed.inject(TafelToastrService) as MockedObject<TafelToastrService>;
        dialog = TestBed.inject(MatDialog) as MockedObject<MatDialog>;
    });

    it('component can be created', () => {
        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);

        expect(component).toBeTruthy();
    });

    it('ngOnInit', async () => {
        const scannersResponse: ScannerList = { scannerIds: [1, 2, 3] };
        scannerApiService.getScanners.mockReturnValue(of(scannersResponse));

        const testDistribution: DistributionItem = {
            id: 123,
            startedAt: new Date()
        };
        globalStateService.getCurrentDistribution.mockReturnValue(signal<DistributionItem>(testDistribution).asReadonly());

        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);

        await fixture.whenStable();

        expect(component.scannerIds()).toEqual(scannersResponse.scannerIds);
    });

    it('ngOnInit without ongoing distribution navigates to dashboard', () => {
        scannerApiService.getScanners.mockReturnValue(EMPTY);
        globalStateService.getCurrentDistribution.mockReturnValue(signal<DistributionItem | null>(null).asReadonly());

        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);
        fixture.detectChanges();

        expect(router.navigate).toHaveBeenCalledWith(['uebersicht']);
    });

    it('ngOnDestroy with active subscription', () => {
        const testSubscription = {
            unsubscribe: vi.fn().mockName('Subscription.unsubscribe')
        } as any;

        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);
        component.scannerSubscription = testSubscription;

        // Trigger destroyRef cleanup by destroying the fixture
        fixture.destroy();

        expect(component.scannerSubscription!.unsubscribe).toHaveBeenCalled();
    });

    it('selectedScannerId first time selected', () => {
        customerApiService.getCustomer.mockReturnValue(EMPTY);
        customerNoteApiService.getNotesForCustomer.mockReturnValue(EMPTY);

        const customerId = 11111;
        const scanResult: ScanResult = { value: customerId };
        sseService.topic.mockImplementation((_name, options?: {connectionStateCallback?: (connected: boolean) => void}) => {
            options?.connectionStateCallback?.(true);
            return of(scanResult);
        });

        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);

        expect(component.currentScannerId()).toBeUndefined();
        expect(component.customerId()).toBeUndefined();
        expect(component.scannerReadyState()).toBeFalsy();

        const newScannerId = 123;
        component.selectedScannerId = newScannerId;

        expect(component.currentScannerId()).toBe(newScannerId);
        expect(component.customerId()).toBe(customerId);
        expect(component.scannerReadyState()).toBeTruthy();
        expect(sseService.topic).toHaveBeenCalledWith(
            'scanner-results', {argument: newScannerId, connectionStateCallback: expect.any(Function)}
        );
        expect(customerApiService.getCustomer).toHaveBeenCalled();
    });

    it('selectedScannerId badge stays inactive when the SSE stream never connects (e.g. an expired scanner id)', () => {
        sseService.topic.mockReturnValue(EMPTY);

        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);

        component.selectedScannerId = 123;

        expect(component.scannerReadyState()).toBeFalsy();
    });

    it('selectedScannerId removed scanner', () => {
        const testSubscription = {
            unsubscribe: vi.fn().mockName('Subscription.unsubscribe')
        } as any;

        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);
        component.currentScannerId.set(123);
        component.customerId.set(1111);
        component.scannerReadyState.set(true);
        component.scannerSubscription = testSubscription;

        component.selectedScannerId = undefined;

        expect(component.currentScannerId()).toBeUndefined();
        expect(component.customerId()).not.toBeUndefined();
        expect(component.scannerReadyState()).toBeFalsy();
        expect(testSubscription.unsubscribe).toHaveBeenCalled();
        expect(sseService.topic).not.toHaveBeenCalled();
        expect(customerApiService.getCustomer).not.toHaveBeenCalled();
    });

    it('selectedScannerId switch to another scanner', () => {
        const testSubscription = {
            unsubscribe: vi.fn().mockName('Subscription.unsubscribe')
        } as any;
        sseService.topic.mockImplementation((_name, options?: {connectionStateCallback?: (connected: boolean) => void}) => {
            options?.connectionStateCallback?.(true);
            return EMPTY;
        });

        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);
        component.currentScannerId.set(123);
        component.customerId.set(1111);
        component.scannerReadyState.set(true);
        component.scannerSubscription = testSubscription;

        const newScannerId = 456;
        component.selectedScannerId = newScannerId;

        expect(component.currentScannerId()).toBe(newScannerId);
        expect(component.scannerReadyState()).toBeTruthy();
        expect(testSubscription.unsubscribe).toHaveBeenCalled();
        expect(sseService.topic).toHaveBeenCalledWith(
            'scanner-results', {argument: newScannerId, connectionStateCallback: expect.any(Function)}
        );
    });

    it('searchForCustomerId found valid customer', async () => {
        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);
        component.ticketNumber.set(123);

        const mockCustomer = {
            id: 133,
            lastname: 'Mustermann',
            firstname: 'Max',
            birthDate: dayjs().subtract(30, 'years').startOf('day').toDate(),
            gender: Gender.MALE,

            address: {
                street: 'Teststraße',
                houseNumber: '123A',
                door: '21',
                postalCode: 1020,
                city: 'Wien',
            },

            employer: 'test employer',
            income: 1000,

            validUntil: dayjs().add(3, 'months').startOf('day').toDate(),
            additionalPersons: []
        };
        customerApiService.getCustomer.mockReturnValue(of(mockCustomer));
        const notesResponse: CustomerNotesResponse = {
            items: [],
            totalCount: 0,
            currentPage: 1,
            totalPages: 0,
            pageSize: 5
        };
        customerNoteApiService.getNotesForCustomer.mockReturnValue(of(notesResponse));
        component.customerId.set(mockCustomer.id);
        distributionTicketApiService.getCurrentTicketForCustomer.mockReturnValue(of({
            ticketNumber: null
        }));

        component.searchForCustomerId();
        await fixture.whenStable();
        fixture.detectChanges();

        expect(component.customer()).toEqual(mockCustomer);
        expect(customerApiService.getCustomer).toHaveBeenCalledWith(mockCustomer.id, expect.anything());

        expect(component.customerState()).toBe(CustomerState.VALID);
        expect(component.customerStateText()).toBe('GÜLTIG');

        expect(component.ticketNumber()).toBeUndefined();
        expect(component.ticketNumberEdit()).toBe(false);
    });

    it('searchForCustomerId found valid customer with assigned ticket', async () => {
        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);
        component.ticketNumber.set(123);

        const mockCustomer = {
            id: 133,
            lastname: 'Mustermann',
            firstname: 'Max',
            birthDate: dayjs().subtract(30, 'years').startOf('day').toDate(),
            gender: Gender.MALE,

            address: {
                street: 'Teststraße',
                houseNumber: '123A',
                door: '21',
                postalCode: 1020,
                city: 'Wien',
            },

            employer: 'test employer',
            income: 1000,

            validUntil: dayjs().add(3, 'months').startOf('day').toDate(),
            additionalPersons: []
        };
        customerApiService.getCustomer.mockReturnValue(of(mockCustomer));
        const notesResponse: CustomerNotesResponse = {
            items: [],
            totalCount: 0,
            currentPage: 1,
            totalPages: 0,
            pageSize: 5
        };
        customerNoteApiService.getNotesForCustomer.mockReturnValue(of(notesResponse));
        component.customerId.set(mockCustomer.id);

        const testTicketNumber = 123;
        distributionTicketApiService.getCurrentTicketForCustomer.mockReturnValue(of({
            ticketNumber: testTicketNumber
        }));

        component.searchForCustomerId();
        await fixture.whenStable();
        fixture.detectChanges();

        expect(component.customer()).toEqual(mockCustomer);
        expect(customerApiService.getCustomer).toHaveBeenCalledWith(mockCustomer.id, expect.anything());

        expect(component.customerState()).toBe(CustomerState.VALID);
        expect(component.customerStateText()).toBe('GÜLTIG');

        expect(component.ticketNumber()).toBe(testTicketNumber);
        expect(component.ticketNumberEdit()).toBe(true);
    });

    it('searchForCustomerId found valid customer but expires soon', async () => {
        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);

        const mockCustomer = {
            id: 133,
            lastname: 'Mustermann',
            firstname: 'Max',
            birthDate: dayjs().subtract(30, 'years').startOf('day').toDate(),
            gender: Gender.MALE,

            address: {
                street: 'Teststraße',
                houseNumber: '123A',
                door: '21',
                postalCode: 1020,
                city: 'Wien',
            },

            employer: 'test employer',
            income: 1000,

            validUntil: dayjs().add(2, 'weeks').startOf('day').toDate()
        };
        customerApiService.getCustomer.mockReturnValue(of(mockCustomer));
        const notesResponse: CustomerNotesResponse = {
            items: [],
            totalCount: 0,
            currentPage: 1,
            totalPages: 0,
            pageSize: 5
        };
        customerNoteApiService.getNotesForCustomer.mockReturnValue(of(notesResponse));
        component.customerId.set(mockCustomer.id);
        distributionTicketApiService.getCurrentTicketForCustomer.mockReturnValue(of({
            ticketNumber: null
        }));

        component.searchForCustomerId();
        await fixture.whenStable();
        fixture.detectChanges();

        expect(component.customer()).toEqual(mockCustomer);
        expect(customerApiService.getCustomer).toHaveBeenCalledWith(mockCustomer.id, expect.anything());

        expect(component.customerState()).toBe(CustomerState.VALID_WARN);
        expect(component.customerStateText()).toBe('GÜLTIG - läuft bald ab');
    });

    it('searchForCustomerId found invalid customer', async () => {
        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);

        const mockCustomer = {
            id: 133,
            lastname: 'Mustermann',
            firstname: 'Max',
            birthDate: dayjs().subtract(30, 'years').startOf('day').toDate(),
            gender: Gender.MALE,

            address: {
                street: 'Teststraße',
                houseNumber: '123A',
                door: '21',
                postalCode: 1020,
                city: 'Wien',
            },

            employer: 'test employer',
            income: 1000,

            validUntil: dayjs().subtract(2, 'weeks').startOf('day').toDate()
        };
        customerApiService.getCustomer.mockReturnValue(of(mockCustomer));
        const notesResponse: CustomerNotesResponse = {
            items: [],
            totalCount: 0,
            currentPage: 1,
            totalPages: 0,
            pageSize: 5
        };
        customerNoteApiService.getNotesForCustomer.mockReturnValue(of(notesResponse));
        component.customerId.set(mockCustomer.id);
        distributionTicketApiService.getCurrentTicketForCustomer.mockReturnValue(of({
            ticketNumber: null
        }));

        component.searchForCustomerId();
        await fixture.whenStable();
        fixture.detectChanges();

        expect(component.customer()).toEqual(mockCustomer);
        expect(customerApiService.getCustomer).toHaveBeenCalledWith(mockCustomer.id, expect.anything());

        expect(component.customerState()).toBe(CustomerState.INVALID);
        expect(component.customerStateText()).toBe('UNGÜLTIG');
    });

    it('searchForCustomerId found locked customer', async () => {
        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);

        const mockCustomer = {
            id: 133,
            lastname: 'Mustermann',
            firstname: 'Max',
            birthDate: dayjs().subtract(30, 'years').startOf('day').toDate(),
            gender: Gender.MALE,

            address: {
                street: 'Teststraße',
                houseNumber: '123A',
                door: '21',
                postalCode: 1020,
                city: 'Wien',
            },

            employer: 'test employer',
            income: 1000,
            locked: true,

            validUntil: dayjs().subtract(2, 'weeks').startOf('day').toDate()
        };
        customerApiService.getCustomer.mockReturnValue(of(mockCustomer));
        const notesResponse: CustomerNotesResponse = {
            items: [],
            totalCount: 0,
            currentPage: 1,
            totalPages: 0,
            pageSize: 5
        };
        customerNoteApiService.getNotesForCustomer.mockReturnValue(of(notesResponse));
        component.customerId.set(mockCustomer.id);
        distributionTicketApiService.getCurrentTicketForCustomer.mockReturnValue(of({
            ticketNumber: null
        }));

        component.searchForCustomerId();
        await fixture.whenStable();
        fixture.detectChanges();

        expect(component.customer()).toEqual(mockCustomer);
        expect(customerApiService.getCustomer).toHaveBeenCalledWith(mockCustomer.id, expect.anything());

        expect(component.customerState()).toBe(CustomerState.LOCKED);
        expect(component.customerStateText()).toBe('GESPERRT');
    });

    it('searchForCustomerId customer not found shows toast', () => {
        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);

        customerApiService.getCustomer.mockReturnValue(throwError(() => ({ status: 404 })));
        const notesResponse: CustomerNotesResponse = {
            items: [],
            totalCount: 0,
            currentPage: 1,
            totalPages: 0,
            pageSize: 5
        };
        customerNoteApiService.getNotesForCustomer.mockReturnValue(of(notesResponse));
        const testCustomerId = 1234;
        component.customerId.set(testCustomerId);

        component.searchForCustomerId();

        expect(component.customer()).toBeUndefined();
        expect(component.customerState()).toBeUndefined();
        expect(component.customerNotes()).toEqual([]);
        expect(customerApiService.getCustomer).toHaveBeenCalledWith(testCustomerId, expect.anything());
        expect(toastr.warning).toHaveBeenCalledWith(`Kunde ${testCustomerId} nicht gefunden!`);
    });

    it('searchForCustomerId non-404 error shows error toast', () => {
        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);

        customerApiService.getCustomer.mockReturnValue(throwError(() => ({ status: 500 })));
        const testCustomerId = 1234;
        component.customerId.set(testCustomerId);

        component.searchForCustomerId();

        expect(customerApiService.getCustomer).toHaveBeenCalledWith(testCustomerId, expect.anything());
        expect(toastr.error).toHaveBeenCalledWith('Interner Serverfehler!', 'Fehler beim Laden des Kunden!');
    });

    it('searchForCustomerId found notes', async () => {
        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);

        const mockCustomer = {
            id: 133,
            lastname: 'Mustermann',
            firstname: 'Max',
            birthDate: dayjs().subtract(30, 'years').startOf('day').toDate(),
            gender: Gender.MALE,

            address: {
                street: 'Teststraße',
                houseNumber: '123A',
                door: '21',
                postalCode: 1020,
                city: 'Wien',
            },

            employer: 'test employer',
            income: 1000,

            validUntil: dayjs().add(3, 'months').startOf('day').toDate(),
            additionalPersons: []
        };
        customerApiService.getCustomer.mockReturnValue(of(mockCustomer));

        const mockNotesResponse: CustomerNotesResponse = {
            items: [
                {
                    id: 612,
                    author: 'author1',
                    timestamp: dayjs('2023-03-22T19:45:25.615477+01:00').toDate(),
                    note: 'note from author 2',
                    editable: true
                },
                {
                    id: 617,
                    author: 'author2',
                    timestamp: dayjs('2023-03-20T19:45:25.615477+01:00').toDate(),
                    note: 'note from author 1',
                    editable: false
                }
            ],
            totalCount: 0,
            currentPage: 1,
            totalPages: 0,
            pageSize: 5
        };
        customerNoteApiService.getNotesForCustomer.mockReturnValue(of(mockNotesResponse));
        distributionTicketApiService.getCurrentTicketForCustomer.mockReturnValue(of({
            ticketNumber: null
        }));

        component.customerId.set(mockCustomer.id);
        component.searchForCustomerId();
        await fixture.whenStable();
        fixture.detectChanges();

        expect(component.customerNotes()).toEqual(mockNotesResponse.items);
    });

    it('a slower earlier customer lookup does not overwrite a faster newer one', async () => {
        // Regression test: two searches can be in flight at once (typing then a scan, or two
        // scans back to back) - whichever HTTP response arrives first must not win just because
        // it happened to resolve after the other one.
        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);

        const notesResponse: CustomerNotesResponse = {
            items: [], totalCount: 0, currentPage: 1, totalPages: 0, pageSize: 5
        };
        customerNoteApiService.getNotesForCustomer.mockReturnValue(of(notesResponse));
        distributionTicketApiService.getCurrentTicketForCustomer.mockReturnValue(of({ ticketNumber: null }));

        const slowCustomer1 = new Subject<any>();
        const fastCustomer2 = {
            id: 2,
            gender: Gender.MALE,
            address: { street: 's', houseNumber: '1', postalCode: 1020, city: 'Wien' },
            validUntil: dayjs().add(3, 'months').toDate(),
            additionalPersons: []
        };
        customerApiService.getCustomer
            .mockReturnValueOnce(slowCustomer1)
            .mockReturnValueOnce(of(fastCustomer2));

        component.customerId.set(1);
        component.searchForCustomerId();

        component.customerId.set(2);
        component.searchForCustomerId();
        await fixture.whenStable();

        expect(component.customer()!.id).toBe(2);

        // The first search's response only arrives now - it must be ignored, not overwrite customer 2
        slowCustomer1.next({
            id: 1,
            gender: Gender.MALE,
            address: { street: 's', houseNumber: '1', postalCode: 1020, city: 'Wien' },
            validUntil: dayjs().add(3, 'months').toDate(),
            additionalPersons: []
        });
        slowCustomer1.complete();
        await fixture.whenStable();

        expect(component.customer()!.id).toBe(2);
    });

    it('reset customer', async () => {
        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);
        fixture.detectChanges();  // Populate ViewChildren from template

        const mockCustomer = {
            id: 133,
            lastname: 'Mustermann',
            firstname: 'Max',
            birthDate: dayjs().subtract(30, 'years').startOf('day').toDate(),
            gender: Gender.MALE,

            address: {
                street: 'Teststraße',
                houseNumber: '123A',
                door: '21',
                postalCode: 1020,
                city: 'Wien',
            },

            employer: 'test employer',
            income: 1000,

            validUntil: dayjs().add(3, 'months').startOf('day').toDate(),
            additionalPersons: []
        };
        component.processCustomer(mockCustomer);

        component.cancel();
        await fixture.whenStable();
        fixture.detectChanges();

        expect(component.customerId()).toBeUndefined();
        expect(component.customerState()).toBeUndefined();
        expect(component.customerStateText()).toBeNull();
        expect(component.customerNotes()).toBeDefined();
        expect(component.customerNotes()!.length).toBe(0);
    });

    it('assign customer', async () => {
        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);
        fixture.detectChanges();  // Populate ViewChildren from template

        const mockCustomer = {
            id: 133,
            lastname: 'Mustermann',
            firstname: 'Max',
            birthDate: dayjs().subtract(30, 'years').startOf('day').toDate(),
            gender: Gender.MALE,

            address: {
                street: 'Teststraße',
                houseNumber: '123A',
                door: '21',
                postalCode: 1020,
                city: 'Wien',
            },

            employer: 'test employer',
            income: 1000,

            validUntil: dayjs().add(3, 'months').startOf('day').toDate(),
            additionalPersons: []
        };
        component.processCustomer(mockCustomer);

        const ticketNumber = 55;
        component.ticketNumber.set(ticketNumber);

        distributionApiService.assignCustomer.mockReturnValue(of(undefined));

        component.assignCustomer();
        await fixture.whenStable();
        fixture.detectChanges();

        expect(distributionApiService.assignCustomer).toHaveBeenCalledWith(mockCustomer.id, ticketNumber);

        expect(component.customerId()).toBeUndefined();
        expect(component.customerState()).toBeUndefined();
        expect(component.customerStateText()).toBeNull();
        expect(component.customerNotes()).toBeDefined();
        expect(component.customerNotes()!.length).toBe(0);
        expect(component.ticketNumber()).toBeUndefined();

        expect(component.lastAcceptedCheckin()).toEqual({customerId: mockCustomer.id, ticketNumber});
        expect(toastr.success).toHaveBeenCalledWith(
            `Kunde Nr. ${mockCustomer.id} → Ticket ${ticketNumber} angenommen.`,
            undefined,
            {action: 'Rückgängig', durationMs: 8000}
        );
    });

    it('assign customer keeps the customer on screen and raises no uncaught error when the request fails', async () => {
        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);
        fixture.detectChanges();

        component.processCustomer({
            id: 133,
            lastname: 'Mustermann',
            firstname: 'Max',
            birthDate: dayjs().subtract(30, 'years').startOf('day').toDate(),
            gender: Gender.MALE,
            address: {street: 'Teststraße', houseNumber: '123A', door: '21', postalCode: 1020, city: 'Wien'},
            employer: 'test employer',
            income: 1000,
            validUntil: dayjs().add(3, 'months').startOf('day').toDate(),
            additionalPersons: []
        });
        component.ticketNumber.set(55);

        distributionApiService.assignCustomer.mockReturnValue(throwError(() => new HttpErrorResponse({status: 409})));

        component.assignCustomer();
        // RxJS rethrows an error nobody subscribed to on a timer - wait for it, so vitest would
        // report it as an unhandled error and fail the run
        await new Promise(resolve => setTimeout(resolve));

        expect(component.customer()).toBeDefined();
        expect(component.lastAcceptedCheckin()).toBeUndefined();
        // a taken ticket number is no reason to load the customer again
        expect(customerApiService.getCustomer).not.toHaveBeenCalled();
    });

    it('assign customer loads the customer again when the backend refuses it, so a lock set meanwhile shows', async () => {
        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);
        fixture.detectChanges();

        const customer = {
            id: 133,
            lastname: 'Mustermann',
            firstname: 'Max',
            birthDate: dayjs().subtract(30, 'years').startOf('day').toDate(),
            gender: Gender.MALE,
            address: {street: 'Teststraße', houseNumber: '123A', door: '21', postalCode: 1020, city: 'Wien'},
            employer: 'test employer',
            income: 1000,
            validUntil: dayjs().add(3, 'months').startOf('day').toDate(),
            additionalPersons: []
        };
        component.processCustomer(customer);
        component.ticketNumber.set(55);

        distributionApiService.assignCustomer.mockReturnValue(throwError(() => new HttpErrorResponse({status: 400})));
        customerApiService.getCustomer.mockReturnValue(of({...customer, locked: true}));
        customerNoteApiService.getNotesForCustomer.mockReturnValue(
            of({items: [], totalCount: 0, currentPage: 1, totalPages: 0, pageSize: 5}));
        distributionTicketApiService.getCurrentTicketForCustomer.mockReturnValue(of({ticketNumber: null}));

        component.assignCustomer();
        await fixture.whenStable();

        expect(customerApiService.getCustomer).toHaveBeenCalledWith(133, expect.anything());
        expect(component.customerState()).toBe(CustomerState.LOCKED);
        expect(component.lastAcceptedCheckin()).toBeUndefined();
    });

    it('undo action from the confirmation toast deletes the ticket again', async () => {
        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);
        fixture.detectChanges();

        const mockCustomer = {
            id: 133,
            lastname: 'Mustermann',
            firstname: 'Max',
            birthDate: dayjs().subtract(30, 'years').startOf('day').toDate(),
            gender: Gender.MALE,
            address: {
                street: 'Teststraße',
                houseNumber: '123A',
                door: '21',
                postalCode: 1020,
                city: 'Wien',
            },
            employer: 'test employer',
            income: 1000,
            validUntil: dayjs().add(3, 'months').startOf('day').toDate(),
            additionalPersons: []
        };
        component.processCustomer(mockCustomer);
        component.ticketNumber.set(55);
        distributionApiService.assignCustomer.mockReturnValue(of(undefined));
        distributionTicketApiService.deleteCurrentTicketOfCustomer.mockReturnValue(of(undefined));

        component.assignCustomer();
        await fixture.whenStable();

        snackBarOnAction.next();

        expect(distributionTicketApiService.deleteCurrentTicketOfCustomer).toHaveBeenCalledWith(mockCustomer.id);
        expect(component.lastAcceptedCheckin()).toBeUndefined();
        expect(toastr.success).toHaveBeenCalledWith('Ticket 55 von Kunde Nr. 133 wurde rückgängig gemacht.');
    });

    it('undoLastCheckin does nothing without a prior check-in', () => {
        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);

        component.undoLastCheckin();

        expect(distributionTicketApiService.deleteCurrentTicketOfCustomer).not.toHaveBeenCalled();
    });

    it('undoLastCheckin from the persistent line deletes the ticket again', () => {
        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);
        component.lastAcceptedCheckin.set({customerId: 133, ticketNumber: 55});
        distributionTicketApiService.deleteCurrentTicketOfCustomer.mockReturnValue(of(undefined));

        component.undoLastCheckin();

        expect(distributionTicketApiService.deleteCurrentTicketOfCustomer).toHaveBeenCalledWith(133);
        expect(component.lastAcceptedCheckin()).toBeUndefined();
        expect(toastr.success).toHaveBeenCalledWith('Ticket 55 von Kunde Nr. 133 wurde rückgängig gemacht.');
    });

    it('hands out a goodwill package from the dialog and shows it as the last check-in', () => {
        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);
        distributionApiService.assignGoodwillTicket.mockReturnValue(of(undefined));

        component.openGoodwillTicketDialog();
        const request = {ticketNumber: 12, personCount: 3, infantCount: 1, firstname: 'Max', lastname: 'Muster', birthDate: '1990-05-01'};
        dialogAfterClosed.next(request);

        expect(dialog.open).toHaveBeenCalledWith(GoodwillTicketDialogComponent);
        expect(distributionApiService.assignGoodwillTicket).toHaveBeenCalledWith(request);
        expect(component.lastAcceptedCheckin()).toEqual({ticketNumber: 12});
        expect(toastr.success).toHaveBeenCalledWith(
            'Kulanzpaket → Ticket 12 ausgegeben.', undefined, {action: 'Rückgängig', durationMs: 8000});
    });

    it('a cancelled goodwill dialog hands out nothing', () => {
        const fixture = TestBed.createComponent(CheckinComponent);
        fixture.componentInstance.customerNotes.set([]);

        fixture.componentInstance.openGoodwillTicketDialog();
        dialogAfterClosed.next(undefined);

        expect(distributionApiService.assignGoodwillTicket).not.toHaveBeenCalled();
    });

    it('undoLastCheckin takes back a goodwill package by its ticket number', () => {
        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);
        component.lastAcceptedCheckin.set({ticketNumber: 12});
        distributionApiService.deleteGoodwillTicket.mockReturnValue(of(undefined));

        component.undoLastCheckin();

        expect(distributionApiService.deleteGoodwillTicket).toHaveBeenCalledWith(12);
        expect(distributionTicketApiService.deleteCurrentTicketOfCustomer).not.toHaveBeenCalled();
        expect(component.lastAcceptedCheckin()).toBeUndefined();
        expect(toastr.success).toHaveBeenCalledWith('Kulanzpaket mit Ticket 12 wurde rückgängig gemacht.');
    });

    // A double click or a held Enter key used to send a burst of deletes (issue #3873).
    it('deleteTicket and undoLastCheckin send no second request while one is pending', () => {
        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);
        component.customer.set(<CustomerData>{id: 133});
        component.lastAcceptedCheckin.set({customerId: 134, ticketNumber: 55});
        const pending = new Subject<void>();
        distributionTicketApiService.deleteCurrentTicketOfCustomer.mockReturnValue(pending);

        component.deleteTicket();
        component.deleteTicket();
        component.undoLastCheckin();

        expect(distributionTicketApiService.deleteCurrentTicketOfCustomer).toHaveBeenCalledTimes(1);
        expect(component.deletingTicket()).toBe(true);

        pending.next();
        pending.complete();

        expect(component.deletingTicket()).toBe(false);
        distributionTicketApiService.deleteCurrentTicketOfCustomer.mockReturnValue(of(undefined));
        component.undoLastCheckin();
        expect(distributionTicketApiService.deleteCurrentTicketOfCustomer).toHaveBeenCalledTimes(2);
    });

    it('householdSize counts the main person plus additional persons', () => {
        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);

        component.processCustomer({
            id: 133,
            gender: Gender.MALE,
            address: {street: 's', houseNumber: '1', postalCode: 1020, city: 'Wien'},
            validUntil: dayjs().add(3, 'months').toDate(),
            additionalPersons: [{} as any, {} as any]
        });

        expect(component.householdSize()).toBe(3);
    });

    it('householdSize and infantCount skip persons excluded from the household', () => {
        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);

        component.processCustomer({
            id: 133,
            gender: Gender.MALE,
            address: {street: 's', houseNumber: '1', postalCode: 1020, city: 'Wien'},
            validUntil: dayjs().add(3, 'months').toDate(),
            additionalPersons: [
                {birthDate: dayjs().subtract(1, 'year').toDate(), excludeFromHousehold: false} as any,
                {birthDate: dayjs().subtract(2, 'year').toDate(), excludeFromHousehold: true} as any,
                {birthDate: dayjs().subtract(30, 'year').toDate(), excludeFromHousehold: true} as any
            ]
        });

        expect(component.householdSize()).toBe(2);
        expect(component.infantCount()).toBe(1);
    });

    it('infantCount does not count a person with no birthdate', () => {
        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);

        component.processCustomer({
            id: 133,
            gender: Gender.MALE,
            address: {street: 's', houseNumber: '1', postalCode: 1020, city: 'Wien'},
            validUntil: dayjs().add(3, 'months').toDate(),
            additionalPersons: [
                {birthDate: undefined, excludeFromHousehold: false} as any
            ]
        });

        expect(component.infantCount()).toBe(0);
    });

    it('customerStateDatePrefix distinguishes an expired from a running validity', () => {
        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);

        component.processCustomer({
            id: 133,
            gender: Gender.MALE,
            address: {street: 's', houseNumber: '1', postalCode: 1020, city: 'Wien'},
            validUntil: dayjs().subtract(2, 'weeks').toDate()
        });
        expect(component.customerStateDatePrefix()).toBe('seit');

        component.processCustomer({
            id: 133,
            gender: Gender.MALE,
            address: {street: 's', houseNumber: '1', postalCode: 1020, city: 'Wien'},
            validUntil: dayjs().add(3, 'months').toDate()
        });
        expect(component.customerStateDatePrefix()).toBe('bis');

        component.processCustomer({
            id: 133,
            gender: Gender.MALE,
            address: {street: 's', houseNumber: '1', postalCode: 1020, city: 'Wien'},
            locked: true,
            validUntil: dayjs().add(3, 'months').toDate()
        });
        expect(component.customerStateDatePrefix()).toBeNull();
    });

    it('assign customer ignored without proper value', async () => {
        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);

        const mockCustomer = {
            id: 133,
            lastname: 'Mustermann',
            firstname: 'Max',
            birthDate: dayjs().subtract(30, 'years').startOf('day').toDate(),
            gender: Gender.MALE,

            address: {
                street: 'Teststraße',
                houseNumber: '123A',
                door: '21',
                postalCode: 1020,
                city: 'Wien',
            },

            employer: 'test employer',
            income: 1000,

            validUntil: dayjs().add(3, 'months').startOf('day').toDate(),
            additionalPersons: []
        };
        component.processCustomer(mockCustomer);

        component.ticketNumber.set(undefined);

        component.assignCustomer();
        await fixture.whenStable();
        fixture.detectChanges();

        expect(distributionApiService.assignCustomer).not.toHaveBeenCalled();
    });

    it('delete ticket successful', async () => {
        const fixture = TestBed.createComponent(CheckinComponent);
        const component = fixture.componentInstance;
        component.customerNotes.set([]);

        const mockCustomer = {
            id: 133,
            lastname: 'Mustermann',
            firstname: 'Max',
            birthDate: dayjs().subtract(30, 'years').startOf('day').toDate(),
            gender: Gender.MALE,

            address: {
                street: 'Teststraße',
                houseNumber: '123A',
                door: '21',
                postalCode: 1020,
                city: 'Wien',
            },

            employer: 'test employer',
            income: 1000,

            validUntil: dayjs().add(3, 'months').startOf('day').toDate(),
            additionalPersons: []
        };
        component.processCustomer(mockCustomer);
        distributionTicketApiService.deleteCurrentTicketOfCustomer.mockImplementation((id) =>
            id === mockCustomer.id ? of(undefined) : of(undefined)
        );

        component.deleteTicket();
        await fixture.whenStable();
        fixture.detectChanges();

        expect(distributionTicketApiService.deleteCurrentTicketOfCustomer).toHaveBeenCalledWith(mockCustomer.id);
        expect(component.ticketNumber()).toBeUndefined();
        expect(component.ticketNumberEdit()).toBeUndefined();
        expect(toastr.success).toHaveBeenCalledWith('Ticket-Nummer gelöscht!');
    });

});

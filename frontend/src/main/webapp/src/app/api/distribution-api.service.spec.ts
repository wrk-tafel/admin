import {HttpTestingController, provideHttpClientTesting} from '@angular/common/http/testing';
import {TestBed} from '@angular/core/testing';
import {
  AssignCustomerRequest,
  DistributionApiService,
  DistributionItem,
  SaveDistributionNotesRequest,
  SaveDistributionStatisticRequest
} from './distribution-api.service';
import {provideHttpClient, withXhr} from '@angular/common/http';

describe('DistributionApiService', () => {
  let httpMock: HttpTestingController;
  let apiService: DistributionApiService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withXhr()),
        provideHttpClientTesting()
      ]
    });

    httpMock = TestBed.inject(HttpTestingController);
    apiService = TestBed.inject(DistributionApiService);
  });

  it('get distributions', () => {
    apiService.getDistributions().subscribe();

    const req = httpMock.expectOne({method: 'GET', url: '/distributions'});
    req.flush(null);
    httpMock.verify();
  });

  it('create new distribution', () => {
    const testResponse: DistributionItem = {
      id: 123,
      startedAt: new Date()
    };

    apiService.createNewDistribution().subscribe();

    const req = httpMock.expectOne({method: 'POST', url: '/distributions/new'});
    req.flush(testResponse);
    httpMock.verify();
  });

  it('close distribution', () => {
    const forceClose = true;
    apiService.closeDistribution(forceClose).subscribe();

    const req = httpMock.expectOne({method: 'POST', url: '/distributions/close?forceClose=true'});
    req.flush(null);
    httpMock.verify();
  });

  it('assign customer', () => {
    const requestBody: AssignCustomerRequest = {customerId: 1, ticketNumber: 100};
    apiService.assignCustomer(requestBody.customerId, requestBody.ticketNumber).subscribe();

    const req = httpMock.expectOne({method: 'POST', url: '/distributions/households'});
    req.flush(null);
    httpMock.verify();

    // the customer id is sent as the backend's household id
    expect(req.request.body).toEqual({householdId: requestBody.customerId, ticketNumber: requestBody.ticketNumber});
  });

  it('assign goodwill ticket', () => {
    let result: unknown;
    apiService.assignGoodwillTicket({
      personCount: 3, infantCount: 1, firstname: 'Max', lastname: 'Muster', birthDate: '1990-05-01'
    }).subscribe(r => result = r);

    const req = httpMock.expectOne({method: 'POST', url: '/distributions/goodwill-tickets'});
    req.flush({id: 42});
    httpMock.verify();

    expect(req.request.body).toEqual({
      personCount: 3, infantCount: 1, firstname: 'Max', lastname: 'Muster', birthDate: '1990-05-01'
    });
    expect(result).toEqual({id: 42});
  });

  it('get goodwill recipient history sends the name in the body', () => {
    const response = {items: []};
    let result: unknown;
    apiService.getGoodwillRecipientHistory({firstname: 'Max', lastname: 'Muster', birthDate: '1990-05-01'})
      .subscribe(r => result = r);

    const req = httpMock.expectOne({method: 'POST', url: '/distributions/goodwill-tickets/recipient-history'});
    req.flush(response);
    httpMock.verify();

    expect(req.request.body).toEqual({firstname: 'Max', lastname: 'Muster', birthDate: '1990-05-01'});
    expect(result).toEqual(response);
  });

  it('search goodwill packages sends the term in the body', () => {
    apiService.searchGoodwillPackages({searchInput: 'Muster', page: 2, pageSize: 25}).subscribe();

    const req = httpMock.expectOne({method: 'POST', url: '/distributions/goodwill-tickets/search'});
    req.flush({items: [], totalCount: 0, currentPage: 2, totalPages: 0, pageSize: 25});
    httpMock.verify();

    expect(req.request.body).toEqual({searchInput: 'Muster', page: 2, pageSize: 25});
  });

  it('generate goodwill privacy notice', () => {
    apiService.generateGoodwillPrivacyNotice().subscribe();

    const req = httpMock.expectOne({method: 'GET', url: '/distributions/goodwill-tickets/privacy-notice'});
    req.flush(null);
    httpMock.verify();
  });

  it('delete goodwill ticket', () => {
    apiService.deleteGoodwillTicket(7).subscribe();

    const req = httpMock.expectOne({method: 'DELETE', url: '/distributions/goodwill-tickets/7'});
    req.flush(null);
    httpMock.verify();
  });

  it('save statistics', () => {
    const requestBody: SaveDistributionStatisticRequest = {employeeCount: 100, selectedShelterIds: [1, 2, 3]};
    apiService.saveStatistic(requestBody.employeeCount, requestBody.selectedShelterIds).subscribe();

    const req = httpMock.expectOne({method: 'POST', url: '/distributions/statistics'});
    req.flush(null);
    httpMock.verify();

    expect(req.request.body).toEqual(requestBody);
  });

  it('save notes', () => {
    const requestBody: SaveDistributionNotesRequest = {notes: 'test notes'};
    apiService.saveNotes(requestBody.notes).subscribe();

    const req = httpMock.expectOne({method: 'POST', url: '/distributions/notes'});
    req.flush(null);
    httpMock.verify();

    expect(req.request.body).toEqual(requestBody);
  });

  it('download customer list', () => {
    apiService.downloadCustomerList().subscribe();

    const req = httpMock.expectOne({method: 'GET', url: '/distributions/households/generate-pdf'});
    req.flush(null);
    httpMock.verify();
  });

  it('send emails for distribution', () => {
    const distributionId = 123;
    apiService.sendMails(distributionId).subscribe();

    const req = httpMock.expectOne({method: 'POST', url: `/distributions/${distributionId}/send-mails`});
    req.flush(null);
    httpMock.verify();
  });

});

import dayjs from 'dayjs';
import {PHONE_VIEWPORT, TABLET_VIEWPORT} from '../support/viewports';
import {MAIN_CONTENT} from '../support/accessibility';
import {Gender} from '../support/commands';

const AUSTRIA = {id: 165, name: 'Österreich'};

describe('CheckIn', () => {

  beforeEach(() => {
    cy.loginDefault();
    cy.createDistribution();
    cy.visit('/anmeldung/annahme');
  });

  afterEach(() => {
    cy.closeDistribution();
  });

  it('customer added, counted on dashboard and deleted again', () => {
    searchCustomer(100);
    cy.byTestId('customerDetailPanel').should('be.visible');

    assignTicket(10);
    assertFormReset();

    assertDashboardCustomerCount(1);

    cy.visit('/anmeldung/annahme');
    searchCustomer(100);

    cy.byTestId('ticketNumberInput').should('have.value', '10');
    cy.byTestId('deleteTicketButton').click();

    cy.get('.toast-message').should('be.visible').should('contain.text', 'Ticket-Nummer gelöscht!');

    assertDashboardCustomerCount(0);
  });

  it('persons of the household counted on the dashboard, excluded persons left out', () => {
    // household 101: main person + 3 additional persons, one of them excluded ("Nicht im selben Haushalt")
    searchCustomer(101);
    cy.byTestId('customerDetailPanel').should('be.visible');

    assignTicket(10);
    assertFormReset();

    assertDashboardCustomerCount(1);
    assertDashboardPersonCount(3);

    cy.visit('/anmeldung/annahme');
    searchCustomer(101);
    cy.byTestId('deleteTicketButton').click();
    cy.get('.toast-message').should('be.visible').should('contain.text', 'Ticket-Nummer gelöscht!');

    assertDashboardPersonCount(0);
  });

  it('customer added and ticket updated', () => {
    searchCustomer(100);
    cy.byTestId('customerDetailPanel').should('be.visible');

    assignTicket(10);
    assertFormReset();

    // recheck ticket
    searchCustomer(100);
    cy.byTestId('ticketNumberInput').should('have.value', '10');

    // update ticket
    cy.byTestId('ticketNumberInput').clear();
    assignTicket(20);
    assertFormReset();

    // verify updated ticket
    searchCustomer(100);
    cy.byTestId('ticketNumberInput').should('have.value', '20');
  });

  it('ticket deleted and customer has no ticket afterwards', () => {
    searchCustomer(100);

    assignTicket(10);
    assertFormReset();

    // delete ticket
    searchCustomer(100);
    cy.byTestId('ticketNumberInput').should('have.value', '10');
    cy.byTestId('deleteTicketButton').click();
    // The delete button is gone once the response has been handled - and that handler is also what
    // moves the focus to the ticket field. Waiting for it here keeps that focus jump from landing
    // in the middle of the next search's typing (see clearCustomerId).
    cy.byTestId('deleteTicketButton').should('not.exist');

    // verify ticket is empty
    searchCustomer(100);
    cy.byTestId('ticketNumberInput').should('have.value', '');
  });

  // A double click used to send a burst of deletes that answered with 400s and 500s (issue #3873).
  it('double click on the delete button deletes the ticket with a single request', () => {
    searchCustomer(100);

    assignTicket(10);
    assertFormReset();

    searchCustomer(100);
    cy.byTestId('ticketNumberInput').should('have.value', '10');
    cy.intercept('DELETE', '/api/households/100/ticket').as('deleteTicket');
    cy.byTestId('deleteTicketButton').dblclick();

    cy.wait('@deleteTicket').its('response.statusCode').should('eq', 204);
    cy.get('.toast-message').should('be.visible').should('contain.text', 'Ticket-Nummer gelöscht!');
    cy.byTestId('deleteTicketButton').should('not.exist');
    cy.get('@deleteTicket.all').should('have.length', 1);
  });

  it('customer added, counted on dashboard and deleted again on phone', () => {
    // Below md: (768px) everything stacks into a single column (form rows, detail
    // panel, address/ticket rows) - verify the full flow still works stacked.
    cy.viewport(PHONE_VIEWPORT);

    searchCustomer(100);
    cy.byTestId('customerDetailPanel').should('be.visible');

    assignTicket(10);
    assertFormReset();

    assertDashboardCustomerCount(1);

    cy.visit('/anmeldung/annahme');
    searchCustomer(100);

    cy.byTestId('ticketNumberInput').should('have.value', '10');
    cy.byTestId('deleteTicketButton').click();

    cy.get('.toast-message').should('be.visible').should('contain.text', 'Ticket-Nummer gelöscht!');

    assertDashboardCustomerCount(0);
  });

  it('scanner status badge turns AKTIV once the selected scanner\'s SSE stream actually connects', () => {
    cy.request({method: 'POST', url: '/api/scanners/register'}).then((response) => {
      const scannerId: number = response.body.scannerId;

      // Trimmed, not have.text - the badge's interpolation sits on its own template line, so the
      // rendered text node carries surrounding whitespace. contain.text isn't safe here either:
      // 'AKTIV' is a substring of 'INAKTIV', so it wouldn't actually distinguish the two states.
      cy.byTestId('state-camera').should(($el) => {
        expect($el.text().trim()).to.equal('INAKTIV');
      });

      cy.byTestId('scannerIdInput').click();
      cy.get('mat-option').contains(`Nr. ${scannerId}`).click();

      cy.byTestId('state-camera').should(($el) => {
        expect($el.text().trim()).to.equal('AKTIV');
      });
    });
  });

  it('stacks the header on phone: scanner toolbar above the customer-number input, button beside it', () => {
    cy.viewport(PHONE_VIEWPORT);
    cy.visit('/anmeldung/annahme');

    // scanner toolbar renders above the customer-number row
    cy.byTestId('scannerToolbar').then(($toolbar) => {
      cy.byTestId('customerIdInput').then(($input) => {
        expect($toolbar[0].getBoundingClientRect().bottom).to.be.at.most($input[0].getBoundingClientRect().top);
      });
    });
    // the Anzeigen button sits beside the input, not below it
    cy.byTestId('customerIdInput').then(($input) => {
      cy.byTestId('showCustomerButton').then(($button) => {
        const inputRect = $input[0].getBoundingClientRect();
        const buttonRect = $button[0].getBoundingClientRect();
        expect(buttonRect.left).to.be.at.least(inputRect.right);
        expect(buttonRect.top).to.be.below(inputRect.bottom);
      });
    });
  });

  it('customer accepted with desktop-style form grid at tablet breakpoint', () => {
    // At 768px the sidenav is still in mobile ("over") mode, but the page's own md: content
    // grid (form rows, detail panel columns, address rows) already switches to its desktop
    // arrangement - verify that combination renders and one flow still works.
    cy.viewport(TABLET_VIEWPORT);

    searchCustomer(100);
    cy.byTestId('customerDetailPanel').should('be.visible');

    assignTicket(10);
    assertFormReset();

    assertDashboardCustomerCount(1);
  });

  it('shows the full-width verdict banner with the decisive validity date', () => {
    cy.createDummyCustomer().then((response) => {
      const customer = response.body.data;

      searchCustomer(customer.id!);

      cy.byTestId('verdictBanner').should('be.visible').should('contain.text', 'GÜLTIG');
      cy.byTestId('verdictDateDetail')
        .should('contain.text', 'bis')
        .should('contain.text', dayjs(customer.validUntil).format('DD.MM.YYYY'));
      cy.byTestId('verdictLockReason').should('not.exist');
    });
  });

  it('shows the lock reason inside the verdict banner for a locked household', () => {
    cy.getAnyRandomNumber().then(randomNumber => {
      const lockReason = 'Testgrund-' + randomNumber;

      cy.createCustomer({
        firstname: 'firstname-' + randomNumber,
        lastname: 'lastname-' + randomNumber,
        birthDate: dayjs().subtract(25, 'year').toDate(),
        gender: Gender.MALE,
        country: AUSTRIA,
        validUntil: dayjs().add(1, 'year').toDate(),
        locked: true,
        lockReason,
        address: {
          street: 'street-' + randomNumber,
          houseNumber: '1A',
          city: 'city-' + randomNumber,
          postalCode: 1234
        }
      }).then((response) => {
        searchCustomer(response.body.data.id!);

        cy.byTestId('verdictBanner').should('contain.text', 'GESPERRT');
        cy.byTestId('verdictLockReason').should('be.visible').should('contain.text', lockReason);
        cy.byTestId('assignCustomerButton').should('be.disabled');
      });
    });
  });

  it('refuses a ticket for a customer locked after the screen loaded it, and then shows the lock', () => {
    cy.getAnyRandomNumber().then(randomNumber => {
      cy.createCustomer({
        firstname: 'firstname-' + randomNumber,
        lastname: 'lastname-' + randomNumber,
        birthDate: dayjs().subtract(25, 'year').toDate(),
        gender: Gender.MALE,
        country: AUSTRIA,
        validUntil: dayjs().add(1, 'year').toDate(),
        address: {
          street: 'street-' + randomNumber,
          houseNumber: '1A',
          city: 'city-' + randomNumber,
          postalCode: 1234
        }
      }).then((response) => {
        const customerId = response.body.data.id!;
        searchCustomer(customerId);
        cy.byTestId('verdictBanner').should('contain.text', 'GÜLTIG');

        // a colleague locks the customer while this screen still shows it as valid
        cy.request('POST', `/api/households/${customerId}/lock`, {lockReason: 'Gesperrt im Hintergrund', lockReasonType: 'OTHER'});

        assignTicket(31);

        cy.get('.toast-message').should('be.visible').and('contain.text', 'ist gesperrt und kann kein Ticket erhalten');
        cy.byTestId('verdictBanner').should('contain.text', 'GESPERRT');
        cy.byTestId('verdictLockReason').should('contain.text', 'Gesperrt im Hintergrund');
        cy.request('GET', `/api/households/${customerId}/ticket`).then(ticket => expect(ticket.body.ticketNumber).to.not.exist);
      });
    });
  });

  it('shows household size and infants under 3 as big stat chips', () => {
    cy.getAnyRandomNumber().then(randomNumber => {
      cy.createCustomer({
        firstname: 'firstname-' + randomNumber,
        lastname: 'lastname-' + randomNumber,
        birthDate: dayjs().subtract(25, 'year').toDate(),
        gender: Gender.MALE,
        country: AUSTRIA,
        validUntil: dayjs().add(1, 'year').toDate(),
        address: {
          street: 'street-' + randomNumber,
          houseNumber: '1A',
          city: 'city-' + randomNumber,
          postalCode: 1234
        },
        additionalPersons: [
          {
            id: 0,
            key: 0,
            firstname: 'infant-firstname-' + randomNumber,
            lastname: 'infant-lastname-' + randomNumber,
            birthDate: dayjs().subtract(1, 'year').toDate(),
            gender: Gender.FEMALE,
            country: AUSTRIA,
            excludeFromHousehold: false,
            receivesFamilyAllowance: false
          },
          {
            id: 0,
            key: 0,
            firstname: 'child-firstname-' + randomNumber,
            lastname: 'child-lastname-' + randomNumber,
            birthDate: dayjs().subtract(10, 'year').toDate(),
            gender: Gender.MALE,
            country: AUSTRIA,
            excludeFromHousehold: false,
            receivesFamilyAllowance: false
          },
          {
            id: 0,
            key: 0,
            firstname: 'excluded-firstname-' + randomNumber,
            lastname: 'excluded-lastname-' + randomNumber,
            birthDate: dayjs().subtract(30, 'year').toDate(),
            gender: Gender.FEMALE,
            country: AUSTRIA,
            excludeFromHousehold: true,
            receivesFamilyAllowance: false
          }
        ]
      }).then((response) => {
        searchCustomer(response.body.data.id!);

        // the excluded person is listed and marked, but doesn't count towards the household size
        cy.byTestId('householdSizeChip').should('contain.text', '3');
        cy.byTestId('infantCountChip').should('contain.text', '1');

        // identity header and the compact persons list render right away - no tab to open
        cy.byTestId('addressText').should('contain.text', 'street-' + randomNumber);
        cy.byTestId('mainPersonBirthDateAgeText').should('be.visible');
        cy.byTestId('personsPanel')
          .should('contain.text', 'infant-lastname-' + randomNumber)
          .should('contain.text', 'child-lastname-' + randomNumber)
          .should('contain.text', 'excluded-lastname-' + randomNumber);
        cy.byTestId('personsPanel').find('[testid$="-excludeFromHouseholdText"]')
          .should('have.length', 1)
          .should('be.visible').should('contain.text', 'Nicht im selben Haushalt');
      });
    });
  });

  it('shows a warning chip when no signed privacy notice is on file', () => {
    cy.createDummyCustomer().then((response) => {
      searchCustomer(response.body.data.id!);

      cy.byTestId('missingPrivacyNoticeChip').should('be.visible')
        .should('contain.text', 'Datenschutzerklärung fehlt');
    });
  });

  it('hides the missing-privacy-notice chip once a signed privacy notice has been uploaded', () => {
    cy.createDummyCustomer().then((response) => {
      const customerId = response.body.data.id!;

      cy.visit('/kunden/detail/' + customerId);
      cy.byTestId('documents-tab-label').click();
      cy.byTestId('documentTypeInput').click();
      cy.byTestId('documentTypeInput-option-PRIVACY_NOTICE').click();
      cy.byTestId('documentFileInput').selectFile('cypress/fixtures/documents/test-document.pdf', {force: true});
      cy.byTestId('okButton').click();
      cy.byTestId('document-0-typeText').should('be.visible');

      cy.visit('/anmeldung/annahme');
      searchCustomer(customerId);

      cy.byTestId('missingPrivacyNoticeChip').should('not.exist');
    });
  });

  it('undo the last check-in from the confirmation toast', () => {
    searchCustomer(100);
    assignTicket(10);
    assertFormReset();

    cy.get('.toast-message').should('be.visible').should('contain.text', 'Ticket 10 angenommen');
    cy.byTestId('toast-action-button').should('contain.text', 'Rückgängig').click();

    cy.get('.toast-message').should('be.visible').should('contain.text', 'wurde rückgängig gemacht');
    assertDashboardCustomerCount(0);
  });

  it('undo the last check-in from the persistent "zuletzt angenommen" line', () => {
    searchCustomer(100);
    assignTicket(10);
    assertFormReset();

    cy.byTestId('lastAcceptedCheckin').should('be.visible').should('contain.text', 'Ticket 10');
    cy.byTestId('undoLastCheckinButton').click();

    cy.get('.toast-message').should('be.visible').should('contain.text', 'wurde rückgängig gemacht');
    assertDashboardCustomerCount(0);
  });

  it('goodwill package handed out without a customer number, counted on the dashboard and undone again', () => {
    cy.byTestId('goodwillTicketButton').click();
    cy.byTestId('goodwill-ticket-dialog').should('be.visible');
    cy.checkDialogAccessibility();

    cy.byTestId('goodwillTicketNumberInput').type('20');
    cy.byTestId('goodwillPersonCountInput').clear().type('3');
    // without a name there is nothing to recognise the person by next time
    cy.byTestId('okButton').should('be.disabled');
    cy.byTestId('goodwillFirstnameInput').type('Erika');
    cy.byTestId('goodwillLastnameInput').type(`Kulanz${Date.now()}`);
    cy.byTestId('goodwillBirthDateInput').type('03.02.1980');
    cy.byTestId('goodwillHistoryNone').should('be.visible');
    cy.byTestId('goodwillInfantCountInput').clear().type('4');
    cy.byTestId('goodwillTooManyInfantsHint').should('be.visible');
    cy.byTestId('okButton').should('be.disabled');
    cy.byTestId('goodwillInfantCountInput').clear().type('1');
    cy.byTestId('okButton').click();

    cy.get('.toast-message').should('be.visible').should('contain.text', 'Kulanzpaket → Ticket 20 ausgegeben.');
    cy.byTestId('lastAcceptedCheckin').should('be.visible').should('contain.text', 'Kulanzpaket → Ticket 20');

    // the ticket number is taken now - a customer can't get it as well
    searchCustomer(100);
    assignTicket(20);
    cy.get('.toast-message').should('be.visible').should('contain.text', 'Ticketnummer 20 bereits vergeben!');
    cy.byTestId('cancelButton').click();

    // nor can another goodwill package: the dialog stays open and says so at the field
    cy.byTestId('goodwillTicketButton').click();
    cy.byTestId('goodwillFirstnameInput').type('Otto');
    cy.byTestId('goodwillLastnameInput').type(`Kulanz${Date.now()}`);
    cy.byTestId('goodwillBirthDateInput').type('05.06.1975');
    cy.byTestId('goodwillTicketNumberInput').type('20');
    cy.byTestId('okButton').click();
    cy.byTestId('goodwillTicketNumberError').should('be.visible').should('contain.text', 'Ticketnummer 20 bereits vergeben!');
    cy.byTestId('goodwillTicketNumberInput').should('have.attr', 'aria-invalid', 'true');
    cy.byTestId('goodwillFirstnameInput').should('have.value', 'Otto');
    cy.byTestId('okButton').should('be.disabled');
    cy.checkDialogAccessibility();
    cy.byTestId('goodwillTicketNumberInput').clear().type('23');
    cy.byTestId('goodwillTicketNumberError').should('not.exist');
    cy.byTestId('okButton').should('be.enabled');
    cy.byTestId('cancelButton').click();

    cy.byTestId('undoLastCheckinButton').click();
    cy.get('.toast-message').should('be.visible').should('contain.text', 'Kulanzpaket mit Ticket 20 wurde rückgängig gemacht.');
    assertDashboardCustomerCount(0);
  });

  it('goodwill package counts as a ticket with its persons on the dashboard', () => {
    cy.byTestId('goodwillTicketButton').click();
    cy.byTestId('goodwillFirstnameInput').type('Max');
    cy.byTestId('goodwillLastnameInput').type(`Kulanz${Date.now()}`);
    cy.byTestId('goodwillBirthDateInput').type('03.02.1980');
    cy.byTestId('goodwillTicketNumberInput').type('21');
    cy.byTestId('goodwillPersonCountInput').clear().type('3');
    cy.byTestId('okButton').click();
    cy.get('.toast-message').should('be.visible').should('contain.text', 'Kulanzpaket → Ticket 21 ausgegeben.');

    assertDashboardCustomerCount(1);
    assertDashboardPersonCount(3);
  });

  it('goodwill package dialog points out a registered customer who may be the same person', () => {
    cy.createDummyCustomer().then((response) => {
      const customer = response.body.data;
      cy.visit('/anmeldung/annahme');
      cy.byTestId('goodwillTicketButton').click();
      // a typo in the first name
      cy.byTestId('goodwillFirstnameInput').type(customer.firstname!.slice(0, -1));
      cy.byTestId('goodwillLastnameInput').type(customer.lastname!);
      cy.byTestId('goodwillBirthDateInput').type(dayjs().subtract(25, 'year').format('DD.MM.YYYY'));

      cy.byTestId('goodwillCustomerMatches').should('be.visible').should('contain.text', 'Möglicherweise bereits Kunde');
      cy.byTestId('goodwillCustomerMatch').should('have.length', 1)
        .should('contain.text', `Kunde Nr. ${customer.id}`)
        .should('contain.text', 'gültig bis')
        .should('contain.text', 'ähnlicher Name');
      cy.checkDialogAccessibility();
      cy.byTestId('cancelButton').click();
    });
  });

  it('goodwill package dialog shows the earlier packages of the same person, also under a misspelled name', () => {
    const lastname = `Kulanz${Date.now()}`;
    cy.byTestId('goodwillTicketButton').click();
    cy.byTestId('goodwillFirstnameInput').type('Mohamed');
    cy.byTestId('goodwillLastnameInput').type(lastname);
    cy.byTestId('goodwillBirthDateInput').type('03.02.1980');
    cy.byTestId('goodwillHistoryNone').should('be.visible');
    cy.byTestId('goodwillTicketNumberInput').type('22');
    cy.byTestId('okButton').click();
    cy.get('.toast-message').should('be.visible').should('contain.text', 'Kulanzpaket → Ticket 22 ausgegeben.');

    // the same person again, the first name spelled differently
    cy.byTestId('goodwillTicketButton').click();
    cy.byTestId('goodwillFirstnameInput').type('Mohammed');
    cy.byTestId('goodwillLastnameInput').type(lastname.toUpperCase());
    cy.byTestId('goodwillBirthDateInput').type('03.02.1980');
    cy.byTestId('goodwillHistory').should('be.visible').should('contain.text', 'Bereits 1 Kulanzpaket erhalten');
    cy.byTestId('goodwillHistoryItem').should('have.length', 1).should('contain.text', 'Ticket 22');
    cy.byTestId('goodwillHistoryMatch').should('contain.text', 'ähnlicher Name');
    cy.checkDialogAccessibility();
    cy.byTestId('cancelButton').click();
  });

  // The customer panel - the whole point of this screen - only exists after a search, so the
  // Lighthouse `pages` sweep grades the empty form and nothing else.
  // See cypress/support/accessibility.ts.
  describe('accessibility', () => {

    it('has no violations once a customer has been looked up', () => {
      searchCustomer(100);
      cy.byTestId('customerDetailPanel').should('be.visible');

      cy.checkAccessibility(MAIN_CONTENT);
    });

    it('has no violations with the persistent "zuletzt angenommen" line visible', () => {
      searchCustomer(100);
      assignTicket(10);
      assertFormReset();

      cy.byTestId('lastAcceptedCheckin').should('be.visible');
      cy.checkAccessibility(MAIN_CONTENT);
    });

  });

});

// Not part of the block above: its beforeEach already has the screen open as e2etest, and logging
// in as someone else ends that session - a request the page still has in flight (e.g. its initial
// GET /api/scanners) then fails with 401 and fails the test as an uncaught application error.
describe('CheckIn - CHECKIN-only user', () => {

  beforeEach(() => {
    cy.loginDefault();
    cy.createDistribution();
  });

  afterEach(() => {
    // closeDistribution needs permissions checkin1 lacks - restore the default session first, here
    // rather than at the end of the test, so a failing test doesn't leave the distribution open
    // for the next spec
    cy.loginDefault();
    cy.closeDistribution();
  });

  it('a CHECKIN-only user can look up a customer and complete a check-in', () => {
    // checkin1 holds only CHECKIN, no CUSTOMER - GET /api/households/{id} (which this screen's
    // customer lookup calls) must accept that alone, not just CUSTOMER (#3623).
    cy.login('checkin1', '12345');
    cy.visit('/anmeldung/annahme');

    searchCustomer(100);
    cy.byTestId('customerDetailPanel').should('be.visible');

    assignTicket(30);
    assertFormReset();

    cy.visit('/anmeldung/annahme');
    searchCustomer(100);
    cy.byTestId('ticketNumberInput').should('have.value', '30');
  });

});

// Accruing cost contribution debt requires closing a distribution of its own (see
// cy.accrueCostContributionDebt), which would wipe the outer describe's already-active
// distribution - runs its own lifecycle instead, the same way ticket-screen.cy.ts's equivalent
// block does.
describe('CheckIn - pending cost contribution', () => {

  beforeEach(() => {
    cy.loginDefault();
  });

  afterEach(() => {
    cy.closeDistribution();
  });

  it('shows the pending cost contribution as a chip inside the verdict banner', () => {
    cy.createDummyCustomer().then((response) => {
      const customerId = response.body.data.id!;
      cy.accrueCostContributionDebt(customerId);

      cy.createDistribution();
      cy.visit('/anmeldung/annahme');
      searchCustomer(customerId);

      cy.byTestId('pendingCostContributionChip').should('be.visible')
        .should('contain.text', 'Unkostenbeitrag offen');
    });
  });

});

function searchCustomer(customerId: number) {
  clearCustomerId();
  cy.byTestId('customerIdInput').type(customerId.toString());
  cy.byTestId('showCustomerButton').click();
  cy.byTestId('customerDetailPanel').should('be.visible');
}

/**
 * Empties the customer number field, and makes sure it stayed empty.
 *
 * Cypress sends every keystroke to whatever is focused at that moment rather than to the element
 * the command started on, and two of this screen's responses move the focus to another field when
 * they arrive (assigning a ticket, deleting one). One landing between `clear()`'s select-all and
 * its delete leaves the old number sitting in the field - which is what the "expected '' but was
 * '100'" failures were - and nothing clears it again afterwards, so asserting emptiness only
 * reports the problem. Re-clearing is what recovers from it.
 */
function clearCustomerId(attemptsLeft = 3) {
  cy.byTestId('customerIdInput').clear();
  cy.byTestId('customerIdInput').then($input => {
    if ($input.val() !== '' && attemptsLeft > 1) {
      clearCustomerId(attemptsLeft - 1);
    }
  });
  cy.byTestId('customerIdInput').should('have.value', '');
}

function assignTicket(ticketNumber: number) {
  cy.byTestId('ticketNumberInput').type(ticketNumber.toString());
  cy.byTestId('assignCustomerButton').click();
}

function assertFormReset() {
  cy.byTestId('customerIdInput').should('not.have.text');
  cy.byTestId('errorMessage').should('not.exist');
  cy.byTestId('customerDetailPanel').should('not.exist');
}

function assertDashboardCustomerCount(count: number) {
  cy.visit('/uebersicht');
  cy.byTestId('customers-count').should('have.text', count.toString());
}

function assertDashboardPersonCount(count: number) {
  cy.visit('/uebersicht');
  cy.byTestId('persons-count').should('have.text', count.toString());
}

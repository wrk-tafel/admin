import * as path from 'path';
import {PHONE_VIEWPORT} from '../support/viewports';
import {MAIN_CONTENT} from '../support/accessibility';

describe('Goodwill packages (Kulanzpakete)', () => {

  beforeEach(() => {
    cy.loginDefault();
  });

  function handOutGoodwillPackage(ticketNumber: number, lastname: string) {
    cy.request('POST', '/api/distributions/goodwill-tickets', {
      ticketNumber, personCount: 3, infantCount: 1, firstname: 'Jürgen', lastname, birthDate: '1980-02-03'
    });
  }

  it('lists a handed-out goodwill package and finds it by its name, accents and case aside', () => {
    const lastname = `Groß${Date.now()}`;
    cy.createDistribution();
    handOutGoodwillPackage(1, lastname);
    cy.closeDistribution();

    cy.visit('/anmeldung/kulanzpakete');
    cy.byTestId('goodwill-search-input').type(`jurgen ${lastname.replace('ß', 'ss').toLowerCase()}`);

    cy.byTestId('goodwill-row').should('have.length', 1);
    cy.byTestId('goodwill-name-0').should('contain.text', `Jürgen ${lastname}`);
    cy.byTestId('goodwill-ticket-0').should('have.text', '1');
    cy.byTestId('goodwill-birthdate-0').should('contain.text', '03.02.1980');
    cy.byTestId('goodwill-persons-0').should('contain.text', '3 (davon 1 unter 3 Jahren)');
    cy.checkAccessibility(MAIN_CONTENT);

    cy.byTestId('goodwill-search-input').clear().type(`Niemand${Date.now()}`);
    cy.byTestId('goodwill-empty').should('contain.text', 'Kein Kulanzpaket für diesen Namen gefunden');
  });

  it('is reachable from the sidebar', () => {
    cy.visit('/uebersicht');

    // lives under the collapsible "Auswertungen" nav group - expand it first
    cy.contains('button', 'Auswertungen').click();
    cy.get('a[href="/anmeldung/kulanzpakete"]').click();

    cy.url().should('include', '/anmeldung/kulanzpakete');
    cy.title().should('contain', 'Kulanzpakete');
  });

  it('downloads the privacy notice to hand out, without a running distribution', () => {
    cy.visit('/anmeldung/kulanzpakete');
    cy.byTestId('downloadGoodwillPrivacyNoticeButton').click();

    cy.readFile(path.join(Cypress.config('downloadsFolder'), 'datenschutzerklaerung-kulanzpaket.pdf'), 'binary', {timeout: 15000})
      .should((buffer: string) => expect(buffer.length).to.be.gt(1000));
  });

  describe('on a phone', () => {
    it('renders the packages as cards with no violations', () => {
      const lastname = `Handy${Date.now()}`;
      cy.viewport(PHONE_VIEWPORT);
      cy.createDistribution();
      handOutGoodwillPackage(2, lastname);
      cy.closeDistribution();

      cy.visit('/anmeldung/kulanzpakete');
      cy.byTestId('goodwill-search-input').type(lastname);

      cy.byTestId('goodwill-card').should('have.length', 1).should('contain.text', lastname).should('contain.text', 'Ticket 2');
      cy.checkAccessibility(MAIN_CONTENT);
    });
  });
});

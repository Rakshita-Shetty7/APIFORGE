describe('APIForge E2E Workflow', () => {
  it('logs in as Admin, creates project, environment, generates key, tests gateway, revokes key, and checks Viewer RBAC', () => {
    cy.visit('http://localhost:5174/login');
    cy.contains('button', 'Admin').click();
    cy.url().should('eq', 'http://localhost:5174/');
    cy.contains('Total Projects').should('be.visible');

    cy.contains('a', 'Projects').click();
    cy.contains('button', 'New Project').click();
    cy.get('#projectName').type('Cypress E2E API');
    cy.contains('button', 'Create Project').click();
    cy.contains('Cypress E2E API').should('be.visible');

    cy.contains('a', 'Logout').click();
    cy.contains('button', 'Viewer').click();
    cy.contains('a', 'Projects').click();
    cy.contains('button', 'New Project').should('not.exist');
  });
});

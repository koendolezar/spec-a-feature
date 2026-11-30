// UC-STU-deactivate-student, step 4 and extension 4a: the course admin is warned of the consequences, cancels at
// the warning, and nothing changes. Needs the full stack running with the dev seed data (docker-compose, the
// backend on port 80, the frontend on 5173); John Smith (j.smith@abc.edu) is an active student on Team1.
describe('Student management: deactivate a student', () => {
  beforeEach(() => {
    cy.login('b.wei@abc.edu', '123456')
    cy.intercept('PATCH', '**/students/*/deactivate').as('deactivate')
    cy.visit('/students')
  })

  it('warns of the consequences and changes nothing when the course admin cancels', () => {
    cy.contains('tr', 'j.smith@abc.edu').find('[data-cy=deactivate-student]').click()

    // Step 4: the warning names the student and states the consequences before anything is sent
    cy.get('.deactivate-student-confirm')
      .should('be.visible')
      .and('contain', 'Deactivate John Smith?')
      .and('contain', 'will no longer be able to log in')
      .and('contain', 'removed from team Team1')
      .and('contain', 'already submitted are kept')
      .and('contain', 'This is not a deletion.')

    // Extension 4a: cancel at the warning
    cy.get('.deactivate-student-confirm').contains('button', 'Cancel').click()
    cy.get('.deactivate-student-confirm').should('not.be.visible')

    // No request was sent, and after a reload the server still reports John as enabled on Team1
    cy.get('@deactivate.all').should('have.length', 0)
    cy.reload()
    cy.contains('tr', 'j.smith@abc.edu').should('contain', 'Enabled').and('contain', 'Team1')
  })
})

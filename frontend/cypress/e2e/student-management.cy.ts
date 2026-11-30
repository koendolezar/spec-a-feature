// UC-STU-deactivate-student through the UI: the main success scenario, extension 3a as the page handles it, and
// extension 4a. Needs the full stack running with the dev seed data (docker-compose, the backend on port 80, the
// frontend on 5173). John Smith (j.smith@abc.edu, id 4) and Eric Hudson (e.hudson@abc.edu, id 5) start active on Team1.
const api = 'http://localhost/api/v1'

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
    // Element Plus either removes the closed box or leaves it hidden, depending on timing; accept both
    cy.get('.deactivate-student-confirm:visible').should('not.exist')

    // No request was sent, and after a reload the server still reports John as enabled on Team1
    cy.get('@deactivate.all').should('have.length', 0)
    cy.reload()
    cy.contains('tr', 'j.smith@abc.edu').should('contain', 'Enabled').and('contain', 'Team1')
  })

  it('deactivates the student once the course admin confirms, then reports her as already deactivated', () => {
    // Steps 3 to 5: choose Deactivate, read the warning, confirm
    cy.contains('tr', 'e.hudson@abc.edu').find('[data-cy=deactivate-student]').click()
    cy.get('.deactivate-student-confirm').should('contain', 'Deactivate Eric Hudson?')
    cy.get('.deactivate-student-confirm').contains('button', 'Deactivate').click()

    // Step 6: deactivated, and the course admin is told so
    cy.wait('@deactivate').its('response.statusCode').should('eq', 200)
    cy.contains('Deactivate student successfully').should('be.visible')
    cy.contains('tr', 'e.hudson@abc.edu').should('contain', 'Disabled').and('not.contain', 'Team1')

    // Extension 3a on this page: the row is already deactivated, so the page says so and sends nothing more
    cy.contains('tr', 'e.hudson@abc.edu').find('[data-cy=deactivate-student]').click()
    cy.contains('Eric Hudson is already deactivated.').should('be.visible')
    cy.get('@deactivate.all').should('have.length', 1)
  })

  it('does not undo a deactivation when an edit form opened before it is saved', () => {
    // Regression for a /code-review finding: the edit form used to send back enabled=true for a student it loaded
    // as active, and the student edit may re-enable, so saving a stale form silently reactivated her.
    cy.contains('tr', 'j.moon@abc.edu').find('[data-cy=edit-student]').click()
    cy.get('.el-dialog input').first().should('have.value', '6')

    // Meanwhile Jerry is deactivated elsewhere (another instructor, another tab)
    asAdmin((headers) => cy.request({ method: 'PATCH', url: `${api}/students/6/deactivate`, headers }))

    // The stale form is saved, then the list reloads from the server
    cy.get('.el-dialog').contains('button', 'Confirm').click()
    cy.contains('Student updated successfully').should('be.visible')
    cy.contains('tr', 'j.moon@abc.edu').should('contain', 'Disabled')
  })

  after(() => {
    // Leave Eric and Jerry active for the next run, through the interim reactivation path (the student edit may
    // re-enable). Their team is not restored (BR-student-lifecycle); restart the backend to reseed Team1.
    reEnable(5)
    reEnable(6)
  })
})

function asAdmin(callback: (headers: Record<string, string>) => void) {
  cy.request({ method: 'POST', url: `${api}/users/login`, auth: { username: 'b.wei@abc.edu', password: '123456' } }).then(({ body }) => {
    callback({ Authorization: `Bearer ${body.data.token}` })
  })
}

function reEnable(studentId: number) {
  asAdmin((headers) => {
    cy.request({ url: `${api}/students/${studentId}`, headers }).then(({ body: found }) => {
      cy.request({ method: 'PUT', url: `${api}/students/${studentId}`, headers, body: { ...found.data, enabled: true } })
    })
  })
}

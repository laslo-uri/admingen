# Hand-written integration

One concrete `*Service` per showcase. The generator copies these files only when
the target does not exist yet (Generation Gap / controlled inheritance).

| Showcase | Class | Rule |
|---|---|---|
| `library/` | `LoanService` | `dueDate` must not precede `loanDate` |
| `student-office/` | `EnrollmentService` | PASSED needs grade 6–10 |
| `event-ticketing/` | `TicketService` | PAID needs `purchasedAt`; price ≥ event base price |

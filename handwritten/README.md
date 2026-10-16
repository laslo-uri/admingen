# Hand-written integration

The generator always copies files from `handwritten/` into the backend (that folder is the source of the Generation Gap classes). Entities without a hand-written class get a generated concrete stub, which is not overwritten on later runs. The `ADMIN_GEN_MANUAL_BEGIN/END` comments are visual markers only; the generator does not parse them.

| Showcase | Class | Rule |
|---|---|---|
| `library/` | `LoanService` | `dueDate` must not precede `loanDate` |
| `student-office/` | `EnrollmentService` | PASSED needs grade 6–10 |
| `event-ticketing/` | `TicketService` | PAID needs `purchasedAt`; price ≥ event base price |

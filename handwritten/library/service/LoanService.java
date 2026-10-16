package com.ftn.library.service;

import java.time.LocalDate;

import org.springframework.stereotype.Service;

import com.ftn.library.model.Loan;
import com.ftn.library.repository.LoanRepository;
import com.ftn.library.service.generated.AbstractLoanService;

/**
 * Hand-written service (Generation Gap). Copied into the generated backend on
 * every run and overwrites the file there, so edit this copy, not the output.
 * The ADMIN_GEN_MANUAL_* comments are visual markers only; the generator does not parse them.
 */
@Service
public class LoanService extends AbstractLoanService {

    public LoanService(LoanRepository repository) {
        super(repository);
    }

    // ADMIN_GEN_MANUAL_BEGIN beforeSave
    @Override
    protected void beforeSave(Loan entity) {
        LocalDate loanDate = entity.getLoanDate();
        LocalDate dueDate = entity.getDueDate();
        if (loanDate != null && dueDate != null && dueDate.isBefore(loanDate)) {
            throw new IllegalArgumentException("dueDate must not be before loanDate.");
        }
    }
    // ADMIN_GEN_MANUAL_END beforeSave
}

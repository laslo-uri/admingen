package com.ftn.studentoffice.service;

import org.springframework.stereotype.Service;

import com.ftn.studentoffice.model.Enrollment;
import com.ftn.studentoffice.model.EnrollmentStatus;
import com.ftn.studentoffice.repository.EnrollmentRepository;
import com.ftn.studentoffice.service.generated.AbstractEnrollmentService;

/**
 * Hand-written service (Generation Gap). A passed enrollment needs a grade
 * between 6 and 10; an unfinished enrollment must not carry a grade.
 */
@Service
public class EnrollmentService extends AbstractEnrollmentService {

    public EnrollmentService(EnrollmentRepository repository) {
        super(repository);
    }

    // ADMIN_GEN_MANUAL_BEGIN beforeSave
    @Override
    protected void beforeSave(Enrollment entity) {
        EnrollmentStatus status = entity.getStatus();
        Integer grade = entity.getGrade();

        if (status == EnrollmentStatus.PASSED && (grade == null || grade < 6 || grade > 10)) {
            throw new IllegalArgumentException("A passed enrollment needs a grade between 6 and 10.");
        }
        if ((status == EnrollmentStatus.ENROLLED || status == EnrollmentStatus.WITHDRAWN) && grade != null) {
            throw new IllegalArgumentException("An unfinished enrollment must not have a grade.");
        }
    }
    // ADMIN_GEN_MANUAL_END beforeSave
}

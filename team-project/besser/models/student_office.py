"""Showcase B - Student Office, defined with the B-UML metamodel (BESSER).

This is literally the check the professor asked about: model a student office in BESSER and
let the generator produce its Spring Boot backend.
"""

from besser.BUML.metamodel.structural import (
    BinaryAssociation,
    Class,
    DateType,
    DomainModel,
    Enumeration,
    EnumerationLiteral,
    IntegerType,
    Multiplicity,
    Property,
    StringType,
)

from admingen_besser.analyzer import AdminGenProfile

SLUG = "student-office"
BASE_PACKAGE = "com.ftn.studentoffice"

# --- Enumerations ---
enrollment_status: Enumeration = Enumeration(
    name="EnrollmentStatus",
    literals={
        EnumerationLiteral(name="ENROLLED"),
        EnumerationLiteral(name="PASSED"),
        EnumerationLiteral(name="FAILED"),
        EnumerationLiteral(name="WITHDRAWN"),
    },
)

# --- Department ---
department_name: Property = Property(name="name", type=StringType)
department_code: Property = Property(name="code", type=StringType, is_id=True)
department: Class = Class(name="Department", attributes={department_name, department_code})

# --- Professor ---
professor_first_name: Property = Property(name="firstName", type=StringType)
professor_last_name: Property = Property(name="lastName", type=StringType)
professor_email: Property = Property(name="email", type=StringType, is_optional=True)
professor: Class = Class(name="Professor",
                         attributes={professor_first_name, professor_last_name, professor_email})

# --- Course ---
course_title: Property = Property(name="title", type=StringType)
course_code: Property = Property(name="code", type=StringType, is_id=True)
course_espb: Property = Property(name="espb", type=IntegerType)
course: Class = Class(name="Course", attributes={course_title, course_code, course_espb})

# --- Student ---
student_index_number: Property = Property(name="indexNumber", type=StringType, is_id=True)
student_full_name: Property = Property(name="fullName", type=StringType)
student_email: Property = Property(name="email", type=StringType, is_optional=True)
student_study_year: Property = Property(name="studyYear", type=IntegerType)
student: Class = Class(name="Student", attributes={student_index_number, student_full_name,
                                                   student_email, student_study_year})

# --- Enrollment ---
enrollment_enrolled_on: Property = Property(name="enrolledOn", type=DateType)
enrollment_grade: Property = Property(name="grade", type=IntegerType, is_optional=True)
enrollment_status_attr: Property = Property(name="status", type=enrollment_status)
enrollment: Class = Class(name="Enrollment", attributes={enrollment_enrolled_on, enrollment_grade,
                                                         enrollment_status_attr})

# --- Associations ---
professor_department: Property = Property(name="department", type=department,
                                          multiplicity=Multiplicity(1, 1))
department_professors: Property = Property(name="professors", type=professor,
                                           multiplicity=Multiplicity(0, "*"))
professor_department_assoc: BinaryAssociation = BinaryAssociation(
    name="professor_department_assoc", ends={professor_department, department_professors})

course_lecturer: Property = Property(name="lecturer", type=professor, multiplicity=Multiplicity(1, 1))
professor_courses: Property = Property(name="courses", type=course, multiplicity=Multiplicity(0, "*"))
course_lecturer_assoc: BinaryAssociation = BinaryAssociation(
    name="course_lecturer_assoc", ends={course_lecturer, professor_courses})

course_assistants: Property = Property(name="assistants", type=professor,
                                        multiplicity=Multiplicity(0, "*"))
professor_assisted_courses: Property = Property(name="assistedCourses", type=course,
                                                 multiplicity=Multiplicity(0, "*"))
course_assistant_assoc: BinaryAssociation = BinaryAssociation(
    name="course_assistant_assoc", ends={course_assistants, professor_assisted_courses})

enrollment_student: Property = Property(name="student", type=student, multiplicity=Multiplicity(1, 1))
student_enrollments: Property = Property(name="enrollments", type=enrollment,
                                          multiplicity=Multiplicity(0, "*"))
enrollment_student_assoc: BinaryAssociation = BinaryAssociation(
    name="enrollment_student_assoc", ends={enrollment_student, student_enrollments})

enrollment_course: Property = Property(name="course", type=course, multiplicity=Multiplicity(1, 1))
course_enrollments: Property = Property(name="enrollments", type=enrollment,
                                         multiplicity=Multiplicity(0, "*"))
enrollment_course_assoc: BinaryAssociation = BinaryAssociation(
    name="enrollment_course_assoc", ends={enrollment_course, course_enrollments})

MODEL: DomainModel = DomainModel(
    name="StudentOffice",
    types={department, professor, course, student, enrollment, enrollment_status},
    associations={professor_department_assoc, course_lecturer_assoc, course_assistant_assoc,
                  enrollment_student_assoc, enrollment_course_assoc},
)

PROFILE = AdminGenProfile(
    entity_order=["Department", "Professor", "Course", "Student", "Enrollment"],
    display_names={"Department": "name", "Professor": "lastName", "Course": "title",
                   "Student": "fullName", "Enrollment": "enrolledOn"},
    searchable={
        "Department": ["name", "code"],
        "Professor": ["firstName", "lastName"],
        "Course": ["title", "code"],
        "Student": ["indexNumber", "fullName"],
        "Enrollment": [],
    },
    lengths={
        "Department.name": 120,
        "Department.code": 10,
        "Professor.firstName": 60,
        "Professor.lastName": 60,
        "Professor.email": 120,
        "Course.title": 160,
        "Course.code": 12,
        "Student.indexNumber": 20,
        "Student.fullName": 120,
        "Student.email": 120,
    },
    many_to_many_owner={"course_assistant_assoc": "Course"},
    join_tables={"Course.assistants": "course_assistant"},
    seed={
        "Department": [
            {"name": "Computing and Control", "code": "E2"},
            {"name": "Power Engineering", "code": "E1"},
        ],
        "Professor": [
            {"firstName": "Gordana", "lastName": "Milosavljevic",
             "email": "gordana@example.com", "department": "1"},
            {"firstName": "Nenad", "lastName": "Todorovic",
             "email": "nenad@example.com", "department": "1"},
            {"firstName": "Ivan", "lastName": "Markovic", "department": "2"},
        ],
        "Course": [
            {"title": "Rapid Software Development Methodologies", "code": "MBRS",
             "espb": "6", "lecturer": "1", "assistants": "2"},
            {"title": "Software Engineering", "code": "SI-1", "espb": "6", "lecturer": "1"},
            {"title": "Electrical Measurements", "code": "EM-2", "espb": "5", "lecturer": "3"},
        ],
        "Student": [
            {"indexNumber": "E2-163/2023", "fullName": "Laslo Uri",
             "email": "laslo@example.com", "studyYear": "1"},
            {"indexNumber": "E2-166/2023", "fullName": "Denis Dautovic", "studyYear": "1"},
            {"indexNumber": "E1-021/2024", "fullName": "Maja Ilic", "studyYear": "2"},
        ],
        "Enrollment": [
            {"enrolledOn": "2026-10-01", "status": "PASSED", "grade": "9",
             "student": "1", "course": "1"},
            {"enrolledOn": "2026-10-01", "status": "ENROLLED", "student": "2", "course": "1"},
            {"enrolledOn": "2026-10-05", "status": "FAILED", "grade": "5",
             "student": "3", "course": "3"},
        ],
    },
)

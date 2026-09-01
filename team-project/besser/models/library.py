"""Showcase A - Library, defined with the B-UML metamodel (BESSER).

Same domain as ``models/library.xml``; here the model is built with BESSER classes instead
of the AdminGen XML notation or a MagicDraw diagram.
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

SLUG = "library"
BASE_PACKAGE = "com.ftn.library"

# --- Enumerations ---
membership_status: Enumeration = Enumeration(
    name="MembershipStatus",
    literals={
        EnumerationLiteral(name="ACTIVE"),
        EnumerationLiteral(name="EXPIRED"),
        EnumerationLiteral(name="BANNED"),
    },
)

# --- Author ---
author_first_name: Property = Property(name="firstName", type=StringType)
author_last_name: Property = Property(name="lastName", type=StringType)
author_birth_year: Property = Property(name="birthYear", type=IntegerType, is_optional=True)
author: Class = Class(name="Author", attributes={author_first_name, author_last_name, author_birth_year})

# --- Book ---
book_title: Property = Property(name="title", type=StringType)
book_isbn: Property = Property(name="isbn", type=StringType, is_id=True)
book_published_year: Property = Property(name="publishedYear", type=IntegerType, is_optional=True)
book_page_count: Property = Property(name="pageCount", type=IntegerType, is_optional=True)
book: Class = Class(name="Book", attributes={book_title, book_isbn, book_published_year, book_page_count})

# --- Member ---
member_card_number: Property = Property(name="cardNumber", type=StringType, is_id=True)
member_full_name: Property = Property(name="fullName", type=StringType)
member_email: Property = Property(name="email", type=StringType, is_optional=True)
member_status: Property = Property(name="status", type=membership_status)
member: Class = Class(name="Member",
                      attributes={member_card_number, member_full_name, member_email, member_status})

# --- Loan ---
loan_date: Property = Property(name="loanDate", type=DateType)
loan_due_date: Property = Property(name="dueDate", type=DateType)
loan_return_date: Property = Property(name="returnDate", type=DateType, is_optional=True)
loan: Class = Class(name="Loan", attributes={loan_date, loan_due_date, loan_return_date})

# --- Associations ---
# The end name is the reference name of the class on the opposite side, e.g. Book.authors.
book_authors: Property = Property(name="authors", type=author, multiplicity=Multiplicity(1, "*"))
author_books: Property = Property(name="books", type=book, multiplicity=Multiplicity(0, "*"))
book_author_assoc: BinaryAssociation = BinaryAssociation(
    name="book_author_assoc", ends={book_authors, author_books})

loan_book: Property = Property(name="book", type=book, multiplicity=Multiplicity(1, 1))
book_loans: Property = Property(name="loans", type=loan, multiplicity=Multiplicity(0, "*"))
loan_book_assoc: BinaryAssociation = BinaryAssociation(
    name="loan_book_assoc", ends={loan_book, book_loans})

loan_member: Property = Property(name="member", type=member, multiplicity=Multiplicity(1, 1))
member_loans: Property = Property(name="loans", type=loan, multiplicity=Multiplicity(0, "*"))
loan_member_assoc: BinaryAssociation = BinaryAssociation(
    name="loan_member_assoc", ends={loan_member, member_loans})

MODEL: DomainModel = DomainModel(
    name="Library",
    types={author, book, member, loan, membership_status},
    associations={book_author_assoc, loan_book_assoc, loan_member_assoc},
)

# Administration details that B-UML does not carry; MagicDraw keeps them in profile tags.
PROFILE = AdminGenProfile(
    entity_order=["Author", "Book", "Member", "Loan"],
    display_names={"Author": "lastName", "Book": "title", "Member": "fullName", "Loan": "loanDate"},
    searchable={
        "Author": ["firstName", "lastName"],
        "Book": ["title", "isbn"],
        "Member": ["cardNumber", "fullName"],
        "Loan": [],
    },
    lengths={
        "Author.firstName": 60,
        "Author.lastName": 60,
        "Book.title": 200,
        "Book.isbn": 20,
        "Member.cardNumber": 20,
        "Member.fullName": 120,
        "Member.email": 120,
    },
    many_to_many_owner={"book_author_assoc": "Book"},
    join_tables={"Book.authors": "book_author"},
    lazy={"Loan.member"},
    seed={
        "Author": [
            {"firstName": "George", "lastName": "Orwell", "birthYear": "1903"},
            {"firstName": "Ursula", "lastName": "Le Guin", "birthYear": "1929"},
            {"firstName": "Italo", "lastName": "Calvino", "birthYear": "1923"},
        ],
        "Book": [
            {"title": "Nineteen Eighty-Four", "isbn": "978-0-452-28423-4",
             "publishedYear": "1949", "pageCount": "328", "authors": "1"},
            {"title": "The Dispossessed", "isbn": "978-0-06-051275-4",
             "publishedYear": "1974", "pageCount": "387", "authors": "2"},
            {"title": "Invisible Cities", "isbn": "978-0-15-645380-8",
             "publishedYear": "1972", "pageCount": "165", "authors": "3"},
        ],
        "Member": [
            {"cardNumber": "LIB-001", "fullName": "Anna Peterson",
             "email": "anna@example.com", "status": "ACTIVE"},
            {"cardNumber": "LIB-002", "fullName": "Mark Johnson",
             "email": "mark@example.com", "status": "ACTIVE"},
            {"cardNumber": "LIB-003", "fullName": "Elena Nikolic", "status": "EXPIRED"},
        ],
        "Loan": [
            {"loanDate": "2026-01-10", "dueDate": "2026-01-24", "book": "1", "member": "1"},
            {"loanDate": "2026-02-01", "dueDate": "2026-02-15", "returnDate": "2026-02-12",
             "book": "2", "member": "2"},
        ],
    },
)

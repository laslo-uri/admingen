"""Showcase C - Event Ticketing, defined with the B-UML metamodel (BESSER).

The domain of the original project proposal. It stays a case study: only the model is
written, the application is generated.
"""

from besser.BUML.metamodel.structural import (
    BinaryAssociation,
    Class,
    DateTimeType,
    DomainModel,
    Enumeration,
    EnumerationLiteral,
    FloatType,
    IntegerType,
    Multiplicity,
    Property,
    StringType,
)

from admingen_besser.analyzer import AdminGenProfile

SLUG = "event-ticketing"
BASE_PACKAGE = "com.ftn.eventticketing"

# --- Enumerations ---
ticket_status: Enumeration = Enumeration(
    name="TicketStatus",
    literals={
        EnumerationLiteral(name="RESERVED"),
        EnumerationLiteral(name="PAID"),
        EnumerationLiteral(name="CANCELLED"),
        EnumerationLiteral(name="USED"),
    },
)

# --- Venue ---
venue_name: Property = Property(name="name", type=StringType)
venue_city: Property = Property(name="city", type=StringType)
venue_capacity: Property = Property(name="capacity", type=IntegerType)
venue: Class = Class(name="Venue", attributes={venue_name, venue_city, venue_capacity})

# --- Artist ---
artist_name: Property = Property(name="name", type=StringType)
artist_genre: Property = Property(name="genre", type=StringType, is_optional=True)
artist: Class = Class(name="Artist", attributes={artist_name, artist_genre})

# --- Event ---
event_title: Property = Property(name="title", type=StringType)
event_starts_at: Property = Property(name="startsAt", type=DateTimeType)
event_base_price: Property = Property(name="basePrice", type=FloatType)
event: Class = Class(name="Event", attributes={event_title, event_starts_at, event_base_price})

# --- Customer ---
customer_full_name: Property = Property(name="fullName", type=StringType)
customer_email: Property = Property(name="email", type=StringType, is_id=True)
customer_phone: Property = Property(name="phone", type=StringType, is_optional=True)
customer: Class = Class(name="Customer",
                        attributes={customer_full_name, customer_email, customer_phone})

# --- Ticket ---
ticket_seat_label: Property = Property(name="seatLabel", type=StringType)
ticket_price: Property = Property(name="price", type=FloatType)
ticket_status_attr: Property = Property(name="status", type=ticket_status)
ticket_purchased_at: Property = Property(name="purchasedAt", type=DateTimeType, is_optional=True)
ticket: Class = Class(name="Ticket", attributes={ticket_seat_label, ticket_price,
                                                 ticket_status_attr, ticket_purchased_at})

# --- Associations ---
event_venue: Property = Property(name="venue", type=venue, multiplicity=Multiplicity(1, 1))
venue_events: Property = Property(name="events", type=event, multiplicity=Multiplicity(0, "*"))
event_venue_assoc: BinaryAssociation = BinaryAssociation(
    name="event_venue_assoc", ends={event_venue, venue_events})

event_performers: Property = Property(name="performers", type=artist, multiplicity=Multiplicity(1, "*"))
artist_events: Property = Property(name="events", type=event, multiplicity=Multiplicity(0, "*"))
event_performer_assoc: BinaryAssociation = BinaryAssociation(
    name="event_performer_assoc", ends={event_performers, artist_events})

ticket_event: Property = Property(name="event", type=event, multiplicity=Multiplicity(1, 1))
event_tickets: Property = Property(name="tickets", type=ticket, multiplicity=Multiplicity(0, "*"))
ticket_event_assoc: BinaryAssociation = BinaryAssociation(
    name="ticket_event_assoc", ends={ticket_event, event_tickets})

ticket_customer: Property = Property(name="customer", type=customer, multiplicity=Multiplicity(1, 1))
customer_tickets: Property = Property(name="tickets", type=ticket, multiplicity=Multiplicity(0, "*"))
ticket_customer_assoc: BinaryAssociation = BinaryAssociation(
    name="ticket_customer_assoc", ends={ticket_customer, customer_tickets})

MODEL: DomainModel = DomainModel(
    name="EventTicketing",
    types={venue, artist, event, customer, ticket, ticket_status},
    associations={event_venue_assoc, event_performer_assoc, ticket_event_assoc,
                  ticket_customer_assoc},
)

PROFILE = AdminGenProfile(
    entity_order=["Venue", "Artist", "Event", "Customer", "Ticket"],
    display_names={"Venue": "name", "Artist": "name", "Event": "title",
                   "Customer": "fullName", "Ticket": "seatLabel"},
    searchable={
        "Venue": ["name", "city"],
        "Artist": ["name"],
        "Event": ["title"],
        "Customer": ["fullName", "email"],
        "Ticket": ["seatLabel"],
    },
    lengths={
        "Venue.name": 140,
        "Venue.city": 80,
        "Artist.name": 140,
        "Artist.genre": 60,
        "Event.title": 160,
        "Customer.fullName": 120,
        "Customer.email": 120,
        "Customer.phone": 40,
        "Ticket.seatLabel": 20,
    },
    many_to_many_owner={"event_performer_assoc": "Event"},
    join_tables={"Event.performers": "event_performer"},
    lazy={"Ticket.customer"},
    seed={
        "Venue": [
            {"name": "Spens Hall", "city": "Novi Sad", "capacity": "11000"},
            {"name": "Studio M", "city": "Novi Sad", "capacity": "450"},
        ],
        "Artist": [
            {"name": "Nova Quartet", "genre": "Jazz"},
            {"name": "Signal Loss", "genre": "Electronic"},
            {"name": "City Choir", "genre": "Classical"},
        ],
        "Event": [
            {"title": "Winter Jazz Night", "startsAt": "2026-12-12 20:00",
             "basePrice": "1800.00", "venue": "2", "performers": "1"},
            {"title": "Electronic Sessions", "startsAt": "2027-01-24 22:00",
             "basePrice": "2500.00", "venue": "1", "performers": "2"},
            {"title": "New Year Concert", "startsAt": "2026-12-31 19:30",
             "basePrice": "3200.00", "venue": "1", "performers": "1,3"},
        ],
        "Customer": [
            {"fullName": "Petar Vasic", "email": "petar@example.com", "phone": "+381601111222"},
            {"fullName": "Sara Kovac", "email": "sara@example.com"},
        ],
        "Ticket": [
            {"seatLabel": "A-12", "price": "1800.00", "status": "PAID",
             "purchasedAt": "2026-11-20 10:15", "event": "1", "customer": "1"},
            {"seatLabel": "B-03", "price": "2500.00", "status": "RESERVED",
             "event": "2", "customer": "2"},
            {"seatLabel": "A-13", "price": "1800.00", "status": "CANCELLED",
             "purchasedAt": "2026-11-21 09:00", "event": "1", "customer": "2"},
        ],
    },
)

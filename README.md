# GetKiver

**GetKiver** is a location-based service provider finder that helps users discover nearby technicians and service professionals based on the service they need and their location.

Users select a service category and sub-category, provide their location, and view matching providers with relevant details such as name, address, rating, contact information, and service profile.

## Key Features

- Select a **service type** and related **sub-type**
- Search for nearby technicians and service providers by location
- View provider details including:
  - Provider name and profile
  - Service category and sub-category
  - Address and location coordinates
  - Ratings
  - Phone/contact details
- Location-based provider discovery using **OpenStreetMap**
- CRUD management for service types, sub-types, and provider records
- Store categories, provider data, ratings, addresses, and coordinates in MySQL
- Responsive user flow for desktop and mobile browsers

## Application Flow

```text
Choose Service Type
        ↓
Choose Sub-Type
        ↓
Enter or Select Location
        ↓
Search Nearby Providers
        ↓
View Matching Provider Details
```

## Technology Stack

| Area | Technologies |
|---|---|
| Backend | Java, Spring Boot, Spring Data JPA, REST APIs |
| Database | MySQL |
| Frontend | HTML5, CSS3, JavaScript |
| Location Services | OpenStreetMap |
| Build Tool | Maven |

## Core Modules

- Service Type Management
- Service Sub-Type Management
- Service Provider Management
- Provider Profile Management
- Address and Location Management
- Rating and Contact Information Management
- Location-Based Provider Search

## Project Structure

```text
getkiver/
├── src/
│   ├── main/
│   │   ├── java/                 # Spring Boot source code
│   │   └── resources/
│   │       ├── application.properties
│   │       └── static/           # HTML, CSS, and JavaScript files
├── pom.xml
└── README.md
```

## Prerequisites

Before running the application, make sure you have installed:

- Java 17 or later
- Maven
- MySQL Server
- Git

## Setup Instructions

### 1. Clone the repository

```bash
git clone https://github.com/Sufi111729/getkiver.git
cd getkiver
```

### 2. Create the database

Create a MySQL database named `getkiver`:

```sql
CREATE DATABASE getkiver;
```

### 3. Configure database connection

Open:

```text
src/main/resources/application.properties
```

Add or update the configuration with your local MySQL credentials:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/getkiver
spring.datasource.username=root
spring.datasource.password=YOUR_MYSQL_PASSWORD

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
```

### 4. Run the application

Use Maven:

```bash
mvn spring-boot:run
```

You can also run the Spring Boot main application class directly from IntelliJ IDEA, Eclipse, or Spring Tool Suite.

### 5. Open the application

After the server starts, open:

```text
http://localhost:8080
```

## Backend Capabilities

The Spring Boot backend is designed to manage and expose REST APIs for:

- Service types
- Service sub-types
- Service providers
- Provider profiles
- Provider addresses
- Ratings
- Contact details
- Location-based provider searches

## Future Enhancements

- User login and role-based access control
- Provider self-registration
- Provider verification by admin
- Interactive map-based results
- Real-time current-location support
- Service booking and availability tracking
- Customer reviews and ratings
- Admin dashboard
- Android/mobile application support

## Author

**Muhammad Sufiyan**

- GitHub: [Sufi111729](https://github.com/Sufi111729)
- Project Repository: [GetKiver](https://github.com/Sufi111729/getkiver)

## License

This project is created for learning, portfolio, and demonstration purposes.

# Railway Booking System

A full-stack Railway Booking System developed using Java, Spring Boot, MySQL, HTML, CSS, and JavaScript.

## Features

- Passenger registration and login
- Password encryption using BCrypt
- Search trains by source and destination
- View train details and seat availability
- Book train tickets
- Automatic fare calculation
- View passenger-specific bookings
- Cancel confirmed bookings
- Restore available seats after cancellation
- View electronic reservation tickets
- Generate QR codes containing booking details
- Print tickets
- Download tickets as PDF

## Technologies Used

**Backend:** Java, Spring Boot, Spring Data JPA, Hibernate, REST APIs

**Frontend:** HTML5, CSS3, JavaScript

**Database:** MySQL

**Tools:** VS Code, MySQL Workbench, Postman, Swagger/OpenAPI, Maven, Git, GitHub

## Database Configuration

Create the database:

```sql
CREATE DATABASE railwaybooking;
```

Create a `.env` file in the project root:

```properties
DB_PASSWORD=your_mysql_password
```

Never upload your `.env` file or database password to GitHub.

## How to Run

1. Clone the repository:

```bash
git clone https://github.com/Keer20023/Railway-Booking-System.git
```

2. Open the project in VS Code or IntelliJ IDEA.
3. Configure MySQL and the `.env` file.
4. Run the application from the project folder:

```powershell
.\mvnw.cmd spring-boot:run
```

5. Open the application:

http://localhost:8080/

## Swagger API Documentation

http://localhost:8080/swagger-ui/index.html

## Author

**Malireddy Lakshmi Keerthana**

GitHub: https://github.com/Keer20023
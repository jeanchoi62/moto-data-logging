# Project Setup

## Prerequisites

Make sure you have the following installed:

- Java 21+
- Maven 3.9+
- Node.js 20+
- npm 10+
- PostgreSQL 16+

## Project Structure

project-root/
├── backend/          # Java Spring Boot application
│   ├── src/
│   ├── pom.xml
│   └── ...
├── frontend/         # React application
│   ├── src/
│   ├── package.json
│   └── ...
└── SETUP.md

## 1. Clone the Repository

git clone <repository-url>
cd <project-directory>

## 2. Set Up PostgreSQL

Create a PostgreSQL database:

CREATE DATABASE myapp;

Create a database user if needed:

CREATE USER myapp_user WITH PASSWORD 'your_password';
GRANT ALL PRIVILEGES ON DATABASE myapp TO myapp_user;

## 3. Configure the Backend

Navigate to the Spring Boot application:

cd backend

Create or update:

src/main/resources/application.properties

Example configuration:

spring.datasource.url=jdbc:postgresql://localhost:5432/myapp
spring.datasource.username=myapp_user
spring.datasource.password=your_password

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true

server.port=8080

> For production environments, do not commit database passwords to the repository. Use environment variables or a secrets manager instead.

## 4. Run the Spring Boot Backend

From the backend directory:

./mvnw spring-boot:run

On Windows:

mvnw.cmd spring-boot:run

The backend should now be available at:

http://localhost:8080

## 5. Set Up the React Frontend

Open another terminal and navigate to the frontend:

cd frontend

Install dependencies:

npm install

Start the development server:

npm run dev

The React application should now be available at:

http://localhost:5173

## 6. Frontend → Backend Configuration

If the React application needs to communicate with the Spring Boot API, configure the API base URL.

Create:

frontend/.env

Add:

VITE_API_URL=http://localhost:8080

Then use it in React:

const API_URL = import.meta.env.VITE_API_URL;

fetch(`${API_URL}/api/users`);

## 7. CORS Configuration

During development, Spring Boot needs to allow requests from the React development server.

For example:

@Configuration
public class CorsConfig {

    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/api/**")
                        .allowedOrigins("http://localhost:5173")
                        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS");
            }
        };
    }
}

## 8. Running the Full Application

You will typically need two terminals.

### Terminal 1 — Backend

cd backend
./mvnw spring-boot:run

### Terminal 2 — Frontend

cd frontend
npm run dev

Make sure PostgreSQL is also running.

The application will then consist of:

- React: http://localhost:5173
- Spring Boot API: http://localhost:8080
- PostgreSQL: localhost:5432

## 9. Running Tests

### Backend

cd backend
./mvnw test

### Frontend

cd frontend
npm test

## Troubleshooting

### PostgreSQL Connection Refused

Make sure PostgreSQL is running and verify:

- Host: localhost
- Port: 5432
- Database name: myapp
- Username: myapp_user
- Password: configured correctly

### React Cannot Connect to Spring Boot

Check that:

1. Spring Boot is running on port 8080.
2. React is running on port 5173.
3. The API URL in .env is correct.
4. Spring Boot CORS configuration allows http://localhost:5173.

### Port Already in Use

If port 8080 is already in use, change the Spring Boot port:

server.port=8081

Then update the React API URL accordingly:

VITE_API_URL=http://localhost:8081

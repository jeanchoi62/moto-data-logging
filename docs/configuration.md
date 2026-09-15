# EXAMPLE Configuration

PostgreSQL
SpringBoot
React
JDK 


## Database

spring.datasource.url=jdbc:postgresql://localhost:5432/moto_data_logging
spring.datasource.username=postgres
spring.datasource.password=postgres


### Local development

Set:

    DATABASE_URL=postgresql://localhost/myapp

### Production

Production uses the managed PostgreSQL instance.

Do not commit production credentials.

## Application settings

| Variable | Required | Description |
|---|---|---|
| `PORT` | No | HTTP port; defaults to 3000 |
| `DATABASE_URL` | Yes | Database connection |
| `API_URL` | Yes | External API endpoint |
| `DEBUG` | No | Enables debug logging |

## Important notes

- Run migrations after changing the database schema.
- Restart the application after changing environment variables.

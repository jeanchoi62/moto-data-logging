# Database Schema Documentation

## 1. Overview

This document describes the PostgreSQL database schema used by the Spring Boot application.

- **Database:** PostgreSQL
- **Default schema:** `public`
- **ORM:** Spring Data JPA / Hibernate
- **Schema management:** Flyway migrations
- **Primary key strategy:** Generated identity columns
- **Naming convention:** Snake case for table and column names

## 2. Entity Relationship Overview

The application contains the following tables:

- `users` — Stores user information.
- `orders` — Stores orders created by users.
- `order_items` — Stores individual items belonging to an order.
- `products` — Stores product information.

### Relationships

- One user can have multiple orders.
- One order can contain multiple order items.
- One product can appear in multiple order items.
- Each order item belongs to one order and one product.

## 3. Table Definitions

### 3.1 `users`

**Purpose:** Stores registered application users.

| Column | PostgreSQL Type | Constraints | Description |
|---|---|---|---|
| `id` | BIGINT | Primary key | Unique user identifier |
| `username` | VARCHAR(100) | NOT NULL, UNIQUE | Username |
| `email` | VARCHAR(255) | NOT NULL, UNIQUE | Email address |
| `created_at` | TIMESTAMPTZ | NOT NULL | Record creation time |
| `updated_at` | TIMESTAMPTZ | NOT NULL | Last update time |

### 3.2 `products`

**Purpose:** Stores products available in the application.

| Column | PostgreSQL Type | Constraints | Description |
|---|---|---|---|
| `id` | BIGINT | Primary key | Unique product identifier |
| `name` | VARCHAR(200) | NOT NULL | Product name |
| `description` | TEXT | NULL allowed | Product description |
| `price` | NUMERIC(12,2) | NOT NULL | Product price |
| `created_at` | TIMESTAMPTZ | NOT NULL | Record creation time |

### 3.3 `orders`

**Purpose:** Stores orders placed by users.

| Column | PostgreSQL Type | Constraints | Description |
|---|---|---|---|
| `id` | BIGINT | Primary key | Unique order identifier |
| `user_id` | BIGINT | NOT NULL, Foreign key | References `users.id` |
| `status` | VARCHAR(30) | NOT NULL | Current order status |
| `created_at` | TIMESTAMPTZ | NOT NULL | Order creation time |

### 3.4 `order_items`

**Purpose:** Stores the products and quantities associated with each order.

| Column | PostgreSQL Type | Constraints | Description |
|---|---|---|---|
| `id` | BIGINT | Primary key | Unique order item identifier |
| `order_id` | BIGINT | NOT NULL, Foreign key | References `orders.id` |
| `product_id` | BIGINT | NOT NULL, Foreign key | References `products.id` |
| `quantity` | INTEGER | NOT NULL | Quantity ordered |
| `unit_price` | NUMERIC(12,2) | NOT NULL | Price at time of purchase |

## 4. Foreign Key Relationships

| Table | Column | References | Relationship |
|---|---|---|---|
| `orders` | `user_id` | `users.id` | Many orders to one user |
| `order_items` | `order_id` | `orders.id` | Many items to one order |
| `order_items` | `product_id` | `products.id` | Many items to one product |

## 5. Indexes

| Index | Table | Columns | Purpose |
|---|---|---|---|
| Primary key | `users` | `id` | Unique user lookup |
| Unique index | `users` | `username` | Prevent duplicate usernames |
| Unique index | `users` | `email` | Prevent duplicate emails |
| Index | `orders` | `user_id` | Find orders for a user |
| Index | `order_items` | `order_id` | Find items in an order |
| Index | `order_items` | `product_id` | Find orders containing a product |

**Note:** Primary keys and unique constraints create indexes in PostgreSQL. Foreign key constraints do not automatically create indexes on the referencing columns.

## 6. Important Constraints and Business Rules

- Usernames and email addresses must be unique.
- Every order must belong to an existing user.
- Every order item must reference an existing order and product.
- Product prices and order item quantities must be positive.
- `unit_price` records the price at the time of purchase, even if the product price changes later.

## 7. Schema Change History

| Version | Description |
|---|---|
| V1 | Create users table |
| V2 | Create products table |
| V3 | Create orders table |
| V4 | Create order_items table |

## 8. Related Application Classes

| Database Table | Java Entity | Repository |
|---|---|---|
| `users` | `User.java` | `UserRepository.java` |
| `products` | `Product.java` | `ProductRepository.java` |
| `orders` | `Order.java` | `OrderRepository.java` |
| `order_items` | `OrderItem.java` | `OrderItemRepository.java` |

## 9. Open Questions

- Should users be soft-deleted?
- Which order statuses are valid?
- Should product deletion be restricted when order history exists?
- Which additional indexes are needed based on actual query performance?

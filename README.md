# AI Expense Tracker

A beginner-friendly full-stack Expense Tracker web application built with Spring Boot, Spring Data JPA, MySQL, and a lightweight AI layer for categorization, predictions, and insights. The UI is plain HTML/CSS/JS.

## Features

- Add income and expense transactions
- Edit and delete transactions
- View all transactions in a table
- Track expenses by category
- View automatic balance calculation
- View monthly expense summary
- AI category suggestion (keyword-based)
- AI monthly expense prediction (simple regression over monthly totals)
- Unusual spending alerts + smart insights

## Project Structure

```text
src/main/java/com/example/expensetracker
|-- config
|-- controller
|-- dto
|-- ai
|-- model
|-- repository
`-- service
```

## Database Table

The application uses a `transactions` table with these fields:

- `id`
- `title`
- `category`
- `type`
- `amount`
- `date`
- `description`

## MySQL Setup

1. Install MySQL and make sure it is running.
2. Update the database username and password in `src/main/resources/application.properties`.
3. The database `expense_tracker_db` will be created automatically if it does not exist.

## Run With Maven (MySQL)

```bash
mvn clean spring-boot:run
```

## Run With Maven (H2, No MySQL Needed)

This is useful if MySQL isn’t configured yet.

```bash
mvn clean spring-boot:run -Dspring-boot.run.profiles=h2
```

## Open the Application

- Home: `http://localhost:8080`
- Dashboard: `http://localhost:8080/dashboard`
- REST API base URL: `http://localhost:8080/transactions`
- AI endpoints:
  - `GET http://localhost:8080/ai/prediction`
  - `GET http://localhost:8080/ai/insights`
  - `POST http://localhost:8080/ai/categorize`

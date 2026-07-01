# Smart City Utility Grid Load Optimizer

A Java Swing-based application for real-time monitoring, simulation, and optimization of urban power grid loads across multiple zones and substations.

## Features

- **Real-Time Dashboard** — Live grid monitoring with zone topology visualization
- **Load Shedding Engine** — Intelligent load transfer planning when zones exceed capacity
- **Multi-Threaded Simulation** — Meter simulator generating realistic consumption patterns
- **Anomaly Detection** — Automatic identification of unusual load spikes
- **Renewable Energy Overlay** — Solar/wind generation tracking per zone
- **Weather Integration** — Weather-aware load forecasting
- **Analytics Dashboard** — Historical load trends, forecasting, and zone comparisons
- **Audit Logging** — Full operator action tracking
- **Operator Authentication** — Secure login with hashed passwords

## Tech Stack

| Layer | Technology |
|-------|-----------|
| Language | Java 17+ |
| UI Framework | Java Swing |
| Database | MySQL |
| Connection Pool | HikariCP |
| Build Tool | Maven |
| Logging | SLF4J + Logback |

## Project Structure

```
src/main/java/com/smartcity/grid/
├── App.java                  # Application entry point
├── config/                   # Database configuration
├── dao/                      # Data Access Objects (CRUD)
├── model/                    # Domain models (Zone, Meter, Alert, etc.)
├── service/                  # Business logic & simulation
├── ui/                       # Swing UI panels & dialogs
└── util/                     # Utilities (hashing, gradients, regression)

src/main/resources/
├── db.properties             # Database connection settings
├── schema.sql                # Database schema
├── seed_data.sql             # Initial data
└── logback.xml               # Logging configuration
```

## Setup

### Prerequisites
- Java 17 or higher
- MySQL 8.0+
- Maven 3.8+

### Database Setup
1. Create a MySQL database
2. Run `src/main/resources/schema.sql` to create tables
3. Run `src/main/resources/seed_data.sql` to populate initial data
4. Update `src/main/resources/db.properties` with your MySQL credentials

### Build & Run
```bash
# Build
mvn clean package

# Run
mvn exec:java -Dexec.mainClass="com.smartcity.grid.App"
```

## License

This project is for educational purposes.

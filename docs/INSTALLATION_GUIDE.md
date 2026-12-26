# Installation Guide

## Prerequisites

- **Java 17 LTS** (`JAVA_HOME` pointing to JDK 17)
- **Apache Maven 3.9+**
- **Node.js 20+ or 22 LTS** & **npm 10+**
- **MySQL 8.0** (running locally on port `3306`)

## Step-by-Step Setup

1. **Install backend dependencies & verify tests:**
   ```powershell
   cd backend
   $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
   mvn test
   ```

2. **Install frontend dependencies & build:**
   ```powershell
   cd frontend
   npm install
   npm run build
   ```

3. **Run Backend (MySQL 8.0):**
   ```powershell
   cd backend
   $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
   $env:DB_PASSWORD="<your-mysql-password>"
   $env:SPRING_PROFILES_ACTIVE="dev"
   mvn spring-boot:run
   ```

4. **Run Frontend:**
   ```powershell
   cd frontend
   npm start
   ```

5. Navigate to **http://localhost:4200** and log in with `admin` / `Admin@123` (or your configured `APP_ADMIN_PASSWORD`).

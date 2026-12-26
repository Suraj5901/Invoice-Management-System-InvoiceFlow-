# Database Setup Guide (MySQL 8.0)

1. Ensure MySQL 8.0 service (`MySQL80`) is running on `localhost:3306`.
2. Create the database:
   ```sql
   CREATE DATABASE invoice_management
     CHARACTER SET utf8mb4
     COLLATE utf8mb4_unicode_ci;
   ```
3. Configure environment variables (or copy `.env.example` to `.env`):
   - `DB_HOST=localhost`
   - `DB_PORT=3306`
   - `DB_NAME=invoice_management`
   - `DB_USERNAME=root`
   - `DB_PASSWORD=<your-password>`
4. **Automatic Migrations (Recommended):** Starting Spring Boot with `SPRING_PROFILES_ACTIVE=dev` automatically runs Flyway migrations `V1__init_schema.sql` and `V2__seed_reference_data.sql`.
5. **Manual Script Execution (Optional):**
   ```powershell
   & "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p < database\schema.sql
   & "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p invoice_management < database\seed_dev.sql
   ```
6. **Note on Sample Credentials:** User accounts are never stored in SQL files with hardcoded plaintext passwords. `DataInitializer` hashes passwords using BCrypt (cost 12) on first startup in `dev`/`h2` profiles.

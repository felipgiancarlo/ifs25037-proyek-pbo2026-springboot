# SmartCanteen (`ifs25037-proyek-pbo2026-springboot`)

Aplikasi web **SmartCanteen** berbasis **Spring Boot 4.1.2**, **Vaadin 25.3.4**, **PostgreSQL JDBC**, **Clean Architecture**, dan **Delcom OpenAI-compatible AI API**, dilengkapi pipeline CI/CD **Jenkins + Trivy + SonarQube + JaCoCo 100%**.

## Struktur Clean Architecture
- `domain/` — Entity (`User`, `WasteRecord`, `FoodCategory`, `MealSession`, `WeatherCondition`, `WasteRiskLevel`, `SortOption`, `WasteSummary`, `PortionForecast`, `AiWasteRecommendation`), exception domain, `PasswordHasher`, dan interface repository/AI port.
- `usecase/` — `AuthUseCase`, `UserUseCase`, `WasteUseCase` (CRUD, KPI summary, Weighted Moving Average prediction, CSV export), dan `WasteAiUseCase`.
- `adapter/` — JDBC repositories (`SchemaInitializer`, `JdbcUserRepository`, `JdbcWasteRecordRepository`), In-Memory repositories, `OpenAiCanteenService` (Delcom AI), `InMemoryCanteenAiService`, `FileStorage`, `WastePresenter`.
- `config/` — `AppConfig` (Composition Root, root admin seeder, static `/uploads/**` handler).
- `framework/` — `AuthSession` + Vaadin views (`LoginView`, `RegisterView`, `MainLayout`, `DashboardView`, `PredictionView`, `ProfileView`, `UsersView`, `UserRecordsView`).

## Cara Menjalankan Lokal
1. Buat database PostgreSQL:
   ```sql
   CREATE DATABASE proyek_pbo2026_smartcanteen;
   ```
2. Salin `.env.example` ke `.env` dan isi `OPENAI_KEY` dengan API key Delcom Anda:
   ```env
   OPENAI_ENDPOINT=https://delcom.org/api/v1
   OPENAI_KEY=<API_KEY_DELCOM_ANDA>
   OPENAI_MODEL=delcom-gpt
   ```
3. Jalankan pengujian & verifikasi JaCoCo 100% coverage:
   ```powershell
   .\mvnw.cmd clean verify
   ```
4. Jalankan aplikasi:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
   Buka `http://localhost:8080`. Akun koordinator default (`ADMIN`) berasal dari `ROOT_USERNAME` / `ROOT_PASSWORD` pada `.env`.

# B22_IT_Group_48 - QA Training App Automation

Automated API and UI BDD test suite for the QA Training App built with Java 21, Maven, Cucumber BDD, JUnit 5 Platform Suite, and Playwright.

## Team Module Allocation

| Module | Member Name | Index No. | Feature Package |
| --- | --- | --- | --- |
| M1 - Admin Category Management | Siriwardhana C.R.H.P.E.R. | 224229M | `m1_categories` |
| M2 - Registration, Category Lookup & Client Catalog | Chamod A.V.G.B. | 224026M | `m2_reg_catalog` |
| M3 - Admin Plant Management | Umayangi K.A.S. | 224201V | `m3_plants` |
| M4 - Inventory & Sales Management | Weerasinghe M.S.C. | 224210X | `m4_inv_sales` |
| M5 - User Administration, Dashboard & Health | Hansinee R.A.I. | 224233U | `m5_users_dash` |
| M6 - Client Purchasing & Account Information | Dulshan M.M.S. | 224046A | `m6_purchasing` |

## Prerequisites

- Java 21 JDK
- Maven 3.9+
- Google Chrome (or Playwright Chromium installed via `mvn exec:java -e -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.args="install chromium"`)
- QA Training App running at `http://localhost:8080` (or pass `-Dbase.url=<url>`)

## Running Tests

Run all tests:

```bash
mvn test
```

Run passing regression suite (excluding scenarios tagged `@known-bug`):

```bash
mvn test -Dcucumber.filter.tags="not @known-bug"
```

Run a single module (for example Module 6):

```bash
mvn test -Dtest=M6PurchasingSuite
```

Or filter by module tag:

```bash
mvn test -Dcucumber.filter.tags="@m6"
```

Run UI tests with a visible browser window:

```bash
mvn test -Dheadless=false -Dcucumber.filter.tags="@m6 and @ui"
```

Override base URL or credentials:

```bash
mvn test -Dbase.url=http://localhost:8080 -Dadmin.user=admin -Dadmin.pass=Admin@123
```

## Reports

After execution, Cucumber generates HTML and JSON reports at:

- `target/cucumber-reports/cucumber.html`
- `target/cucumber-reports/cucumber.json`

Failed `@ui` scenarios automatically attach full-page PNG screenshots to the Cucumber report.

## Git Branch & PR Workflow

1. Pull latest `dev`:
   ```bash
   git checkout dev
   git pull origin dev
   ```
2. Create a feature branch for your module:
   ```bash
   git checkout -b feature/mX-<short-name>
   ```
3. Implement your `.feature` files, page objects, step definitions, and module runner under your module package (`m1_categories` .. `m6_purchasing`).
4. Verify your tests locally and open a Pull Request into `dev`.

## CI/CD Pipeline (GitHub Actions)

The repository includes `.github/workflows/ci.yml`, which runs automatically on every push and Pull Request targeting `dev` or `main`:

1. **Build and Cucumber Dry-Run**: Compiles the Java 21 test suite and verifies all Gherkin feature steps bind cleanly without duplicates or missing definitions.
2. **Full E2E Regression (MySQL + Playwright)**: Spins up a MySQL 8.0 service container, downloads `qa-training-app.jar` from GitHub Release `app-v2.2`, starts the app on `http://127.0.0.1:8080`, runs the headless Playwright regression suite (`not @known-bug`), audits `@known-bug` scenarios, and uploads `regression.html` and `known-bugs.html` as workflow artifacts.

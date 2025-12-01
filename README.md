# AMX AI Generated API Contract & Schema Validation Tests

AI-generated RestAssured tests for validating API contracts and schemas against Swagger/OpenAPI specifications.

## Overview

This repository contains automatically generated API tests that validate:
- ✅ API contract adherence (request/response schemas)
- ✅ Schema validation (field types, required fields, enums)
- ✅ Success and error response structures
- ✅ Authentication and authorization

## Project Structure

```
amx-ai-generated-api-contract-schema-validation-tests/
├── pom.xml                          # Maven configuration
├── testng.xml                       # TestNG suite configuration
├── src/
│   └── test/
│       ├── java/
│       │   └── com/
│       │       └── angelone/
│       │           └── api/
│       │               └── tests/
│       │                   ├── admin/     # Admin API tests
│       │                   ├── user/      # User API tests
│       │                   └── public/    # Public API tests
│       └── resources/
│           └── config.properties    # Test configuration
└── .github/
    └── workflows/
        └── run-tests.yml            # CI/CD workflow
```

## Prerequisites

- Java 11 or higher
- Maven 3.6+
- Access tokens for API authentication

## Setup

### 1. Clone the Repository

```bash
git clone https://github.com/angel-one/amx-ai-generated-api-contract-schema-validation-tests.git
cd amx-ai-generated-api-contract-schema-validation-tests
```

### 2. Set Environment Variables

```bash
# For Admin API tests
export ADMIN_TOKEN="your-s2s-admin-token"

# For User API tests
export ACCESS_TOKEN="your-user-access-token"

# Optional: Override base URL
export BASE_URL="https://api.angelone.in"
export ENVIRONMENT="UAT"
```

### 3. Install Dependencies

```bash
mvn clean install -DskipTests
```

## Running Tests

### Run All Tests

```bash
mvn clean test
```

### Run Admin Tests Only

```bash
mvn clean test -Padmin
```

### Run User Tests Only

```bash
mvn clean test -Puser
```

### Run Smoke Tests

```bash
mvn clean test -Psmoke
```

### Run Specific Test Class

```bash
mvn clean test -Dtest=Post_AdminBatchV2Placeorder_Test
```

## Test Organization

Tests are organized by API type:

- **`admin/`** - Admin APIs requiring S2S token authentication
- **`user/`** - User APIs requiring SSO + MPIN authentication
- **`public/`** - Public APIs with no authentication

## Test Naming Convention

Format: `{Method}_{Path}_Test.java`

Examples:
- `Post_AdminBatchV2Placeorder_Test.java`
- `Get_UserProfile_Test.java`
- `Put_OrderModify_Test.java`

## TestNG Groups

Tests are tagged with groups for selective execution:

```java
@Test(groups = {"admin", "smoke"})
public void testSuccessContract() {
    // Test implementation
}
```

Available groups:
- `admin` - Admin API tests
- `user` - User API tests
- `public` - Public API tests
- `smoke` - Smoke tests (critical paths)
- `regression` - Full regression suite

## Configuration

### config.properties

Located at `src/test/resources/config.properties`:

```properties
base.url.uat=https://uat-api.angelone.in
base.url.cug=https://cug-api.angelone.in
base.url.prod=https://api.angelone.in

timeout.default=30000
retry.count=2
```

### Environment Variables

| Variable | Description | Required |
|----------|-------------|----------|
| `ADMIN_TOKEN` | S2S admin token | For admin tests |
| `ACCESS_TOKEN` | User access token | For user tests |
| `BASE_URL` | API base URL | Optional (defaults to prod) |
| `ENVIRONMENT` | Environment name | Optional (UAT/CUG/PROD) |

## CI/CD Integration

### GitHub Actions

Tests run automatically on:
- Pull requests to `main` or `develop`
- Pushes to `main`

See `.github/workflows/run-tests.yml` for configuration.

### Running in CI

```yaml
- name: Run API Tests
  env:
    ADMIN_TOKEN: ${{ secrets.ADMIN_TOKEN }}
    ACCESS_TOKEN: ${{ secrets.ACCESS_TOKEN }}
  run: mvn clean test
```

## Test Reports

After running tests, reports are generated in:
- `target/surefire-reports/` - TestNG XML reports
- `target/surefire-reports/index.html` - HTML report

## Dependencies

- **RestAssured 5.4.0** - API testing framework
- **TestNG 7.9.0** - Test framework
- **Hamcrest 2.2** - Assertion matchers
- **Jackson 2.16.0** - JSON processing
- **ExtentReports 5.1.1** - Test reporting

## Contributing

This repository contains AI-generated tests. To add new tests:

1. Use the test generator to create new test files
2. Place them in the appropriate directory (admin/user/public)
3. Add TestNG group annotations
4. Create a PR for review

## Troubleshooting

### Tests Fail with 401/403

- Verify your `ADMIN_TOKEN` or `ACCESS_TOKEN` is valid
- Check token hasn't expired
- Ensure correct token type for API (admin vs user)

### Tests Fail with Connection Timeout

- Check `BASE_URL` is correct
- Verify network connectivity
- Increase timeout in `config.properties`

### Maven Build Fails

- Ensure Java 11+ is installed: `java -version`
- Clear Maven cache: `mvn clean`
- Update dependencies: `mvn clean install -U`

## Support

For issues or questions:
- Create an issue in this repository
- Contact the API testing team

## License

Internal use only - Angel One

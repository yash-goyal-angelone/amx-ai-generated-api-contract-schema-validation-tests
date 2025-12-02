package com.angelone.api.tests.user;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.Arrays;
import java.util.List;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_ReportsV1Getbansymbols_Test {

    private static String accessToken;

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";

        // TODO: Perform user login (SSO + MPIN)
        // // Step 1: SSO login to get NTT token
        // // Step 2: MPIN login with NTT token to get access token

        // OR: Use environment variable for quick testing
        accessToken = System.getProperty("ACCESS_TOKEN", "YOUR_TOKEN_HERE");
    }

    /**
     * Helper to build a valid request payload.
     * The API expects a plain string (e.g., a trading symbol) as the body.
     */
    private String buildPayload(String symbol) {
        return symbol;
    }

    /**
     * Success case – send a realistic trading symbol and validate contract.
     */
    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        String payload = buildPayload("INFY-EQ");

        given()
                .contentType(ContentType.TEXT)
                .accept(ContentType.TEXT)
                .header("Authorization", "Bearer " + accessToken)
                .body(payload)
        .when()
                .post("/reports/v1/getBanSymbols")
        .then()
                .statusCode(200)
                .contentType(ContentType.TEXT)
                .body(not(emptyOrNullString()))
                // basic contract: response is a pipe‑separated string of symbols
                .body(matchesPattern("([A-Z0-9_\\^]+\\|)+"));
    }

    /**
     * Minimal valid request – only required field (the string itself).
     */
    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        String payload = buildPayload("SBIN-EQ");

        given()
                .contentType(ContentType.TEXT)
                .accept(ContentType.TEXT)
                .header("Authorization", "Bearer " + accessToken)
                .body(payload)
        .when()
                .post("/reports/v1/getBanSymbols")
        .then()
                .statusCode(200)
                .contentType(ContentType.TEXT)
                .body(not(emptyOrNullString()));
    }

    /**
     * Enum‑like validation – the API accepts a set of known symbols.
     * Iterate over a few realistic symbols to ensure each is accepted.
     */
    @Test(groups = {"user", "smoke"})
    public void testEnumValidation() {
        List<String> symbols = Arrays.asList("INFY-EQ", "SBIN-EQ", "RELIANCE-EQ");

        for (String sym : symbols) {
            given()
                    .contentType(ContentType.TEXT)
                    .accept(ContentType.TEXT)
                    .header("Authorization", "Bearer " + accessToken)
                    .body(buildPayload(sym))
            .when()
                    .post("/reports/v1/getBanSymbols")
            .then()
                    .statusCode(200)
                    .contentType(ContentType.TEXT)
                    .body(not(emptyOrNullString()));
        }
    }

    /**
     * 400 Bad Request – send malformed payload (empty string) and verify contract.
     */
    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        String malformedPayload = ""; // empty body is not a valid symbol

        given()
                .contentType(ContentType.TEXT)
                .accept(ContentType.TEXT)
                .header("Authorization", "Bearer " + accessToken)
                .body(malformedPayload)
        .when()
                .post("/reports/v1/getBanSymbols")
        .then()
                .statusCode(400)
                .contentType(ContentType.TEXT)
                .body(not(emptyOrNullString()))
                // Example error format from swagger: "358|2|0018|Error"
                .body(matchesPattern("([0-9]+\\|)+"));
    }

    /**
     * 403 Unauthorized – omit or use an invalid token.
     */
    @Test(groups = {"user", "smoke"})
    public void testErrorResponse403() {
        String payload = buildPayload("INFY-EQ");

        given()
                .contentType(ContentType.TEXT)
                .accept(ContentType.TEXT)
                // Intentionally wrong token
                .header("Authorization", "Bearer INVALID_TOKEN")
                .body(payload)
        .when()
                .post("/reports/v1/getBanSymbols")
        .then()
                .statusCode(403)
                .contentType(ContentType.TEXT)
                .body(not(emptyOrNullString()))
                // Assuming error follows same pipe‑delimited pattern
                .body(matchesPattern("([0-9]+\\|)+"));
    }
}
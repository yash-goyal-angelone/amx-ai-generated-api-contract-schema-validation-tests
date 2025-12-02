package com.angelone.api.tests.user;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_ReportsV1Getexchangemessage_Test {

    private static String accessToken;

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";

        // TODO: Perform user login (SSO + MPIN) to obtain a valid access token
        // // Step 1: SSO login to get NTT token
        // // Step 2: MPIN login with NTT token to get access token

        // For quick local runs you can pass the token as a JVM argument:
        // -DACCESS_TOKEN=eyJhbGciOiJIUzI1NiIsInR5cCI6...
        accessToken = System.getProperty("ACCESS_TOKEN", "YOUR_TOKEN_HERE");
    }

    /**
     * Helper that builds a minimal valid payload.
     * According to the contract the body is a plain string.
     */
    private String buildValidPayload() {
        // Using a realistic trading‑related keyword as the payload
        return "INFY-EQ";
    }

    /**
     * Helper that builds an alternative valid payload to exercise enum‑like values.
     */
    private String buildAlternativePayload(String value) {
        return value;
    }

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(buildValidPayload())
        .when()
                .post("/reports/v1/getExchangeMessage")
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                // The response schema is a simple string, so we just assert it is present and of type String
                .body(notNullValue())
                .body(instanceOf(String.class));
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        // The request only needs the string payload – nothing else is mandatory.
        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(buildValidPayload())
        .when()
                .post("/reports/v1/getExchangeMessage")
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body(notNullValue())
                .body(instanceOf(String.class));
    }

    @Test(groups = {"user", "smoke"})
    public void testEnumValidation() {
        // The API treats the payload as a free‑form string, but we can still verify that
        // typical enum‑like values are accepted.
        String[] enumValues = {"BUY", "SELL", "LIMIT", "MARKET"};
        for (String val : enumValues) {
            given()
                    .contentType(ContentType.JSON)
                    .header("Authorization", "Bearer " + accessToken)
                    .body(buildAlternativePayload(val))
            .when()
                    .post("/reports/v1/getExchangeMessage")
            .then()
                    .statusCode(200)
                    .contentType(ContentType.JSON)
                    .body(notNullValue())
                    .body(instanceOf(String.class));
        }
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        // Send a malformed JSON (e.g., a number instead of a string) to trigger a 400.
        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + accessToken)
                .body(12345)   // invalid payload type
        .when()
                .post("/reports/v1/getExchangeMessage")
        .then()
                .statusCode(400)
                .contentType(ContentType.JSON)
                // Assuming the error response contains a field named "error"
                .body("error", notNullValue())
                .body("error", instanceOf(String.class));
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse403() {
        // Omit the Authorization header to simulate an unauthorized request.
        given()
                .contentType(ContentType.JSON)
                .body(buildValidPayload())
        .when()
                .post("/reports/v1/getExchangeMessage")
        .then()
                .statusCode(403)
                .contentType(ContentType.JSON)
                // Assuming the 403 response contains a field named "message"
                .body("message", notNullValue())
                .body("message", instanceOf(String.class));
    }
}
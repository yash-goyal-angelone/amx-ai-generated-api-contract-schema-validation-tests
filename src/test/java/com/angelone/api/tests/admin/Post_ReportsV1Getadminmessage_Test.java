package com.angelone.api.tests.user;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_ReportsV1Getadminmessage_Test {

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
     * Helper that builds a valid request payload.
     * According to the contract the payload is a plain JSON string.
     */
    private String buildValidPayload() {
        // Using a realistic admin message pattern
        return "Admin message generated at " + System.currentTimeMillis();
    }

    /**
     * Helper that builds an invalid payload (e.g., JSON object instead of plain string)
     */
    private Map<String, Object> buildInvalidPayload() {
        Map<String, Object> map = new HashMap<>();
        map.put("invalid", 12345);
        return map;
    }

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        String payload = buildValidPayload();

        given()
                .contentType(ContentType.JSON)
                .auth().oauth2(accessToken)
                .body('"' + payload + '"') // send as JSON string literal
        .when()
                .post("/reports/v1/getAdminMessage")
        .then()
                .assertThat()
                .statusCode(200)
                .contentType(ContentType.JSON)
                // response schema is a simple string, verify it's present and of type String
                .body(notNullValue())
                .body(instanceOf(String.class));
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        // The request only needs the string payload – already minimal
        String payload = "Minimal admin message";

        given()
                .contentType(ContentType.JSON)
                .auth().oauth2(accessToken)
                .body('"' + payload + '"')
        .when()
                .post("/reports/v1/getAdminMessage")
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body(notNullValue())
                .body(instanceOf(String.class));
    }

    @Test(groups = {"user", "smoke"})
    public void testEnumValidation() {
        // Although the contract does not define enums, we can still verify that
        // different string values are accepted.
        String[] sampleMessages = {
                "INFO: System maintenance scheduled",
                "WARN: High latency detected",
                "ERROR: Unexpected shutdown"
        };

        for (String msg : sampleMessages) {
            given()
                    .contentType(ContentType.JSON)
                    .auth().oauth2(accessToken)
                    .body('"' + msg + '"')
            .when()
                    .post("/reports/v1/getAdminMessage")
            .then()
                    .statusCode(200)
                    .contentType(ContentType.JSON)
                    .body(equalTo(msg));
        }
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        // Send a malformed JSON (object instead of plain string) to trigger 400
        Map<String, Object> invalidPayload = buildInvalidPayload();

        given()
                .contentType(ContentType.JSON)
                .auth().oauth2(accessToken)
                .body(invalidPayload)
        .when()
                .post("/reports/v1/getAdminMessage")
        .then()
                .statusCode(400)
                .contentType(ContentType.JSON)
                // Assuming error response contains a field "error" with a message
                .body("error", notNullValue())
                .body("error", instanceOf(String.class));
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse403() {
        // Omit the Authorization header to simulate unauthorized access
        String payload = buildValidPayload();

        given()
                .contentType(ContentType.JSON)
                .body('"' + payload + '"')
        .when()
                .post("/reports/v1/getAdminMessage")
        .then()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("error", notNullValue())
                .body("error", instanceOf(String.class));
    }
}
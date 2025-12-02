package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminFundsV2Getrmslimit_Test {

    private static String adminToken;

    @BeforeClass
    public void setup() {
        // Base URL of the Angel One admin API
        RestAssured.baseURI = "https://api.angelone.in";

        // TODO: Generate S2S admin token
        // s2sTokenGenerator tokenGen = new s2sTokenGenerator();
        // adminToken = tokenGen.generateToken1("YOUR_CLIENT_ID");

        // Fallback to system property / environment variable for quick testing
        adminToken = System.getProperty("ADMIN_TOKEN", "YOUR_TOKEN_HERE");
    }

    /**
     * Helper to build a fully populated, realistic request payload.
     */
    private Map<String, Object> buildValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("exchange", "NSE");
        payload.put("product", "DELIVERY");
        payload.put("segment", "EQUITY");
        return payload;
    }

    /**
     * Helper to build a minimal payload (all fields optional in the contract).
     */
    private Map<String, Object> buildMinimalPayload() {
        return new HashMap<>(); // empty JSON object
    }

    /**
     * Helper to build a payload with alternative valid enum values.
     */
    private Map<String, Object> buildAlternativePayload(String exchange, String product, String segment) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("exchange", exchange);
        payload.put("product", product);
        payload.put("segment", segment);
        return payload;
    }

    /**
     * SUCCESS – full contract validation for a typical request.
     */
    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", "C123456")
                .header("X-Gm-Id", "GM001")
                .header("X-UserType", "ADMIN")
                .header("X-SourceID", "SYSTEM")
                .header("X-ClientLocalIP", "10.0.0.1")
                .header("X-ClientPublicIP", "203.0.113.5")
                .header("X-MACAddress", "00-14-22-01-23-45")
                .header("X-Request-Id", "req-" + System.currentTimeMillis())
                .header("X-SystemInfo", "Linux")
                .header("X-Location", "IN")
                .header("X-AppID", "ADMIN_APP")
                .header("X-Client-Id", "C123456")
                .body(buildValidPayload())
        .when()
                .post("/admin/funds/v2/getRMSLimit")
        .then()
                .assertThat()
                .statusCode(200)
                .contentType(ContentType.JSON)
                // top‑level contract
                .body("status", equalTo(true))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", notNullValue())
                // a few numeric fields inside data
                .body("data.cashDeposit", notNullValue())
                .body("data.cashDeposit", instanceOf(Number.class))
                .body("data.fundsAvailable", notNullValue())
                .body("data.fundsAvailable", instanceOf(Number.class))
                .body("data.netAvailableFunds", notNullValue())
                .body("data.netAvailableFunds", instanceOf(Number.class));
    }

    /**
     * SUCCESS – minimal payload (no body fields) should still be accepted
     * because all request fields are optional according to the contract.
     */
    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", "C123456")
                .header("X-Gm-Id", "GM001")
                .body(buildMinimalPayload())
        .when()
                .post("/admin/funds/v2/getRMSLimit")
        .then()
                .assertThat()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", equalTo(true))
                .body("data", notNullValue());
    }

    /**
     * SUCCESS – validate that the API accepts all documented enum values
     * for exchange, product and segment.
     */
    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        String[][] validCombos = {
                {"NSE", "DELIVERY", "EQUITY"},
                {"BSE", "INTRADAY", "EQUITY"},
                {"NFO", "MARGIN", "FO"},
                {"MCX", "DELIVERY", "COMMODITY"}
        };

        for (String[] combo : validCombos) {
            given()
                    .contentType(ContentType.JSON)
                    .header("Authorization", "Bearer " + adminToken)
                    .header("X-Client-Id", "C123456")
                    .header("X-Gm-Id", "GM001")
                    .body(buildAlternativePayload(combo[0], combo[1], combo[2]))
            .when()
                    .post("/admin/funds/v2/getRMSLimit")
            .then()
                    .assertThat()
                    .statusCode(200)
                    .contentType(ContentType.JSON)
                    .body("status", equalTo(true))
                    .body("data", notNullValue());
        }
    }

    /**
     * FAILURE – malformed request (missing required header X-Client-Id) should
     * result in a 400 Bad Request with the documented error contract.
     */
    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                // Intentionally omit X-Client-Id
                .header("X-Gm-Id", "GM001")
                .body(buildValidPayload())
        .when()
                .post("/admin/funds/v2/getRMSLimit")
        .then()
                .assertThat()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data", nullValue());
    }

    /**
     * FAILURE – unauthorized request (invalid or missing token) should
     * return 403 Forbidden with the documented error contract.
     */
    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        given()
                .contentType(ContentType.JSON)
                // Use an obviously invalid token
                .header("Authorization", "Bearer INVALID_TOKEN")
                .header("X-Client-Id", "C123456")
                .header("X-Gm-Id", "GM001")
                .body(buildValidPayload())
        .when()
                .post("/admin/funds/v2/getRMSLimit")
        .then()
                .assertThat()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data", nullValue());
    }
}
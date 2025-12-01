package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminFundsV2Updatelimits_Test {

    private static String adminToken;

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";

        // TODO: Generate S2S admin token
        // s2sTokenGenerator tokenGen = new s2sTokenGenerator();
        // adminToken = tokenGen.generateToken1("YOUR_CLIENT_ID");

        // OR: Use environment variable for quick testing
        adminToken = System.getProperty("ADMIN_TOKEN", "YOUR_TOKEN_HERE");
    }

    /**
     * Helper to build a fully populated valid request payload.
     */
    private Map<String, Object> buildValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("accountID", "MK9068");
        payload.put("amount", 1500.00);
        payload.put("exchSeg", "NSE");
        payload.put("product", "DELIVERY");
        payload.put("segment", "nse_cm");
        payload.put("type", "PAYIN");
        return payload;
    }

    /**
     * Helper to build a minimal payload containing only required fields.
     */
    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("accountID", "MK9068");
        payload.put("amount", 10);
        payload.put("exchSeg", "NSE");
        payload.put("product", "DELIVERY");
        payload.put("segment", "nse_cm");
        payload.put("type", "PAYIN");
        return payload;
    }

    /**
     * Common header map used for successful calls.
     */
    private Map<String, String> commonHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + adminToken);
        headers.put("X-Client-Id", "C123456");
        headers.put("X-Gm-Id", "GM001");
        headers.put("X-UserType", "ADMIN");
        headers.put("X-SourceID", "SYSTEM");
        headers.put("X-ClientLocalIP", "10.0.0.1");
        headers.put("X-ClientPublicIP", "203.0.113.5");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", UUID.randomUUID().toString());
        headers.put("X-SystemInfo", "Linux");
        headers.put("X-Location", "IN");
        headers.put("X-AppID", "ADMIN_APP");
        return headers;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> payload = buildValidPayload();

        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders())
                .body(payload)
        .when()
                .post("/admin/funds/v2/updateLimits")
        .then()
                .assertThat()
                .statusCode(200)
                .contentType(ContentType.JSON)
                // Top‑level fields
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                // Data array validation
                .body("data", notNullValue())
                .body("data", instanceOf(List.class))
                .body("data.size()", greaterThanOrEqualTo(0))
                .body("data[0].message", notNullValue())
                .body("data[0].status", notNullValue())
                // Type checks
                .body("status", instanceOf(Boolean.class))
                .body("message", instanceOf(String.class))
                .body("errorcode", instanceOf(String.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, Object> payload = buildMinimalPayload();

        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders())
                .body(payload)
        .when()
                .post("/admin/funds/v2/updateLimits")
        .then()
                .assertThat()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        List<String> validTypes = Arrays.asList("PAYIN", "PAYOUT", "MF", "IPO");
        for (String type : validTypes) {
            Map<String, Object> payload = buildValidPayload();
            payload.put("type", type);

            given()
                    .contentType(ContentType.JSON)
                    .headers(commonHeaders())
                    .body(payload)
            .when()
                    .post("/admin/funds/v2/updateLimits")
            .then()
                    .assertThat()
                    .statusCode(200)
                    .body("status", anyOf(is(true), is(false)))
                    .body("message", notNullValue())
                    .body("errorcode", notNullValue());
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        // Missing required field 'accountID'
        Map<String, Object> payload = new HashMap<>();
        payload.put("amount", 100);
        payload.put("exchSeg", "NSE");
        payload.put("product", "DELIVERY");
        payload.put("segment", "nse_cm");
        payload.put("type", "PAYIN");

        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders())
                .body(payload)
        .when()
                .post("/admin/funds/v2/updateLimits")
        .then()
                .assertThat()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("status", is(false))
                .body("message", notNullValue())
                .body("errorcode", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        Map<String, Object> payload = buildValidPayload();

        // Use an invalid token
        Map<String, String> badHeaders = new HashMap<>(commonHeaders());
        badHeaders.put("Authorization", "Bearer INVALID_TOKEN");

        given()
                .contentType(ContentType.JSON)
                .headers(badHeaders)
                .body(payload)
        .when()
                .post("/admin/funds/v2/updateLimits")
        .then()
                .assertThat()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("status", is(false))
                .body("message", notNullValue())
                .body("errorcode", notNullValue());
    }
}

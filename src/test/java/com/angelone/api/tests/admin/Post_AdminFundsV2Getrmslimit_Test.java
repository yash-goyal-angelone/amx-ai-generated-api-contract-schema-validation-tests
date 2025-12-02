package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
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

        // Fallback to system property / environment variable
        adminToken = System.getProperty("ADMIN_TOKEN", "YOUR_TOKEN_HERE");
    }

    /**
     * Helper to build a valid request payload.
     * Allows overriding specific fields for negative/edge cases.
     */
    private Map<String, Object> buildPayload(Map<String, Object> overrides) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("exchange", "NSE");
        payload.put("product", "DELIVERY");
        payload.put("segment", "EQUITY");

        if (overrides != null) {
            payload.putAll(overrides);
        }
        return payload;
    }

    /**
     * Common headers required for the admin API.
     */
    private Map<String, String> commonHeaders(String token) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", ContentType.JSON.toString());
        headers.put("Accept", ContentType.JSON.toString());
        headers.put("Authorization", "Bearer " + token);
        // Required custom headers
        headers.put("X-Client-Id", "C123456");
        headers.put("X-Gm-Id", "GM001");
        // Optional but realistic headers
        headers.put("X-UserType", "ADMIN");
        headers.put("X-SourceID", "WEB");
        headers.put("X-ClientLocalIP", "10.0.0.1");
        headers.put("X-ClientPublicIP", "203.0.113.5");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", "req-" + System.currentTimeMillis());
        headers.put("X-SystemInfo", "Linux;Java11");
        headers.put("X-Location", "Bangalore");
        headers.put("X-AppID", "ADMIN_PORTAL");
        return headers;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> payload = buildPayload(null);
        Map<String, String> headers = commonHeaders(adminToken);

        given()
                .headers(headers)
                .body(payload)
        .when()
                .post("/admin/funds/v2/getRMSLimit")
        .then()
                .assertThat()
                .statusCode(200)
                .contentType(ContentType.JSON)
                // Top‑level fields
                .body("status", equalTo(true))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                // Data object existence
                .body("data", notNullValue())
                // Validate a few numeric fields inside data
                .body("data.DCdsSpreadBenefit", notNullValue())
                .body("data.DCdsSpreadBenefit", instanceOf(Number.class))
                .body("data.cashDeposit", notNullValue())
                .body("data.cashDeposit", instanceOf(Number.class))
                .body("data.fundsAvailable", notNullValue())
                .body("data.fundsAvailable", instanceOf(Number.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        // The request schema has no mandatory fields beyond the three strings,
        // but we will send only those three with minimal valid values.
        Map<String, Object> payload = buildPayload(null);
        Map<String, String> headers = commonHeaders(adminToken);

        given()
                .headers(headers)
                .body(payload)
        .when()
                .post("/admin/funds/v2/getRMSLimit")
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", equalTo(true))
                .body("data", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumAndValueVariations() {
        // Although the request does not contain enums, we can vary the values
        // for exchange, product and segment to ensure all accepted combos work.
        String[] exchanges = {"NSE", "BSE", "NFO", "MCX"};
        String[] products   = {"DELIVERY", "INTRADAY", "MARGIN"};
        String[] segments   = {"EQUITY", "FO", "COMMODITY"};

        for (String ex : exchanges) {
            for (String pr : products) {
                for (String seg : segments) {
                    Map<String, Object> overrides = new HashMap<>();
                    overrides.put("exchange", ex);
                    overrides.put("product", pr);
                    overrides.put("segment", seg);
                    Map<String, Object> payload = buildPayload(overrides);
                    Map<String, String> headers = commonHeaders(adminToken);

                    given()
                            .headers(headers)
                            .body(payload)
                    .when()
                            .post("/admin/funds/v2/getRMSLimit")
                    .then()
                            .statusCode(anyOf(is(200), is(400))) // some combos may be invalid
                            .contentType(ContentType.JSON);
                }
            }
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponseBadRequest() {
        // Missing required header X-Client-Id
        Map<String, Object> payload = buildPayload(null);
        Map<String, String> headers = commonHeaders(adminToken);
        headers.remove("X-Client-Id"); // simulate client error

        given()
                .headers(headers)
                .body(payload)
        .when()
                .post("/admin/funds/v2/getRMSLimit")
        .then()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponseForbidden() {
        // Use an invalid/expired token
        String invalidToken = "invalid-token-" + System.currentTimeMillis();
        Map<String, Object> payload = buildPayload(null);
        Map<String, String> headers = commonHeaders(invalidToken);

        given()
                .headers(headers)
                .body(payload)
        .when()
                .post("/admin/funds/v2/getRMSLimit")
        .then()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponseInternalServerError() {
        // Force a server error by sending a malformed JSON (e.g., wrong data type)
        Map<String, String> headers = commonHeaders(adminToken);
        String malformedJson = "{\"exchange\":123,\"product\":true,\"segment\":null}";

        given()
                .headers(headers)
                .contentType(ContentType.JSON)
                .body(malformedJson)
        .when()
                .post("/admin/funds/v2/getRMSLimit")
        .then()
                .statusCode(500)
                .contentType(ContentType.JSON)
                .body("status", equalTo(false))
                .body("errorcode", equalTo("500"))
                .body("message", containsString("Call API"));
    }
}
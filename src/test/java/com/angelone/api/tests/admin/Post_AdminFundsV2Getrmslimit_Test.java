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
        RestAssured.baseURI = "https://api.angelone.in";

        // TODO: Generate S2S admin token
        // s2sTokenGenerator tokenGen = new s2sTokenGenerator();
        // adminToken = tokenGen.generateToken1("YOUR_CLIENT_ID");

        // OR: Use environment variable for quick testing
        adminToken = System.getProperty("ADMIN_TOKEN", "YOUR_TOKEN_HERE");
    }

    /**
     * Helper to build a request payload. Allows overriding any field.
     */
    private Map<String, Object> buildRequestPayload(Map<String, Object> overrides) {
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
    private Map<String, String> commonHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("X-Client-Id", "C123456");
        headers.put("X-Gm-Id", "GM001");
        headers.put("X-UserType", "ADMIN");
        headers.put("X-SourceID", "ADMIN_PORTAL");
        headers.put("X-ClientLocalIP", "10.0.0.1");
        headers.put("X-ClientPublicIP", "203.0.113.5");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", "req-" + System.currentTimeMillis());
        headers.put("X-SystemInfo", "Linux;Java11");
        headers.put("X-Location", "IN");
        headers.put("X-AppID", "ADMIN_APP");
        headers.put("Authorization", "Bearer " + adminToken);
        return headers;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> payload = buildRequestPayload(null);

        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders())
                .body(payload)
        .when()
                .post("/admin/funds/v2/getRMSLimit")
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", notNullValue())
                // Validate a few numeric fields exist and are numbers
                .body("data.DCdsSpreadBenefit", notNullValue())
                .body("data.DCdsSpreadBenefit", instanceOf(Number.class))
                .body("data.cashDeposit", notNullValue())
                .body("data.cashDeposit", instanceOf(Number.class))
                .body("data.fundsAvailable", notNullValue())
                .body("data.fundsAvailable", instanceOf(Number.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        // Only send the three fields defined in the request schema
        Map<String, Object> payload = new HashMap<>();
        payload.put("exchange", "BSE");
        payload.put("product", "INTRADAY");
        payload.put("segment", "EQUITY");

        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders())
                .body(payload)
        .when()
                .post("/admin/funds/v2/getRMSLimit")
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data", notNullValue())
                .body("data.fundsForTrading", notNullValue())
                .body("data.fundsForTrading", instanceOf(Number.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        // Test each allowed value for exchange, product and segment
        String[] exchanges = {"NSE", "BSE", "NFO", "MCX"};
        String[] products   = {"DELIVERY", "INTRADAY", "MARGIN"};
        String[] segments   = {"EQUITY", "nse_cm", "bse_cm", "nfo_fo", "mcx_fo"};

        for (String ex : exchanges) {
            for (String pr : products) {
                for (String seg : segments) {
                    Map<String, Object> payload = new HashMap<>();
                    payload.put("exchange", ex);
                    payload.put("product", pr);
                    payload.put("segment", seg);

                    given()
                            .contentType(ContentType.JSON)
                            .headers(commonHeaders())
                            .body(payload)
                    .when()
                            .post("/admin/funds/v2/getRMSLimit")
                    .then()
                            .assertThat()
                            .statusCode(anyOf(is(200), is(400))) // some combos may be invalid, accept 400 as well
                            .body("status", notNullValue());
                }
            }
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        // Send malformed payload (missing required header X-Client-Id)
        Map<String, String> badHeaders = new HashMap<>(commonHeaders());
        badHeaders.remove("X-Client-Id");

        Map<String, Object> payload = new HashMap<>();
        payload.put("exchange", "NSE");
        // intentionally omit product and segment to cause validation error

        given()
                .contentType(ContentType.JSON)
                .headers(badHeaders)
                .body(payload)
        .when()
                .post("/admin/funds/v2/getRMSLimit")
        .then()
                .assertThat()
                .statusCode(400)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data", nullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        // Use an invalid/expired token
        Map<String, String> authHeaders = commonHeaders();
        authHeaders.put("Authorization", "Bearer INVALID_TOKEN");

        Map<String, Object> payload = buildRequestPayload(null);

        given()
                .contentType(ContentType.JSON)
                .headers(authHeaders)
                .body(payload)
        .when()
                .post("/admin/funds/v2/getRMSLimit")
        .then()
                .assertThat()
                .statusCode(403)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data", nullValue());
    }
}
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
    private static final String BASE_PATH = "/admin/funds/v2/getRMSLimit";

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";

        // TODO: Generate S2S admin token
        // s2sTokenGenerator tokenGen = new s2sTokenGenerator();
        // adminToken = tokenGen.generateToken1("YOUR_CLIENT_ID");

        // OR: Use environment variable for quick testing
        adminToken = System.getProperty("ADMIN_TOKEN", "YOUR_TOKEN_HERE");
    }

    private Map<String, String> getHeaders(String token) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + token);
        headers.put("X-Client-Id", "C123456");
        headers.put("X-Gm-Id", "GM001");
        headers.put("X-UserType", "ADMIN");
        headers.put("X-SourceID", "SYSTEM");
        headers.put("X-ClientLocalIP", "10.0.0.1");
        headers.put("X-ClientPublicIP", "203.0.113.5");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", "req-" + System.currentTimeMillis());
        headers.put("X-SystemInfo", "Linux");
        headers.put("X-Location", "IN");
        headers.put("X-AppID", "ADMIN_APP");
        return headers;
    }

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("exchange", "NSE");
        payload.put("product", "DELIVERY");
        payload.put("segment", "EQUITY");
        return payload;
    }

    private Map<String, Object> buildInvalidPayload() {
        Map<String, Object> payload = new HashMap<>();
        // exchange should be string, provide number to trigger validation error
        payload.put("exchange", 123);
        payload.put("product", "DELIVERY");
        payload.put("segment", "EQUITY");
        return payload;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        given()
                .headers(getHeaders(adminToken))
                .contentType(ContentType.JSON)
                .body(buildValidPayload())
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("errorcode", nullValue())
                .body("message", equalTo("SUCCESS"))
                .body("data", notNullValue())
                // validate a few numeric fields exist and are numbers
                .body("data.DCdsSpreadBenefit", notNullValue())
                .body("data.DCdsSpreadBenefit", instanceOf(Number.class))
                .body("data.cashDeposit", notNullValue())
                .body("data.cashDeposit", instanceOf(Number.class))
                .body("data.fundsAvailable", notNullValue())
                .body("data.fundsAvailable", instanceOf(Number.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        // According to schema, request body fields are optional; send empty JSON
        given()
                .headers(getHeaders(adminToken))
                .contentType(ContentType.JSON)
                .body("{}")
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data", notNullValue())
                .body("data", hasKey("DCdsSpreadBenefit"))
                .body("data", hasKey("cashDeposit"));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        // Test different valid combinations of exchange/product/segment
        String[][] combos = {
                {"NSE", "DELIVERY", "EQUITY"},
                {"BSE", "INTRADAY", "EQUITY"},
                {"NFO", "MARGIN", "FO"},
                {"MCX", "DELIVERY", "COMMODITY"}
        };

        for (String[] combo : combos) {
            Map<String, Object> payload = new HashMap<>();
            payload.put("exchange", combo[0]);
            payload.put("product", combo[1]);
            payload.put("segment", combo[2]);

            given()
                    .headers(getHeaders(adminToken))
                    .contentType(ContentType.JSON)
                    .body(payload)
            .when()
                    .post(BASE_PATH)
            .then()
                    .assertThat()
                    .statusCode(200)
                    .body("status", equalTo(true))
                    .body("data", notNullValue());
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        given()
                .headers(getHeaders(adminToken))
                .contentType(ContentType.JSON)
                .body(buildInvalidPayload())
        .when()
                .post(BASE_PATH)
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
        // Use an invalid token to trigger unauthorized response
        String invalidToken = "InvalidToken123";

        given()
                .headers(getHeaders(invalidToken))
                .contentType(ContentType.JSON)
                .body(buildValidPayload())
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(403)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data", nullValue());
    }
}
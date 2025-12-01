package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.*;

import static io.restassured.RestAssured.given;
import org.hamcrest.Matchers;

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

    private Map<String, Object> buildValidPayload(String exchange, String product, String segment) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("exchange", exchange);
        payload.put("product", product);
        payload.put("segment", segment);
        return payload;
    }

    private Map<String, String> commonHeaders(String token) {
        Map<String, String> headers = new HashMap<>();
        headers.put("X-UserType", "ADMIN");
        headers.put("X-SourceID", "ANGELONE");
        headers.put("X-ClientLocalIP", "10.0.0.1");
        headers.put("X-ClientPublicIP", "203.0.113.5");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", UUID.randomUUID().toString());
        headers.put("X-SystemInfo", "Linux");
        headers.put("X-Location", "IN");
        headers.put("X-AppID", "ADMIN_APP");
        headers.put("X-Client-Id", "C123456");
        headers.put("X-Gm-Id", "GM001");
        headers.put("Authorization", "Bearer " + token);
        return headers;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> payload = buildValidPayload("NSE", "DELIVERY", "EQUITY");

        Response resp = given()
                .headers(commonHeaders(adminToken))
                .contentType(ContentType.JSON)
                .body(payload)
                .when()
                .post(BASE_PATH)
                .then()
                .statusCode(200)
                .body("status", Matchers.equalTo(true))
                .body("message", Matchers.equalTo("SUCCESS"))
                .body("errorcode", Matchers.notNullValue())
                .body("data", Matchers.notNullValue())
                // Validate a subset of numeric fields exist and are numbers
                .body("data.DCdsSpreadBenefit", Matchers.notNullValue())
                .body("data.DCdsSpreadBenefit", Matchers.instanceOf(Number.class))
                .body("data.cashDeposit", Matchers.notNullValue())
                .body("data.cashDeposit", Matchers.instanceOf(Number.class))
                .body("data.fundsAvailable", Matchers.notNullValue())
                .body("data.fundsAvailable", Matchers.instanceOf(Number.class))
                .extract()
                .response();

        // Additional generic schema checks (ensure all top‑level fields are present)
        List<String> topFields = Arrays.asList("status", "message", "errorcode", "data");
        for (String field : topFields) {
            resp.then().body(field, Matchers.notNullValue());
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        // Payload contains only the required fields
        Map<String, Object> payload = buildValidPayload("NSE", "DELIVERY", "EQUITY");

        given()
                .headers(commonHeaders(adminToken))
                .contentType(ContentType.JSON)
                .body(payload)
                .when()
                .post(BASE_PATH)
                .then()
                .statusCode(200)
                .body("status", Matchers.equalTo(true))
                .body("data", Matchers.notNullValue());
    }

    @DataProvider(name = "validEnumValues")
    public Object[][] provideValidEnumValues() {
        return new Object[][]{
                {"NSE", "DELIVERY", "EQUITY"},
                {"BSE", "INTRADAY", "EQUITY"},
                {"NFO", "MARGIN", "FO"},
                {"MCX", "DELIVERY", "COMMODITY"}
        };
    }

    @Test(groups = {"admin", "smoke"}, dataProvider = "validEnumValues")
    public void testEnumValidation(String exchange, String product, String segment) {
        Map<String, Object> payload = buildValidPayload(exchange, product, segment);

        given()
                .headers(commonHeaders(adminToken))
                .contentType(ContentType.JSON)
                .body(payload)
                .when()
                .post(BASE_PATH)
                .then()
                .statusCode(200)
                .body("status", Matchers.equalTo(true))
                .body("data", Matchers.notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        // Missing required field 'exchange'
        Map<String, Object> payload = new HashMap<>();
        payload.put("product", "DELIVERY");
        payload.put("segment", "EQUITY");

        given()
                .headers(commonHeaders(adminToken))
                .contentType(ContentType.JSON)
                .body(payload)
                .when()
                .post(BASE_PATH)
                .then()
                .statusCode(400)
                .body("status", Matchers.equalTo(false))
                .body("errorcode", Matchers.notNullValue())
                .body("message", Matchers.notNullValue())
                .body("data", Matchers.nullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        // Use an invalid token
        String invalidToken = "INVALID_TOKEN";

        Map<String, Object> payload = buildValidPayload("NSE", "DELIVERY", "EQUITY");

        given()
                .headers(commonHeaders(invalidToken))
                .contentType(ContentType.JSON)
                .body(payload)
                .when()
                .post(BASE_PATH)
                .then()
                .statusCode(403)
                .body("status", Matchers.equalTo(false))
                .body("errorcode", Matchers.notNullValue())
                .body("message", Matchers.notNullValue())
                .body("data", Matchers.nullValue());
    }
}
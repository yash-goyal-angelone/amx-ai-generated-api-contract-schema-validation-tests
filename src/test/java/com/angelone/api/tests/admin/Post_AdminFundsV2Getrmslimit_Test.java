package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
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

    private Map<String, Object> buildPayload(String exchange, String product, String segment) {
        Map<String, Object> payload = new HashMap<>();
        if (exchange != null) payload.put("exchange", exchange);
        if (product != null) payload.put("product", product);
        if (segment != null) payload.put("segment", segment);
        return payload;
    }

    private void addCommonHeaders(RequestSpecification spec) {
        spec.header("X-Client-Id", "C123456")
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
            .header("Authorization", "Bearer " + adminToken);
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> payload = buildPayload("NSE", "DELIVERY", "EQUITY");

        RequestSpecification request = given()
                .contentType(ContentType.JSON)
                .body(payload);
        addCommonHeaders(request);

        request.when()
                .post("/admin/funds/v2/getRMSLimit")
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", equalTo(true))
                .body("data", notNullValue())
                .body("data.DCdsSpreadBenefit", notNullValue())
                .body("data.DCdsSpreadBenefit", instanceOf(Number.class))
                .body("data.cashDeposit", notNullValue())
                .body("data.cashDeposit", instanceOf(Number.class))
                .body("errorcode", anyOf(nullValue(), equalTo("")))
                .body("message", notNullValue())
                .body("message", instanceOf(String.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        // Assuming only 'exchange' is mandatory for a minimal request
        Map<String, Object> payload = buildPayload("BSE", null, null);

        RequestSpecification request = given()
                .contentType(ContentType.JSON)
                .body(payload);
        addCommonHeaders(request);

        request.when()
                .post("/admin/funds/v2/getRMSLimit")
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", equalTo(true))
                .body("data", notNullValue())
                .body("data.fundsAvailable", notNullValue())
                .body("data.fundsAvailable", instanceOf(Number.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        // Test different valid enum-like values for product and segment
        String[] products = {"INTRADAY", "MARGIN", "DELIVERY"};
        String[] segments = {"EQUITY", "FUTURES", "OPTIONS"};

        for (String product : products) {
            for (String segment : segments) {
                Map<String, Object> payload = buildPayload("NSE", product, segment);

                RequestSpecification request = given()
                        .contentType(ContentType.JSON)
                        .body(payload);
                addCommonHeaders(request);

                request.when()
                        .post("/admin/funds/v2/getRMSLimit")
                        .then()
                        .statusCode(200)
                        .contentType(ContentType.JSON)
                        .body("status", equalTo(true))
                        .body("data", notNullValue());
            }
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        // Malformed payload: exchange as number, missing required header X-Client-Id
        Map<String, Object> payload = new HashMap<>();
        payload.put("exchange", 12345); // invalid type
        payload.put("product", "DELIVERY");
        payload.put("segment", "EQUITY");

        RequestSpecification request = given()
                .contentType(ContentType.JSON)
                .body(payload);
        // Intentionally omit X-Client-Id and X-Gm-Id, add only minimal required headers
        request.header("X-UserType", "ADMIN")
               .header("Authorization", "Bearer " + adminToken);

        request.when()
                .post("/admin/funds/v2/getRMSLimit")
                .then()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data", nullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        // Use an invalid/expired token
        Map<String, Object> payload = buildPayload("NSE", "DELIVERY", "EQUITY");

        RequestSpecification request = given()
                .contentType(ContentType.JSON)
                .body(payload);
        // Add all common headers first
        addCommonHeaders(request);
        // Override Authorization with an invalid token
        request.header("Authorization", "Bearer INVALID_TOKEN");

        request.when()
                .post("/admin/funds/v2/getRMSLimit")
                .then()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data", nullValue());
    }
}
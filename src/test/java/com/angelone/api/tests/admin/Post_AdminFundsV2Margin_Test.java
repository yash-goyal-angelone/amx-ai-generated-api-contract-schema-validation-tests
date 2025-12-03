package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminFundsV2Margin_Test {

    private static String adminToken;

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";
        setupAdminAuth();
    }

    private void setupAdminAuth() {
        // Get admin token from system property
        adminToken = System.getProperty("ADMIN_ACCESS_TOKEN");
        if (adminToken == null || adminToken.isEmpty()) {
            throw new RuntimeException("ADMIN_ACCESS_TOKEN not set");
        }
        System.out.println("✓ Admin token loaded");
    }

    private Map<String, String> commonHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + adminToken);
        headers.put("X-UserType", "ADMIN");
        headers.put("X-SourceID", "WEB");
        headers.put("X-ClientLocalIP", "10.0.0.1");
        headers.put("X-ClientPublicIP", "203.0.113.5");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", UUID.randomUUID().toString());
        headers.put("X-SystemInfo", "Linux");
        headers.put("X-Location", "IN");
        headers.put("X-AppID", "ANGELONE_ADMIN");
        headers.put("X-Client-Id", "client-" + System.currentTimeMillis());
        headers.put("X-Gm-Id", "gm-" + System.currentTimeMillis());
        return headers;
    }

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();

        Map<String, Object> pos1 = new HashMap<>();
        pos1.put("exchange", "NSE");
        pos1.put("price", 1650.75);
        pos1.put("productType", "DELIVERY");
        pos1.put("qty", 2);
        pos1.put("token", "532540"); // example token for INFY
        pos1.put("tradeType", "BUY");

        Map<String, Object> pos2 = new HashMap<>();
        pos2.put("exchange", "NSE");
        pos2.put("price", 450.30);
        pos2.put("productType", "DELIVERY");
        pos2.put("qty", 5);
        pos2.put("token", "500112"); // example token for SBIN
        pos2.put("tradeType", "SELL");

        positions.add(pos1);
        positions.add(pos2);
        payload.put("position", positions);
        return payload;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();

        Map<String, Object> pos = new HashMap<>();
        pos.put("exchange", "BSE");
        pos.put("price", 1500);
        pos.put("productType", "DELIVERY");
        pos.put("qty", 1);
        pos.put("token", "123456");
        pos.put("tradeType", "BUY");

        positions.add(pos);
        payload.put("position", positions);
        return payload;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        given()
                .headers(commonHeaders())
                .contentType(ContentType.JSON)
                .body(buildValidPayload())
        .when()
                .post("/admin/funds/v2/margin")
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", is(true))
                .body("errorcode", notNullValue())
                .body("message", equalTo("SUCCESS"))
                .body("data.fnoMarginDetails.margin.exposureMargin", notNullValue())
                .body("data.fnoMarginDetails.margin.exposureMargin", instanceOf(Number.class))
                .body("data.fnoMarginDetails.margin.marginBenefit", notNullValue())
                .body("data.fnoMarginDetails.margin.netPremium", notNullValue())
                .body("data.fnoMarginDetails.margin.spanMargin", notNullValue())
                .body("data.fnoMarginDetails.margin.totalMargin", notNullValue())
                .body("data.fnoMarginDetails.totalPositionMargin", notNullValue())
                .body("data.margin", notNullValue())
                .body("data.margin.size()", greaterThanOrEqualTo(0))
                .body("data.optionsBuy", notNullValue())
                .body("data.optionsBuy.size()", greaterThanOrEqualTo(0));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        given()
                .headers(commonHeaders())
                .contentType(ContentType.JSON)
                .body(buildMinimalPayload())
        .when()
                .post("/admin/funds/v2/margin")
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", is(true))
                .body("data", notNullValue())
                .body("data.fnoMarginDetails", notNullValue())
                .body("data.margin", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        // Test BUY enum
        Map<String, Object> payloadBuy = buildValidPayload();
        ((List<Map<String, Object>>) payloadBuy.get("position")).get(0).put("tradeType", "BUY");

        given()
                .headers(commonHeaders())
                .contentType(ContentType.JSON)
                .body(payloadBuy)
        .when()
                .post("/admin/funds/v2/margin")
        .then()
                .statusCode(200)
                .body("status", is(true));

        // Test SELL enum
        Map<String, Object> payloadSell = buildValidPayload();
        ((List<Map<String, Object>>) payloadSell.get("position")).get(0).put("tradeType", "SELL");

        given()
                .headers(commonHeaders())
                .contentType(ContentType.JSON)
                .body(payloadSell)
        .when()
                .post("/admin/funds/v2/margin")
        .then()
                .statusCode(200)
                .body("status", is(true));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        // Missing required field 'price' in one position
        Map<String, Object> invalidPayload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();

        Map<String, Object> badPos = new HashMap<>();
        badPos.put("exchange", "NSE");
        // price omitted intentionally
        badPos.put("productType", "DELIVERY");
        badPos.put("qty", 3);
        badPos.put("token", "999999");
        badPos.put("tradeType", "BUY");

        positions.add(badPos);
        invalidPayload.put("position", positions);

        given()
                .headers(commonHeaders())
                .contentType(ContentType.JSON)
                .body(invalidPayload)
        .when()
                .post("/admin/funds/v2/margin")
        .then()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("status", is(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        // Omit Authorization header
        Map<String, String> headersWithoutAuth = new HashMap<>(commonHeaders());
        headersWithoutAuth.remove("Authorization");

        given()
                .headers(headersWithoutAuth)
                .contentType(ContentType.JSON)
                .body(buildValidPayload())
        .when()
                .post("/admin/funds/v2/margin")
        .then()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("status", is(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }
}
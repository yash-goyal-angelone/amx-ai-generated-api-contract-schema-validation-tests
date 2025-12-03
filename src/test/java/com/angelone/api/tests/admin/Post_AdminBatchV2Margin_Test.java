package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminBatchV2Margin_Test {

    private static String adminToken;
    private static final String CLIENT_ID = "J61939018";

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://amxuat.internal.angelone.in";
        setupAdminAuth();
    }

    private void setupAdminAuth() {
        // Get admin token from environment variable
        adminToken = System.getProperty("ADMIN_ACCESS_TOKEN");
        if (adminToken == null || adminToken.isEmpty()) {
            throw new RuntimeException("ADMIN_ACCESS_TOKEN not set");
        }
        System.out.println("✓ Admin token loaded");
    }

    // ---------- Dynamic Header Generation ----------
    private String generateTimestamp() {
        return String.valueOf(System.currentTimeMillis());
    }

    private String generateClientIP() {
        return "192.168.1." + (int) (Math.random() * 255);
    }

    // ---------- Auth Headers ----------
    private Map<String, String> getAuthHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + adminToken);
        headers.put("X-Client-Id", CLIENT_ID);
        headers.put("X-Ts", generateTimestamp());  // MUST call generateTimestamp()
        headers.put("X-ClientLocalIP", generateClientIP());  // MUST call generateClientIP()
        headers.put("X-ClientPublicIP", generateClientIP());  // MUST call generateClientIP()
        // Additional optional headers can be added here if needed
        return headers;
    }

    // ---------- Payload Builders ----------
    private Map<String, Object> buildValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();

        Map<String, Object> pos1 = new HashMap<>();
        pos1.put("exchange", "NSE");
        pos1.put("price", 1500.75);
        pos1.put("productType", "DELIVERY");
        pos1.put("qty", 5);
        pos1.put("token", "12345");
        pos1.put("tradeType", "BUY");
        positions.add(pos1);

        Map<String, Object> pos2 = new HashMap<>();
        pos2.put("exchange", "NSE");
        pos2.put("price", 1520.00);
        pos2.put("productType", "INTRADAY");
        pos2.put("qty", 3);
        pos2.put("token", "67890");
        pos2.put("tradeType", "SELL");
        positions.add(pos2);

        payload.put("positions", positions);
        return payload;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();

        Map<String, Object> pos = new HashMap<>();
        pos.put("exchange", "NSE");
        pos.put("price", 1490.00);
        pos.put("productType", "DELIVERY");
        pos.put("qty", 1);
        pos.put("token", "54321");
        pos.put("tradeType", "BUY");
        positions.add(pos);

        payload.put("positions", positions);
        return payload;
    }

    private Map<String, Object> buildEnumVariationPayload(String tradeType) {
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();

        Map<String, Object> pos = new HashMap<>();
        pos.put("exchange", "NSE");
        pos.put("price", 1510.00);
        pos.put("productType", "DELIVERY");
        pos.put("qty", 2);
        pos.put("token", "11223");
        pos.put("tradeType", tradeType); // BUY or SELL
        positions.add(pos);

        payload.put("positions", positions);
        return payload;
    }

    // ---------- Test Cases ----------
    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(buildValidPayload())
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data", notNullValue())
                .body("data.marginComponents", notNullValue())
                .body("data.marginComponents.deliveryMargin", notNullValue())
                .body("data.marginComponents.exposureMargin", notNullValue())
                .body("data.marginComponents.marginBenefit", notNullValue())
                .body("data.marginComponents.netPremium", notNullValue())
                .body("data.marginComponents.nonNFOMargin", notNullValue())
                .body("data.marginComponents.spanMargin", notNullValue())
                .body("data.marginBreakup", notNullValue())
                .body("data.marginBreakup.size()", greaterThanOrEqualTo(1))
                .body("data.marginBreakup[0].exchange", notNullValue())
                .body("data.marginBreakup[0].productType", notNullValue())
                .body("data.marginBreakup[0].totalMarginRequired", notNullValue())
                .body("data.totalMarginRequired", notNullValue())
                .body("message", equalTo("SUCCESS"))
                .body("errorcode", equalTo("AB11001"));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(buildMinimalPayload())
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data.marginComponents", notNullValue())
                .body("data.totalMarginRequired", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        // Test BUY enum
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(buildEnumVariationPayload("BUY"))
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(200)
                .body("status", equalTo(true));

        // Test SELL enum
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(buildEnumVariationPayload("SELL"))
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(200)
                .body("status", equalTo(true));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        // Malformed payload: missing required field 'price' and invalid qty type
        Map<String, Object> badPayload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();
        Map<String, Object> pos = new HashMap<>();
        pos.put("exchange", "NSE");
        // price omitted
        pos.put("productType", "DELIVERY");
        pos.put("qty", "invalidNumber"); // wrong type
        pos.put("token", "99999");
        pos.put("tradeType", "BUY");
        positions.add(pos);
        badPayload.put("positions", positions);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(badPayload)
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(400)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        // Omit Authorization header
        Map<String, String> headersWithoutAuth = new HashMap<>(getAuthHeaders());
        headersWithoutAuth.remove("Authorization");

        given()
                .headers(headersWithoutAuth)
                .contentType(ContentType.JSON)
                .body(buildValidPayload())
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(403)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }
}
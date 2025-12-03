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
    private static final String GM_ID = "GM123456";

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://amxuat.internal.angelone.in";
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

    private Map<String, String> getAuthHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + adminToken);
        headers.put("X-Client-Id", CLIENT_ID);
        headers.put("X-GM-Id", GM_ID);
        // optional realistic headers
        headers.put("X-UserType", "ADMIN");
        headers.put("X-SourceID", "UT");
        headers.put("X-ClientLocalIP", "10.0.0.1");
        headers.put("X-ClientPublicIP", "203.0.113.5");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", UUID.randomUUID().toString());
        headers.put("X-SystemInfo", "Linux");
        headers.put("X-Location", "Bangalore");
        headers.put("X-AppID", "AMX_ADMIN");
        return headers;
    }

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();

        Map<String, Object> pos1 = new HashMap<>();
        pos1.put("exchange", "NSE");
        pos1.put("price", 1500.50);
        pos1.put("productType", "DELIVERY");
        pos1.put("qty", 5);
        pos1.put("token", "3148");
        pos1.put("tradeType", "BUY");
        positions.add(pos1);

        Map<String, Object> pos2 = new HashMap<>();
        pos2.put("exchange", "NSE");
        pos2.put("price", 1520.75);
        pos2.put("productType", "DELIVERY");
        pos2.put("qty", 3);
        pos2.put("token", "3150");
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
        pos.put("price", 1600);
        pos.put("productType", "DELIVERY");
        pos.put("qty", 1);
        pos.put("token", "3200");
        pos.put("tradeType", "BUY");
        positions.add(pos);

        payload.put("positions", positions);
        return payload;
    }

    private Map<String, Object> buildEnumPayload() {
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();

        // BUY enum
        Map<String, Object> buyPos = new HashMap<>();
        buyPos.put("exchange", "NSE");
        buyPos.put("price", 1550);
        buyPos.put("productType", "DELIVERY");
        buyPos.put("qty", 2);
        buyPos.put("token", "3220");
        buyPos.put("tradeType", "BUY");
        positions.add(buyPos);

        // SELL enum
        Map<String, Object> sellPos = new HashMap<>();
        sellPos.put("exchange", "NSE");
        sellPos.put("price", 1540);
        sellPos.put("productType", "DELIVERY");
        sellPos.put("qty", 2);
        sellPos.put("token", "3221");
        sellPos.put("tradeType", "SELL");
        positions.add(sellPos);

        payload.put("positions", positions);
        return payload;
    }

    private Map<String, Object> buildInvalidPayloadMissingField() {
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();

        // Missing 'exchange' field
        Map<String, Object> pos = new HashMap<>();
        pos.put("price", 1500);
        pos.put("productType", "DELIVERY");
        pos.put("qty", 1);
        pos.put("token", "3300");
        pos.put("tradeType", "BUY");
        positions.add(pos);

        payload.put("positions", positions);
        return payload;
    }

    @Test(groups = {"admin","smoke"})
    public void testSuccessContract() {
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(buildValidPayload())
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("message", equalTo("SUCCESS"))
                .body("data", notNullValue())
                .body("data.totalMarginRequired", notNullValue())
                .body("data.marginComponents", notNullValue())
                .body("data.marginComponents.deliveryMargin", instanceOf(Number.class))
                .body("data.marginComponents.exposureMargin", instanceOf(Number.class))
                .body("data.marginComponents.marginBenefit", instanceOf(Number.class))
                .body("data.marginComponents.netPremium", instanceOf(Number.class))
                .body("data.marginComponents.nonNFOMargin", instanceOf(Number.class))
                .body("data.marginComponents.spanMargin", instanceOf(Number.class))
                .body("data.marginBreakup", notNullValue())
                .body("data.marginBreakup.size()", greaterThanOrEqualTo(1))
                .body("data.marginBreakup[0].exchange", notNullValue())
                .body("data.marginBreakup[0].productType", notNullValue())
                .body("data.marginBreakup[0].totalMarginRequired", instanceOf(Number.class))
                .body("data.optionsBuy", notNullValue())
                .body("data.optionsBuy.size()", greaterThanOrEqualTo(0));
    }

    @Test(groups = {"admin","smoke"})
    public void testRequiredFieldsOnly() {
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(buildMinimalPayload())
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data.totalMarginRequired", notNullValue())
                .body("data.marginComponents", notNullValue());
    }

    @Test(groups = {"admin","smoke"})
    public void testEnumValidation() {
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(buildEnumPayload())
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data.totalMarginRequired", notNullValue());
    }

    @Test(groups = {"admin","smoke"})
    public void testErrorResponse400() {
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(buildInvalidPayloadMissingField())
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .assertThat()
                .statusCode(400)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"admin","smoke"})
    public void testErrorResponse403() {
        // Omit Authorization header to trigger 403
        Map<String, String> headers = new HashMap<>(getAuthHeaders());
        headers.remove("Authorization");

        given()
                .headers(headers)
                .contentType(ContentType.JSON)
                .body(buildValidPayload())
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .assertThat()
                .statusCode(403)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }
}
package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminOrderV3Cancelorder_Test {

    private static String adminToken;
    private static final String CLIENT_ID = "J61939018";

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://amxuat.internal.angelone.in";
        setupAdminAuth();
    }

    private void setupAdminAuth() {
        adminToken = System.getProperty("ADMIN_ACCESS_TOKEN");
        if (adminToken == null || adminToken.isEmpty()) {
            throw new RuntimeException("ADMIN_ACCESS_TOKEN not set");
        }
        System.out.println("✓ Admin token loaded");
    }

    // ---------- Dynamic Header Helpers ----------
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
        headers.put("X-Ts", generateTimestamp());
        headers.put("X-ClientLocalIP", generateClientIP());
        headers.put("X-ClientPublicIP", generateClientIP());
        return headers;
    }

    // ---------- Payload Builders ----------
    private Map<String, Object> buildValidPayload(String variety) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderRoutingType", "MARKET");
        payload.put("orderid", "test-" + System.currentTimeMillis());
        payload.put("variety", variety);
        return payload;
    }

    private Map<String, Object> buildPayloadMissingOrderId() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderRoutingType", "MARKET");
        // orderid omitted intentionally
        payload.put("variety", "NORMAL");
        return payload;
    }

    private Map<String, Object> buildPayloadInvalidEnum() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderRoutingType", "MARKET");
        payload.put("orderid", "test-" + System.currentTimeMillis());
        payload.put("variety", "INVALID_ENUM");
        return payload;
    }

    // ---------- Tests ----------
    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        System.out.println("\n=== Test: testSuccessContract ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/cancelOrder");

        Map<String, Object> payload = buildValidPayload("NORMAL");
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/cancelOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("data.orderid", notNullValue())
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Test: testRequiredFieldsOnly ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/cancelOrder");

        // Using only the fields defined in the schema (all are required)
        Map<String, Object> payload = buildValidPayload("ROBO");
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/cancelOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("data.orderid", notNullValue())
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        System.out.println("\n=== Test: testEnumValidation ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/cancelOrder");

        List<String> validVarieties = Arrays.asList("NORMAL", "STOPLOSS", "ROBO");
        for (String variety : validVarieties) {
            System.out.println("\n--- Testing variety: " + variety + " ---");
            Map<String, Object> payload = buildValidPayload(variety);
            System.out.println("Request Payload: " + payload);

            given()
                    .headers(getAuthHeaders())
                    .contentType(ContentType.JSON)
                    .body(payload)
                    .log().all()
            .when()
                    .post("/admin/order/v3/cancelOrder")
            .then()
                    .log().all()
                    .assertThat()
                    .statusCode(anyOf(is(200), is(206)))
                    .body("data.orderid", notNullValue())
                    .body("errorcode", notNullValue())
                    .body("message", notNullValue())
                    .body("status", anyOf(is(true), is(false)));
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        System.out.println("\n=== Test: testErrorResponse400 ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/cancelOrder");

        Map<String, Object> payload = buildPayloadMissingOrderId();
        System.out.println("Request Payload (missing orderid): " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/cancelOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse401or403() {
        System.out.println("\n=== Test: testErrorResponse401or403 ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/cancelOrder");

        Map<String, Object> payload = buildValidPayload("NORMAL");
        System.out.println("Request Payload: " + payload);
        System.out.println("Sending request without Authorization header");

        given()
                // Intentionally omit Authorization header
                .header("X-Client-Id", CLIENT_ID)
                .header("X-Ts", generateTimestamp())
                .header("X-ClientLocalIP", generateClientIP())
                .header("X-ClientPublicIP", generateClientIP())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/cancelOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(401), is(403)))
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponseInvalidEnum() {
        System.out.println("\n=== Test: testErrorResponseInvalidEnum ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/cancelOrder");

        Map<String, Object> payload = buildPayloadInvalidEnum();
        System.out.println("Request Payload (invalid enum): " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/cancelOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(400)
                .body("message", notNullValue());
    }
}
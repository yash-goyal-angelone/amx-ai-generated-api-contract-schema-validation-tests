package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminBatchV2Cancelorder_Test {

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
        headers.put("X-Ts", generateTimestamp());
        headers.put("X-ClientLocalIP", generateClientIP());
        headers.put("X-ClientPublicIP", generateClientIP());
        return headers;
    }

    // ---------- Payload Builders ----------
    private Map<String, Object> buildValidPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("isAsync", false);

        List<Map<String, String>> orderInfoList = new ArrayList<>();
        Map<String, String> order = new LinkedHashMap<>();
        order.put("guiOrdId", "gui12345");
        order.put("orderId", "ord67890");
        order.put("variety", "NORMAL");
        orderInfoList.add(order);

        payload.put("orderInfo", orderInfoList);
        return payload;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("isAsync", true);
        // orderInfo omitted to test minimal acceptance (if allowed)
        return payload;
    }

    private Map<String, Object> buildEnumPayload(String variety) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("isAsync", false);

        List<Map<String, String>> orderInfoList = new ArrayList<>();
        Map<String, String> order = new LinkedHashMap<>();
        order.put("guiOrdId", "guiEnum" + System.currentTimeMillis());
        order.put("orderId", "ordEnum" + System.currentTimeMillis());
        order.put("variety", variety);
        orderInfoList.add(order);

        payload.put("orderInfo", orderInfoList);
        return payload;
    }

    private Map<String, Object> buildInvalidPayload() {
        // isAsync should be boolean, provide string to trigger 400
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("isAsync", "notABoolean");

        List<Map<String, String>> orderInfoList = new ArrayList<>();
        Map<String, String> order = new LinkedHashMap<>();
        // Missing required fields intentionally
        order.put("guiOrdId", "");
        orderInfoList.add(order);
        payload.put("orderInfo", orderInfoList);
        return payload;
    }

    // ---------- Tests ----------
    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        System.out.println("\n=== Test: testSuccessContract ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/batch/v2/cancelOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data.orderStatus", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Test: testRequiredFieldsOnly ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/batch/v2/cancelOrder");

        Map<String, Object> payload = buildMinimalPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        System.out.println("\n=== Test: testEnumValidation (variety= NORMAL) ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/batch/v2/cancelOrder");
        Map<String, Object> payloadNormal = buildEnumPayload("NORMAL");
        System.out.println("Request Payload (NORMAL): " + payloadNormal);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payloadNormal)
                .log().all()
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)));

        System.out.println("\n=== Test: testEnumValidation (variety= AMEND) ===");
        Map<String, Object> payloadAmend = buildEnumPayload("AMEND");
        System.out.println("Request Payload (AMEND): " + payloadAmend);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payloadAmend)
                .log().all()
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        System.out.println("\n=== Test: testErrorResponse400 (invalid payload) ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/batch/v2/cancelOrder");

        Map<String, Object> payload = buildInvalidPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse401or403() {
        System.out.println("\n=== Test: testErrorResponse401or403 (missing/invalid token) ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/batch/v2/cancelOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        // Create headers without Authorization or with wrong token
        Map<String, String> badHeaders = new HashMap<>(getAuthHeaders());
        badHeaders.remove("Authorization"); // simulate missing token

        given()
                .headers(badHeaders)
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(401), is(403)))
                .body("message", notNullValue());
    }
}
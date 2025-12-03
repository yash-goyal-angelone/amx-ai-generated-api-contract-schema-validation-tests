package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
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
        // Get admin token from system property
        adminToken = System.getProperty("ADMIN_ACCESS_TOKEN");
        if (adminToken == null || adminToken.isEmpty()) {
            throw new RuntimeException("ADMIN_ACCESS_TOKEN not set");
        }
        System.out.println("✓ Admin token loaded");
    }

    private String generateTimestamp() {
        return String.valueOf(System.currentTimeMillis());
    }

    private String generateClientIP() {
        return "192.168.1." + (int) (Math.random() * 255);
    }

    private Map<String, String> getAuthHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + adminToken);
        headers.put("X-Client-Id", CLIENT_ID);
        headers.put("X-Ts", generateTimestamp());
        headers.put("X-ClientLocalIP", generateClientIP());
        headers.put("X-ClientPublicIP", generateClientIP());
        return headers;
    }

    private Map<String, Object> buildValidPayload(boolean async, String variety) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("isAsync", async);

        Map<String, Object> order = new LinkedHashMap<>();
        order.put("guiOrdId", "gui-" + System.currentTimeMillis());
        order.put("orderId", "ord-" + System.currentTimeMillis());
        order.put("variety", variety);

        List<Map<String, Object>> orderInfo = new ArrayList<>();
        orderInfo.add(order);
        payload.put("orderInfo", orderInfo);
        return payload;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> payload = buildValidPayload(false, "NORMAL");

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)))
                .body("message", anyOf(equalTo("SUCCESS"), equalTo("FAILURE")))
                .body("errorcode", notNullValue())
                .body("data.orderStatus", notNullValue())
                .body("data.orderStatus.size()", greaterThanOrEqualTo(1))
                .body("data.orderStatus[0].guiOrdId", notNullValue())
                .body("data.orderStatus[0].orderId", notNullValue())
                .body("data.orderStatus[0].status", notNullValue())
                .body("data.orderStatus[0].statusCode", instanceOf(Integer.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        // Only mandatory fields (isAsync and a minimal orderInfo entry)
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("isAsync", true);

        Map<String, Object> order = new LinkedHashMap<>();
        order.put("guiOrdId", "gui-" + System.currentTimeMillis());
        order.put("orderId", "ord-" + System.currentTimeMillis());
        order.put("variety", "NORMAL");

        payload.put("orderInfo", Collections.singletonList(order));

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)))
                .body("data.orderStatus[0].guiOrdId", equalTo(order.get("guiOrdId")))
                .body("data.orderStatus[0].orderId", equalTo(order.get("orderId")));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidationVariety() {
        // Test with different valid 'variety' values
        String[] validVarieties = {"NORMAL", "STOPLOSS", "LIMIT"};
        for (String variety : validVarieties) {
            Map<String, Object> payload = buildValidPayload(false, variety);

            given()
                    .headers(getAuthHeaders())
                    .contentType(ContentType.JSON)
                    .body(payload)
            .when()
                    .post("/admin/batch/v2/cancelOrder")
            .then()
                    .statusCode(anyOf(is(200), is(206)))
                    .body("status", anyOf(is(true), is(false)))
                    .body("data.orderStatus[0].variety", anyOf(equalTo(variety), nullValue()));
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        // Missing required 'orderInfo' field
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("isAsync", false);
        // intentionally omit orderInfo

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .statusCode(400)
                .body("status", is(false))
                .body("message", equalTo("FAILURE"))
                .body("errorcode", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        // Use invalid token
        Map<String, String> badHeaders = new HashMap<>(getAuthHeaders());
        badHeaders.put("Authorization", "Bearer invalid-token");

        Map<String, Object> payload = buildValidPayload(false, "NORMAL");

        given()
                .headers(badHeaders)
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .statusCode(403)
                .body("status", is(false))
                .body("message", equalTo("FAILURE"))
                .body("errorcode", notNullValue());
    }
}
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
        return headers;
    }

    private Map<String, Object> buildValidPayload(boolean isAsync, List<Map<String, String>> orderInfo) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("isAsync", isAsync);
        payload.put("orderInfo", orderInfo);
        return payload;
    }

    private List<Map<String, String>> buildOrderInfoList(String... varieties) {
        List<Map<String, String>> list = new ArrayList<>();
        for (String variety : varieties) {
            Map<String, String> order = new HashMap<>();
            long ts = System.currentTimeMillis();
            order.put("guiOrdId", "gui-" + ts);
            order.put("orderId", "ord-" + ts);
            order.put("variety", variety);
            list.add(order);
        }
        return list;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        List<Map<String, String>> orders = buildOrderInfoList("NORMAL", "AMO");
        Map<String, Object> payload = buildValidPayload(false, orders);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                // top‑level fields
                .body("status", anyOf(is(true), is(false)))
                .body("message", anyOf(equalTo("SUCCESS"), equalTo("FAILURE")))
                .body("errorcode", notNullValue())
                // data object
                .body("data", notNullValue())
                .body("data.orderStatus", notNullValue())
                .body("data.orderStatus", not(empty()))
                // first array element fields
                .body("data.orderStatus[0].guiOrdId", notNullValue())
                .body("data.orderStatus[0].guiOrdId", instanceOf(String.class))
                .body("data.orderStatus[0].orderId", notNullValue())
                .body("data.orderStatus[0].orderId", instanceOf(String.class))
                .body("data.orderStatus[0].status", notNullValue())
                .body("data.orderStatus[0].status", instanceOf(String.class))
                .body("data.orderStatus[0].statusCode", notNullValue())
                .body("data.orderStatus[0].statusCode", instanceOf(Integer.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        // isAsync is optional, send only orderInfo with a single entry
        List<Map<String, String>> orders = buildOrderInfoList("NORMAL");
        Map<String, Object> payload = new HashMap<>();
        payload.put("orderInfo", orders);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("status", anyOf(is(true), is(false)))
                .body("message", anyOf(equalTo("SUCCESS"), equalTo("FAILURE")))
                .body("data.orderStatus", not(empty()));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        // variety field can accept several predefined values; test a few
        List<Map<String, String>> orders = buildOrderInfoList("NORMAL", "AMO", "NORMAL");
        Map<String, Object> payload = buildValidPayload(true, orders);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("status", anyOf(is(true), is(false)))
                .body("data.orderStatus.size()", is(orders.size()));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        // Missing required orderInfo field
        Map<String, Object> payload = new HashMap<>();
        payload.put("isAsync", false);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("status", is(false))
                .body("message", equalTo("FAILURE"))
                .body("errorcode", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        // Use an invalid token
        Map<String, String> badHeaders = new HashMap<>(getAuthHeaders());
        badHeaders.put("Authorization", "Bearer invalid-token");

        List<Map<String, String>> orders = buildOrderInfoList("NORMAL");
        Map<String, Object> payload = buildValidPayload(false, orders);

        given()
                .headers(badHeaders)
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("status", is(false))
                .body("message", equalTo("FAILURE"))
                .body("errorcode", notNullValue());
    }
}
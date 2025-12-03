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
    private static final String CLIENT_ID = "test-client-id";

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";
        setupAdminAuth();
    }

    private void setupAdminAuth() {
        // Get admin token from system property (set via -DADMIN_ACCESS_TOKEN=xxxx)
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
        // optional headers can be added here if needed
        return headers;
    }

    private Map<String, Object> buildValidPayload(boolean async) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("isAsync", async);
        payload.put("orderInfo", buildOrderInfoList());
        return payload;
    }

    private List<Map<String, String>> buildOrderInfoList() {
        List<Map<String, String>> list = new ArrayList<>();
        Map<String, String> order = new LinkedHashMap<>();
        order.put("guiOrdId", "test-gui-" + System.currentTimeMillis());
        order.put("orderId", "test-ord-" + System.currentTimeMillis());
        order.put("variety", "NORMAL");
        list.add(order);
        return list;
    }

    private Map<String, Object> buildPayloadMissingOrderInfo() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("isAsync", false);
        // intentionally omit orderInfo
        return payload;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(buildValidPayload(false))
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .assertThat()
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
                .body("data.orderStatus[0].orderId", notNullValue())
                .body("data.orderStatus[0].status", notNullValue())
                .body("data.orderStatus[0].statusCode", instanceOf(Integer.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        // payload with only orderInfo (isAsync omitted – optional)
        Map<String, Object> minimalPayload = new LinkedHashMap<>();
        minimalPayload.put("orderInfo", buildOrderInfoList());

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(minimalPayload)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("status", anyOf(is(true), is(false)))
                .body("message", anyOf(equalTo("SUCCESS"), equalTo("FAILURE")))
                .body("data.orderStatus", not(empty()));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        // isAsync true to hit the async branch (still valid enum boolean)
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(buildValidPayload(true))
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("message", anyOf(equalTo("SUCCESS"), equalTo("FAILURE")))
                .body("status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(buildPayloadMissingOrderInfo())
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .assertThat()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("status", is(false))
                .body("message", equalTo("FAILURE"))
                .body("errorcode", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        // Omit Authorization header
        Map<String, String> headersWithoutAuth = new HashMap<>();
        headersWithoutAuth.put("X-Client-Id", CLIENT_ID);

        given()
                .headers(headersWithoutAuth)
                .contentType(ContentType.JSON)
                .body(buildValidPayload(false))
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .assertThat()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("status", is(false))
                .body("message", equalTo("FAILURE"))
                .body("errorcode", notNullValue());
    }
}
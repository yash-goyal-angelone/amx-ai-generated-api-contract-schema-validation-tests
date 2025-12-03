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

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("isAsync", false);

        List<Map<String, Object>> orderInfoList = new ArrayList<>();
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("guiOrdId", "gui-" + System.currentTimeMillis());
        order.put("orderId", "ord-" + System.currentTimeMillis());
        order.put("variety", "NORMAL");
        orderInfoList.add(order);

        payload.put("orderInfo", orderInfoList);
        return payload;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("isAsync", true);
        payload.put("orderInfo", Collections.emptyList());
        return payload;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        System.out.println("=== Testing: POST /admin/batch/v2/cancelOrder - Success Contract ===");
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(buildValidPayload())
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .log().ifValidationFails()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", notNullValue())
                .body("data.orderStatus", notNullValue())
                .body("data.orderStatus", instanceOf(List.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("=== Testing: POST /admin/batch/v2/cancelOrder - Minimal Payload ===");
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(buildMinimalPayload())
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .log().ifValidationFails()
                .assertThat()
                .statusCode(anyOf(is(200), is(206), is(400))) // some APIs may reject empty list
                .contentType(ContentType.JSON);
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidationVariety() {
        System.out.println("=== Testing: POST /admin/batch/v2/cancelOrder - Variety Enum Values ===");
        List<String> varieties = Arrays.asList("NORMAL", "AMO", "CO", "BO");
        for (String variety : varieties) {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("isAsync", false);
            Map<String, Object> order = new LinkedHashMap<>();
            order.put("guiOrdId", "gui-" + System.currentTimeMillis());
            order.put("orderId", "ord-" + System.currentTimeMillis());
            order.put("variety", variety);
            payload.put("orderInfo", Collections.singletonList(order));

            given()
                    .headers(getAuthHeaders())
                    .contentType(ContentType.JSON)
                    .body(payload)
            .when()
                    .post("/admin/batch/v2/cancelOrder")
            .then()
                    .log().ifValidationFails()
                    .assertThat()
                    .statusCode(anyOf(is(200), is(206), is(400))) // 400 if variety not supported
                    .contentType(ContentType.JSON);
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        System.out.println("=== Testing: POST /admin/batch/v2/cancelOrder - Bad Request (missing orderInfo) ===");
        Map<String, Object> invalidPayload = new LinkedHashMap<>();
        invalidPayload.put("isAsync", false);
        // intentionally omit orderInfo

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(invalidPayload)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .log().ifValidationFails()
                .assertThat()
                .statusCode(is(400))
                .contentType(ContentType.JSON)
                .body("message", notNullValue())
                .body("status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse401or403() {
        System.out.println("=== Testing: POST /admin/batch/v2/cancelOrder - Unauthorized (no token) ===");
        Map<String, String> headersWithoutAuth = new HashMap<>(getAuthHeaders());
        headersWithoutAuth.remove("Authorization");

        given()
                .headers(headersWithoutAuth)
                .contentType(ContentType.JSON)
                .body(buildValidPayload())
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .log().ifValidationFails()
                .assertThat()
                .statusCode(anyOf(is(401), is(403)))
                .contentType(ContentType.JSON)
                .body("message", notNullValue());
    }
}
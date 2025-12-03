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
        return headers;
    }

    private Map<String, String> getInvalidAuthHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer invalid-token");
        headers.put("X-Client-Id", CLIENT_ID);
        return headers;
    }

    private Map<String, Object> buildOrderInfo(String guiOrdId, String orderId, String variety) {
        Map<String, Object> order = new HashMap<>();
        order.put("guiOrdId", guiOrdId);
        order.put("orderId", orderId);
        order.put("variety", variety);
        return order;
    }

    private Map<String, Object> buildValidPayload(boolean isAsync, List<Map<String, Object>> orderInfo) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("isAsync", isAsync);
        payload.put("orderInfo", orderInfo);
        return payload;
    }

    private List<Map<String, Object>> defaultOrderInfoList() {
        String timestamp = String.valueOf(System.currentTimeMillis());
        Map<String, Object> order = buildOrderInfo(
                "gui-" + timestamp,
                "ord-" + timestamp,
                "NORMAL"
        );
        return Collections.singletonList(order);
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> payload = buildValidPayload(false, defaultOrderInfoList());

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                // Top-level fields
                .body("status", anyOf(is(true), is(false)))
                .body("message", anyOf(equalTo("SUCCESS"), equalTo("FAILURE")))
                .body("errorcode", notNullValue())
                // Data object
                .body("data", notNullValue())
                .body("data.orderStatus", notNullValue())
                .body("data.orderStatus", not(empty()))
                // Validate first array element structure
                .body("data.orderStatus[0].guiOrdId", notNullValue())
                .body("data.orderStatus[0].orderId", notNullValue())
                .body("data.orderStatus[0].status", notNullValue())
                .body("data.orderStatus[0].statusCode", instanceOf(Integer.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        // Minimal payload – only orderInfo with required fields, omit isAsync (defaults to false on server)
        List<Map<String, Object>> orderInfo = Collections.singletonList(
                buildOrderInfo(
                        "gui-min-" + System.currentTimeMillis(),
                        "ord-min-" + System.currentTimeMillis(),
                        "NORMAL"
                )
        );
        Map<String, Object> payload = new HashMap<>();
        payload.put("orderInfo", orderInfo);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("status", anyOf(is(true), is(false)))
                .body("message", anyOf(equalTo("SUCCESS"), equalTo("FAILURE")))
                .body("data.orderStatus", notNullValue())
                .body("data.orderStatus[0].guiOrdId", notNullValue())
                .body("data.orderStatus[0].orderId", notNullValue())
                .body("data.orderStatus[0].status", notNullValue())
                .body("data.orderStatus[0].statusCode", instanceOf(Integer.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        // Variety enum can be NORMAL, STOPLOSS, etc. Test two valid values.
        List<Map<String, Object>> orderInfo = new ArrayList<>();
        orderInfo.add(buildOrderInfo(
                "gui-enum1-" + System.currentTimeMillis(),
                "ord-enum1-" + System.currentTimeMillis(),
                "NORMAL"
        ));
        orderInfo.add(buildOrderInfo(
                "gui-enum2-" + System.currentTimeMillis(),
                "ord-enum2-" + System.currentTimeMillis(),
                "STOPLOSS"
        ));

        Map<String, Object> payload = buildValidPayload(true, orderInfo);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("status", anyOf(is(true), is(false)))
                .body("message", anyOf(equalTo("SUCCESS"), equalTo("FAILURE")))
                .body("data.orderStatus", hasSize(greaterThanOrEqualTo(2)))
                .body("data.orderStatus[0].variety", anyOf(equalTo("NORMAL"), equalTo("STOPLOSS")))
                .body("data.orderStatus[1].variety", anyOf(equalTo("NORMAL"), equalTo("STOPLOSS")));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        // Malformed payload – missing required field orderId inside orderInfo
        List<Map<String, Object>> orderInfo = Collections.singletonList(
                new HashMap<String, Object>() {{
                    put("guiOrdId", "gui-bad-" + System.currentTimeMillis());
                    // orderId omitted intentionally
                    put("variety", "NORMAL");
                }}
        );
        Map<String, Object> payload = buildValidPayload(false, orderInfo);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .assertThat()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("status", is(false))
                .body("message", equalTo("FAILURE"))
                .body("errorcode", notNullValue())
                .body("data", nullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        Map<String, Object> payload = buildValidPayload(false, defaultOrderInfoList());

        given()
                .headers(getInvalidAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .assertThat()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("status", is(false))
                .body("message", equalTo("FAILURE"))
                .body("errorcode", notNullValue())
                .body("data", nullValue());
    }
}

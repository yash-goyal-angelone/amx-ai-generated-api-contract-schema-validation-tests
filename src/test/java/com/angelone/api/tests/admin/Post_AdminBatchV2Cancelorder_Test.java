package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import org.hamcrest.Matchers;

import java.util.*;

import static io.restassured.RestAssured.given;

public class Post_AdminBatchV2Cancelorder_Test {

    private static String adminToken;

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";

        // TODO: Generate S2S admin token
        // s2sTokenGenerator tokenGen = new s2sTokenGenerator();
        // adminToken = tokenGen.generateToken1("YOUR_CLIENT_ID");

        // Fallback to system property / environment variable
        adminToken = System.getProperty("ADMIN_TOKEN", "YOUR_TOKEN_HERE");
    }

    /**
     * Helper to build a full valid payload with realistic order data.
     */
    private Map<String, Object> buildFullValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("isAsync", false);

        List<Map<String, Object>> orderInfoList = new ArrayList<>();

        Map<String, Object> order1 = new HashMap<>();
        order1.put("guiOrdId", "gui-" + System.currentTimeMillis());
        order1.put("orderId", "order-" + System.currentTimeMillis());
        order1.put("variety", "NORMAL");
        orderInfoList.add(order1);

        Map<String, Object> order2 = new HashMap<>();
        order2.put("guiOrdId", "gui-" + (System.currentTimeMillis() + 1));
        order2.put("orderId", "order-" + (System.currentTimeMillis() + 1));
        order2.put("variety", "AMO");
        orderInfoList.add(order2);

        payload.put("orderInfo", orderInfoList);
        return payload;
    }

    /**
     * Helper to build a minimal valid payload (only required fields).
     */
    private Map<String, Object> buildMinimalValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("isAsync", true);

        List<Map<String, Object>> orderInfoList = new ArrayList<>();
        Map<String, Object> order = new HashMap<>();
        order.put("guiOrdId", "gui-" + System.currentTimeMillis());
        order.put("orderId", "order-" + System.currentTimeMillis());
        order.put("variety", "NORMAL");
        orderInfoList.add(order);

        payload.put("orderInfo", orderInfoList);
        return payload;
    }

    /**
     * Helper to build a payload with different enum values for variety.
     */
    private Map<String, Object> buildEnumVariationPayload(String variety) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("isAsync", false);

        List<Map<String, Object>> orderInfoList = new ArrayList<>();
        Map<String, Object> order = new HashMap<>();
        order.put("guiOrdId", "gui-" + System.currentTimeMillis());
        order.put("orderId", "order-" + System.currentTimeMillis());
        order.put("variety", variety);
        orderInfoList.add(order);

        payload.put("orderInfo", orderInfoList);
        return payload;
    }

    /**
     * SUCCESS: Validate full contract for a successful cancellation request.
     */
    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> requestBody = buildFullValidPayload();

        given()
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", "C123456")
                .contentType(ContentType.JSON)
                .body(requestBody)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .assertThat()
                .statusCode(Matchers.anyOf(Matchers.is(200), Matchers.is(206)))
                .contentType(ContentType.JSON)
                .body("status", Matchers.anyOf(Matchers.is(true), Matchers.is(false)))
                .body("message", Matchers.anyOf(Matchers.equalTo("SUCCESS"), Matchers.equalTo("FAILURE")))
                .body("errorcode", Matchers.anyOf(Matchers.nullValue(), Matchers.notNullValue()))
                .body("data.orderStatus", Matchers.notNullValue())
                .body("data.orderStatus", Matchers.instanceOf(List.class))
                .body("data.orderStatus.size()", Matchers.greaterThanOrEqualTo(1))
                .body("data.orderStatus[0].guiOrdId", Matchers.notNullValue())
                .body("data.orderStatus[0].orderId", Matchers.notNullValue())
                .body("data.orderStatus[0].status", Matchers.notNullValue())
                .body("data.orderStatus[0].statusCode", Matchers.notNullValue())
                .body("data.orderStatus[0].statusCode", Matchers.instanceOf(Integer.class));
    }

    /**
     * SUCCESS: Validate that the API accepts the minimal required payload.
     */
    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, Object> requestBody = buildMinimalValidPayload();

        given()
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", "TEST001")
                .contentType(ContentType.JSON)
                .body(requestBody)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .assertThat()
                .statusCode(Matchers.anyOf(Matchers.is(200), Matchers.is(206)))
                .contentType(ContentType.JSON)
                .body("status", Matchers.anyOf(Matchers.is(true), Matchers.is(false)))
                .body("message", Matchers.anyOf(Matchers.equalTo("SUCCESS"), Matchers.equalTo("FAILURE")))
                .body("data.orderStatus", Matchers.notNullValue())
                .body("data.orderStatus[0].variety", Matchers.equalTo("NORMAL"));
    }

    /**
     * SUCCESS: Validate that all allowed enum values for 'variety' are accepted.
     */
    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        List<String> allowedVarieties = Arrays.asList("NORMAL", "STOPLOSS", "AMO", "ROBO", "CO");

        for (String variety : allowedVarieties) {
            Map<String, Object> requestBody = buildEnumVariationPayload(variety);

            given()
                    .header("Authorization", "Bearer " + adminToken)
                    .header("X-Client-Id", "C123456")
                    .contentType(ContentType.JSON)
                    .body(requestBody)
            .when()
                    .post("/admin/batch/v2/cancelOrder")
            .then()
                    .assertThat()
                    .statusCode(Matchers.anyOf(Matchers.is(200), Matchers.is(206)))
                    .contentType(ContentType.JSON)
                    .body("status", Matchers.anyOf(Matchers.is(true), Matchers.is(false)))
                    .body("data.orderStatus[0].variety", Matchers.equalTo(variety));
        }
    }

    /**
     * NEGATIVE: Send malformed request (missing required field) and verify 400 response contract.
     */
    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        Map<String, Object> malformedPayload = new HashMap<>();
        // Intentionally omit 'orderInfo' which is required
        malformedPayload.put("isAsync", false);

        Response response =
                given()
                        .header("Authorization", "Bearer " + adminToken)
                        .header("X-Client-Id", "C123456")
                        .contentType(ContentType.JSON)
                        .body(malformedPayload)
                .when()
                        .post("/admin/batch/v2/cancelOrder")
                .then()
                        .assertThat()
                        .statusCode(400)
                        .contentType(ContentType.JSON)
                        .body("status", Matchers.is(false))
                        .body("message", Matchers.equalTo("FAILURE"))
                        .body("errorcode", Matchers.notNullValue())
                        .extract()
                        .response();

        // Additional schema checks for error response
        response.then().body("errorcode", Matchers.anyOf(
                Matchers.equalTo("AB11001"),
                Matchers.equalTo("AB11002"),
                Matchers.equalTo("AB11003")
        ));
    }

    /**
     * NEGATIVE: Unauthorized request (invalid or missing token) and verify 403 response contract.
     */
    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        Map<String, Object> requestBody = buildFullValidPayload();

        given()
                // No Authorization header or invalid token
                .header("X-Client-Id", "C123456")
                .contentType(ContentType.JSON)
                .body(requestBody)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .assertThat()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("status", Matchers.is(false))
                .body("message", Matchers.equalTo("FAILURE"))
                .body("errorcode", Matchers.notNullValue())
                .body("errorcode", Matchers.anyOf(
                        Matchers.equalTo("AB11001"),
                        Matchers.equalTo("AB11002"),
                        Matchers.equalTo("AB11003")
                ));
    }
}
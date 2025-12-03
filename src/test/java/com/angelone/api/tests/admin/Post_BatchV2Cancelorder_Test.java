package com.angelone.api.tests.user;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_BatchV2Cancelorder_Test {

    private static String accessToken;

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";
        setupUserAuth();
    }

    private void setupUserAuth() {
        // STEP 1: Get initial bearer token from environment
        String initialToken = System.getProperty("ACCESS_TOKEN");
        if (initialToken == null || initialToken.isEmpty()) {
            throw new RuntimeException("ACCESS_TOKEN not set in environment");
        }

        // STEP 2: Call login API to get actual access token
        Map<String, Object> loginPayload = new HashMap<>();
        loginPayload.put("requestIDType", "USERID");
        loginPayload.put("requestID", "S60192979"); // TODO: externalise to config
        loginPayload.put("passOrPIN", "2475");      // TODO: externalise to config

        Response loginResponse = given()
                .baseUri("https://login-service-uat.angelone.in")
                .header("Authorization", "Bearer " + initialToken)
                .header("X-SourceID", "5")
                .header("X-UserType", "1")
                .header("X-ClientLocalIP", "172.29.24.126")
                .header("X-ClientPublicIP", "172.29.24.126")
                .header("X-MACAddress", "0")
                .header("X-OperatingSystem", "Ubuntu")
                .header("X-DeviceID", "1234")
                .contentType(ContentType.JSON)
                .body(loginPayload)
                .when()
                .post("/login/v5/loginWithMPIN")
                .then()
                .statusCode(200)
                .extract()
                .response();

        // STEP 3: Extract access token from response
        accessToken = loginResponse.path("data.accesstoken");
        if (accessToken == null || accessToken.isEmpty()) {
            throw new RuntimeException("Failed to get access token from login response");
        }
        System.out.println("✓ Access token obtained successfully");
    }

    private Map<String, String> commonHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + accessToken);
        headers.put("X-UserType", "1");
        headers.put("X-SourceID", "5");
        headers.put("X-ClientLocalIP", "172.29.24.126");
        headers.put("X-ClientPublicIP", "172.29.24.126");
        headers.put("X-MACAddress", "0");
        headers.put("X-Request-Id", "req-" + System.currentTimeMillis());
        headers.put("X-SystemInfo", "Ubuntu-20.04");
        headers.put("X-Order-Uniqueno", "order-" + System.currentTimeMillis());
        headers.put("X-Location", "IN");
        headers.put("X-AppID", "APP123");
        headers.put("X-Gm-Id", "GM001"); // required header
        return headers;
    }

    private Map<String, Object> buildValidPayload(boolean async, String variety) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("isAsync", async);

        List<Map<String, String>> orderInfo = new ArrayList<>();
        Map<String, String> order1 = new HashMap<>();
        order1.put("guiOrdId", "gui-" + System.currentTimeMillis());
        order1.put("orderId", "ord-" + System.currentTimeMillis());
        order1.put("variety", variety);
        orderInfo.add(order1);

        // add a second order for richer contract validation
        Map<String, String> order2 = new HashMap<>();
        order2.put("guiOrdId", "gui-" + (System.currentTimeMillis() + 1));
        order2.put("orderId", "ord-" + (System.currentTimeMillis() + 1));
        order2.put("variety", variety);
        orderInfo.add(order2);

        payload.put("orderInfo", orderInfo);
        return payload;
    }

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> requestBody = buildValidPayload(false, "NORMAL");

        given()
                .headers(commonHeaders())
                .queryParam("batchtag", "batch-" + System.currentTimeMillis())
                .contentType(ContentType.JSON)
                .body(requestBody)
        .when()
                .post("/batch/v2/cancelOrder")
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
                .body("data.orderStatus[0].statusCode", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        // Minimal payload – only required fields (isAsync and a single orderInfo entry)
        Map<String, Object> payload = new HashMap<>();
        payload.put("isAsync", true);

        List<Map<String, String>> orderInfo = new ArrayList<>();
        Map<String, String> order = new HashMap<>();
        order.put("guiOrdId", "gui-" + System.currentTimeMillis());
        order.put("orderId", "ord-" + System.currentTimeMillis());
        order.put("variety", "NORMAL");
        orderInfo.add(order);
        payload.put("orderInfo", orderInfo);

        given()
                .headers(commonHeaders())
                .queryParam("batchtag", "minimal-" + System.currentTimeMillis())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/batch/v2/cancelOrder")
        .then()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)))
                .body("message", anyOf(equalTo("SUCCESS"), equalTo("FAILURE")))
                .body("data.orderStatus", notNullValue())
                .body("data.orderStatus[0].guiOrdId", notNullValue())
                .body("data.orderStatus[0].orderId", notNullValue())
                .body("data.orderStatus[0].status", notNullValue())
                .body("data.orderStatus[0].statusCode", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testEnumValidationVariety() {
        // Variety field can be NORMAL, AMO, etc. Test two valid values.
        List<String> validVarieties = Arrays.asList("NORMAL", "AMO");
        for (String variety : validVarieties) {
            Map<String, Object> payload = buildValidPayload(false, variety);

            given()
                    .headers(commonHeaders())
                    .queryParam("batchtag", "enum-" + variety + "-" + System.currentTimeMillis())
                    .contentType(ContentType.JSON)
                    .body(payload)
            .when()
                    .post("/batch/v2/cancelOrder")
            .then()
                    .statusCode(anyOf(is(200), is(206)))
                    .body("status", anyOf(is(true), is(false)))
                    .body("message", anyOf(equalTo("SUCCESS"), equalTo("FAILURE")))
                    .body("data.orderStatus", notNullValue())
                    .body("data.orderStatus[0].status", notNullValue());
        }
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        // Payload missing required 'orderInfo' field
        Map<String, Object> invalidPayload = new HashMap<>();
        invalidPayload.put("isAsync", false);
        // intentionally omit orderInfo

        given()
                .headers(commonHeaders())
                .queryParam("batchtag", "badrequest-" + System.currentTimeMillis())
                .contentType(ContentType.JSON)
                .body(invalidPayload)
        .when()
                .post("/batch/v2/cancelOrder")
        .then()
                .statusCode(400)
                .body("status", is(false))
                .body("message", equalTo("FAILURE"))
                .body("errorcode", notNullValue())
                .body("data", nullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse403() {
        // Omit Authorization header to simulate unauthorized access
        Map<String, Object> payload = buildValidPayload(false, "NORMAL");

        given()
                .headers(commonHeadersWithoutAuth())
                .queryParam("batchtag", "unauth-" + System.currentTimeMillis())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/batch/v2/cancelOrder")
        .then()
                .statusCode(403)
                .body("status", is(false))
                .body("message", equalTo("FAILURE"))
                .body("errorcode", notNullValue())
                .body("data", nullValue());
    }

    private Map<String, String> commonHeadersWithoutAuth() {
        Map<String, String> headers = commonHeaders();
        headers.remove("Authorization");
        return headers;
    }
}
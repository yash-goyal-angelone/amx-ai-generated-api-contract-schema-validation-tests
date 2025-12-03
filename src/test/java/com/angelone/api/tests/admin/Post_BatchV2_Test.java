package com.angelone.api.tests.user;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import org.hamcrest.Matcher;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_BatchV2_Test {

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
        loginPayload.put("requestID", "S60192979"); // TODO: externalise
        loginPayload.put("passOrPIN", "2475");      // TODO: externalise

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
        headers.put("X-UserType", "1");
        headers.put("X-SourceID", "5");
        headers.put("X-ClientLocalIP", "172.29.24.126");
        headers.put("X-ClientPublicIP", "172.29.24.126");
        headers.put("X-MACAddress", "0");
        headers.put("X-SystemInfo", "TestSystem");
        headers.put("X-Location", "IN");
        headers.put("X-GM-ID", "GM12345"); // required
        headers.put("X-AppID", "APP001");
        return headers;
    }

    private Map<String, Object> buildPlaceOrderPayload() {
        Map<String, Object> placeOrder = new HashMap<>();
        placeOrder.put("tradingsymbol", "INFY-EQ");
        placeOrder.put("exchange", "NSE");
        placeOrder.put("ordertype", "LIMIT");
        placeOrder.put("transactiontype", "BUY");
        placeOrder.put("quantity", "1");
        placeOrder.put("price", "1500.00");
        placeOrder.put("variety", "NORMAL");
        placeOrder.put("producttype", "INTRADAY");
        placeOrder.put("duration", "DAY");
        placeOrder.put("symboltoken", "1594");
        // optional realistic fields
        placeOrder.put("disclosedquantity", "0");
        placeOrder.put("isOrderDelayed", false);
        placeOrder.put("guiOrderId", "test-" + System.currentTimeMillis());
        return placeOrder;
    }

    private Map<String, Object> buildOrderMap(String operation, Map<String, Object> orderDetails) {
        Map<String, Object> order = new HashMap<>();
        order.put("operation", operation);
        if ("place".equalsIgnoreCase(operation)) {
            order.put("placeOrder", orderDetails);
        } else if ("cancel".equalsIgnoreCase(operation)) {
            order.put("cancelOrder", orderDetails);
        } else if ("modify".equalsIgnoreCase(operation)) {
            order.put("modifyOrder", orderDetails);
        }
        return order;
    }

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> orders = new ArrayList<>();
        orders.add(buildOrderMap("place", buildPlaceOrderPayload()));
        payload.put("orders", orders);

        given()
                .headers(commonHeaders())
                .auth().oauth2(accessToken)
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/batch/v2")
        .then()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", notNullValue())
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", notNullValue())
                .body("data", instanceOf(List.class));
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        // Minimal payload: only required fields for a place order
        Map<String, Object> minimalPlace = new HashMap<>();
        minimalPlace.put("tradingsymbol", "SBIN-EQ");
        minimalPlace.put("exchange", "NSE");
        minimalPlace.put("ordertype", "MARKET");
        minimalPlace.put("transactiontype", "SELL");
        minimalPlace.put("quantity", "1");
        minimalPlace.put("variety", "NORMAL");

        Map<String, Object> payload = new HashMap<>();
        payload.put("orders", Collections.singletonList(buildOrderMap("place", minimalPlace)));

        given()
                .headers(commonHeaders())
                .auth().oauth2(accessToken)
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/batch/v2")
        .then()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", equalTo(true))
                .body("data", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testEnumValidation() {
        String[] orderTypes = {"MARKET", "LIMIT", "STOPLOSS_LIMIT", "STOPLOSS_MARKET", "SPREAD_ORDER", "2_LEGGED_ORDER", "3_LEGGED_ORDER"};
        String[] transactionTypes = {"BUY", "SELL"};

        for (String ot : orderTypes) {
            for (String tt : transactionTypes) {
                Map<String, Object> order = new HashMap<>();
                order.put("tradingsymbol", "RELIANCE-EQ");
                order.put("exchange", "NSE");
                order.put("ordertype", ot);
                order.put("transactiontype", tt);
                order.put("quantity", "1");
                order.put("variety", "NORMAL");
                order.put("price", "2500.00"); // price needed for LIMIT types
                order.put("duration", "DAY");

                Map<String, Object> payload = new HashMap<>();
                payload.put("orders", Collections.singletonList(buildOrderMap("place", order)));

                given()
                        .headers(commonHeaders())
                        .auth().oauth2(accessToken)
                        .contentType(ContentType.JSON)
                        .body(payload)
                .when()
                        .post("/batch/v2")
                .then()
                        .statusCode(anyOf(is(200), is(206)))
                        .body("status", equalTo(true));
            }
        }
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        // Missing required field 'operation'
        Map<String, Object> malformedOrder = new HashMap<>();
        malformedOrder.put("placeOrder", buildPlaceOrderPayload());

        Map<String, Object> payload = new HashMap<>();
        payload.put("orders", Collections.singletonList(malformedOrder));

        given()
                .headers(commonHeaders())
                .auth().oauth2(accessToken)
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/batch/v2")
        .then()
                .statusCode(400)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse403() {
        // Use an invalid token
        Map<String, Object> payload = new HashMap<>();
        payload.put("orders", Collections.singletonList(buildOrderMap("place", buildPlaceOrderPayload())));

        given()
                .headers(commonHeaders())
                .auth().oauth2("invalid-token")
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/batch/v2")
        .then()
                .statusCode(403)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }
}
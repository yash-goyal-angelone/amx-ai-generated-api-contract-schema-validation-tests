package com.angelone.api.tests.user;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_OrderV2Getrangecoverorder_Test {

    private static String accessToken;
    private static final String CLIENT_ID = "J61939018";

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://amxuat.internal.angelone.in";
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
                .header("X-SystemInfo", "")
                .header("X-Location", "")
                .header("X-AppID", "")
                .header("X-ProductVersion", "")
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

    private Map<String, String> getAuthHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + accessToken);
        headers.put("X-Client-Id", CLIENT_ID);
        return headers;
    }

    private Map<String, String> getCommonHeaders() {
        Map<String, String> headers = getAuthHeaders();
        headers.put("X-UserType", "1");
        headers.put("X-SourceID", "5");
        headers.put("X-ClientLocalIP", "172.29.24.126");
        headers.put("X-ClientPublicIP", "172.29.24.126");
        headers.put("X-MACAddress", "0");
        headers.put("X-Request-Id", "test-" + System.currentTimeMillis());
        headers.put("X-SystemInfo", "Ubuntu");
        headers.put("X-Location", "IN");
        headers.put("X-AppID", "ANGELONE");
        return headers;
    }

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("exchange", "NSE");
        payload.put("symboltoken", "3045"); // SBIN-EQ token
        payload.put("transactiontype", "BUY");
        return payload;
    }

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        given()
                .headers(getCommonHeaders())
                .contentType(ContentType.JSON)
                .body(buildValidPayload())
        .when()
                .post("/order/v2/getRangeCoverOrder")
        .then()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data.exchange", notNullValue())
                .body("data.highRange", notNullValue())
                .body("data.lowRange", notNullValue())
                .body("data.maxPercent", notNullValue())
                .body("data.symboltoken", notNullValue())
                .body("data.transactiontype", notNullValue())
                .body("data.exchange", instanceOf(String.class))
                .body("data.highRange", anyOf(instanceOf(Float.class), instanceOf(Double.class)))
                .body("data.lowRange", anyOf(instanceOf(Float.class), instanceOf(Double.class)))
                .body("data.maxPercent", anyOf(instanceOf(Float.class), instanceOf(Double.class)))
                .body("data.symboltoken", instanceOf(String.class))
                .body("data.transactiontype", instanceOf(String.class));
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        // All fields are required by schema, so reuse the valid payload
        given()
                .headers(getCommonHeaders())
                .contentType(ContentType.JSON)
                .body(buildValidPayload())
        .when()
                .post("/order/v2/getRangeCoverOrder")
        .then()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data.exchange", equalTo("NSE"))
                .body("data.symboltoken", equalTo("3045"))
                .body("data.transactiontype", equalTo("BUY"));
    }

    @DataProvider(name = "transactionTypes")
    public Object[][] transactionTypes() {
        return new Object[][]{
                {"BUY"},
                {"SELL"}
        };
    }

    @Test(groups = {"user", "smoke"}, dataProvider = "transactionTypes")
    public void testEnumValidation(String txnType) {
        Map<String, Object> payload = buildValidPayload();
        payload.put("transactiontype", txnType);

        given()
                .headers(getCommonHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/order/v2/getRangeCoverOrder")
        .then()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data.transactiontype", equalTo(txnType));
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        // Missing required field 'exchange'
        Map<String, Object> invalidPayload = new HashMap<>();
        invalidPayload.put("symboltoken", "3045");
        invalidPayload.put("transactiontype", "BUY");

        given()
                .headers(getCommonHeaders())
                .contentType(ContentType.JSON)
                .body(invalidPayload)
        .when()
                .post("/order/v2/getRangeCoverOrder")
        .then()
                .statusCode(400)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse403() {
        // Use an invalid token
        Map<String, String> badAuthHeaders = new HashMap<>(getCommonHeaders());
        badAuthHeaders.put("Authorization", "Bearer invalid-token");

        given()
                .headers(badAuthHeaders)
                .contentType(ContentType.JSON)
                .body(buildValidPayload())
        .when()
                .post("/order/v2/getRangeCoverOrder")
        .then()
                .statusCode(403)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }
}

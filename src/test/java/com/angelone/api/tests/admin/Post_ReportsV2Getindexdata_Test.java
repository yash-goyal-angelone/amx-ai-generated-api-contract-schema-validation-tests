package com.angelone.api.tests.user;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_ReportsV2Getindexdata_Test {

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

    private Map<String, String> commonHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + accessToken);
        headers.put("X-UserType", "1");
        headers.put("X-SourceID", "5");
        headers.put("X-ClientLocalIP", "172.29.24.126");
        headers.put("X-ClientPublicIP", "172.29.24.126");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-SystemInfo", "Linux");
        headers.put("X-Location", "Bangalore");
        headers.put("X-AppID", "ANGELONE_APP");
        return headers;
    }

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("exch_name", "NSE");
        payload.put("index_name", "NIFTY 50");
        return payload;
    }

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        given()
                .headers(commonHeaders())
                .contentType(ContentType.JSON)
                .body(buildValidPayload())
        .when()
                .post("/reports/v2/getIndexData")
        .then()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("errorcode", equalTo("SUCCESS"))
                .body("message", equalTo("SUCCESS"))
                .body("data", notNullValue())
                .body("data.close_value", notNullValue())
                .body("data.close_value", instanceOf(Number.class))
                .body("data.exch_seg", notNullValue())
                .body("data.exch_seg", instanceOf(String.class))
                .body("data.exch_time_stamp", notNullValue())
                .body("data.exch_time_stamp", instanceOf(String.class))
                .body("data.high_value", notNullValue())
                .body("data.high_value", instanceOf(Number.class))
                .body("data.index_name", notNullValue())
                .body("data.index_name", instanceOf(String.class))
                .body("data.low_value", notNullValue())
                .body("data.low_value", instanceOf(Number.class))
                .body("data.open_value", notNullValue())
                .body("data.open_value", instanceOf(Number.class))
                .body("data.per_change", notNullValue())
                .body("data.per_change", instanceOf(Number.class))
                .body("data.value", notNullValue())
                .body("data.value", instanceOf(Number.class))
                .body("data.yearly_high", notNullValue())
                .body("data.yearly_high", instanceOf(Number.class))
                .body("data.yearly_low", notNullValue())
                .body("data.yearly_low", instanceOf(Number.class));
    }

    @Test(groups = {"user", "smoke"})
    public void testMinimalPayload() {
        // Payload contains only the two required fields
        Map<String, Object> minimalPayload = new HashMap<>();
        minimalPayload.put("exch_name", "BSE");
        minimalPayload.put("index_name", "SENSEX");

        given()
                .headers(commonHeaders())
                .contentType(ContentType.JSON)
                .body(minimalPayload)
        .when()
                .post("/reports/v2/getIndexData")
        .then()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data", notNullValue())
                .body("data.index_name", equalTo("SENSEX"));
    }

    @Test(groups = {"user", "smoke"})
    public void testInvalidRequest400() {
        // Missing required field 'index_name'
        Map<String, Object> invalidPayload = new HashMap<>();
        invalidPayload.put("exch_name", "NSE");

        given()
                .headers(commonHeaders())
                .contentType(ContentType.JSON)
                .body(invalidPayload)
        .when()
                .post("/reports/v2/getIndexData")
        .then()
                .statusCode(400)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testUnauthorized403() {
        // Use an invalid token
        Map<String, String> badHeaders = new HashMap<>(commonHeaders());
        badHeaders.put("Authorization", "Bearer invalid-token");

        given()
                .headers(badHeaders)
                .contentType(ContentType.JSON)
                .body(buildValidPayload())
        .when()
                .post("/reports/v2/getIndexData")
        .then()
                .statusCode(403)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }
}
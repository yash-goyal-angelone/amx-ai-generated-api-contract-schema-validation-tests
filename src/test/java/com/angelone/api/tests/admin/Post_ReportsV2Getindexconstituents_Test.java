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

public class Post_ReportsV2Getindexconstituents_Test {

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
        loginPayload.put("requestID", "S60192979");   // TODO: externalise to config
        loginPayload.put("passOrPIN", "2475");        // TODO: externalise to config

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
            throw new RuntimeException("Failed to obtain access token from login response");
        }
        System.out.println("✓ Access token obtained successfully");
    }

    private Map<String, Object> buildFullPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("sessionId", "test-" + System.currentTimeMillis());
        payload.put("userId", "test-" + System.currentTimeMillis());
        return payload;
    }

    private Map<String, Object> buildMinimalPayload() {
        // According to schema both fields are optional, send only sessionId
        Map<String, Object> payload = new HashMap<>();
        payload.put("sessionId", "test-" + System.currentTimeMillis());
        return payload;
    }

    private Map<String, String> commonHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + accessToken);
        headers.put("X-UserType", "1");
        headers.put("X-SourceID", "5");
        headers.put("X-ClientLocalIP", "172.29.24.126");
        headers.put("X-ClientPublicIP", "172.29.24.126");
        headers.put("X-MACAddress", "0");
        headers.put("X-SystemInfo", "");
        headers.put("X-Location", "");
        headers.put("X-AppID", "");
        headers.put("X-OperatingSystem", "Ubuntu");
        headers.put("X-DeviceID", "1234");
        return headers;
    }

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        given()
                .headers(commonHeaders())
                .contentType(ContentType.JSON)
                .body(buildFullPayload())
        .when()
                .post("/reports/v2/getIndexConstituents")
        .then()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data.getIndexConstituentsMultiInfo", notNullValue())
                .body("data.getIndexConstituentsMultiInfo.size()", greaterThanOrEqualTo(0))
                .body("data.getIndexConstituentsMultiInfo[0].freeFloatCapt", anyOf(nullValue(), instanceOf(Number.class)))
                .body("data.getIndexConstituentsMultiInfo[0].indexName", anyOf(nullValue(), instanceOf(String.class)))
                .body("data.getIndexConstituentsMultiInfo[0].symbol", anyOf(nullValue(), instanceOf(String.class)));
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        given()
                .headers(commonHeaders())
                .contentType(ContentType.JSON)
                .body(buildMinimalPayload())
        .when()
                .post("/reports/v2/getIndexConstituents")
        .then()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data.getIndexConstituentsMultiInfo", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testEnumValidationInResponse() {
        given()
                .headers(commonHeaders())
                .contentType(ContentType.JSON)
                .body(buildFullPayload())
        .when()
                .post("/reports/v2/getIndexConstituents")
        .then()
                .statusCode(200)
                .body("errorcode", anyOf(equalTo("AB11001"), equalTo("AB11002"), equalTo("AB11003")))
                .body("message", anyOf(equalTo("SUCCESS"), equalTo("FAILURE")))
                .body("status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        // Send malformed payload (missing both fields)
        given()
                .headers(commonHeaders())
                .contentType(ContentType.JSON)
                .body(new HashMap<>())
        .when()
                .post("/reports/v2/getIndexConstituents")
        .then()
                .statusCode(400)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse403() {
        // Use an invalid token
        Map<String, String> badHeaders = new HashMap<>(commonHeaders());
        badHeaders.put("Authorization", "Bearer invalid-token");

        given()
                .headers(badHeaders)
                .contentType(ContentType.JSON)
                .body(buildFullPayload())
        .when()
                .post("/reports/v2/getIndexConstituents")
        .then()
                .statusCode(403)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }
}
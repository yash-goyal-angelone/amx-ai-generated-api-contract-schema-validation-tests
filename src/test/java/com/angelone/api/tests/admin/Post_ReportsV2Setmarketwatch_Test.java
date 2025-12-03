package com.angelone.api.tests.user;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_ReportsV2Setmarketwatch_Test {

    private static String accessToken;
    private static final String CLIENT_ID = "J61939018";

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://amxuat.internal.angelone.in";
        setupUserAuth();
    }

    private void setupUserAuth() {
        // STEP 1: Generate fetchTokenHashStr
        String apiSecret = System.getProperty("SSOAPISecret");
        String apiKey = System.getProperty("SSOAPIKey");
        if (apiSecret == null || apiSecret.isEmpty() || apiKey == null || apiKey.isEmpty()) {
            throw new RuntimeException("SSOAPISecret and SSOAPIKey must be set");
        }

        String sigString = apiSecret + "|" + CLIENT_ID;
        String fetchTokenHashStr = generateSHA256Hash(sigString);
        System.out.println("✓ Generated auth hash");

        // STEP 2: Call SSO API to get non_trade_access_token
        Response ssoResponse = given()
                .baseUri("https://login-service-uat.angelone.in")
                .queryParam("api-key", apiKey)
                .queryParam("auth-token", fetchTokenHashStr)
                .queryParam("client-id", CLIENT_ID)
                .header("Content-Type", "application/json")
                .header("X-DeviceID", "1234")
                .header("X-ClientLocalIP", "1")
                .header("X-ClientPublicIP", "1")
                .header("X-MACAddress", "1")
                .header("X-SystemInfo", "1")
                .header("X-AppID", "1")
                .header("X-ProductVersion", "1")
                .header("X-SourceID", "5")
                .header("X-OperatingSystem", "1")
                .header("ApplicationName", "1")
                .header("X-UserType", "1")
                .header("X-Ts", "SF")
                .when()
                .get("/login/v3/sso")
                .then()
                .statusCode(200)
                .extract()
                .response();

        String nonTradeAccessToken = ssoResponse.path("data.TokenDetails.non_trade_access_token");
        if (nonTradeAccessToken == null || nonTradeAccessToken.isEmpty()) {
            throw new RuntimeException("Failed to get non_trade_access_token from SSO");
        }
        System.out.println("✓ Got SSO token");

        // STEP 3: Login with MPIN to get final access token
        Map<String, Object> loginPayload = new HashMap<>();
        loginPayload.put("requestIDType", "USERID");
        loginPayload.put("requestID", CLIENT_ID);
        loginPayload.put("passOrPIN", "8145");

        Response loginResponse = given()
                .baseUri("https://login-service-uat.angelone.in")
                .header("Authorization", "Bearer " + nonTradeAccessToken)
                .header("X-SourceID", "5")
                .header("X-UserType", "1")
                .header("X-ClientLocalIP", "SDF")
                .header("X-ClientPublicIP", "SFD")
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

        // STEP 4: Extract final access token
        accessToken = loginResponse.path("data.accesstoken");
        if (accessToken == null || accessToken.isEmpty()) {
            throw new RuntimeException("Failed to get access token from login response");
        }
        System.out.println("✓ Access token obtained successfully");
    }

    private static String generateSHA256Hash(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Error generating SHA-256 hash", e);
        }
    }

    private Map<String, String> getAuthHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + accessToken);
        headers.put("X-Client-Id", CLIENT_ID);
        // Additional mandatory headers for the API
        headers.put("X-UserType", "1");
        headers.put("X-SourceID", "5");
        headers.put("X-ClientLocalIP", "172.29.24.126");
        headers.put("X-ClientPublicIP", "172.29.24.126");
        headers.put("X-MACAddress", "0");
        headers.put("X-Request-Id", UUID.randomUUID().toString());
        headers.put("X-SystemInfo", "Ubuntu");
        headers.put("X-Location", "IN");
        headers.put("X-AppID", "APP123");
        return headers;
    }

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        long ts = System.currentTimeMillis();
        payload.put("sessionId", "test-" + ts);
        payload.put("userId", "test-" + ts);
        payload.put("watchInfo", "EquityWatch-" + ts);
        return payload;
    }

    private Map<String, Object> buildMinimalPayload() {
        // All fields are required, so minimal is same as full in this case
        return buildValidPayload();
    }

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> requestBody = buildValidPayload();

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(requestBody)
        .when()
                .post("/reports/v2/setMarketWatch")
        .then()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("errorcode", nullValue())
                .body("message", equalTo("SUCCESS"))
                .body("data", notNullValue())
                .body("data.message", notNullValue())
                .body("data.userId", equalTo(requestBody.get("userId")))
                .body("data.message", instanceOf(String.class))
                .body("data.userId", instanceOf(String.class));
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, Object> requestBody = buildMinimalPayload();

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(requestBody)
        .when()
                .post("/reports/v2/setMarketWatch")
        .then()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data.userId", equalTo(requestBody.get("userId")))
                .body("data.message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        // Missing required field 'userId'
        Map<String, Object> invalidPayload = new HashMap<>();
        long ts = System.currentTimeMillis();
        invalidPayload.put("sessionId", "test-" + ts);
        invalidPayload.put("watchInfo", "InvalidWatch-" + ts);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(invalidPayload)
        .when()
                .post("/reports/v2/setMarketWatch")
        .then()
                .statusCode(400)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data", nullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse403() {
        Map<String, Object> requestBody = buildValidPayload();

        // Use an invalid token
        Map<String, String> badHeaders = new HashMap<>(getAuthHeaders());
        badHeaders.put("Authorization", "Bearer invalid-token");

        given()
                .headers(badHeaders)
                .contentType(ContentType.JSON)
                .body(requestBody)
        .when()
                .post("/reports/v2/setMarketWatch")
        .then()
                .statusCode(403)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data", nullValue());
    }
}
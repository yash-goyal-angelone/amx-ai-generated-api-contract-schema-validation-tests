package com.angelone.api.tests.user;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_V5BatchOrders_Test {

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
        // Required static headers for user APIs
        headers.put("X-UserType", "1");
        headers.put("X-SourceID", "5");
        headers.put("X-ClientLocalIP", "172.29.24.126");
        headers.put("X-ClientPublicIP", "172.29.24.126");
        headers.put("X-MACAddress", "0");
        headers.put("X-Request-Id", UUID.randomUUID().toString());
        headers.put("X-SystemInfo", "Ubuntu");
        headers.put("X-Location", "India");
        headers.put("X-GM-ID", "GM12345");
        headers.put("X-AppID", "APP001");
        return headers;
    }

    private Map<String, Object> buildFullPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("id", "test-" + System.currentTimeMillis());
        payload.put("isAsync", false);
        payload.put("isCustomSorted", true);

        Map<String, Object> order = new HashMap<>();
        order.put("symbolToken", "26000"); // INFY-EQ example
        order.put("exchangeSegment", "nse_cm");
        order.put("transactionType", "B");
        order.put("variety", "NORMAL");
        order.put("orderType", "L");
        order.put("productType", "NRML");
        order.put("quantity", "1");
        order.put("price", "1500.00");
        order.put("duration", "DAY");
        order.put("guiOrderId", "gui-" + System.currentTimeMillis());
        order.put("orderTag", "testTag");
        order.put("isNewAmoOrder", false);
        order.put("isOrderDelayed", false);
        order.put("isSetExitMultiOrder", false);
        order.put("ltp", "1495.00");
        order.put("orderRoutingType", "MARKET");
        order.put("stopLoss", "0.0");
        order.put("squareOff", "0.0");
        order.put("trailTickYesNo", "NO");
        order.put("trailingStopLoss", "0.0");
        order.put("triggerPrice", "0.0");
        order.put("strategyCode", "0");
        order.put("disclosedQuantity", "0");
        order.put("basketID", "");
        order.put("acPosSqrOffFlag", "N");
        order.put("retryGuiOrderId", "");
        order.put("setExitGuiOrderId", "");
        order.put("setExitOrderType", "");
        order.put("targetPrice", "0.0");
        order.put("targetTriggerPrice", "0.0");
        order.put("stopLossPrice", "0.0");
        order.put("stopLossTriggerPrice", "0.0");
        order.put("orderValidityDate", "");
        order.put("endDate", "");

        // priceFeedData (optional)
        Map<String, String> priceFeed = new HashMap<>();
        priceFeed.put("highCircuitPrice", "1600.00");
        priceFeed.put("highLimitProtectionPrice", "1580.00");
        priceFeed.put("lowCircuitPrice", "1400.00");
        priceFeed.put("lowLimitProtectionPrice", "1420.00");
        priceFeed.put("ltp", "1495.00");
        priceFeed.put("priceFeedLastUpdateTime", String.valueOf(System.currentTimeMillis()));
        order.put("priceFeedData", priceFeed);

        // trailInfo (optional)
        Map<String, String> trailInfo = new HashMap<>();
        trailInfo.put("ltp", "1495.00");
        trailInfo.put("maxTrailCount", "5");
        trailInfo.put("trailCeilingValue", "1550.00");
        trailInfo.put("value", "10");
        order.put("trailInfo", trailInfo);

        payload.put("orders", Collections.singletonList(order));
        return payload;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("id", "test-" + System.currentTimeMillis());
        payload.put("isAsync", true);
        payload.put("isCustomSorted", false);

        Map<String, Object> order = new HashMap<>();
        order.put("symbolToken", "26000");
        order.put("exchangeSegment", "nse_cm");
        order.put("transactionType", "B");
        order.put("variety", "NORMAL");
        order.put("orderType", "MKT");
        order.put("productType", "CNC");
        order.put("quantity", "1");
        order.put("duration", "DAY");

        payload.put("orders", Collections.singletonList(order));
        return payload;
    }

    private Map<String, Object> buildEnumVariationPayload(String orderType, String transactionType, String productType, String variety) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("id", "enum-" + System.currentTimeMillis());
        payload.put("isAsync", false);
        payload.put("isCustomSorted", false);

        Map<String, Object> order = new HashMap<>();
        order.put("symbolToken", "26000");
        order.put("exchangeSegment", "nse_cm");
        order.put("transactionType", transactionType);
        order.put("variety", variety);
        order.put("orderType", orderType);
        order.put("productType", productType);
        order.put("quantity", "1");
        order.put("duration", "DAY");
        order.put("price", "1500.00"); // needed for LIMIT etc.

        payload.put("orders", Collections.singletonList(order));
        return payload;
    }

    @Test(groups = {"user, smoke"})
    public void testSuccessContract() {
        Map<String, String> headers = getAuthHeaders();

        given()
                .headers(headers)
                .contentType(ContentType.JSON)
                .body(buildFullPayload())
        .when()
                .post("/v5/batch-orders")
        .then()
                .statusCode(anyOf(is(200), is(206)))
                .body("id", notNullValue())
                .body("data", notNullValue())
                .body("data.size()", greaterThanOrEqualTo(1))
                .body("data[0].orderId", notNullValue())
                .body("data[0].guiOrderId", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)))
                .body("message", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"user, smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, String> headers = getAuthHeaders();

        given()
                .headers(headers)
                .contentType(ContentType.JSON)
                .body(buildMinimalPayload())
        .when()
                .post("/v5/batch-orders")
        .then()
                .statusCode(anyOf(is(200), is(206)))
                .body("id", notNullValue())
                .body("data[0].orderId", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"user, smoke"})
    public void testEnumValidation() {
        Map<String, String> headers = getAuthHeaders();

        // Define sets of valid enum values
        String[] orderTypes = {"MKT", "L", "SL", "SL-M", "SP", "2L", "3L", "OCO_LIMIT", "OCO_MARKET"};
        String[] transactionTypes = {"B", "S"};
        String[] productTypes = {"CNC", "NRML", "MARGIN", "MIS", "BO", "ARB", "CO"};
        String[] varieties = {"NORMAL", "STOPLOSS", "ROBO", "SETEXIT"};

        for (String ot : orderTypes) {
            for (String tt : transactionTypes) {
                for (String pt : productTypes) {
                    for (String var : varieties) {
                        Map<String, Object> payload = buildEnumVariationPayload(ot, tt, pt, var);
                        given()
                                .headers(headers)
                                .contentType(ContentType.JSON)
                                .body(payload)
                        .when()
                                .post("/v5/batch-orders")
                        .then()
                                .statusCode(anyOf(is(200), is(206)))
                                .body("data[0].orderId", notNullValue())
                                .body("data[0].status", anyOf(is(true), is(false)));
                    }
                }
            }
        }
    }

    @Test(groups = {"user, smoke"})
    public void testErrorResponse400() {
        Map<String, String> headers = getAuthHeaders();

        // Malformed payload: missing required 'orders' field
        Map<String, Object> badPayload = new HashMap<>();
        badPayload.put("id", "bad-" + System.currentTimeMillis());
        badPayload.put("isAsync", false);
        badPayload.put("isCustomSorted", false);
        // intentionally omit 'orders'

        given()
                .headers(headers)
                .contentType(ContentType.JSON)
                .body(badPayload)
        .when()
                .post("/v5/batch-orders")
        .then()
                .statusCode(400)
                .body("errorCode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"user, smoke"})
    public void testErrorResponse403() {
        // Omit Authorization header
        Map<String, String> headers = new HashMap<>(getAuthHeaders());
        headers.remove("Authorization");

        given()
                .headers(headers)
                .contentType(ContentType.JSON)
                .body(buildFullPayload())
        .when()
                .post("/v5/batch-orders")
        .then()
                .statusCode(403)
                .body("errorCode", notNullValue())
                .body("message", notNullValue());
    }
}
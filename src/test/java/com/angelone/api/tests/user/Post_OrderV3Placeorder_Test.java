package com.angelone.api.tests.user;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_OrderV3Placeorder_Test {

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

        // STEP 2: Generate dynamic header values
        String timestamp = String.valueOf(System.currentTimeMillis());
        String clientIP = "192.168.1." + (int) (Math.random() * 255);
        System.out.println("✓ Generated dynamic headers: IP=" + clientIP + ", Timestamp=" + timestamp);

        // STEP 3: Call SSO API
        Response ssoResponse = given()
                .baseUri("https://login-service-uat.angelone.in")
                .queryParam("api-key", apiKey)
                .queryParam("auth-token", fetchTokenHashStr)
                .queryParam("client-id", CLIENT_ID)
                .header("Content-Type", "application/json")
                .header("X-DeviceID", "1234")
                .header("X-ClientLocalIP", clientIP)
                .header("X-ClientPublicIP", clientIP)
                .header("X-MACAddress", "1")
                .header("X-SystemInfo", "1")
                .header("X-AppID", "1")
                .header("X-ProductVersion", "1")
                .header("X-SourceID", "5")
                .header("X-OperatingSystem", "1")
                .header("ApplicationName", "1")
                .header("X-UserType", "1")
                .header("X-Ts", timestamp)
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

        // STEP 4: Login with MPIN
        Map<String, Object> loginPayload = new HashMap<>();
        loginPayload.put("requestIDType", "USERID");
        loginPayload.put("requestID", CLIENT_ID);
        loginPayload.put("passOrPIN", "8145");

        Response loginResponse = given()
                .baseUri("https://login-service-uat.angelone.in")
                .header("Authorization", "Bearer " + nonTradeAccessToken)
                .header("X-SourceID", "5")
                .header("X-UserType", "1")
                .header("X-ClientLocalIP", clientIP)
                .header("X-ClientPublicIP", clientIP)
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
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Error generating SHA-256 hash", e);
        }
    }

    private String generateTimestamp() {
        return String.valueOf(System.currentTimeMillis());
    }

    private String generateClientIP() {
        return "192.168.1." + (int) (Math.random() * 255);
    }

    private Map<String, String> getAuthHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + accessToken);
        headers.put("X-Client-Id", CLIENT_ID);
        headers.put("X-Ts", generateTimestamp());
        headers.put("X-ClientLocalIP", generateClientIP());
        headers.put("X-ClientPublicIP", generateClientIP());
        return headers;
    }

    private Map<String, String> getAuthHeadersWithoutToken() {
        Map<String, String> headers = new HashMap<>();
        headers.put("X-Client-Id", CLIENT_ID);
        headers.put("X-Ts", generateTimestamp());
        headers.put("X-ClientLocalIP", generateClientIP());
        headers.put("X-ClientPublicIP", generateClientIP());
        return headers;
    }

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("symboltoken", "3045");
        order.put("tradingsymbol", "SBIN-EQ");
        order.put("exchange", "NSE");
        order.put("ordertype", "LIMIT");
        order.put("producttype", "DELIVERY");
        order.put("transactiontype", "BUY");
        order.put("quantity", "1");
        order.put("price", "1500.0");
        order.put("variety", "NORMAL");
        // optional fields (realistic values)
        order.put("duration", "DAY");
        order.put("basketID", "test-" + System.currentTimeMillis());
        order.put("disclosedquantity", "1");
        order.put("orderValidityDate", "test-" + System.currentTimeMillis());
        order.put("ordertag", "testTag");
        order.put("precision", "2");
        order.put("stoploss", "0");
        order.put("squareoff", "0");
        order.put("stoplossprice", "0");
        order.put("stoplosstriggerprice", "0");
        order.put("targetprice", "0");
        order.put("targettriggerprice", "0");
        order.put("trailTickYesNo", "NO");
        order.put("trailingStopLoss", "0");
        order.put("triggerprice", "0");
        order.put("subSource", "ARQ");
        order.put("strategyCode", "0");
        order.put("ltp", "0");
        order.put("multiplier", "1");
        order.put("tickSize", "0");
        // trailInfo object
        Map<String, String> trailInfo = new HashMap<>();
        trailInfo.put("ltp", "0");
        trailInfo.put("maxTrailCount", "0");
        trailInfo.put("trailCeilingValue", "0");
        trailInfo.put("value", "0");
        order.put("trailInfo", trailInfo);
        return order;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("symboltoken", "3045");
        order.put("tradingsymbol", "SBIN-EQ");
        order.put("exchange", "NSE");
        order.put("ordertype", "LIMIT");
        order.put("producttype", "DELIVERY");
        order.put("transactiontype", "BUY");
        order.put("quantity", "1");
        order.put("price", "1500.0");
        order.put("variety", "NORMAL");
        return order;
    }

    private Map<String, Object> buildInvalidPayload_MissingField(String field) {
        Map<String, Object> payload = buildValidPayload();
        payload.remove(field);
        return payload;
    }

    private Map<String, Object> buildInvalidPayload_WrongType() {
        Map<String, Object> order = buildValidPayload();
        order.put("quantity", 5); // number instead of string
        order.put("price", 1500.0); // number instead of string
        return order;
    }

    private Map<String, Object> buildBoundaryPayload_Min() {
        Map<String, Object> order = buildMinimalPayload();
        order.put("quantity", "1");
        order.put("price", "0.01");
        return order;
    }

    private Map<String, Object> buildBoundaryPayload_Negative() {
        Map<String, Object> order = buildMinimalPayload();
        order.put("quantity", "-1");
        order.put("price", "-100.0");
        return order;
    }

    private Map<String, Object> buildLargePayload() {
        Map<String, Object> order = buildValidPayload();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 1200; i++) sb.append("A");
        order.put("ordertag", sb.toString());
        return order;
    }

    // ==================== SUCCESS SCENARIOS ====================

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        System.out.println("\n=== Test: testSuccessContract ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Test: testRequiredFieldsOnly ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"user", "smoke"})
    public void testWithOptionalFieldsVariant1() {
        System.out.println("\n=== Test: testWithOptionalFieldsVariant1 ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        // keep only a couple of optional fields
        payload.keySet().retainAll(Arrays.asList(
                "symboltoken","tradingsymbol","exchange","ordertype","producttype",
                "transactiontype","quantity","price","variety","duration","basketID"));
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @DataProvider(name = "enumCombinations")
    public Object[][] enumCombinations() {
        return new Object[][]{
                {"LIMIT", "BUY", "DELIVERY"},
                {"MARKET", "SELL", "INTRADAY"},
                {"STOPLOSS_LIMIT", "BUY", "MARGIN"},
                {"STOPLOSS_MARKET", "SELL", "CARRYFORWARD"}
        };
    }

    @Test(dataProvider = "enumCombinations", groups = {"user", "smoke"})
    public void testAllValidEnumCombinations(String orderType, String transactionType, String productType) {
        System.out.println("\n=== Test: testAllValidEnumCombinations - ordertype=" + orderType +
                ", transactiontype=" + transactionType + ", producttype=" + productType + " ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("ordertype", orderType);
        payload.put("transactiontype", transactionType);
        payload.put("producttype", productType);
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testIdempotency() {
        System.out.println("\n=== Test: testIdempotency ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("First Request Payload: " + payload);

        Response firstResponse = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .extract()
                .response();

        System.out.println("Second Request (same payload)...");
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("orderid", equalTo(firstResponse.path("data.orderid")));
    }

    // ==================== DATA TYPE VALIDATION ====================

    @Test(groups = {"user", "smoke"})
    public void testWrongDataType_NumberAsString() {
        System.out.println("\n=== Test: testWrongDataType_NumberAsString ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildInvalidPayload_WrongType();
        System.out.println("Request Payload (wrong types): " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testWrongDataType_StringAsNumber() {
        System.out.println("\n=== Test: testWrongDataType_StringAsNumber ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("quantity", 5); // integer instead of string
        payload.put("price", 1500.0); // double instead of string
        System.out.println("Request Payload (string as number): " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testNullRequiredFields() {
        System.out.println("\n=== Test: testNullRequiredFields ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("symboltoken", null);
        payload.put("quantity", null);
        System.out.println("Request Payload (null fields): " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testEmptyStringsRequired() {
        System.out.println("\n=== Test: testEmptyStringsRequired ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("symboltoken", "");
        payload.put("tradingsymbol", "");
        System.out.println("Request Payload (empty strings): " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    // ==================== BOUNDARY TESTING ====================

    @Test(groups = {"user", "smoke"})
    public void testMinimumBoundaryValues() {
        System.out.println("\n=== Test: testMinimumBoundaryValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildBoundaryPayload_Min();
        System.out.println("Request Payload (min values): " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testNegativeValues() {
        System.out.println("\n=== Test: testNegativeValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildBoundaryPayload_Negative();
        System.out.println("Request Payload (negative values): " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testZeroAndVeryLargeValues() {
        System.out.println("\n=== Test: testZeroAndVeryLargeValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("quantity", "0");
        payload.put("price", "9999999.99");
        System.out.println("Request Payload (zero & large): " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206), is(400)));
    }

    // ==================== REQUIRED FIELD TESTING ====================

    @DataProvider(name = "requiredFields")
    public Object[][] requiredFields() {
        return new Object[][]{
                {"symboltoken"},
                {"tradingsymbol"},
                {"exchange"},
                {"ordertype"},
                {"producttype"},
                {"transactiontype"},
                {"quantity"},
                {"price"},
                {"variety"}
        };
    }

    @Test(dataProvider = "requiredFields", groups = {"user", "smoke"})
    public void testMissingEachRequiredField(String fieldToRemove) {
        System.out.println("\n=== Test: testMissingEachRequiredField - removing " + fieldToRemove + " ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.remove(fieldToRemove);
        System.out.println("Request Payload (missing " + fieldToRemove + "): " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    // ==================== ENUM VALIDATION ====================

    @Test(groups = {"user", "smoke"})
    public void testInvalidEnumValues() {
        System.out.println("\n=== Test: testInvalidEnumValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("ordertype", "INVALID_TYPE");
        payload.put("producttype", "UNKNOWN");
        payload.put("variety", "AMO"); // not allowed for this endpoint
        System.out.println("Request Payload (invalid enums): " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testEnumCaseSensitivity() {
        System.out.println("\n=== Test: testEnumCaseSensitivity ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("ordertype", "limit"); // lower case
        payload.put("transactiontype", "buy"); // lower case
        System.out.println("Request Payload (lowercase enums): " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400);
    }

    @DataProvider(name = "varietyValues")
    public Object[][] varietyValues() {
        return new Object[][]{
                {"NORMAL"},
                {"STOPLOSS"},
                {"ROBO"}
        };
    }

    @Test(dataProvider = "varietyValues", groups = {"user", "smoke"})
    public void testAllVarietyValues(String variety) {
        System.out.println("\n=== Test: testAllVarietyValues - variety=" + variety + " ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("variety", variety);
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    // ==================== ERROR SCENARIOS ====================

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400_MalformedData() {
        System.out.println("\n=== Test: testErrorResponse400_MalformedData ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("price", "abcde"); // non‑numeric price
        System.out.println("Request Payload (malformed price): " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse401_MissingToken() {
        System.out.println("\n=== Test: testErrorResponse401_MissingToken ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeadersWithoutToken())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(401), is(403)))
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse403_InvalidToken() {
        System.out.println("\n=== Test: testErrorResponse403_InvalidToken ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        Map<String, String> headers = new HashMap<>(getAuthHeaders());
        headers.put("Authorization", "Bearer invalid_token_12345");

        given()
                .headers(headers)
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(401), is(403)))
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse422_BusinessRuleViolation() {
        System.out.println("\n=== Test: testErrorResponse422_BusinessRuleViolation ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        // Example: BUY order with quantity exceeding position limit (business rule)
        Map<String, Object> payload = buildValidPayload();
        payload.put("quantity", "999999"); // unrealistic large quantity
        System.out.println("Request Payload (business rule violation): " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(400), is(422)))
                .body("message", notNullValue());
    }

    // ==================== RESPONSE VALIDATION ====================

    @Test(groups = {"user", "smoke"})
    public void testResponseSchemaOnSuccess() {
        System.out.println("\n=== Test: testResponseSchemaOnSuccess ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("data", notNullValue())
                .body("data.orderid", notNullValue())
                .body("data.isAMO", anyOf(is(true), is(false)))
                .body("data.script", notNullValue())
                .body("errorcode", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponseSchema() {
        System.out.println("\n=== Test: testErrorResponseSchema ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("price", "invalid_price");
        System.out.println("Request Payload (trigger error): " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", notNullValue());
    }

    // ==================== EDGE CASES ====================

    @Test(groups = {"user", "smoke"})
    public void testExtraUnknownFields() {
        System.out.println("\n=== Test: testExtraUnknownFields ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("unknownField1", "someValue");
        payload.put("extraInfo", 12345);
        System.out.println("Request Payload (extra fields): " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206), is(400)));
    }

    @Test(groups = {"user", "smoke"})
    public void testVeryLongStrings() {
        System.out.println("\n=== Test: testVeryLongStrings ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildLargePayload();
        System.out.println("Request Payload (very long strings): length of ordertag = " + ((String) payload.get("ordertag")).length());

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206), is(400)));
    }
}
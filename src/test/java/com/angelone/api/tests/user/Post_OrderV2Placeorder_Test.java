package com.angelone.api.tests.user;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_OrderV2Placeorder_Test {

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

        // STEP 2: MANDATORY - Generate dynamic header values (DO NOT HARDCODE)
        String timestamp = String.valueOf(System.currentTimeMillis());
        String clientIP = "192.168.1." + (int) (Math.random() * 255);
        System.out.println("✓ Generated dynamic headers: IP=" + clientIP + ", Timestamp=" + timestamp);

        // STEP 3: Call SSO API with DYNAMIC headers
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

        // STEP 4: Login with MPIN to get final access token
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

        // STEP 5: Extract final access token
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

    // ✅ GENERATED DataProvider with CORRECT enum values
    @DataProvider(name = "validEnumCombinations")
    public Object[][] validEnumCombinations() {
        return new Object[][]{
                {"LIMIT", "BUY", "DELIVERY"},
                {"MARKET", "SELL", "INTRADAY"},
                {"LIMIT", "BUY", "MARGIN"},
        };
    }

    // ✅ Duration: ONLY DAY and IOC are valid!
    @DataProvider(name = "validDurations")
    public Object[][] validDurations() {
        return new Object[][]{
                {"DAY"},
                {"IOC"},
        };
    }

    // ✅ Variety: NORMAL, STOPLOSS, ROBO only!
    @DataProvider(name = "validVarieties")
    public Object[][] validVarieties() {
        return new Object[][]{
                {"NORMAL"},
                {"STOPLOSS"},
                {"ROBO"},
                {"AMO"},
        };
    }

    // DataProvider for missing required fields
    @DataProvider(name = "missingRequiredFields")
    public Object[][] missingRequiredFields() {
        return new Object[][]{
                {"symboltoken"},
                {"tradingsymbol"},
                {"exchange"},
                {"ordertype"},
                {"producttype"},
                {"transactiontype"},
                {"quantity"},
                {"variety"},
                {"duration"}
        };
    }

    // DataProvider for invalid enum values
    @DataProvider(name = "invalidEnumValues")
    public Object[][] invalidEnumValues() {
        return new Object[][]{
                {"ordertype", "INVALID_ORDER"},
                {"transactiontype", "SIDEWAYS"},
                {"producttype", "UNKNOWN"},
                {"variety", "WRONG"},
                {"duration", "WEEK"},
                {"exchange", "XYZ"}
        };
    }

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> order = new LinkedHashMap<>();

        // ✅ Generated directly from YOUR Postman working example
        order.put("basketID", "0");
        order.put("disclosedquantity", "0");
        order.put("duration", "DAY");
        order.put("exchange", "NSE");
        order.put("multiplier", "1");
        order.put("ordertype", "LIMIT");
        order.put("precision", "2");
        order.put("price", "898.0");
        order.put("producttype", "DELIVERY");
        order.put("quantity", "1");
        order.put("squareoff", "0.0");
        order.put("stoploss", "0.0");
        order.put("strategyCode", "0");
        order.put("symboltoken", "3045");
        order.put("tickSize", "0.05");
        order.put("tradingsymbol", "SBIN-EQ");
        order.put("trailTickYesNo", "NO");
        order.put("trailingStopLoss", "0.0");
        order.put("transactiontype", "BUY");
        order.put("triggerprice", "0.0");
        order.put("variety", "NORMAL");

        return order;
    }

    private Map<String, Object> clonePayload() {
        return new LinkedHashMap<>(buildValidPayload());
    }

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        System.out.println("\n=== Test: testSuccessContract ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("data.orderid", notNullValue())
                .body("data.isAMO", anyOf(is(true), is(false)));
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Test: testRequiredFieldsOnly ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("symboltoken", "3045");
        payload.put("tradingsymbol", "SBIN-EQ");
        payload.put("exchange", "NSE");
        payload.put("ordertype", "LIMIT");
        payload.put("producttype", "DELIVERY");
        payload.put("transactiontype", "BUY");
        payload.put("quantity", "1");
        payload.put("variety", "NORMAL");
        payload.put("duration", "DAY");

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)));
    }

    @Test(dataProvider = "validEnumCombinations", groups = {"user", "smoke"})
    public void testEnumValidation(String ordertype, String transactiontype, String producttype) {
        System.out.println("\n=== Test: testEnumValidation - " + ordertype + "/" + transactiontype + "/" + producttype + " ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = clonePayload();
        payload.put("ordertype", ordertype);
        payload.put("transactiontype", transactiontype);
        payload.put("producttype", producttype);

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400InvalidPrice() {
        System.out.println("\n=== Test: testErrorResponse400InvalidPrice ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = clonePayload();
        payload.put("price", "invalid_price");

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue())
                .body("status", is(false));
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse401Unauthorized() {
        System.out.println("\n=== Test: testErrorResponse401Unauthorized ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = buildValidPayload();

        System.out.println("Request Payload: " + payload);

        given()
                .header("Authorization", "Bearer invalid_token")
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(401), is(403)))
                .body("message", notNullValue())
                .body("status", is(false));
    }

    @Test(groups = {"user", "smoke"})
    public void testInvalidDataTypes() {
        System.out.println("\n=== Test: testInvalidDataTypes ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = clonePayload();
        payload.put("quantity", 5); // should be string
        payload.put("price", 898.0); // should be string

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue())
                .body("status", is(false));
    }

    @Test(dataProvider = "missingRequiredFields", groups = {"user", "smoke"})
    public void testMissingRequiredFields(String missingField) {
        System.out.println("\n=== Test: testMissingRequiredFields - missing " + missingField + " ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = clonePayload();
        payload.remove(missingField);

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue())
                .body("status", is(false));
    }

    @Test(dataProvider = "invalidEnumValues", groups = {"user", "smoke"})
    public void testInvalidEnumValues(String field, String invalidValue) {
        System.out.println("\n=== Test: testInvalidEnumValues - " + field + "=" + invalidValue + " ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = clonePayload();
        payload.put(field, invalidValue);

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue())
                .body("status", is(false));
    }

    @Test(groups = {"user", "smoke"})
    public void testBoundaryValues() {
        System.out.println("\n=== Test: testBoundaryValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        // Minimum valid values
        Map<String, Object> minPayload = clonePayload();
        minPayload.put("quantity", "1");
        minPayload.put("price", "0.05");
        minPayload.put("squareoff", "0.0");
        minPayload.put("stoploss", "0.0");

        System.out.println("Request Payload (min): " + minPayload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(minPayload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));

        // Maximum reasonable values
        Map<String, Object> maxPayload = clonePayload();
        maxPayload.put("quantity", "9999");
        maxPayload.put("price", "999999.99");
        maxPayload.put("squareoff", "999999.99");
        maxPayload.put("stoploss", "999999.99");

        System.out.println("Request Payload (max): " + maxPayload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(maxPayload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testExtraFields() {
        System.out.println("\n=== Test: testExtraFields ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = clonePayload();
        payload.put("unexpectedField", "unexpectedValue");

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testNullValues() {
        System.out.println("\n=== Test: testNullValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = clonePayload();
        payload.put("symboltoken", null);
        payload.put("tradingsymbol", null);

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("status", is(false));
    }

    @Test(groups = {"user", "smoke"})
    public void testEmptyStringValues() {
        System.out.println("\n=== Test: testEmptyStringValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = clonePayload();
        payload.put("symboltoken", "");
        payload.put("tradingsymbol", "");

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("status", is(false));
    }

    @Test(dataProvider = "validEnumCombinations", groups = {"user", "smoke"})
    public void testAllEnumCombinations(String ordertype, String transactiontype, String producttype) {
        System.out.println("\n=== Test: testAllEnumCombinations - " + ordertype + "/" + transactiontype + "/" + producttype + " ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = clonePayload();
        payload.put("ordertype", ordertype);
        payload.put("transactiontype", transactiontype);
        payload.put("producttype", producttype);

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testResponseSchema() {
        System.out.println("\n=== Test: testResponseSchema ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = buildValidPayload();

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("data", notNullValue())
                .body("data.orderid", notNullValue())
                .body("data.isAMO", anyOf(is(true), is(false)));
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponseSchema() {
        System.out.println("\n=== Test: testErrorResponseSchema ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = clonePayload();
        payload.put("price", "invalid_price");

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("status", is(false))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testOptionalFieldCombinations() {
        System.out.println("\n=== Test: testOptionalFieldCombinations - No optional fields ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> minimalPayload = new LinkedHashMap<>();
        minimalPayload.put("symboltoken", "3045");
        minimalPayload.put("tradingsymbol", "SBIN-EQ");
        minimalPayload.put("exchange", "NSE");
        minimalPayload.put("ordertype", "LIMIT");
        minimalPayload.put("producttype", "DELIVERY");
        minimalPayload.put("transactiontype", "BUY");
        minimalPayload.put("quantity", "1");
        minimalPayload.put("variety", "NORMAL");
        minimalPayload.put("duration", "DAY");

        System.out.println("Request Payload (no optional): " + minimalPayload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(minimalPayload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));

        System.out.println("\n=== Test: testOptionalFieldCombinations - All optional fields ===");
        Map<String, Object> fullPayload = buildValidPayload();
        System.out.println("Request Payload (all optional): " + fullPayload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(fullPayload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testSpecialCharacters() {
        System.out.println("\n=== Test: testSpecialCharacters ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = clonePayload();
        payload.put("tradingsymbol", "SBIN-€Q");
        payload.put("symboltoken", "3045");
        payload.put("price", "898.0");

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testVeryLargeValues() {
        System.out.println("\n=== Test: testVeryLargeValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        String longString = "A".repeat(1200);
        Map<String, Object> payload = clonePayload();
        payload.put("quantity", "999999");
        payload.put("price", "9999999999.99");
        payload.put("tradingsymbol", longString);
        payload.put("symboltoken", "3045");

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(400), is(422), is(200), is(206)));
    }
}
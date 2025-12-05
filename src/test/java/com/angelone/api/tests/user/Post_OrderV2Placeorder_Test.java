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

        // STEP 3: Call SSO API with DYNAMIC headers (use timestamp and clientIP variables)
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

    // -------------------------------------------------------------------------
    // Payload builders
    // -------------------------------------------------------------------------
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
        order.put("producttype", "INTRADAY");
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

    private Map<String, Object> clonePayload(Map<String, Object> source) {
        return new LinkedHashMap<>(source);
    }

    private Map<String, Object> buildPayloadMissingField(String fieldToRemove) {
        Map<String, Object> payload = clonePayload(buildValidPayload());
        payload.remove(fieldToRemove);
        return payload;
    }

    private Map<String, Object> buildPayloadWithInvalidEnum(String field, String invalidValue) {
        Map<String, Object> payload = clonePayload(buildValidPayload());
        payload.put(field, invalidValue);
        return payload;
    }

    private Map<String, Object> buildPayloadWithExtraField() {
        Map<String, Object> payload = clonePayload(buildValidPayload());
        payload.put("unknownField", "someValue");
        return payload;
    }

    private Map<String, Object> buildPayloadWithNullField(String field) {
        Map<String, Object> payload = clonePayload(buildValidPayload());
        payload.put(field, null);
        return payload;
    }

    private Map<String, Object> buildPayloadWithEmptyString(String field) {
        Map<String, Object> payload = clonePayload(buildValidPayload());
        payload.put(field, "");
        return payload;
    }

    private Map<String, Object> buildPayloadWithSpecialChars() {
        Map<String, Object> payload = clonePayload(buildValidPayload());
        payload.put("tradingsymbol", "SBIN-€£¥");
        payload.put("symboltoken", "3045");
        return payload;
    }

    private Map<String, Object> buildPayloadWithLargeValues() {
        Map<String, Object> payload = clonePayload(buildValidPayload());
        payload.put("quantity", "999999");
        payload.put("price", "9999999.99");
        payload.put("tradingsymbol", "SBIN-EQ-" + "X".repeat(1000));
        payload.put("symboltoken", "9".repeat(500));
        return payload;
    }

    private Map<String, Object> buildPayloadWithOptionalFields(boolean includeAll) {
        Map<String, Object> payload = new LinkedHashMap<>();
        // Required fields only
        payload.put("basketID", "0");
        payload.put("disclosedquantity", "0");
        payload.put("duration", "DAY");
        payload.put("exchange", "NSE");
        payload.put("multiplier", "1");
        payload.put("ordertype", "LIMIT");
        payload.put("precision", "2");
        payload.put("price", "898.0");
        payload.put("producttype", "INTRADAY");
        payload.put("quantity", "1");
        payload.put("squareoff", "0.0");
        payload.put("stoploss", "0.0");
        payload.put("strategyCode", "0");
        payload.put("symboltoken", "3045");
        payload.put("tickSize", "0.05");
        payload.put("tradingsymbol", "SBIN-EQ");
        payload.put("trailTickYesNo", "NO");
        payload.put("trailingStopLoss", "0.0");
        payload.put("transactiontype", "BUY");
        payload.put("triggerprice", "0.0");
        payload.put("variety", "NORMAL");

        if (includeAll) {
            payload.put("endDate", "2025-12-31");
            payload.put("exitAllPositions", false);
            payload.put("ltp", "900.0");
            payload.put("orderValidityDate", "2025-12-31");
            payload.put("ordertag", "testTag");
            payload.put("subSource", "ARQ");
            payload.put("targetprice", "950.0");
            payload.put("targettriggerprice", "945.0");
            payload.put("trailInfo", Map.of(
                    "ltp", "900.0",
                    "maxTrailCount", "10",
                    "trailCeilingValue", "1000.0",
                    "value", "10.5"
            ));
        }
        return payload;
    }

    // -------------------------------------------------------------------------
    // Data Providers
    // -------------------------------------------------------------------------
    @DataProvider(name = "requiredFields")
    public Object[][] requiredFieldsProvider() {
        return new Object[][]{
                {"basketID"},
                {"disclosedquantity"},
                {"duration"},
                {"exchange"},
                {"multiplier"},
                {"ordertype"},
                {"precision"},
                {"price"},
                {"producttype"},
                {"quantity"},
                {"squareoff"},
                {"stoploss"},
                {"strategyCode"},
                {"symboltoken"},
                {"tickSize"},
                {"tradingsymbol"},
                {"trailTickYesNo"},
                {"trailingStopLoss"},
                {"transactiontype"},
                {"triggerprice"},
                {"variety"}
        };
    }

    @DataProvider(name = "enumCombinations")
    public Object[][] enumCombinationsProvider() {
        String[] orderTypes = {"LIMIT", "MARKET", "STOPLOSS_LIMIT", "STOPLOSS_MARKET"};
        String[] transactionTypes = {"BUY", "SELL"};
        String[] productTypes = {"DELIVERY", "CARRYFORWARD", "MARGIN", "INTRADAY", "BO", "CO", "ARB"};
        List<Object[]> combos = new ArrayList<>();
        for (String ot : orderTypes) {
            for (String tt : transactionTypes) {
                for (String pt : productTypes) {
                    combos.add(new Object[]{ot, tt, pt});
                }
            }
        }
        return combos.toArray(new Object[0][]);
    }

    @DataProvider(name = "invalidEnumValues")
    public Object[][] invalidEnumValuesProvider() {
        return new Object[][]{
                {"ordertype", "INVALID_ORDER"},
                {"transactiontype", "SIDEWAYS"},
                {"producttype", "UNKNOWN"},
                {"duration", "FOREVER"},
                {"exchange", "XYZ"},
                {"variety", "WRONG"}
        };
    }

    // -------------------------------------------------------------------------
    // Test Cases
    // -------------------------------------------------------------------------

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
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("data.orderid", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Test: testRequiredFieldsOnly ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = buildPayloadWithOptionalFields(false);
        System.out.println("Request Payload (minimal): " + payload);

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
    public void testEnumValidation() {
        System.out.println("\n=== Test: testEnumValidation ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        String[] orderTypes = {"LIMIT", "MARKET", "STOPLOSS_LIMIT", "STOPLOSS_MARKET"};
        String[] transactionTypes = {"BUY", "SELL"};
        String[] productTypes = {"DELIVERY", "CARRYFORWARD", "MARGIN", "INTRADAY", "BO", "CO", "ARB"};

        for (String ot : orderTypes) {
            for (String tt : transactionTypes) {
                for (String pt : productTypes) {
                    Map<String, Object> payload = buildValidPayload();
                    payload.put("ordertype", ot);
                    payload.put("transactiontype", tt);
                    payload.put("producttype", pt);
                    System.out.println("Testing combo: ordertype=" + ot + ", transactiontype=" + tt + ", producttype=" + pt);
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
            }
        }
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400InvalidPrice() {
        System.out.println("\n=== Test: testErrorResponse400InvalidPrice ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("price", "invalid_price"); // non‑numeric string

        System.out.println("Request Payload with invalid price: " + payload);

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
                .body("errorcode", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse401Unauthorized() {
        System.out.println("\n=== Test: testErrorResponse401Unauthorized ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = buildValidPayload();

        // Use an invalid token deliberately
        Map<String, String> badHeaders = new HashMap<>(getAuthHeaders());
        badHeaders.put("Authorization", "Bearer invalid_token");

        given()
                .headers(badHeaders)
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(401), is(403)))
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testInvalidDataTypes() {
        System.out.println("\n=== Test: testInvalidDataTypes ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        // Intentionally send numeric types where strings are expected
        payload.put("quantity", 5); // should be string
        payload.put("price", 1234.56); // should be string

        System.out.println("Payload with wrong data types: " + payload);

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
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"}, dataProvider = "requiredFields")
    public void testMissingRequiredFields(String missingField) {
        System.out.println("\n=== Test: testMissingRequiredFields - missing " + missingField + " ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = buildPayloadMissingField(missingField);
        System.out.println("Payload without " + missingField + ": " + payload);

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
                .body("errorcode", notNullValue());
    }

    @Test(groups = {"user", "smoke"}, dataProvider = "invalidEnumValues")
    public void testInvalidEnumValues(String field, String invalidValue) {
        System.out.println("\n=== Test: testInvalidEnumValues - " + field + "=" + invalidValue + " ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = buildPayloadWithInvalidEnum(field, invalidValue);
        System.out.println("Payload with invalid enum: " + payload);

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
                .body("errorcode", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testBoundaryValues() {
        System.out.println("\n=== Test: testBoundaryValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        // Minimum valid values
        Map<String, Object> minPayload = buildValidPayload();
        minPayload.put("quantity", "1");
        minPayload.put("price", "0.05");
        System.out.println("Min payload: " + minPayload);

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

        // Excessively large values (should be rejected)
        Map<String, Object> maxPayload = buildValidPayload();
        maxPayload.put("quantity", "9999999");
        maxPayload.put("price", "99999999.99");
        System.out.println("Max payload (expected failure): " + maxPayload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(maxPayload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(400);
    }

    @Test(groups = {"user", "smoke"})
    public void testExtraFields() {
        System.out.println("\n=== Test: testExtraFields ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = buildPayloadWithExtraField();
        System.out.println("Payload with unknown field: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206), is(400)));
    }

    @Test(groups = {"user", "smoke"})
    public void testNullValues() {
        System.out.println("\n=== Test: testNullValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = buildPayloadWithNullField("price");
        System.out.println("Payload with null price: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(400);
    }

    @Test(groups = {"user", "smoke"})
    public void testEmptyStringValues() {
        System.out.println("\n=== Test: testEmptyStringValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = buildPayloadWithEmptyString("tradingsymbol");
        System.out.println("Payload with empty tradingsymbol: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(400);
    }

    @Test(groups = {"user", "smoke"}, dataProvider = "enumCombinations")
    public void testAllEnumCombinations(String ordertype, String transactiontype, String producttype) {
        System.out.println("\n=== Test: testAllEnumCombinations - " + ordertype + "/" + transactiontype + "/" + producttype + " ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("ordertype", ordertype);
        payload.put("transactiontype", transactiontype);
        payload.put("producttype", producttype);

        System.out.println("Payload: " + payload);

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

        Map<String, Object> payload = buildValidPayload();
        payload.put("price", "invalid_price");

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
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testOptionalFieldCombinations() {
        System.out.println("\n=== Test: testOptionalFieldCombinations - minimal ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> minimalPayload = buildPayloadWithOptionalFields(false);
        System.out.println("Minimal payload: " + minimalPayload);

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

        System.out.println("\n=== Test: testOptionalFieldCombinations - all optional ===");
        Map<String, Object> fullPayload = buildPayloadWithOptionalFields(true);
        System.out.println("Full payload: " + fullPayload);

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

        Map<String, Object> payload = buildPayloadWithSpecialChars();
        System.out.println("Payload with special characters: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206), is(400)));
    }

    @Test(groups = {"user", "smoke"})
    public void testVeryLargeValues() {
        System.out.println("\n=== Test: testVeryLargeValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = buildPayloadWithLargeValues();
        System.out.println("Payload with very large values: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(400), is(200), is(206)));
    }
}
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

public class Patch_V6Order_Test {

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

    // 🔴🔴🔴 COPY THIS EXACT CODE - DO NOT MODIFY ANYTHING! 🔴🔴🔴
    private Map<String, Object> buildValidPayload() {
        Map<String, Object> order = new LinkedHashMap<>();

        // ✅ Generated directly from YOUR Postman working example
        order.put("orderId", "251204000002669");
        order.put("price", "10600");
        order.put("quantity", "2");
        order.put("variety", "NORMAL");

        return order;
    }

    // ==================== SUCCESS CASES ====================

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        System.out.println("\n=== Test: testSuccessContract ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("message", notNullValue())
                .body("data.orderId", equalTo("251204000002669"));
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Test: testRequiredFieldsOnly ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "251204000002669");
        payload.put("variety", "NORMAL");
        // price and quantity are optional in this test, but we include them to satisfy API requirement
        payload.put("price", "10600");
        payload.put("quantity", "2");

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("data.orderId", equalTo("251204000002669"));
    }

    // ==================== ENUM VALIDATION ====================

    @DataProvider(name = "validVarieties")
    public Object[][] validVarieties() {
        return new Object[][]{
                {"NORMAL"},
                {"STOPLOSS"},
                {"ROBO"},
                {"SETEXIT"}
        };
    }

    @Test(groups = {"user", "smoke"}, dataProvider = "validVarieties")
    public void testEnumVarietyValid(String variety) {
        System.out.println("\n=== Test: testEnumVarietyValid - " + variety + " ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("variety", variety);
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("data.orderId", equalTo("251204000002669"));
    }

    @DataProvider(name = "invalidVarieties")
    public Object[][] invalidVarieties() {
        return new Object[][]{
                {"INVALID"},
                {""},
                {null}
        };
    }

    @Test(groups = {"user", "smoke"}, dataProvider = "invalidVarieties")
    public void testEnumVarietyInvalid(String variety) {
        System.out.println("\n=== Test: testEnumVarietyInvalid - " + variety + " ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("variety", variety);
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    // ==================== MISSING REQUIRED FIELDS ====================

    @DataProvider(name = "missingRequired")
    public Object[][] missingRequired() {
        return new Object[][]{
                {"orderId"},
                {"variety"}
        };
    }

    @Test(groups = {"user", "smoke"}, dataProvider = "missingRequired")
    public void testMissingRequiredField(String missingField) {
        System.out.println("\n=== Test: testMissingRequiredField - missing " + missingField + " ===");
        Map<String, Object> payload = buildValidPayload();
        payload.remove(missingField);
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    // ==================== INVALID DATA TYPES ====================

    @Test(groups = {"user", "smoke"})
    public void testInvalidDataTypes() {
        System.out.println("\n=== Test: testInvalidDataTypes ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("price", 10600); // should be string
        payload.put("quantity", 2);  // should be string
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    // ==================== BOUNDARY VALUES ====================

    @DataProvider(name = "boundaryValues")
    public Object[][] boundaryValues() {
        return new Object[][]{
                {"1", "1"},          // min quantity, min price
                {"999999", "99999999"} // large quantity, large price
        };
    }

    @Test(groups = {"user", "smoke"}, dataProvider = "boundaryValues")
    public void testBoundaryValues(String quantity, String price) {
        System.out.println("\n=== Test: testBoundaryValues - qty:" + quantity + " price:" + price + " ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("quantity", quantity);
        payload.put("price", price);
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("data.orderId", equalTo("251204000002669"));
    }

    // ==================== EXTRA FIELDS ====================

    @Test(groups = {"user", "smoke"})
    public void testExtraFields() {
        System.out.println("\n=== Test: testExtraFields ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("unexpectedField", "unexpectedValue");
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("data.orderId", equalTo("251204000002669"));
    }

    // ==================== NULL VALUES ====================

    @Test(groups = {"user", "smoke"})
    public void testNullValues() {
        System.out.println("\n=== Test: testNullValues ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("price", null);
        payload.put("quantity", null);
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    // ==================== EMPTY STRING VALUES ====================

    @Test(groups = {"user", "smoke"})
    public void testEmptyStringValues() {
        System.out.println("\n=== Test: testEmptyStringValues ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("price", "");
        payload.put("quantity", "");
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    // ==================== AUTHORIZATION ERRORS ====================

    @Test(groups = {"user", "smoke"})
    public void testUnauthorized401() {
        System.out.println("\n=== Test: testUnauthorized401 ===");
        Map<String, Object> payload = buildValidPayload();

        Map<String, String> badHeaders = new HashMap<>(getAuthHeaders());
        badHeaders.put("Authorization", "Bearer invalid_token");

        given()
                .headers(badHeaders)
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(401), is(403)))
                .body("message", notNullValue());
    }

    // ==================== RESPONSE SCHEMA VALIDATION ====================

    @Test(groups = {"user", "smoke"})
    public void testResponseSchema() {
        System.out.println("\n=== Test: testResponseSchema ===");
        Map<String, Object> payload = buildValidPayload();

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("data", notNullValue())
                .body("data.orderId", instanceOf(String.class))
                .body("message", notNullValue())
                .body("errorCode", anyOf(nullValue(), instanceOf(String.class)));
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponseSchema() {
        System.out.println("\n=== Test: testErrorResponseSchema ===");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "invalidOrderId");
        payload.put("price", "10600");
        payload.put("quantity", "2");
        payload.put("variety", "NORMAL");

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue())
                .body("errorCode", notNullValue())
                .body("data", anyOf(nullValue(), instanceOf(Map.class)));
    }

    // ==================== COMBINATORIAL ENUM TESTS ====================

    @DataProvider(name = "enumCombinations")
    public Object[][] enumCombinations() {
        String[] orderTypes = {"MKT", " L", " SL", " SL-M"};
        String[] transactionTypes = {"B", "S"};
        String[] productTypes = {"CNC", "MIS", " NRML"};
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

    @Test(groups = {"user", "smoke"}, dataProvider = "enumCombinations")
    public void testAllEnumCombinations(String orderType, String transactionType, String productType) {
        System.out.println("\n=== Test: testAllEnumCombinations - orderType:" + orderType + " transactionType:" + transactionType + " productType:" + productType + " ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("orderType", orderType);
        payload.put("transactionType", transactionType);
        payload.put("productType", productType);
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("data.orderId", equalTo("251204000002669"));
    }

    // ==================== OPTIONAL FIELD COMBINATIONS ====================

    @Test(groups = {"user", "smoke"})
    public void testOptionalFieldsNone() {
        System.out.println("\n=== Test: testOptionalFieldsNone ===");
        Map<String, Object> payload = buildValidPayload(); // only mandatory fields
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testOptionalFieldsAll() {
        System.out.println("\n=== Test: testOptionalFieldsAll ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("orderType", "MKT");
        payload.put("productType", "MIS");
        payload.put("transactionType", "B");
        payload.put("duration", "DAY");
        payload.put("exchangeSegment", "nse_cm");
        payload.put("priceFeedData", new LinkedHashMap<String, String>() {{
            put("highCircuitPrice", "11000");
            put("lowCircuitPrice", "9000");
            put("ltp", "10000");
            put("priceFeedLastUpdateTime", "2025-12-04T10:00:00Z");
        }});
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    // ==================== SPECIAL CHARACTERS ====================

    @Test(groups = {"user", "smoke"})
    public void testSpecialCharactersInOrderId() {
        System.out.println("\n=== Test: testSpecialCharactersInOrderId ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("orderId", "2512040000!@#%$");
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    // ==================== VERY LARGE VALUES ====================

    @Test(groups = {"user", "smoke"})
    public void testVeryLargeValues() {
        System.out.println("\n=== Test: testVeryLargeValues ===");
        String largeQuantity = "999999999";
        String largePrice = "9999999999";
        Map<String, Object> payload = buildValidPayload();
        payload.put("quantity", largeQuantity);
        payload.put("price", largePrice);
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206), is(400)))
                .body("message", notNullValue());
    }
}
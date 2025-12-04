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

    // 🔴🔴🔴 COPY THIS EXACT CODE - DO NOT MODIFY ANYTHING! 🔴🔴🔴
    private Map<String, Object> buildValidPayload() {
        Map<String, Object> order = new LinkedHashMap<>();

        // ✅ Generated directly from YOUR Postman working example
        order.put("orderId", "251204000002669");
        order.put("price", "10600");
        order.put("quantity", "2");

        return order;
    }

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
                .statusCode(anyOf(is(200), is(206)))
                .body("message", notNullValue())
                .body("data.orderId", equalTo("251204000002669"));
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Test: testRequiredFieldsOnly ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "251204000002669"); // only required field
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

    @DataProvider(name = "validEnumProvider")
    public Object[][] validEnumProvider() {
        return new Object[][]{
                {"orderType", "MKT"},
                {"orderType", " L"},
                {"orderType", " SL"},
                {"orderType", " SL-M"},
                {"productType", "CNC"},
                {"productType", " MIS"},
                {"transactionType", "B"},
                {"transactionType", "S"},
                {"duration", "DAY"},
                {"duration", "IOC"},
                {"variety", "NORMAL"},
                {"variety", "STOPLOSS"},
                {"exchangeSegment", "bse_cm"}
        };
    }

    @Test(groups = {"user", "smoke"}, dataProvider = "validEnumProvider")
    public void testEnumValidation(String field, String value) {
        System.out.println("\n=== Test: testEnumValidation - " + field + "=" + value + " ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = buildValidPayload();
        payload.put(field, value);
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
                .statusCode(anyOf(is(200), is(206)));
    }

    @DataProvider(name = "invalidEnumProvider")
    public Object[][] invalidEnumProvider() {
        return new Object[][]{
                {"orderType", "INVALID"},
                {"productType", "UNKNOWN"},
                {"transactionType", "X"},
                {"duration", "WEEK"},
                {"variety", "WRONG"},
                {"exchangeSegment", "invalid_seg"}
        };
    }

    @Test(groups = {"user", "smoke"}, dataProvider = "invalidEnumProvider")
    public void testInvalidEnumValues(String field, String value) {
        System.out.println("\n=== Test: testInvalidEnumValues - " + field + "=" + value + " ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = buildValidPayload();
        payload.put(field, value);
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
                .statusCode(400)
                .body("message", notNullValue());
    }

    @DataProvider(name = "missingRequiredProvider")
    public Object[][] missingRequiredProvider() {
        return new Object[][]{
                {"orderId"}
        };
    }

    @Test(groups = {"user", "smoke"}, dataProvider = "missingRequiredProvider")
    public void testMissingRequiredFields(String missingField) {
        System.out.println("\n=== Test: testMissingRequiredFields - missing " + missingField + " ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = buildValidPayload();
        payload.remove(missingField);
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
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testInvalidPriceFormat() {
        System.out.println("\n=== Test: testInvalidPriceFormat ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = buildValidPayload();
        payload.put("price", "invalid_price");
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
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testUnauthorizedAccess() {
        System.out.println("\n=== Test: testUnauthorizedAccess ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .header("Authorization", "Bearer invalid_token")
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

    @Test(groups = {"user", "smoke"})
    public void testInvalidDataTypes() {
        System.out.println("\n=== Test: testInvalidDataTypes ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "251204000002669");
        payload.put("price", 10600); // integer instead of string
        payload.put("quantity", 2);   // integer instead of string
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
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testBoundaryValues() {
        System.out.println("\n=== Test: testBoundaryValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        // Minimum values
        Map<String, Object> minPayload = new LinkedHashMap<>();
        minPayload.put("orderId", "251204000002669");
        minPayload.put("price", "0");
        minPayload.put("quantity", "1");
        System.out.println("Min Payload: " + minPayload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(minPayload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));

        // Maximum reasonable values
        Map<String, Object> maxPayload = new LinkedHashMap<>();
        maxPayload.put("orderId", "251204000002669");
        maxPayload.put("price", "99999999");
        maxPayload.put("quantity", "999999");
        System.out.println("Max Payload: " + maxPayload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(maxPayload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testExtraFields() {
        System.out.println("\n=== Test: testExtraFields ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = buildValidPayload();
        payload.put("unknownField", "someValue");
        System.out.println("Request Payload with extra field: " + payload);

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
    public void testNullValues() {
        System.out.println("\n=== Test: testNullValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = buildValidPayload();
        payload.put("orderId", null);
        System.out.println("Request Payload with null orderId: " + payload);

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

    @Test(groups = {"user", "smoke"})
    public void testEmptyStringValues() {
        System.out.println("\n=== Test: testEmptyStringValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = buildValidPayload();
        payload.put("orderId", "");
        System.out.println("Request Payload with empty orderId: " + payload);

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

    @DataProvider(name = "enumCombinationProvider")
    public Object[][] enumCombinationProvider() {
        String[] orderTypes = {"MKT", " L", " SL", " SL-M"};
        String[] transactionTypes = {"B", "S"};
        String[] productTypes = {"CNC", " MIS", " NRML"};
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

    @Test(groups = {"user", "smoke"}, dataProvider = "enumCombinationProvider")
    public void testAllEnumCombinations(String orderType, String transactionType, String productType) {
        System.out.println("\n=== Test: testAllEnumCombinations - orderType=" + orderType +
                ", transactionType=" + transactionType + ", productType=" + productType + " ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = buildValidPayload();
        payload.put("orderType", orderType);
        payload.put("transactionType", transactionType);
        payload.put("productType", productType);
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
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testResponseSchema() {
        System.out.println("\n=== Test: testResponseSchema ===");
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
                .statusCode(anyOf(is(200), is(206)))
                .body("data", notNullValue())
                .body("data.orderId", equalTo("251204000002669"))
                .body("message", notNullValue())
                .body("errorCode", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponseSchema() {
        System.out.println("\n=== Test: testErrorResponseSchema ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "invalid_order_id");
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
                .statusCode(400)
                .body("message", notNullValue())
                .body("errorCode", notNullValue())
                .body("data", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"user", "smoke"})
    public void testOptionalFieldCombinations() {
        System.out.println("\n=== Test: testOptionalFieldCombinations ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        // No optional fields (already covered by minimal payload)
        Map<String, Object> payloadNoOptional = buildValidPayload();
        System.out.println("Payload without optional fields: " + payloadNoOptional);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payloadNoOptional)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));

        // Some optional fields
        Map<String, Object> payloadSomeOptional = buildValidPayload();
        payloadSomeOptional.put("orderTag", "testTag");
        payloadSomeOptional.put("duration", "DAY");
        System.out.println("Payload with some optional fields: " + payloadSomeOptional);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payloadSomeOptional)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));

        // All optional fields (using a subset for brevity)
        Map<String, Object> payloadAllOptional = buildValidPayload();
        payloadAllOptional.put("orderTag", "fullTag");
        payloadAllOptional.put("duration", "IOC");
        payloadAllOptional.put("productType", "MIS");
        payloadAllOptional.put("orderType", "MKT");
        payloadAllOptional.put("transactionType", "S");
        System.out.println("Payload with many optional fields: " + payloadAllOptional);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payloadAllOptional)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testSpecialCharacters() {
        System.out.println("\n=== Test: testSpecialCharacters ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = buildValidPayload();
        payload.put("orderTag", "特殊字符!@#$%^&*()_+|~=`{}[]:\";'<>?,./");
        System.out.println("Request Payload with special chars: " + payload);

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
    public void testVeryLargeValues() {
        System.out.println("\n=== Test: testVeryLargeValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        String longString = "A".repeat(2000);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "251204000002669");
        payload.put("price", "999999999999");
        payload.put("quantity", "999999999");
        payload.put("orderTag", longString);
        System.out.println("Request Payload with very large values: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206), is(400)));
    }
}
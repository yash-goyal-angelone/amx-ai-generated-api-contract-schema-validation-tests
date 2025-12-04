package com.angelone.api.tests.user;

import io.restassured.RestAssured;
import io.restassured.response.Response;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import org.testng.annotations.DataProvider;
import java.util.Map;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.ArrayList;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets;
import static org.hamcrest.Matchers.*;

public class Patch_V5Order_Test {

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
        String clientIP = "192.168.1." + (int)(Math.random() * 255);
        System.out.println("✓ Generated dynamic headers: IP=" + clientIP + ", Timestamp=" + timestamp);

        // STEP 3: Call SSO API with DYNAMIC headers (use timestamp and clientIP variables)
        Response ssoResponse = RestAssured
            .given()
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

        Response loginResponse = RestAssured
            .given()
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
        return "192.168.1." + (int)(Math.random() * 255);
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

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("orderId", "251204000002669");
        order.put("price", "10600");
        order.put("quantity", "2");
        return order;
    }

    @Test(groups = {"user","smoke"})
    public void testSuccessContract() {
        System.out.println("\n=== Test: testSuccessContract ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");
        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        RestAssured
            .given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
            .when()
                .patch("/v5/order")
            .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("data.orderId", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"user","smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Test: testRequiredFieldsOnly ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "251204000002669");
        System.out.println("Request Payload: " + payload);

        RestAssured
            .given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
            .when()
                .patch("/v5/order")
            .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("data.orderId", equalTo("251204000002669"));
    }

    @DataProvider(name = "enumValues")
    public Object[][] enumValuesProvider() {
        String[] orderTypes = {"MKT", " L", " SL", " SL-M"};
        String[] transactionTypes = {"B", "S"};
        String[] productTypes = {"CNC", " NRML", " MARGIN", " MIS", " BO", " ARB", " CO"};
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

    @Test(groups = {"user","smoke"}, dataProvider = "enumValues")
    public void testEnumValidation(String orderType, String transactionType, String productType) {
        System.out.println("\n=== Test: testEnumValidation - orderType=" + orderType + ", transactionType=" + transactionType + ", productType=" + productType + " ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("orderType", orderType);
        payload.put("transactionType", transactionType);
        payload.put("productType", productType);
        System.out.println("Request Payload: " + payload);

        RestAssured
            .given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
            .when()
                .patch("/v5/order")
            .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user","smoke"})
    public void testErrorResponse400InvalidPayload() {
        System.out.println("\n=== Test: testErrorResponse400InvalidPayload ===");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("price", "10600"); // missing required orderId
        System.out.println("Request Payload: " + payload);

        RestAssured
            .given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
            .when()
                .patch("/v5/order")
            .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue())
                .body("errorCode", notNullValue());
    }

    @Test(groups = {"user","smoke"})
    public void testErrorResponse401Unauthorized() {
        System.out.println("\n=== Test: testErrorResponse401Unauthorized ===");
        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        Map<String, String> badHeaders = new HashMap<>(getAuthHeaders());
        badHeaders.put("Authorization", "Bearer invalid_token");

        RestAssured
            .given()
                .headers(badHeaders)
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
            .when()
                .patch("/v5/order")
            .then()
                .log().all()
                .statusCode(anyOf(is(401), is(403)));
    }

    @Test(groups = {"user","smoke"})
    public void testInvalidDataTypes() {
        System.out.println("\n=== Test: testInvalidDataTypes ===");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "251204000002669");
        payload.put("price", 10600); // integer instead of string
        payload.put("quantity", 2);   // integer instead of string
        System.out.println("Request Payload: " + payload);

        RestAssured
            .given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
            .when()
                .patch("/v5/order")
            .then()
                .log().all()
                .statusCode(400);
    }

    @DataProvider(name = "missingFields")
    public Object[][] missingFieldsProvider() {
        return new Object[][]{
                {"orderId"},
                {"price"},
                {"quantity"}
        };
    }

    @Test(groups = {"user","smoke"}, dataProvider = "missingFields")
    public void testMissingRequiredFields(String missingField) {
        System.out.println("\n=== Test: testMissingRequiredFields - missing " + missingField + " ===");
        Map<String, Object> payload = buildValidPayload();
        payload.remove(missingField);
        System.out.println("Request Payload: " + payload);

        RestAssured
            .given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
            .when()
                .patch("/v5/order")
            .then()
                .log().all()
                .statusCode(400);
    }

    @DataProvider(name = "invalidEnumValues")
    public Object[][] invalidEnumValuesProvider() {
        return new Object[][]{
                {"orderType", "INVALID"},
                {"transactionType", "X"},
                {"productType", "UNKNOWN"},
                {"duration", "WRONG"},
                {"variety", "BAD"}
        };
    }

    @Test(groups = {"user","smoke"}, dataProvider = "invalidEnumValues")
    public void testInvalidEnumValues(String field, String invalidValue) {
        System.out.println("\n=== Test: testInvalidEnumValues - " + field + "=" + invalidValue + " ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put(field, invalidValue);
        System.out.println("Request Payload: " + payload);

        RestAssured
            .given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
            .when()
                .patch("/v5/order")
            .then()
                .log().all()
                .statusCode(400);
    }

    @Test(groups = {"user","smoke"})
    public void testBoundaryValues() {
        System.out.println("\n=== Test: testBoundaryValues ===");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "251204000002669");
        payload.put("price", "0"); // minimum price
        payload.put("quantity", "1"); // minimum quantity
        System.out.println("Request Payload (min): " + payload);

        RestAssured
            .given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
            .when()
                .patch("/v5/order")
            .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));

        // Max values
        payload.put("price", "99999999");
        payload.put("quantity", "999999");
        System.out.println("Request Payload (max): " + payload);

        RestAssured
            .given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
            .when()
                .patch("/v5/order")
            .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user","smoke"})
    public void testExtraFields() {
        System.out.println("\n=== Test: testExtraFields ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("unknownField", "someValue");
        System.out.println("Request Payload: " + payload);

        RestAssured
            .given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
            .when()
                .patch("/v5/order")
            .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user","smoke"})
    public void testNullValues() {
        System.out.println("\n=== Test: testNullValues ===");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", null);
        payload.put("price", "10600");
        payload.put("quantity", "2");
        System.out.println("Request Payload: " + payload);

        RestAssured
            .given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
            .when()
                .patch("/v5/order")
            .then()
                .log().all()
                .statusCode(400);
    }

    @Test(groups = {"user","smoke"})
    public void testEmptyStringValues() {
        System.out.println("\n=== Test: testEmptyStringValues ===");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "");
        payload.put("price", "10600");
        payload.put("quantity", "2");
        System.out.println("Request Payload: " + payload);

        RestAssured
            .given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
            .when()
                .patch("/v5/order")
            .then()
                .log().all()
                .statusCode(400);
    }

    @DataProvider(name = "allEnumCombinations")
    public Object[][] allEnumCombinationsProvider() {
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

    @Test(groups = {"user","smoke"}, dataProvider = "allEnumCombinations")
    public void testAllEnumCombinations(String orderType, String transactionType, String productType) {
        System.out.println("\n=== Test: testAllEnumCombinations - orderType=" + orderType + ", transactionType=" + transactionType + ", productType=" + productType + " ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("orderType", orderType);
        payload.put("transactionType", transactionType);
        payload.put("productType", productType);
        System.out.println("Request Payload: " + payload);

        RestAssured
            .given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
            .when()
                .patch("/v5/order")
            .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user","smoke"})
    public void testResponseSchema() {
        System.out.println("\n=== Test: testResponseSchema ===");
        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        RestAssured
            .given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
            .when()
                .patch("/v5/order")
            .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("data", notNullValue())
                .body("data.orderId", notNullValue())
                .body("message", notNullValue())
                .body("errorCode", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"user","smoke"})
    public void testErrorResponseSchema() {
        System.out.println("\n=== Test: testErrorResponseSchema ===");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("price", "10600"); // missing orderId
        System.out.println("Request Payload: " + payload);

        RestAssured
            .given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
            .when()
                .patch("/v5/order")
            .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue())
                .body("errorCode", notNullValue())
                .body("data", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"user","smoke"})
    public void testOptionalFieldCombinations() {
        System.out.println("\n=== Test: testOptionalFieldCombinations - No optional fields ===");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "251204000002669");
        System.out.println("Payload: " + payload);
        RestAssured
            .given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
            .when()
                .patch("/v5/order")
            .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));

        System.out.println("\n=== Test: testOptionalFieldCombinations - Some optional fields ===");
        payload.put("price", "10600");
        payload.put("quantity", "2");
        payload.put("orderType", "MKT");
        System.out.println("Payload: " + payload);
        RestAssured
            .given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
            .when()
                .patch("/v5/order")
            .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));

        System.out.println("\n=== Test: testOptionalFieldCombinations - All optional fields ===");
        payload.put("transactionType", "B");
        payload.put("productType", "MIS");
        payload.put("duration", "DAY");
        System.out.println("Payload: " + payload);
        RestAssured
            .given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
            .when()
                .patch("/v5/order")
            .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user","smoke"})
    public void testSpecialCharacters() {
        System.out.println("\n=== Test: testSpecialCharacters ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("orderTag", "特殊字符!@#$%^&*()");
        System.out.println("Request Payload: " + payload);
        RestAssured
            .given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
            .when()
                .patch("/v5/order")
            .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user","smoke"})
    public void testVeryLargeValues() {
        System.out.println("\n=== Test: testVeryLargeValues ===");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "251204000002669");
        payload.put("price", "999999999999");
        payload.put("quantity", "999999999");
        payload.put("orderTag", "A".repeat(2000));
        System.out.println("Request Payload: " + payload);
        RestAssured
            .given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
            .when()
                .patch("/v5/order")
            .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206), is(400)));
    }
}
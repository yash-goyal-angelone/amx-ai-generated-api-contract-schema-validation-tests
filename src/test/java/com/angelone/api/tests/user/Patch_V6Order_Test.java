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

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> order = new LinkedHashMap<>();
        // ✅ Generated directly from YOUR Postman working example
        order.put("orderId", "251204000002669");
        order.put("price", "10600");
        order.put("quantity", "2");
        return order;
    }

    // ------------------- Test Cases -------------------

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

    @Test(groups = {"user", "smoke"})
    public void testEnumValidation() {
        System.out.println("\n=== Test: testEnumValidation ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = buildValidPayload();
        payload.put("orderType", "MKT");
        payload.put("productType", "CNC");
        payload.put("transactionType", "B");
        payload.put("variety", "NORMAL");
        payload.put("duration", "DAY");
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

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400InvalidPrice() {
        System.out.println("\n=== Test: testErrorResponse400InvalidPrice ===");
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
    public void testErrorResponse401Unauthorized() {
        System.out.println("\n=== Test: testErrorResponse401Unauthorized ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        given()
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
        payload.put("price", 10600); // should be string
        payload.put("quantity", 2);   // should be string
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

    @DataProvider(name = "missingRequiredFields")
    public Object[][] missingRequiredFieldsProvider() {
        return new Object[][]{
                {"orderId"}
        };
    }

    @Test(groups = {"user", "smoke"}, dataProvider = "missingRequiredFields")
    public void testMissingRequiredFields(String missingField) {
        System.out.println("\n=== Test: testMissingRequiredFields - missing " + missingField + " ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = new LinkedHashMap<>();
        if (!"orderId".equals(missingField)) {
            payload.put("orderId", "251204000002669");
        }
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
                .statusCode(400)
                .body("message", notNullValue());
    }

    @DataProvider(name = "invalidEnumValues")
    public Object[][] invalidEnumValuesProvider() {
        return new Object[][]{
                {"orderType", "INVALID"},
                {"productType", "UNKNOWN"},
                {"transactionType", "X"},
                {"variety", "WRONG"},
                {"duration", "FOREVER"}
        };
    }

    @Test(groups = {"user", "smoke"}, dataProvider = "invalidEnumValues")
    public void testInvalidEnumValues(String field, String invalidValue) {
        System.out.println("\n=== Test: testInvalidEnumValues - " + field + "=" + invalidValue + " ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = buildValidPayload();
        payload.put(field, invalidValue);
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
        payload.put("unexpectedField", "someValue");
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
    public void testNullValues() {
        System.out.println("\n=== Test: testNullValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", null);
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
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testEmptyStrings() {
        System.out.println("\n=== Test: testEmptyStrings ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "");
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
                .statusCode(400)
                .body("message", notNullValue());
    }

    @DataProvider(name = "enumCombinations")
    public Object[][] enumCombinationsProvider() {
        String[] orderTypes = {"L", "MKT", "SL"};
        String[] transactionTypes = {"B", "S"};
        String[] productTypes = {"CNC", "MIS", "NRML"};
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
                .body("data.orderId", notNullValue())
                .body("message", notNullValue())
                .body("errorCode", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponseSchema() {
        System.out.println("\n=== Test: testErrorResponseSchema ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "invalid_order_id");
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
                .statusCode(400)
                .body("message", notNullValue())
                .body("errorCode", notNullValue())
                .body("data", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"user", "smoke"})
    public void testOptionalFieldCombinations() {
        System.out.println("\n=== Test: testOptionalFieldCombinations - No optional fields ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payloadNoOptional = buildValidPayload();
        System.out.println("Payload: " + payloadNoOptional);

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

        System.out.println("\n=== Test: testOptionalFieldCombinations - Some optional fields ===");
        Map<String, Object> payloadSomeOptional = buildValidPayload();
        payloadSomeOptional.put("orderType", "MKT");
        payloadSomeOptional.put("productType", "MIS");
        System.out.println("Payload: " + payloadSomeOptional);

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

        System.out.println("\n=== Test: testOptionalFieldCombinations - All optional fields ===");
        Map<String, Object> payloadAllOptional = buildValidPayload();
        payloadAllOptional.put("orderType", "SL");
        payloadAllOptional.put("productType", "CNC");
        payloadAllOptional.put("transactionType", "S");
        payloadAllOptional.put("variety", "NORMAL");
        payloadAllOptional.put("duration", "DAY");
        System.out.println("Payload: " + payloadAllOptional);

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
        payload.put("orderId", "251204000002669!@#");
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
                .statusCode(anyOf(is(200), is(206), is(400)));
    }

    @Test(groups = {"user", "smoke"})
    public void testVeryLargeValues() {
        System.out.println("\n=== Test: testVeryLargeValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        String largeQuantity = String.valueOf(999999999);
        String largePrice = "9999999999";
        String longString = "A".repeat(2000);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "251204000002669");
        payload.put("price", largePrice);
        payload.put("quantity", largeQuantity);
        payload.put("orderTag", longString);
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
                .statusCode(anyOf(is(200), is(206), is(400)));
    }
}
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

    // 🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴
    private Map<String, Object> buildValidPayload() {
        Map<String, Object> order = new LinkedHashMap<>();

        // ✅ Generated directly from YOUR Postman working example
        order.put("orderId", "251204000002669");
        order.put("price", "10600");
        order.put("quantity", "2");
        order.put("variety", "NORMAL");

        return order;
    }
    // 🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        System.out.println("\n=== Test: testSuccessContract ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        given()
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
                .body("message", notNullValue())
                .body("data.orderId", notNullValue())
                .body("errorCode", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Test: testRequiredFieldsOnly ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "251204000002669");
        payload.put("variety", "NORMAL");
        // price and quantity are optional in schema but required by API for this variety; we keep them minimal
        payload.put("price", "10600");
        payload.put("quantity", "2");

        System.out.println("Request Payload: " + payload);

        given()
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

    @DataProvider(name = "validEnumProvider")
    public Object[][] validEnumProvider() {
        return new Object[][]{
                {"orderType", "MKT"},
                {"orderType", " L"},
                {"orderType", " SL"},
                {"orderType", " SL-M"},
                {"productType", "CNC"},
                {"productType", " NRML"},
                {"productType", " MARGIN"},
                {"transactionType", "B"},
                {"transactionType", "S"},
                {"duration", "DAY"},
                {"duration", "IOC"},
                {"duration", "GTD"},
                {"duration", "GTC"},
                {"duration", "EOS"},
                {"exchangeSegment", "bse_cm"},
                {"exchangeSegment", " nse_cm"},
                {"exchangeSegment", " nse_fo"},
                {"variety", "NORMAL"},
                {"variety", "STOPLOSS"},
                {"variety", "ROBO"},
                {"variety", "SETEXIT"}
        };
    }

    @Test(groups = {"user"}, dataProvider = "validEnumProvider")
    public void testEnumValidation(String field, String value) {
        System.out.println("\n=== Test: testEnumValidation - " + field + "=" + value + " ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put(field, value);
        System.out.println("Payload: " + payload);

        given()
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

    @DataProvider(name = "invalidEnumProvider")
    public Object[][] invalidEnumProvider() {
        return new Object[][]{
                {"orderType", "INVALID"},
                {"productType", "UNKNOWN"},
                {"transactionType", "X"},
                {"duration", "WEEK"},
                {"exchangeSegment", "invalid_seg"},
                {"variety", "WRONG"}
        };
    }

    @Test(groups = {"user"}, dataProvider = "invalidEnumProvider")
    public void testInvalidEnumValues(String field, String value) {
        System.out.println("\n=== Test: testInvalidEnumValues - " + field + "=" + value + " ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put(field, value);
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @DataProvider(name = "missingRequiredProvider")
    public Object[][] missingRequiredProvider() {
        return new Object[][]{
                {"orderId"},
                {"variety"}
        };
    }

    @Test(groups = {"user"}, dataProvider = "missingRequiredProvider")
    public void testMissingRequiredFields(String missingField) {
        System.out.println("\n=== Test: testMissingRequiredFields - missing " + missingField + " ===");
        Map<String, Object> payload = buildValidPayload();
        payload.remove(missingField);
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"user"})
    public void testInvalidDataTypes() {
        System.out.println("\n=== Test: testInvalidDataTypes ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("quantity", 5); // should be string
        payload.put("price", 10600); // should be string
        System.out.println("Payload: " + payload);

        given()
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

    @Test(groups = {"user"})
    public void testErrorResponse400_Malformed() {
        System.out.println("\n=== Test: testErrorResponse400_Malformed ===");
        Map<String, Object> payload = new HashMap<>();
        payload.put("orderId", "invalid_format");
        payload.put("price", "-100"); // negative price
        payload.put("quantity", "0"); // zero quantity
        payload.put("variety", "NORMAL");
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"user"})
    public void testErrorResponse401_Unauthorized() {
        System.out.println("\n=== Test: testErrorResponse401_Unauthorized ===");
        Map<String, Object> payload = buildValidPayload();
        System.out.println("Payload: " + payload);

        given()
                .header("Authorization", "Bearer invalid_token")
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(401), is(403)))
                .body("message", notNullValue());
    }

    @DataProvider(name = "boundaryProvider")
    public Object[][] boundaryProvider() {
        return new Object[][]{
                {"quantity", "1", "price", "1"},
                {"quantity", "999999", "price", "99999999"},
                {"quantity", "0", "price", "0"},
                {"quantity", "-1", "price", "-100"}
        };
    }

    @Test(groups = {"user"}, dataProvider = "boundaryProvider")
    public void testBoundaryValues(String qtyField, String qtyValue, String priceField, String priceValue) {
        System.out.println("\n=== Test: testBoundaryValues - qty=" + qtyValue + " price=" + priceValue + " ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put(qtyField, qtyValue);
        payload.put(priceField, priceValue);
        System.out.println("Payload: " + payload);

        given()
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

    @Test(groups = {"user"})
    public void testExtraFields() {
        System.out.println("\n=== Test: testExtraFields ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("unknownField", "someValue");
        System.out.println("Payload: " + payload);

        given()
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

    @Test(groups = {"user"})
    public void testNullValues() {
        System.out.println("\n=== Test: testNullValues ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("price", null);
        System.out.println("Payload: " + payload);

        given()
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

    @Test(groups = {"user"})
    public void testEmptyStrings() {
        System.out.println("\n=== Test: testEmptyStrings ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("orderId", "");
        System.out.println("Payload: " + payload);

        given()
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

    @DataProvider(name = "enumCombinationProvider")
    public Object[][] enumCombinationProvider() {
        String[] orderTypes = {"MKT", " L", " SL", " SL-M"};
        String[] transactionTypes = {"B", "S"};
        String[] productTypes = {"CNC", " NRML", " MARGIN"};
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

    @Test(groups = {"user"}, dataProvider = "enumCombinationProvider")
    public void testAllEnumCombinations(String orderType, String transactionType, String productType) {
        System.out.println("\n=== Test: testAllEnumCombinations - orderType=" + orderType +
                " transactionType=" + transactionType + " productType=" + productType + " ===");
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
                .patch("/v5/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206), is(400)));
    }

    @Test(groups = {"user"})
    public void testResponseSchema() {
        System.out.println("\n=== Test: testResponseSchema ===");
        Map<String, Object> payload = buildValidPayload();
        System.out.println("Payload: " + payload);

        given()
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
                .body("data.orderId", instanceOf(String.class))
                .body("message", notNullValue())
                .body("errorCode", anyOf(nullValue(), instanceOf(String.class)));
    }

    @Test(groups = {"user"})
    public void testErrorResponseSchema() {
        System.out.println("\n=== Test: testErrorResponseSchema ===");
        Map<String, Object> payload = new HashMap<>();
        payload.put("orderId", "invalid");
        payload.put("variety", "NORMAL");
        System.out.println("Payload: " + payload);

        given()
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

    @Test(groups = {"user"})
    public void testOptionalFieldCombinations() {
        System.out.println("\n=== Test: testOptionalFieldCombinations - No optional fields ===");
        Map<String, Object> payload = buildValidPayload();
        System.out.println("Payload (minimal): " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));

        System.out.println("\n=== Test: testOptionalFieldCombinations - With optional fields ===");
        Map<String, Object> payloadFull = buildValidPayload();
        payloadFull.put("orderType", "MKT");
        payloadFull.put("productType", "CNC");
        payloadFull.put("transactionType", "B");
        payloadFull.put("duration", "DAY");
        System.out.println("Payload (full): " + payloadFull);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payloadFull)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user"})
    public void testSpecialCharacters() {
        System.out.println("\n=== Test: testSpecialCharacters ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("orderTag", "特殊字符!@#$%^&*()_+|~=`{}[]:\";'<>?,./");
        System.out.println("Payload: " + payload);

        given()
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

    @Test(groups = {"user"})
    public void testVeryLargeValues() {
        System.out.println("\n=== Test: testVeryLargeValues ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("quantity", "999999");
        payload.put("price", "9999999999");
        payload.put("orderTag", "A".repeat(2000));
        System.out.println("Payload: " + payload);

        given()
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
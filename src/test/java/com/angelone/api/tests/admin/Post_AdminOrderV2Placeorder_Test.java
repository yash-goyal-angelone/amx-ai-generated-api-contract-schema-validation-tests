package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.*;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminOrderV2Placeorder_Test {

    private static String adminToken;
    private static final String CLIENT_ID = "J61939018";

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://amxuat.internal.angelone.in";
        setupAdminAuth();
    }

    private void setupAdminAuth() {
        adminToken = System.getProperty("ADMIN_ACCESS_TOKEN");
        if (adminToken == null || adminToken.isEmpty()) {
            throw new RuntimeException("ADMIN_ACCESS_TOKEN not set");
        }
        System.out.println("✓ Admin token loaded");
    }

    // ────────────────────────────────────────────────────────────────
    // Dynamic Header Generation (required in every test)
    // ────────────────────────────────────────────────────────────────
    private String generateTimestamp() {
        return String.valueOf(System.currentTimeMillis());
    }

    private String generateClientIP() {
        return "192.168.1." + (int) (Math.random() * 255);
    }

    private Map<String, String> getAuthHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + adminToken);
        headers.put("X-Client-Id", CLIENT_ID);
        headers.put("X-Ts", generateTimestamp());
        headers.put("X-ClientLocalIP", generateClientIP());
        headers.put("X-ClientPublicIP", generateClientIP());
        return headers;
    }

    // ────────────────────────────────────────────────────────────────
    // Payload Builder – exact working example (do NOT modify)
    // ────────────────────────────────────────────────────────────────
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

    // ────────────────────────────────────────────────────────────────
    // DataProviders – use exactly as defined
    // ────────────────────────────────────────────────────────────────
    @DataProvider(name = "validEnumCombinations")
    public Object[][] validEnumCombinations() {
        return new Object[][]{
                {"LIMIT", "BUY", "DELIVERY"},
                {"MARKET", "SELL", "INTRADAY"},
                {"LIMIT", "BUY", "MARGIN"},
        };
    }

    @DataProvider(name = "validDurations")
    public Object[][] validDurations() {
        return new Object[][]{
                {"DAY"},
                {"IOC"},
        };
    }

    @DataProvider(name = "validVarieties")
    public Object[][] validVarieties() {
        return new Object[][]{
                {"NORMAL"},
                {"STOPLOSS"},
                {"ROBO"},
                {"AMO"},
        };
    }

    @DataProvider(name = "requiredFields")
    public Object[][] requiredFields() {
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
                {"variety"},
        };
    }

    @DataProvider(name = "invalidEnumValues")
    public Object[][] invalidEnumValues() {
        return new Object[][]{
                {"INVALID_ORDER_TYPE", "BUY", "DELIVERY"},
                {"LIMIT", "INVALID_TXN", "DELIVERY"},
                {"LIMIT", "BUY", "INVALID_PRODUCT"},
        };
    }

    // ────────────────────────────────────────────────────────────────
    // Logging Helpers – required in every test
    // ────────────────────────────────────────────────────────────────
    private void printTestHeader(String testName) {
        System.out.println("\n");
        System.out.println("╔══════════════════════════════════════════════════════════════════════════════╗");
        System.out.println("║ TEST: " + testName);
        System.out.println("╠══════════════════════════════════════════════════════════════════════════════╣");
        System.out.println("║ URL: " + RestAssured.baseURI + "/admin/order/v2/placeOrder");
        System.out.println("║ Method: POST");
        System.out.println("╚══════════════════════════════════════════════════════════════════════════════╝");
    }

    private void printRequestPayload(Map<String, Object> payload) {
        System.out.println("\n┌─────────────────────────── REQUEST ───────────────────────────┐");
        System.out.println("│ Content-Type: application/json");
        System.out.println("├───────────────────────────────────────────────────────────────┤");
        System.out.println("│ PAYLOAD:");
        for (Map.Entry<String, Object> entry : payload.entrySet()) {
            System.out.println("│   " + entry.getKey() + ": " + entry.getValue());
        }
        System.out.println("└───────────────────────────────────────────────────────────────┘");
    }

    private void printResponseSummary(Response response) {
        System.out.println("\n┌─────────────────────────── RESPONSE ──────────────────────────┐");
        System.out.println("│ Status Code: " + response.getStatusCode());
        System.out.println("│ Status Line: " + response.getStatusLine());
        System.out.println("├───────────────────────────────────────────────────────────────┤");
        System.out.println("│ BODY:");
        String body = response.getBody().asString();
        try {
            if (body.trim().startsWith("{")) {
                String pretty = body.replace("{", "{\n  ").replace("}", "\n}").replace(",", ",\n  ");
                for (String line : pretty.split("\n")) {
                    System.out.println("│   " + line.trim());
                }
            } else {
                System.out.println("│   " + body);
            }
        } catch (Exception e) {
            System.out.println("│   " + body);
        }
        System.out.println("└───────────────────────────────────────────────────────────────┘");

        if (response.getStatusCode() >= 400) {
            System.out.println("\n⚠️⚠️⚠️ ERROR RESPONSE DETECTED ⚠️⚠️⚠️");
            System.out.println("│ Error Code: " + response.jsonPath().getString("errorcode"));
            System.out.println("│ Message: " + response.jsonPath().getString("message"));
        }
    }

    // ────────────────────────────────────────────────────────────────
    // 1. Success – full contract validation
    // ────────────────────────────────────────────────────────────────
    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        printTestHeader("testSuccessContract");
        Map<String, Object> payload = buildValidPayload();
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);

        response.then().statusCode(anyOf(is(200), is(206)));
        response.then().body("status", anyOf(is(true), is(false)));
        response.then().body("message", notNullValue());
        response.then().body("data.orderid", notNullValue());
        response.then().body("data.isAMO", anyOf(is(true), is(false)));
    }

    // ────────────────────────────────────────────────────────────────
    // 2. Minimal required fields only
    // ────────────────────────────────────────────────────────────────
    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        printTestHeader("testRequiredFieldsOnly");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("duration", "DAY");
        payload.put("exchange", "NSE");
        payload.put("ordertype", "LIMIT");
        payload.put("producttype", "DELIVERY");
        payload.put("quantity", "1");
        payload.put("symboltoken", "3045");
        payload.put("tradingsymbol", "SBIN-EQ");
        payload.put("transactiontype", "BUY");
        payload.put("variety", "NORMAL");
        payload.put("price", "898.0");
        payload.put("precision", "2");
        payload.put("multiplier", "1");
        payload.put("trailTickYesNo", "NO");
        payload.put("trailingStopLoss", "0.0");
        payload.put("triggerprice", "0.0");
        payload.put("squareoff", "0.0");
        payload.put("stoploss", "0.0");
        payload.put("strategyCode", "0");
        payload.put("tickSize", "0.05");
        payload.put("basketID", "0");
        payload.put("disclosedquantity", "0");

        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206)));
    }

    // ────────────────────────────────────────────────────────────────
    // 3. Enum validation – all valid combos
    // ────────────────────────────────────────────────────────────────
    @Test(dataProvider = "validEnumCombinations", groups = {"admin", "smoke"})
    public void testEnumValidation(String ordertype, String txnType, String producttype) {
        printTestHeader("testEnumValidation - " + ordertype + "/" + txnType + "/" + producttype);
        Map<String, Object> payload = buildValidPayload();
        payload.put("ordertype", ordertype);
        payload.put("transactiontype", txnType);
        payload.put("producttype", producttype);
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206)));
    }

    // ────────────────────────────────────────────────────────────────
    // 4. Invalid enum values – expect 400
    // ────────────────────────────────────────────────────────────────
    @Test(dataProvider = "invalidEnumValues", groups = {"admin", "smoke"})
    public void testInvalidEnumValues(String ordertype, String txnType, String producttype) {
        printTestHeader("testInvalidEnumValues - " + ordertype + "/" + txnType + "/" + producttype);
        Map<String, Object> payload = buildValidPayload();
        payload.put("ordertype", ordertype);
        payload.put("transactiontype", txnType);
        payload.put("producttype", producttype);
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(400);
        response.then().body("message", notNullValue());
    }

    // ────────────────────────────────────────────────────────────────
    // 5. Missing required fields – data driven
    // ────────────────────────────────────────────────────────────────
    @Test(dataProvider = "requiredFields", groups = {"admin", "smoke"})
    public void testMissingRequiredField(String missingField) {
        printTestHeader("testMissingRequiredField - " + missingField);
        Map<String, Object> payload = buildValidPayload();
        payload.remove(missingField);
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(400);
        response.then().body("message", notNullValue());
    }

    // ────────────────────────────────────────────────────────────────
    // 6. Invalid data types – e.g., numbers instead of strings
    // ────────────────────────────────────────────────────────────────
    @Test(groups = {"admin", "smoke"})
    public void testInvalidDataTypes() {
        printTestHeader("testInvalidDataTypes");
        Map<String, Object> payload = buildValidPayload();
        payload.put("price", 898.0); // number instead of string
        payload.put("quantity", 1);   // number instead of string
        payload.put("symboltoken", 3045); // number instead of string
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(400);
    }

    // ────────────────────────────────────────────────────────────────
    // 7. Boundary values – min and max
    // ────────────────────────────────────────────────────────────────
    @Test(groups = {"admin", "smoke"})
    public void testBoundaryValues() {
        printTestHeader("testBoundaryValues");
        Map<String, Object> payload = buildValidPayload();
        payload.put("quantity", "1");          // minimum quantity
        payload.put("price", "0.05");          // minimum price (tick size)
        payload.put("squareoff", "0.0");
        payload.put("stoploss", "0.0");
        payload.put("triggerprice", "0.0");
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206)));
    }

    // ────────────────────────────────────────────────────────────────
    // 8. Extra unknown fields – should be ignored or cause error
    // ────────────────────────────────────────────────────────────────
    @Test(groups = {"admin", "smoke"})
    public void testExtraFields() {
        printTestHeader("testExtraFields");
        Map<String, Object> payload = buildValidPayload();
        payload.put("extraField", "unexpected");
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        // API may ignore extra fields – accept 200/206, otherwise 400
        response.then().statusCode(anyOf(is(200), is(206), is(400)));
    }

    // ────────────────────────────────────────────────────────────────
    // 9. Null values for required fields – expect 400
    // ────────────────────────────────────────────────────────────────
    @Test(groups = {"admin", "smoke"})
    public void testNullValues() {
        printTestHeader("testNullValues");
        Map<String, Object> payload = buildValidPayload();
        payload.put("price", null);
        payload.put("quantity", null);
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(400);
    }

    // ────────────────────────────────────────────────────────────────
    // 10. Empty strings for required fields – expect 400
    // ────────────────────────────────────────────────────────────────
    @Test(groups = {"admin", "smoke"})
    public void testEmptyStrings() {
        printTestHeader("testEmptyStrings");
        Map<String, Object> payload = buildValidPayload();
        payload.put("tradingsymbol", "");
        payload.put("symboltoken", "");
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(400);
    }

    // ────────────────────────────────────────────────────────────────
    // 11. Special characters in string fields
    // ────────────────────────────────────────────────────────────────
    @Test(groups = {"admin", "smoke"})
    public void testSpecialCharacters() {
        printTestHeader("testSpecialCharacters");
        Map<String, Object> payload = buildValidPayload();
        payload.put("tradingsymbol", "SBIN-€£¥");
        payload.put("symboltoken", "3045"); // token stays numeric
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        // API may reject special chars – accept 200/206 or 400
        response.then().statusCode(anyOf(is(200), is(206), is(400)));
    }

    // ────────────────────────────────────────────────────────────────
    // 12. Very large values – stress test
    // ────────────────────────────────────────────────────────────────
    @Test(groups = {"admin", "smoke"})
    public void testVeryLargeValues() {
        printTestHeader("testVeryLargeValues");
        Map<String, Object> payload = buildValidPayload();
        payload.put("quantity", "999999");
        payload.put("price", "9999999.99");
        payload.put("symboltoken", "999999");
        payload.put("tradingsymbol", "SBIN-EQ");
        payload.put("tickSize", "0.01");
        // Very long string fields
        payload.put("strategyCode", "S".repeat(1000));
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        // Expect rejection due to limits – 400
        response.then().statusCode(400);
    }

    // ────────────────────────────────────────────────────────────────
    // 13. Unauthorized – missing token
    // ────────────────────────────────────────────────────────────────
    @Test(groups = {"admin", "smoke"})
    public void testUnauthorizedMissingToken() {
        printTestHeader("testUnauthorizedMissingToken");
        Map<String, Object> payload = buildValidPayload();
        printRequestPayload(payload);

        Map<String, String> headers = new HashMap<>(getAuthHeaders());
        headers.remove("Authorization"); // remove token

        Response response = given()
                .headers(headers)
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(401), is(403)));
    }

    // ────────────────────────────────────────────────────────────────
    // 14. Unauthorized – invalid token
    // ────────────────────────────────────────────────────────────────
    @Test(groups = {"admin", "smoke"})
    public void testUnauthorizedInvalidToken() {
        printTestHeader("testUnauthorizedInvalidToken");
        Map<String, Object> payload = buildValidPayload();
        printRequestPayload(payload);

        Map<String, String> headers = new HashMap<>(getAuthHeaders());
        headers.put("Authorization", "Bearer INVALID_TOKEN");

        Response response = given()
                .headers(headers)
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(401), is(403)));
    }

    // ────────────────────────────────────────────────────────────────
    // 15. Response schema validation – success
    // ────────────────────────────────────────────────────────────────
    @Test(groups = {"admin", "smoke"})
    public void testResponseSchema() {
        printTestHeader("testResponseSchema");
        Map<String, Object> payload = buildValidPayload();
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206)));
        response.then().body("status", anyOf(is(true), is(false)));
        response.then().body("message", notNullValue());
        response.then().body("data", notNullValue());
        response.then().body("data.orderid", notNullValue());
        response.then().body("data.isAMO", anyOf(is(true), is(false)));
    }

    // ────────────────────────────────────────────────────────────────
    // 16. Error response schema validation
    // ────────────────────────────────────────────────────────────────
    @Test(groups = {"admin", "smoke"})
    public void testErrorResponseSchema() {
        printTestHeader("testErrorResponseSchema");
        Map<String, Object> payload = buildValidPayload();
        // induce error: missing required field
        payload.remove("symboltoken");
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(400);
        response.then().body("status", anyOf(is(true), is(false)));
        response.then().body("message", notNullValue());
        response.then().body("errorcode", notNullValue());
        response.then().body("data", notNullValue());
    }

    // ────────────────────────────────────────────────────────────────
    // 17. Optional field combinations – none, some, all
    // ────────────────────────────────────────────────────────────────
    @Test(groups = {"admin", "smoke"})
    public void testOptionalFieldCombinations() {
        printTestHeader("testOptionalFieldCombinations");
        // 1) No optional fields (already covered by minimal test)
        Map<String, Object> payloadMinimal = new LinkedHashMap<>();
        payloadMinimal.put("duration", "DAY");
        payloadMinimal.put("exchange", "NSE");
        payloadMinimal.put("ordertype", "LIMIT");
        payloadMinimal.put("producttype", "DELIVERY");
        payloadMinimal.put("quantity", "1");
        payloadMinimal.put("symboltoken", "3045");
        payloadMinimal.put("tradingsymbol", "SBIN-EQ");
        payloadMinimal.put("transactiontype", "BUY");
        payloadMinimal.put("variety", "NORMAL");
        payloadMinimal.put("price", "898.0");
        payloadMinimal.put("precision", "2");
        payloadMinimal.put("multiplier", "1");
        payloadMinimal.put("trailTickYesNo", "NO");
        payloadMinimal.put("trailingStopLoss", "0.0");
        payloadMinimal.put("triggerprice", "0.0");
        payloadMinimal.put("squareoff", "0.0");
        payloadMinimal.put("stoploss", "0.0");
        payloadMinimal.put("strategyCode", "0");
        payloadMinimal.put("tickSize", "0.05");
        payloadMinimal.put("basketID", "0");
        payloadMinimal.put("disclosedquantity", "0");

        // 2) Some optional fields added
        Map<String, Object> payloadSome = new LinkedHashMap<>(payloadMinimal);
        payloadSome.put("endDate", "2025-12-31");
        payloadSome.put("orderValidityDate", "2025-12-31");
        payloadSome.put("ordertag", "testTag");

        // 3) All optional fields (including those not in minimal)
        Map<String, Object> payloadAll = new LinkedHashMap<>(payloadSome);
        payloadAll.put("ltp", "900.0");
        payloadAll.put("exitAllPositions", false);
        payloadAll.put("subSource", "ARQ");
        payloadAll.put("targetprice", "950.0");
        payloadAll.put("targettriggerprice", "945.0");
        payloadAll.put("trailInfo", Map.of(
                "ltp", "900.0",
                "maxTrailCount", "5",
                "trailCeilingValue", "1000",
                "value", "10"
        ));

        // Execute all three
        for (Map<String, Object> p : List.of(payloadMinimal, payloadSome, payloadAll)) {
            printRequestPayload(p);
            Response response = given()
                    .headers(getAuthHeaders())
                    .contentType(ContentType.JSON)
                    .body(p)
                    .log().all()
                    .when()
                    .post("/admin/order/v2/placeOrder")
                    .then()
                    .log().all()
                    .extract().response();

            printResponseSummary(response);
            response.then().statusCode(anyOf(is(200), is(206)));
        }
    }

    // ────────────────────────────────────────────────────────────────
    // 18. Duration field validation – valid and invalid
    // ────────────────────────────────────────────────────────────────
    @Test(dataProvider = "validDurations", groups = {"admin", "smoke"})
    public void testValidDurations(String duration) {
        printTestHeader("testValidDurations - " + duration);
        Map<String, Object> payload = buildValidPayload();
        payload.put("duration", duration);
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testInvalidDuration() {
        printTestHeader("testInvalidDuration");
        Map<String, Object> payload = buildValidPayload();
        payload.put("duration", "INVALID_DURATION");
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(400);
    }
}
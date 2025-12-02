package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminBatchV2Margin_Test {

    private static String adminToken;

    // Common required headers (replace placeholder values with real ones)
    private static final String X_CLIENT_ID = "C123456";
    private static final String X_GM_ID = "GM001";
    private static final String X_USER_TYPE = "ADMIN";
    private static final String X_SOURCE_ID = "SRC01";
    private static final String X_CLIENT_LOCAL_IP = "10.0.0.1";
    private static final String X_CLIENT_PUBLIC_IP = "203.0.113.5";
    private static final String X_MAC_ADDRESS = "00-14-22-01-23-45";
    private static final String X_REQUEST_ID = "req-" + System.currentTimeMillis();
    private static final String X_SYSTEM_INFO = "Linux;Java11";
    private static final String X_LOCATION = "IN";
    private static final String X_APP_ID = "ADMIN_APP";

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";

        // TODO: Generate S2S admin token
        // s2sTokenGenerator tokenGen = new s2sTokenGenerator();
        // adminToken = tokenGen.generateToken1("YOUR_CLIENT_ID");

        // OR: Use environment variable for quick testing
        adminToken = System.getProperty("ADMIN_TOKEN", "YOUR_TOKEN_HERE");
    }

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> position1 = new HashMap<>();
        position1.put("exchange", "NSE");
        position1.put("price", 1500.00);
        position1.put("productType", "DELIVERY");
        position1.put("qty", 5);
        position1.put("token", "1594"); // INFY-EQ
        position1.put("tradeType", "BUY");

        Map<String, Object> position2 = new HashMap<>();
        position2.put("exchange", "NSE");
        position2.put("price", 1800.00);
        position2.put("productType", "INTRADAY");
        position2.put("qty", 2);
        position2.put("token", "3045"); // SBIN-EQ
        position2.put("tradeType", "SELL");

        List<Map<String, Object>> positions = new ArrayList<>();
        positions.add(position1);
        positions.add(position2);

        Map<String, Object> payload = new HashMap<>();
        payload.put("positions", positions);
        return payload;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> position = new HashMap<>();
        position.put("exchange", "NSE");
        position.put("price", 2000.00);
        position.put("productType", "DELIVERY");
        position.put("qty", 1);
        position.put("token", "2885"); // RELIANCE-EQ
        position.put("tradeType", "BUY");

        Map<String, Object> payload = new HashMap<>();
        payload.put("positions", Collections.singletonList(position));
        return payload;
    }

    private Map<String, Object> buildPayloadWithTradeType(String tradeType) {
        Map<String, Object> position = new HashMap<>();
        position.put("exchange", "NSE");
        position.put("price", 1550.00);
        position.put("productType", "DELIVERY");
        position.put("qty", 3);
        position.put("token", "1594"); // INFY-EQ
        position.put("tradeType", tradeType);

        Map<String, Object> payload = new HashMap<>();
        payload.put("positions", Collections.singletonList(position));
        return payload;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", X_CLIENT_ID)
                .header("X-GM-Id", X_GM_ID)
                .header("X-UserType", X_USER_TYPE)
                .header("X-SourceID", X_SOURCE_ID)
                .header("X-ClientLocalIP", X_CLIENT_LOCAL_IP)
                .header("X-ClientPublicIP", X_CLIENT_PUBLIC_IP)
                .header("X-MACAddress", X_MAC_ADDRESS)
                .header("X-Request-Id", X_REQUEST_ID)
                .header("X-SystemInfo", X_SYSTEM_INFO)
                .header("X-Location", X_LOCATION)
                .header("X-AppID", X_APP_ID)
                .body(buildValidPayload())
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data", notNullValue())
                .body("data.totalMarginRequired", notNullValue())
                .body("data.marginComponents", notNullValue())
                .body("data.marginComponents.deliveryMargin", instanceOf(Number.class))
                .body("data.marginComponents.exposureMargin", instanceOf(Number.class))
                .body("data.marginComponents.spanMargin", instanceOf(Number.class))
                .body("data.marginBreakup", notNullValue())
                .body("data.marginBreakup.size()", greaterThanOrEqualTo(1))
                .body("data.marginBreakup[0].exchange", notNullValue())
                .body("data.marginBreakup[0].totalMarginRequired", instanceOf(Number.class))
                .body("errorcode", anyOf(nullValue(), equalTo("")));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", X_CLIENT_ID)
                .header("X-GM-Id", X_GM_ID)
                .header("X-UserType", X_USER_TYPE)
                .header("X-SourceID", X_SOURCE_ID)
                .header("X-ClientLocalIP", X_CLIENT_LOCAL_IP)
                .header("X-ClientPublicIP", X_CLIENT_PUBLIC_IP)
                .header("X-MACAddress", X_MAC_ADDRESS)
                .header("X-Request-Id", X_REQUEST_ID)
                .header("X-SystemInfo", X_SYSTEM_INFO)
                .header("X-Location", X_LOCATION)
                .header("X-AppID", X_APP_ID)
                .body(buildMinimalPayload())
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data.totalMarginRequired", notNullValue())
                .body("data.marginComponents", notNullValue())
                .body("data.marginComponents.deliveryMargin", instanceOf(Number.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        // Test BUY enum
        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", X_CLIENT_ID)
                .header("X-GM-Id", X_GM_ID)
                .header("X-UserType", X_USER_TYPE)
                .header("X-SourceID", X_SOURCE_ID)
                .header("X-ClientLocalIP", X_CLIENT_LOCAL_IP)
                .header("X-ClientPublicIP", X_CLIENT_PUBLIC_IP)
                .header("X-MACAddress", X_MAC_ADDRESS)
                .header("X-Request-Id", X_REQUEST_ID)
                .header("X-SystemInfo", X_SYSTEM_INFO)
                .header("X-Location", X_LOCATION)
                .header("X-AppID", X_APP_ID)
                .body(buildPayloadWithTradeType("BUY"))
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(200)
                .body("status", equalTo(true));

        // Test SELL enum
        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", X_CLIENT_ID)
                .header("X-GM-Id", X_GM_ID)
                .header("X-UserType", X_USER_TYPE)
                .header("X-SourceID", X_SOURCE_ID)
                .header("X-ClientLocalIP", X_CLIENT_LOCAL_IP)
                .header("X-ClientPublicIP", X_CLIENT_PUBLIC_IP)
                .header("X-MACAddress", X_MAC_ADDRESS)
                .header("X-Request-Id", X_REQUEST_ID)
                .header("X-SystemInfo", X_SYSTEM_INFO)
                .header("X-Location", X_LOCATION)
                .header("X-AppID", X_APP_ID)
                .body(buildPayloadWithTradeType("SELL"))
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(200)
                .body("status", equalTo(true));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        // Payload with missing required field 'positions'
        Map<String, Object> invalidPayload = new HashMap<>();
        invalidPayload.put("invalidField", "value");

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", X_CLIENT_ID)
                .header("X-GM-Id", X_GM_ID)
                .header("X-UserType", X_USER_TYPE)
                .header("X-SourceID", X_SOURCE_ID)
                .header("X-ClientLocalIP", X_CLIENT_LOCAL_IP)
                .header("X-ClientPublicIP", X_CLIENT_PUBLIC_IP)
                .header("X-MACAddress", X_MAC_ADDRESS)
                .header("X-Request-Id", X_REQUEST_ID)
                .header("X-SystemInfo", X_SYSTEM_INFO)
                .header("X-Location", X_LOCATION)
                .header("X-AppID", X_APP_ID)
                .body(invalidPayload)
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(400)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        // Omit Authorization header or use an invalid token
        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer INVALID_TOKEN")
                .header("X-Client-Id", X_CLIENT_ID)
                .header("X-GM-Id", X_GM_ID)
                .header("X-UserType", X_USER_TYPE)
                .header("X-SourceID", X_SOURCE_ID)
                .header("X-ClientLocalIP", X_CLIENT_LOCAL_IP)
                .header("X-ClientPublicIP", X_CLIENT_PUBLIC_IP)
                .header("X-MACAddress", X_MAC_ADDRESS)
                .header("X-Request-Id", X_REQUEST_ID)
                .header("X-SystemInfo", X_SYSTEM_INFO)
                .header("X-Location", X_LOCATION)
                .header("X-AppID", X_APP_ID)
                .body(buildValidPayload())
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(403)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }
}
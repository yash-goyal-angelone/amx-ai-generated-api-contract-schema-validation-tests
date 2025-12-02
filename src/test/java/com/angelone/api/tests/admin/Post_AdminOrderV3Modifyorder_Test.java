package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminOrderV3Modifyorder_Test {

    private static String adminToken;

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";

        // TODO: Generate S2S admin token
        // s2sTokenGenerator tokenGen = new s2sTokenGenerator();
        // adminToken = tokenGen.generateToken1("YOUR_CLIENT_ID");

        // OR: Use environment variable for quick testing
        adminToken = System.getProperty("ADMIN_TOKEN", "YOUR_TOKEN_HERE");
    }

    private Map<String, Object> buildFullValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("disclosedquantity", "0");
        payload.put("duration", "DAY");
        payload.put("endDate", "2025-12-31");
        payload.put("exchange", "NSE");
        payload.put("guiOrdId", "gui-" + System.currentTimeMillis());
        payload.put("isSetExitMultiOrder", false);
        payload.put("ltp", "1500.00");
        payload.put("multiplier", "1");
        payload.put("orderRoutingType", "MARKET");
        payload.put("orderTag", "test-order");
        payload.put("orderValidityDate", "2025-12-31");
        payload.put("orderid", "order-" + System.currentTimeMillis());
        payload.put("ordertype", "LIMIT");
        payload.put("precision", "2");
        payload.put("price", "1500.00");
        payload.put("priceFeedData", Map.of(
                "highCircuitPrice", "1600.00",
                "highLimitProtectionPrice", "1580.00",
                "lowCircuitPrice", "1400.00",
                "lowLimitProtectionPrice", "1420.00",
                "ltp", "1500.00",
                "priceFeedLastUpdateTime", "2025-12-01T10:00:00Z"
        ));
        payload.put("quantity", "5");
        payload.put("removeSetExit", false);
        payload.put("setExitGuiOrderId", "SE-" + System.currentTimeMillis());
        payload.put("setExitOrderType", "MARKET");
        payload.put("startTime", "09:30");
        payload.put("stoplossprice", "1450.00");
        payload.put("stoplosstriggerprice", "1450.00");
        payload.put("symboltoken", "1594"); // INFY-EQ
        payload.put("targetprice", "1550.00");
        payload.put("targettriggerprice", "1550.00");
        payload.put("trailInfo", Map.of(
                "ltp", "1500.00",
                "maxTrailCount", "5",
                "trailCeilingValue", "1600.00",
                "value", "10"
        ));
        payload.put("transactionType", "B");
        payload.put("triggerprice", "1490.00");
        payload.put("variety", "NORMAL");
        return payload;
    }

    private Map<String, Object> buildMinimalValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("orderid", "order-" + System.currentTimeMillis());
        payload.put("ordertype", "MARKET");
        payload.put("exchange", "NSE");
        payload.put("quantity", "1");
        payload.put("price", "1500.00");
        payload.put("transactionType", "B");
        payload.put("symboltoken", "3045"); // SBIN-EQ
        payload.put("duration", "DAY");
        payload.put("variety", "NORMAL");
        return payload;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> payload = buildFullValidPayload();

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-UserType", "ADMIN")
                .header("X-Client-Id", "C123456")
                .header("X-SourceID", "SRC001")
                .header("X-ClientLocalIP", "10.0.0.1")
                .header("X-ClientPublicIP", "203.0.113.5")
                .header("X-MACAddress", "00-14-22-01-23-45")
                .header("X-Request-Id", "req-" + System.currentTimeMillis())
                .header("X-SystemInfo", "TestSystem")
                .header("X-Location", "IN")
                .header("X-Order-Uniqueno", "uni-" + System.currentTimeMillis())
                .header("X-AppID", "APP001")
                .body(payload)
        .when()
                .post("/admin/order/v3/modifyOrder")
        .then()
                .assertThat()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", equalTo(true))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data.guiorderid", notNullValue())
                .body("data.nestorderid", notNullValue())
                .body("data.userid", notNullValue())
                .body("data.guiorderid", instanceOf(String.class))
                .body("data.nestorderid", instanceOf(String.class))
                .body("data.userid", instanceOf(String.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, Object> payload = buildMinimalValidPayload();

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-UserType", "ADMIN")
                .header("X-Client-Id", "C123456")
                .header("X-Request-Id", "req-" + System.currentTimeMillis())
                .body(payload)
        .when()
                .post("/admin/order/v3/modifyOrder")
        .then()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data.guiorderid", notNullValue())
                .body("data.nestorderid", notNullValue())
                .body("data.userid", notNullValue());
    }

    @DataProvider(name = "enumValues")
    public Object[][] enumValuesProvider() {
        return new Object[][]{
                {"duration", "DAY"},
                {"duration", "IOC"},
                {"duration", "GTD"},
                {"duration", "GTC"},
                {"duration", "EOS"},
                {"exchange", "NSE"},
                {"exchange", "BSE"},
                {"exchange", "NFO"},
                {"exchange", "MCX"},
                {"exchange", "CDS"},
                {"exchange", "NCDEX"},
                {"ordertype", "MARKET"},
                {"ordertype", "LIMIT"},
                {"ordertype", "STOPLOSS_LIMIT"},
                {"ordertype", "STOPLOSS_MARKET"},
                {"ordertype", "SPREAD_ORDER"},
                {"ordertype", "2_LEGGED_ORDER"},
                {"ordertype", "3_LEGGED_ORDER"},
                {"transactionType", "B"},
                {"transactionType", "S"},
                {"variety", "NORMAL"},
                {"variety", "STOPLOSS"},
                {"variety", "ROBO"}
        };
    }

    @Test(groups = {"admin", "smoke"}, dataProvider = "enumValues")
    public void testEnumValidation(String field, String value) {
        Map<String, Object> payload = buildMinimalValidPayload();
        payload.put(field, value);

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-UserType", "ADMIN")
                .header("X-Client-Id", "C123456")
                .header("X-Request-Id", "req-" + System.currentTimeMillis())
                .body(payload)
        .when()
                .post("/admin/order/v3/modifyOrder")
        .then()
                .statusCode(200)
                .body("status", equalTo(true));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        Map<String, Object> payload = buildMinimalValidPayload();
        // Introduce an invalid price format
        payload.put("price", "invalid-price");

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-UserType", "ADMIN")
                .header("X-Client-Id", "C123456")
                .header("X-Request-Id", "req-" + System.currentTimeMillis())
                .body(payload)
        .when()
                .post("/admin/order/v3/modifyOrder")
        .then()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        Map<String, Object> payload = buildMinimalValidPayload();

        given()
                .contentType(ContentType.JSON)
                // Intentionally omit Authorization header or use an invalid token
                .header("Authorization", "Bearer invalid-token")
                .header("X-UserType", "ADMIN")
                .header("X-Client-Id", "C123456")
                .header("X-Request-Id", "req-" + System.currentTimeMillis())
                .body(payload)
        .when()
                .post("/admin/order/v3/modifyOrder")
        .then()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }
}
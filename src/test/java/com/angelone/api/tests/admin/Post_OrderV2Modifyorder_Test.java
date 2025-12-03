package com.angelone.api.tests.user;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_OrderV2Modifyorder_Test {

    private static String accessToken;
    private static final String CLIENT_ID = "J61939018";
    private static final String USER_TYPE = "1";
    private static final String SOURCE_ID = "5";
    private static final String CLIENT_LOCAL_IP = "172.29.24.126";
    private static final String CLIENT_PUBLIC_IP = "172.29.24.126";
    private static final String MAC_ADDRESS = "0";
    private static final String SYSTEM_INFO = "";
    private static final String LOCATION = "";
    private static final String APP_ID = "";
    private static final String ORDER_UNIQUE_NO = "ORD-" + System.currentTimeMillis();

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://amxuat.internal.angelone.in";
        setupUserAuth();
    }

    private void setupUserAuth() {
        // STEP 1: Get initial bearer token from environment
        String initialToken = System.getProperty("ACCESS_TOKEN");
        if (initialToken == null || initialToken.isEmpty()) {
            throw new RuntimeException("ACCESS_TOKEN not set in environment");
        }

        // STEP 2: Call login API to get actual access token
        Map<String, Object> loginPayload = new HashMap<>();
        loginPayload.put("requestIDType", "USERID");
        loginPayload.put("requestID", "S60192979"); // TODO: externalise
        loginPayload.put("passOrPIN", "2475");      // TODO: externalise

        Response loginResponse = given()
                .baseUri("https://login-service-uat.angelone.in")
                .header("Authorization", "Bearer " + initialToken)
                .header("X-SourceID", SOURCE_ID)
                .header("X-UserType", USER_TYPE)
                .header("X-ClientLocalIP", CLIENT_LOCAL_IP)
                .header("X-ClientPublicIP", CLIENT_PUBLIC_IP)
                .header("X-MACAddress", MAC_ADDRESS)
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

        // STEP 3: Extract access token from response
        accessToken = loginResponse.path("data.accesstoken");
        if (accessToken == null || accessToken.isEmpty()) {
            throw new RuntimeException("Failed to get access token from login response");
        }
        System.out.println("✓ Access token obtained successfully");
    }

    private Map<String, String> getAuthHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + accessToken);
        headers.put("X-Client-Id", CLIENT_ID);
        headers.put("X-UserType", USER_TYPE);
        headers.put("X-SourceID", SOURCE_ID);
        headers.put("X-ClientLocalIP", CLIENT_LOCAL_IP);
        headers.put("X-ClientPublicIP", CLIENT_PUBLIC_IP);
        headers.put("X-MACAddress", MAC_ADDRESS);
        headers.put("X-Request-Id", UUID.randomUUID().toString());
        headers.put("X-SystemInfo", SYSTEM_INFO);
        headers.put("X-Location", LOCATION);
        headers.put("X-Order-Uniqueno", ORDER_UNIQUE_NO);
        headers.put("X-AppID", APP_ID);
        return headers;
    }

    private Map<String, Object> buildFullValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("disclosedquantity", "5");
        payload.put("duration", "DAY");
        payload.put("endDate", LocalDate.now().plusDays(5).format(DateTimeFormatter.ISO_DATE));
        payload.put("exchange", "NSE");
        payload.put("guiOrderId", "gui-" + System.currentTimeMillis());
        payload.put("ltp", "1500.00");
        payload.put("multiplier", "1");
        payload.put("orderTag", "testTag");
        payload.put("orderValidityDate", LocalDate.now().plusDays(1).format(DateTimeFormatter.ISO_DATE));
        payload.put("orderid", "order-" + System.currentTimeMillis());
        payload.put("ordertype", "LIMIT");
        payload.put("precision", "2");
        payload.put("price", "1550.00");
        payload.put("priceFeedData", Map.of(
                "highCircuitPrice", "1600.00",
                "highLimitProtectionPrice", "1580.00",
                "lowCircuitPrice", "1400.00",
                "lowLimitProtectionPrice", "1420.00",
                "ltp", "1500.00",
                "priceFeedLastUpdateTime", "2024-01-01T10:00:00Z"
        ));
        payload.put("quantity", "10");
        payload.put("startTime", "09:15");
        payload.put("stopLossPrice", "1450.00");
        payload.put("stopLossTriggerPrice", "1450.00");
        payload.put("symboltoken", "3045"); // SBIN-EQ token
        payload.put("targetPrice", "1650.00");
        payload.put("targetTriggerPrice", "1650.00");
        payload.put("trailInfo", Map.of(
                "ltp", "1500.00",
                "maxTrailCount", "5",
                "trailCeilingValue", "1700.00",
                "value", "10"
        ));
        payload.put("transactionType", "B");
        payload.put("triggerprice", "1550.00");
        payload.put("variety", "NORMAL");
        return payload;
    }

    private Map<String, Object> buildMinimalValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("orderid", "order-" + System.currentTimeMillis());
        payload.put("exchange", "NSE");
        payload.put("ordertype", "MARKET");
        payload.put("quantity", "1");
        payload.put("transactionType", "S");
        payload.put("variety", "NORMAL");
        payload.put("duration", "DAY");
        return payload;
    }

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(buildFullValidPayload())
        .when()
                .post("/order/v2/modifyOrder")
        .then()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("message", notNullValue())
                .body("data.guiorderid", notNullValue())
                .body("data.nestorderid", notNullValue())
                .body("data.userid", notNullValue())
                .body("errorcode", anyOf(nullValue(), equalTo("")))
                .body("data", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(buildMinimalValidPayload())
        .when()
                .post("/order/v2/modifyOrder")
        .then()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data.guiorderid", notNullValue())
                .body("data.nestorderid", notNullValue())
                .body("data.userid", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testEnumValidation() {
        List<String> durations = Arrays.asList("DAY", "IOC", "GTD", "GTC", "EOS");
        List<String> exchanges = Arrays.asList("BSE", "NSE", "NFO", "MCX", "CDS", "NCDEX");
        List<String> orderTypes = Arrays.asList("MARKET", "LIMIT", "STOPLOSS_LIMIT", "STOPLOSS_MARKET", "SPREAD_ORDER", "2_LEGGED_ORDER", "3_LEGGED_ORDER");
        List<String> transactionTypes = Arrays.asList("B", "S");
        List<String> varieties = Arrays.asList("NORMAL", "STOPLOSS", "AMO", "ROBO");

        for (String dur : durations) {
            Map<String, Object> payload = buildMinimalValidPayload();
            payload.put("duration", dur);
            payload.put("exchange", "NSE");
            payload.put("ordertype", "MARKET");
            payload.put("transactionType", "B");
            payload.put("variety", "NORMAL");

            given()
                    .headers(getAuthHeaders())
                    .contentType(ContentType.JSON)
                    .body(payload)
            .when()
                    .post("/order/v2/modifyOrder")
            .then()
                    .statusCode(200)
                    .body("status", equalTo(true));
        }

        for (String exch : exchanges) {
            Map<String, Object> payload = buildMinimalValidPayload();
            payload.put("exchange", exch);
            payload.put("duration", "DAY");
            payload.put("ordertype", "MARKET");
            payload.put("transactionType", "B");
            payload.put("variety", "NORMAL");

            given()
                    .headers(getAuthHeaders())
                    .contentType(ContentType.JSON)
                    .body(payload)
            .when()
                    .post("/order/v2/modifyOrder")
            .then()
                    .statusCode(200)
                    .body("status", equalTo(true));
        }

        for (String ot : orderTypes) {
            Map<String, Object> payload = buildMinimalValidPayload();
            payload.put("ordertype", ot);
            payload.put("exchange", "NSE");
            payload.put("duration", "DAY");
            payload.put("transactionType", "B");
            payload.put("variety", "NORMAL");

            given()
                    .headers(getAuthHeaders())
                    .contentType(ContentType.JSON)
                    .body(payload)
            .when()
                    .post("/order/v2/modifyOrder")
            .then()
                    .statusCode(200)
                    .body("status", equalTo(true));
        }

        for (String tt : transactionTypes) {
            Map<String, Object> payload = buildMinimalValidPayload();
            payload.put("transactionType", tt);
            payload.put("exchange", "NSE");
            payload.put("duration", "DAY");
            payload.put("ordertype", "MARKET");
            payload.put("variety", "NORMAL");

            given()
                    .headers(getAuthHeaders())
                    .contentType(ContentType.JSON)
                    .body(payload)
            .when()
                    .post("/order/v2/modifyOrder")
            .then()
                    .statusCode(200)
                    .body("status", equalTo(true));
        }

        for (String var : varieties) {
            Map<String, Object> payload = buildMinimalValidPayload();
            payload.put("variety", var);
            payload.put("exchange", "NSE");
            payload.put("duration", "DAY");
            payload.put("ordertype", "MARKET");
            payload.put("transactionType", "B");

            given()
                    .headers(getAuthHeaders())
                    .contentType(ContentType.JSON)
                    .body(payload)
            .when()
                    .post("/order/v2/modifyOrder")
            .then()
                    .statusCode(200)
                    .body("status", equalTo(true));
        }
    }
}

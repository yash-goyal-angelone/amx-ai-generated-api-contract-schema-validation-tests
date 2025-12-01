package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

public class Post_AdminBatchV2Placeorder_Test {

    private static String adminToken;
    private static final String BASE_URI = "https://api.angelone.in";
    private static final String ENDPOINT = "/admin/batch/v2/placeOrder";

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = BASE_URI;

        // TODO: Generate S2S admin token
        // s2sTokenGenerator tokenGen = new s2sTokenGenerator();
        // adminToken = tokenGen.generateToken1("YOUR_CLIENT_ID");

        // OR: Use environment variable for quick testing
        adminToken = System.getProperty("ADMIN_TOKEN", "YOUR_TOKEN_HERE");
    }

    /**
     * Helper to build a full valid order payload.
     */
    private Map<String, Object> buildFullValidPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "test-" + System.currentTimeMillis());
        payload.put("isAsync", false);
        payload.put("isCustomSorted", false);

        List<Map<String, Object>> orders = new ArrayList<>();

        Map<String, Object> order = new LinkedHashMap<>();
        order.put("exchange", "NSE");
        order.put("tradingsymbol", "INFY-EQ");
        order.put("symboltoken", "1594");
        order.put("transactiontype", "BUY");
        order.put("ordertype", "LIMIT");
        order.put("producttype", "INTRADAY");
        order.put("variety", "NORMAL");
        order.put("duration", "DAY");
        order.put("quantity", "5");
        order.put("price", "1800.00");
        order.put("triggerprice", "1750.00");
        order.put("disclosedquantity", "0");
        order.put("ordertag", "test-order");
        order.put("guiOrdId", "gui-" + System.currentTimeMillis());

        // Optional nested objects
        Map<String, Object> priceFeedData = new LinkedHashMap<>();
        priceFeedData.put("ltp", "1795.00");
        priceFeedData.put("highCircuitPrice", "2000.00");
        priceFeedData.put("lowCircuitPrice", "1500.00");
        order.put("priceFeedData", priceFeedData);

        Map<String, Object> trailInfo = new LinkedHashMap<>();
        trailInfo.put("value", "10");
        trailInfo.put("ltp", "1795.00");
        trailInfo.put("maxTrailCount", "5");
        trailInfo.put("trailCeilingValue", "1900.00");
        order.put("trailInfo", trailInfo);

        orders.add(order);
        payload.put("orders", orders);
        return payload;
    }

    /**
     * Helper to build a minimal valid order payload (only required fields).
     */
    private Map<String, Object> buildMinimalValidPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "test-" + System.currentTimeMillis());
        payload.put("isAsync", false);
        payload.put("isCustomSorted", false);

        List<Map<String, Object>> orders = new ArrayList<>();

        Map<String, Object> order = new LinkedHashMap<>();
        order.put("exchange", "NSE");
        order.put("tradingsymbol", "SBIN-EQ");
        order.put("symboltoken", "3045");
        order.put("transactiontype", "SELL");
        order.put("ordertype", "MARKET");
        order.put("producttype", "DELIVERY");
        order.put("variety", "NORMAL");
        order.put("duration", "DAY");
        order.put("quantity", "1");
        // No price needed for MARKET order
        orders.add(order);
        payload.put("orders", orders);
        return payload;
    }

    /**
     * Helper to build payloads with different enum combinations.
     */
    private List<Map<String, Object>> buildEnumVariationsPayloads() {
        List<Map<String, Object>> payloads = new ArrayList<>();

        String[] exchanges = {"NSE", "BSE"};
        String[] orderTypes = {"MARKET", "LIMIT"};
        String[] transactionTypes = {"BUY", "SELL"};
        String[] productTypes = {"DELIVERY", "INTRADAY"};
        String[] varieties = {"NORMAL", "AMO"};
        String[] durations = {"DAY", "IOC"};

        for (String exchange : exchanges) {
            for (String orderType : orderTypes) {
                for (String transaction : transactionTypes) {
                    for (String product : productTypes) {
                        for (String variety : varieties) {
                            for (String duration : durations) {
                                Map<String, Object> payload = new LinkedHashMap<>();
                                payload.put("id", "enum-" + System.currentTimeMillis());
                                payload.put("isAsync", false);
                                payload.put("isCustomSorted", false);

                                List<Map<String, Object>> orders = new ArrayList<>();
                                Map<String, Object> order = new LinkedHashMap<>();
                                order.put("exchange", exchange);
                                order.put("tradingsymbol", "RELIANCE-EQ");
                                order.put("symboltoken", "2885");
                                order.put("transactiontype", transaction);
                                order.put("ordertype", orderType);
                                order.put("producttype", product);
                                order.put("variety", variety);
                                order.put("duration", duration);
                                order.put("quantity", "2");
                                if ("LIMIT".equals(orderType)) {
                                    order.put("price", "2000.00");
                                }
                                orders.add(order);
                                payload.put("orders", orders);
                                payloads.add(payload);
                            }
                        }
                    }
                }
            }
        }
        return payloads;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> requestBody = buildFullValidPayload();

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", "C123456")
                .header("X-Gm-Id", "GM001")
                .body(requestBody)
        .when()
                .post(ENDPOINT)
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                // Top level fields
                .body("id", notNullValue())
                .body("message", notNullValue())
                .body("errorCode", anyOf(nullValue(), notNullValue()))
                // Data array validation
                .body("data", notNullValue())
                .body("data.size()", greaterThanOrEqualTo(1))
                .body("data[0].orderid", notNullValue())
                .body("data[0].guiOrdId", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)))
                .body("data[0].errorCode", anyOf(nullValue(), notNullValue()))
                .body("data[0].message", notNullValue())
                .body("data[0].script", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, Object> requestBody = buildMinimalValidPayload();

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", "TEST001")
                .header("X-Gm-Id", "GM002")
                .body(requestBody)
        .when()
                .post(ENDPOINT)
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("id", notNullValue())
                .body("data", notNullValue())
                .body("data[0].orderid", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        List<Map<String, Object>> payloads = buildEnumVariationsPayloads();

        for (Map<String, Object> requestBody : payloads) {
            given()
                    .contentType(ContentType.JSON)
                    .header("Authorization", "Bearer " + adminToken)
                    .header("X-Client-Id", "ENUM001")
                    .header("X-Gm-Id", "GM003")
                    .body(requestBody)
            .when()
                    .post(ENDPOINT)
            .then()
                    .assertThat()
                    .statusCode(anyOf(is(200), is(206)))
                    .contentType(ContentType.JSON)
                    .body("id", notNullValue())
                    .body("data[0].orderid", notNullValue())
                    .body("data[0].status", anyOf(is(true), is(false)));
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        // Build a payload with an invalid price format (non-numeric string)
        Map<String, Object> requestBody = buildFullValidPayload();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> orders = (List<Map<String, Object>>) requestBody.get("orders");
        orders.get(0).put("price", "invalid-price");

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", "C123456")
                .header("X-Gm-Id", "GM004")
                .body(requestBody)
        .when()
                .post(ENDPOINT)
        .then()
                .assertThat()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("errorCode", notNullValue())
                .body("message", notNullValue())
                .body("data", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        Map<String, Object> requestBody = buildFullValidPayload();

        given()
                .contentType(ContentType.JSON)
                // Intentionally omit Authorization header or use invalid token
                .header("Authorization", "Bearer INVALID_TOKEN")
                .header("X-Client-Id", "C123456")
                .header("X-Gm-Id", "GM005")
                .body(requestBody)
        .when()
                .post(ENDPOINT)
        .then()
                .assertThat()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("errorCode", notNullValue())
                .body("message", notNullValue());
    }
}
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
    private static final String BASE_PATH = "/admin/batch/v2/margin";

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
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();

        // Example position 1 - INFY
        Map<String, Object> pos1 = new HashMap<>();
        pos1.put("exchange", "NSE");
        pos1.put("price", 1500);
        pos1.put("productType", "DELIVERY");
        pos1.put("qty", 5);
        pos1.put("token", "1594"); // INFY-EQ
        pos1.put("tradeType", "SELL");
        positions.add(pos1);

        // Example position 2 - SBIN
        Map<String, Object> pos2 = new HashMap<>();
        pos2.put("exchange", "NSE");
        pos2.put("price", 1800);
        pos2.put("productType", "INTRADAY");
        pos2.put("qty", 3);
        pos2.put("token", "3045"); // SBIN-EQ
        pos2.put("tradeType", "BUY");
        positions.add(pos2);

        payload.put("positions", positions);
        return payload;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();

        Map<String, Object> pos = new HashMap<>();
        pos.put("exchange", "NSE");
        pos.put("price", 2000);
        pos.put("productType", "DELIVERY");
        pos.put("qty", 1);
        pos.put("token", "2885"); // RELIANCE-EQ
        pos.put("tradeType", "BUY");
        positions.add(pos);

        payload.put("positions", positions);
        return payload;
    }

    private Map<String, Object> buildPayloadMissingToken() {
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();

        Map<String, Object> pos = new HashMap<>();
        pos.put("exchange", "NSE");
        pos.put("price", 1500);
        pos.put("productType", "DELIVERY");
        pos.put("qty", 2);
        // token omitted intentionally
        pos.put("tradeType", "SELL");
        positions.add(pos);

        payload.put("positions", positions);
        return payload;
    }

    private void addCommonHeaders(io.restassured.specification.RequestSpecification reqSpec) {
        reqSpec.header("X-Client-Id", "C123456")
               .header("X-GM-Id", "GM001")
               .header("X-UserType", "ADMIN")
               .header("X-SourceID", "SYSTEM")
               .header("X-ClientLocalIP", "10.0.0.1")
               .header("X-ClientPublicIP", "203.0.113.5")
               .header("X-MACAddress", "00-14-22-01-23-45")
               .header("X-Request-Id", UUID.randomUUID().toString())
               .header("X-SystemInfo", "Linux")
               .header("X-Location", "IN")
               .header("X-AppID", "ADMIN_APP")
               .header("Authorization", "Bearer " + adminToken);
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        given()
                .contentType(ContentType.JSON)
                .body(buildValidPayload())
                .when()
                .request("POST", BASE_PATH)
                .then()
                .statusCode(200)
                .body("status", is(true))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data", notNullValue())
                .body("data.marginComponents", notNullValue())
                .body("data.marginComponents.deliveryMargin", instanceOf(Number.class))
                .body("data.marginComponents.exposureMargin", instanceOf(Number.class))
                .body("data.marginComponents.marginBenefit", instanceOf(Number.class))
                .body("data.marginComponents.netPremium", instanceOf(Number.class))
                .body("data.marginComponents.nonNFOMargin", instanceOf(Number.class))
                .body("data.marginComponents.spanMargin", instanceOf(Number.class))
                .body("data.marginBreakup", notNullValue())
                .body("data.marginBreakup.size()", greaterThanOrEqualTo(1))
                .body("data.marginBreakup[0].exchange", notNullValue())
                .body("data.marginBreakup[0].productType", notNullValue())
                .body("data.marginBreakup[0].totalMarginRequired", instanceOf(Number.class))
                .body("data.optionsBuy", notNullValue())
                .body("data.totalMarginRequired", instanceOf(Number.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        given()
                .contentType(ContentType.JSON)
                .body(buildMinimalPayload())
                .when()
                .request("POST", BASE_PATH)
                .then()
                .statusCode(200)
                .body("status", is(true))
                .body("data.marginComponents", notNullValue())
                .body("data.totalMarginRequired", instanceOf(Number.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        String[] tradeTypes = {"BUY", "SELL"};
        String[] productTypes = {"DELIVERY", "INTRADAY", "MARGIN"};

        for (String trade : tradeTypes) {
            for (String product : productTypes) {
                Map<String, Object> payload = new HashMap<>();
                List<Map<String, Object>> positions = new ArrayList<>();
                Map<String, Object> pos = new HashMap<>();
                pos.put("exchange", "NSE");
                pos.put("price", 1550);
                pos.put("productType", product);
                pos.put("qty", 2);
                pos.put("token", "1594");
                pos.put("tradeType", trade);
                positions.add(pos);
                payload.put("positions", positions);

                given()
                        .contentType(ContentType.JSON)
                        .body(payload)
                        .when()
                        .request("POST", BASE_PATH)
                        .then()
                        .statusCode(200)
                        .body("status", is(true))
                        .body("data.totalMarginRequired", instanceOf(Number.class));
            }
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        given()
                .contentType(ContentType.JSON)
                .body(buildPayloadMissingToken())
                .when()
                .request("POST", BASE_PATH)
                .then()
                .statusCode(400)
                .body("status", is(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data", nullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        // Use an invalid token
        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer INVALID_TOKEN")
                .header("X-Client-Id", "C123456")
                .header("X-GM-Id", "GM001")
                .body(buildValidPayload())
                .when()
                .request("POST", BASE_PATH)
                .then()
                .statusCode(403)
                .body("status", is(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data", nullValue());
    }
}
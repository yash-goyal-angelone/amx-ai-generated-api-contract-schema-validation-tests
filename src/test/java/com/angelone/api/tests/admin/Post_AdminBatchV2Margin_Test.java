package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminBatchV2Margin_Test {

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

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();

        // Example position for INFY
        Map<String, Object> pos1 = new HashMap<>();
        pos1.put("exchange", "NSE");
        pos1.put("price", 1500.00);
        pos1.put("productType", "DELIVERY");
        pos1.put("qty", 5);
        pos1.put("token", "1594"); // INFY-EQ token
        pos1.put("tradeType", "SELL");
        positions.add(pos1);

        // Example position for SBIN
        Map<String, Object> pos2 = new HashMap<>();
        pos2.put("exchange", "NSE");
        pos2.put("price", 1800.00);
        pos2.put("productType", "INTRADAY");
        pos2.put("qty", 3);
        pos2.put("token", "3045"); // SBIN-EQ token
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
        pos.put("price", 2000.00);
        pos.put("productType", "DELIVERY");
        pos.put("qty", 1);
        pos.put("token", "2885"); // RELIANCE-EQ token
        pos.put("tradeType", "BUY");
        positions.add(pos);

        payload.put("positions", positions);
        return payload;
    }

    private Map<String, Object> buildPayloadWithEnumValues(String tradeType, String productType) {
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();

        Map<String, Object> pos = new HashMap<>();
        pos.put("exchange", "NSE");
        pos.put("price", 1550.00);
        pos.put("productType", productType);
        pos.put("qty", 2);
        pos.put("token", "1594");
        pos.put("tradeType", tradeType);
        positions.add(pos);

        payload.put("positions", positions);
        return payload;
    }

    private Map<String, Object> buildInvalidPayloadMissingToken() {
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();

        Map<String, Object> pos = new HashMap<>();
        pos.put("exchange", "NSE");
        pos.put("price", 1500.00);
        pos.put("productType", "DELIVERY");
        pos.put("qty", 5);
        // token omitted intentionally
        pos.put("tradeType", "SELL");
        positions.add(pos);

        payload.put("positions", positions);
        return payload;
    }

    private void addCommonHeaders(RequestSpecification requestSpec) {
        requestSpec
                .header("X-Client-Id", "C123456")
                .header("X-GM-Id", "GM001")
                .header("X-UserType", "ADMIN")
                .header("X-SourceID", "TEST_SUITE")
                .header("X-ClientLocalIP", "127.0.0.1")
                .header("X-ClientPublicIP", "127.0.0.1")
                .header("X-MACAddress", "00-14-22-01-23-45")
                .header("X-Request-Id", UUID.randomUUID().toString())
                .header("X-SystemInfo", "Java-Test")
                .header("X-Location", "IN")
                .header("X-AppID", "ADMIN_APP")
                .header("Authorization", "Bearer " + adminToken);
    }

    private RequestSpecification getRequestSpec() {
        RequestSpecification spec = RestAssured.given();
        addCommonHeaders(spec);
        return spec;
    }

    private RequestSpecification getRequestSpecWithoutAuth() {
        RequestSpecification spec = RestAssured.given();
        spec
                .header("X-Client-Id", "C123456")
                .header("X-GM-Id", "GM001")
                .header("X-UserType", "ADMIN")
                .header("X-SourceID", "TEST_SUITE")
                .header("X-ClientLocalIP", "127.0.0.1")
                .header("X-ClientPublicIP", "127.0.0.1")
                .header("X-MACAddress", "00-14-22-01-23-45")
                .header("X-Request-Id", UUID.randomUUID().toString())
                .header("X-SystemInfo", "Java-Test")
                .header("X-Location", "IN")
                .header("X-AppID", "ADMIN_APP");
        return spec;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        given()
                .spec(getRequestSpec())
                .contentType(ContentType.JSON)
                .body(buildValidPayload())
                .when()
                .post("/admin/batch/v2/margin")
                .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data", notNullValue())
                .body("data.marginComponents", notNullValue())
                .body("data.marginComponents.deliveryMargin", instanceOf(Number.class))
                .body("data.marginComponents.exposureMargin", instanceOf(Number.class))
                .body("data.marginComponents.spanMargin", instanceOf(Number.class))
                .body("data.totalMarginRequired", instanceOf(Number.class))
                .body("data.marginBreakup", notNullValue())
                .body("data.marginBreakup.size()", greaterThanOrEqualTo(1))
                .body("data.marginBreakup[0].exchange", instanceOf(String.class))
                .body("data.marginBreakup[0].totalMarginRequired", instanceOf(Number.class))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        given()
                .spec(getRequestSpec())
                .contentType(ContentType.JSON)
                .body(buildMinimalPayload())
                .when()
                .post("/admin/batch/v2/margin")
                .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data.marginComponents", notNullValue())
                .body("data.totalMarginRequired", instanceOf(Number.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        // Test BUY/SELL and DELIVERY/INTRADAY combos
        String[][] combos = {
                {"BUY", "DELIVERY"},
                {"SELL", "INTRADAY"},
                {"BUY", "MARGIN"},
                {"SELL", "DELIVERY"}
        };

        for (String[] combo : combos) {
            Map<String, Object> payload = buildPayloadWithEnumValues(combo[0], combo[1]);

            given()
                    .spec(getRequestSpec())
                    .contentType(ContentType.JSON)
                    .body(payload)
                    .when()
                    .post("/admin/batch/v2/margin")
                    .then()
                    .assertThat()
                    .statusCode(200)
                    .body("status", equalTo(true))
                    .body("data.totalMarginRequired", instanceOf(Number.class));
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        given()
                .spec(getRequestSpec())
                .contentType(ContentType.JSON)
                .body(buildInvalidPayloadMissingToken())
                .when()
                .post("/admin/batch/v2/margin")
                .then()
                .assertThat()
                .statusCode(400)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        // Omit Authorization header to simulate unauthorized access
        given()
                .spec(getRequestSpecWithoutAuth())
                .contentType(ContentType.JSON)
                .body(buildValidPayload())
                .when()
                .post("/admin/batch/v2/margin")
                .then()
                .assertThat()
                .statusCode(403)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }
}
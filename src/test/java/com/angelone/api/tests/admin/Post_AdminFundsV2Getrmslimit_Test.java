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

public class Post_AdminFundsV2Getrmslimit_Test {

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

    private Map<String, Object> buildPayload(String exchange, String product, String segment) {
        Map<String, Object> payload = new HashMap<>();
        if (exchange != null) payload.put("exchange", exchange);
        if (product != null) payload.put("product", product);
        if (segment != null) payload.put("segment", segment);
        return payload;
    }

    private void addCommonHeaders(io.restassured.specification.RequestSpecification spec) {
        spec.header("X-Client-Id", "C123456")
            .header("X-Gm-Id", "GM001")
            .header("X-UserType", "ADMIN")
            .header("X-SourceID", "SYSTEM")
            .header("X-ClientLocalIP", "10.0.0.1")
            .header("X-ClientPublicIP", "203.0.113.5")
            .header("X-MACAddress", "00-14-22-01-23-45")
            .header("X-Request-Id", "req-" + System.currentTimeMillis())
            .header("X-SystemInfo", "Linux")
            .header("X-Location", "IN")
            .header("X-AppID", "ADMIN_APP")
            .header("Authorization", "Bearer " + adminToken);
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> payload = buildPayload("NSE", "DELIVERY", "EQUITY");

        given()
            .contentType(ContentType.JSON)
            .body(payload)
            .when()
            .request("POST", "/admin/funds/v2/getRMSLimit")
            .then()
            .statusCode(200)
            .body("status", equalTo(true))
            .body("data", notNullValue())
            .body("data.DCdsSpreadBenefit", notNullValue())
            .body("data.DCdsSpreadBenefit", instanceOf(Number.class))
            .body("data.cashDeposit", notNullValue())
            .body("data.cashDeposit", instanceOf(Number.class))
            .body("errorcode", notNullValue())
            .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        // Assuming only 'exchange' is mandatory for a minimal valid request
        Map<String, Object> payload = buildPayload("BSE", null, null);

        given()
            .contentType(ContentType.JSON)
            .body(payload)
            .when()
            .request("POST", "/admin/funds/v2/getRMSLimit")
            .then()
            .statusCode(200)
            .body("status", equalTo(true))
            .body("data", notNullValue())
            .body("data.fundsAvailable", notNullValue())
            .body("data.fundsAvailable", instanceOf(Number.class));
    }

    @DataProvider(name = "validEnumCombinations")
    public Object[][] validEnumCombinations() {
        return new Object[][]{
                {"NSE", "DELIVERY", "EQUITY"},
                {"NSE", "MARGIN", "EQUITY"},
                {"BSE", "DELIVERY", "EQUITY"},
                {"NFO", "INTRADAY", "FO"},
                {"MCX", "MARGIN", "COMMODITY"}
        };
    }

    @Test(groups = {"admin", "smoke"}, dataProvider = "validEnumCombinations")
    public void testEnumValidation(String exchange, String product, String segment) {
        Map<String, Object> payload = buildPayload(exchange, product, segment);

        given()
            .contentType(ContentType.JSON)
            .body(payload)
            .when()
            .request("POST", "/admin/funds/v2/getRMSLimit")
            .then()
            .statusCode(200)
            .body("status", equalTo(true))
            .body("data", notNullValue())
            .body("data.fundsForTrading", notNullValue())
            .body("data.fundsForTrading", instanceOf(Number.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        // Invalid payload: exchange as number, missing required header X-Client-Id
        Map<String, Object> payload = new HashMap<>();
        payload.put("exchange", 12345); // should be string
        payload.put("product", "DELIVERY");
        payload.put("segment", "EQUITY");

        io.restassured.specification.RequestSpecification spec = given()
                .contentType(ContentType.JSON)
                .body(payload);

        // Intentionally omit X-Client-Id header
        spec.header("X-Gm-Id", "GM001")
            .header("Authorization", "Bearer " + adminToken);

        spec.when()
            .request("POST", "/admin/funds/v2/getRMSLimit")
            .then()
            .statusCode(400)
            .body("status", equalTo(false))
            .body("errorcode", notNullValue())
            .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        Map<String, Object> payload = buildPayload("NSE", "DELIVERY", "EQUITY");

        given()
            .contentType(ContentType.JSON)
            .header("X-Client-Id", "C123456")
            .header("X-Gm-Id", "GM001")
            .header("Authorization", "Bearer INVALID_TOKEN")
            .body(payload)
            .when()
            .request("POST", "/admin/funds/v2/getRMSLimit")
            .then()
            .statusCode(403)
            .body("status", equalTo(false))
            .body("errorcode", notNullValue())
            .body("message", notNullValue());
    }
}
package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminFundsV2Getrmslimit_Test {

    private static String adminToken;
    private static final String BASE_PATH = "/admin/funds/v2/getRMSLimit";

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";

        // TODO: Generate S2S admin token
        // s2sTokenGenerator tokenGen = new s2sTokenGenerator();
        // adminToken = tokenGen.generateToken1("YOUR_CLIENT_ID");

        // OR: Use environment variable for quick testing
        adminToken = System.getProperty("ADMIN_TOKEN", "YOUR_TOKEN_HERE");
    }

    private Map<String, String> getDefaultHeaders(String token) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", ContentType.JSON.toString());
        headers.put("Accept", ContentType.JSON.toString());
        headers.put("Authorization", "Bearer " + token);
        // Required custom headers
        headers.put("X-Client-Id", "C123456");
        headers.put("X-Gm-Id", "GM001");
        // Optional realistic headers
        headers.put("X-UserType", "ADMIN");
        headers.put("X-SourceID", "WEB");
        headers.put("X-ClientLocalIP", "10.0.0.1");
        headers.put("X-ClientPublicIP", "203.0.113.5");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", UUID.randomUUID().toString());
        headers.put("X-SystemInfo", "Linux;Java11");
        headers.put("X-Location", "Bangalore");
        headers.put("X-AppID", "ADMIN_APP");
        return headers;
    }

    private Map<String, Object> buildPayload(String exchange, String product, String segment) {
        Map<String, Object> payload = new LinkedHashMap<>();
        if (exchange != null) payload.put("exchange", exchange);
        if (product != null) payload.put("product", product);
        if (segment != null) payload.put("segment", segment);
        return payload;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> requestBody = buildPayload("NSE", "DELIVERY", "EQUITY");

        given()
                .headers(getDefaultHeaders(adminToken))
                .body(requestBody)
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", equalTo(true))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", notNullValue())
                .body("data.cashDeposit", instanceOf(Number.class))
                .body("data.fundsAvailable", instanceOf(Number.class))
                .body("data.fundsForTrading", instanceOf(Number.class))
                .body("data.totalUtilization", instanceOf(Number.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, Object> requestBody = buildPayload("BSE", null, null);

        given()
                .headers(getDefaultHeaders(adminToken))
                .body(requestBody)
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", equalTo(true))
                .body("data", notNullValue())
                .body("data.fundsAvailable", instanceOf(Number.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        List<String> exchanges = Arrays.asList("NSE", "BSE", "NFO", "MCX");
        List<String> products = Arrays.asList("DELIVERY", "INTRADAY", "MARGIN");
        List<String> segments = Arrays.asList("EQUITY", "nse_cm", "bse_cm", "nfo_fo", "mcx_fo");

        for (String ex : exchanges) {
            for (String pr : products) {
                for (String seg : segments) {
                    Map<String, Object> requestBody = buildPayload(ex, pr, seg);

                    given()
                            .headers(getDefaultHeaders(adminToken))
                            .body(requestBody)
                    .when()
                            .post(BASE_PATH)
                    .then()
                            .assertThat()
                            .statusCode(200)
                            .contentType(ContentType.JSON)
                            .body("status", equalTo(true));
                }
            }
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        Map<String, Object> malformedPayload = new HashMap<>();
        malformedPayload.put("exchange", 12345);
        malformedPayload.put("product", "DELIVERY");
        malformedPayload.put("segment", "EQUITY");

        Map<String, String> headers = getDefaultHeaders(adminToken);
        headers.remove("X-Client-Id");

        given()
                .headers(headers)
                .body(malformedPayload)
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("status", equalTo(false))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", nullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        String invalidToken = "INVALID_TOKEN";

        Map<String, Object> requestBody = buildPayload("NSE", "DELIVERY", "EQUITY");

        given()
                .headers(getDefaultHeaders(invalidToken))
                .body(requestBody)
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("status", equalTo(false))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", nullValue());
    }
}

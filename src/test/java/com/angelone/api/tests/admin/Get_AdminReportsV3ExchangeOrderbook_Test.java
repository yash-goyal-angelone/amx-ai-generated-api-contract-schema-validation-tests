package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Get_AdminReportsV3ExchangeOrderbook_Test {

    private static String adminToken;
    private static final String BASE_PATH = "/admin/reports/v3/exchange/orderbook";

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";

        // TODO: Generate S2S admin token
        // s2sTokenGenerator tokenGen = new s2sTokenGenerator();
        // adminToken = tokenGen.generateToken1("YOUR_CLIENT_ID");

        // OR: Use environment variable for quick testing
        adminToken = System.getProperty("ADMIN_TOKEN", "YOUR_TOKEN_HERE");
    }

    private Map<String, String> buildHeaders(boolean includeOptional) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + adminToken);
        headers.put("X-Gm-Id", "GM12345");               // required
        headers.put("X-Client-Id", "C123456");           // required
        if (includeOptional) {
            headers.put("X-UserType", "ADMIN");          // optional example
            headers.put("X-Request-Id", "req-" + System.currentTimeMillis()); // optional
        }
        return headers;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        given()
                .headers(buildHeaders(true))
                .accept(ContentType.JSON)
        .when()
                .get(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(200)
                .contentType(ContentType.JSON)
                // top‑level fields
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", notNullValue())
                // data array structure
                .body("data", instanceOf(java.util.List.class))
                .body("data.size()", greaterThanOrEqualTo(0))
                // first element structure (if present)
                .body("data[0].amxexchangeOrderBookMultiResponse", notNullValue())
                .body("data[0].amxexchangeOrderBookMultiResponse", instanceOf(java.util.List.class))
                .body("data[0].amxexchangeOrderBookMultiResponse.size()", greaterThanOrEqualTo(0))
                // first orderbook entry fields (if present)
                .body("data[0].amxexchangeOrderBookMultiResponse[0].guiOrdId", notNullValue())
                .body("data[0].amxexchangeOrderBookMultiResponse[0].guiOrdId", instanceOf(String.class))
                .body("data[0].amxexchangeOrderBookMultiResponse[0].guiOrgOrdId", notNullValue())
                .body("data[0].amxexchangeOrderBookMultiResponse[0].nestOrdNum", notNullValue())
                .body("data[0].amxexchangeOrderBookMultiResponse[0].nestUpdateTime", notNullValue())
                .body("data[0].amxexchangeOrderBookMultiResponse[0].nestUpdateTimeEpochMicros", notNullValue())
                .body("data[0].amxexchangeOrderBookMultiResponse[0].ordStatus", notNullValue())
                .body("data[0].amxexchangeOrderBookMultiResponse[0].rejectionBy", notNullValue())
                .body("data[0].amxexchangeOrderBookMultiResponse[0].status", notNullValue())
                .body("data[0].amxexchangeOrderBookMultiResponse[0].text", notNullValue())
                .body("data[0].amxexchangeOrderBookMultiResponse[0].userId", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredHeadersOnly() {
        given()
                .headers(buildHeaders(false))
                .accept(ContentType.JSON)
        .when()
                .get(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", anyOf(is(true), is(false)))
                .body("data", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidationInResponse() {
        // This test simply verifies that the boolean 'status' field respects the defined enum (true/false)
        given()
                .headers(buildHeaders(true))
                .accept(ContentType.JSON)
        .when()
                .get(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400_MissingRequiredHeader() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + adminToken);
        // Intentionally omit X-Gm-Id (required) and X-Client-Id
        headers.put("X-UserType", "ADMIN");

        given()
                .headers(headers)
                .accept(ContentType.JSON)
        .when()
                .get(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("status", is(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data", nullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403_Unauthorized() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer INVALID_TOKEN");
        headers.put("X-Gm-Id", "GM12345");
        headers.put("X-Client-Id", "C123456");

        given()
                .headers(headers)
                .accept(ContentType.JSON)
        .when()
                .get(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("status", is(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data", nullValue());
    }
}
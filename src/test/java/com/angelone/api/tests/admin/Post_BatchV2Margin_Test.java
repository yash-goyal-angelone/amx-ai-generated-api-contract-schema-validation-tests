import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_BatchV2Margin_Test {

    private static String accessToken;

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";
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
        loginPayload.put("requestID", "S60192979"); // TODO: externalise to config
        loginPayload.put("passOrPIN", "2475");      // TODO: externalise to config

        Response loginResponse = given()
                .baseUri("https://login-service-uat.angelone.in")
                .header("Authorization", "Bearer " + initialToken)
                .header("X-SourceID", "5")
                .header("X-UserType", "1")
                .header("X-ClientLocalIP", "172.29.24.126")
                .header("X-ClientPublicIP", "172.29.24.126")
                .header("X-MACAddress", "0")
                .header("X-SystemInfo", "")
                .header("X-Location", "")
                .header("X-AppID", "")
                .header("X-ProductVersion", "")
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

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();

        Map<String, Object> pos1 = new HashMap<>();
        pos1.put("exchange", "NSE");
        pos1.put("price", 1500.50);
        pos1.put("productType", "DELIVERY");
        pos1.put("qty", 5);
        pos1.put("token", "3148"); // example token for INFY
        pos1.put("tradeType", "SELL");
        positions.add(pos1);

        Map<String, Object> pos2 = new HashMap<>();
        pos2.put("exchange", "NSE");
        pos2.put("price", 1800.75);
        pos2.put("productType", "INTRADAY");
        pos2.put("qty", 2);
        pos2.put("token", "3158"); // example token for SBIN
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
        pos.put("price", 1200.00);
        pos.put("productType", "DELIVERY");
        pos.put("qty", 1);
        pos.put("token", "3148");
        pos.put("tradeType", "BUY");
        positions.add(pos);

        payload.put("positions", positions);
        return payload;
    }

    private Map<String, String> commonHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + accessToken);
        headers.put("X-GM-ID", "test-" + System.currentTimeMillis());
        headers.put("X-UserType", "1");
        headers.put("X-SourceID", "5");
        headers.put("X-ClientLocalIP", "172.29.24.126");
        headers.put("X-ClientPublicIP", "172.29.24.126");
        headers.put("X-MACAddress", "0");
        headers.put("X-OperatingSystem", "Ubuntu");
        headers.put("Content-Type", ContentType.JSON.toString());
        return headers;
    }

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        given()
                .headers(commonHeaders())
                .body(buildValidPayload())
                .when()
                .post("/batch/v2/margin")
                .then()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("errorcode", equalTo("SUCCESS"))
                .body("message", equalTo("SUCCESS"))
                .body("data", notNullValue())
                .body("data.marginBreakup", notNullValue())
                .body("data.marginBreakup", instanceOf(List.class))
                .body("data.marginComponents", notNullValue())
                .body("data.marginComponents.deliveryMargin", notNullValue())
                .body("data.marginComponents.exposureMargin", notNullValue())
                .body("data.marginComponents.marginBenefit", notNullValue())
                .body("data.marginComponents.netPremium", notNullValue())
                .body("data.marginComponents.nonNFOMargin", notNullValue())
                .body("data.marginComponents.spanMargin", notNullValue())
                .body("data.totalMarginRequired", notNullValue())
                .body("data.totalMarginRequired", instanceOf(Number.class));
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        given()
                .headers(commonHeaders())
                .body(buildMinimalPayload())
                .when()
                .post("/batch/v2/margin")
                .then()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data.totalMarginRequired", notNullValue())
                .body("data.marginComponents", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testEnumValidation() {
        List<String> tradeTypes = Arrays.asList("BUY", "SELL");
        for (String tt : tradeTypes) {
            Map<String, Object> payload = buildMinimalPayload();
            List<Map<String, Object>> positions = (List<Map<String, Object>>) payload.get("positions");
            positions.get(0).put("tradeType", tt);

            given()
                    .headers(commonHeaders())
                    .body(payload)
                    .when()
                    .post("/batch/v2/margin")
                    .then()
                    .statusCode(200)
                    .body("status", equalTo(true))
                    .body("data.totalMarginRequired", notNullValue());
        }
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        // Payload missing required field 'price'
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();
        Map<String, Object> pos = new HashMap<>();
        pos.put("exchange", "NSE");
        // pos.put("price", 1500); // intentionally omitted
        pos.put("productType", "DELIVERY");
        pos.put("qty", 1);
        pos.put("token", "3148");
        pos.put("tradeType", "BUY");
        positions.add(pos);
        payload.put("positions", positions);

        given()
                .headers(commonHeaders())
                .body(payload)
                .when()
                .post("/batch/v2/margin")
                .then()
                .statusCode(400)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse403() {
        Map<String, String> badHeaders = new HashMap<>(commonHeaders());
        badHeaders.put("Authorization", "Bearer invalid-token");

        given()
                .headers(badHeaders)
                .body(buildValidPayload())
                .when()
                .post("/batch/v2/margin")
                .then()
                .statusCode(403)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }
}
package com.travelbuddy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "app.db.path=target/test-tourist-guide.db",
        "app.admin.password=test-admin-password-for-tests",
        "app.jwt.secret=test-only-jwt-secret-for-tests-0123456789abcdef"
})
@AutoConfigureMockMvc
class TravelBuddyApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void rootServesSpaIndex() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/index.html"));
    }

    @Test
    void healthEndpointWorks() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.framework").value("Spring Boot"));

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void attractionsSeededAndAccessible() throws Exception {
        mockMvc.perform(get("/api/attractions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))));
    }

    @Test
    void chatMatchesKnowledgeBaseForTajMahal() throws Exception {
        mockMvc.perform(post("/api/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"message\":\"Tell me about Taj Mahal\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.response", containsString("Taj Mahal")))
                .andExpect(jsonPath("$.suggestions", hasSize(greaterThan(0))));
    }

    @Test
    void chatHandlesBroadTouristQueriesAndContextFollowUp() throws Exception {
        mockMvc.perform(post("/api/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"message\":\"Tell me about Goa\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.topic").value("Goa"))
                .andExpect(jsonPath("$.response", containsString("Palolem")))
                .andExpect(jsonPath("$.suggestions", hasSize(greaterThan(0))));

        mockMvc.perform(post("/api/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"message\":\"What is the budget?\",\"activeTopic\":\"Goa\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.topic").value("Goa"))
                .andExpect(jsonPath("$.response", containsString("Goa Budget Estimate")));

        mockMvc.perform(post("/api/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"message\":\"India e-Visa and UPI tips\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.response", containsString("e-Visa")));
    }

    @Test
    void hotelsAndTicketsAccessible() throws Exception {
        mockMvc.perform(get("/api/hotels"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))));

        mockMvc.perform(get("/api/tickets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))));
    }

    @Test
    void ragSearchAndAgentToolsWork() throws Exception {
        mockMvc.perform(get("/api/rag/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalChunks", greaterThan(10)));

        mockMvc.perform(get("/api/rag/search").param("q", "beaches in goa"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))));

        mockMvc.perform(get("/api/agent/tools"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(5))));

        mockMvc.perform(post("/api/agent/tools/estimate_trip_budget")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"days\":4,\"travelers\":2,\"tier\":\"mid\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalInr").value(40000));
    }

    @Test
    void mcpJsonRpcServerWorks() throws Exception {
        mockMvc.perform(post("/mcp")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.serverInfo.name").value("travelbuddy-mcp-server"));

        mockMvc.perform(post("/mcp")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/call\",\"params\":{\"name\":\"get_tourist_sos\",\"arguments\":{}}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.isError").value(false))
                .andExpect(jsonPath("$.result.content[0].text", containsString("1363")));
    }

    @Test
    void jwtAuthRegisterAndVerifyWorks() throws Exception {
        String email = "jwt-test-" + System.nanoTime() + "@example.com";
        String body = "{\"name\":\"Test Traveler\",\"email\":\"" + email + "\",\"password\":\"secret123\"}";
        String responseJson = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        String token = com.jayway.jsonpath.JsonPath.read(responseJson, "$.token");
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.claims.email").value(email));

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer invalid.token.here"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminOverviewRequiresAdminRole() throws Exception {
        mockMvc.perform(get("/api/admin/overview"))
                .andExpect(status().isUnauthorized());

        String userBody = "{\"name\":\"Plain User\",\"email\":\"admin-test-" + System.nanoTime() + "@example.com\",\"password\":\"secret123\"}";
        String userJson = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(userBody))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String userToken = com.jayway.jsonpath.JsonPath.read(userJson, "$.token");
        mockMvc.perform(get("/api/admin/overview").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        String adminJson = mockMvc.perform(post("/api/auth/admin/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@travelbuddy.local\",\"password\":\"test-admin-password-for-tests\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("ADMIN"))
                .andReturn().getResponse().getContentAsString();
        String adminToken = com.jayway.jsonpath.JsonPath.read(adminJson, "$.token");
        mockMvc.perform(get("/api/admin/overview").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stats.users", greaterThan(0)))
                .andExpect(jsonPath("$.stats.attractions", greaterThan(0)))
                .andExpect(jsonPath("$.users", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$.recentHotelBookings").isArray())
                .andExpect(jsonPath("$.recentTicketBookings").isArray())
                .andExpect(jsonPath("$.recentReviews").isArray());
    }

    @Test
    void demoLoginReviewsPhotosAndCityHotelsAreSeeded() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"demo@travelbuddy.local\",\"password\":\"demo1234\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.name").value("Demo Traveler"))
                .andExpect(jsonPath("$.token").isNotEmpty());

        mockMvc.perform(get("/api/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(8))));

        mockMvc.perform(get("/api/attractions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].image_url", not(emptyOrNullString())));

        mockMvc.perform(get("/api/hotels"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].city", hasItems("Jaipur", "Goa", "Agra")));
    }

    @Test
    void sharedItineraryRoundTrip() throws Exception {
        String created = mockMvc.perform(post("/api/share")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"3-day Goa plan\",\"content\":\"Day 1: Baga Beach\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String id = com.jayway.jsonpath.JsonPath.read(created, "$.id");

        mockMvc.perform(get("/api/share/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("3-day Goa plan"))
                .andExpect(jsonPath("$.content").value("Day 1: Baga Beach"));

        mockMvc.perform(get("/api/share/doesnotexist"))
                .andExpect(status().isNotFound());
    }

    @Test
    void hotelBookingWithDatesAndCancelRestoresRooms() throws Exception {
        String hotelsJson = mockMvc.perform(get("/api/hotels"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        java.util.List<Integer> ids = com.jayway.jsonpath.JsonPath.read(hotelsJson, "$[*].hotel_id");
        java.util.List<Integer> rooms = com.jayway.jsonpath.JsonPath.read(hotelsJson, "$[*].available_rooms");
        int hotelId = ids.get(0);
        int roomsBefore = rooms.get(0);

        mockMvc.perform(post("/api/bookings/hotel")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":1,\"hotelId\":" + hotelId + ",\"checkIn\":\"2027-03-10\",\"checkOut\":\"2027-03-08\",\"guests\":2,\"rooms\":1}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/bookings/hotel")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":1,\"hotelId\":" + hotelId + ",\"checkIn\":\"2027-03-10\",\"checkOut\":\"2027-03-13\",\"guests\":3,\"rooms\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.nights").value(3));

        String bookingsJson = mockMvc.perform(get("/api/my-bookings").param("userId", "1"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Integer bookingId = com.jayway.jsonpath.JsonPath.read(bookingsJson, "$.hotelBookings[0].booking_id");

        mockMvc.perform(post("/api/bookings/cancel/hotel/" + bookingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        String afterJson = mockMvc.perform(get("/api/hotels"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        java.util.List<Integer> afterRooms = com.jayway.jsonpath.JsonPath.read(afterJson, "$[*].available_rooms");
        org.junit.jupiter.api.Assertions.assertEquals(roomsBefore, afterRooms.get(0));
    }

    @Test
    void swaggerApiDocsAvailable() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("TravelBuddy AI API"));

        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }
}

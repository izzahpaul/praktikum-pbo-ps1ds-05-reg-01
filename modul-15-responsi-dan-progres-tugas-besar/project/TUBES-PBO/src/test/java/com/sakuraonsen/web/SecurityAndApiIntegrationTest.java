package com.sakuraonsen.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.DayOfWeek;
import java.time.temporal.TemporalAdjusters;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityAndApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void unauthenticatedRequestsAreRejected() throws Exception {
        mockMvc.perform(get("/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));

        mockMvc.perform(get("/api/rooms"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/api/dashboard/today"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "rina", roles = "RECEPTIONIST")
    void allReceptionistPagesRenderTheirThymeleafTemplates() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Selamat malam")));
        mockMvc.perform(get("/dashboard")).andExpect(status().isOk());
        mockMvc.perform(get("/rooms"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("pricingSettingsForm")));
        mockMvc.perform(get("/guests")).andExpect(status().isOk());
        mockMvc.perform(get("/guests/1")).andExpect(status().isOk());
        mockMvc.perform(get("/bookings")).andExpect(status().isOk());
        mockMvc.perform(get("/bookings/new"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("discountPercent")));
        mockMvc.perform(get("/bookings/SO-SEED-1005")).andExpect(status().isOk());
        mockMvc.perform(get("/invoices/SO-SEED-1005")).andExpect(status().isOk());
        mockMvc.perform(get("/reports")).andExpect(status().isOk());
        mockMvc.perform(get("/reports").param("period", "DAILY").param("date", LocalDate.now().toString()))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "rina", roles = "RECEPTIONIST")
    void adminPricingSettingsUpdateRoomRatesAndWeekendQuotes() throws Exception {
        String originalSettings = """
                {
                  "standardBasePrice": 1500000,
                  "deluxeBasePrice": 2500000,
                  "suiteBasePrice": 5000000,
                  "weekendIncreasePercent": 20
                }
                """;
        try {
            mockMvc.perform(put("/api/pricing-settings")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "standardBasePrice": 1600000,
                                      "deluxeBasePrice": 2600000,
                                      "suiteBasePrice": 5100000,
                                      "weekendIncreasePercent": 25
                                    }
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.standardBasePrice").value(1600000))
                    .andExpect(jsonPath("$.weekendIncreasePercent").value(25));

            MvcResult roomsResult = mockMvc.perform(get("/api/rooms").param("type", "Standard"))
                    .andExpect(status().isOk())
                    .andReturn();
            Long roomId = objectMapper.readTree(roomsResult.getResponse().getContentAsString()).get(0)
                    .get("roomId").asLong();
            mockMvc.perform(get("/api/rooms").param("type", "Standard"))
                    .andExpect(jsonPath("$[0].basePrice").value(1600000));

            LocalDate saturday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.SATURDAY));
            mockMvc.perform(post("/api/quote")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "roomId": %d,
                                      "checkIn": "%s",
                                      "checkOut": "%s",
                                      "pricingStrategy": "REGULAR",
                                      "discountPercent": 0
                                    }
                                    """.formatted(roomId, saturday, saturday.plusDays(1))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.total").value(2000000));
        } finally {
            mockMvc.perform(put("/api/pricing-settings")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(originalSettings))
                    .andExpect(status().isOk());
        }
    }

    @Test
    void apiLoginSucceedsWithValidCredentialsAndRejectsInvalid() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"rina\",\"password\":\"sakura123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("rina"));

        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"rina\",\"password\":\"salah\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "rina", roles = "RECEPTIONIST")
    void fullWalkInFlowAndConflictDetectionAndReportsWorkEndToEnd() throws Exception {
        LocalDate checkIn = LocalDate.now();
        LocalDate checkOut = checkIn.plusDays(2);

        // 1. Cek ketersediaan kamar (harus tersedia, kamar 104 MAINTENANCE tidak muncul)
        MvcResult availRes = mockMvc.perform(get("/api/availability")
                        .param("checkIn", checkIn.toString())
                        .param("checkOut", checkOut.toString())
                        .param("guests", "2"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode availRooms = objectMapper.readTree(availRes.getResponse().getContentAsString());
        Long roomId = availRooms.get(0).get("roomId").asLong();

        // 2. Buat tamu baru
        MvcResult custRes = mockMvc.perform(post("/api/customers")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Tamu WalkIn Integration",
                                  "identityNumber": "3302999988887777",
                                  "phone": "081200009999",
                                  "email": "walkin@mail.id",
                                  "notes": "Test"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        Long customerId = objectMapper.readTree(custRes.getResponse().getContentAsString()).get("customerId").asLong();

        // 3. Hitung quote
        MvcResult quoteRes = mockMvc.perform(post("/api/quote")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "roomId": %d,
                                  "checkIn": "%s",
                                  "checkOut": "%s",
                                  "pricingStrategy": "REGULAR",
                                  "discountPercent": 10
                                }
                                """.formatted(roomId, checkIn, checkOut)))
                .andExpect(status().isOk())
                .andReturn();
        long quoteTotal = objectMapper.readTree(quoteRes.getResponse().getContentAsString()).get("total").asLong();

        // 4. Buat reservasi
        MvcResult bookRes = mockMvc.perform(post("/api/bookings")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": %d,
                                  "roomId": %d,
                                  "checkIn": "%s",
                                  "checkOut": "%s",
                                  "guests": 2,
                                  "pricingStrategy": "REGULAR",
                                  "discountPercent": 10
                                }
                                """.formatted(customerId, roomId, checkIn, checkOut)))
                .andExpect(status().isCreated())
                .andReturn();
        String bookingCode = objectMapper.readTree(bookRes.getResponse().getContentAsString()).get("bookingCode").asText();
        JsonNode bookingResponse = objectMapper.readTree(bookRes.getResponse().getContentAsString());
        assertEquals(10, bookingResponse.get("discountPercent").asInt());
        assertEquals(quoteTotal, bookingResponse.get("total").asLong());

        // 5. Bentrok jadwal pada kamar yang sama -> 409 Conflict
        mockMvc.perform(post("/api/bookings")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": %d,
                                  "roomId": %d,
                                  "checkIn": "%s",
                                  "checkOut": "%s",
                                  "guests": 1,
                                  "pricingStrategy": "REGULAR"
                                }
                                """.formatted(customerId, roomId, checkIn.plusDays(1), checkOut.plusDays(1))))
                .andExpect(status().isConflict());

        // 6. Check-in
        mockMvc.perform(post("/api/bookings/{code}/check-in", bookingCode).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CHECKED_IN"));

        // 7. Bayar penuh via QRIS
        mockMvc.perform(post("/api/bookings/{code}/payments", bookingCode)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "amount": %d,
                                  "method": "QRIS"
                                }
                                """.formatted(quoteTotal)))
                .andExpect(status().isCreated());

        // 8. Invoice harus sama dengan total quote
        MvcResult invRes = mockMvc.perform(get("/api/invoices/{code}", bookingCode))
                .andExpect(status().isOk())
                .andReturn();
        long invoiceTotal = objectMapper.readTree(invRes.getResponse().getContentAsString()).get("total").asLong();
        assertEquals(quoteTotal, invoiceTotal);

        // 9. Check-out
        mockMvc.perform(post("/api/bookings/{code}/check-out", bookingCode).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CHECKED_OUT"));

        // 10. Laporan CSV
        mockMvc.perform(get("/api/reports/export.csv").param("period", "DAILY"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tanggal,Kamar Terisi")));
    }
}

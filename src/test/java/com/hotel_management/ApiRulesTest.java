package com.hotel_management;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotel_management.repository.UserRepository;
import com.hotel_management.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/* Rules that were once broken, checked through the real HTTP layer and a throw-away in-memory database.
   Each test creates its own records under random names, so the tests do not depend on each other */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:api-rules;MODE=MySQL;NON_KEYWORDS=USER;DB_CLOSE_DELAY=-1",
        "spring.jpa.show-sql=false"
})
@AutoConfigureMockMvc
/* The jar has no default profile any more; the tests run against the dev setup (demo admin, H2) */
@ActiveProfiles("dev")
@WithMockUser(roles = "ADMIN")
class ApiRulesTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;
    @Autowired
    private UserRepository users;

    /* Check-in is allowed only during the stay, so bookings that get checked in start today */
    private static final String TODAY = LocalDate.now().toString();
    private static final String IN_TWO_DAYS = LocalDate.now().plusDays(2).toString();

    /* The dev profile draws a new random key at every read; a fixed one lets a test sign an expired token */
    private static final String SIGNING_KEY = UUID.randomUUID().toString() + UUID.randomUUID();

    @DynamicPropertySource
    static void signingKey(DynamicPropertyRegistry registry) {
        registry.add("jwt.secret", () -> SIGNING_KEY);
    }

    /* ---------- accounts ---------- */

    @Test
    void invalid_sign_up_is_answered_with_400_and_names_the_fields() throws Exception {
        send(post("/api/auth/register"), account("x", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Username must be between 3 and 50 characters")))
                .andExpect(jsonPath("$.message", containsString("Password must be at least 6 characters")));
    }

    @Test
    void unreadable_request_body_is_answered_with_400() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void staff_cannot_take_an_existing_username() throws Exception {
        String name = random();
        send(post("/api/staff"), account(name, "first-password")).andExpect(status().isOk());

        send(post("/api/staff"), account(name, "other-password")).andExpect(status().isBadRequest());

        /* Still one account, so the name can still sign in */
        send(post("/api/auth/login"), Map.of("username", name, "password", "first-password"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.loginStatus").value(true));
    }

    @Test
    void staff_account_needs_a_password() throws Exception {
        String name = random();

        send(post("/api/staff"), Map.of("firstName", "A", "lastName", "B",
                "username", name, "email", "a@example.test"))
                .andExpect(status().isBadRequest());

        assertThat(users.existsByUsername(name)).isFalse();
    }

    @Test
    void staff_endpoint_always_creates_the_staff_role() throws Exception {
        String name = random();

        send(post("/api/staff"), withRole(account(name, "some-password"), 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value(3));
    }

    @Test
    @WithAnonymousUser
    void a_stranger_who_signs_up_becomes_a_client_without_access_to_hotel_data() throws Exception {
        String name = random();

        send(post("/api/auth/register"), withRole(account(name, "some-password"), 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value(4));

        /* With the token a real sign-in hands out, not a mocked user */
        String token = read(send(post("/api/auth/login"), Map.of("username", name, "password", "some-password")))
                .get("token").asText();
        for (MockHttpServletRequestBuilder request : List.of(get("/api/housekeeping"), get("/api/rooms"),
                get("/api/guests"), post("/api/front-desk/confirm/1"))) {
            mvc.perform(request.header("Authorization", "Bearer " + token)).andExpect(status().isForbidden());
        }
    }

    @Test
    @WithAnonymousUser
    void missing_expired_or_forged_token_is_answered_with_401() throws Exception {
        String expired = new JwtUtil(SIGNING_KEY, -60_000).generateToken("admin", "admin");
        String forged = new JwtUtil(random() + SIGNING_KEY, 60_000).generateToken("admin", "admin");

        mvc.perform(get("/api/rooms")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/rooms").header("Authorization", "Bearer " + expired))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/rooms").header("Authorization", "Bearer " + forged))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void the_hotel_is_never_left_without_an_administrator() throws Exception {
        long adminId = users.findByUsername("admin").orElseThrow().getId();
        Map<String, Object> demoted = withRole(account("admin", ""), 3);

        /* The only administrator: nobody may delete or demote the account */
        mvc.perform(delete("/api/users/" + adminId)).andExpect(status().isBadRequest());
        send(put("/api/users/" + adminId), demoted).andExpect(status().isBadRequest());

        /* With a second one, that admin still cannot remove their own access, but another admin can */
        String name = random();
        send(post("/api/auth/register"), withRole(account(name, "some-password"), 1)).andExpect(status().isOk());
        long secondId = users.findByUsername(name).orElseThrow().getId();

        mvc.perform(delete("/api/users/" + secondId).with(user(name).roles("ADMIN")))
                .andExpect(status().isBadRequest());
        send(put("/api/users/" + secondId).with(user(name).roles("ADMIN")), withRole(account(name, ""), 3))
                .andExpect(status().isBadRequest());
        mvc.perform(delete("/api/users/" + secondId)).andExpect(status().isNoContent());

        assertThat(users.findById(adminId).orElseThrow().getRole()).isEqualTo(1);
    }

    @Test
    void staff_endpoint_cannot_change_or_delete_other_accounts() throws Exception {
        long adminId = users.findByUsername("admin").orElseThrow().getId();

        send(put("/api/staff/" + adminId), account("admin", "taken-over")).andExpect(status().isNotFound());
        mvc.perform(delete("/api/staff/" + adminId)).andExpect(status().isNotFound());

        /* Staff accounts themselves are still editable and removable */
        String name = random();
        long staffId = read(send(post("/api/staff"), account(name, "some-password"))).get("id").asLong();
        send(put("/api/staff/" + staffId), account(name, "")).andExpect(status().isOk());
        mvc.perform(delete("/api/staff/" + staffId)).andExpect(status().isNoContent());

        assertThat(users.findById(adminId).orElseThrow().getRole()).isEqualTo(1);
    }

    /* ---------- reservations ---------- */

    @Test
    void checking_in_by_editing_marks_the_room_occupied() throws Exception {
        JsonNode room = createRoom();
        JsonNode reservation = createReservation(room);

        edit(reservation, "CHECKED_IN").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CHECKED_IN"));

        assertRoomStatus(room, "OCCUPIED");
    }

    @Test
    void checking_out_by_editing_marks_the_room_dirty() throws Exception {
        JsonNode room = createRoom();
        JsonNode checkedIn = read(edit(createReservation(room), "CHECKED_IN"));

        edit(checkedIn, "CHECKED_OUT").andExpect(status().isOk());

        assertRoomStatus(room, "DIRTY");
    }

    @Test
    void refused_status_change_saves_nothing_from_the_edit() throws Exception {
        JsonNode room = createRoom();
        JsonNode reservation = createReservation(room);
        Map<String, Object> changed = editable(reservation, "CHECKED_OUT");
        changed.put("numberOfGuests", 2);

        send(put("/api/reservations/" + id(reservation)), changed).andExpect(status().isBadRequest());

        mvc.perform(get("/api/reservations/" + id(reservation)))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.numberOfGuests").value(1));
    }

    @Test
    void new_reservation_cannot_start_checked_in() throws Exception {
        JsonNode room = createRoom();

        send(post("/api/reservations"), newReservation(room, "CHECKED_IN")).andExpect(status().isBadRequest());

        assertRoomStatus(room, "AVAILABLE");
    }

    @Test
    void creating_with_the_id_of_another_reservation_does_not_overwrite_it() throws Exception {
        JsonNode checkedIn = read(edit(createReservation(createRoom()), "CHECKED_IN"));
        Map<String, Object> copy = editable(checkedIn, "PENDING");
        copy.put("checkInDate", "2031-03-01");
        copy.put("checkOutDate", "2031-03-02");

        send(post("/api/reservations"), copy).andExpect(status().isOk());

        mvc.perform(get("/api/reservations/" + id(checkedIn)))
                .andExpect(jsonPath("$.status").value("CHECKED_IN"))
                .andExpect(jsonPath("$.checkInDate").value(TODAY));
    }

    @Test
    void guest_in_the_room_cannot_be_moved_or_deleted() throws Exception {
        JsonNode room = createRoom();
        JsonNode checkedIn = read(edit(createReservation(room), "CHECKED_IN"));
        Map<String, Object> moved = editable(checkedIn, "CHECKED_IN");
        moved.put("room", Map.of("id", createRoom().get("id").asLong()));

        send(put("/api/reservations/" + id(checkedIn)), moved).andExpect(status().isBadRequest());
        mvc.perform(delete("/api/reservations/" + id(checkedIn))).andExpect(status().isBadRequest());

        assertRoomStatus(room, "OCCUPIED");
    }

    @Test
    void new_reservation_may_name_its_room_by_id_only() throws Exception {
        long roomId = createRoom().get("id").asLong();

        send(post("/api/reservations"), Map.of("checkInDate", "2030-01-10", "checkOutDate", "2030-01-12",
                "room", Map.of("id", roomId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void reservation_without_a_room_is_answered_with_400() throws Exception {
        send(post("/api/reservations"), Map.of("checkInDate", "2030-01-10", "checkOutDate", "2030-01-12"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void a_reservation_must_fit_its_room_and_start_today_or_later() throws Exception {
        JsonNode room = createRoom();
        Map<String, Object> tooMany = new HashMap<>(newReservation(room, "PENDING"));
        tooMany.put("numberOfGuests", 3);
        Map<String, Object> past = new HashMap<>(newReservation(room, "PENDING"));
        past.put("checkInDate", "2001-01-10");
        past.put("checkOutDate", "2001-01-12");
        JsonNode broken = read(send(post("/api/rooms"), Map.of("roomNumber", random(), "roomType", "DOUBLE",
                "capacity", 2, "roomPrice", 90, "roomStatus", "OUT_OF_ORDER")));

        refused(send(post("/api/reservations"), tooMany), "takes at most 2 guests");
        refused(send(post("/api/reservations"), past), "cannot be in the past");
        refused(send(post("/api/reservations"), newReservation(broken, "PENDING")), "is out of order");
    }

    /* ---------- creating, linking and deleting records ---------- */

    @ParameterizedTest(name = "{0}")
    @MethodSource("newRecords")
    void creating_with_the_id_of_an_existing_record_makes_a_new_one(String path, String idField,
                                                                    Supplier<Map<String, Object>> body)
            throws Exception {
        JsonNode existing = read(send(post(path), body.get()));
        Map<String, Object> copy = new HashMap<>(body.get());
        copy.put(idField, existing.get(idField).asLong());
        copy.put("version", existing.get("version").asLong());

        JsonNode created = read(send(post(path), copy));

        assertThat(created.get(idField).asLong()).isNotEqualTo(existing.get(idField).asLong());
        mvc.perform(get(path + "/" + existing.get(idField).asLong()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(existing.get("version").asLong()));
    }

    static Stream<Arguments> newRecords() {
        return Stream.of(
                arguments("/api/rooms", "id", (Supplier<Map<String, Object>>) () -> Map.of(
                        "roomNumber", random(), "roomType", "DOUBLE", "capacity", 2, "roomPrice", 90)),
                arguments("/api/guests", "guestID", (Supplier<Map<String, Object>>) ApiRulesTest::guest),
                arguments("/api/employees", "employeeId", (Supplier<Map<String, Object>>) ApiRulesTest::employee),
                arguments("/api/invoices", "invoiceId", (Supplier<Map<String, Object>>) () -> Map.of(
                        "amount", 180, "date", "2030-01-12")),
                arguments("/api/payments", "paymentId", (Supplier<Map<String, Object>>) () -> Map.of(
                        "amount", 180, "paymentDate", "2030-01-12", "paymentMethod", "CARD")),
                arguments("/api/housekeeping", "housekeepingId", (Supplier<Map<String, Object>>) () -> Map.of(
                        "taskDate", "2030-01-10", "taskDescription", "Clean the room")));
    }

    @Test
    void records_can_be_linked_by_their_id_alone() throws Exception {
        long roomId = createRoom().get("id").asLong();
        long guestId = read(send(post("/api/guests"), guest())).get("guestID").asLong();
        long employeeId = read(send(post("/api/employees"), employee())).get("employeeId").asLong();

        JsonNode reservation = read(send(post("/api/reservations"), Map.of("checkInDate", "2030-01-10",
                "checkOutDate", "2030-01-12", "room", Map.of("id", roomId), "guest", Map.of("guestID", guestId))));
        JsonNode task = read(send(post("/api/housekeeping"), task(roomId, employeeId)));
        JsonNode invoice = read(send(post("/api/invoices"), invoiceFor(reservation, 180)));
        JsonNode payment = read(send(post("/api/payments"), Map.of("amount", 180, "paymentDate", "2030-01-12",
                "paymentMethod", "CARD", "invoice", Map.of("invoiceId", invoice.get("invoiceId").asLong()))));

        assertThat(reservation.at("/guest/lastName").asText()).isEqualTo("Papadopoulou");
        assertThat(task.at("/employee/employeeId").asLong()).isEqualTo(employeeId);
        assertThat(invoice.at("/reservation/reservationId").asLong()).isEqualTo(id(reservation));
        assertThat(payment.at("/invoice/invoiceId").asLong()).isEqualTo(invoice.get("invoiceId").asLong());
    }

    @Test
    void records_still_in_use_are_kept_and_the_reason_is_given() throws Exception {
        JsonNode room = createRoom();
        long roomWithTaskId = createRoom().get("id").asLong();
        long guestId = read(send(post("/api/guests"), guest())).get("guestID").asLong();
        long employeeId = read(send(post("/api/employees"), employee())).get("employeeId").asLong();
        Map<String, Object> booking = new HashMap<>(newReservation(room, "PENDING"));
        booking.put("guest", Map.of("guestID", guestId));
        JsonNode reservation = read(send(post("/api/reservations"), booking));
        read(send(post("/api/housekeeping"), task(roomWithTaskId, employeeId)));
        read(send(post("/api/invoices"), invoiceFor(reservation, 180)));

        refused(mvc.perform(delete("/api/rooms/" + room.get("id").asLong())), "has reservations");
        refused(mvc.perform(delete("/api/rooms/" + roomWithTaskId)), "has housekeeping tasks");
        refused(mvc.perform(delete("/api/guests/" + guestId)), "has reservations");
        refused(mvc.perform(delete("/api/employees/" + employeeId)), "has housekeeping tasks");
        refused(mvc.perform(delete("/api/reservations/" + id(reservation))), "has invoice #");
    }

    @Test
    void check_out_keeps_an_invoice_issued_by_hand() throws Exception {
        JsonNode reservation = createReservation(createRoom());
        long invoiceId = read(send(post("/api/invoices"), invoiceFor(reservation, 123))).get("invoiceId").asLong();

        mvc.perform(post("/api/front-desk/check-in/" + id(reservation))).andExpect(status().isOk());
        mvc.perform(post("/api/front-desk/check-out/" + id(reservation)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CHECKED_OUT"));

        mvc.perform(get("/api/invoices/" + invoiceId)).andExpect(jsonPath("$.amount").value(123));
        refused(send(post("/api/invoices"), invoiceFor(reservation, 50)), "already has invoice #" + invoiceId);
    }

    /* ---------- what is accepted ---------- */

    @ParameterizedTest(name = "{0}: {2}")
    @MethodSource("invalidRecords")
    void invalid_values_are_refused_with_the_reason(String path, Map<String, Object> body, String reason)
            throws Exception {
        refused(send(post(path), body), reason);
    }

    static Stream<Arguments> invalidRecords() {
        return Stream.of(
                arguments("/api/rooms", Map.of("roomType", "DOUBLE", "capacity", 2, "roomPrice", 90),
                        "Room number is required"),
                arguments("/api/rooms", Map.of("roomNumber", random(), "roomType", "DOUBLE", "capacity", 0,
                        "roomPrice", 90), "Capacity must be at least 1"),
                arguments("/api/rooms", Map.of("roomNumber", random(), "roomType", "DOUBLE", "capacity", 2,
                        "roomPrice", -1), "Price cannot be negative"),
                arguments("/api/rooms", Map.of("roomNumber", random(), "roomType", "DOUBLE", "capacity", 2,
                        "roomPrice", 90, "roomStatus", "available"), "use one of AVAILABLE, OCCUPIED"),
                arguments("/api/guests", Map.of("email", "not-an-address"), "First name is required"),
                arguments("/api/employees", Map.of("firstName", "A", "lastName", "B", "salary", -900),
                        "Salary cannot be negative"),
                arguments("/api/invoices", Map.of("amount", -500, "date", "2030-01-12", "paymentStatus", "PAID"),
                        "Amount cannot be negative"),
                arguments("/api/payments", Map.of("amount", 0, "paymentDate", "2030-01-12", "paymentMethod", "CARD"),
                        "must be greater than zero"),
                arguments("/api/housekeeping", Map.of("taskDate", "2030-01-10"), "Task description is required"));
    }

    @Test
    void a_room_number_cannot_be_taken_twice() throws Exception {
        JsonNode first = createRoom();
        JsonNode second = createRoom();
        String number = first.get("roomNumber").asText();
        @SuppressWarnings("unchecked")
        Map<String, Object> renamed = json.treeToValue(second, Map.class);
        renamed.put("roomNumber", number);

        refused(send(post("/api/rooms"), Map.of("roomNumber", number, "roomType", "SUITE", "capacity", 2,
                "roomPrice", 90)), "Room number " + number + " is already taken");
        refused(send(put("/api/rooms/" + second.get("id").asLong()), renamed), "is already taken");
    }

    @Test
    void an_account_cannot_get_an_unknown_role_or_lose_its_name() throws Exception {
        String name = random();
        long id = read(send(post("/api/staff"), account(name, "some-password"))).get("id").asLong();

        refused(send(put("/api/users/" + id), withRole(account(name, ""), 99)), "Unknown role: 99");
        refused(send(put("/api/users/" + id), withRole(account("", ""), 3)), "Username is required");
    }

    @Test
    void staff_see_who_does_a_task_but_not_their_salary() throws Exception {
        long employeeId = read(send(post("/api/employees"), employee())).get("employeeId").asLong();
        long taskId = read(send(post("/api/housekeeping"), task(createRoom().get("id").asLong(), employeeId)))
                .get("housekeepingId").asLong();

        mvc.perform(get("/api/housekeeping/" + taskId).with(user("someone").roles("STAFF")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employee.firstName").value("Nikos"))
                .andExpect(jsonPath("$.employee.salary").doesNotExist())
                .andExpect(jsonPath("$.employee.phone").doesNotExist())
                .andExpect(jsonPath("$.employee.email").doesNotExist());
    }

    /* ---------- access ---------- */

    @Test
    void a_demoted_or_removed_account_loses_access_at_once() throws Exception {
        String name = random();
        JsonNode staff = read(send(post("/api/staff"), account(name, "some-password")));
        String token = read(send(post("/api/auth/login"), Map.of("username", name, "password", "some-password")))
                .get("token").asText();
        mvc.perform(byToken(get("/api/housekeeping"), token)).andExpect(status().isOk());

        /* The same token, which still says "staff", after the role was taken away */
        send(put("/api/users/" + staff.get("id").asLong()), withRole(account(name, ""), 4)).andExpect(status().isOk());
        mvc.perform(byToken(get("/api/housekeeping"), token)).andExpect(status().isForbidden());

        mvc.perform(delete("/api/users/" + staff.get("id").asLong())).andExpect(status().isNoContent());
        mvc.perform(byToken(get("/api/housekeeping"), token)).andExpect(status().isUnauthorized());
    }

    /* Only the token speaks for the caller, not the admin this test class signs in as */
    private static MockHttpServletRequestBuilder byToken(MockHttpServletRequestBuilder request, String token) {
        return request.with(anonymous()).header("Authorization", "Bearer " + token);
    }

    @Test
    @WithAnonymousUser
    void repeated_wrong_passwords_pause_sign_in() throws Exception {
        String name = random();
        send(post("/api/auth/register"), account(name, "right-password")).andExpect(status().isOk());
        Map<String, Object> wrong = Map.of("username", name, "password", "wrong-password");
        for (int attempt = 0; attempt < 5; attempt++) {
            send(post("/api/auth/login"), wrong).andExpect(jsonPath("$.loginStatus").value(false));
        }

        /* Even the right password waits now */
        send(post("/api/auth/login"), Map.of("username", name, "password", "right-password"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.message", containsString("Too many failed sign-ins")));
    }

    @Test
    void managers_read_rooms_but_only_admins_change_them() throws Exception {
        JsonNode room = createRoom();
        long roomId = room.get("id").asLong();
        @SuppressWarnings("unchecked")
        Map<String, Object> cheaper = json.treeToValue(room, Map.class);
        cheaper.put("roomPrice", 1);

        mvc.perform(get("/api/rooms/" + roomId).with(user("m").roles("MANAGER"))).andExpect(status().isOk());
        send(post("/api/rooms").with(user("m").roles("MANAGER")), Map.of("roomNumber", random(),
                "roomType", "DOUBLE", "capacity", 2, "roomPrice", 90)).andExpect(status().isForbidden());
        send(put("/api/rooms/" + roomId).with(user("m").roles("MANAGER")), cheaper).andExpect(status().isForbidden());
        mvc.perform(delete("/api/rooms/" + roomId).with(user("m").roles("MANAGER"))).andExpect(status().isForbidden());
    }

    /* ---------- money, stays and concurrent edits ---------- */

    @Test
    void payments_settle_the_invoice_and_cannot_exceed_it() throws Exception {
        JsonNode invoice = read(send(post("/api/invoices"), invoiceFor(createReservation(createRoom()), 200)));
        long invoiceId = invoice.get("invoiceId").asLong();
        assertThat(invoice.get("paymentStatus").asText()).isEqualTo("PENDING");

        read(send(post("/api/payments"), paymentOf(invoiceId, 150)));
        refused(send(post("/api/payments"), paymentOf(invoiceId, 100)), "Invoice #" + invoiceId + " has 50");
        long lastId = read(send(post("/api/payments"), paymentOf(invoiceId, 50))).get("paymentId").asLong();
        mvc.perform(get("/api/invoices/" + invoiceId)).andExpect(jsonPath("$.paymentStatus").value("PAID"));

        mvc.perform(delete("/api/payments/" + lastId)).andExpect(status().isNoContent());
        JsonNode reopened = read(mvc.perform(get("/api/invoices/" + invoiceId)));
        assertThat(reopened.get("paymentStatus").asText()).isEqualTo("PENDING");

        @SuppressWarnings("unchecked")
        Map<String, Object> lowered = json.treeToValue(reopened, Map.class);
        lowered.put("amount", 100);
        refused(send(put("/api/invoices/" + invoiceId), lowered), "already has 150");
    }

    @Test
    void check_in_happens_during_the_stay_and_the_room_follows_the_guest() throws Exception {
        JsonNode room = createRoom();
        Map<String, Object> later = new HashMap<>(newReservation(room, "PENDING"));
        later.put("checkInDate", "2030-01-10");
        later.put("checkOutDate", "2030-01-12");
        long laterId = id(read(send(post("/api/reservations"), later)));

        refused(mvc.perform(post("/api/front-desk/check-in/" + laterId)), "check-in opens that day");

        read(mvc.perform(post("/api/front-desk/check-in/" + id(createReservation(room)))));
        @SuppressWarnings("unchecked")
        Map<String, Object> freed = json.treeToValue(read(mvc.perform(get("/api/rooms/" + room.get("id").asLong()))), Map.class);
        freed.put("roomStatus", "AVAILABLE");
        refused(send(put("/api/rooms/" + room.get("id").asLong()), freed), "has a guest checked in");
        refused(send(post("/api/rooms"), Map.of("roomNumber", random(), "roomType", "DOUBLE", "capacity", 2,
                "roomPrice", 90, "roomStatus", "OCCUPIED")), "by checking a guest in");
    }

    @Test
    void a_no_show_frees_the_room_for_its_dates() throws Exception {
        JsonNode room = createRoom();
        JsonNode reservation = createReservation(room);

        edit(reservation, "NO_SHOW").andExpect(status().isOk());

        send(post("/api/reservations"), newReservation(room, "PENDING")).andExpect(status().isOk());
    }

    @Test
    void an_edit_based_on_an_old_copy_is_refused() throws Exception {
        JsonNode room = createRoom();
        @SuppressWarnings("unchecked")
        Map<String, Object> first = json.treeToValue(room, Map.class);
        first.put("roomPrice", 100);
        @SuppressWarnings("unchecked")
        Map<String, Object> second = json.treeToValue(room, Map.class);
        second.put("roomPrice", 120);

        send(put("/api/rooms/" + room.get("id").asLong()), first).andExpect(status().isOk());
        send(put("/api/rooms/" + room.get("id").asLong()), second)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("Someone else changed this record")));

        assertRoomPrice(room, 100);
    }

    @Test
    void the_dashboard_counts_unconfirmed_arrivals_and_only_them_as_pending() throws Exception {
        JsonNode before = read(mvc.perform(get("/api/dashboard/stats")));
        JsonNode confirmed = createReservation(createRoom());
        mvc.perform(post("/api/front-desk/confirm/" + id(confirmed))).andExpect(status().isOk());
        createReservation(createRoom());

        JsonNode after = read(mvc.perform(get("/api/dashboard/stats")));

        assertThat(after.get("todayCheckIns").asLong()).isEqualTo(before.get("todayCheckIns").asLong() + 2);
        assertThat(after.get("pendingReservations").asLong()).isEqualTo(before.get("pendingReservations").asLong() + 1);
    }

    /* ---------- helpers ---------- */

    private static Map<String, Object> paymentOf(long invoiceId, int amount) {
        return Map.of("amount", amount, "paymentDate", TODAY, "paymentMethod", "CARD",
                "invoice", Map.of("invoiceId", invoiceId));
    }

    private void assertRoomPrice(JsonNode room, int expected) throws Exception {
        mvc.perform(get("/api/rooms/" + room.get("id").asLong())).andExpect(jsonPath("$.roomPrice").value(expected));
    }

    /* A refusal is a 400 whose message says why, which the web client shows as it is */
    private static void refused(ResultActions result, String reason) throws Exception {
        result.andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString(reason)));
    }

    private static Map<String, Object> guest() {
        return Map.of("firstName", "Maria", "lastName", "Papadopoulou", "passportNumber", "AB123456");
    }

    private static Map<String, Object> employee() {
        return Map.of("firstName", "Nikos", "lastName", "Georgiou", "salary", 900,
                "phone", "6900000000", "email", "nikos@example.test");
    }

    private static Map<String, Object> task(long roomId, long employeeId) {
        return Map.of("taskDate", "2030-01-10", "taskDescription", "Clean the room",
                "room", Map.of("id", roomId), "employee", Map.of("employeeId", employeeId));
    }

    private static Map<String, Object> invoiceFor(JsonNode reservation, int amount) {
        return Map.of("amount", amount, "date", "2030-01-12", "reservation", Map.of("reservationId", id(reservation)));
    }

    private static String random() {
        return "t" + UUID.randomUUID().toString().substring(0, 12);
    }

    private static Map<String, Object> account(String username, String password) {
        return Map.of("firstName", "A", "lastName", "B", "username", username,
                "password", password, "email", "a@example.test");
    }

    private static Map<String, Object> withRole(Map<String, Object> account, int role) {
        Map<String, Object> copy = new HashMap<>(account);
        copy.put("role", role);
        return copy;
    }

    private ResultActions send(MockHttpServletRequestBuilder request, Object body) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    private JsonNode read(ResultActions result) throws Exception {
        return json.readTree(result.andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    private JsonNode createRoom() throws Exception {
        return read(send(post("/api/rooms"), Map.of("roomNumber", random(), "roomType", "DOUBLE",
                "capacity", 2, "roomPrice", 90)));
    }

    private static Map<String, Object> newReservation(JsonNode room, String status) {
        return Map.of("checkInDate", TODAY, "checkOutDate", IN_TWO_DAYS, "numberOfGuests", 1,
                "status", status, "room", room);
    }

    private JsonNode createReservation(JsonNode room) throws Exception {
        return read(send(post("/api/reservations"), newReservation(room, "PENDING")));
    }

    /* The web client saves a row by sending back the whole record it received, with the fields changed */
    private Map<String, Object> editable(JsonNode reservation, String status) throws Exception {
        @SuppressWarnings("unchecked")
        Map<String, Object> body = json.treeToValue(reservation, Map.class);
        body.put("status", status);
        return body;
    }

    private ResultActions edit(JsonNode reservation, String status) throws Exception {
        return send(put("/api/reservations/" + id(reservation)), editable(reservation, status));
    }

    private static long id(JsonNode reservation) {
        return reservation.get("reservationId").asLong();
    }

    private void assertRoomStatus(JsonNode room, String expected) throws Exception {
        mvc.perform(get("/api/rooms/" + room.get("id").asLong()))
                .andExpect(jsonPath("$.roomStatus").value(expected));
    }
}

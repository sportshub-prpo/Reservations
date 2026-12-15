package org.acme;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.when;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.InjectMock;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.acme.exception.custom.ResourceNotFoundException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@QuarkusTest
public class ReservationResourceTest {
    private static final String BASE_PATH = "/reservations";
    @InjectMock
    ActivityService activityService;
    @Inject
    EntityManager em;
    @BeforeEach
    void setUp() {
        QuarkusTransaction.requiringNew().run(() -> {
            em.createQuery("DELETE FROM ReservationEntity").executeUpdate();
        });
        LocalDate date = LocalDate.now().plusDays(20);
        when(activityService.getScheduledActivityIds()).thenReturn(List.of(1L, 2L));
        when(activityService.getActivitySpaceId(1L)).thenReturn(1L);
        when(activityService.getActivityStartAt(1L)).thenReturn(date.atTime(10, 0));
        when(activityService.getActivityEndAt(1L)).thenReturn(date.atTime(12, 0));
        when(activityService.getActivityCapacity(1L)).thenReturn(20);
        when(activityService.getActivitySpaceId(2L)).thenReturn(null);
        when(activityService.getActivityStartAt(2L)).thenReturn(date.atTime(14, 0));
        when(activityService.getActivityEndAt(2L)).thenReturn(date.atTime(15, 0));
        when(activityService.getActivityCapacity(2L)).thenReturn(30);
        when(activityService.getActivityCapacity(999L))
                .thenThrow(new ResourceNotFoundException("Activity not found"));
    }
    // ==================== HELPER METHODS ====================
    private String spaceBody(Long spaceId, LocalDateTime startAt, LocalDateTime endAt) {
        return """
                {
                    "type": "SPACE",
                    "spaceId": %d,
                    "startAt": "%s",
                    "endAt": "%s"
                }
                """.formatted(spaceId,
                startAt.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                endAt.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
    }
    private String activityBody(Long activityId) {
        return """
                {
                    "type": "ACTIVITY",
                    "activityId": %d
                }
                """.formatted(activityId);
    }
    private String updateBody(LocalDateTime startAt, LocalDateTime endAt) {
        return """
                {
                    "startAt": "%s",
                    "endAt": "%s"
                }
                """.formatted(
                startAt.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                endAt.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
    }
    private int createSpaceReservation(LocalDate date) {
        return given()
                .contentType(ContentType.JSON)
                .body(spaceBody(1L, date.atTime(10, 0), date.atTime(11, 0)))
                .when()
                .post(BASE_PATH)
                .then()
                .statusCode(201)
                .extract()
                .path("id");
    }
    // ==================== POST RESERVATIONS ====================
    @Test
    void testCreateSpaceReservation() {
        LocalDate date = LocalDate.now().plusDays(1);
        given()
                .contentType(ContentType.JSON)
                .body(spaceBody(1L, date.atTime(10, 0), date.atTime(11, 0)))
                .when()
                .post(BASE_PATH)
                .then()
                .statusCode(201)
                .body("id", notNullValue())
                .body("userId", notNullValue())
                .body("type", equalTo("SPACE"))
                .body("spaceId", equalTo(1))
                .body("status", equalTo("CONFIRMED"))
                .body("startAt", startsWith(date + "T10:00"))
                .body("endAt", startsWith(date + "T11:00"))
                .body("createdAt", notNullValue());
    }
    @Test
    void testCreateSpaceReservationConflict() {
        LocalDate date = LocalDate.now().plusDays(2);
        createSpaceReservation(date);
        given()
                .contentType(ContentType.JSON)
                .body(spaceBody(1L, date.atTime(10, 0), date.atTime(11, 0)))
                .when()
                .post(BASE_PATH)
                .then()
                .statusCode(409);
    }
    @Test
    void testCreateSpaceReservationInvalidTimeRange() {
        LocalDate date = LocalDate.now().plusDays(3);
        given()
                .contentType(ContentType.JSON)
                .body(spaceBody(1L, date.atTime(11, 0), date.atTime(10, 0)))
                .when()
                .post(BASE_PATH)
                .then()
                .statusCode(400);
    }
    @Test
    void testCreateSpaceReservationOutsideOpeningHours() {
        LocalDate date = LocalDate.now().plusDays(3);
        given()
                .contentType(ContentType.JSON)
                .body(spaceBody(1L, date.atTime(5, 0), date.atTime(6, 0)))
                .when()
                .post(BASE_PATH)
                .then()
                .statusCode(400);
    }
    @Test
    void testCreateSpaceReservationConflictWithActivity() {
        LocalDate date = LocalDate.now().plusDays(20);
        given()
                .contentType(ContentType.JSON)
                .body(spaceBody(1L, date.atTime(10, 0), date.atTime(11, 0)))
                .when()
                .post(BASE_PATH)
                .then()
                .statusCode(409);
    }
    @Test
    void testCreateActivityReservation() {
        int id = given()
                .contentType(ContentType.JSON)
                .body(activityBody(1L))
                .when()
                .post(BASE_PATH)
                .then()
                .statusCode(201)
                .body("id", notNullValue())
                .body("type", equalTo("ACTIVITY"))
                .body("activityId", equalTo(1))
                .body("status", equalTo("CONFIRMED"))
                .extract()
                .path("id");
        given()
                .when()
                .get(BASE_PATH + "/activities/1/availability")
                .then()
                .statusCode(200)
                .body("reservedSpots", equalTo(1))
                .body("availableSpots", equalTo(19));
        given()
                .contentType(ContentType.JSON)
                .body(activityBody(1L))
                .when()
                .post(BASE_PATH)
                .then()
                .statusCode(409);
        given()
                .contentType(ContentType.JSON)
                .body(updateBody(LocalDate.now().plusDays(21).atTime(10, 0),
                        LocalDate.now().plusDays(21).atTime(11, 0)))
                .when()
                .patch(BASE_PATH + "/" + id)
                .then()
                .statusCode(409);
        given()
                .when()
                .delete(BASE_PATH + "/" + id)
                .then()
                .statusCode(204);
        given()
                .when()
                .get(BASE_PATH + "/activities/1/availability")
                .then()
                .statusCode(200)
                .body("reservedSpots", equalTo(0))
                .body("availableSpots", equalTo(20));
    }
    @Test
    void testCreateIndependentActivityReservation() {
        given()
                .contentType(ContentType.JSON)
                .body(activityBody(2L))
                .when()
                .post(BASE_PATH)
                .then()
                .statusCode(201)
                .body("type", equalTo("ACTIVITY"))
                .body("activityId", equalTo(2))
                .body("status", equalTo("CONFIRMED"));
    }
    @Test
    void testCreateReservationForNonExistingActivity() {
        given()
                .contentType(ContentType.JSON)
                .body(activityBody(999L))
                .when()
                .post(BASE_PATH)
                .then()
                .statusCode(404);
    }
    // ==================== GET RESERVATION ====================
    @Test
    void testGetReservation() {
        LocalDate date = LocalDate.now().plusDays(4);
        int id = createSpaceReservation(date);
        given()
                .when()
                .get(BASE_PATH + "/" + id)
                .then()
                .statusCode(200)
                .body("id", equalTo(id))
                .body("type", equalTo("SPACE"))
                .body("status", equalTo("CONFIRMED"));
    }
    @Test
    void testGetNonExistingReservation() {
        given()
                .when()
                .get(BASE_PATH + "/999999")
                .then()
                .statusCode(404);
    }
    // ==================== GET MY RESERVATIONS ====================
    @Test
    void testGetMyReservations() {
        int id = createSpaceReservation(LocalDate.now().plusDays(5));
        given()
                .queryParam("limit", 100)
                .when()
                .get(BASE_PATH + "/me")
                .then()
                .statusCode(200)
                .body("id", hasItem(id));
    }
    @Test
    void testGetMyReservationsFilterByType() {
        int id = createSpaceReservation(LocalDate.now().plusDays(6));
        given()
                .queryParam("type", "SPACE")
                .queryParam("limit", 100)
                .when()
                .get(BASE_PATH + "/me")
                .then()
                .statusCode(200)
                .body("id", hasItem(id))
                .body("type", everyItem(equalTo("SPACE")));
    }
    @Test
    void testGetMyReservationsFilterByStatus() {
        int id = createSpaceReservation(LocalDate.now().plusDays(7));
        given()
                .queryParam("status", "CONFIRMED")
                .queryParam("limit", 100)
                .when()
                .get(BASE_PATH + "/me")
                .then()
                .statusCode(200)
                .body("id", hasItem(id))
                .body("status", everyItem(equalTo("CONFIRMED")));
    }
    @Test
    void testGetMyReservationsPagination() {
        createSpaceReservation(LocalDate.now().plusDays(8));
        createSpaceReservation(LocalDate.now().plusDays(9));
        List<Integer> ids = given()
                .queryParam("limit", 100)
                .when()
                .get(BASE_PATH + "/me")
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getList("id", Integer.class);
        given()
                .queryParam("limit", 1)
                .queryParam("offset", 1)
                .when()
                .get(BASE_PATH + "/me")
                .then()
                .statusCode(200)
                .body("size()", equalTo(1))
                .body("[0].id", equalTo(ids.get(1)));
    }
    @Test
    void testGetMyReservationsInvalidPagination() {
        given()
                .queryParam("limit", 0)
                .when()
                .get(BASE_PATH + "/me")
                .then()
                .statusCode(400);
    }
    // ==================== PATCH RESERVATION ====================
    @Test
    void testUpdateReservation() {
        LocalDate date = LocalDate.now().plusDays(10);
        int id = createSpaceReservation(date);
        given()
                .contentType(ContentType.JSON)
                .body(updateBody(date.atTime(14, 0), date.atTime(15, 0)))
                .when()
                .patch(BASE_PATH + "/" + id)
                .then()
                .statusCode(200)
                .body("id", equalTo(id))
                .body("startAt", startsWith(date + "T14:00"))
                .body("endAt", startsWith(date + "T15:00"))
                .body("status", equalTo("CONFIRMED"));
        given()
                .when()
                .get(BASE_PATH + "/" + id)
                .then()
                .statusCode(200)
                .body("startAt", startsWith(date + "T14:00"))
                .body("endAt", startsWith(date + "T15:00"));
    }
    @Test
    void testUpdateReservationConflict() {
        LocalDate date = LocalDate.now().plusDays(11);
        int id = createSpaceReservation(date);
        given()
                .contentType(ContentType.JSON)
                .body(spaceBody(1L, date.atTime(12, 0), date.atTime(13, 0)))
                .when()
                .post(BASE_PATH)
                .then()
                .statusCode(201);
        given()
                .contentType(ContentType.JSON)
                .body(updateBody(date.atTime(12, 0), date.atTime(13, 0)))
                .when()
                .patch(BASE_PATH + "/" + id)
                .then()
                .statusCode(409);
        given()
                .when()
                .get(BASE_PATH + "/" + id)
                .then()
                .statusCode(200)
                .body("startAt", startsWith(date + "T10:00"));
    }
    @Test
    void testUpdateNonExistingReservation() {
        LocalDate date = LocalDate.now().plusDays(1);
        given()
                .contentType(ContentType.JSON)
                .body(updateBody(date.atTime(10, 0), date.atTime(11, 0)))
                .when()
                .patch(BASE_PATH + "/999999")
                .then()
                .statusCode(404);
    }
    // ==================== DELETE RESERVATION ====================
    @Test
    void testCancelReservation() {
        LocalDate date = LocalDate.now().plusDays(12);
        int id = createSpaceReservation(date);
        given()
                .when()
                .delete(BASE_PATH + "/" + id)
                .then()
                .statusCode(204);
        given()
                .when()
                .get(BASE_PATH + "/" + id)
                .then()
                .statusCode(200)
                .body("id", equalTo(id))
                .body("status", equalTo("CANCELLED"));
        given()
                .when()
                .delete(BASE_PATH + "/" + id)
                .then()
                .statusCode(204);
        given()
                .contentType(ContentType.JSON)
                .body(updateBody(date.atTime(14, 0), date.atTime(15, 0)))
                .when()
                .patch(BASE_PATH + "/" + id)
                .then()
                .statusCode(409);
    }
    @Test
    void testCancelNonExistingReservation() {
        given()
                .when()
                .delete(BASE_PATH + "/999999")
                .then()
                .statusCode(404);
    }
    @Test
    void testCancelledReservationReleasesTimeSlot() {
        LocalDate date = LocalDate.now().plusDays(13);
        int id = createSpaceReservation(date);
        given()
                .when()
                .delete(BASE_PATH + "/" + id)
                .then()
                .statusCode(204);
        given()
                .contentType(ContentType.JSON)
                .body(spaceBody(1L, date.atTime(10, 0), date.atTime(11, 0)))
                .when()
                .post(BASE_PATH)
                .then()
                .statusCode(201)
                .body("status", equalTo("CONFIRMED"))
                .body("id", not(equalTo(id)));
    }
    // ==================== SPACE AVAILABILITY ====================
    @Test
    void testGetSpaceAvailability() {
        LocalDate date = LocalDate.now().plusDays(14);
        given()
                .queryParam("date", date.toString())
                .when()
                .get(BASE_PATH + "/spaces/1/availability")
                .then()
                .statusCode(200)
                .body("spaceId", equalTo(1))
                .body("facilityId", notNullValue())
                .body("date", equalTo(date.toString()))
                .body("availableSlots", not(empty()))
                .body("availableSlots.startAt", hasItem(startsWith(date + "T10:00")));
    }
    @Test
    void testGetSpaceAvailabilityWithReservation() {
        LocalDate date = LocalDate.now().plusDays(15);
        createSpaceReservation(date);
        given()
                .queryParam("date", date.toString())
                .when()
                .get(BASE_PATH + "/spaces/1/availability")
                .then()
                .statusCode(200)
                .body("availableSlots.startAt", not(hasItem(startsWith(date + "T10:00"))))
                .body("availableSlots.startAt", hasItem(startsWith(date + "T11:00")));
    }
    @Test
    void testGetSpaceAvailabilityWithScheduledActivity() {
        LocalDate date = LocalDate.now().plusDays(20);
        given()
                .queryParam("date", date.toString())
                .when()
                .get(BASE_PATH + "/spaces/1/availability")
                .then()
                .statusCode(200)
                .body("availableSlots.startAt", not(hasItem(startsWith(date + "T10:00"))))
                .body("availableSlots.startAt", not(hasItem(startsWith(date + "T11:00"))))
                .body("availableSlots.startAt", hasItem(startsWith(date + "T12:00")))
                .body("availableSlots.startAt", hasItem(startsWith(date + "T14:00")));
    }
    @Test
    void testGetSpaceAvailabilityInPast() {
        given()
                .queryParam("date", LocalDate.now().minusDays(1).toString())
                .when()
                .get(BASE_PATH + "/spaces/1/availability")
                .then()
                .statusCode(400);
    }
    // ==================== ACTIVITY AVAILABILITY ====================
    @Test
    void testGetActivityAvailability() {
        given()
                .when()
                .get(BASE_PATH + "/activities/1/availability")
                .then()
                .statusCode(200)
                .body("activityId", equalTo(1))
                .body("capacity", equalTo(20))
                .body("reservedSpots", equalTo(0))
                .body("availableSpots", equalTo(20))
                .body("available", equalTo(true));
    }
    @Test
    void testGetNonExistingActivityAvailability() {
        given()
                .when()
                .get(BASE_PATH + "/activities/999/availability")
                .then()
                .statusCode(404);
    }
}

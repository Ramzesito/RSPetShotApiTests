package tests;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import core.clients.APIClient;
import models.Booking;
import io.restassured.response.Response;
import models.BookingItemById;
import models.Pet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static io.qameta.allure.Allure.step;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class GetBookingTest {
    private APIClient apiClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    public void setUp() {
        apiClient = new APIClient();
    }

    @Test
    public void getBookingShouldReturnListOfIds() throws JsonProcessingException {
        Response response = apiClient.getBooking();
        assertThat(response.getStatusCode()).isEqualTo(200);

        // 1. Тело ответа -> обычная строка
        String responseBody = response.getBody().asString();

        // 2. Строка -> список объектов Booking
        List<Booking> bookings = objectMapper.readValue(
                responseBody, new TypeReference<List<Booking>>() {});

        // 3. Список не пустой, и каждый id - положительное число
        assertThat(bookings).isNotEmpty();
        for (Booking booking : bookings) {
            assertThat(booking.getBookingid()).isGreaterThan(0);
        }

        //Такой тест уже «хороший»: он проверяет статус, структуру ответа, непустоту списка и корректность каждого значения.
        // Тот же результат можно получить и другими инструментами - полезно знать оба способа:
        // Вариант без Jackson-модели: достаём список чисел через JsonPath REST Assured
        List<Integer> ids = response.jsonPath().getList("bookingid", Integer.class);
        assertThat(ids).isNotEmpty().allMatch(id -> id > 0);

        // Вариант с массивом вместо списка - REST Assured сам вызовет Jackson
        Booking[] bookingsArray = response.as(Booking[].class);
        assertThat(bookingsArray).hasSizeGreaterThan(0);
    }

    @ParameterizedTest(name = "Проверка BookingItem по id: {0}")
    @ValueSource(ints = { 6 })
    public void GetBookingById(int id) {
        Response response = apiClient.getBookingById(id);
        String responseBody = response.getBody().asString();

        step("Проверить, что статус-код ответа == 200", () ->
                assertEquals(200, response.getStatusCode(),
                        "Код ответа не совпал с ожидаемым. Ответ: " + responseBody));

        step("Проверка, что Имя/Фамилия не пустые", () -> {
            BookingItemById bookingItem = response.as(BookingItemById.class);
            assertThat(bookingItem.getFirstname()).isNotBlank();
            assertThat(bookingItem.getLastname()).isNotBlank();
        });


    }
}
package tests;

import io.qameta.allure.*;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import models.Pet;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Stream;

import static io.qameta.allure.Allure.step;
import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class TestPet {

    private static final String BASE_URL = "https://petstore.swagger.rv-school.ru/api/v3";
    private Integer petIdForCleanup;

    @BeforeEach
    public void setUp() {
        petIdForCleanup = null;
    }

    @Test
    @Feature("Pet")
    @Severity(SeverityLevel.CRITICAL)
    @Owner("roman shvets")
    @Description("Это описание теста: Удаление несуществующего животного")
    @Tag("pet")
    public void testDeleteNonExistentPet() {

        Response response = step("Отправить DELETE-запрос на удаление несуществующего питомца", () ->
                given()
                        .contentType(ContentType.JSON)
                        .header("Accept", "application/json")
                        .when()
                        .delete(BASE_URL + "/pet/9876"));

        String responseBody = response.getBody().asString();

        step("Проверить, что статус-код ответа == 200", () ->
                assertEquals(200, response.getStatusCode(),
                        "Код ответа не совпал с ожидаемым. Ответ: " + responseBody));

        step("Проверить, что текст ответа 'Pet deleted'", () ->
                assertEquals("Pet deleted", responseBody,
                        "Текст ответа не совпал с ожидаемым. Получен: " + responseBody));

    }

    @Test
    @Feature("Pet")
    @Severity(SeverityLevel.CRITICAL)
    @Owner("roman shvets")
    public void testUpdateNonexistentPet() {

        Pet pet = new Pet();
        pet.setId(9876);
        pet.setName("Non-existent Pet");
        pet.setStatus("available");

        Response response = step("Отправить PUT запрос на обновление несуществующего питомца", () ->
                given()
                        .contentType(ContentType.JSON)
                        .header("Accept", "application/json")
                        .body(pet)
                        .when()
                        .put(BASE_URL + "/pet"));

        String responseBody = response.getBody().asString();

        // 3. Проверяем код и текст
        step("Проверить, что статус-код ответа == 404", () ->
                assertEquals(404, response.getStatusCode(),
                        "Код ответа не совпал с ожидаемым. Ответ: " + responseBody));

        step("Проверить, что текст ответа 'Pet not found'", () ->
                assertEquals("Pet not found", responseBody,
                        "Текст ответа не совпал с ожидаемым. Получен: " + responseBody));
    }

    @Test
    @Feature("Pet")
    @Severity(SeverityLevel.NORMAL)
    @Owner("roman shvets")
    public void testGetNonexistentPet() {

        Response response = step("Отправить GET-запрос на получение несуществующего питомца", () ->
                given()
                        .contentType(ContentType.JSON)
                        .header("Accept", "application/json")
                        .when()
                        .get(BASE_URL + "/pet/9876"));

        String responseBody = response.getBody().asString();

        step("Проверить, что статус-код ответа == 404", () ->
                assertEquals(404, response.getStatusCode(),
                        "Код ответа не совпал с ожидаемым. Ответ: " + responseBody));

        step("Проверить, что текст ответа 'Pet not found'", () ->
                assertEquals("Pet not found", responseBody,
                        "Текст ответа не совпал с ожидаемым. Получен: " + responseBody));
    }

    // ПАРАМЕТРИЗОВАННЫЙ ТЕСТ НА ДОБАВЛЕНИЕ ПИТОМЦА
    @ParameterizedTest(name = "Создание питомца со статусом: {2} (id/name = {0}/{1})")
    @CsvSource({
            "Bobby, available, 200, ''",
            "Sharik, pending, 200, ''",
            "Alpha, sold, 200, ''",
            "Betta, unknown, 404, 'Invalid pet status'",
    })
    @Feature("Pet")
    @Severity(SeverityLevel.CRITICAL)
    @Owner("roman shvets")
    public void testAddNewPet(String name, String status, int respCode, String respMessage) {

        int petId = ThreadLocalRandom.current()
                .nextInt(1_000_000, Integer.MAX_VALUE);
        step("Сгенерирован случайный ID для тестирования -> " + petId);

        // Предусловие: такого питомца ещё нет.
        Response before = given()
                .accept(ContentType.JSON)
                .when()
                .get(BASE_URL + "/pet/" + petId);

        step("Проверка, что питомца с таким ID не существует", () ->
        assertEquals(404, before.getStatusCode(),
                "ID должен отсутствовать до создания (а он существует). ID: " + petId
                        + ", тело: " + before.asString())
        );

        Pet newPet = new Pet();
        newPet.setId(petId);
        newPet.setName(name);
        newPet.setStatus(status);
        newPet.setPhotoUrls(List.of("URL01", "URL02"));

        petIdForCleanup = petId;

        Response response = step("Отправка POST-запроса на создание нового питомца", () ->
                given()
                        .contentType(ContentType.JSON)
                        .accept(ContentType.JSON)
                        .body(newPet)
                        .when()
                        .post(BASE_URL + "/pet"));

        String responseBody = response.getBody().asString();

        step("Проверка, что статус-код ответа == " + respCode, () ->
                assertEquals(respCode, response.getStatusCode(),
                        "Код ответа не совпал с ожидаемым. Ответ: " + responseBody));

        if (respCode == 200) {
            step("Проверка параметров созданного питомца", () -> {
                Pet createdPet = response.as(Pet.class);
                assertEquals(newPet.getId(), createdPet.getId(), "id питомца не совпадает с ожидаемым");
                assertEquals(newPet.getName(), createdPet.getName(), "name питомца не совпадает с ожидаемым");
                assertEquals(newPet.getStatus(), createdPet.getStatus(), "status питомца не совпадает с ожидаемым");
            });
        } else {
            // Проверки для отклоненного создания питомца с несуществующим статусом
            Response after = given()
                    .accept(ContentType.JSON)
                    .when()
                    .get(BASE_URL + "/pet/" + petId);

            step("Перечень проверок для несозданного питомца со статусом = " + status, () ->
            assertAll(
                    () -> step("Проверка, что код ответа из тела также == 404", () ->
                            assertEquals(respCode, response.jsonPath().getInt("code"))),
                    () -> step("Проверка, что текст ответа из тела == 'Invalid pet status'", () ->
                            assertEquals(respMessage, response.jsonPath().getString("message"))),
                    () -> step("Проверка, что питомец не появился после отклоненного создания", () ->
                            assertEquals(respCode, after.getStatusCode(), "Питомец появился после отклонённого создания. ID: "
                                    + petId + ", тело GET: " + after.asString())))
            );
            petIdForCleanup = null; // чтобы не запускалась очистка в @AfterEach (питомец и так не создан)
        }
    }

    //ДАЛЕЕ - второй упрощенный вариант (для сохранения на будущее), когда параметры передаются через объект
    // Данные готовит отдельный статический метод - удобно, когда нужны объекты
    static Stream<Pet> petsToCreate() {
        Pet a = new Pet(); a.setId(1101); a.setName("Rex");  a.setStatus("available");
        Pet b = new Pet(); b.setId(1102); b.setName("Tom");  b.setStatus("sold");
        return Stream.of(a, b);
    }

    @ParameterizedTest(name = "Создание питомца {0}")
    @MethodSource("petsToCreate")
    public void testAddPetFromObject(Pet newPet) {
        Response response = given()
                .contentType(ContentType.JSON)
                .body(newPet)
                .when()
                .post(BASE_URL + "/pet");

        String responseBody = response.getBody().asString();

        step("Проверка, что статус-код ответа == 200", () ->
                assertEquals(200, response.getStatusCode(),
                        "Код ответа не совпал с ожидаемым. Ответ: " + responseBody));

        step("Проверка параметров созданного питомца", () -> {
            Pet createdPet = response.as(Pet.class);
            assertEquals(newPet.getId(), createdPet.getId(),"id питомца не совпадает с ожидаемым");
            assertEquals(newPet.getName(), createdPet.getName(),"name питомца не совпадает с ожидаемым");
            assertEquals(newPet.getStatus(), createdPet.getStatus(),"status питомца не совпадает с ожидаемым");
        });
    }

    @AfterEach
    public void clearing() {
        if (petIdForCleanup != null) {
            step("Очистка созданного питомца с ID = " + petIdForCleanup, () -> {
                    Response response = given()
                            .contentType(ContentType.JSON)
                            .header("Accept", "application/json")
                            .when()
                            .delete(BASE_URL + "/pet/" + petIdForCleanup);

            String responseBody = response.getBody().asString();

            step("Проверка, что статус-код ответа == 200", () ->
                    assertEquals(200, response.getStatusCode(),
                            "Код ответа не совпал с ожидаемым. Ответ: " + responseBody));
            });
            petIdForCleanup = null;
        }
    }
}

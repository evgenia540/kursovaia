package org.example.music_store;

import java.time.LocalDate;
import java.util.Scanner;

public class UserTestRunner {

    public static void main(String[] args) {
        System.out.println("тестирование");
        Scanner scanner = new Scanner(System.in);

        boolean exit = false;
        while (!exit) {
            System.out.println("1. Автоматические тесты (8 сценариев)");
            System.out.println("2. Выход");
            System.out.print("\nВаш выбор: ");

            String choice = scanner.nextLine();

            switch (choice) {
                case "1":
                    runAllAutomatedTests();
                    break;
                case "2":
                    exit = true;
                    System.out.println("\nЗавершение работы тестового раннера.");
                    break;
                default:
                    System.out.println("Неверный выбор. Попробуйте снова.");
            }

            if (!exit) {
                System.out.print("\nНажмите Enter для продолжения...");
                scanner.nextLine();
            }
        }

        scanner.close();
    }

    // АВТОМАТИЧЕСКИЕ ТЕСТЫ
    //Главный метод для запуска всех автоматических тестов.
    //  Создает массив результатов, выполняет тестовые сценарии и выводит сводку.
    private static void runAllAutomatedTests() {
        System.out.println("\n" + "═".repeat(60));
        System.out.println("АВТОМАТИЧЕСКОЕ ТЕСТИРОВАНИЕ (5 СЦЕНАРИЕВ)");
        System.out.println("═".repeat(60));

        TestResult[] results = new TestResult[8];

        results[1] = runTestCase1(); // Тест: невалидное имя с цифрами
        results[2] = runTestCase2(); // Тест: неверный формат телефона
        results[3] = runTestCase3(); // Тест: дубликат паспорта
        results[4] = runTestCase4(); // Тест: ИНН начинается с 00
        results[5] = runTestCase5(); // Тест: паспорт с серией 00

        printTestResults(results);
    }

    //ТЕСТОВЫЕ КЕЙСЫ

    //Тест 1: Проверяет валидацию имени, содержащего цифры.
     //Ожидается, что система отклонит пользователя с именем "Иван123 Иванов".

    private static TestResult runTestCase1() {
        System.out.println("\n ТЕСТ 1: Невалидное имя (с цифрами)");
        User user = createUser(
                "Иван123 Иванов",
                LocalDate.of(1990, 5, 15),
                "ivanov@example.com",
                "+7-912-345-67-89",
                "123456789012",
                "4510123457"
        );

        ValidationResult result = validateUser(user);
        boolean passed = !result.isValid() && result.getErrors().contains("Полное имя");
        String message = passed ?
                "Имя с цифрами правильно отклонено" :
                "Ожидалась ошибка валидации имени";

        return new TestResult("TC-002", "Невалидное имя", passed, message);
    }


    //Тест 2: Проверяет формат телефонного номера.
    // Ожидается формат +7-XXX-XXX-XX-XX. Предоставляется номер без дефисов.

    private static TestResult runTestCase2() {
        System.out.println("\n ТЕСТ 2: Неверный формат телефона");

        User user = createUser(
                "Сидоров Сидор Сидорович",
                LocalDate.of(1985, 8, 20),
                "sidorov@example.com",
                "89123456789", // Неверный формат (без +7-)
                "123456789014",
                "4510123459"
        );

        ValidationResult result = validateUser(user);
        boolean passed = !result.isValid() && result.getErrors().contains("Телефон");
        String message = passed ?
                "Неверный формат телефона правильно отклонен" :
                "Ожидалась ошибка формата телефона";

        return new TestResult("TC-004", "Неверный телефон", passed, message);
    }

    //Тест 3: Проверяет уникальность паспортного номера.
    // Имитирует регистрацию паспорта, затем попытку создать пользователя с тем же номером.

    private static TestResult runTestCase3() {
        System.out.println("\n ТЕСТ 3: Дубликат паспорта");
        String duplicatePassport = "4510123460";
        registerPassport(duplicatePassport);
        User user = createUser(
                "Смирнова Ольга Петровна",
                LocalDate.of(1992, 11, 25),
                "smirnova@example.com",
                "+7-912-345-67-91",
                "123456789015",
                duplicatePassport
        );

        ValidationResult result = validateUser(user);
        boolean passed = !result.isValid() && result.getErrors().contains("уже существует");
        String message = passed ?
                "Дубликат паспорта правильно отклонен" :
                "Ожидалась ошибка дубликата паспорта";

        clearPassportDatabase(); // Очистка имитационной базы после теста
        return new TestResult("TC-005", "Дубликат паспорта", passed, message);
    }

    //Тест 4: Проверяет, что ИНН не должен начинаться с "00".
    private static TestResult runTestCase4() {
        System.out.println("\n ТЕСТ 4: ИНН начинается с 00");

        User user = createUser(
                "Новиков Дмитрий Сергеевич",
                LocalDate.of(1988, 7, 30),
                "novikov@example.com",
                "+7-912-345-67-92",
                "001234567890", // ИНН начинается с 00
                "4510123461"
        );

        ValidationResult result = validateUser(user);
        boolean passed = !result.isValid() && result.getErrors().contains("ИНН");
        String message = passed ?
                "ИНН с 00 правильно отклонен" :
                "Ожидалась ошибка валидации ИНН";

        return new TestResult("TC-006", "ИНН с 00", passed, message);
    }

    //Тест 5: Проверяет, что серия паспорта (первые две цифры) не равна "00"
    private static TestResult runTestCase5() {
        System.out.println("\n ТЕСТ 5: Паспорт с серией 00");
        User user = createUser(
                "Гордеев Максим Андреевич",
                LocalDate.of(1995, 9, 14),
                "gordeev@example.com",
                "+7-912-345-67-93",
                "123456789016",
                "0012345678" // Паспорт с серией 00
        );

        ValidationResult result = validateUser(user);
        boolean passed = !result.isValid() && result.getErrors().contains("Паспорт");
        String message = passed ?
                "Паспорт с серией 00 правильно отклонен" :
                "Ожидалась ошибка валидации паспорта";

        return new TestResult("TC-007", "Паспорт серия 00", passed, message);
    }

    //ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ
    //Создает объект User с заданными параметрами.
    //Использует вспомогательные методы для разбиения полного имени на части.
    private static User createUser(String fullName, LocalDate birthDate,
                                   String email, String phone, String inn, String passportNumber) {
        User user = new User(0, "test_user", "password123",
                extractLastName(fullName),
                extractFirstName(fullName),
                extractMiddleName(fullName),
                phone, 2);
        user.setFullName(fullName);
        user.setBirthDate(birthDate);
        user.setEmail(email);
        user.setInn(inn);
        user.setPassportNumber(passportNumber);
        return user;
    }

    //Извлекает фамилию из полного имени (первое слово)
    private static String extractLastName(String fullName) {
        String[] parts = fullName.split(" ");
        return parts.length > 0 ? parts[0] : "";
    }

    //Извлекает имя из полного имени

    private static String extractFirstName(String fullName) {
        String[] parts = fullName.split(" ");
        return parts.length > 1 ? parts[1] : "";
    }

    //Извлекает отчество из полного имени (третье слово, если есть).
    private static String extractMiddleName(String fullName) {
        String[] parts = fullName.split(" ");
        return parts.length > 2 ? parts[2] : "";
    }

    //Выводит итоговые результаты тестирования в табличном формате.
    // Подсчитывает количество пройденных и не пройденных тестов, вычисляет процент успешности.

    private static void printTestResults(TestResult[] results) {
        System.out.println("\n" + "═".repeat(60));
        System.out.println("ИТОГОВЫЕ РЕЗУЛЬТАТЫ ТЕСТИРОВАНИЯ");
        System.out.println("═".repeat(60));

        int passed = 0;
        int failed = 0;

        for (TestResult result : results) {
            if (result == null) continue; // Пропуск null-элементов (например, results[0])
            System.out.printf("\n%s | %-25s | %s%n",
                    result.passed ? "✅" : "❌",
                    result.testName,
                    result.message);

            if (result.passed) passed++;
            else failed++;
        }

        System.out.println("\n" + "─".repeat(40));
        System.out.println("СТАТИСТИКА:");
        System.out.println("Всего тестов: " + (passed + failed));
        System.out.println("Пройдено: " + passed + " ✅");
        System.out.println("Не пройдено: " + failed + " ❌");
        System.out.println("Успешность: " + ((passed + failed) > 0 ? (passed * 100 / (passed + failed)) : 0) + "%");

        if (failed == 0) {
            System.out.println("\n🎉 ВСЕ ТЕСТЫ ПРОЙДЕНЫ УСПЕШНО!");
        }
    }

    // ==================== ПРОСТАЯ ИМИТАЦИЯ ВАЛИДАТОРА

    /**
     * Имитирует валидацию пользователя, проверяя все поля по заданным правилам.
     * Возвращает объект ValidationResult с результатами проверки.
     */
    private static ValidationResult validateUser(User user) {
        ValidationResult result = new ValidationResult();

        // Валидация полного имени
        if (user.getFullName() == null || user.getFullName().isEmpty()) {
            result.addError("Полное имя обязательно");
        } else if (user.getFullName().length() > 40) {
            result.addError("Имя слишком длинное (макс. 40 символов)");
        } else if (user.getFullName().matches(".*\\d.*")) { // Проверка на наличие цифр
            result.addError("Полное имя не должно содержать цифры");
        }

        // Валидация даты рождения и возраста
        if (user.getBirthDate() == null) {
            result.addError("Дата рождения обязательна");
        } else {
            int age = java.time.Period.between(user.getBirthDate(), LocalDate.now()).getYears();
            if (age < 16) {
                result.addError("Возраст должен быть не менее 16 лет");
            }
        }

        // Валидация email
        if (user.getEmail() == null || !user.getEmail().matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            result.addError("Неверный формат email");
        } else if (user.getEmail().length() > 64) {
            result.addError("Email слишком длинный (макс. 64 символа)");
        }

        // Валидация телефона (строгий формат +7-XXX-XXX-XX-XX)
        if (user.getPhone() == null || !user.getPhone().matches("^\\+7-\\d{3}-\\d{3}-\\d{2}-\\d{2}$")) {
            result.addError("Телефон должен быть в формате +7-XXX-XXX-XX-XX");
        }

        // Валидация ИНН (12 цифр, не начинается с 00)
        if (user.getInn() == null || !user.getInn().matches("\\d{12}")) {
            result.addError("ИНН должен содержать 12 цифр");
        } else if (user.getInn().startsWith("00")) {
            result.addError("ИНН не должен начинаться с 00");
        }

        // Валидация паспорта (10 цифр, серия не 00)
        if (user.getPassportNumber() == null || !user.getPassportNumber().matches("\\d{10}")) {
            result.addError("Паспорт должен содержать 10 цифр");
        } else if (user.getPassportNumber().startsWith("00")) {
            result.addError("Неверная серия паспорта (серия 01-99)");
        }

        return result;
    }

    //Имитирует регистрацию паспорта в системе
    private static void registerPassport(String passportNumber) {
        System.out.println("Паспорт " + passportNumber + " зарегистрирован в системе");
    }

    //Имитирует очистку базы паспортов
    private static void clearPassportDatabase() {
        System.out.println("База паспортов очищена");
    }

    //ВСПОМОГАТЕЛЬНЫЕ КЛАССЫ
    //Класс для хранения результатов одного теста.
    static class TestResult {
        String testId;
        String testName;
        boolean passed;
        String message;

        TestResult(String testId, String testName, boolean passed, String message) {
            this.testId = testId;
            this.testName = testName;
            this.passed = passed;
            this.message = message;
        }
    }

    //Класс для хранения результатов валидации.
    //  Содержит флаг валидности и список ошибок в виде строки.
    static class ValidationResult {
        private boolean valid = true;
        private final StringBuilder errors = new StringBuilder();

        public void addError(String error) {
            valid = false;
            if (errors.length() > 0) errors.append("\n");
            errors.append("• ").append(error);
        }

        public boolean isValid() {
            return valid;
        }

        public String getErrors() {
            return errors.toString();
        }
    }
}
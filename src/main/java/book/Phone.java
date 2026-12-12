package book;

/** Телефон с типом и исходным форматом записи. */
public record Phone(String type, String number) {
    /** Проверяет тип и номер при создании телефона. */
    public Phone {
        type = type.strip();
        number = number.strip();
        if (type.isEmpty() || type.length() > 50) {
            throw new IllegalArgumentException("Введите тип телефона (до 50 символов).");
        }
        if (number.length() > 60 || !number.matches("\\+?[0-9() .-]+")
                || !digits(number).matches("[0-9]{3,15}")) {
            throw new IllegalArgumentException("Введите от 3 до 15 цифр. Допустимы + в начале, пробелы, точки, скобки и дефисы.");
        }
    }

    /** Оставляет цифры для сравнения номеров. */
    static String digits(String value) {
        return value.replaceAll("[^0-9]", "");
    }
}

package book;

import java.util.List;

/** Карточка абонента с одним или несколькими телефонами. */
public record Contact(String name, List<Phone> phones) {
    /** Нормализует ФИО и проверяет список телефонов. */
    public Contact {
        name = name.strip().replaceAll("\\s+", " ");
        phones = List.copyOf(phones);
        if (name.isBlank() || name.length() > 200) {
            throw new IllegalArgumentException("Введите ФИО (до 200 символов).");
        }
        if (phones.isEmpty() || phones.size() > 100) {
            throw new IllegalArgumentException("У абонента должно быть от 1 до 100 телефонов.");
        }
        long unique = phones.stream().map(p -> Phone.digits(p.number())).distinct().count();
        if (unique != phones.size()) {
            throw new IllegalArgumentException("В карточке дважды указан один и тот же номер.");
        }
    }
}

package book;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class DirectoryTest {
    private final Contact anna = new Contact("  Анна   Белова ", List.of(
            new Phone("Домашний", "123-45"), new Phone("Сотовый", "+7 (900) 123-45-67")));
    private final Contact ivan = new Contact("Иван Волков", List.of(new Phone("Факс", "999-00")));
    private final List<Contact> contacts = List.of(ivan, anna);

    @Test void normalizesName() {
        assertEquals("Анна Белова", anna.name());
    }

    @Test void findsPartialNameIgnoringCase() {
        assertEquals(List.of(anna), Directory.search(contacts, "бЕЛ", false));
    }

    @Test void findsSecondPhoneWithDifferentFormatting() {
        assertEquals(List.of(anna), Directory.search(contacts, "900123-45", false));
    }

    @Test void sortsBothWays() {
        assertEquals(List.of(anna, ivan), Directory.search(contacts, "", false));
        assertEquals(List.of(ivan, anna), Directory.search(contacts, "", true));
    }

    @Test void reportsNoMatches() {
        assertTrue(Directory.search(contacts, "Сидоров", false).isEmpty());
    }

    @Test void rejectsMissingFieldsAndInvalidPhone() {
        assertThrows(IllegalArgumentException.class, () -> new Contact("  ", anna.phones()));
        assertThrows(IllegalArgumentException.class, () -> new Contact("Абонент", List.of()));
        assertThrows(IllegalArgumentException.class, () -> new Phone("", "123"));
        assertThrows(IllegalArgumentException.class, () -> new Phone("Факс", "12a34"));
    }

    @Test void rejectsEquivalentPhoneTwice() {
        assertThrows(IllegalArgumentException.class, () -> new Contact("Абонент",
                List.of(new Phone("Факс", "12345"), new Phone("Рабочий", "123-45"))));
    }
}

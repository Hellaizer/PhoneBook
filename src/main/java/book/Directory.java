package book;

import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Операции поиска и сортировки без изменения базы. */
final class Directory {
    /** Возвращает карточки, подходящие под запрос, в русском алфавитном порядке или наоборот. */
    static List<Contact> search(List<Contact> contacts, String query, boolean reverse) {
        String text = query.strip().toLowerCase(Locale.ROOT);
        String digits = text.matches("[+0-9() .-]+") ? Phone.digits(text) : "";
        Collator russian = Collator.getInstance(Locale.forLanguageTag("ru"));
        russian.setStrength(Collator.SECONDARY);
        Comparator<Contact> byName = Comparator.comparing(Contact::name, russian);
        return contacts.stream()
                .filter(c -> c.name().toLowerCase(Locale.ROOT).contains(text)
                        || (!digits.isEmpty() && c.phones().stream()
                        .anyMatch(p -> Phone.digits(p.number()).contains(digits))))
                .sorted(reverse ? byName.reversed() : byName)
                .toList();
    }
}

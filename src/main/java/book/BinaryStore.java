package book;

import java.io.*;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;

/** Файл с сигнатурой, версией, счётчиками записей и строками в modified UTF-8. */
final class BinaryStore {
    private static final int MAGIC = 0x50424F4B;
    private static final int VERSION = 1;
    private static final int MAX_CONTACTS = 100_000;
    private final Path file;

    /** Выбирает файл справочника. */
    BinaryStore(Path file) {
        this.file = file.toAbsolutePath();
    }

    /** Загружает все записи. Отсутствие файла означает первый запуск. */
    List<Contact> load() throws IOException {
        if (Files.notExists(file)) return List.of();
        try (var in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
            if (in.readInt() != MAGIC || in.readInt() != VERSION) {
                throw new IOException("Неизвестный формат базы.");
            }
            int count = readCount(in, 0, MAX_CONTACTS);
            var records = new ArrayList<Contact>();
            for (int i = 0; i < count; i++) records.add(readContact(in));
            if (in.read() != -1) throw new IOException("Обнаружены лишние данные в конце базы.");
            return records;
        } catch (EOFException | IllegalArgumentException ex) {
            throw new IOException("Запись в базе повреждена или файл неполный.", ex);
        }
    }

    /** Читает счётчик с проверкой допустимого диапазона. */
    private int readCount(DataInputStream in, int min, int max) throws IOException {
        int count = in.readInt();
        if (count < min || count > max) throw new IOException("Некорректное число записей.");
        return count;
    }

    /** Читает ФИО и все телефоны одного абонента. */
    private Contact readContact(DataInputStream in) throws IOException {
        String name = in.readUTF();
        int count = readCount(in, 1, 100);
        var phones = new ArrayList<Phone>();
        for (int i = 0; i < count; i++) phones.add(new Phone(in.readUTF(), in.readUTF()));
        return new Contact(name, phones);
    }

    /** Записывает новую версию во временный файл, затем заменяет базу. */
    void save(List<Contact> contacts) throws IOException {
        if (contacts.size() > MAX_CONTACTS) throw new IOException("Достигнут предел числа абонентов.");
        Files.createDirectories(file.getParent());
        Path temp = Files.createTempFile(file.getParent(), "phonebook-", ".tmp");
        try {
            try (var out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(temp)))) {
                out.writeInt(MAGIC);
                out.writeInt(VERSION);
                out.writeInt(contacts.size());
                for (Contact contact : contacts) writeContact(out, contact);
            }
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    /** Записывает поля одной карточки в порядке, ожидаемом при чтении. */
    private void writeContact(DataOutputStream out, Contact contact) throws IOException {
        out.writeUTF(contact.name());
        out.writeInt(contact.phones().size());
        for (Phone phone : contact.phones()) {
            out.writeUTF(phone.type());
            out.writeUTF(phone.number());
        }
    }
}

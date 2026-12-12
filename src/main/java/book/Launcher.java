package book;

import javafx.application.Application;

/** Точка входа для запуска из JAR. */
public final class Launcher {
    /** Передаёт управление графическому приложению. */
    public static void main(String[] args) {
        Application.launch(PhoneBookApp.class, args);
    }
}

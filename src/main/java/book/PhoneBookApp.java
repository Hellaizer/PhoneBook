package book;

import javafx.application.Application;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;

/** Главное окно справочника и обработчики пользовательских действий. */
public final class PhoneBookApp extends Application {
    private static final Logger LOG = LogManager.getLogger(PhoneBookApp.class);
    private final Path folder = Path.of(System.getProperty("user.home"), ".phonebook");
    private final BinaryStore store = new BinaryStore(folder.resolve("contacts.bin"));
    private final ListView<Contact> people = new ListView<>();
    private final TableView<Phone> phones = new TableView<>();
    private final TextField query = new TextField();
    private final ComboBox<String> order = new ComboBox<>();
    private final Label count = new Label();
    private final BorderPane root = new BorderPane();
    private List<Contact> contacts = List.of();
    private Stage stage;
    private FileChannel lockChannel;
    private FileLock lock;

    /** Загружает базу и открывает окно, если удалось получить доступ. */
    @Override public void start(Stage primary) {
        stage = primary;
        try {
            Files.createDirectories(folder);
            lockChannel = FileChannel.open(folder.resolve("contacts.lock"),
                    StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            lock = lockChannel.tryLock();
            if (lock == null) throw new IOException("Справочник уже открыт в другом окне.");
            contacts = store.load();
        } catch (IOException | SecurityException ex) {
            report("Не удалось открыть справочник", ex);
            javafx.application.Platform.exit();
            return;
        }
        root.setPadding(new Insets(16));
        root.setTop(toolbar());
        root.setCenter(directoryView());
        root.setBottom(actions());
        stage.setTitle("Телефонный справочник");
        stage.setScene(new Scene(root, 920, 550));
        stage.setMinWidth(690);
        stage.setMinHeight(400);
        refresh(null);
        stage.show();
        LOG.info("Справочник открыт. Карточек: {}", contacts.size());
    }

    /** Создаёт строку поиска, сортировку и выбор масштаба. */
    private VBox toolbar() {
        var title = new Label("Телефонный справочник");
        title.setStyle("-fx-font-size: 1.65em; -fx-font-weight: bold; -fx-text-fill: #164b53;");
        query.setPromptText("ФИО или номер телефона");
        query.textProperty().addListener((o, a, b) -> refresh(selected()));
        order.getItems().addAll("А → Я", "Я → А");
        order.getSelectionModel().selectFirst();
        order.setOnAction(e -> refresh(selected()));
        var zoom = new ComboBox<Integer>();
        zoom.getItems().addAll(75, 100, 125, 150);
        zoom.setValue(100);
        zoom.valueProperty().addListener((o, a, b) -> root.setStyle("-fx-font-size: " + (14 * b / 100.0) + "px;"));
        root.setStyle("-fx-font-size: 14px;");
        var bar = new HBox(8, query, new Label("ФИО"), order, new Label("Масштаб, %"), zoom);
        bar.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        HBox.setHgrow(query, Priority.ALWAYS);
        var top = new VBox(10, title, bar);
        top.setPadding(new Insets(0, 0, 12, 0));
        return top;
    }

    /** Отображает список абонентов и отдельную таблицу телефонов выбранного человека. */
    private SplitPane directoryView() {
        people.setPlaceholder(new Label("Абоненты не найдены"));
        people.setCellFactory(view -> new ListCell<>() {
            /** Показывает только ФИО в строке списка. */
            @Override protected void updateItem(Contact contact, boolean empty) {
                super.updateItem(contact, empty);
                setText(empty || contact == null ? null : contact.name());
            }
        });
        people.getSelectionModel().selectedItemProperty().addListener((o, a, b) ->
                phones.getItems().setAll(b == null ? List.of() : b.phones()));
        var type = new TableColumn<Phone,String>("Тип");
        type.setCellValueFactory(row -> new ReadOnlyStringWrapper(row.getValue().type()));
        var number = new TableColumn<Phone,String>("Номер телефона");
        number.setCellValueFactory(row -> new ReadOnlyStringWrapper(row.getValue().number()));
        phones.getColumns().add(type);
        phones.getColumns().add(number);
        phones.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        phones.setPlaceholder(new Label("Выберите абонента"));
        var pane = new SplitPane(people, phones);
        pane.setDividerPositions(0.47);
        return pane;
    }

    /** Создаёт кнопки управления карточками и счётчик результатов. */
    private HBox actions() {
        var add = new Button("Добавить");
        var edit = new Button("Изменить");
        var remove = new Button("Удалить");
        edit.disableProperty().bind(people.getSelectionModel().selectedItemProperty().isNull());
        remove.disableProperty().bind(edit.disableProperty());
        add.setOnAction(e -> editContact(null));
        edit.setOnAction(e -> editContact(selected()));
        remove.setOnAction(e -> deleteContact());
        var spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        var bar = new HBox(8, add, edit, remove, spacer, count);
        bar.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        bar.setPadding(new Insets(12, 0, 0, 0));
        return bar;
    }

    /** Возвращает текущую карточку в списке. */
    private Contact selected() {
        return people.getSelectionModel().getSelectedItem();
    }

    /** Перестраивает выдачу и по возможности восстанавливает выделение. */
    private void refresh(Contact preferred) {
        var matches = Directory.search(contacts, query.getText(), order.getSelectionModel().getSelectedIndex() == 1);
        people.getItems().setAll(matches);
        for (int i = 0; i < matches.size(); i++) {
            if (matches.get(i) == preferred) {
                people.getSelectionModel().select(i);
                people.scrollTo(i);
                break;
            }
        }
        if (selected() == null) people.getSelectionModel().selectFirst();
        count.setText("Показано " + matches.size() + " из " + contacts.size());
    }

    /** Находит именно выделенную карточку, в том числе среди полных тёзок. */
    private int indexOf(Contact target) {
        for (int i = 0; i < contacts.size(); i++) {
            if (contacts.get(i) == target) return i;
        }
        throw new IllegalStateException("Карточка отсутствует в списке.");
    }

    /** Добавляет или изменяет карточку после подтверждения формы. */
    private void editContact(Contact previous) {
        new ContactEditor().show(stage, previous, root.getStyle()).ifPresent(contact -> {
            var next = new ArrayList<>(contacts);
            if (previous == null) next.add(contact);
            else next.set(indexOf(previous), contact);
            persist(next, contact);
        });
    }

    /** Удаляет выбранную карточку после подтверждения. */
    private void deleteContact() {
        Contact target = selected();
        var yes = new ButtonType("Удалить", ButtonBar.ButtonData.OK_DONE);
        var cancel = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);
        var dialog = new Alert(Alert.AlertType.CONFIRMATION, target.name(), yes, cancel);
        dialog.initOwner(stage);
        dialog.setHeaderText("Удалить абонента и все его телефоны?");
        if (dialog.showAndWait().orElse(cancel) == yes) {
            var next = new ArrayList<>(contacts);
            next.remove(indexOf(target));
            persist(next, null);
        }
    }

    /** Обновляет модель и экран только после успешной записи на диск. */
    private void persist(List<Contact> next, Contact focus) {
        try {
            store.save(next);
            contacts = next;
            if (focus != null) query.clear();
            refresh(focus);
            LOG.info("База сохранена. Карточек: {}", contacts.size());
        } catch (IOException | SecurityException ex) {
            report("Не удалось сохранить изменения", ex);
        }
    }

    /** Показывает пользователю причину сбоя и сохраняет детали в журнале. */
    private void report(String message, Exception ex) {
        LOG.error(message, ex);
        var alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Телефонный справочник");
        alert.setHeaderText(message);
        alert.setContentText(ex.getLocalizedMessage() + "\nПапка базы: " + folder);
        alert.showAndWait();
    }

    /** Освобождает блокировку при выходе. */
    @Override public void stop() throws IOException {
        try {
            if (lock != null) lock.release();
        } finally {
            if (lockChannel != null) lockChannel.close();
        }
    }
}

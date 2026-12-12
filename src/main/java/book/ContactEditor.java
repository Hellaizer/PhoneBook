package book;

import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Диалог для новой и существующей карточки. */
final class ContactEditor {
    private final TextField name = new TextField();
    private final VBox rows = new VBox(8);
    private final List<PhoneRow> fields = new ArrayList<>();
    private final Label error = new Label();

    /** Создаёт строку ввода типа и номера с возможностью удаления. */
    private void addRow(String type, String number) {
        var types = new ComboBox<String>();
        types.getItems().addAll("Сотовый", "Домашний", "Рабочий", "Факс", "Другой");
        types.setEditable(true);
        types.setValue(type);
        types.getEditor().setText(type);
        var value = new TextField(number);
        value.setPromptText("+7 (900) 123-45-67");
        var remove = new Button("Убрать");
        var row = new HBox(8, types, value, remove);
        HBox.setHgrow(value, Priority.ALWAYS);
        var input = new PhoneRow(types, value);
        fields.add(input);
        rows.getChildren().add(row);
        remove.setOnAction(e -> {
            fields.remove(input);
            rows.getChildren().remove(row);
        });
    }

    /** Открывает форму и возвращает карточку только после успешной проверки. */
    Optional<Contact> show(Window owner, Contact existing, String scale) {
        var dialog = new Dialog<Contact>();
        dialog.initOwner(owner);
        dialog.setResizable(true);
        dialog.setTitle(existing == null ? "Новый абонент" : "Редактирование абонента");
        name.setPromptText("Фамилия Имя Отчество");
        if (existing == null) addRow("Сотовый", "");
        else {
            name.setText(existing.name());
            existing.phones().forEach(p -> addRow(p.type(), p.number()));
        }
        var pane = dialog.getDialogPane();
        pane.setContent(form());
        pane.setStyle(scale);
        var save = new ButtonType("Сохранить", ButtonBar.ButtonData.OK_DONE);
        var cancel = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);
        pane.getButtonTypes().addAll(save, cancel);
        pane.lookupButton(save).addEventFilter(ActionEvent.ACTION, event -> {
            try {
                readContact();
            } catch (IllegalArgumentException ex) {
                error.setText(ex.getMessage());
                event.consume();
            }
        });
        dialog.setResultConverter(button -> button == save ? readContact() : null);
        return dialog.showAndWait();
    }

    /** Создаёт прокручиваемую область со всеми телефонами. */
    private VBox form() {
        var list = new ScrollPane(rows);
        list.setFitToWidth(true);
        list.setPrefViewportHeight(150);
        list.setPrefViewportWidth(510);
        var add = new Button("+ Ещё телефон");
        add.setOnAction(e -> addRow("Сотовый", ""));
        error.setWrapText(true);
        error.setStyle("-fx-text-fill: #a52b32;");
        var form = new VBox(9, new Label("ФИО абонента"), name,
                new Label("Телефоны"), list, add, error);
        form.setPadding(new Insets(8));
        return form;
    }

    /** Собирает текущие значения полей. */
    private Contact readContact() {
        return new Contact(name.getText(), fields.stream().map(PhoneRow::phone).toList());
    }

    /** Пара связанных полей одной строки. */
    private record PhoneRow(ComboBox<String> type, TextField number) {
        /** Читает введённый или выбранный тип и номер. */
        Phone phone() {
            return new Phone(type.getEditor().getText(), number.getText());
        }
    }
}

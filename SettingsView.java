package org.example.ui.admin.View;

import java.io.File;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import org.example.backend.uiBackend.AppSettings;

public class SettingsView extends BorderPane {

    private Button saveBtn;

    private Slider timeoutSlider;

    private Label bgFileLabel;
    private ImageView bgPreview;

    private int pendingTimeout;
    private String pendingBackgroundPath;

    private boolean dirty = false;

    public SettingsView(Runnable backToDashboard, Runnable openWelcomeEditor) {
        getStylesheets().add(
                getClass().getResource("/CSS_Styling/Admin/AdminViews/SettingsView.css").toExternalForm()
        );
        pendingTimeout = AppSettings.getTimeoutSeconds();
        pendingBackgroundPath = AppSettings.getBackgroundPath();

        getStyleClass().add("settings-root");

        setPadding(new Insets(30));

        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);

        Label pageTitle = new Label("Inställningar");
        pageTitle.getStyleClass().add("settings-page-title");

        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);

        header.getChildren().addAll(pageTitle, headerSpacer);
        setTop(header);

        VBox content = new VBox(22);
        content.setPadding(new Insets(10, 0, 10, 0));
        content.getStyleClass().add("settings-content");

        content.getChildren().add(welcomeCard(openWelcomeEditor));
        content.getChildren().add(timeoutCard());
        content.getChildren().add(backgroundCard());

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.getStyleClass().add("settings-scroll");

        setCenter(scroll);

        saveBtn = new Button("Spara inställningar");
        saveBtn.getStyleClass().add("settings-save-button-disabled");
        saveBtn.setDisable(true);

        saveBtn.setOnAction(e -> {
            AppSettings.setTimeoutSeconds(pendingTimeout);
            AppSettings.setBackgroundPath(pendingBackgroundPath);
            setDirty(false);
        });

        HBox footer = new HBox(saveBtn);
        footer.setPadding(new Insets(20, 0, 0, 0));
        footer.setAlignment(Pos.CENTER);
        footer.getStyleClass().add("settings-footer");

        setBottom(footer);
    }

    private VBox welcomeCard(Runnable openWelcomeEditor) {
        VBox card = cardBase();

        HBox row = new HBox(14);
        row.setAlignment(Pos.CENTER_LEFT);

        StackPane icon = iconBox("🏠", "settings-icon-home");

        VBox texts = new VBox(6);

        Label t = new Label("Välkomstsida");
        t.getStyleClass().add("settings-card-title");

        Label s = new Label("Redigera innehållet som visas på välkomstsidan i kiosken");
        s.getStyleClass().add("settings-card-subtitle");

        texts.getChildren().addAll(t, s);
        HBox.setHgrow(texts, Priority.ALWAYS);

        row.getChildren().addAll(icon, texts);

        Button editBtn = new Button("Redigera välkomstsida");
        editBtn.getStyleClass().add("settings-action-button");
        editBtn.setOnAction(e -> openWelcomeEditor.run());

        card.getChildren().addAll(row, editBtn);
        return card;
    }

    private VBox timeoutCard() {
        VBox card = cardBase();

        HBox row = new HBox(14);
        row.setAlignment(Pos.CENTER_LEFT);

        StackPane icon = iconBox("⏱", "settings-icon-timeout");

        VBox texts = new VBox(6);

        Label t = new Label("Timeout");
        t.getStyleClass().add("settings-card-title");

        Label s = new Label("Antal sekunder innan kiosken återgår till startsidan");
        s.getStyleClass().add("settings-card-subtitle");

        texts.getChildren().addAll(t, s);

        row.getChildren().addAll(icon, texts);

        HBox controls = new HBox(14);
        controls.setAlignment(Pos.CENTER_LEFT);
        controls.setPadding(new Insets(10, 0, 0, 0));

        timeoutSlider = new Slider(10, 180, pendingTimeout);
        timeoutSlider.setBlockIncrement(5);
        timeoutSlider.setMajorTickUnit(10);
        timeoutSlider.setMinorTickCount(0);
        timeoutSlider.setSnapToTicks(true);
        timeoutSlider.setMaxWidth(Double.MAX_VALUE);
        timeoutSlider.getStyleClass().add("settings-slider");
        HBox.setHgrow(timeoutSlider, Priority.ALWAYS);

        TextField timeoutField = new TextField(String.valueOf(pendingTimeout));
        timeoutField.getStyleClass().add("settings-timeout-field");
        timeoutField.setPrefWidth(70);
        timeoutField.setAlignment(Pos.CENTER);

        timeoutField.setTextFormatter(new TextFormatter<String>(c -> {
            String n = c.getControlNewText();
            if (n.isEmpty()) return c;
            return n.matches("\\d{0,3}") ? c : null;
        }));

        Label sec = new Label("sek");
        sec.getStyleClass().add("settings-timeout-unit");

        StackPane pill = new StackPane(new HBox(8, timeoutField, sec));
        pill.getStyleClass().add("settings-timeout-pill");

        ((HBox) pill.getChildren().get(0)).setAlignment(Pos.CENTER);

        timeoutSlider.valueProperty().addListener((obs, o, n) -> {
            int v = (int) Math.round(n.doubleValue());
            if (v != pendingTimeout) {
                pendingTimeout = v;
                if (!timeoutField.getText().equals(String.valueOf(v))) {
                    timeoutField.setText(String.valueOf(v));
                }
                setDirty(true);
            }
        });

        timeoutField.textProperty().addListener((obs, o, n) -> {
            if (n == null || n.isBlank()) return;
            int v = Integer.parseInt(n);
            if (v < 10) v = 10;
            if (v > 180) v = 180;

            if (v != pendingTimeout) {
                pendingTimeout = v;
                if ((int) Math.round(timeoutSlider.getValue()) != v) {
                    timeoutSlider.setValue(v);
                }
                setDirty(true);
            }
        });

        timeoutField.focusedProperty().addListener((obs, was, is) -> {
            if (!is) {
                String n = timeoutField.getText();
                if (n == null || n.isBlank()) {
                    timeoutField.setText(String.valueOf(pendingTimeout));
                    return;
                }
                int v = Integer.parseInt(n);
                if (v < 10) v = 10;
                if (v > 180) v = 180;
                if (!timeoutField.getText().equals(String.valueOf(v))) {
                    timeoutField.setText(String.valueOf(v));
                }
            }
        });

        controls.getChildren().addAll(timeoutSlider, pill);

        card.getChildren().addAll(row, controls);
        return card;
    }

    private VBox backgroundCard() {
        VBox card = cardBase();

        HBox row = new HBox(14);
        row.setAlignment(Pos.CENTER_LEFT);

        StackPane icon = iconBox("🖼", "settings-icon-background");

        VBox texts = new VBox(6);

        Label t = new Label("Byt bakgrund");
        t.getStyleClass().add("settings-card-title");

        Label s = new Label("Välj en bakgrundsbild som sparas i projektet");
        s.getStyleClass().add("settings-card-subtitle");

        texts.getChildren().addAll(t, s);

        row.getChildren().addAll(icon, texts);

        HBox pickRow = new HBox(12);
        pickRow.setAlignment(Pos.CENTER_LEFT);
        pickRow.setPadding(new Insets(10, 0, 0, 0));

        bgFileLabel = new Label(
                pendingBackgroundPath == null || pendingBackgroundPath.isBlank()
                        ? "Ingen vald fil"
                        : pendingBackgroundPath
        );
        bgFileLabel.getStyleClass().add("settings-file-label");

        bgFileLabel.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(bgFileLabel, Priority.ALWAYS);

        Button pick = new Button("Välj fil");
        pick.getStyleClass().add("settings-action-button");
        pick.setOnAction(e -> chooseBackgroundFile());

        pickRow.getChildren().addAll(bgFileLabel, pick);

        bgPreview = new ImageView();
        bgPreview.setFitWidth(640);
        bgPreview.setFitHeight(160);
        bgPreview.setPreserveRatio(true);
        bgPreview.setSmooth(true);
        bgPreview.getStyleClass().add("settings-preview");

        refreshBackgroundPreview();

        card.getChildren().addAll(row, pickRow, bgPreview);
        return card;
    }

    private void chooseBackgroundFile() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Välj bakgrundsbild");
        fc.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg")
        );

        Stage stage = stageFromThis();
        File f = fc.showOpenDialog(stage);
        if (f == null) return;

        try {
            String fileName = f.getName();

            pendingBackgroundPath = "/Bilder/" + fileName;

            bgFileLabel.setText(fileName);
            refreshBackgroundPreview();
            setDirty(true);

        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }


    private void refreshBackgroundPreview() {
        if (pendingBackgroundPath == null || pendingBackgroundPath.isBlank()) {
            bgPreview.setImage(null);
            return;
        }

        try {
            Image img = new Image(
                    getClass().getResource(pendingBackgroundPath).toExternalForm(),
                    true
            );
            bgPreview.setImage(img);
        } catch (Exception e) {
            bgPreview.setImage(null);
        }
    }

    private void setDirty(boolean v) {
        dirty = v;
        saveBtn.setDisable(!dirty);

        saveBtn.getStyleClass().removeAll(
                "settings-save-button-enabled",
                "settings-save-button-disabled"
        );

        saveBtn.getStyleClass().add(
                dirty
                        ? "settings-save-button-enabled"
                        : "settings-save-button-disabled"
        );
    }

    private VBox cardBase() {
        VBox box = new VBox(14);
        box.setPadding(new Insets(20));
        box.getStyleClass().add("settings-card");
        return box;
    }

    private StackPane iconBox(String emoji, String iconClass) {
        Label l = new Label(emoji);
        l.getStyleClass().add("settings-icon-label");

        StackPane p = new StackPane(l);
        p.setPrefSize(40, 40);
        p.getStyleClass().addAll("settings-icon", iconClass);

        return p;
    }

    private Stage stageFromThis() {
        Scene scene = getScene();
        if (scene == null) return null;
        return (Stage) scene.getWindow();
    }
}

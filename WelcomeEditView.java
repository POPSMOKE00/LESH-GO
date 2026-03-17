package org.example.ui.admin.Edit;

import org.example.backend.uiBackend.AppSettings;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

public class WelcomeEditView extends BorderPane {
    private boolean dirty = false;

    public WelcomeEditView(Runnable backAction) {
        this.getStylesheets().add(getClass().getResource("/CSS_Styling/Admin/EditViews/WelcomeEditView.css").toExternalForm());
        getStyleClass().add("welcome-root");
        setPadding(new Insets(30));

        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("welcome-header");

        Button backBtn = new Button("←");
        backBtn.getStyleClass().add("back-button");
        backBtn.setOnAction(e -> backAction.run());
        backBtn.setPrefSize(40, 30);
        backBtn.setMinSize(40, 30);
        backBtn.setMaxSize(40, 30);

        Label pageTitle = new Label("Redigera välkomstsida");
        pageTitle.getStyleClass().add("page-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        header.getChildren().addAll(backBtn, pageTitle, spacer);
        setTop(header);

        VBox card = new VBox(14);
        card.setPadding(new Insets(20));
        card.getStyleClass().add("welcome-card");

        Label titleLbl = new Label("Rubrik");
        titleLbl.getStyleClass().add("form-label");

        TextField titleField = new TextField(AppSettings.getWelcomeTitle());
        titleField.getStyleClass().add("input-field");
        HBox.setHgrow(titleField, Priority.ALWAYS);

        Label subLbl = new Label("Text");
        subLbl.getStyleClass().add("form-label");

        TextArea subtitleArea = new TextArea(AppSettings.getWelcomeSubtitle());
        subtitleArea.setWrapText(true);
        subtitleArea.setPrefRowCount(4);
        subtitleArea.getStyleClass().add("text-area");

        Label btnLbl = new Label("Start-knapp text");
        btnLbl.getStyleClass().add("form-label");

        TextField btnField = new TextField(AppSettings.getWelcomeButtonText());
        btnField.getStyleClass().add("input-field");

        card.getChildren().addAll(titleLbl, titleField, subLbl, subtitleArea, btnLbl, btnField);
        setCenter(card);

        Button saveBtn = new Button("Spara");
        saveBtn.getStyleClass().add("save-button");
        saveBtn.setDisable(true);

        Runnable updateDirty = () -> {
            boolean changed =
                    !titleField.getText().equals(AppSettings.getWelcomeTitle()) ||
                            !subtitleArea.getText().equals(AppSettings.getWelcomeSubtitle()) ||
                            !btnField.getText().equals(AppSettings.getWelcomeButtonText());

            dirty = changed;
            saveBtn.setDisable(!dirty);
            saveBtn.getStyleClass().removeAll("enabled", "disabled");
            saveBtn.getStyleClass().add(dirty ? "enabled" : "disabled");
        };

        titleField.textProperty().addListener((o, a, b) -> updateDirty.run());
        subtitleArea.textProperty().addListener((o, a, b) -> updateDirty.run());
        btnField.textProperty().addListener((o, a, b) -> updateDirty.run());

        saveBtn.setOnAction(e -> {
            AppSettings.setWelcomeTitle(titleField.getText());
            AppSettings.setWelcomeSubtitle(subtitleArea.getText());
            AppSettings.setWelcomeButtonText(btnField.getText());
            dirty = false;
            saveBtn.setDisable(true);
            saveBtn.getStyleClass().removeAll("enabled", "disabled");
            saveBtn.getStyleClass().add("disabled");
            backAction.run();
        });

        HBox footer = new HBox(saveBtn);
        footer.setAlignment(Pos.CENTER);
        footer.setPadding(new Insets(20, 0, 0, 0));
        footer.getStyleClass().add("welcome-footer");

        setBottom(footer);
    }
}

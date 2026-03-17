package org.example.ui.customer;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;
import org.example.backend.coreLogic.Item;

import java.io.InputStream;

public class ComboSlotCard extends StackPane {

    private static final double CARD_WIDTH = 200;
    private static final double CARD_HEIGHT = 160;

    private final Label title;
    private final Label name;
    private final Label subText;
    private final ImageView image;

    public ComboSlotCard(String titleText, double imageSize, Runnable onClick) {

        setPrefSize(CARD_WIDTH, CARD_HEIGHT);
        setMinSize(CARD_WIDTH, CARD_HEIGHT);
        setMaxSize(CARD_WIDTH, CARD_HEIGHT);

        setStyle("""
            -fx-background-color: white;
            -fx-background-radius: 14;
            -fx-border-radius: 14;
            -fx-border-color: #ddd;
            -fx-border-width: 1;
        """);

        VBox content = new VBox(6);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(12));

        title = new Label(titleText);
        title.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #444;");

        image = new ImageView();
        image.setPreserveRatio(true);
        image.setSmooth(true);
        image.setFitHeight(imageSize);

        name = new Label("Tom");
        name.setWrapText(true);
        name.setTextAlignment(TextAlignment.CENTER);
        name.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #111;");

        subText = new Label("");
        subText.setWrapText(true);
        subText.setTextAlignment(TextAlignment.CENTER);
        subText.setStyle("-fx-font-size: 12px; -fx-text-fill: #666;");

        content.getChildren().addAll(title, image, name, subText);
        getChildren().add(content);

        setOnMouseClicked(e -> {
            if (onClick != null) {
                onClick.run();
            }
        });
    }

    public void setSelected(boolean selected) {
        if (selected) {
            setStyle("""
                -fx-background-color: white;
                -fx-background-radius: 14;
                -fx-border-radius: 14;
                -fx-border-color: #4CAF50;
                -fx-border-width: 3;
            """);
        } else {
            setStyle("""
                -fx-background-color: white;
                -fx-background-radius: 14;
                -fx-border-radius: 14;
                -fx-border-color: #ddd;
                -fx-border-width: 1;
            """);
        }
    }

    public void setItem(Item item) {
        if (item == null) {
            name.setText("Tom");
            image.setImage(null);
            return;
        }

        name.setText(item.getName() == null ? "" : item.getName());
        image.setImage(loadImage(item.getImageURL()));
    }

    public void setSubText(String text) {
        subText.setText(text == null ? "" : text);
    }

    private Image loadImage(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }

        InputStream is = getClass().getResourceAsStream("/" + path);
        if (is == null) {
            return null;
        }

        Image img = new Image(is);
        if (img.isError()) {
            return null;
        }

        return img;
    }
}
package org.example.ui.admin.View;

import org.example.backend.coreLogic.Item;

import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;

public class SlotView extends StackPane {

    private static final PseudoClass PSEUDO_SELECTED = PseudoClass.getPseudoClass("selected");

    private final Label title;
    private final Label name;
    private final ImageView image;

    public SlotView(String titleText,
                    double prefW,
                    double prefH,
                    Runnable onClick) {

        // Preferred size only (responsive layout will resize)
        setPrefSize(prefW, prefH);
        setMinSize(0, 0);
        setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        getStyleClass().add("slot-view");

        VBox content = new VBox(6);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(10));

        title = new Label(titleText);
        title.getStyleClass().add("slot-title");

        image = new ImageView();
        image.setPreserveRatio(true);
        image.setOpacity(0.85);
        image.setSmooth(true);

        // Responsive image sizing based on slot size
        image.fitWidthProperty().bind(widthProperty().subtract(30));
        image.fitHeightProperty().bind(heightProperty().subtract(70));

        name = new Label("Click to select");
        name.getStyleClass().add("slot-name");
        name.setWrapText(true);
        name.setTextAlignment(TextAlignment.CENTER);

        content.getChildren().addAll(title, image, name);
        getChildren().add(content);

        setOnMouseClicked(e -> {
            if (onClick != null) onClick.run();
        });
    }

    public void setSelected(boolean selected) {
        pseudoClassStateChanged(PSEUDO_SELECTED, selected);
    }

    public void setItem(Item item) {
        if (item == null) {
            // OPTIONAL UX improvement for your new flow:
            // Empty slot means user should click and pick from the list
            name.setText("Click to select");
            image.setImage(null);
            return;
        }

        name.setText(item.getName() == null ? "" : item.getName());

        try {
            if (item.getImageURL() != null && !item.getImageURL().isBlank()) {
                image.setImage(new Image(item.getImageURL(), true));
            } else {
                image.setImage(null);
            }
        } catch (Exception ignored) {
            image.setImage(null);
        }
    }
}
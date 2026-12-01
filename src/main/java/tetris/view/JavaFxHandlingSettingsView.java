package tetris.view;

import java.util.function.Consumer;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;
import tetris.settings.HandlingSettings;

// AI-assisted code start (handling)
/** 조작 감도를 미리 바꾸고 적용할 때만 설정 저장을 요청한다. */
public final class JavaFxHandlingSettingsView {
    private static final double WIDTH = 680;
    private static final double PADDING = 22;
    private static final double GAP = 14;

    private final Scene scene;
    private KeyCode pendingActionKey;

    public JavaFxHandlingSettingsView(HandlingSettings settings, Consumer<HandlingSettings> onApply,
            Runnable onBack, Runnable onSliderPressed) {
        Slider das = createSlider("das", HandlingSettings.MIN_DAS_MILLIS, HandlingSettings.MAX_DAS_MILLIS,
                settings.dasMillis(), onSliderPressed);
        Slider arr = createSlider("arr", 0, HandlingSettings.MAX_ARR_MILLIS,
                settings.arrMillis(), onSliderPressed);
        Slider sdf = createSlider("sdf", HandlingSettings.MIN_SOFT_DROP_FACTOR,
                HandlingSettings.MAX_SOFT_DROP_FACTOR, settings.softDropFactor(), onSliderPressed);
        Slider dcd = createSlider("dcd", 0, HandlingSettings.MAX_DCD_MILLIS,
                settings.dcdMillis(), onSliderPressed);

        VBox horizontal = createGroup("좌우 이동",
                createSetting("DAS  반복 시작 대기", "첫 이동 뒤 자동 반복이 시작되기까지",
                        das, " ms", "", ""),
                createSetting("ARR  반복 이동 간격", "자동 반복 중 한 칸씩 움직이는 간격",
                        arr, " ms", " (벽까지)", ""));
        VBox drop = createGroup("낙하와 입력 보정",
                createSetting("SDF  소프트 드롭 배율", "아래 키를 꾹 누를 때의 낙하 속도 배율",
                        sdf, "×", "", "최대 "),
                createSetting("DCD  자동 이동 정지", "회전이나 블록 생성 직후 자동 이동을 쉬는 시간",
                        dcd, " ms", "", ""));
        HBox columns = new HBox(GAP, horizontal, drop);
        HBox.setHgrow(horizontal, Priority.ALWAYS);
        HBox.setHgrow(drop, Priority.ALWAYS);

        Label title = new Label("조작 감도");
        title.setFont(Theme.uiFont(FontWeight.BOLD, 24));
        Button apply = new Button("적용");
        apply.setId("handling-apply");
        Runnable applyChanges = () -> onApply.accept(new HandlingSettings(read(das), read(arr), read(sdf), read(dcd)));
        apply.setOnAction(event -> applyChanges.run());
        Button back = new Button("취소");
        back.setId("handling-cancel");
        back.setOnAction(event -> onBack.run());
        HBox buttons = new HBox(GAP, apply, back);
        buttons.setAlignment(Pos.CENTER);

        VBox content = new VBox(GAP, title, columns, buttons);
        content.setPadding(new Insets(PADDING));
        content.setAlignment(Pos.TOP_CENTER);
        KeyHintBar hints = new KeyHintBar()
                .add("항목 이동", "TAB")
                .add("값 조정", "LEFT", "RIGHT")
                .add("적용", "ENTER")
                .add("취소", "ESCAPE");
        BorderPane root = new BorderPane(content);
        root.setId("handling-settings-content");
        root.setBottom(hints);
        root.setPrefWidth(WIDTH);
        scene = new Scene(root);
        Theme.apply(scene);
        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE || event.getCode() == KeyCode.ENTER) {
                event.consume();
                if (pendingActionKey == null) {
                    pendingActionKey = event.getCode();
                }
            }
        });
        scene.addEventFilter(KeyEvent.KEY_RELEASED, event -> {
            if (event.getCode() != pendingActionKey) {
                return;
            }
            pendingActionKey = null;
            event.consume();
            if (event.getCode() == KeyCode.ESCAPE || scene.getFocusOwner() == back) {
                onBack.run();
            } else {
                applyChanges.run();
            }
        });
    }

    public Scene getScene() {
        return scene;
    }

    private static Slider createSlider(String id, int min, int max, int value, Runnable onSliderPressed) {
        Slider slider = new Slider(min, max, value);
        slider.setId("handling-" + id);
        slider.setMaxWidth(Double.MAX_VALUE);
        slider.setMajorTickUnit(1);
        slider.setMinorTickCount(0);
        slider.setBlockIncrement(1);
        slider.setSnapToTicks(true);
        slider.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {
            if (event.getButton() == MouseButton.PRIMARY) {
                onSliderPressed.run();
            }
        });
        return slider;
    }

    private static VBox createGroup(String name, VBox top, VBox bottom) {
        VBox group = new VBox(GAP, SettingsRow.createGroupTitle(name), top, bottom);
        group.setMaxWidth(Double.MAX_VALUE);
        group.setPrefWidth(WIDTH / 2);
        group.getStyleClass().add("handling-group");
        return group;
    }

    private static VBox createSetting(String title, String description, Slider slider, String unit,
            String minSuffix, String maxPrefix) {
        Label name = new Label(title);
        name.setLabelFor(slider);
        name.setFont(Theme.uiFont(FontWeight.BOLD, 14));
        slider.setAccessibleText(title);
        slider.setAccessibleHelp(description);
        Label value = new Label(read(slider) + unit);
        value.setId(slider.getId() + "-value");
        value.getStyleClass().add("handling-value");
        slider.valueProperty().addListener((observable, before, after) -> value.setText(read(slider) + unit));
        HBox header = spacedRow(name, value);
        Label help = new Label(description);
        help.setWrapText(true);
        help.getStyleClass().add("handling-note");
        Label min = new Label((int) slider.getMin() + unit + minSuffix);
        Label max = new Label(maxPrefix + (int) slider.getMax() + unit);
        min.getStyleClass().add("handling-note");
        max.getStyleClass().add("handling-note");
        return new VBox(4, header, help, slider, spacedRow(min, max));
    }

    private static HBox spacedRow(Label left, Label right) {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox row = new HBox(6, left, spacer, right);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private static int read(Slider slider) {
        return (int) Math.round(slider.getValue());
    }
}
// AI-assisted code end

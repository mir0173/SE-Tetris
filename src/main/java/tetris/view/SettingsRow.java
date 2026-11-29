package tetris.view;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.text.FontWeight;
import javafx.util.Duration;

// AI-assisted code start (redesign)
/**
 * 설정 화면의 한 줄: 선택 표시(▶) + 항목 이름 + 값.
 * 값은 글자(예: "보통") 또는 키보드 키 모양(키캡, 예: ←)으로 보인다.
 * 설정 화면과 대전 키 설정 화면이 같이 쓴다.
 */
public final class SettingsRow extends HBox {

    public static final String STYLE_CLASS = "settings-row";
    public static final String SELECTED_STYLE_CLASS = "selected";
    public static final String CONFLICT_STYLE_CLASS = "conflict";
    public static final String WAITING_STYLE_CLASS = "waiting";
    public static final String EDITING_STYLE_CLASS = "editing";
    public static final String NAME_STYLE_CLASS = "settings-name";
    public static final String VALUE_STYLE_CLASS = "settings-value";
    public static final String KEYCAP_STYLE_CLASS = "settings-keycap";
    public static final String GROUP_STYLE_CLASS = "settings-group";
    public static final String ARROW_KEY_STYLE_CLASS = "arrow-key";

    private static final String SELECTED_MARKER = "▶";
    private static final double GAP = 8;
    private static final double NAME_FONT_SIZE = 15;
    private static final double MARKER_WIDTH = 14;
    private static final double SHAKE_DISTANCE = 6;
    private static final double SHAKE_STEP_MILLIS = 50;
    private static final int SHAKE_CYCLE_COUNT = 6;
    private static final double BLINK_MILLIS = 520;
    private static final double BLINK_MIN_OPACITY = 0.3;

    private final Label marker = new Label();
    private final Label name = new Label();
    private final Label value = new Label();
    private final Label leftArrow = new Label("◀");
    private final Label rightArrow = new Label("▶");
    private final FadeTransition blink = new FadeTransition(Duration.millis(BLINK_MILLIS), value);
    private TranslateTransition shake;

    public SettingsRow() {
        super(GAP);
        getStyleClass().add(STYLE_CLASS);
        setAlignment(Pos.CENTER_LEFT);
        setMaxWidth(Double.MAX_VALUE);

        marker.getStyleClass().add("settings-marker");
        marker.setMinWidth(MARKER_WIDTH);
        name.getStyleClass().add(NAME_STYLE_CLASS);
        name.setFont(Theme.uiFont(NAME_FONT_SIZE));
        name.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(name, Priority.ALWAYS);
        value.setMinWidth(Label.USE_PREF_SIZE);

        blink.setFromValue(1);
        blink.setToValue(BLINK_MIN_OPACITY);
        blink.setAutoReverse(true);
        blink.setCycleCount(Animation.INDEFINITE);

        // 값을 바꾸는 중(Enter를 누른 뒤)에만 값 양옆에 ◀ ▶를 보인다
        for (Label arrow : new Label[] {leftArrow, rightArrow}) {
            arrow.getStyleClass().add("settings-arrow");
            arrow.managedProperty().bind(arrow.visibleProperty());
            arrow.setVisible(false);
        }

        getChildren().addAll(marker, name, leftArrow, value, rightArrow);
    }

    /**
     * 설정 묶음(화면, 게임, 키 등) 위에 붙는 제목 줄을 만든다.
     */
    public static Label createGroupTitle(String text) {
        Label title = new Label(text);
        title.getStyleClass().add(GROUP_STYLE_CLASS);
        title.setFont(Theme.monoFont(FontWeight.BOLD, 12));
        title.setMaxWidth(Double.MAX_VALUE);
        return title;
    }

    public void setName(String text) {
        name.setText(text);
    }

    public String getName() {
        return name.getText();
    }

    /** 값을 글자로 보여 준다 (비우려면 빈 문자열) */
    public void showValue(String text) {
        setWaiting(false, false);
        setValueStyle(VALUE_STYLE_CLASS);
        value.setText(text);
    }

    /** 배정된 키를 키캡 모양으로 보여 준다 (keyName은 JavaFX KeyCode 이름) */
    public void showKey(String keyName) {
        setWaiting(false, false);
        setValueStyle(KEYCAP_STYLE_CLASS);
        String shown = KeyNames.display(keyName);
        value.setText(shown);
        // 화살표 글자는 작게 보여서 키캡 안에서만 조금 키운다
        if ("←→↑↓".contains(shown) && shown.length() == 1) {
            value.getStyleClass().add(ARROW_KEY_STYLE_CLASS);
        }
    }

    /**
     * 새 키를 기다리는 중임을 보여 준다.
     *
     * @param text  안내 글자 (예: "키를 누르세요...")
     * @param blink true면 천천히 깜박인다 (효과 줄이기를 켜면 false)
     */
    public void showWaiting(String text, boolean blink) {
        setValueStyle(KEYCAP_STYLE_CLASS);
        value.setText(text);
        setWaiting(true, blink);
    }

    public String getValueText() {
        return value.getText();
    }

    public void setSelected(boolean selected) {
        marker.setText(selected ? SELECTED_MARKER : "");
        toggleStyleClass(SELECTED_STYLE_CLASS, selected);
    }

    /** 값을 바꾸는 중인지 표시한다 (값 양옆 ◀ ▶) */
    public void setEditing(boolean editing) {
        leftArrow.setVisible(editing);
        rightArrow.setVisible(editing);
        toggleStyleClass(EDITING_STYLE_CLASS, editing);
    }

    public boolean isEditing() {
        return getStyleClass().contains(EDITING_STYLE_CLASS);
    }

    public boolean isSelected() {
        return getStyleClass().contains(SELECTED_STYLE_CLASS);
    }

    /** 다른 명령이 쓰는 키를 눌렀을 때 빨갛게 표시한다 */
    public void setConflict(boolean conflict) {
        toggleStyleClass(CONFLICT_STYLE_CLASS, conflict);
    }

    public boolean isConflict() {
        return getStyleClass().contains(CONFLICT_STYLE_CLASS);
    }

    /** 좌우로 짧게 흔든다 (효과 줄이기를 켜면 부르지 않는다) */
    public void shake() {
        if (shake != null) {
            shake.stop();
        }
        shake = new TranslateTransition(Duration.millis(SHAKE_STEP_MILLIS), this);
        shake.setFromX(-SHAKE_DISTANCE);
        shake.setToX(SHAKE_DISTANCE);
        shake.setCycleCount(SHAKE_CYCLE_COUNT);
        shake.setAutoReverse(true);
        shake.setOnFinished(event -> setTranslateX(0));
        shake.play();
    }

    private void setWaiting(boolean waiting, boolean blinking) {
        toggleStyleClass(WAITING_STYLE_CLASS, waiting);
        if (waiting && blinking) {
            blink.play();
        } else {
            blink.stop();
            value.setOpacity(1);
        }
    }

    private void setValueStyle(String styleClass) {
        value.getStyleClass().removeAll(VALUE_STYLE_CLASS, KEYCAP_STYLE_CLASS, ARROW_KEY_STYLE_CLASS);
        value.getStyleClass().add(styleClass);
    }

    private void toggleStyleClass(String styleClass, boolean on) {
        getStyleClass().remove(styleClass);
        if (on) {
            getStyleClass().add(styleClass);
        }
    }
}
// AI-assisted code end

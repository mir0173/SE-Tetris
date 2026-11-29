package tetris.view;

import java.util.Objects;
import java.util.function.Consumer;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;

// AI-assisted code start (redesign)
/**
 * 게임 오버 뒤 순위에 들었을 때 게임 화면 위에 띄우는 이름 입력 카드.
 * 최종 점수와 예상 순위를 보여 주고, Enter로 저장, ESC로 기록하지 않고 넘어간다.
 * 빈 이름은 받지 않고 카드 안에 안내를 띄운다.
 * 이 카드에 들어온 키는 모두 여기서 끝낸다(뒤의 게임 화면 키 처리로 넘어가지 않는다).
 */
public final class NameEntryPanel extends VBox {

    public static final String ID = "name-entry";
    public static final String FIELD_ID = "name-entry-field";
    public static final String ERROR_ID = "name-entry-error";
    static final String TITLE_TEXT = "GAME OVER";
    static final String BLANK_NAME_MESSAGE = "이름을 입력해주세요.";

    private static final double SPACING = 8;
    private static final double TITLE_FONT_SIZE = 24;
    private static final double SCORE_FONT_SIZE = 30;
    private static final double TEXT_FONT_SIZE = 14;
    private static final double FIELD_WIDTH = 200;
    private static final double HINT_EXTRA_WIDTH = 40;

    private final TextField nameField = new TextField();
    private final Label errorLabel = new Label();
    private final Consumer<String> onSubmit;
    private final Runnable onSkip;
    private boolean finished;

    /**
     * @param score    최종 점수
     * @param rank     예상 순위 (1부터)
     * @param onSubmit 이름을 정했을 때 실행할 동작 (앞뒤 공백을 뗀 이름을 받는다)
     * @param onSkip   기록하지 않고 넘어갈 때 실행할 동작
     */
    public NameEntryPanel(long score, int rank, Consumer<String> onSubmit, Runnable onSkip) {
        super(SPACING);
        this.onSubmit = Objects.requireNonNull(onSubmit, "onSubmit");
        this.onSkip = Objects.requireNonNull(onSkip, "onSkip");
        setId(ID);
        getStyleClass().add("name-entry");
        setAlignment(Pos.CENTER);
        setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);

        Label title = new Label(TITLE_TEXT);
        title.setFont(Theme.monoFont(FontWeight.BOLD, TITLE_FONT_SIZE));
        Label scoreLabel = new Label(String.format("%06d", score));
        scoreLabel.setId("name-entry-score");
        scoreLabel.setFont(Theme.monoFont(FontWeight.BOLD, SCORE_FONT_SIZE));
        Label rankLabel = new Label("새 기록! 예상 순위 " + rank + "위");
        rankLabel.setId("name-entry-rank");
        rankLabel.getStyleClass().add("name-entry-rank");
        rankLabel.setFont(Theme.uiFont(FontWeight.BOLD, TEXT_FONT_SIZE));

        nameField.setId(FIELD_ID);
        nameField.setPromptText("이름");
        nameField.setPrefWidth(FIELD_WIDTH);
        nameField.setMaxWidth(FIELD_WIDTH);

        errorLabel.setId(ERROR_ID);
        errorLabel.getStyleClass().add("settings-message-error");
        errorLabel.setFont(Theme.uiFont(TEXT_FONT_SIZE));

        KeyHintBar hints = new KeyHintBar().add("저장", "ENTER").add("기록 안 함", "ESCAPE");
        hints.getStyleClass().add("name-entry-hints");
        hints.setPrefWrapLength(FIELD_WIDTH + HINT_EXTRA_WIDTH); // 기본(400px)이면 카드가 너무 넓어진다

        getChildren().addAll(title, scoreLabel, rankLabel, nameField, errorLabel, hints);

        // Enter·ESC는 입력 칸보다 먼저 받아 처리하고, 나머지 키도 뒤(게임 화면)로 넘기지 않는다
        addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            switch (event.getCode()) {
                case ENTER -> {
                    submit();
                    event.consume();
                }
                case ESCAPE -> {
                    skip();
                    event.consume();
                }
                default -> {
                }
            }
        });
        addEventHandler(KeyEvent.ANY, KeyEvent::consume);
    }

    /** 이름 입력 칸에 키보드 포커스를 준다 */
    public void focusField() {
        nameField.requestFocus();
    }

    private void submit() {
        if (finished) {
            return;
        }
        String name = nameField.getText() == null ? "" : nameField.getText().strip();
        if (name.isEmpty()) {
            errorLabel.setText(BLANK_NAME_MESSAGE);
            return;
        }
        finished = true;
        onSubmit.accept(name);
    }

    private void skip() {
        if (finished) {
            return;
        }
        finished = true;
        onSkip.run();
    }
}
// AI-assisted code end

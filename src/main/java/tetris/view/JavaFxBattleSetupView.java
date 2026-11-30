package tetris.view;

import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.Map;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;
import tetris.battle.BattleMode;
import tetris.battle.BattleSettings;
import tetris.model.GameCommand;
import tetris.model.GameKind;
import tetris.model.Difficulty;
import tetris.settings.BattleKeyBindings;
import tetris.settings.GameSettings;

// AI-assisted code start
/** 로컬 대전 모드 선택 화면. P2P 대기실의 대전 설정 칸(모드, 난이도, 제한시간)과 같은 구성이다. */
public final class JavaFxBattleSetupView {
    private static final double WIDTH = 620;
    private static final double TITLE_FONT_SIZE = 22; // AI-assisted (redesign)
    private static final double TEXT_FONT_SIZE = 15; // AI-assisted (redesign)
    private static final double KEY_GAP = 4; // AI-assisted (redesign) 좌우 이동 키캡 두 개 사이
    private static final double SPACING = 12;
    private static final double PADDING = 24;
    private static final int DURATION_STEP_SECONDS = 10;
    private static final String KEY_GUIDE_TITLE = "대전 키";
    private static final String MOVE_LEFT_RIGHT_LABEL = "좌우 이동";
    private static final String ROTATE_CLOCKWISE_LABEL = "시계 방향 회전";
    private static final String SOFT_DROP_LABEL = "소프트 드롭";
    private static final String HARD_DROP_LABEL = "하드 드롭";
    private static final String HOLD_LABEL = "홀드";
    private static final String ROTATE_COUNTERCLOCKWISE_LABEL = "반시계 방향 회전";

    private final ComboBox<GameKind> gameBox = new ComboBox<>();
    private final ComboBox<BattleMode> modeBox = new ComboBox<>();
    private final ComboBox<Difficulty> difficultyBox = new ComboBox<>();
    private final Spinner<Integer> durationSpinner = new Spinner<>(
            BattleSettings.MIN_TIME_LIMIT_SECONDS,
            BattleSettings.MAX_TIME_LIMIT_SECONDS,
            BattleSettings.DEFAULT_TIME_LIMIT_SECONDS,
            DURATION_STEP_SECONDS);
    private final Button startButton = new Button("게임 시작");
    private final Button keySettingsButton = new Button("대전 키 설정");
    private final Button backButton = new Button("뒤로");
    private final GridPane keyGuide = new GridPane();
    private final BiConsumer<JavaFxBattleSetupView, BattleSettings> onStart;
    private final Runnable onBack;
    private final Scene scene;

    /**
     * 모드 선택 화면을 만든다.
     *
     * @param settings          현재 설정 (난이도 처음 값과 대전 키 안내에 사용)
     * @param onStart           설정 화면과 선택한 대전 설정을 받아 경기를 시작할 동작
     * @param onOpenKeySettings 현재 화면을 받아 대전 키 설정을 여는 동작
     * @param onBack            뒤로 갈 때 실행할 동작
     */
    public JavaFxBattleSetupView(GameSettings settings, BiConsumer<JavaFxBattleSetupView, BattleSettings> onStart,
            Consumer<JavaFxBattleSetupView> onOpenKeySettings, Runnable onBack) {
        Objects.requireNonNull(settings, "settings");
        this.onStart = Objects.requireNonNull(onStart, "onStart");
        Objects.requireNonNull(onOpenKeySettings, "onOpenKeySettings");
        this.onBack = Objects.requireNonNull(onBack, "onBack");

        modeBox.setId("battle-mode");
        gameBox.setId("battle-game");
        gameBox.getItems().setAll(GameKind.values());
        gameBox.setValue(GameKind.TETRIS);
        difficultyBox.setId("battle-difficulty");
        durationSpinner.setId("battle-duration");
        startButton.setId("battle-start");
        keySettingsButton.setId("battle-key-settings");
        backButton.setId("battle-setup-back");

        modeBox.getItems().setAll(BattleMode.values());
        difficultyBox.getItems().setAll(Difficulty.values());
        modeBox.setValue(BattleMode.NORMAL);
        difficultyBox.setValue(settings.getDifficulty());
        gameBox.valueProperty().addListener((ignored, previous, kind) -> {
            BattleMode selected = modeBox.getValue();
            var available = BattleSettings.modesFor(kind);
            modeBox.getItems().setAll(available);
            modeBox.setValue(selected != null && available.contains(selected) ? selected : BattleMode.NORMAL);
        });
        difficultyBox.disableProperty().bind(gameBox.valueProperty().isEqualTo(GameKind.PUYO));

        durationSpinner.disableProperty().bind(
                modeBox.valueProperty().isNotEqualTo(BattleMode.TIME_LIMIT));

        GridPane gridPane = new GridPane();
        gridPane.setHgap(SPACING);
        gridPane.setVgap(SPACING);
        gridPane.addRow(0, createText("대전 모드"), modeBox);
        gridPane.addRow(1, createText("난이도"), difficultyBox);
        gridPane.addRow(2, createText("제한시간(초)"), durationSpinner);
        gridPane.addRow(3, createText("게임 종류"), gameBox);

        keyGuide.setId("battle-key-guide");
        keyGuide.setHgap(SPACING * 2);
        keyGuide.setVgap(KEY_GAP * 2);
        refreshKeyGuide(settings.getBattleKeyBindings());

        startButton.setOnAction(event -> startBattle());
        keySettingsButton.setOnAction(event -> onOpenKeySettings.accept(this));
        backButton.setOnAction(event -> onBack.run());

        // AI-assisted code start (redesign) 제목 + 묶음 제목(경기 설정 / 대전 키) + 버튼
        Label title = new Label("로컬 대전");
        title.setFont(Theme.uiFont(FontWeight.BOLD, TITLE_FONT_SIZE));
        HBox buttonBox = new HBox(SPACING, startButton, keySettingsButton, backButton);
        buttonBox.setAlignment(Pos.CENTER);
        VBox root = new VBox(SPACING, title, SettingsRow.createGroupTitle("경기 설정"), gridPane,
                SettingsRow.createGroupTitle(KEY_GUIDE_TITLE), keyGuide, buttonBox);
        root.setPadding(new Insets(PADDING));
        // AI-assisted code end

        // AI-assisted code start (redesign)
        KeyHintBar keyHints = new KeyHintBar()
                .add("항목 이동", "TAB")
                .add("값 바꾸기", "UP", "DOWN")
                .add("게임 시작", "ENTER")
                .add("뒤로", "ESCAPE");
        BorderPane frame = new BorderPane(root);
        frame.setBottom(keyHints);

        frame.setPrefWidth(WIDTH); // AI-assisted (redesign) 높이는 내용에 맞춘다
        scene = new Scene(frame);
        Theme.apply(scene);
        // AI-assisted code end
        scene.addEventFilter(KeyEvent.KEY_PRESSED, this::handleKeyPressed);
    }

    public Scene getScene() {
        return scene;
    }

    public void focusStartButton() {
        startButton.requestFocus();
    }

    private void startBattle() {
        BattleMode mode = modeBox.getValue();
        Difficulty difficulty = difficultyBox.getValue();
        int timeLimitSeconds = mode == BattleMode.TIME_LIMIT
                ? durationSpinner.getValue()
                : 0;
        onStart.accept(this, new BattleSettings(mode, difficulty, timeLimitSeconds, gameBox.getValue()));
    }

    private void handleKeyPressed(KeyEvent event) {
        if (modeBox.isShowing() || difficultyBox.isShowing() || gameBox.isShowing()) {
            return;
        }
        if (event.getCode() == KeyCode.ENTER) {
            event.consume();
            // 다른 버튼에 키보드 포커스가 있으면 그 버튼을 실행하고, 아니면 게임을 시작한다
            Node focusOwner = scene.getFocusOwner();
            if (focusOwner == keySettingsButton || focusOwner == backButton) {
                ((Button) focusOwner).fire();
            } else {
                startBattle();
            }
        } else if (event.getCode() == KeyCode.ESCAPE) {
            event.consume();
            onBack.run();
        }
    }

    /** 대전 키 설정에서 돌아왔을 때 키 안내를 다시 그린다. */
    public void refreshKeyGuide(BattleKeyBindings battleKeyBindings) {
        Map<GameCommand, String> firstKeys = battleKeyBindings.getFirstPlayerKeys();
        Map<GameCommand, String> secondKeys = battleKeyBindings.getSecondPlayerKeys();

        // AI-assisted code start (redesign) 키는 키캡 모양, 1P·2P 머리글은 플레이어 색
        keyGuide.getChildren().clear();
        Label firstHeader = createText("1P");
        firstHeader.getStyleClass().add(JavaFxBattleView.FIRST_NAME_STYLE_CLASS);
        Label secondHeader = createText("2P");
        secondHeader.getStyleClass().add(JavaFxBattleView.SECOND_NAME_STYLE_CLASS);
        keyGuide.addRow(0, new Label(""), firstHeader, secondHeader);
        keyGuide.addRow(1, createText(MOVE_LEFT_RIGHT_LABEL),
                createKeycaps(firstKeys.get(GameCommand.MOVE_LEFT), firstKeys.get(GameCommand.MOVE_RIGHT)),
                createKeycaps(secondKeys.get(GameCommand.MOVE_LEFT), secondKeys.get(GameCommand.MOVE_RIGHT)));
        List<GameCommand> commands = List.of(GameCommand.ROTATE_CLOCKWISE, GameCommand.SOFT_DROP,
                GameCommand.HARD_DROP, GameCommand.HOLD, GameCommand.ROTATE_COUNTERCLOCKWISE);
        List<String> names = List.of(ROTATE_CLOCKWISE_LABEL, SOFT_DROP_LABEL, HARD_DROP_LABEL, HOLD_LABEL,
                ROTATE_COUNTERCLOCKWISE_LABEL);
        for (int index = 0; index < commands.size(); index++) {
            GameCommand command = commands.get(index);
            keyGuide.addRow(index + 2, createText(names.get(index)),
                    createKeycaps(firstKeys.get(command)), createKeycaps(secondKeys.get(command)));
        }
    }

    private Label createText(String text) {
        Label label = new Label(text);
        label.setFont(Theme.uiFont(TEXT_FONT_SIZE));
        return label;
    }

    // 키 이름들을 키캡 모양으로 나란히 (화면용 글자: LEFT → ←)
    private HBox createKeycaps(String... keyNames) {
        HBox keys = new HBox(KEY_GAP);
        keys.setAlignment(Pos.CENTER_LEFT);
        for (String keyName : keyNames) {
            Label keycap = new Label(KeyNames.display(keyName));
            keycap.getStyleClass().add(SettingsRow.KEYCAP_STYLE_CLASS);
            keys.getChildren().add(keycap);
        }
        return keys;
    }
    // AI-assisted code end
}
// AI-assisted code end

package tetris.view;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.Cursor;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;

import tetris.model.GameCommand;
import tetris.model.Difficulty;
import tetris.settings.GameSettings;
import tetris.settings.KeyBindingValidator;
import tetris.settings.WindowSize;

// AI-assisted code start
/**
 * 설정 화면. 키보드만으로 화면 크기, 색맹 모드, 효과 줄이기, 난이도, 키 설정을 바꾸고
 * 기본값 복원과 스코어보드 초기화를 할 수 있다.
 * 설정이 바뀔 때마다 새 설정을 onChange 로 알린다.
 *
 * 화면은 두 칸이다. 왼쪽은 화면·게임·관리 묶음, 오른쪽은 키 묶음이고 그 아래에 "메뉴로" 버튼이 있다.
 * 방향키 네 개는 줄을 고르기만 한다(←/→는 옆 칸으로). 값은 Enter를 누른 뒤 ←/→로 바꾸고,
 * Enter로 확정하거나 ESC로 되돌린다. 마우스로 줄을 누르면 지금처럼 바로 바뀐다.
 */
public class JavaFxSettingsView {

    private static final long CLICK_COOLDOWN_NANOS = 150_000_000L;
    private static final String CONTENT_ID = "settings-content";
    private static final String TITLE_ID = "settings-title";
    private static final String MESSAGE_ID = "settings-message";
    private static final String ERROR_STYLE_CLASS = "settings-message-error";
    private static final double SETTINGS_WIDTH = 680;
    private static final double MESSAGE_MIN_HEIGHT = 22; // 안내가 없을 때도 자리를 잡아 둬 화면 높이가 변하지 않게
    private static final double ROOT_SPACING = 12;
    private static final double TITLE_FONT_SIZE = 22;
    private static final double ROOT_PADDING = 22;
    private static final double COLUMN_GAP = 28;
    private static final double COLUMN_WIDTH = 300;
    private static final double ROW_SPACING = 2;
    private static final double GROUP_GAP = 10;
    private static final double BUTTON_WIDTH = 200;
    private static final double BUTTON_HEIGHT = 40;
    private static final int NO_CONFIRMING_ROW = -1;
    private static final KeyCode CONFIRM_KEY = KeyCode.Y;
    private static final KeyCode CAPTURE_START_KEY = KeyCode.ENTER;

    private static final List<GameCommand> KEY_COMMANDS = List.of(
        GameCommand.MOVE_LEFT,
        GameCommand.MOVE_RIGHT,
        GameCommand.SOFT_DROP,
        GameCommand.HARD_DROP,
        GameCommand.ROTATE_CLOCKWISE,
        GameCommand.ROTATE_COUNTERCLOCKWISE,
        GameCommand.HOLD,
        GameCommand.PAUSE,
        GameCommand.QUIT_GAME
    );
    private static final Map<GameCommand, String> COMMAND_TEXTS = Map.of(
        GameCommand.MOVE_LEFT, "왼쪽 이동",
        GameCommand.MOVE_RIGHT, "오른쪽 이동",
        GameCommand.SOFT_DROP, "아래로 이동",
        GameCommand.HARD_DROP, "하드 드롭",
        GameCommand.ROTATE_CLOCKWISE, "시계 방향 회전",
        GameCommand.ROTATE_COUNTERCLOCKWISE, "반시계 방향 회전",
        GameCommand.HOLD, "홀드",
        GameCommand.PAUSE, "일시정지",
        GameCommand.QUIT_GAME, "게임 종료"
    );

    // 줄 번호 = ↑/↓로 움직이는 순서
    private static final int WINDOW_SIZE_ROW = 0;
    private static final int COLOR_BLIND_ROW = 1;
    private static final int REDUCED_EFFECTS_ROW = 2;
    private static final int DIFFICULTY_ROW = 3;
    private static final int SOUND_ROW = 4; // AI-assisted (sound)
    private static final int RESET_DEFAULTS_ROW = 5;
    private static final int RESET_SCOREBOARD_ROW = 6;
    private static final int FIRST_KEY_ROW = 7;
    private static final int BATTLE_KEYS_ROW = FIRST_KEY_ROW + KEY_COMMANDS.size();
    private static final int HANDLING_ROW = BATTLE_KEYS_ROW + 1;
    private static final int BACK_ROW = HANDLING_ROW + 1;

    private static final String TITLE_TEXT = "설정";
    private static final String DISPLAY_GROUP_TEXT = "화면";
    private static final String GAME_GROUP_TEXT = "게임";
    private static final String MANAGE_GROUP_TEXT = "관리";
    private static final String KEYS_GROUP_TEXT = "키 (1인 게임)";
    private static final String WINDOW_SIZE_TEXT = "화면 크기";
    private static final String COLOR_BLIND_TEXT = "색맹 모드";
    private static final String REDUCED_EFFECTS_TEXT = "효과 줄이기";
    private static final String DIFFICULTY_TEXT = "난이도";
    private static final String SOUND_TEXT = "소리"; // AI-assisted (sound)
    private static final String BATTLE_KEYS_ROW_TEXT = "대전 키 설정";
    private static final String OPEN_TEXT = "열기";
    private static final String RESET_DEFAULTS_ROW_TEXT = "기본값으로 되돌리기";
    private static final String RESET_DEFAULTS_CONFIRMATION_TEXT =
        "기본값으로 되돌리기: 정말 되돌리려면 Y, 취소는 ESC";
    private static final String RESET_SCOREBOARD_ROW_TEXT = "스코어보드 초기화";
    private static final String RESET_SCOREBOARD_CONFIRMATION_TEXT =
        "스코어보드 초기화: 정말 지우려면 Y, 취소는 ESC";
    private static final String CONFIRM_VALUE_TEXT = "Y / ESC";
    private static final String BACK_ROW_TEXT = "메뉴로";
    private static final String SMALL_SIZE_TEXT = "작게";
    private static final String MEDIUM_SIZE_TEXT = "보통";
    private static final String LARGE_SIZE_TEXT = "크게";
    private static final String ON_TEXT = "켜짐";
    private static final String OFF_TEXT = "꺼짐";
    private static final String WAITING_KEY_TEXT = "키를 누르세요...";
    private static final String EMPTY_TEXT = "";
    private static final String CONFLICT_MESSAGE_FORMAT = "'%s'에 이미 배정된 키입니다";
    private static final String DEFAULTS_RESET_MESSAGE = "기본값으로 되돌렸습니다";
    private static final String SCOREBOARD_RESET_MESSAGE = "스코어보드를 초기화했습니다";

    private static final List<String> ROW_IDS = createRowIds();

    private final Scene scene;
    private final List<SettingsRow> rows = new ArrayList<>(); // 메뉴로(버튼)를 뺀 줄들 (줄 번호 = 목록 번호)
    private final Label messageLabel = new Label();
    private final Button backButton = new Button(BACK_ROW_TEXT);
    private final KeyBindingValidator keyBindingValidator = new KeyBindingValidator();
    private final Consumer<GameSettings> onChange;
    private final Runnable onResetScoreboard;
    private final Runnable onOpenBattleKeys;
    private final Runnable onBack;
    private Runnable onMouseRowSelection = () -> { }; // AI-assisted (sound)
    private Runnable onOpenHandling = () -> { }; // AI-assisted (handling)
    private boolean openingHandlingWithEnter;

    private GameSettings settings;
    private final GridNavigator navigator = createNavigator();
    private final KeyHintBar keyHints = new KeyHintBar();
    private int selectedIndex = 0;
    private int confirmingRow = NO_CONFIRMING_ROW;
    private long lastMouseClickNanos = System.nanoTime() - CLICK_COOLDOWN_NANOS;
    private boolean waitingForKey = false;
    private boolean captureStartKeyHeld = false; // Enter로 키 입력 대기·값 바꾸기를 시작한 뒤 Enter를 아직 떼지 않음
    private boolean editingValue = false; // Enter를 눌러 ←/→로 값을 바꾸는 중
    private GameSettings settingsBeforeEdit; // ESC로 되돌릴 값

    /**
     * 설정 화면을 구성한다.
     *
     * @param settings 화면에 표시할 현재 설정
     * @param onChange 설정이 바뀔 때마다 실행할 동작 (새 설정을 받는다)
     * @param onResetScoreboard 스코어보드를 초기화할 때 실행할 동작
     * @param onOpenBattleKeys 대전 키 설정 화면을 열 때 실행할 동작
     * @param onBack 메뉴로 돌아갈 때 실행할 동작
     */
    public JavaFxSettingsView(
        GameSettings settings,
        Consumer<GameSettings> onChange,
        Runnable onResetScoreboard,
        Runnable onOpenBattleKeys,
        Runnable onBack
    ) {
        this.settings = settings;
        this.onChange = onChange;
        this.onResetScoreboard = onResetScoreboard;
        this.onOpenBattleKeys = onOpenBattleKeys;
        this.onBack = onBack;

        for (int i = 0; i < BACK_ROW; i++) {
            rows.add(createRow(i));
        }

        VBox leftColumn = createColumn(
            SettingsRow.createGroupTitle(DISPLAY_GROUP_TEXT),
            rows.get(WINDOW_SIZE_ROW), rows.get(COLOR_BLIND_ROW), rows.get(REDUCED_EFFECTS_ROW));
        leftColumn.getChildren().add(createGroup(GAME_GROUP_TEXT, DIFFICULTY_ROW, SOUND_ROW)); // AI-assisted (sound) 난이도 + 소리
        leftColumn.getChildren().add(createGroup(MANAGE_GROUP_TEXT, RESET_DEFAULTS_ROW, RESET_SCOREBOARD_ROW));
        leftColumn.getChildren().add(createGroup("조작", HANDLING_ROW, HANDLING_ROW)); // AI-assisted (handling)

        VBox rightColumn = createColumn(SettingsRow.createGroupTitle(KEYS_GROUP_TEXT));
        for (int i = FIRST_KEY_ROW; i <= BATTLE_KEYS_ROW; i++) {
            rightColumn.getChildren().add(rows.get(i));
        }

        HBox columns = new HBox(COLUMN_GAP, leftColumn, rightColumn);
        columns.setAlignment(Pos.TOP_CENTER);

        Label title = new Label(TITLE_TEXT);
        title.setId(TITLE_ID);
        title.setFont(Theme.uiFont(FontWeight.BOLD, TITLE_FONT_SIZE));

        backButton.setId(ROW_IDS.get(BACK_ROW));
        backButton.setPrefSize(BUTTON_WIDTH, BUTTON_HEIGHT);
        backButton.setMaxWidth(BUTTON_WIDTH);
        backButton.setFocusTraversable(false);
        backButton.setCursor(Cursor.HAND);
        backButton.setOnAction(event -> handleRowClick(BACK_ROW));

        messageLabel.setId(MESSAGE_ID);
        messageLabel.setFont(Theme.uiFont(14));
        messageLabel.setMinHeight(MESSAGE_MIN_HEIGHT);

        VBox root = new VBox(ROOT_SPACING, title, columns, backButton, messageLabel);
        root.setId(CONTENT_ID);
        root.setAlignment(Pos.TOP_CENTER);
        root.setPadding(new Insets(ROOT_PADDING));
        root.setFocusTraversable(true);

        refreshRows();

        BorderPane frame = new BorderPane(root);
        frame.setBottom(keyHints);

        // 높이는 숫자로 정하지 않고 내용에 맞춘다 (글꼴·화면 배율이 달라도 아래가 잘리지 않게)
        frame.setPrefWidth(SETTINGS_WIDTH);
        scene = new Scene(frame);
        Theme.apply(scene);
        scene.addEventHandler(KeyEvent.KEY_PRESSED, this::handleKey);
        scene.addEventHandler(KeyEvent.KEY_RELEASED, this::handleKeyReleased);
    }

    public Scene getScene() {
        return scene;
    }

    /** 마우스로 설정 행을 선택할 때 실행할 동작을 등록한다. */
    public void setOnMouseRowSelection(Runnable onMouseRowSelection) {
        this.onMouseRowSelection = onMouseRowSelection;
    }

    /** 조작 감도 화면을 열 때 실행할 동작을 등록한다. */
    public void setOnOpenHandling(Runnable onOpenHandling) {
        this.onOpenHandling = onOpenHandling;
    }

    /** 조작 감도 화면에서 돌아왔을 때 같은 항목을 다시 선택한다. */
    public void selectHandlingRow() {
        navigator.select(HANDLING_ROW);
        moveSelection(HANDLING_ROW);
    }

    /**
     * 줄마다 붙는 노드 ID. 순서는 ↑/↓로 움직이는 순서와 같다 (마지막은 "메뉴로" 버튼)
     */
    static List<String> getRowIds() {
        return ROW_IDS;
    }

    // 왼쪽 칸(화면~조작 감도), 오른쪽 칸(키 9개 + 대전 키), 아래 줄(메뉴로)
    private static GridNavigator createNavigator() {
        List<Integer> left = new ArrayList<>();
        for (int row = WINDOW_SIZE_ROW; row < FIRST_KEY_ROW; row++) {
            left.add(row);
        }
        left.add(HANDLING_ROW);
        List<Integer> right = new ArrayList<>();
        for (int row = FIRST_KEY_ROW; row <= BATTLE_KEYS_ROW; row++) {
            right.add(row);
        }
        return new GridNavigator(List.of(left, right), List.of(BACK_ROW), WINDOW_SIZE_ROW);
    }

    private static List<String> createRowIds() {
        List<String> ids = new ArrayList<>(List.of(
            "settings-window-size",
            "settings-color-blind",
            "settings-reduced-effects",
            "settings-difficulty",
            "settings-sound", // AI-assisted (sound)
            "settings-reset-defaults",
            "settings-reset-scoreboard"));
        for (GameCommand command : KEY_COMMANDS) {
            ids.add("settings-key-" + command.name());
        }
        ids.add("settings-battle-keys");
        ids.add("settings-handling");
        ids.add("settings-back");
        return List.copyOf(ids);
    }

    private SettingsRow createRow(int rowIndex) {
        SettingsRow row = new SettingsRow();
        row.setId(ROW_IDS.get(rowIndex));
        row.setCursor(Cursor.HAND);
        row.setOnMouseClicked(event -> {
            if (event.getButton() != MouseButton.PRIMARY) {
                return;
            }

            long now = System.nanoTime();

            if (confirmingRow == NO_CONFIRMING_ROW && now - lastMouseClickNanos >= CLICK_COOLDOWN_NANOS) {
                lastMouseClickNanos = now;
                onMouseRowSelection.run(); // AI-assisted (sound)
                handleRowClick(rowIndex);
            }

            event.consume();
        });
        return row;
    }

    private VBox createColumn(Node... children) {
        VBox column = new VBox(ROW_SPACING, children);
        column.setPrefWidth(COLUMN_WIDTH);
        column.setMinWidth(COLUMN_WIDTH);
        return column;
    }

    // 묶음 제목 + first~last 줄. 앞 묶음과 조금 띄운다
    private VBox createGroup(String titleText, int first, int last) {
        VBox group = new VBox(ROW_SPACING, SettingsRow.createGroupTitle(titleText));
        group.setPadding(new Insets(GROUP_GAP, 0, 0, 0));
        for (int i = first; i <= last; i++) {
            group.getChildren().add(rows.get(i));
        }
        return group;
    }

    /**
     * 키 입력을 처리한다. 재확인 중이거나 키 입력 대기 중이면 그 처리가 먼저다.
     */
    private void handleKey(KeyEvent event) {
        if (confirmingRow != NO_CONFIRMING_ROW) {
            handleConfirmation(event);
            event.consume();
            return;
        }

        if (waitingForKey) {
            captureKey(event);
            event.consume();
            return;
        }

        if (editingValue) {
            handleValueEditing(event);
            event.consume();
            return;
        }

        switch (event.getCode()) {
            case UP -> moveSelection(navigator.moveUp());
            case DOWN -> moveSelection(navigator.moveDown());
            case LEFT -> moveSelection(navigator.moveLeft());
            case RIGHT -> moveSelection(navigator.moveRight());
            case ENTER -> activateSelectedRow(true);
            case ESCAPE -> onBack.run();
            default -> {
                return;
            }
        }

        event.consume();
    }

    private void handleKeyReleased(KeyEvent event) {
        if (event.getCode() == CAPTURE_START_KEY) {
            captureStartKeyHeld = false;
            if (openingHandlingWithEnter) {
                openingHandlingWithEnter = false;
                if (selectedIndex == HANDLING_ROW) {
                    event.consume();
                    onOpenHandling.run();
                }
            }
        }
    }

    private void moveSelection(int row) {
        clearConflict();
        selectedIndex = row;
        refreshRows();
    }

    // 값 바꾸는 중: ←/→로 바꾸고, Enter로 확정, ESC로 바꾸기 전 값으로 되돌린다. 다른 키는 무시한다
    private void handleValueEditing(KeyEvent event) {
        switch (event.getCode()) {
            case LEFT -> changeSelectedValue(-1);
            case RIGHT -> changeSelectedValue(1);
            case ENTER -> {
                if (!captureStartKeyHeld) {
                    finishValueEditing(false);
                }
            }
            case ESCAPE -> finishValueEditing(true);
            default -> {
            }
        }
    }

    private void startValueEditing(boolean startedByKeyboard) {
        editingValue = true;
        captureStartKeyHeld = startedByKeyboard;
        settingsBeforeEdit = settings;
        refreshRows();
    }

    // 확정이면 바뀐 값을 그때 한 번만 알리고(저장), 취소면 알리지 않고 화면만 원래 값으로 돌린다
    private void finishValueEditing(boolean cancel) {
        editingValue = false;
        GameSettings original = settingsBeforeEdit;
        settingsBeforeEdit = null;
        if (cancel) {
            settings = original;
        } else if (settings != original) {
            onChange.accept(settings);
        }
        refreshRows();
    }

    /**
     * 클릭한 행을 선택하고 실행한다.
     * 초기화 재확인 중에는 다른 행을 실행하지 않는다.
     *
     * @param rowIndex 클릭한 행 번호
     */
    private void handleRowClick(int rowIndex) {
        if (confirmingRow != NO_CONFIRMING_ROW) {
            return;
        }

        waitingForKey = false;
        if (editingValue) {
            finishValueEditing(true); // 확정하지 않은 값 바꾸기는 취소한다
        }
        captureStartKeyHeld = false;
        clearConflict();

        navigator.select(rowIndex);
        selectedIndex = rowIndex;
        if (isValueRow(rowIndex)) {
            changeSelectedValue(1); // 클릭은 Enter 없이 바로 다음 값으로 바꾼다
        } else {
            activateSelectedRow(false);
        }
        refreshRows();

        scene.getRoot().requestFocus();
    }

    private void changeSelectedValue(int direction) {
        if (selectedIndex == WINDOW_SIZE_ROW) {
            changeWindowSize(direction);
        } else if (selectedIndex == COLOR_BLIND_ROW) {
            toggleColorBlindMode();
        } else if (selectedIndex == REDUCED_EFFECTS_ROW) {
            toggleReducedEffects();
        } else if (selectedIndex == DIFFICULTY_ROW) {
            changeDifficulty(direction);
        } else if (selectedIndex == SOUND_ROW) {
            updateSettings(settings.withSoundEnabled(!settings.isSoundEnabled())); // AI-assisted (sound)
        }
    }

    private void activateSelectedRow(boolean startedByKeyboard) {
        if (isValueRow(selectedIndex)) {
            startValueEditing(startedByKeyboard);
        } else if (isKeyRow(selectedIndex)) {
            startKeyCapture(startedByKeyboard);
        } else if (selectedIndex == BATTLE_KEYS_ROW) {
            onOpenBattleKeys.run();
        } else if (selectedIndex == HANDLING_ROW) {
            if (startedByKeyboard) {
                // Enter를 떼고 화면을 바꿔야 같은 입력이 다음 화면의 적용 버튼을 누르지 않는다.
                openingHandlingWithEnter = true;
            } else {
                onOpenHandling.run();
            }
        } else if (selectedIndex == RESET_DEFAULTS_ROW || selectedIndex == RESET_SCOREBOARD_ROW) {
            startConfirmation();
        } else if (selectedIndex == BACK_ROW) {
            onBack.run();
        }
    }

    private void changeDifficulty(int direction) {
        Difficulty[] difficulties = Difficulty.values();
        int nextIndex = Math.floorMod(settings.getDifficulty().ordinal() + direction, difficulties.length);
        updateSettings(copySettings(settings.getWindowSize(), settings.getKeyBindings(),
            settings.isColorBlindMode(), difficulties[nextIndex], settings.isReducedEffects()));
    }

    private void changeWindowSize(int direction) {
        WindowSize[] sizes = WindowSize.values();
        int nextIndex = Math.floorMod(settings.getWindowSize().ordinal() + direction, sizes.length);
        updateSettings(copySettings(sizes[nextIndex], settings.getKeyBindings(),
            settings.isColorBlindMode(), settings.getDifficulty(), settings.isReducedEffects()));
    }

    private void toggleColorBlindMode() {
        updateSettings(copySettings(settings.getWindowSize(), settings.getKeyBindings(),
            !settings.isColorBlindMode(), settings.getDifficulty(), settings.isReducedEffects()));
    }

    private void toggleReducedEffects() {
        updateSettings(copySettings(settings.getWindowSize(), settings.getKeyBindings(),
            settings.isColorBlindMode(), settings.getDifficulty(), !settings.isReducedEffects()));
    }

    private void changeKeyBinding(GameCommand command, String keyName) {
        if (keyName.equals(settings.getKeyBindings().get(command))) {
            refreshRows();
            return;
        }

        Map<GameCommand, String> newKeyBindings = new HashMap<>(settings.getKeyBindings());
        newKeyBindings.put(command, keyName);
        updateSettings(copySettings(settings.getWindowSize(), newKeyBindings,
            settings.isColorBlindMode(), settings.getDifficulty(), settings.isReducedEffects()));
    }

    // 대전 키는 이 화면에서 바꾸지 않으므로 그대로 옮긴다
    private GameSettings copySettings(WindowSize windowSize, Map<GameCommand, String> keyBindings,
            boolean colorBlindMode, Difficulty difficulty, boolean reducedEffects) {
        return new GameSettings(windowSize, keyBindings, colorBlindMode, difficulty,
            settings.getBattleKeyBindings(), reducedEffects)
            .withItemTutorialHidden(settings.isItemTutorialHidden()) // AI-assisted (item tutorial)
            .withSoundEnabled(settings.isSoundEnabled()) // AI-assisted (sound)
            .withHandlingSettings(settings.getHandlingSettings()); // AI-assisted (handling)
    }

    // 값 바꾸기 중(Enter 확정 전)에는 화면에만 보이고 알리지(저장하지) 않는다
    private void updateSettings(GameSettings newSettings) {
        settings = newSettings;
        refreshRows();
        if (!editingValue) {
            onChange.accept(settings);
        }
    }

    private void startKeyCapture(boolean captureKeyHeld) {
        waitingForKey = true;
        captureStartKeyHeld = captureKeyHeld;
        refreshRows();
    }

    /**
     * 입력 대기 중 눌린 키를 선택한 명령에 배정한다.
     * ESC 는 취소이고, 다른 명령이 쓰는 키는 거부하며 입력 대기를 유지한다.
     */
    private void captureKey(KeyEvent event) {
        if (captureStartKeyHeld && event.getCode() == CAPTURE_START_KEY) {
            return;
        }

        if (event.getCode() == KeyCode.ESCAPE) {
            waitingForKey = false;
            clearConflict();
            refreshRows();
            return;
        }

        GameCommand command = KEY_COMMANDS.get(selectedIndex - FIRST_KEY_ROW);
        String keyName = event.getCode().name();
        Optional<GameCommand> conflict = keyBindingValidator.findConflict(settings.getKeyBindings(), command, keyName);

        if (conflict.isPresent()) {
            showConflict(conflict.get());
            return;
        }

        waitingForKey = false;
        clearConflict();
        changeKeyBinding(command, keyName);
    }

    private void startConfirmation() {
        confirmingRow = selectedIndex;
        showMessage(selectedIndex == RESET_DEFAULTS_ROW
            ? RESET_DEFAULTS_CONFIRMATION_TEXT
            : RESET_SCOREBOARD_CONFIRMATION_TEXT, true);
        refreshRows();
    }

    private void handleConfirmation(KeyEvent event) {
        finishConfirmation(event.getCode() == CONFIRM_KEY);
    }

    private void finishConfirmation(boolean confirmed) {
        if (confirmingRow == NO_CONFIRMING_ROW) {
            return;
        }

        int confirmedRow = confirmingRow;
        confirmingRow = NO_CONFIRMING_ROW;
        showMessage(EMPTY_TEXT, false);

        if (confirmed) {
            if (confirmedRow == RESET_DEFAULTS_ROW) {
                updateSettings(GameSettings.defaults());
                showMessage(DEFAULTS_RESET_MESSAGE, false);
            } else if (confirmedRow == RESET_SCOREBOARD_ROW) {
                onResetScoreboard.run();
                showMessage(SCOREBOARD_RESET_MESSAGE, false);
            }
        }

        refreshRows();
    }

    private void refreshRows() {
        for (int i = 0; i < rows.size(); i++) {
            SettingsRow row = rows.get(i);
            row.setSelected(i == selectedIndex);
            row.setEditing(i == selectedIndex && editingValue);
            row.setName(createRowName(i));
            showRowValue(row, i);
        }

        backButton.getStyleClass().remove(SettingsRow.SELECTED_STYLE_CLASS);
        if (selectedIndex == BACK_ROW) {
            backButton.getStyleClass().add(SettingsRow.SELECTED_STYLE_CLASS);
        }
        showKeyHints();
    }

    // 지금 상태에서 쓸 수 있는 키만 아래에 보여 준다
    private void showKeyHints() {
        keyHints.clear();
        if (editingValue) {
            keyHints.add("값 변경", "LEFT", "RIGHT").add("확정", "ENTER").add("취소", "ESCAPE");
        } else if (waitingForKey) {
            keyHints.add("새 키를 누르세요").add("취소", "ESCAPE");
        } else if (confirmingRow != NO_CONFIRMING_ROW) {
            keyHints.add("확인", "Y").add("취소", "ESCAPE");
        } else {
            keyHints.add("이동", "UP", "DOWN", "LEFT", "RIGHT").add("선택·바꾸기", "ENTER").add("메뉴로", "ESCAPE");
        }
    }

    private String createRowName(int rowIndex) {
        if (rowIndex == WINDOW_SIZE_ROW) {
            return WINDOW_SIZE_TEXT;
        }
        if (rowIndex == COLOR_BLIND_ROW) {
            return COLOR_BLIND_TEXT;
        }
        if (rowIndex == REDUCED_EFFECTS_ROW) {
            return REDUCED_EFFECTS_TEXT;
        }
        if (rowIndex == DIFFICULTY_ROW) {
            return DIFFICULTY_TEXT;
        }
        if (rowIndex == SOUND_ROW) {
            return SOUND_TEXT; // AI-assisted (sound)
        }
        if (isKeyRow(rowIndex)) {
            return getCommandText(KEY_COMMANDS.get(rowIndex - FIRST_KEY_ROW));
        }
        if (rowIndex == BATTLE_KEYS_ROW) {
            return BATTLE_KEYS_ROW_TEXT;
        }
        if (rowIndex == HANDLING_ROW) {
            return "조작 감도 (테트리스)";
        }
        if (rowIndex == RESET_DEFAULTS_ROW) {
            return RESET_DEFAULTS_ROW_TEXT;
        }
        return RESET_SCOREBOARD_ROW_TEXT;
    }

    private void showRowValue(SettingsRow row, int rowIndex) {
        if (rowIndex == WINDOW_SIZE_ROW) {
            row.showValue(getWindowSizeText(settings.getWindowSize()));
        } else if (rowIndex == COLOR_BLIND_ROW) {
            row.showValue(getOnOffText(settings.isColorBlindMode()));
        } else if (rowIndex == REDUCED_EFFECTS_ROW) {
            row.showValue(getOnOffText(settings.isReducedEffects()));
        } else if (rowIndex == DIFFICULTY_ROW) {
            row.showValue(settings.getDifficulty().getDisplayName());
        } else if (rowIndex == SOUND_ROW) {
            row.showValue(getOnOffText(settings.isSoundEnabled())); // AI-assisted (sound)
        } else if (isKeyRow(rowIndex)) {
            GameCommand command = KEY_COMMANDS.get(rowIndex - FIRST_KEY_ROW);
            if (rowIndex == selectedIndex && waitingForKey) {
                row.showWaiting(WAITING_KEY_TEXT, !settings.isReducedEffects());
            } else {
                row.showKey(settings.getKeyBindings().get(command));
            }
        } else if (rowIndex == BATTLE_KEYS_ROW || rowIndex == HANDLING_ROW) {
            row.showValue(OPEN_TEXT);
        } else {
            row.showValue(confirmingRow == rowIndex ? CONFIRM_VALUE_TEXT : EMPTY_TEXT);
        }
    }

    private String getOnOffText(boolean on) {
        return on ? ON_TEXT : OFF_TEXT;
    }

    private String getWindowSizeText(WindowSize windowSize) {
        return switch (windowSize) {
            case SMALL -> SMALL_SIZE_TEXT;
            case MEDIUM -> MEDIUM_SIZE_TEXT;
            case LARGE -> LARGE_SIZE_TEXT;
        };
    }

    private String getCommandText(GameCommand command) {
        return COMMAND_TEXTS.getOrDefault(command, command.name());
    }

    // ←/→로 값을 고르는 줄 (화면 크기, 색맹 모드, 효과 줄이기, 난이도, 소리)
    private boolean isValueRow(int rowIndex) {
        return rowIndex >= WINDOW_SIZE_ROW && rowIndex <= SOUND_ROW; // AI-assisted (sound)
    }

    private boolean isKeyRow(int rowIndex) {
        return rowIndex >= FIRST_KEY_ROW && rowIndex < BATTLE_KEYS_ROW;
    }

    private void showConflict(GameCommand conflictCommand) {
        showMessage(String.format(CONFLICT_MESSAGE_FORMAT, getCommandText(conflictCommand)), true);

        SettingsRow row = rows.get(selectedIndex);
        row.setConflict(true);
        if (!settings.isReducedEffects()) {
            row.shake();
        }
    }

    private void clearConflict() {
        showMessage(EMPTY_TEXT, false);

        for (SettingsRow row : rows) {
            row.setConflict(false);
        }
    }

    // error가 true면 빨간 글자(충돌, 재확인 안내)
    private void showMessage(String text, boolean error) {
        messageLabel.setText(text);
        messageLabel.getStyleClass().remove(ERROR_STYLE_CLASS);
        if (error) {
            messageLabel.getStyleClass().add(ERROR_STYLE_CLASS);
        }
    }
}
// AI-assisted code end

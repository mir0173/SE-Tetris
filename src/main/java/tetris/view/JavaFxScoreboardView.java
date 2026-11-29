package tetris.view;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import tetris.model.Difficulty;
import tetris.model.GameMode;
import tetris.scoreboard.ScoreCategory;
import tetris.scoreboard.ScoreEntry;
import tetris.scoreboard.Scoreboard;
import tetris.scoreboard.ScoreboardGroup;

// AI-assisted code start
/**
 * 스코어보드 화면. 모드(일반·아이템·뿌요)와 난이도를 골라 상위 10개 기록을 본다.
 * 뿌요는 난이도 구분이 없어서 뿌요를 고르면 난이도 줄은 흐려지고 ↑/↓로도 건너뛴다.
 * 1~3위 순위 칸은 금·은·동으로 칠하고(번호도 그대로 보임), 방금 세운 기록 줄은 파랗게 강조하고 ★을 붙인다.
 * 모드·난이도 칸과 양옆 ◀ ▶는 마우스로 눌러도 바꿀 수 있다 (누른 줄로 키보드 포커스도 옮긴다).
 */
public class JavaFxScoreboardView {
    private static final double SCOREBOARD_WIDTH = 500;
    private static final double ROOT_SPACING = 12;
    private static final double ROOT_PADDING = 25;
    private static final double TAB_OVERLAP = -1.5; // 붙은 버튼 칸의 테두리를 겹친다
    private static final double TAB_ARROW_GAP = 10;
    private static final double CELL_PADDING = 8;
    private static final double ROW_GAP = 3;
    private static final double MENU_SPACING = 10;
    private static final double CELL_FONT_SIZE = 16;
    private static final double TITLE_FONT_SIZE = 26;
    private static final double TAB_FONT_SIZE = Font.getDefault().getSize();
    private static final double MENU_BUTTON_WIDTH = 180;
    private static final double MENU_MARKER_SPACING = 16;
    private static final double RANK_COLUMN_WIDTH = 44;
    private static final double NAME_COLUMN_WIDTH = 220;
    private static final double SCORE_COLUMN_WIDTH = 110;
    private static final double MARKER_COLUMN_WIDTH = 34;

    /** 1~3위 순위 칸의 스타일 클래스 (색 + 번호로 구분, 색만으로 구분하지 않음) */
    static final List<String> MEDAL_STYLE_CLASSES = List.of("medal-gold", "medal-silver", "medal-bronze");
    static final String MEDAL_STYLE_CLASS = "medal";
    static final String HIGHLIGHT_STYLE_CLASS = "score-highlight";
    static final String EMPTY_STYLE_CLASS = "score-empty";
    static final String TAB_STYLE_CLASS = "score-tab";
    static final String TAB_SELECTED_STYLE_CLASS = "on";
    static final String TAB_DISABLED_STYLE_CLASS = "off";
    private static final String CELL_STYLE_CLASS = "score-cell";
    private static final String FIRST_CELL_STYLE_CLASS = "first";
    private static final String LAST_CELL_STYLE_CLASS = "last";

    private static final String TITLE_TEXT = "HIGH SCORE";
    private static final Map<GameMode, String> MODE_TEXTS = Map.of(
        GameMode.NORMAL, "일반",
        GameMode.ITEM, "아이템",
        GameMode.PUYO, "뿌요");
    private static final String LEFT_ARROW_TEXT = "◀";
    private static final String RIGHT_ARROW_TEXT = "▶";
    private static final String EMPTY_NAME_TEXT = "---";
    private static final String EMPTY_SCORE_TEXT = "000000";
    private static final String HIGHLIGHT_MARKER_TEXT = "★";
    private static final String NO_MARKER_TEXT = "";
    private static final String MENU_BACK_TEXT = "메뉴로 돌아가기";
    private static final String MENU_EXIT_TEXT = "게임 종료";
    private static final String MENU_LEFT_MARKER_TEXT = "▶";
    private static final String MENU_RIGHT_MARKER_TEXT = "◀";
    private static final String MODE_ROW_ID = "modeRow";
    private static final String DIFFICULTY_ROW_ID = "difficultyRow";
    private static final String SCORE_GRID_ID = "scoreGrid";
    private static final String MENU_BOX_ID = "menuBox";
    private static final String CONTENT_ID = "scoreboard-content";
    private static final int MAX_ROWS = 10;
    private static final int RANK_COLUMN = 0;
    private static final int NAME_COLUMN = 1;
    private static final int SCORE_COLUMN = 2;
    private static final int MARKER_COLUMN = 3;
    private static final int FOCUS_MODE = 0;
    private static final int FOCUS_DIFFICULTY = 1;
    private static final int FOCUS_BACK = 2;
    private static final int FOCUS_ROW_COUNT = 4;

    private final ScoreboardGroup group;
    private final UUID highlightEntryId;
    private final Runnable onBack;
    private final Runnable onExit;
    private final HBox modeRow = new HBox();
    private final HBox difficultyRow = new HBox();
    private final GridPane scoreGrid = new GridPane();
    private final VBox menuBox = new VBox(MENU_SPACING);
    private final List<Runnable> menuActions = new ArrayList<>();
    private final Scene scene;

    private ScoreCategory currentCategory;
    private Difficulty lastDifficulty; // 뿌요를 지나 일반·아이템으로 돌아올 때 쓸 난이도
    private int focusedRow;

    public JavaFxScoreboardView(ScoreboardGroup group, ScoreCategory initialCategory,
        UUID highlightEntryId, Runnable onBack, Runnable onExit) {
        this.group = Objects.requireNonNull(group, "group is null");
        this.currentCategory = Objects.requireNonNull(initialCategory, "initialCategory is null");
        this.highlightEntryId = highlightEntryId;
        this.onBack = Objects.requireNonNull(onBack, "onBack is null");
        this.onExit = Objects.requireNonNull(onExit, "onExit is null");
        this.lastDifficulty = initialCategory.difficulty();

        modeRow.setId(MODE_ROW_ID);
        modeRow.setAlignment(Pos.CENTER);
        difficultyRow.setId(DIFFICULTY_ROW_ID);
        difficultyRow.setAlignment(Pos.CENTER);
        scoreGrid.setId(SCORE_GRID_ID);
        scoreGrid.setAlignment(Pos.CENTER);
        scoreGrid.setVgap(ROW_GAP);
        double[] columnWidths = {RANK_COLUMN_WIDTH, NAME_COLUMN_WIDTH, SCORE_COLUMN_WIDTH, MARKER_COLUMN_WIDTH};
        for (double columnWidth : columnWidths) {
            ColumnConstraints column = new ColumnConstraints();
            column.setMinWidth(columnWidth);
            column.setPrefWidth(columnWidth);
            column.setMaxWidth(columnWidth);
            scoreGrid.getColumnConstraints().add(column);
        }
        menuBox.setId(MENU_BOX_ID);
        menuBox.setAlignment(Pos.CENTER);

        createMenu();
        updateTabs();
        updateRows();
        updateFocus();

        Label title = new Label(TITLE_TEXT);
        title.setFont(Theme.monoFont(FontWeight.BOLD, TITLE_FONT_SIZE));
        VBox root = new VBox(ROOT_SPACING, title, modeRow, difficultyRow, scoreGrid, menuBox);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(ROOT_PADDING));
        root.setId(CONTENT_ID);

        KeyHintBar keyHints = new KeyHintBar()
            .add("줄 이동", "UP", "DOWN")
            .add("모드·난이도", "LEFT", "RIGHT")
            .add("선택", "ENTER")
            .add("메뉴로", "ESCAPE")
            .add("종료", "Q");
        BorderPane frame = new BorderPane(root);
        frame.setBottom(keyHints);

        // 높이는 내용에 맞춘다 (글꼴·화면 배율이 달라도 아래가 잘리지 않게)
        frame.setPrefWidth(SCOREBOARD_WIDTH);
        scene = new Scene(frame);
        Theme.apply(scene);
        scene.addEventFilter(KeyEvent.KEY_PRESSED, this::handleKey);
    }

    public Scene getScene() {
        return scene;
    }

    /**
     * 현재 조합에 맞게 모드 줄과 난이도 줄(붙은 버튼 칸)을 다시 만든다.
     * 고른 칸은 먹색으로 채운다. 뿌요면 난이도 칸은 모두 흐리게 둔다.
     */
    private void updateTabs() {
        modeRow.getChildren().clear();
        difficultyRow.getChildren().clear();

        modeRow.getChildren().add(createArrow(LEFT_ARROW_TEXT, FOCUS_MODE, -1));
        for (GameMode mode : GameMode.values()) {
            Label tab = createTab(MODE_TEXTS.get(mode), modeRow.getChildren().size() == 1);
            if (mode == currentCategory.mode()) {
                tab.getStyleClass().add(TAB_SELECTED_STYLE_CLASS);
            }
            onClick(tab, () -> selectMode(mode));
            modeRow.getChildren().add(tab);
        }
        modeRow.getChildren().add(createArrow(RIGHT_ARROW_TEXT, FOCUS_MODE, 1));

        difficultyRow.getChildren().add(createArrow(LEFT_ARROW_TEXT, FOCUS_DIFFICULTY, -1));
        for (Difficulty difficulty : Difficulty.values()) {
            Label tab = createTab(difficulty.name(), difficultyRow.getChildren().size() == 1);
            if (!currentCategory.hasDifficulty()) {
                tab.getStyleClass().add(TAB_DISABLED_STYLE_CLASS); // 뿌요: 눌러도 반응하지 않는다
            } else {
                if (difficulty == currentCategory.difficulty()) {
                    tab.getStyleClass().add(TAB_SELECTED_STYLE_CLASS);
                }
                onClick(tab, () -> selectDifficulty(difficulty));
            }
            difficultyRow.getChildren().add(tab);
        }
        difficultyRow.getChildren().add(createArrow(RIGHT_ARROW_TEXT, FOCUS_DIFFICULTY, 1));
        // 다시 만든 탭 글자에도 테마 글꼴을 입힌다
        Theme.useThemeFonts(modeRow);
        Theme.useThemeFonts(difficultyRow);
    }

    private Label createTab(String text, boolean first) {
        Label tab = new Label(text);
        tab.getStyleClass().add(TAB_STYLE_CLASS);
        tab.setFont(Theme.uiFont(FontWeight.BOLD, TAB_FONT_SIZE));
        if (!first) {
            HBox.setMargin(tab, new Insets(0, 0, 0, TAB_OVERLAP));
        }
        return tab;
    }

    // 줄 양옆 ◀ ▶. 누르면 그 줄로 포커스를 옮기고 한 칸 바꾼다
    private Label createArrow(String text, int row, int direction) {
        Label arrow = new Label(text);
        arrow.getStyleClass().add("score-tab-arrow");
        HBox.setMargin(arrow, new Insets(0, TAB_ARROW_GAP, 0, TAB_ARROW_GAP));
        onClick(arrow, () -> {
            focusedRow = row;
            changeValue(direction);
            updateFocus();
        });
        return arrow;
    }

    private void onClick(Label label, Runnable action) {
        label.setCursor(Cursor.HAND);
        label.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY) {
                action.run();
                event.consume();
            }
        });
    }

    // 모드 칸을 눌렀을 때: 그 모드로 바꾸고 모드 줄에 포커스 (일반·아이템은 마지막에 보던 난이도로)
    private void selectMode(GameMode mode) {
        focusedRow = FOCUS_MODE;
        ScoreCategory selected = new ScoreCategory(mode, lastDifficulty);
        showCategory(selected);
    }

    // 난이도 칸을 눌렀을 때: 그 난이도로 바꾸고 난이도 줄에 포커스
    private void selectDifficulty(Difficulty difficulty) {
        focusedRow = FOCUS_DIFFICULTY;
        lastDifficulty = difficulty;
        showCategory(new ScoreCategory(currentCategory.mode(), difficulty));
    }

    private void showCategory(ScoreCategory category) {
        currentCategory = category;
        updateTabs();
        updateRows();
        updateFocus();
    }

    /**
     * 현재 조합의 기록으로 순위 표를 10줄로 다시 채운다. 줄마다 순위·이름·점수·★ 네 칸이다.
     */
    private void updateRows() {
        scoreGrid.getChildren().clear();

        Scoreboard scoreboard = group.getScoreboard(currentCategory);
        List<ScoreEntry> entries = scoreboard.getEntries();
        int highlightedRank = scoreboard.getRank(highlightEntryId);

        for (int row = 0; row < MAX_ROWS; row++) {
            boolean hasEntry = row < entries.size();
            ScoreEntry entry = hasEntry ? entries.get(row) : null;
            boolean highlighted = row + 1 == highlightedRank;

            Label rankLabel = createCell(String.format("%02d", row + 1), Pos.CENTER,
                Theme.monoFont(FontWeight.BOLD, CELL_FONT_SIZE));
            Label nameLabel = createCell(hasEntry ? entry.getName() : EMPTY_NAME_TEXT, Pos.CENTER_LEFT,
                Theme.uiFont(FontWeight.BOLD, CELL_FONT_SIZE));
            Label scoreLabel = createCell(hasEntry ? String.format("%06d", entry.getScore()) : EMPTY_SCORE_TEXT,
                Pos.CENTER_RIGHT, Theme.monoFont(FontWeight.BOLD, CELL_FONT_SIZE));
            Label markerLabel = createCell(highlighted ? HIGHLIGHT_MARKER_TEXT : NO_MARKER_TEXT, Pos.CENTER,
                Theme.uiFont(FontWeight.BOLD, CELL_FONT_SIZE));
            rankLabel.getStyleClass().add(FIRST_CELL_STYLE_CLASS);
            markerLabel.getStyleClass().add(LAST_CELL_STYLE_CLASS);

            List<Label> cells = List.of(rankLabel, nameLabel, scoreLabel, markerLabel);
            if (!hasEntry) {
                cells.forEach(cell -> cell.getStyleClass().add(EMPTY_STYLE_CLASS));
            }
            if (hasEntry && row < MEDAL_STYLE_CLASSES.size()) {
                rankLabel.getStyleClass().addAll(MEDAL_STYLE_CLASS, MEDAL_STYLE_CLASSES.get(row));
            }
            if (highlighted) {
                cells.forEach(cell -> cell.getStyleClass().add(HIGHLIGHT_STYLE_CLASS));
            }

            scoreGrid.add(rankLabel, RANK_COLUMN, row);
            scoreGrid.add(nameLabel, NAME_COLUMN, row);
            scoreGrid.add(scoreLabel, SCORE_COLUMN, row);
            scoreGrid.add(markerLabel, MARKER_COLUMN, row);
        }
    }

    /**
     * 순위 표의 한 칸을 만든다. 칸들이 이어져 줄마다 한 장의 카드처럼 보인다.
     */
    private Label createCell(String text, Pos alignment, Font font) {
        Label cell = new Label(text);
        cell.setFont(font);
        cell.setMaxWidth(Double.MAX_VALUE);
        cell.setMaxHeight(Double.MAX_VALUE);
        cell.setAlignment(alignment);
        cell.getStyleClass().add(CELL_STYLE_CLASS);
        cell.setPadding(new Insets(2, CELL_PADDING, 2, CELL_PADDING));
        return cell;
    }

    /**
     * 아래 메뉴(메뉴로 돌아가기, 게임 종료)를 만든다.
     */
    private void createMenu() {
        menuActions.clear();
        menuBox.getChildren().clear();

        List<String> menuTexts = List.of(MENU_BACK_TEXT, MENU_EXIT_TEXT);
        List<Runnable> actions = List.of(onBack, onExit);
        for (int index = 0; index < menuTexts.size(); index++) {
            Runnable action = actions.get(index);
            menuActions.add(action);

            Label leftMarker = new Label(MENU_LEFT_MARKER_TEXT);
            Button button = new Button(menuTexts.get(index));
            button.setPrefWidth(MENU_BUTTON_WIDTH);
            button.setFocusTraversable(false);
            button.setOnAction(event -> action.run());
            Label rightMarker = new Label(MENU_RIGHT_MARKER_TEXT);

            HBox menuRow = new HBox(MENU_MARKER_SPACING, leftMarker, button, rightMarker);
            menuRow.setAlignment(Pos.CENTER);
            menuBox.getChildren().add(menuRow);
        }
    }

    /**
     * 포커스가 있는 줄의 양옆 표시(◀ ▶)만 보이게 한다.
     */
    private void updateFocus() {
        modeRow.getChildren().get(0).setVisible(focusedRow == FOCUS_MODE);
        modeRow.getChildren().get(modeRow.getChildren().size() - 1)
            .setVisible(focusedRow == FOCUS_MODE);
        difficultyRow.getChildren().get(0).setVisible(focusedRow == FOCUS_DIFFICULTY);
        difficultyRow.getChildren().get(difficultyRow.getChildren().size() - 1)
            .setVisible(focusedRow == FOCUS_DIFFICULTY);

        for (int index = 0; index < menuBox.getChildren().size(); index++) {
            HBox menuRow = (HBox) menuBox.getChildren().get(index);
            boolean selected = focusedRow == FOCUS_BACK + index;
            menuRow.getChildren().get(0).setVisible(selected);
            menuRow.getChildren().get(2).setVisible(selected);
        }
    }

    /**
     * 키 입력을 처리한다.
     */
    private void handleKey(KeyEvent event) {
        switch (event.getCode()) {
            case LEFT -> {
                event.consume();
                changeValue(-1);
            }
            case RIGHT -> {
                event.consume();
                changeValue(1);
            }
            case UP -> {
                event.consume();
                moveFocus(-1);
            }
            case DOWN -> {
                event.consume();
                moveFocus(1);
            }
            case ENTER -> {
                event.consume();
                if (focusedRow >= FOCUS_BACK) {
                    menuActions.get(focusedRow - FOCUS_BACK).run();
                }
            }
            case ESCAPE -> {
                event.consume();
                onBack.run();
            }
            case Q -> {
                event.consume();
                onExit.run();
            }
            default -> {
            }
        }
    }

    /**
     * 포커스 줄을 이동한다. 뿌요를 보고 있으면 난이도 줄은 건너뛴다.
     *
     * @param direction 이동할 줄 수
     */
    private void moveFocus(int direction) {
        do {
            focusedRow = Math.floorMod(focusedRow + direction, FOCUS_ROW_COUNT);
        } while (focusedRow == FOCUS_DIFFICULTY && !currentCategory.hasDifficulty());
        updateFocus();
    }

    /**
     * 현재 포커스 줄의 값을 변경한다.
     * 뿌요를 지나 일반·아이템으로 돌아오면 마지막에 보던 난이도로 돌아간다.
     *
     * @param direction 이동할 값의 수
     */
    private void changeValue(int direction) {
        if (focusedRow == FOCUS_MODE) {
            ScoreCategory moved = currentCategory.moveMode(direction);
            currentCategory = moved.hasDifficulty() ? new ScoreCategory(moved.mode(), lastDifficulty) : moved;
        } else if (focusedRow == FOCUS_DIFFICULTY && currentCategory.hasDifficulty()) {
            currentCategory = currentCategory.moveDifficulty(direction);
            lastDifficulty = currentCategory.difficulty();
        } else {
            return;
        }

        showCategory(currentCategory);
    }
}
// AI-assisted code end

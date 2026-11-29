package tetris.view;

import java.util.List;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;
import tetris.model.PieceType;

public class JavaFxStartMenuView {

    private static final double MENU_WIDTH = 500;
    private static final double MENU_HEIGHT = 600;
    private static final double BUTTON_WIDTH = 220; // AI-assisted (redesign)
    private static final double BUTTON_HEIGHT = 36; // AI-assisted (redesign)
    // AI-assisted code start (redesign)
    private static final String TITLE_TEXT = "TETRIS";
    private static final String TITLE_ID = "start-menu-title";
    private static final double TITLE_FONT_SIZE = 44;
    private static final double BUTTON_SPACING = 7;
    private static final double GROUP_GAP = 10; // 게임 / 대전 / 그 밖의 메뉴 묶음 사이
    private static final double LOGO_CELL = 18;
    private static final double LOGO_WIDTH = LOGO_CELL * 3 + 8;
    private static final double LOGO_TOP = LOGO_CELL * 0.75; // 치수선 자리
    private static final double LOGO_HEIGHT = LOGO_TOP + LOGO_CELL * 3 + 2;
    // AI-assisted code end

    private final Scene scene;
    private final List<Button> menuButtons;

    /**
     * 시작 메뉴 화면을 구성하고 각 버튼에 실행할 동작을 연결한다 (배경 블록은 움직인다)
     *
     * @param onStartGame     게임 시작 버튼을 선택했을 때 실행할 동작
     * @param onStartItemGame 아이템 모드 버튼을 선택했을 때 실행할 동작
     * @param onStartPuyo 뿌요 모드 버튼을 선택했을 때 실행할 동작
     * @param onStartLocalBattle 로컬 대전 버튼을 선택했을 때 실행할 동작
     * @param onStartP2p      P2P 대전 버튼을 선택했을 때 실행할 동작
     * @param onSettings      설정 버튼을 선택했을 때 실행할 동작
     * @param onScoreboard    스코어보드 버튼을 선택했을 때 실행할 동작
     * @param onExit          종료 버튼을 선택했을 때 실행할 동작
     */
    public JavaFxStartMenuView(Runnable onStartGame, Runnable onStartItemGame, Runnable onStartPuyo,
            Runnable onStartLocalBattle, Runnable onStartP2p, Runnable onSettings, Runnable onScoreboard, Runnable onExit) {
        this(onStartGame, onStartItemGame, onStartPuyo, onStartLocalBattle, onStartP2p, onSettings, onScoreboard,
                onExit, false);
    }

    // AI-assisted code start (redesign)
    /**
     * 시작 메뉴 화면을 구성한다.
     *
     * @param reducedEffects true면 배경 블록을 움직이지 않는다 (설정의 효과 줄이기)
     */
    public JavaFxStartMenuView(Runnable onStartGame, Runnable onStartItemGame, Runnable onStartPuyo,
            Runnable onStartLocalBattle, Runnable onStartP2p, Runnable onSettings, Runnable onScoreboard,
            Runnable onExit, boolean reducedEffects) {
        Button startButton = createButton("일반 모드 시작", onStartGame);
        Button itemModeButton = createButton("아이템 모드 시작", onStartItemGame);
        Button puyoButton = createButton("뿌요 모드 시작", onStartPuyo);
        Button localBattleButton = createButton("로컬 대전", onStartLocalBattle);
        Button p2pButton = createButton("P2P 대전", onStartP2p);
        Button settingsButton = createButton("설정", onSettings);
        Button scoreboardButton = createButton("스코어보드", onScoreboard);
        Button exitButton = createButton("종료", onExit);

        menuButtons = List.of(startButton, itemModeButton, puyoButton, localBattleButton, p2pButton, settingsButton,
                scoreboardButton, exitButton);

        VBox buttons = new VBox(BUTTON_SPACING);
        buttons.setAlignment(Pos.CENTER);
        buttons.getChildren().addAll(menuButtons);
        VBox.setMargin(localBattleButton, new Insets(GROUP_GAP, 0, 0, 0));
        VBox.setMargin(settingsButton, new Insets(GROUP_GAP, 0, 0, 0));


        VBox root = new VBox(22, createLogo(), buttons);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(20));

        KeyHintBar keyHints = new KeyHintBar()
                .add("이동", "UP", "DOWN")
                .add("선택", "ENTER");
        BorderPane frame = new BorderPane(root);
        frame.setBottom(keyHints);

        StackPane layers = new StackPane(new FallingBlocksBackground(!reducedEffects), frame);

        scene = new Scene(layers, MENU_WIDTH, MENU_HEIGHT);
        Theme.apply(scene);
        scene.addEventFilter(KeyEvent.KEY_PRESSED, this::handleMenuKey);
    }
    // AI-assisted code end

    public Scene getScene() {
        return scene;
    }

    /**
     * 게임 시작 버튼에 키보드 포커스를 요청한다
     */
    public void focusFirstButton() {
        menuButtons.get(0).requestFocus();
    }

    // AI-assisted code start (redesign)
    // 왼쪽: 치수선이 붙은 T 블록 그림, 오른쪽: 게임 이름
    private Node createLogo() {
        Canvas mark = new Canvas(LOGO_WIDTH, LOGO_HEIGHT);
        GraphicsContext graphics = mark.getGraphicsContext2D();
        BlockRenderer renderer = new BlockRenderer(false);
        double left = 4;
        double top = LOGO_TOP;
        for (int column = 0; column < 3; column++) {
            renderer.drawBlock(graphics, left + column * LOGO_CELL, top, LOGO_CELL, PieceType.T, null);
        }
        renderer.drawBlock(graphics, left + LOGO_CELL, top + LOGO_CELL, LOGO_CELL, PieceType.T, null);
        renderer.drawBlock(graphics, left + LOGO_CELL, top + LOGO_CELL * 2, LOGO_CELL, PieceType.T, null);

        // T 블록 위 치수선 (도면 느낌)
        double lineY = top - 6.5;
        double right = left + LOGO_CELL * 3;
        graphics.setStroke(BlockRenderer.CLEARING_FILL);
        graphics.setLineWidth(1);
        graphics.strokeLine(left, lineY, right, lineY);
        graphics.strokeLine(left + 0.5, lineY - 4, left + 0.5, lineY + 4);
        graphics.strokeLine(right - 0.5, lineY - 4, right - 0.5, lineY + 4);
        graphics.strokePolyline(new double[] {left + 5, left + 1, left + 5}, new double[] {lineY - 3, lineY, lineY + 3}, 3);
        graphics.strokePolyline(new double[] {right - 5, right - 1, right - 5}, new double[] {lineY - 3, lineY, lineY + 3}, 3);

        Label title = new Label(TITLE_TEXT);
        title.setId(TITLE_ID);
        title.setFont(Theme.monoFont(FontWeight.BOLD, TITLE_FONT_SIZE));
        HBox logo = new HBox(14, mark, title);
        logo.setAlignment(Pos.CENTER);
        return logo;
    }
    // AI-assisted code end

    /**
     * 실행할 동작을 연결한 메뉴 버튼을 생성한다
     *
     * @param text   버튼에 표시할 문구
     * @param action 버튼을 선택했을 때 실행할 동작
     * @return 생성된 메뉴 버튼
     */
    private Button createButton(String text, Runnable action) {
        Button button = new Button(text);
        button.setPrefWidth(BUTTON_WIDTH);
        button.setPrefHeight(BUTTON_HEIGHT);
        button.setOnAction(event -> action.run());
        return button;
    }

    /**
     * 위아래 방향키로 이동하고 Enter 키로 실행한다
     * 처리한 키 이벤트는 소비한다.
     *
     * @param event 메뉴 화면에서 발생한 키 입력 이벤트
     */
    private void handleMenuKey(KeyEvent event) {
        switch (event.getCode()) {
            case UP -> {
                moveFocus(-1);
                event.consume();
            }
            case DOWN -> {
                moveFocus(1);
                event.consume();
            }
            case ENTER -> {
                event.consume();
                activateFocusedButton();
            }
            default -> {

            }
        }
    }

    /**
     * 지정한 방향으로 키보드 포커스를 이동한다
     * 목록을 순환하며 선택된 메뉴가 없으면 첫 번째 메뉴로 포커스를 이동한다
     *
     * @param direction 이전 메뉴는 -1, 다음 메뉴는 1
     */
    private void moveFocus(int direction) {
        int currentIndex = menuButtons.indexOf(scene.getFocusOwner());
        int newIndex = currentIndex < 0 ? 0 : Math.floorMod(currentIndex + direction, menuButtons.size());
        menuButtons.get(newIndex).requestFocus();
    }

    /**
     * 현재 키보드 포커스가 있는 메뉴 버튼을 실행한다
     * 포커스가 없으면 아무 동작도 하지 않는다
     */
    private void activateFocusedButton() {
        int currentIndex = menuButtons.indexOf(scene.getFocusOwner());
        if (currentIndex >= 0) {
            menuButtons.get(currentIndex).fire();
        }
    }
}

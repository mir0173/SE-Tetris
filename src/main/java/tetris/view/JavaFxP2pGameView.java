package tetris.view;

import java.util.Locale;
import java.util.function.IntConsumer;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import tetris.battle.MatchResult;
import tetris.model.GameSnapshot;
import tetris.model.GameCommand;
import tetris.network.PeerHealth;
import tetris.settings.GameSettings;

public final class JavaFxP2pGameView {
    private static final double SPACING = 12;
    // AI-assisted code start (p2p result) 창 기본 크기 (화면 크기 배율을 곱함). 높이는 LEVEL 칸이 생긴 보드 옆 칸과
    // 위쪽 알약 줄, 결과 띠가 모두 들어가도록 720 (680이면 작은 창에서 보드 아래가 잘렸음)
    private static final double SCENE_WIDTH = 980;
    private static final double SCENE_HEIGHT = 720;
    private static final double RESULT_BAND_PADDING = 10;
    private static final double RESULT_BAND_SPACING = 28;
    private static final double RESULT_SCORE_FONT_SIZE = 24;
    private static final String RETURN_TEXT = "대기실로";
    // AI-assisted code end
    private static final double PADDING = 16;
    private final JavaFxGameView localView;
    private final JavaFxGameView remoteView;
    private final Label status = new Label();
    private final Label remoteStatus = new Label("상대 상태 정보를 기다립니다.");
    private final Label timeLeft = new Label();
    private final Label health = new Label();
    private final Button back = new Button("기권하고 종료");
    private final Scene scene;
    // AI-assisted code start (p2p result) 경기가 끝나면 보드 아래에 나오는 결과 띠 (시간제한이면 점수 + [대기실로] + 키 안내)
    private final HBox resultBand = new HBox(RESULT_BAND_SPACING);
    private final Label myScore = new Label();
    private final Label otherScore = new Label();
    private final boolean timeLimit;
    private final HBox header;
    // AI-assisted code end

    public JavaFxP2pGameView(GameSettings settings, Runnable onReturnToLobby) {
        this(settings, false, onReturnToLobby);
    }

    // AI-assisted code start (p2p result)
    /**
     * @param timeLimit 시간제한 모드면 true. 결과 띠에 두 사람의 점수를 보인다.
     *                  다른 모드는 블록을 더 못 쌓은 쪽이 지므로(점수와 무관) 점수를 보이지 않는다
     */
    // AI-assisted code end
    public JavaFxP2pGameView(GameSettings settings, boolean timeLimit, Runnable onReturnToLobby) {
        this.timeLimit = timeLimit; // AI-assisted (p2p result)
        localView = JavaFxGameView.createEmbedded(settings);
        remoteView = JavaFxGameView.createEmbedded(settings);
        localView.setKeyHelpText(settings.getKeyBindings().get(GameCommand.HOLD) + ": 홀드\n"
                + settings.getKeyBindings().get(GameCommand.QUIT_GAME) + ": 기권 / 대기실");
        remoteView.setKeyHelpText("상대 화면");
        localView.getContent().setId("p2p-local-panel");
        remoteView.getContent().setId("p2p-remote-panel");
        remoteView.getContent().setFocusTraversable(false);
        remoteView.getContent().setMouseTransparent(true);
        localView.getContent().setOnMousePressed(event -> localView.getContent().requestFocus());
        back.setId("p2p-battle-back");
        back.setOnAction(event -> onReturnToLobby.run());
        status.setId("p2p-battle-status");
        status.setWrapText(true);
        remoteStatus.setWrapText(true);
        timeLeft.setId("p2p-battle-time-left");
        health.setId("p2p-battle-health");
        for (Label label : new Label[]{status, timeLeft, health}) {
            label.visibleProperty().bind(label.textProperty().isNotEmpty());
            label.managedProperty().bind(label.visibleProperty());
        }
        // AI-assisted code start (redesign) 이름 색(나 파랑, 상대 빨강), 남은 시간·연결 상태는 알약 칸, 결과는 굵게.
        // 작은 창에서 보드가 잘리지 않도록 글자 크기는 키우지 않는다
        HBox boards = new HBox(SPACING,
                new VBox(SPACING, createName("나", JavaFxBattleView.FIRST_NAME_STYLE_CLASS), localView.getContent()),
                new VBox(SPACING, createName("상대", JavaFxBattleView.SECOND_NAME_STYLE_CLASS),
                        remoteView.getContent()));
        timeLeft.getStyleClass().add("battle-pill");
        health.getStyleClass().add("battle-pill");
        // AI-assisted code end
        ScrollPane scroll = new ScrollPane(boards);
        scroll.setPannable(false);
        scroll.setFocusTraversable(false);
        // AI-assisted code start (redesign) 기권 버튼을 상태 줄 오른쪽 끝에 두어 보드가 쓸 높이를 확보한다
        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);
        header = new HBox(SPACING, remoteStatus, timeLeft, health, headerSpacer, back);
        header.setAlignment(Pos.CENTER_LEFT);
        createResultBand(settings); // AI-assisted (p2p result)
        VBox root = new VBox(SPACING, header, status, scroll, resultBand);
        // AI-assisted code end
        VBox.setVgrow(scroll, Priority.ALWAYS);
        root.setPadding(new Insets(PADDING));
        scene = new Scene(root, SCENE_WIDTH * settings.getWindowSize().getScale(),
                SCENE_HEIGHT * settings.getWindowSize().getScale());
        Theme.apply(scene); // AI-assisted (redesign)
        // AI-assisted code start (p2p result) 결과가 나온 뒤에는 Enter·종료 키로 대기실에 간다 (포커스가 어디 있든)
        String quitKey = settings.getKeyBindings().get(GameCommand.QUIT_GAME);
        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (resultBand.isVisible()
                    && (event.getCode() == KeyCode.ENTER || event.getCode().name().equals(quitKey))) {
                event.consume();
                back.fire();
            }
        });
        // AI-assisted code end
    }

    // AI-assisted code start (p2p result)
    private void createResultBand(GameSettings settings) {
        double scale = settings.getWindowSize().getScale();
        Label colon = new Label(":");
        colon.getStyleClass().add("game-panel-title");
        myScore.setId("p2p-result-my-score");
        otherScore.setId("p2p-result-other-score");
        myScore.getStyleClass().add(JavaFxBattleView.FIRST_NAME_STYLE_CLASS);
        otherScore.getStyleClass().add(JavaFxBattleView.SECOND_NAME_STYLE_CLASS);
        for (Label label : new Label[]{myScore, colon, otherScore}) {
            label.setFont(Theme.monoFont(FontWeight.BOLD, RESULT_SCORE_FONT_SIZE * scale));
        }
        HBox scoreBox = new HBox(SPACING, myScore, colon, otherScore);
        scoreBox.setId("p2p-result-score");
        scoreBox.setAlignment(Pos.CENTER);
        scoreBox.setVisible(timeLimit);
        scoreBox.managedProperty().bind(scoreBox.visibleProperty());

        KeyHintBar hints = new KeyHintBar()
                .add(RETURN_TEXT, "ENTER", settings.getKeyBindings().get(GameCommand.QUIT_GAME));
        resultBand.setId("p2p-battle-result");
        resultBand.getStyleClass().addAll("game-panel", "p2p-result-band");
        resultBand.setAlignment(Pos.CENTER);
        resultBand.setPadding(new Insets(RESULT_BAND_PADDING * scale));
        resultBand.getChildren().addAll(scoreBox, hints);
        resultBand.setVisible(false);
        resultBand.managedProperty().bind(resultBand.visibleProperty());
    }

    private static JavaFxGameView.ResultStamp findStamp(MatchResult.Winner winner, boolean mine) {
        return switch (winner) {
            case PLAYER_ONE -> mine ? JavaFxGameView.ResultStamp.WIN : JavaFxGameView.ResultStamp.LOSE;
            case PLAYER_TWO -> mine ? JavaFxGameView.ResultStamp.LOSE : JavaFxGameView.ResultStamp.WIN;
            case DRAW -> JavaFxGameView.ResultStamp.DRAW;
        };
    }
    // AI-assisted code end

    // AI-assisted code start (redesign)
    private static Label createName(String text, String styleClass) {
        Label name = new Label(text);
        name.getStyleClass().add(styleClass);
        name.setFont(Theme.uiFont(FontWeight.BOLD, Font.getDefault().getSize()));
        return name;
    }
    // AI-assisted code end

    public GameView getLocalView() { return localView; }

    // AI-assisted code start (sound)
    /** 내 보드에서 줄 삭제가 시작되면 알린다. 상대 보드는 소리를 내지 않는다 (두 PC가 각자 자기 소리만) */
    public void setOnLocalLineClear(IntConsumer onLineClear) {
        localView.setOnLineClear(onLineClear);
    }
    // AI-assisted code end
    public Scene getScene() { return scene; }
    public void setStatus(String text) { status.setText(text); }

    public void renderResult(MatchResult result) {
        String outcome = switch (result.winner()) {
            case PLAYER_ONE -> "승리";
            case PLAYER_TWO -> "패배";
            case DRAW -> "무승부";
        };
        String reason = switch (result.reason()) {
            case GAME_OVER -> "게임오버";
            case TIME_UP -> "시간 종료";
            case STOPPED -> "기권";
        };
        // AI-assisted code start (p2p result)
        // 보드마다 WIN·LOSE·DRAW 도장, 점수는 시간제한 모드에서만 보인다.
        // 종료 이유는 화면에 쓰지 않고, 화면 낭독기(와 통합 테스트)가 읽는 설명에만 남긴다
        localView.showResultStamp(findStamp(result.winner(), true));
        remoteView.showResultStamp(findStamp(result.winner(), false));
        myScore.setText(String.format(Locale.ROOT, "%,d", result.firstScore()));
        otherScore.setText(String.format(Locale.ROOT, "%,d", result.secondScore()));
        resultBand.setAccessibleText(String.format("%s %s (나 %d : 상대 %d)",
                outcome, reason, result.firstScore(), result.secondScore()));
        header.getChildren().remove(back);
        if (!resultBand.getChildren().contains(back)) {
            resultBand.getChildren().add(1, back); // 점수 칸과 키 안내 사이
        }
        resultBand.setVisible(true);
        // AI-assisted code end
        status.setText("");
        back.setText(RETURN_TEXT);
    }

    public void renderRemainingSeconds(int seconds) {
        timeLeft.setText(String.format(Locale.ROOT, "남은 시간 %d:%02d", seconds / 60, seconds % 60));
    }

    public void renderConnectionHealth(PeerHealth result) {
        health.setText(result == null ? "" : result.displayText());
    }

    public void renderRemote(GameSnapshot snapshot) {
        remoteView.render(snapshot);
        remoteStatus.setText("상대 점수:" + snapshot.getScore() + "점, 상태: " + snapshot.getStatus());
    }
}

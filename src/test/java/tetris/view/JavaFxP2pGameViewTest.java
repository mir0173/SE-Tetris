package tetris.view;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ScrollPane;
import javafx.stage.Stage;
import tetris.model.Difficulty;
import tetris.model.GameSnapshot;
import tetris.model.GameStatus;
import tetris.model.PieceType;
import tetris.network.PeerHealth;
import tetris.settings.GameSettings;
import tetris.settings.WindowSize;

/**
 * P2P 대전 화면: 경기 중에는 스크롤하지 않아도 내 보드와 상대 보드가 끝까지 보여야 한다
 * (3차 요구사항: 내 화면과 상대 화면이 모두 보여야 함, 1차: 화면 크기 3단계)
 */
class JavaFxP2pGameViewTest {

    // AI-assisted code start
    private static final int BOARD_ROWS = 20;
    private static final int BOARD_COLUMNS = 10;

    @BeforeAll
    static void initializeJavaFx() throws Exception {
        try {
            Platform.startup(() -> {
            });
        } catch (IllegalStateException alreadyStarted) {
            // 다른 테스트에서 JavaFX를 이미 초기화한 경우다.
        }

        runOnFxThread(() -> Platform.setImplicitExit(false));
    }

    @ParameterizedTest
    @EnumSource(WindowSize.class)
    void showBothBoardsToBottomWithoutScrolling(WindowSize windowSize) throws Exception {
        runOnFxThread(() -> {
            // given: 제한시간·연결 상태·상태 문구가 모두 보이는 경기 중 화면
            GameSettings settings = new GameSettings(windowSize, GameSettings.getDefaultKeyBindings(),
                    false, Difficulty.NORMAL);
            JavaFxP2pGameView view = new JavaFxP2pGameView(settings, () -> { });
            GameSnapshot snapshot = new GameSnapshot(new int[BOARD_ROWS][BOARD_COLUMNS], List.of(PieceType.T),
                    PieceType.I, 0L, GameStatus.PLAYING, 1_000L, null, null, List.of(), Map.of(), List.of());
            view.getLocalView().render(snapshot.withProgress(1, 0)); // 내 화면은 LEVEL 칸이 보인다 (가장 높은 경우)
            view.renderRemote(snapshot);
            view.renderRemainingSeconds(90);
            view.renderConnectionHealth(new PeerHealth(25, false));
            view.setStatus("게임이 시작되었습니다.");

            Stage stage = new Stage();
            try {
                Scene scene = view.getScene();
                stage.setScene(scene);
                stage.show();

                // when
                scene.getRoot().applyCss();
                scene.getRoot().layout();

                // then: 스크롤 영역에 보이는 부분 안에 두 보드가 통째로 들어 있다
                ScrollPane scroll = (ScrollPane) scene.lookup(".scroll-pane");
                Node viewport = scroll.lookup(".viewport");
                Bounds visible = viewport.localToScene(viewport.getBoundsInLocal());
                for (String panelId : List.of("#p2p-local-panel", "#p2p-remote-panel")) {
                    Node board = scene.lookup(panelId).lookup("#game-board");
                    Bounds bounds = board.localToScene(board.getBoundsInLocal());
                    assertTrue(visible.contains(bounds),
                            windowSize + " " + panelId + " 보드가 잘립니다. 보이는 영역 " + visible + ", 보드 " + bounds);
                }
            } finally {
                stage.close();
            }
        });
    }

    private static void runOnFxThread(Runnable action) throws Exception {
        FutureTask<Void> task = new FutureTask<>(action, null);
        Platform.runLater(task);

        try {
            task.get(10, TimeUnit.SECONDS);
        } catch (ExecutionException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof Error error) {
                throw error;
            }
            if (cause instanceof Exception error) {
                throw error;
            }
            throw new RuntimeException(cause);
        }
    }
    // AI-assisted code end
}

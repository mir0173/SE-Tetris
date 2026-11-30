package tetris.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.event.Event;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import tetris.battle.MatchResult;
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

    // AI-assisted code start (p2p result) 결과 화면: 보드마다 도장, 점수는 시간제한에서만, Enter·ESC로 대기실
    @Test
    void stampWinAndLoseOnBothBoardsWithoutScoreInNormalMode() throws Exception {
        runOnFxThread(() -> {
            // given: 일반·아이템 모드 경기
            JavaFxP2pGameView view = createView(false, () -> { });

            // when: 내가 이김 (상대가 더 못 쌓음)
            view.renderResult(new MatchResult(MatchResult.Winner.PLAYER_ONE, MatchResult.EndReason.GAME_OVER,
                    800, 1200));

            // then: 내 보드 WIN, 상대 보드 LOSE. 점수가 더 높은 상대가 졌어도 점수는 보이지 않는다
            assertEquals("WIN", stamp(view, "#p2p-local-panel").getText());
            assertEquals("LOSE", stamp(view, "#p2p-remote-panel").getText());
            assertTrue(view.getScene().lookup("#p2p-battle-result").isVisible());
            assertFalse(view.getScene().lookup("#p2p-result-score").isVisible());
        });
    }

    @Test
    void showBothScoresInTimeLimitMode() throws Exception {
        runOnFxThread(() -> {
            // given: 시간제한 모드 경기
            JavaFxP2pGameView view = createView(true, () -> { });

            // when: 시간이 다 되어 점수로 짐
            view.renderResult(new MatchResult(MatchResult.Winner.PLAYER_TWO, MatchResult.EndReason.TIME_UP,
                    800, 1200));

            // then
            assertEquals("LOSE", stamp(view, "#p2p-local-panel").getText());
            assertEquals("WIN", stamp(view, "#p2p-remote-panel").getText());
            assertTrue(view.getScene().lookup("#p2p-result-score").isVisible());
            assertEquals("800", ((Label) view.getScene().lookup("#p2p-result-my-score")).getText());
            assertEquals("1,200", ((Label) view.getScene().lookup("#p2p-result-other-score")).getText());
        });
    }

    @Test
    void stampDrawOnBothBoards() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxP2pGameView view = createView(true, () -> { });

            // when
            view.renderResult(new MatchResult(MatchResult.Winner.DRAW, MatchResult.EndReason.TIME_UP, 500, 500));

            // then
            assertEquals("DRAW", stamp(view, "#p2p-local-panel").getText());
            assertEquals("DRAW", stamp(view, "#p2p-remote-panel").getText());
        });
    }

    @Test
    void moveReturnButtonIntoResultBand() throws Exception {
        runOnFxThread(() -> {
            // given: 경기 중에는 위쪽 줄에 기권 버튼, 결과 띠는 숨김
            JavaFxP2pGameView view = createView(false, () -> { });
            Button back = (Button) view.getScene().lookup("#p2p-battle-back");
            assertFalse(view.getScene().lookup("#p2p-battle-result").isVisible());

            // when
            view.renderResult(new MatchResult(MatchResult.Winner.PLAYER_ONE, MatchResult.EndReason.STOPPED, 0, 0));

            // then: 같은 버튼이 결과 띠로 옮겨 가고 "대기실로"가 된다
            assertEquals("대기실로", back.getText());
            assertSame(back, view.getScene().lookup("#p2p-battle-result").lookup("#p2p-battle-back"));
        });
    }

    @Test
    void returnToLobbyWithEnterOrQuitKeyOnlyAfterResult() throws Exception {
        runOnFxThread(() -> {
            // given
            AtomicInteger returns = new AtomicInteger();
            JavaFxP2pGameView view = createView(false, returns::incrementAndGet);
            Node board = view.getScene().lookup("#p2p-local-panel");

            // when: 경기 중 Enter는 대기실로 가지 않는다
            press(board, KeyCode.ENTER);

            // then
            assertEquals(0, returns.get());

            // when: 결과가 나온 뒤 Enter, 종료 키(ESC)
            view.renderResult(new MatchResult(MatchResult.Winner.PLAYER_ONE, MatchResult.EndReason.GAME_OVER, 0, 0));
            press(board, KeyCode.ENTER);
            press(board, KeyCode.ESCAPE);

            // then: 둘 다 [대기실로]와 같다 (중복 요청은 경기 컨트롤러가 한 번으로 거른다)
            assertEquals(2, returns.get());
        });
    }

    @ParameterizedTest
    @EnumSource(WindowSize.class)
    void keepBothBoardsVisibleWithResultBand(WindowSize windowSize) throws Exception {
        runOnFxThread(() -> {
            // given: 시간제한 결과(점수까지 보이는 가장 높은 결과 띠)
            GameSettings settings = new GameSettings(windowSize, GameSettings.getDefaultKeyBindings(),
                    false, Difficulty.NORMAL);
            JavaFxP2pGameView view = new JavaFxP2pGameView(settings, true, () -> { });
            GameSnapshot snapshot = new GameSnapshot(new int[BOARD_ROWS][BOARD_COLUMNS], List.of(PieceType.T),
                    PieceType.I, 0L, GameStatus.GAMEOVER, 1_000L, null, null, List.of(), Map.of(), List.of());
            view.getLocalView().render(snapshot.withProgress(1, 0));
            view.renderRemote(snapshot);
            view.renderRemainingSeconds(0);
            view.renderConnectionHealth(new PeerHealth(25, false));
            view.renderResult(new MatchResult(MatchResult.Winner.PLAYER_ONE, MatchResult.EndReason.TIME_UP,
                    1200, 800));

            Stage stage = new Stage();
            try {
                Scene scene = view.getScene();
                stage.setScene(scene);
                stage.show();

                // when
                scene.getRoot().applyCss();
                scene.getRoot().layout();

                // then: 결과 띠가 생겨도 두 보드가 잘리지 않는다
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

    // 창을 띄우지 않아도 스크롤 영역 안(보드 부품)을 찾을 수 있게 CSS를 한 번 적용한다
    private static JavaFxP2pGameView createView(boolean timeLimit, Runnable onReturnToLobby) {
        JavaFxP2pGameView view = new JavaFxP2pGameView(GameSettings.defaults(), timeLimit, onReturnToLobby);
        view.getScene().getRoot().applyCss();
        return view;
    }

    @Test
    void alignTopsOfBothBoardsWhenSidebarsDiffer() throws Exception {
        runOnFxThread(() -> {
            // given: 내 화면은 LEVEL 칸(더 김), 상대 화면은 레벨을 몰라 SPEED 칸
            JavaFxP2pGameView view = createView(false, () -> { });
            GameSnapshot snapshot = new GameSnapshot(new int[BOARD_ROWS][BOARD_COLUMNS], List.of(PieceType.T),
                    PieceType.I, 0L, GameStatus.PLAYING, 1_000L, null, null, List.of(), Map.of(), List.of());
            view.getLocalView().render(snapshot.withProgress(1, 0));
            view.renderRemote(snapshot);

            Stage stage = new Stage();
            try {
                stage.setScene(view.getScene());
                stage.show();

                // when
                view.getScene().getRoot().applyCss();
                view.getScene().getRoot().layout();

                // then: 두 보드의 윗선이 같은 높이다
                Node local = view.getScene().lookup("#p2p-local-panel").lookup("#game-board");
                Node remote = view.getScene().lookup("#p2p-remote-panel").lookup("#game-board");
                assertEquals(local.localToScene(local.getBoundsInLocal()).getMinY(),
                        remote.localToScene(remote.getBoundsInLocal()).getMinY(), 0.5);
            } finally {
                stage.close();
            }
        });
    }

    // AI-assisted code start (sound)
    @Test
    void reportLineClearsOfLocalBoardOnly() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxP2pGameView view = createView(false, () -> { });
            List<Integer> reported = new ArrayList<>();
            view.setOnLocalLineClear(reported::add);
            view.getLocalView().render(lineSnapshot(GameStatus.PLAYING, List.of()));
            view.renderRemote(lineSnapshot(GameStatus.PLAYING, List.of()));

            // when: 상대가 2줄, 내가 1줄을 지운다
            view.renderRemote(lineSnapshot(GameStatus.CLEARING, List.of(18, 19)));
            view.getLocalView().render(lineSnapshot(GameStatus.CLEARING, List.of(19)));

            // then: 내 보드만 알린다 (상대 PC가 자기 소리를 낸다)
            assertEquals(List.of(1), reported);
        });
    }

    private static GameSnapshot lineSnapshot(GameStatus status, List<Integer> clearingRows) {
        return new GameSnapshot(new int[BOARD_ROWS][BOARD_COLUMNS], List.of(PieceType.T), null, 0L, status,
                1_000L, null, null, clearingRows, Map.of(), List.of());
    }
    // AI-assisted code end

    private static Label stamp(JavaFxP2pGameView view, String panelId) {
        Label stamp = (Label) view.getScene().lookup(panelId).lookup("#" + JavaFxGameView.RESULT_STAMP_ID);
        assertTrue(stamp.isVisible(), panelId);
        return stamp;
    }

    private static void press(Node target, KeyCode key) {
        Event.fireEvent(target, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key, false, false, false, false));
    }
    // AI-assisted code end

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

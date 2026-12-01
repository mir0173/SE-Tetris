package tetris.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import javafx.geometry.Bounds;
import javafx.application.Platform;
import javafx.event.Event;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.canvas.Canvas;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.control.Label;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import tetris.model.Board;
import tetris.model.GameSnapshot;
import tetris.model.GameStatus;
import tetris.model.PieceType;
import tetris.model.Difficulty;
import tetris.model.GameCommand;
import tetris.model.GameKind;
import tetris.model.Position;
import tetris.model.PuyoDisplay;

import tetris.settings.GameSettings;
import tetris.settings.WindowSize;

class JavaFxGameViewTest {

    // AI-assisted code start
    private static final int BOARD_ROWS = 20;
    private static final int BOARD_COLUMNS = 10;
    private static final int BORDER_MARGIN_PIXELS = 2;
    private static final double COLOR_TOLERANCE = 0.02; // 줄 삭제 강조색과 같은 색으로 볼 오차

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

    @Test
    void dispatchDefaultKeyBindings() throws Exception {
        runOnFxThread(() -> {
            Stage stage = new Stage();

            try {
                JavaFxGameView view = new JavaFxGameView(stage, GameSettings.defaults());

                List<GameCommand> commands = new ArrayList<>();
                view.setCommandHandler(commands::add);

                for (Map.Entry<GameCommand, String> binding : GameSettings.getDefaultKeyBindings().entrySet()) {
                    commands.clear();

                    pressKey(stage, KeyCode.valueOf(binding.getValue()));

                    assertEquals(List.of(binding.getKey()), commands);
                }
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void useCustomKeyAndIgnorePreviousKey() throws Exception {
        runOnFxThread(() -> {
            Stage stage = new Stage();

            try {
                Map<GameCommand, String> bindings = new HashMap<>(GameSettings.getDefaultKeyBindings());
                bindings.put(GameCommand.MOVE_LEFT, "A");

                GameSettings settings = new GameSettings(
                        GameSettings.getDefaultWindowSize(),
                        bindings,
                        false,
                        Difficulty.NORMAL);

                JavaFxGameView view = new JavaFxGameView(stage, settings);

                List<GameCommand> commands = new ArrayList<>();
                view.setCommandHandler(commands::add);

                pressKey(stage, KeyCode.LEFT);
                assertTrue(commands.isEmpty());

                pressKey(stage, KeyCode.A);
                assertEquals(List.of(GameCommand.MOVE_LEFT), commands);
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void useCustomQuitKey() throws Exception {
        runOnFxThread(() -> {
            Stage stage = new Stage();

            try {
                Map<GameCommand, String> bindings = new HashMap<>(GameSettings.getDefaultKeyBindings());
                bindings.put(GameCommand.QUIT_GAME, "Q");

                GameSettings settings = new GameSettings(
                        GameSettings.getDefaultWindowSize(),
                        bindings,
                        false,
                        Difficulty.NORMAL);

                JavaFxGameView view = new JavaFxGameView(stage, settings);

                List<GameCommand> commands = new ArrayList<>();
                view.setCommandHandler(commands::add);

                pressKey(stage, KeyCode.ESCAPE);
                assertTrue(commands.isEmpty());

                pressKey(stage, KeyCode.Q);
                assertEquals(List.of(GameCommand.QUIT_GAME), commands);
            } finally {
                stage.close();
            }
        });
    }

    // AI-assisted code start (redesign) 연출: 줄 삭제 흔들림, 점수 팝업 (효과 줄이기면 없음)
    @ParameterizedTest
    @CsvSource({"1, SINGLE, false", "2, DOUBLE, true", "3, TRIPLE, true", "4, TETRIS, true"})
    void popUpClearNameAndShakeOnlyForTwoOrMoreLines(int lines, String name, boolean shaking) throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxGameView view = JavaFxGameView.createEmbedded(GameSettings.defaults());
            view.render(effectSnapshot(100L, GameStatus.PLAYING));

            // when: 줄이 꽉 차서 삭제 연출이 시작된다
            view.render(clearingSnapshot(lines));

            // then: 지운 줄 수의 이름을 띄우고, 2줄 이상일 때만 흔든다
            Label popup = (Label) view.getContent().lookup("#score-popup");
            assertTrue(popup.isVisible());
            assertEquals(name, popup.getText());
            assertEquals(shaking, view.isBoardShaking());
            // 4줄(TETRIS)만 빨간 펜 강조
            assertEquals(lines == 4, popup.getStyleClass().contains(JavaFxGameView.TETRIS_POPUP_STYLE_CLASS));
        });
    }

    @Test
    void skipShakeAndPopupWhenEffectsAreReduced() throws Exception {
        runOnFxThread(() -> {
            // given: 설정의 효과 줄이기
            JavaFxGameView view = JavaFxGameView.createEmbedded(new GameSettings(WindowSize.MEDIUM,
                    GameSettings.getDefaultKeyBindings(), false, Difficulty.NORMAL,
                    tetris.settings.BattleKeyBindings.defaults(), true));

            // when
            view.render(effectSnapshot(100L, GameStatus.PLAYING));
            view.render(clearingSnapshot(4));
            view.render(effectSnapshot(900L, GameStatus.PLAYING));

            // then: 점수 칸은 그대로 바뀌지만 연출은 없다
            assertFalse(view.isBoardShaking());
            assertFalse(view.getContent().lookup("#score-popup").isVisible());
        });
    }

    @Test
    void notPopUpForDropPointsWithoutLineClear() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxGameView view = JavaFxGameView.createEmbedded(GameSettings.defaults());

            // when: 줄 삭제 없이 낙하 점수만 오른다
            view.render(effectSnapshot(100L, GameStatus.PLAYING));
            view.render(effectSnapshot(120L, GameStatus.PLAYING));

            // then
            assertFalse(view.getContent().lookup("#score-popup").isVisible());
            assertFalse(view.isBoardShaking());
        });
    }

    @Test
    void flashAttackPanelWhenGarbageArrives() throws Exception {
        runOnFxThread(() -> {
            // given: 대전 화면 부품, 넘어온 줄 없음
            JavaFxGameView view = JavaFxGameView.createEmbedded(GameSettings.defaults());
            view.render(garbageSnapshot(0));
            assertFalse(view.isAttackFlashing());

            // when: 상대가 2줄을 보낸다
            view.render(garbageSnapshot(2));

            // then
            assertTrue(view.isAttackFlashing());
        });
    }

    @Test
    void notFlashAttackPanelWhenEffectsAreReduced() throws Exception {
        runOnFxThread(() -> {
            // given / when: 효과 줄이기를 켠 대전 화면 부품에 공격이 들어온다
            JavaFxGameView reduced = JavaFxGameView.createEmbedded(new GameSettings(WindowSize.MEDIUM,
                    GameSettings.getDefaultKeyBindings(), false, Difficulty.NORMAL,
                    tetris.settings.BattleKeyBindings.defaults(), true));
            reduced.render(garbageSnapshot(0));
            reduced.render(garbageSnapshot(2));

            // then: 효과 줄이기면 공격을 받아도 표시하지 않는다
            assertFalse(reduced.isAttackFlashing());
        });
    }

    @Test
    void greyOutBoardOnGameOver() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxGameView view = JavaFxGameView.createEmbedded(GameSettings.defaults());
            Canvas board = (Canvas) view.getContent().lookup("#game-board");
            view.render(effectSnapshot(100L, GameStatus.PLAYING));
            assertNull(board.getEffect());

            // when
            view.render(effectSnapshot(100L, GameStatus.GAMEOVER));

            // then: 색을 뺀 회색 보드 (대전에서는 진 쪽을 한눈에 구분)
            ColorAdjust grey = assertInstanceOf(ColorAdjust.class, board.getEffect());
            assertEquals(-1, grey.getSaturation(), 0.001);
        });
    }

    @Test
    void popUpAndShakeForEveryChainStepFromTwo() throws Exception {
        runOnFxThread(() -> {
            // given: 뿌요 게임, 연쇄 없음
            JavaFxGameView view = JavaFxGameView.createEmbedded(GameSettings.defaults());
            view.render(puyoSnapshot(GameStatus.PLAYING, 0));
            Label popup = (Label) view.getContent().lookup("#score-popup");

            // when: 1연쇄 (삭제 상태가 시작된다)
            view.render(puyoSnapshot(GameStatus.CLEARING, 1));

            // then: 1연쇄는 팝업도 흔들림도 없다
            assertFalse(popup.isVisible());
            assertFalse(view.isBoardShaking());

            // when: 삭제 상태가 끝나지 않은 채로 2연쇄, 3연쇄가 이어진다
            view.render(puyoSnapshot(GameStatus.CLEARING, 2));

            // then: 연쇄 수가 늘 때마다 팝업과 흔들림
            assertTrue(popup.isVisible());
            assertEquals("2 CHAIN", popup.getText());
            assertTrue(view.isBoardShaking());

            view.render(puyoSnapshot(GameStatus.CLEARING, 3));
            assertEquals("3 CHAIN", popup.getText());
            assertTrue(view.isBoardShaking());
        });
    }

    @Test
    void drawChainPopupDifferentlyFromLineClearNames() throws Exception {
        runOnFxThread(() -> {
            // given: 테트리스에서 4줄(TETRIS)을 지운 적이 있는 화면
            JavaFxGameView view = JavaFxGameView.createEmbedded(GameSettings.defaults());
            view.render(effectSnapshot(100L, GameStatus.PLAYING));
            view.render(clearingSnapshot(4));
            Label popup = (Label) view.getContent().lookup("#score-popup");

            // when: 뿌요 2연쇄
            view.render(puyoSnapshot(GameStatus.PLAYING, 0));
            view.render(puyoSnapshot(GameStatus.CLEARING, 1));
            view.render(puyoSnapshot(GameStatus.CLEARING, 2));

            // then: 연쇄 전용 모양, TETRIS 강조는 남지 않는다
            assertTrue(popup.getStyleClass().contains(JavaFxGameView.CHAIN_POPUP_STYLE_CLASS));
            assertFalse(popup.getStyleClass().contains(JavaFxGameView.TETRIS_POPUP_STYLE_CLASS));

            // when: 다시 테트리스 1줄
            view.render(effectSnapshot(100L, GameStatus.PLAYING));
            view.render(clearingSnapshot(1));

            // then: 줄 이름에는 연쇄 모양이 남지 않는다
            assertEquals("SINGLE", popup.getText());
            assertFalse(popup.getStyleClass().contains(JavaFxGameView.CHAIN_POPUP_STYLE_CLASS));
        });
    }

    @Test
    void notReplayClearEffectAfterResumingFromPause() throws Exception {
        runOnFxThread(() -> {
            // given: 2줄 삭제 연출이 나온 뒤 끝날 때까지 기다린 상태
            JavaFxGameView view = JavaFxGameView.createEmbedded(GameSettings.defaults());
            view.render(effectSnapshot(100L, GameStatus.PLAYING));
            view.render(clearingSnapshot(2));
            Label popup = (Label) view.getContent().lookup("#score-popup");
            popup.setVisible(false);

            // when: 삭제 중에 일시정지했다가 다시 이어 간다
            view.render(effectSnapshot(100L, GameStatus.PAUSED));
            view.render(clearingSnapshot(2));

            // then: 같은 삭제의 팝업을 다시 띄우지 않는다
            assertFalse(popup.isVisible());
        });
    }

    // AI-assisted code start (p2p result) 대전 결과 도장
    @Test
    void hideResultStampWhileMatchIsRunning() throws Exception {
        runOnFxThread(() -> {
            // given / when: 경기 중인 대전 화면 부품
            JavaFxGameView view = JavaFxGameView.createEmbedded(GameSettings.defaults());
            view.render(effectSnapshot(100L, GameStatus.PLAYING));

            // then
            assertFalse(view.getContent().lookup("#" + JavaFxGameView.RESULT_STAMP_ID).isVisible());
        });
    }

    @ParameterizedTest
    @EnumSource(JavaFxGameView.ResultStamp.class)
    void stampResultOnBoard(JavaFxGameView.ResultStamp stamp) throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxGameView view = JavaFxGameView.createEmbedded(GameSettings.defaults());

            // when
            view.showResultStamp(stamp);

            // then: 보드 위에 도장 글자가 보이고, 종류마다 다른 모양(스타일 클래스)을 쓴다
            Label label = (Label) view.getContent().lookup("#" + JavaFxGameView.RESULT_STAMP_ID);
            assertTrue(label.isVisible());
            assertEquals(stamp.getText(), label.getText());
            assertTrue(label.getStyleClass().contains(stamp.name().toLowerCase()));
        });
    }

    @Test
    void replaceResultStampWithoutMixingStyles() throws Exception {
        runOnFxThread(() -> {
            // given: WIN 도장이 찍힌 보드
            JavaFxGameView view = JavaFxGameView.createEmbedded(GameSettings.defaults());
            view.showResultStamp(JavaFxGameView.ResultStamp.WIN);

            // when
            view.showResultStamp(JavaFxGameView.ResultStamp.LOSE);

            // then: 새 도장 모양만 남는다
            Label label = (Label) view.getContent().lookup("#" + JavaFxGameView.RESULT_STAMP_ID);
            assertEquals("LOSE", label.getText());
            assertTrue(label.getStyleClass().contains("lose"));
            assertFalse(label.getStyleClass().contains("win"));
        });
    }

    @Test
    void showResultStampEvenWhenEffectsAreReduced() throws Exception {
        runOnFxThread(() -> {
            // given: 효과 줄이기 (도장은 연출이 아니라 결과 정보다)
            JavaFxGameView view = JavaFxGameView.createEmbedded(new GameSettings(WindowSize.MEDIUM,
                    GameSettings.getDefaultKeyBindings(), false, Difficulty.NORMAL,
                    tetris.settings.BattleKeyBindings.defaults(), true));

            // when
            view.showResultStamp(JavaFxGameView.ResultStamp.DRAW);

            // then
            assertTrue(view.getContent().lookup("#" + JavaFxGameView.RESULT_STAMP_ID).isVisible());
        });
    }
    // AI-assisted code end

    // AI-assisted code start (sound) 줄 삭제 소리를 낼 때 쓰는 알림
    @Test
    void reportClearedLineCountOncePerClear() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxGameView view = JavaFxGameView.createEmbedded(GameSettings.defaults());
            List<Integer> reported = new ArrayList<>();
            view.setOnLineClear(reported::add);
            view.render(effectSnapshot(100L, GameStatus.PLAYING));

            // when: 4줄 삭제 연출이 시작되고, 연출 중에 화면이 몇 번 더 그려진다
            view.render(clearingSnapshot(4));
            view.render(clearingSnapshot(4));

            // then: 시작할 때 한 번만
            assertEquals(List.of(4), reported);
        });
    }

    @Test
    void reportEveryPuyoChainStep() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxGameView view = JavaFxGameView.createEmbedded(GameSettings.defaults());
            List<Integer> reported = new ArrayList<>();
            view.setOnLineClear(reported::add);
            view.render(puyoSnapshot(GameStatus.PLAYING, 0));

            // when: 1연쇄 → 2연쇄 → 3연쇄
            view.render(puyoSnapshot(GameStatus.CLEARING, 1));
            view.render(puyoSnapshot(GameStatus.CLEARING, 2));
            view.render(puyoSnapshot(GameStatus.CLEARING, 3));

            // then: 연쇄마다 (1연쇄도 소리는 낸다)
            assertEquals(List.of(1, 2, 3), reported);
        });
    }

    @Test
    void reportLineClearEvenWhenEffectsAreReduced() throws Exception {
        runOnFxThread(() -> {
            // given: 효과 줄이기 (소리는 연출이 아니다)
            JavaFxGameView view = JavaFxGameView.createEmbedded(new GameSettings(WindowSize.MEDIUM,
                    GameSettings.getDefaultKeyBindings(), false, Difficulty.NORMAL,
                    tetris.settings.BattleKeyBindings.defaults(), true));
            List<Integer> reported = new ArrayList<>();
            view.setOnLineClear(reported::add);
            view.render(effectSnapshot(100L, GameStatus.PLAYING));

            // when
            view.render(clearingSnapshot(2));

            // then
            assertEquals(List.of(2), reported);
            assertFalse(view.isBoardShaking());
        });
    }
    // AI-assisted code end

    private static GameSnapshot puyoSnapshot(GameStatus status, int chain) {
        int[][] cells = new int[GameKind.PUYO.height()][GameKind.PUYO.width()];
        java.util.Set<Position> clearing = status == GameStatus.CLEARING
                ? java.util.Set.of(new Position(GameKind.PUYO.height() - 1, 0)) : java.util.Set.of();
        return GameSnapshot.puyo(cells, 0L, status, 1_000L, new PuyoDisplay(List.of(), clearing, chain, 0));
    }

    private static GameSnapshot garbageSnapshot(int pendingRows) {
        List<int[]> rows = new ArrayList<>();
        for (int i = 0; i < pendingRows; i++) {
            rows.add(new int[BOARD_COLUMNS]);
        }
        return new GameSnapshot(new int[BOARD_ROWS][BOARD_COLUMNS], List.of(PieceType.I), null, 0L,
                GameStatus.PLAYING, 1_000L, null, null, List.of(), Map.of(), rows);
    }

    @Test
    void showLevelAndClearedLinesWhenKnown() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxGameView view = JavaFxGameView.createEmbedded(GameSettings.defaults());

            // when: 레벨 3, 지금까지 18줄
            view.render(effectSnapshot(0L, GameStatus.PLAYING).withProgress(3, 18));

            // then
            Label level = (Label) view.getContent().lookup("#level-label");
            Label lines = (Label) view.getContent().lookup("#lines-label");
            assertTrue(level.isVisible());
            assertEquals("LV 3", level.getText());
            assertEquals("18 LINES", lines.getText());
        });
    }

    @Test
    void hideLevelWhenUnknown() throws Exception {
        runOnFxThread(() -> {
            // given / when: 레벨 정보가 없는 스냅샷 (뿌요, P2P 상대 화면)
            JavaFxGameView view = JavaFxGameView.createEmbedded(GameSettings.defaults());
            view.render(effectSnapshot(0L, GameStatus.PLAYING));

            // then: 낙하 간격만 보인다
            assertFalse(view.getContent().lookup("#level-label").isVisible());
            assertFalse(view.getContent().lookup("#lines-label").isVisible());
            assertTrue(view.getContent().lookup("#interval-label").isVisible());
        });
    }

    private static GameSnapshot clearingSnapshot(int lines) {
        List<Integer> clearing = new ArrayList<>();
        for (int i = 0; i < lines; i++) {
            clearing.add(BOARD_ROWS - 1 - i);
        }
        return new GameSnapshot(new int[BOARD_ROWS][BOARD_COLUMNS], List.of(PieceType.I), null, 100L,
                GameStatus.CLEARING, 1_000L, null, null, clearing, Map.of(), List.of());
    }

    private static GameSnapshot effectSnapshot(long score, GameStatus status) {
        List<Integer> clearing = status == GameStatus.CLEARING ? List.of(BOARD_ROWS - 1) : List.of();
        return new GameSnapshot(new int[BOARD_ROWS][BOARD_COLUMNS], List.of(PieceType.I), null, score, status,
                1_000L, null, null, clearing, Map.of(), List.of());
    }
    // AI-assisted code end

    // AI-assisted code start (redesign) 게임 오버 이름 입력 카드
    @Test
    void showNameEntryCardOverGameWindow() throws Exception {
        runOnFxThread(() -> {
            Stage stage = new Stage();

            try {
                // given: 1인 게임 창
                JavaFxGameView view = new JavaFxGameView(stage, GameSettings.defaults());
                NameEntryPanel panel = new NameEntryPanel(100L, 1, name -> { }, () -> { });

                // when
                view.showNameEntry(panel);

                // then: 같은 창 안에 카드가 뜬다 (OS 대화상자가 아님)
                assertSame(panel, stage.getScene().lookup("#" + NameEntryPanel.ID));
                assertNotNull(stage.getScene().lookup("#" + NameEntryPanel.FIELD_ID));
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void rejectNameEntryCardInBattlePanel() throws Exception {
        runOnFxThread(() -> {
            // given: 대전 화면 부품 (대전은 스코어보드에 기록하지 않는다)
            JavaFxGameView view = JavaFxGameView.createEmbedded(GameSettings.defaults());

            // when / then
            assertThrows(IllegalStateException.class,
                    () -> view.showNameEntry(new NameEntryPanel(100L, 1, name -> { }, () -> { })));
        });
    }
    // AI-assisted code end

    @Test
    void updateScoreAndDropInterval() throws Exception {
        runOnFxThread(() -> {
            Stage stage = new Stage();

            try {
                JavaFxGameView view = new JavaFxGameView(stage, GameSettings.defaults());

                view.render(new GameSnapshot(
                        new int[20][10],
                        List.of(),
                        null,
                        100L,
                        GameStatus.PLAYING,
                        1_000L,
                        null,
                        null,
                        List.of(),
                        Map.of(),
                        List.of()));

                Label scoreLabel = (Label) stage.getScene()
                        .lookup("#score-label");
                Label intervalLabel = (Label) stage.getScene()
                        .lookup("#interval-label");

                assertEquals("000100", scoreLabel.getText());
                assertEquals("1000ms", intervalLabel.getText());

                view.render(new GameSnapshot(
                        new int[20][10],
                        List.of(),
                        null,
                        250L,
                        GameStatus.PLAYING,
                        900L,
                        null,
                        null,
                        List.of(),
                        Map.of(),
                        List.of()));

                assertEquals("000250", scoreLabel.getText());
                assertEquals("900ms", intervalLabel.getText());
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void updateAndClearNextPiecePreview() throws Exception {
        runOnFxThread(() -> {
            Stage stage = new Stage();

            try {
                JavaFxGameView view = new JavaFxGameView(stage, GameSettings.defaults());

                Canvas preview = (Canvas) stage.getScene()
                        .lookup("#next-preview");

                view.render(new GameSnapshot(
                        new int[20][10],
                        List.of(PieceType.O),
                        null,
                        0L,
                        GameStatus.PLAYING,
                        1_000L,
                        null,
                        null,
                        List.of(),
                        Map.of(),
                        List.of()));

                assertTrue(containsColor(
                        preview,
                        BlockRenderer.NORMAL_COLORS.get(PieceType.O)));

                view.render(new GameSnapshot(
                        new int[20][10],
                        List.of(PieceType.I),
                        null,
                        0L,
                        GameStatus.PLAYING,
                        1_000L,
                        null,
                        null,
                        List.of(),
                        Map.of(),
                        List.of()));

                assertTrue(containsColor(
                        preview,
                        BlockRenderer.NORMAL_COLORS.get(PieceType.I)));
                assertFalse(containsColor(
                        preview,
                        BlockRenderer.NORMAL_COLORS.get(PieceType.O)));

                view.render(new GameSnapshot(
                        new int[20][10],
                        List.of(),
                        null,
                        0L,
                        GameStatus.PLAYING,
                        1_000L,
                        null,
                        null,
                        List.of(),
                        Map.of(),
                        List.of()));

                assertFalse(containsColor(
                        preview,
                        BlockRenderer.NORMAL_COLORS.get(PieceType.I)));
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void showAndClearHeldPiece() throws Exception {
        runOnFxThread(() -> {
            Stage stage = new Stage();

            try {
                JavaFxGameView view = new JavaFxGameView(stage, GameSettings.defaults());

                Canvas preview = (Canvas) stage.getScene()
                        .lookup("#hold-preview");

                view.render(new GameSnapshot(
                        new int[20][10],
                        List.of(),
                        PieceType.T,
                        0L,
                        GameStatus.PLAYING,
                        1_000L,
                        null,
                        null,
                        List.of(),
                        Map.of(),
                        List.of()));

                assertTrue(containsColor(
                        preview,
                        BlockRenderer.NORMAL_COLORS.get(PieceType.T)));

                view.render(new GameSnapshot(
                        new int[20][10],
                        List.of(),
                        null,
                        0L,
                        GameStatus.PLAYING,
                        1_000L,
                        null,
                        null,
                        List.of(),
                        Map.of(),
                        List.of()));

                assertFalse(containsColor(
                        preview,
                        BlockRenderer.NORMAL_COLORS.get(PieceType.T)));
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void showPauseNoticeOnlyWhilePaused() throws Exception {
        runOnFxThread(() -> {
            Stage stage = new Stage();

            try {
                JavaFxGameView view = new JavaFxGameView(stage, GameSettings.defaults());

                Label pauseLabel = (Label) stage.getScene()
                        .lookup("#pause-label");

                view.render(new GameSnapshot(
                        new int[20][10],
                        List.of(),
                        null,
                        0L,
                        GameStatus.PAUSED,
                        1_000L,
                        null,
                        null,
                        List.of(),
                        Map.of(),
                        List.of()));

                assertTrue(pauseLabel.isVisible());

                view.render(new GameSnapshot(
                        new int[20][10],
                        List.of(),
                        null,
                        0L,
                        GameStatus.PLAYING,
                        1_000L,
                        null,
                        null,
                        List.of(),
                        Map.of(),
                        List.of()));

                assertFalse(pauseLabel.isVisible());
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void useColorBlindPalette() throws Exception {
        runOnFxThread(() -> {
            Stage stage = new Stage();

            try {
                GameSettings settings = new GameSettings(
                        GameSettings.getDefaultWindowSize(),
                        GameSettings.getDefaultKeyBindings(),
                        true,
                        Difficulty.NORMAL);

                JavaFxGameView view = new JavaFxGameView(stage, settings);

                int[][] cells = new int[20][10];
                cells[0][0] = PieceType.I.getCellId();

                view.render(new GameSnapshot(
                        cells,
                        List.of(PieceType.I),
                        PieceType.I,
                        0L,
                        GameStatus.PLAYING,
                        1_000L,
                        null,
                        null,
                        List.of(),
                        Map.of(),
                        List.of()));

                Canvas board = (Canvas) stage.getScene()
                        .lookup("#game-board");
                Canvas next = (Canvas) stage.getScene()
                        .lookup("#next-preview");
                Canvas hold = (Canvas) stage.getScene()
                        .lookup("#hold-preview");

                Color accessibleColor = BlockRenderer.COLOR_BLIND_COLORS.get(PieceType.I);

                assertTrue(containsColor(board, accessibleColor));
                assertTrue(containsColor(next, accessibleColor));
                assertTrue(containsColor(hold, accessibleColor));
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void ignoreRepeatedPauseUntilKeyReleased() throws Exception {
        runOnFxThread(() -> {
            Stage stage = new Stage();

            try {
                Map<GameCommand, String> bindings = new HashMap<>(GameSettings.getDefaultKeyBindings());
                bindings.put(GameCommand.PAUSE, "A");

                GameSettings settings = new GameSettings(
                        GameSettings.getDefaultWindowSize(), bindings, false, Difficulty.NORMAL);
                JavaFxGameView view = new JavaFxGameView(stage, settings);

                List<GameCommand> commands = new ArrayList<>();
                view.setCommandHandler(commands::add);

                pressKey(stage, KeyCode.A);
                pressKey(stage, KeyCode.A);
                assertEquals(List.of(GameCommand.PAUSE), commands);

                releaseKey(stage, KeyCode.A);
                pressKey(stage, KeyCode.A);

                assertEquals(
                        List.of(GameCommand.PAUSE, GameCommand.PAUSE), commands);
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void acceptRepeatedTapsWithoutUsingOsRepeats() throws Exception {
        runOnFxThread(() -> {
            Stage stage = new Stage();

            try {
                JavaFxGameView view = new JavaFxGameView(stage, GameSettings.defaults());

                List<GameCommand> commands = new ArrayList<>();
                view.setCommandHandler(commands::add);

                pressKey(stage, KeyCode.LEFT);
                pressKey(stage, KeyCode.LEFT);
                assertEquals(List.of(GameCommand.MOVE_LEFT), commands);

                releaseKey(stage, KeyCode.LEFT);
                pressKey(stage, KeyCode.LEFT);
                releaseKey(stage, KeyCode.LEFT);

                assertEquals(
                        List.of(GameCommand.MOVE_LEFT, GameCommand.MOVE_LEFT),
                        commands);
            } finally {
                stage.close();
            }
        });
    }

    @ParameterizedTest
    @CsvSource({
            "SMALL, 0.8",
            "MEDIUM, 1.0",
            "LARGE, 1.2"
    })
    void applyWindowSizeToOpenStage(
            WindowSize windowSize,
            double scale) throws Exception {
        // 화면 크기 3단계: 창, 보드 칸, 미리보기, 점수 글자가 모두 같은 배율로 커진다
        double width = JavaFxGameView.VIEW_WIDTH * scale;
        double height = JavaFxGameView.VIEW_HEIGHT * scale;

        runOnFxThread(() -> {
            Stage stage = new Stage();

            try {
                // 메뉴처럼 이미 열린 창에서 게임 화면으로 전환한다.
                stage.setScene(new Scene(new StackPane(), 500, 600));
                stage.show();

                GameSettings settings = new GameSettings(
                        windowSize,
                        GameSettings.getDefaultKeyBindings(),
                        false,
                        Difficulty.NORMAL);

                JavaFxGameView view = new JavaFxGameView(stage, settings);
                view.render(new GameSnapshot(
                        new int[20][10],
                        List.of(PieceType.I),
                        PieceType.T,
                        100L,
                        GameStatus.PLAYING,
                        1_000L,
                        null,
                        null,
                        List.of(),
                        Map.of(),
                        List.of()));
                view.show();

                Scene scene = stage.getScene();
                scene.getRoot().applyCss();
                scene.getRoot().layout();

                assertEquals(width, scene.getWidth(), 1.0);
                assertEquals(height, scene.getHeight(), 1.0);

                Canvas board = (Canvas) scene.lookup("#game-board");
                Canvas next = (Canvas) scene.lookup("#next-preview");
                Canvas hold = (Canvas) scene.lookup("#hold-preview");
                Label score = (Label) scene.lookup("#score-label");

                assertEquals(BOARD_COLUMNS * JavaFxGameView.CELL_SIZE * scale, board.getWidth(), 0.01);
                assertEquals(BOARD_ROWS * JavaFxGameView.CELL_SIZE * scale, board.getHeight(), 0.01);
                assertEquals(JavaFxGameView.PREVIEW_WIDTH * scale, next.getWidth(), 0.01);
                assertEquals(JavaFxGameView.PREVIEW_HEIGHT * scale, next.getHeight(), 0.01);
                assertEquals(JavaFxGameView.PREVIEW_WIDTH * scale, hold.getWidth(), 0.01);
                assertEquals(JavaFxGameView.PREVIEW_HEIGHT * scale, hold.getHeight(), 0.01);
                assertEquals(JavaFxGameView.SCORE_FONT_SIZE * scale, score.getFont().getSize(), 0.01);
            } finally {
                stage.close();
            }
        });
    }

    @ParameterizedTest
    @EnumSource(WindowSize.class)
    void keepGameContentWithinScene(WindowSize windowSize) throws Exception {
        runOnFxThread(() -> {
            Stage stage = new Stage();

            try {
                GameSettings settings = new GameSettings(
                        windowSize,
                        GameSettings.getDefaultKeyBindings(),
                        false,
                        Difficulty.NORMAL);

                JavaFxGameView view = new JavaFxGameView(stage, settings);
                view.render(new GameSnapshot(
                        new int[20][10],
                        List.of(PieceType.I),
                        PieceType.T,
                        100L,
                        GameStatus.PAUSED,
                        1_000L,
                        null,
                        null,
                        List.of(),
                        Map.of(),
                        List.of()));
                view.show();

                Scene scene = stage.getScene();
                scene.getRoot().applyCss();
                scene.getRoot().layout();

                assertInsideScene(scene.lookup("#game-board"), scene);
                assertInsideScene(scene.lookup("#pause-label"), scene);

                // 게임 본문(보드 + 정보 칸)은 view.getContent()의 HBox, 정보 칸은 그 두 번째 자식
                HBox root = (HBox) view.getContent();
                VBox sidebar = (VBox) root.getChildren().get(1);

                for (Node node : sidebar.getChildren()) {
                    assertInsideScene(node, scene);
                }
            } finally {
                stage.close();
            }
        });
    }

    // ---------- 줄 삭제 연출 ----------

    @Test
    void drawClearingRowsHighlighted() throws Exception {
        runOnFxThread(() -> {
            // given
            Stage stage = new Stage();

            try {
                JavaFxGameView view = new JavaFxGameView(stage, GameSettings.defaults());
                Canvas board = (Canvas) stage.getScene().lookup("#game-board");

                // when
                view.render(snapshotWithFullRowsFrom(18, List.of(18, 19)));

                // then: 지워질 줄에는 강조색이 나타난다
                assertTrue(countClearingPixelsInRow(board, 18) > 0);
                assertTrue(countClearingPixelsInRow(board, 19) > 0);
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void keepOtherRowsWithoutHighlight() throws Exception {
        runOnFxThread(() -> {
            // given
            Stage stage = new Stage();

            try {
                JavaFxGameView view = new JavaFxGameView(stage, GameSettings.defaults());
                Canvas board = (Canvas) stage.getScene().lookup("#game-board");

                // when
                view.render(snapshotWithFullRowsFrom(18, List.of(18, 19)));

                // then: 지워질 줄이 아닌 줄(일부만 채워진 17행, 빈 0행)에는 강조색이 없다
                assertEquals(0, countClearingPixelsInRow(board, 17));
                assertEquals(0, countClearingPixelsInRow(board, 0));
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void drawAllClearingRowsWhenSeveralRowsAreCleared() throws Exception {
        runOnFxThread(() -> {
            // given
            Stage stage = new Stage();

            try {
                JavaFxGameView view = new JavaFxGameView(stage, GameSettings.defaults());
                Canvas board = (Canvas) stage.getScene().lookup("#game-board");

                // when
                view.render(snapshotWithFullRowsFrom(16, List.of(16, 17, 18, 19)));

                // then
                for (int row = 16; row <= 19; row++) {
                    assertTrue(countClearingPixelsInRow(board, row) > 0, "row " + row);
                }
                assertEquals(0, countClearingPixelsInRow(board, 15));
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void drawRowsNormallyWhenNoRowIsClearing() throws Exception {
        runOnFxThread(() -> {
            // given
            Stage stage = new Stage();

            try {
                JavaFxGameView view = new JavaFxGameView(stage, GameSettings.defaults());
                Canvas board = (Canvas) stage.getScene().lookup("#game-board");

                // when
                view.render(snapshotWithFullRowsFrom(18, List.of()));

                // then: 꽉 찬 줄이어도 삭제 대기가 아니면 원래 색으로만 그려진다
                assertEquals(0, countClearingPixelsInRow(board, 18));
                assertEquals(0, countClearingPixelsInRow(board, 19));
                assertTrue(containsColor(board, BlockRenderer.NORMAL_COLORS.get(PieceType.I)));
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void drawRowsNormallyAfterClearingEnds() throws Exception {
        runOnFxThread(() -> {
            // given: 삭제 대기 중인 모습을 먼저 그린 뒤
            Stage stage = new Stage();

            try {
                JavaFxGameView view = new JavaFxGameView(stage, GameSettings.defaults());
                Canvas board = (Canvas) stage.getScene().lookup("#game-board");
                view.render(snapshotWithFullRowsFrom(18, List.of(18, 19)));

                // when: 지워질 줄 정보가 없는 스냅샷을 다시 그리면
                view.render(snapshotWithFullRowsFrom(18, List.of()));

                // then: 강조색이 사라지고 원래 색으로 그려진다
                assertEquals(0, countClearingPixelsInRow(board, 18));
                assertEquals(0, countClearingPixelsInRow(board, 19));
                assertTrue(containsColor(board, BlockRenderer.NORMAL_COLORS.get(PieceType.I)));
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void drawClearingRowsHighlightedInColorBlindMode() throws Exception {
        runOnFxThread(() -> {
            // given
            Stage stage = new Stage();

            try {
                GameSettings settings = new GameSettings(
                        GameSettings.getDefaultWindowSize(),
                        GameSettings.getDefaultKeyBindings(),
                        true,
                        Difficulty.NORMAL);
                JavaFxGameView view = new JavaFxGameView(stage, settings);
                Canvas board = (Canvas) stage.getScene().lookup("#game-board");

                // when
                view.render(snapshotWithFullRowsFrom(18, List.of(18, 19)));

                // then
                assertTrue(countClearingPixelsInRow(board, 18) > 0);
                assertTrue(countClearingPixelsInRow(board, 19) > 0);
                assertEquals(0, countClearingPixelsInRow(board, 17));
            } finally {
                stage.close();
            }
        });
    }

    @ParameterizedTest
    @EnumSource(WindowSize.class)
    void drawClearingRowsHighlightedOnEveryWindowSize(WindowSize windowSize) throws Exception {
        runOnFxThread(() -> {
            // given
            Stage stage = new Stage();

            try {
                GameSettings settings = new GameSettings(
                        windowSize,
                        GameSettings.getDefaultKeyBindings(),
                        false,
                        Difficulty.NORMAL);
                JavaFxGameView view = new JavaFxGameView(stage, settings);
                Canvas board = (Canvas) stage.getScene().lookup("#game-board");

                // when
                view.render(snapshotWithFullRowsFrom(19, List.of(19)));

                // then
                assertTrue(countClearingPixelsInRow(board, 19) > 0);
                assertEquals(0, countClearingPixelsInRow(board, 18));
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void drawEmptyCellsHighlightedWhenClearingRowIsNotFull() throws Exception {
        runOnFxThread(() -> {
            // given: 19행은 왼쪽 5칸만 채워진 줄이다 (L 아이템으로 지워지는 줄처럼)
            Stage stage = new Stage();

            try {
                JavaFxGameView view = new JavaFxGameView(stage, GameSettings.defaults());
                Canvas board = (Canvas) stage.getScene().lookup("#game-board");

                // when
                view.render(snapshotWithHalfFilledRow(19, List.of(19)));

                // then: 빈 칸 자리까지 강조색이라 줄 전체가 하나의 띠로 보인다
                assertTrue(countClearingPixelsInCells(board, 19, 0, 5) > 0);
                assertTrue(countClearingPixelsInCells(board, 19, 5, BOARD_COLUMNS) > 0);
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void keepEmptyCellsUnhighlightedWhenRowIsNotClearing() throws Exception {
        runOnFxThread(() -> {
            // given
            Stage stage = new Stage();

            try {
                JavaFxGameView view = new JavaFxGameView(stage, GameSettings.defaults());
                Canvas board = (Canvas) stage.getScene().lookup("#game-board");

                // when
                view.render(snapshotWithHalfFilledRow(19, List.of()));

                // then
                assertEquals(0, countClearingPixelsInCells(board, 19, 5, BOARD_COLUMNS));
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void drawEmptyRowHighlightedWhenEmptyRowIsClearing() throws Exception {
        runOnFxThread(() -> {
            // given
            Stage stage = new Stage();

            try {
                JavaFxGameView view = new JavaFxGameView(stage, GameSettings.defaults());
                Canvas board = (Canvas) stage.getScene().lookup("#game-board");

                // when: 지워질 줄 번호가 빈 줄을 가리켜도 그리기가 깨지지 않는다
                view.render(snapshotWithHalfFilledRow(19, List.of(10)));

                // then
                assertTrue(countClearingPixelsInCells(board, 10, 0, BOARD_COLUMNS) > 0);
                assertEquals(0, countClearingPixelsInCells(board, 11, 0, BOARD_COLUMNS));
            } finally {
                stage.close();
            }
        });
    }

    private static void assertInsideScene(Node node, Scene scene) {
        Bounds bounds = node.localToScene(node.getBoundsInLocal());

        assertTrue(bounds.getMinX() >= -1.0, node + " left");
        assertTrue(bounds.getMinY() >= -1.0, node + " top");
        assertTrue(
                bounds.getMaxX() <= scene.getWidth() + 1.0,
                node + " right");
        assertTrue(
                bounds.getMaxY() <= scene.getHeight() + 1.0,
                node + " bottom");
    }

    private static void releaseKey(Stage stage, KeyCode keyCode) {
        KeyEvent event = new KeyEvent(
                KeyEvent.KEY_RELEASED, "", "", keyCode,
                false, false, false, false);

        Event.fireEvent(stage.getScene().getRoot(), event);
    }

    private static void pressKey(Stage stage, KeyCode keyCode) {
        KeyEvent event = new KeyEvent(
                KeyEvent.KEY_PRESSED,
                "",
                "",
                keyCode,
                false,
                false,
                false,
                false);

        Event.fireEvent(stage.getScene().getRoot(), event);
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

    private static boolean containsColor(Canvas canvas, Color expected) {
        WritableImage image = canvas.snapshot(null, null);

        for (int row = 0; row < (int) image.getHeight(); row++) {
            for (int column = 0; column < (int) image.getWidth(); column++) {

                Color actual = image.getPixelReader()
                        .getColor(column, row);

                if (Math.abs(actual.getRed() - expected.getRed()) < 0.01
                        && Math.abs(actual.getGreen()
                                - expected.getGreen()) < 0.01
                        && Math.abs(actual.getBlue()
                                - expected.getBlue()) < 0.01) {
                    return true;
                }
            }
        }

        return false;
    }

    // firstFullRow 아래는 I 블록으로 꽉 찬 줄, 바로 위 한 줄은 한 칸이 빈 20x10 보드의 스냅샷
    private static GameSnapshot snapshotWithFullRowsFrom(int firstFullRow, List<Integer> clearingRows) {
        int[][] cells = new int[BOARD_ROWS][BOARD_COLUMNS];

        for (int row = firstFullRow - 1; row < BOARD_ROWS; row++) {
            for (int column = 0; column < BOARD_COLUMNS; column++) {
                cells[row][column] = PieceType.I.getCellId();
            }
        }
        cells[firstFullRow - 1][BOARD_COLUMNS - 1] = Board.EMPTY_CELL;

        GameStatus status = clearingRows.isEmpty() ? GameStatus.PLAYING : GameStatus.CLEARING;
        return new GameSnapshot(cells, List.of(PieceType.I), null, 0L, status, 1_000L, null, null, clearingRows,
                Map.of(), List.of());
    }

    // firstColumn 이상 endColumn 미만 칸 영역에서 지정한 행의 줄 삭제 강조색(BlockRenderer.CLEARING_FILL) 픽셀 수를 센다
    private static int countClearingPixelsInCells(Canvas canvas, int row, int firstColumn, int endColumn) {
        WritableImage image = canvas.snapshot(null, null);
        double cellWidth = canvas.getWidth() / BOARD_COLUMNS;
        double cellHeight = canvas.getHeight() / BOARD_ROWS;
        int startX = (int) Math.ceil(cellWidth * firstColumn) + BORDER_MARGIN_PIXELS;
        int endX = (int) Math.floor(cellWidth * endColumn) - BORDER_MARGIN_PIXELS;
        int startY = (int) Math.ceil(cellHeight * row);
        int endY = (int) Math.floor(cellHeight * (row + 1));
        Color highlight = BlockRenderer.CLEARING_FILL;
        int count = 0;

        for (int y = startY; y < endY; y++) {
            for (int x = startX; x < endX; x++) {
                Color color = image.getPixelReader().getColor(x, y);

                if (Math.abs(color.getRed() - highlight.getRed()) < COLOR_TOLERANCE
                        && Math.abs(color.getGreen() - highlight.getGreen()) < COLOR_TOLERANCE
                        && Math.abs(color.getBlue() - highlight.getBlue()) < COLOR_TOLERANCE) {
                    count++;
                }
            }
        }

        return count;
    }

    // 지정한 행의 줄 삭제 강조색 픽셀 수를 센다
    private static int countClearingPixelsInRow(Canvas canvas, int row) {
        return countClearingPixelsInCells(canvas, row, 0, BOARD_COLUMNS);
    }

    // row 한 줄만 왼쪽 5칸이 I 블록으로 채워진 20x10 보드의 스냅샷
    private static GameSnapshot snapshotWithHalfFilledRow(int row, List<Integer> clearingRows) {
        int[][] cells = new int[BOARD_ROWS][BOARD_COLUMNS];

        for (int column = 0; column < BOARD_COLUMNS / 2; column++) {
            cells[row][column] = PieceType.I.getCellId();
        }

        GameStatus status = clearingRows.isEmpty() ? GameStatus.PLAYING : GameStatus.CLEARING;
        return new GameSnapshot(cells, List.of(PieceType.I), null, 0L, status, 1_000L, null, null, clearingRows,
                Map.of(), List.of());
    }

    // AI-assisted code end
}

package tetris.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javafx.application.Platform;
import javafx.event.Event;
import javafx.event.EventType;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.Node;
import tetris.model.Difficulty;
import tetris.model.GameCommand;
import tetris.settings.BattleKeyBindings;
import tetris.settings.GameSettings;
import tetris.settings.WindowSize;

class JavaFxSettingsViewTest {

    // AI-assisted code start
    private static final String TITLE_TEXT = "설정";
    private static final String WAITING_KEY_TEXT = "키를 누르세요...";
    private static final String DEFAULTS_RESET_MESSAGE = "기본값으로 되돌렸습니다";
    private static final String SCOREBOARD_RESET_MESSAGE = "스코어보드를 초기화했습니다";
    private static final String RESET_DEFAULTS_CONFIRMATION_TEXT =
            "기본값으로 되돌리기: 정말 되돌리려면 Y, 취소는 ESC";
    private static final String RESET_SCOREBOARD_CONFIRMATION_TEXT =
            "스코어보드 초기화: 정말 지우려면 Y, 취소는 ESC";
    private static final String ERROR_STYLE_CLASS = "settings-message-error";

    // ↑/↓로 움직이는 순서 (redesign: 왼쪽 칸 화면·게임·관리 → 오른쪽 칸 키 → 메뉴로)
    private static final int WINDOW_SIZE_ROW = 0;
    private static final int COLOR_BLIND_ROW = 1;
    private static final int REDUCED_EFFECTS_ROW = 2;
    private static final int DIFFICULTY_ROW = 3;
    private static final int SOUND_ROW = 4; // AI-assisted (sound) 난이도 아래에 "소리" 줄이 생겨 아래 줄 번호가 하나씩 밀렸다
    private static final int RESET_DEFAULTS_ROW = 5;
    private static final int RESET_SCOREBOARD_ROW = 6;
    private static final int MOVE_LEFT_ROW = 7;
    private static final int MOVE_RIGHT_ROW = 8;
    private static final int BATTLE_KEYS_ROW = 16;
    private static final int HANDLING_ROW = 17;
    private static final int BACK_ROW = 18;
    private static final int ROW_COUNT = 19;

    private final List<GameSettings> changes = new ArrayList<>();
    private int resetScoreboardCalls;
    private int battleKeyCalls;
    private int backCalls;

    @BeforeAll
    static void initializeJavaFx() throws Exception {
        try {
            Platform.startup(() -> {
            });
        } catch (IllegalStateException alreadyStarted) {

        }

        runOnFxThread(() -> Platform.setImplicitExit(false));
    }

    @BeforeEach
    void setUp() {
        changes.clear();
        resetScoreboardCalls = 0;
        battleKeyCalls = 0;
        backCalls = 0;
    }

    @Test
    void showTitleAndCurrentSettings() throws Exception {
        runOnFxThread(() -> {
            // given & when
            JavaFxSettingsView view = createView();

            // then
            assertEquals(TITLE_TEXT, getTitleLabel(view).getText());
            assertEquals("화면 크기: 보통", getRowText(view, WINDOW_SIZE_ROW));
            assertEquals("색맹 모드: 꺼짐", getRowText(view, COLOR_BLIND_ROW));
            assertEquals("왼쪽 이동: ←", getRowText(view, MOVE_LEFT_ROW));
            assertEquals("오른쪽 이동: →", getRowText(view, MOVE_RIGHT_ROW));
            assertEquals("메뉴로", getRowText(view, BACK_ROW));
        });
    }

    @Test
    void selectFirstRowAtStart() throws Exception {
        runOnFxThread(() -> {
            // given & when
            JavaFxSettingsView view = createView();

            // then
            assertTrue(isSelected(view, WINDOW_SIZE_ROW));
            assertFalse(isSelected(view, COLOR_BLIND_ROW));
        });
    }

    @Test
    void moveSelectionWithDownAndUp() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxSettingsView view = createView();

            // when
            pressKey(view, KeyCode.DOWN);

            // then
            assertTrue(isSelected(view, COLOR_BLIND_ROW));
            assertFalse(isSelected(view, WINDOW_SIZE_ROW));

            // when
            pressKey(view, KeyCode.UP);

            // then
            assertTrue(isSelected(view, WINDOW_SIZE_ROW));
        });
    }

    @Test
    void wrapSelectionAroundTopAndBottom() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxSettingsView view = createView();

            // when: 첫 행에서 위로 이동
            pressKey(view, KeyCode.UP);

            // then: 마지막 행으로 순환한다
            assertTrue(isSelected(view, BACK_ROW));

            // when: 마지막 행에서 아래로 이동
            pressKey(view, KeyCode.DOWN);

            // then: 첫 행으로 순환한다
            assertTrue(isSelected(view, WINDOW_SIZE_ROW));
        });
    }

    @Test
    void changeWindowSizeWithRightKeyAndSaveOnEnter() throws Exception {
        runOnFxThread(() -> {
            // given: Enter로 값 바꾸기를 시작한 상태
            JavaFxSettingsView view = createView();
            startEditing(view);

            // when
            pressKey(view, KeyCode.RIGHT);

            // then: 화면에는 바로 보이지만 아직 알리지(저장하지) 않는다
            assertEquals("화면 크기: 크게", getRowText(view, WINDOW_SIZE_ROW));
            assertTrue(changes.isEmpty());

            // when: Enter로 확정
            confirmEditing(view);

            // then: 한 번만 알린다
            assertEquals(1, changes.size());
            assertEquals(WindowSize.LARGE, getLastChange().getWindowSize());
        });
    }

    @Test
    void wrapWindowSizeAroundBothEnds() throws Exception {
        runOnFxThread(() -> {
            // given: 기본 크기는 MEDIUM
            JavaFxSettingsView view = createView();
            startEditing(view);

            // when: MEDIUM -> SMALL -> LARGE
            pressKey(view, KeyCode.LEFT);
            pressKey(view, KeyCode.LEFT);

            // then
            assertEquals("화면 크기: 크게", getRowText(view, WINDOW_SIZE_ROW));

            // when: LARGE -> SMALL, 확정
            pressKey(view, KeyCode.RIGHT);
            confirmEditing(view);

            // then
            assertEquals(WindowSize.SMALL, getLastChange().getWindowSize());
        });
    }

    @Test
    void toggleColorBlindModeWhileEditing() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxSettingsView view = createView();
            moveToRow(view, COLOR_BLIND_ROW);
            startEditing(view);

            // when
            pressKey(view, KeyCode.RIGHT);

            // then
            assertEquals("색맹 모드: 켜짐", getRowText(view, COLOR_BLIND_ROW));

            // when
            pressKey(view, KeyCode.LEFT);

            // then
            assertEquals("색맹 모드: 꺼짐", getRowText(view, COLOR_BLIND_ROW));

            // when: 다시 켜고 확정
            pressKey(view, KeyCode.RIGHT);
            confirmEditing(view);

            // then
            assertTrue(getLastChange().isColorBlindMode());
        });
    }

    @Test
    void keepOtherSettingsWhenChangingOneSetting() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxSettingsView view = createView();
            startEditing(view);

            // when
            pressKey(view, KeyCode.RIGHT);
            confirmEditing(view);

            // then
            assertEquals(GameSettings.getDefaultKeyBindings(), getLastChange().getKeyBindings());
            assertFalse(getLastChange().isColorBlindMode());
        });
    }

    @Test
    void showWaitingTextWhenStartingKeyCapture() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxSettingsView view = createView();
            moveToRow(view, MOVE_LEFT_ROW);

            // when
            pressKey(view, KeyCode.ENTER);

            // then
            assertEquals("왼쪽 이동: " + WAITING_KEY_TEXT, getRowText(view, MOVE_LEFT_ROW));
            assertTrue(changes.isEmpty());
        });
    }

    @Test
    void assignPressedKeyToSelectedCommand() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxSettingsView view = createView();
            moveToRow(view, MOVE_LEFT_ROW);
            pressKey(view, KeyCode.ENTER);

            // when
            pressKey(view, KeyCode.A);

            // then
            assertEquals("왼쪽 이동: A", getRowText(view, MOVE_LEFT_ROW));
            assertEquals(1, changes.size());
            assertEquals("A", getLastChange().getKeyBindings().get(GameCommand.MOVE_LEFT));
            assertEquals("RIGHT", getLastChange().getKeyBindings().get(GameCommand.MOVE_RIGHT));
        });
    }

    @Test
    void useArrowKeyAsAssignedKeyWhileWaitingForKey() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxSettingsView view = createView();
            moveToRow(view, MOVE_LEFT_ROW);
            pressKey(view, KeyCode.ENTER);

            // when: 입력 대기 중에는 이동 키도 배정할 키로 쓴다
            pressKey(view, KeyCode.Q);

            // then: 선택 행이 바뀌지 않는다
            assertTrue(isSelected(view, MOVE_LEFT_ROW));
            assertEquals("Q", getLastChange().getKeyBindings().get(GameCommand.MOVE_LEFT));
        });
    }

    @Test
    void ignoreRepeatedEnterWhileStartKeyIsHeldAndKeepWaiting() throws Exception {
        runOnFxThread(() -> {
            // given: Enter 로 입력 대기를 시작하고 Enter 를 떼지 않은 상태
            JavaFxSettingsView view = createView();
            moveToRow(view, MOVE_LEFT_ROW);
            pressKey(view, KeyCode.ENTER);

            // when: 키 반복으로 Enter 가 다시 들어온다
            pressKey(view, KeyCode.ENTER);
            pressKey(view, KeyCode.ENTER);

            // then: ENTER 는 배정되지 않고 입력 대기가 유지된다
            assertTrue(changes.isEmpty());
            assertEquals("왼쪽 이동: " + WAITING_KEY_TEXT, getRowText(view, MOVE_LEFT_ROW));
            assertEquals("", getMessageLabel(view).getText());

            // when: 다른 키는 Enter 를 떼지 않아도 바로 배정된다
            pressKey(view, KeyCode.A);

            // then
            assertEquals("A", getLastChange().getKeyBindings().get(GameCommand.MOVE_LEFT));
        });
    }

    @Test
    void assignEnterAfterStartKeyIsReleased() throws Exception {
        runOnFxThread(() -> {
            // given: Enter 로 입력 대기를 시작한 뒤 Enter 를 뗀 상태
            JavaFxSettingsView view = createView();
            moveToRow(view, MOVE_LEFT_ROW);
            pressKey(view, KeyCode.ENTER);
            releaseKey(view, KeyCode.ENTER);

            // when: 다시 Enter 를 누른다
            pressKey(view, KeyCode.ENTER);

            // then: 의도한 입력이므로 ENTER 가 배정된다
            assertEquals(1, changes.size());
            assertEquals("ENTER", getLastChange().getKeyBindings().get(GameCommand.MOVE_LEFT));
            assertEquals("왼쪽 이동: Enter", getRowText(view, MOVE_LEFT_ROW));
        });
    }

    @Test
    void ignoreEnterRepeatEachTimeKeyCaptureStarts() throws Exception {
        runOnFxThread(() -> {
            // given: 한 번 배정을 마치고 Enter 를 뗀 뒤 다른 행에서 다시 입력 대기를 시작
            JavaFxSettingsView view = createView();
            moveToRow(view, MOVE_LEFT_ROW);
            pressKey(view, KeyCode.ENTER);
            pressKey(view, KeyCode.A);
            releaseKey(view, KeyCode.ENTER);
            pressKey(view, KeyCode.DOWN);
            pressKey(view, KeyCode.ENTER);
            changes.clear();

            // when: 두 번째 입력 대기에서도 Enter 반복이 들어온다
            pressKey(view, KeyCode.ENTER);

            // then
            assertTrue(changes.isEmpty());
            assertEquals("오른쪽 이동: " + WAITING_KEY_TEXT, getRowText(view, MOVE_RIGHT_ROW));
        });
    }

    @Test
    void cancelKeyCaptureWithEscape() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxSettingsView view = createView();
            moveToRow(view, MOVE_LEFT_ROW);
            pressKey(view, KeyCode.ENTER);

            // when
            pressKey(view, KeyCode.ESCAPE);

            // then: 값은 그대로이고 화면도 닫히지 않는다
            assertEquals("왼쪽 이동: ←", getRowText(view, MOVE_LEFT_ROW));
            assertTrue(changes.isEmpty());
            assertEquals(0, backCalls);
        });
    }

    @Test
    void rejectKeyUsedByOtherCommand() throws Exception {
        runOnFxThread(() -> {
            // given: 오른쪽 이동이 RIGHT 를 쓰고 있다
            JavaFxSettingsView view = createView();
            moveToRow(view, MOVE_LEFT_ROW);
            pressKey(view, KeyCode.ENTER);

            // when
            pressKey(view, KeyCode.RIGHT);

            // then: 배정되지 않고, 충돌한 명령 이름을 안내하며, 입력 대기는 유지된다
            assertTrue(changes.isEmpty());
            assertEquals("'오른쪽 이동'에 이미 배정된 키입니다", getMessageLabel(view).getText());
            assertEquals("왼쪽 이동: " + WAITING_KEY_TEXT, getRowText(view, MOVE_LEFT_ROW));
        });
    }

    @Test
    void markConflictedRowInRed() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxSettingsView view = createView();
            moveToRow(view, MOVE_LEFT_ROW);
            pressKey(view, KeyCode.ENTER);

            // when
            pressKey(view, KeyCode.RIGHT);

            // then
            assertTrue(getRow(view, MOVE_LEFT_ROW).isConflict());
            assertTrue(getMessageLabel(view).getStyleClass().contains(ERROR_STYLE_CLASS));
        });
    }

    @Test
    void assignAnotherKeyAfterConflictAndClearMessage() throws Exception {
        runOnFxThread(() -> {
            // given: 충돌로 거부된 직후
            JavaFxSettingsView view = createView();
            moveToRow(view, MOVE_LEFT_ROW);
            pressKey(view, KeyCode.ENTER);
            pressKey(view, KeyCode.RIGHT);

            // when
            pressKey(view, KeyCode.A);

            // then: 배정되고 빨간 표시와 메시지가 사라진다
            assertEquals("왼쪽 이동: A", getRowText(view, MOVE_LEFT_ROW));
            assertEquals("", getMessageLabel(view).getText());
            assertFalse(getRow(view, MOVE_LEFT_ROW).isConflict());
            assertFalse(getMessageLabel(view).getStyleClass().contains(ERROR_STYLE_CLASS));
        });
    }

    @Test
    void clearConflictMessageWhenCancelingKeyCapture() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxSettingsView view = createView();
            moveToRow(view, MOVE_LEFT_ROW);
            pressKey(view, KeyCode.ENTER);
            pressKey(view, KeyCode.RIGHT);

            // when
            pressKey(view, KeyCode.ESCAPE);

            // then
            assertEquals("", getMessageLabel(view).getText());
            assertEquals("왼쪽 이동: ←", getRowText(view, MOVE_LEFT_ROW));
        });
    }

    @Test
    void notNotifyWhenAssigningCommandsOwnCurrentKey() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxSettingsView view = createView();
            moveToRow(view, MOVE_LEFT_ROW);
            pressKey(view, KeyCode.ENTER);

            // when: 현재 키 LEFT 를 다시 누른다
            pressKey(view, KeyCode.LEFT);

            // then: 충돌도 변경도 아니다
            assertTrue(changes.isEmpty());
            assertEquals("", getMessageLabel(view).getText());
            assertEquals("왼쪽 이동: ←", getRowText(view, MOVE_LEFT_ROW));
        });
    }

    @Test
    void askConfirmationBeforeResettingDefaults() throws Exception {
        runOnFxThread(() -> {
            // given
            GameSettings changed = new GameSettings(WindowSize.LARGE, GameSettings.getDefaultKeyBindings(), true, Difficulty.NORMAL);
            JavaFxSettingsView view = createView(changed);
            moveToRow(view, RESET_DEFAULTS_ROW);

            // when
            pressKey(view, KeyCode.ENTER);

            // then: 아직 되돌리지 않고 확인 문구만 보여준다
            assertEquals(RESET_DEFAULTS_CONFIRMATION_TEXT, getMessageLabel(view).getText());
            assertTrue(changes.isEmpty());
        });
    }

    @Test
    void resetDefaultsWhenConfirmed() throws Exception {
        runOnFxThread(() -> {
            // given: 기본값이 아닌 설정으로 시작한 상태
            GameSettings changed = new GameSettings(WindowSize.LARGE, GameSettings.getDefaultKeyBindings(), true,
                    Difficulty.NORMAL, BattleKeyBindings.defaults(), true);
            JavaFxSettingsView view = createView(changed);
            moveToRow(view, RESET_DEFAULTS_ROW);
            pressKey(view, KeyCode.ENTER);

            // when
            pressKey(view, KeyCode.Y);

            // then
            assertEquals(1, changes.size());
            assertEquals(WindowSize.MEDIUM, getLastChange().getWindowSize());
            assertFalse(getLastChange().isColorBlindMode());
            assertEquals(GameSettings.getDefaultKeyBindings(), getLastChange().getKeyBindings());
            assertFalse(getLastChange().isReducedEffects());
            assertEquals("화면 크기: 보통", getRowText(view, WINDOW_SIZE_ROW));
            assertEquals("기본값으로 되돌리기", getRowText(view, RESET_DEFAULTS_ROW));
            assertEquals(DEFAULTS_RESET_MESSAGE, getMessageLabel(view).getText());
        });
    }

    @Test
    void cancelResetDefaultsWithEscape() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxSettingsView view = createView();
            moveToRow(view, RESET_DEFAULTS_ROW);
            pressKey(view, KeyCode.ENTER);

            // when
            pressKey(view, KeyCode.ESCAPE);

            // then: 되돌리지 않고 화면도 닫히지 않는다
            assertTrue(changes.isEmpty());
            assertEquals("기본값으로 되돌리기", getRowText(view, RESET_DEFAULTS_ROW));
            assertEquals(0, backCalls);
        });
    }

    @Test
    void cancelResetDefaultsWithEnterToProtectAgainstKeyRepeat() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxSettingsView view = createView();
            moveToRow(view, RESET_DEFAULTS_ROW);
            pressKey(view, KeyCode.ENTER);

            // when: Enter 를 길게 눌러 반복 입력이 들어온 경우
            pressKey(view, KeyCode.ENTER);

            // then: 확인 키(Y)가 아니므로 취소된다
            assertTrue(changes.isEmpty());
            assertEquals("기본값으로 되돌리기", getRowText(view, RESET_DEFAULTS_ROW));
        });
    }

    @Test
    void askConfirmationBeforeResettingScoreboard() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxSettingsView view = createView();
            moveToRow(view, RESET_SCOREBOARD_ROW);

            // when
            pressKey(view, KeyCode.ENTER);

            // then
            assertEquals(RESET_SCOREBOARD_CONFIRMATION_TEXT, getMessageLabel(view).getText());
            assertEquals(0, resetScoreboardCalls);
        });
    }

    @Test
    void resetScoreboardWhenConfirmed() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxSettingsView view = createView();
            moveToRow(view, RESET_SCOREBOARD_ROW);
            pressKey(view, KeyCode.ENTER);

            // when
            pressKey(view, KeyCode.Y);

            // then
            assertEquals(1, resetScoreboardCalls);
            assertEquals(SCOREBOARD_RESET_MESSAGE, getMessageLabel(view).getText());
            assertEquals("스코어보드 초기화", getRowText(view, RESET_SCOREBOARD_ROW));
            assertTrue(changes.isEmpty());
        });
    }

    @Test
    void cancelResetScoreboardWithEscape() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxSettingsView view = createView();
            moveToRow(view, RESET_SCOREBOARD_ROW);
            pressKey(view, KeyCode.ENTER);

            // when
            pressKey(view, KeyCode.ESCAPE);

            // then
            assertEquals(0, resetScoreboardCalls);
            assertEquals(0, backCalls);
            assertEquals("스코어보드 초기화", getRowText(view, RESET_SCOREBOARD_ROW));
        });
    }

    @Test
    void cancelResetScoreboardWithEnterToProtectAgainstKeyRepeat() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxSettingsView view = createView();
            moveToRow(view, RESET_SCOREBOARD_ROW);
            pressKey(view, KeyCode.ENTER);

            // when
            pressKey(view, KeyCode.ENTER);

            // then
            assertEquals(0, resetScoreboardCalls);
        });
    }

    @Test
    void requireConfirmationAgainAfterCancelOrReset() throws Exception {
        runOnFxThread(() -> {
            // given: 한 번 초기화를 마친 상태
            JavaFxSettingsView view = createView();
            moveToRow(view, RESET_SCOREBOARD_ROW);
            pressKey(view, KeyCode.ENTER);
            pressKey(view, KeyCode.Y);

            // when: Y 만 다시 눌러 본다
            pressKey(view, KeyCode.Y);

            // then: 확인 없이 다시 초기화되지 않는다
            assertEquals(1, resetScoreboardCalls);
        });
    }

    @Test
    void clearMessageWhenMovingSelection() throws Exception {
        runOnFxThread(() -> {
            // given: 안내 메시지가 떠 있는 상태
            JavaFxSettingsView view = createView();
            moveToRow(view, RESET_SCOREBOARD_ROW);
            pressKey(view, KeyCode.ENTER);
            pressKey(view, KeyCode.Y);

            // when
            pressKey(view, KeyCode.DOWN);

            // then
            assertEquals("", getMessageLabel(view).getText());
        });
    }

    @Test
    void goBackWithEnterOnBackRow() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxSettingsView view = createView();
            moveToRow(view, BACK_ROW);

            // when
            pressKey(view, KeyCode.ENTER);

            // then
            assertEquals(1, backCalls);
        });
    }

    @Test
    void goBackWithEscape() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxSettingsView view = createView();

            // when
            pressKey(view, KeyCode.ESCAPE);

            // then
            assertEquals(1, backCalls);
        });
    }

    @Test
    void ignoreUnrelatedKeys() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxSettingsView view = createView();

            // when
            pressKey(view, KeyCode.A);

            // then
            assertTrue(changes.isEmpty());
            assertEquals(0, backCalls);
            assertTrue(isSelected(view, WINDOW_SIZE_ROW));
        });
    }

    @Test
    void showSettingsPassedToConstructor() throws Exception {
        runOnFxThread(() -> {
            // given: 기본값이 아닌 저장된 설정
            GameSettings saved = new GameSettings(WindowSize.LARGE, GameSettings.getDefaultKeyBindings(), true, Difficulty.NORMAL);

            // when
            JavaFxSettingsView view = createView(saved);

            // then
            assertEquals("화면 크기: 크게", getRowText(view, WINDOW_SIZE_ROW));
            assertEquals("색맹 모드: 켜짐", getRowText(view, COLOR_BLIND_ROW));
        });
    }

    @Test
    void returnToMenuWithBackButton() throws Exception {
        runOnFxThread(() -> {
            JavaFxSettingsView view = createView();

            Button backButton = getBackButton(view);
            backButton.fire();

            assertEquals(1, backCalls);
        });
    }

    @Test
    void cycleDifficultyWithArrowKeys() throws Exception {
        runOnFxThread(() -> {
            JavaFxSettingsView view = createView();
            moveToRow(view, DIFFICULTY_ROW);
            startEditing(view);

            pressKey(view, KeyCode.LEFT);
            assertEquals("난이도: " + Difficulty.EASY.getDisplayName(), getRowText(view, DIFFICULTY_ROW));

            pressKey(view, KeyCode.LEFT);
            assertEquals("난이도: " + Difficulty.HARD.getDisplayName(), getRowText(view, DIFFICULTY_ROW));

            pressKey(view, KeyCode.RIGHT);
            confirmEditing(view);
            assertEquals(Difficulty.EASY, getLastChange().getDifficulty());
        });
    }

    @Test
    void cycleDifficultyWithMouse() throws Exception {
        runOnFxThread(() -> {
            JavaFxSettingsView view = createView();

            Event.fireEvent(
                    getRow(view, DIFFICULTY_ROW),
                    new MouseEvent(
                            MouseEvent.MOUSE_CLICKED,
                            0, 0, 0, 0,
                            MouseButton.PRIMARY, 1,
                            false, false, false, false,
                            false, false, false, false,
                            false, true, null));

            assertEquals(Difficulty.HARD, getLastChange().getDifficulty());
            assertEquals("난이도: Hard", getRowText(view, DIFFICULTY_ROW));
            assertFalse(getRow(view, DIFFICULTY_ROW).isEditing()); // 클릭은 Enter 없이 바로 바뀌고 끝난다
        });
    }

    @Test
    void keepDifficultyWhenChangingOtherSettings() throws Exception {
        runOnFxThread(() -> {
            JavaFxSettingsView view = createView(new GameSettings(
                    WindowSize.MEDIUM,
                    GameSettings.getDefaultKeyBindings(),
                    false,
                    Difficulty.HARD));

            editCurrentRow(view, KeyCode.RIGHT);
            assertEquals(Difficulty.HARD, getLastChange().getDifficulty());

            pressKey(view, KeyCode.DOWN);
            editCurrentRow(view, KeyCode.RIGHT);
            assertEquals(Difficulty.HARD, getLastChange().getDifficulty());

            pressKey(view, KeyCode.UP);
            pressKey(view, KeyCode.RIGHT);
            pressKey(view, KeyCode.ENTER);
            pressKey(view, KeyCode.A);

            assertEquals(
                    "A",
                    getLastChange().getKeyBindings().get(GameCommand.MOVE_LEFT));
            assertEquals(Difficulty.HARD, getLastChange().getDifficulty());
        });
    }

    @Test
    void resetDifficultyToNormal() throws Exception {
        runOnFxThread(() -> {
            JavaFxSettingsView view = createView(new GameSettings(
                    WindowSize.LARGE,
                    GameSettings.getDefaultKeyBindings(),
                    true,
                    Difficulty.HARD));

            moveToRow(view, RESET_DEFAULTS_ROW);
            pressKey(view, KeyCode.ENTER);
            pressKey(view, KeyCode.Y);

            assertEquals(Difficulty.NORMAL, getLastChange().getDifficulty());
        });
    }

    // ---------- 방향키 이동과 Enter로 값 바꾸기 (redesign) ----------

    @Test
    void moveBetweenColumnsWithLeftAndRightWithoutChangingValue() throws Exception {
        runOnFxThread(() -> {
            // given: 처음 줄(화면 크기)
            JavaFxSettingsView view = createView();

            // when / then: →는 오른쪽 칸(키)으로, ↓는 그 칸 안에서, ←는 왼쪽 칸의 같은 높이로
            pressKey(view, KeyCode.RIGHT);
            assertTrue(isSelected(view, MOVE_LEFT_ROW));
            pressKey(view, KeyCode.DOWN);
            assertTrue(isSelected(view, MOVE_RIGHT_ROW));
            pressKey(view, KeyCode.LEFT);
            assertTrue(isSelected(view, COLOR_BLIND_ROW));

            // then: Enter 없이 누른 ←/→는 값을 바꾸지 않는다
            assertTrue(changes.isEmpty());
            assertEquals("화면 크기: 보통", getRowText(view, WINDOW_SIZE_ROW));
        });
    }

    @Test
    void startEditingWithEnterWithoutChangingValueYet() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxSettingsView view = createView();

            // when
            pressKey(view, KeyCode.ENTER);

            // then: 값 양옆에 ◀ ▶가 보이고, 값은 아직 그대로다
            assertTrue(getRow(view, WINDOW_SIZE_ROW).isEditing());
            assertTrue(changes.isEmpty());
        });
    }

    @Test
    void confirmValueWithEnterAndMoveAgain() throws Exception {
        runOnFxThread(() -> {
            // given: 화면 크기를 크게로 바꾸는 중
            JavaFxSettingsView view = createView();
            startEditing(view);
            pressKey(view, KeyCode.RIGHT);

            // when
            pressKey(view, KeyCode.ENTER);

            // then: 값은 남고, 방향키는 다시 이동에 쓰인다
            assertFalse(getRow(view, WINDOW_SIZE_ROW).isEditing());
            assertEquals(WindowSize.LARGE, getLastChange().getWindowSize());
            pressKey(view, KeyCode.DOWN);
            assertTrue(isSelected(view, COLOR_BLIND_ROW));
            assertEquals(1, changes.size());
        });
    }

    @Test
    void ignoreUpAndDownWhileEditing() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxSettingsView view = createView();
            startEditing(view);

            // when
            pressKey(view, KeyCode.DOWN);

            // then: 줄은 그대로이고 값 바꾸기도 계속된다
            assertTrue(isSelected(view, WINDOW_SIZE_ROW));
            assertTrue(getRow(view, WINDOW_SIZE_ROW).isEditing());
        });
    }

    @Test
    void restoreOriginalValueWithEscapeWhileEditing() throws Exception {
        runOnFxThread(() -> {
            // given: 보통 → 크게로 바꾸는 중
            JavaFxSettingsView view = createView();
            startEditing(view);
            pressKey(view, KeyCode.RIGHT);

            // when
            pressKey(view, KeyCode.ESCAPE);

            // then: 바꾸기 전 값으로 되돌리고, 아무것도 알리지(저장하지) 않는다. 화면은 닫히지 않는다
            assertTrue(changes.isEmpty());
            assertEquals("화면 크기: 보통", getRowText(view, WINDOW_SIZE_ROW));
            assertFalse(getRow(view, WINDOW_SIZE_ROW).isEditing());
            assertEquals(0, backCalls);
        });
    }

    @Test
    void notSaveChangedValueUntilConfirmed() throws Exception {
        runOnFxThread(() -> {
            // given: Enter로 바꾸기를 시작하고 값을 여러 번 바꾼 상태 (리뷰 지적: 이 상태로 창을 닫으면 저장되던 문제)
            JavaFxSettingsView view = createView();
            startEditing(view);
            pressKey(view, KeyCode.RIGHT);
            pressKey(view, KeyCode.RIGHT);

            // when / then: 확정 전까지는 한 번도 알리지 않으므로, 창을 닫아도 저장되지 않는다
            assertEquals("화면 크기: 작게", getRowText(view, WINDOW_SIZE_ROW));
            assertTrue(changes.isEmpty());
        });
    }

    @Test
    void cancelEditingWhenClickingAnotherRow() throws Exception {
        runOnFxThread(() -> {
            // given: 화면 크기를 크게로 바꾸는 중 (확정 전)
            JavaFxSettingsView view = createView();
            startEditing(view);
            pressKey(view, KeyCode.RIGHT);

            // when: 확정하지 않고 색맹 모드 줄을 클릭한다
            Event.fireEvent(getRow(view, COLOR_BLIND_ROW), new MouseEvent(MouseEvent.MOUSE_CLICKED,
                    0, 0, 0, 0, MouseButton.PRIMARY, 1, false, false, false, false,
                    false, false, false, false, false, true, null));

            // then: 화면 크기 바꾸기는 취소되고, 클릭한 색맹 모드만 바뀌어 저장된다
            assertEquals("화면 크기: 보통", getRowText(view, WINDOW_SIZE_ROW));
            assertEquals(1, changes.size());
            assertEquals(WindowSize.MEDIUM, getLastChange().getWindowSize());
            assertTrue(getLastChange().isColorBlindMode());
        });
    }

    @Test
    void ignoreHeldEnterRightAfterStartingEdit() throws Exception {
        runOnFxThread(() -> {
            // given: Enter로 값 바꾸기를 시작하고 Enter를 아직 떼지 않음
            JavaFxSettingsView view = createView();
            pressKey(view, KeyCode.ENTER);

            // when: 키 반복으로 Enter가 다시 들어온다
            pressKey(view, KeyCode.ENTER);

            // then: 바로 끝나지 않는다
            assertTrue(getRow(view, WINDOW_SIZE_ROW).isEditing());
        });
    }

    @Test
    void showKeysUsableInEachState() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxSettingsView view = createView();
            assertTrue(keyHintTexts(view).contains("이동"));

            // when
            startEditing(view);

            // then: 값 바꾸는 중에는 확정·취소 안내
            assertTrue(keyHintTexts(view).contains("확정"), keyHintTexts(view).toString());
            assertTrue(keyHintTexts(view).contains("취소"), keyHintTexts(view).toString());
        });
    }

    // ---------- 효과 줄이기 (redesign) ----------

    @Test
    void toggleReducedEffectsWithEnterAndArrows() throws Exception {
        runOnFxThread(() -> {
            // given: 효과 줄이기는 처음에 꺼져 있다
            JavaFxSettingsView view = createView();
            assertEquals("효과 줄이기: 꺼짐", getRowText(view, REDUCED_EFFECTS_ROW));
            moveToRow(view, REDUCED_EFFECTS_ROW);

            // when
            startEditing(view);
            pressKey(view, KeyCode.RIGHT);

            // then
            assertEquals("효과 줄이기: 켜짐", getRowText(view, REDUCED_EFFECTS_ROW));

            // when
            confirmEditing(view);

            // then
            assertTrue(getLastChange().isReducedEffects());
        });
    }

    // AI-assisted code start (sound)
    @Test
    void toggleSoundWithEnterAndArrows() throws Exception {
        runOnFxThread(() -> {
            // given: 소리는 처음에 켜져 있다
            JavaFxSettingsView view = createView();
            assertEquals("소리: 켜짐", getRowText(view, SOUND_ROW));
            moveToRow(view, SOUND_ROW);

            // when
            startEditing(view);
            pressKey(view, KeyCode.RIGHT);
            confirmEditing(view);

            // then
            assertEquals("소리: 꺼짐", getRowText(view, SOUND_ROW));
            assertFalse(getLastChange().isSoundEnabled());
        });
    }
    // AI-assisted code end

    @Test
    void keepReducedEffectsWhenChangingOtherSettings() throws Exception {
        runOnFxThread(() -> {
            // given: 효과 줄이기를 켠 저장된 설정
            JavaFxSettingsView view = createView(new GameSettings(WindowSize.MEDIUM,
                    GameSettings.getDefaultKeyBindings(), false, Difficulty.NORMAL, BattleKeyBindings.defaults(), true));

            // when: 화면 크기와 1인 키를 바꾼다
            editCurrentRow(view, KeyCode.RIGHT);
            assertTrue(getLastChange().isReducedEffects());
            moveToRow(view, MOVE_LEFT_ROW);
            pressKey(view, KeyCode.ENTER);
            pressKey(view, KeyCode.A);

            // then
            assertEquals("A", getLastChange().getKeyBindings().get(GameCommand.MOVE_LEFT));
            assertTrue(getLastChange().isReducedEffects());
        });
    }

    @Test
    void showAssignedKeysAsKeycaps() throws Exception {
        runOnFxThread(() -> {
            // given / when
            JavaFxSettingsView view = createView();

            // then: 키 줄의 값은 키캡 모양이고, 다른 줄의 값은 글자다
            assertEquals(SettingsRow.KEYCAP_STYLE_CLASS, valueStyleOf(getRow(view, MOVE_LEFT_ROW)));
            assertEquals(SettingsRow.VALUE_STYLE_CLASS, valueStyleOf(getRow(view, WINDOW_SIZE_ROW)));
        });
    }

    // AI-assisted (item tutorial)
    @Test
    void keepItemTutorialHiddenWhenChangingOtherSettings() throws Exception {
        runOnFxThread(() -> {
            // given: 아이템 안내를 다시 보지 않기로 한 설정
            JavaFxSettingsView view = createView(GameSettings.defaults().withItemTutorialHidden(true));

            // when: 화면 크기를 바꾼다
            editCurrentRow(view, KeyCode.RIGHT);

            // then
            assertTrue(getLastChange().isItemTutorialHidden());
        });
    }

    // AI-assisted code start (sound)
    @Test
    void keepSoundOffWhenChangingOtherSettings() throws Exception {
        runOnFxThread(() -> {
            // given: 소리를 끈 설정
            JavaFxSettingsView view = createView(GameSettings.defaults().withSoundEnabled(false));

            // when: 화면 크기를 바꾼다
            editCurrentRow(view, KeyCode.RIGHT);

            // then
            assertFalse(getLastChange().isSoundEnabled());
        });
    }
    // AI-assisted code end

    // ---------- 대전 키 설정 줄 (T17) ----------

    @Test
    void showBattleKeysRowAfterKeyRows() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxSettingsView view = createView();

            // when
            String text = getRow(view, BATTLE_KEYS_ROW).getName();

            // then
            assertEquals("대전 키 설정", text);
        });
    }

    @Test
    void openBattleKeySettingsWithEnter() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxSettingsView view = createView();
            moveToRow(view, BATTLE_KEYS_ROW);

            // when
            pressKey(view, KeyCode.ENTER);

            // then: 대전 키 화면을 연다. 설정 값은 바꾸지 않는다
            assertEquals(1, battleKeyCalls);
            assertTrue(changes.isEmpty());
            assertEquals(0, backCalls);
        });
    }

    @Test
    void moveSidewaysFromBattleKeysRowWithoutOpeningIt() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxSettingsView view = createView();
            moveToRow(view, BATTLE_KEYS_ROW);

            // when: 왼쪽 칸은 더 짧으므로 맨 아래 줄로 간다
            pressKey(view, KeyCode.LEFT);

            // then
            assertTrue(isSelected(view, HANDLING_ROW));
            assertEquals(0, battleKeyCalls);
            assertTrue(changes.isEmpty());
        });
    }

    @Test
    void keepBattleKeysWhenChangingOtherSettings() throws Exception {
        runOnFxThread(() -> {
            // given: 1P 왼쪽 이동을 Q로 바꾼 대전 키
            JavaFxSettingsView view = createView(settingsWithCustomBattleKey());

            // when: 화면 크기, 색맹 모드, 효과 줄이기, 난이도, 소리, 1인 키를 차례로 바꾼다
            for (int row = WINDOW_SIZE_ROW; row <= SOUND_ROW; row++) { // AI-assisted (sound) 소리 줄까지
                editCurrentRow(view, KeyCode.RIGHT);
                assertCustomBattleKeyKept(getLastChange());
                pressKey(view, KeyCode.DOWN);
            }
            pressKey(view, KeyCode.RIGHT); // 관리 묶음(6번째 줄) → 오른쪽 칸 6번째 줄
            for (int row = MOVE_LEFT_ROW + RESET_DEFAULTS_ROW; row > MOVE_LEFT_ROW; row--) {
                pressKey(view, KeyCode.UP);
            }
            pressKey(view, KeyCode.ENTER);
            pressKey(view, KeyCode.A);

            // then: 대전 키는 그대로다
            assertEquals("A", getLastChange().getKeyBindings().get(GameCommand.MOVE_LEFT));
            assertCustomBattleKeyKept(getLastChange());
        });
    }

    @Test
    void resetBattleKeysWithDefaults() throws Exception {
        runOnFxThread(() -> {
            // given
            JavaFxSettingsView view = createView(settingsWithCustomBattleKey());
            moveToRow(view, RESET_DEFAULTS_ROW);

            // when: 기본값으로 되돌리기는 대전 키까지 되돌린다
            pressKey(view, KeyCode.ENTER);
            pressKey(view, KeyCode.Y);

            // then
            assertEquals(BattleKeyBindings.defaults().getFirstPlayerKeys(),
                    getLastChange().getBattleKeyBindings().getFirstPlayerKeys());
        });
    }

    private static GameSettings settingsWithCustomBattleKey() {
        Map<GameCommand, String> first = new EnumMap<>(GameCommand.class);
        first.putAll(BattleKeyBindings.defaults().getFirstPlayerKeys());
        first.put(GameCommand.MOVE_LEFT, "Q");
        BattleKeyBindings battleKeys = new BattleKeyBindings(first,
                BattleKeyBindings.defaults().getSecondPlayerKeys(), BattleKeyBindings.defaults().getSharedKeys());
        return new GameSettings(WindowSize.MEDIUM, GameSettings.getDefaultKeyBindings(), false, Difficulty.NORMAL,
                battleKeys);
    }

    private static void assertCustomBattleKeyKept(GameSettings settings) {
        assertEquals("Q", settings.getBattleKeyBindings().getFirstPlayerKeys().get(GameCommand.MOVE_LEFT));
    }

    private JavaFxSettingsView createView() {
        return createView(GameSettings.defaults());
    }

    private JavaFxSettingsView createView(GameSettings settings) {
        return new JavaFxSettingsView(settings, changes::add,
                () -> resetScoreboardCalls++, () -> battleKeyCalls++, () -> backCalls++);
    }

    private GameSettings getLastChange() {
        return changes.get(changes.size() - 1);
    }

    /**
     * 처음 위치(화면 크기)에서 목표 줄까지 방향키로 간다.
     * 왼쪽 칸은 ↓만, 오른쪽 칸(키)은 → 뒤 ↓, 메뉴로는 맨 위에서 ↑ 한 번.
     */
    private void moveToRow(JavaFxSettingsView view, int row) {
        if (row == BACK_ROW) {
            pressKey(view, KeyCode.UP);
            return;
        }
        int downs = row;
        if (row >= MOVE_LEFT_ROW) {
            pressKey(view, KeyCode.RIGHT);
            downs = row - MOVE_LEFT_ROW;
        }
        for (int i = 0; i < downs; i++) {
            pressKey(view, KeyCode.DOWN);
        }
        assertTrue(isSelected(view, row), "줄 " + row + "로 가지 못함");
    }

    // Enter를 눌렀다 떼서 값 바꾸기를 시작한다
    private void startEditing(JavaFxSettingsView view) {
        pressKey(view, KeyCode.ENTER);
        releaseKey(view, KeyCode.ENTER);
    }

    // Enter를 눌렀다 떼서 값 바꾸기를 확정한다
    private void confirmEditing(JavaFxSettingsView view) {
        pressKey(view, KeyCode.ENTER);
        releaseKey(view, KeyCode.ENTER);
    }

    // 지금 줄의 값을 바꾸고 Enter로 확정한다
    private void editCurrentRow(JavaFxSettingsView view, KeyCode arrow) {
        startEditing(view);
        pressKey(view, arrow);
        pressKey(view, KeyCode.ENTER);
        releaseKey(view, KeyCode.ENTER);
    }

    private List<String> keyHintTexts(JavaFxSettingsView view) {
        return view.getScene().getRoot().lookupAll("." + KeyHintBar.TEXT_STYLE_CLASS).stream()
                .map(node -> ((Label) node).getText()).toList();
    }

    private static String valueStyleOf(SettingsRow row) {
        Node value = row.lookup("." + SettingsRow.KEYCAP_STYLE_CLASS);
        return value != null ? SettingsRow.KEYCAP_STYLE_CLASS : SettingsRow.VALUE_STYLE_CLASS;
    }

    private Label getTitleLabel(JavaFxSettingsView view) {
        return (Label) view.getScene().lookup("#settings-title");
    }

    // 메뉴로(버튼)를 뺀 설정 줄. 노드 ID는 화면이 알려 주는 순서를 따른다
    private SettingsRow getRow(JavaFxSettingsView view, int row) {
        return (SettingsRow) lookupRow(view, row);
    }

    private Button getBackButton(JavaFxSettingsView view) {
        return (Button) lookupRow(view, BACK_ROW);
    }

    private Node lookupRow(JavaFxSettingsView view, int row) {
        List<String> ids = JavaFxSettingsView.getRowIds();
        assertEquals(ROW_COUNT, ids.size());
        Node node = view.getScene().lookup("#" + ids.get(row));
        assertNotNull(node, ids.get(row));
        return node;
    }

    private Label getMessageLabel(JavaFxSettingsView view) {
        return (Label) view.getScene().lookup("#settings-message");
    }

    // "이름: 값" (값이 비어 있으면 이름만, 메뉴로 줄은 버튼 글자)
    private String getRowText(JavaFxSettingsView view, int row) {
        if (row == BACK_ROW) {
            return getBackButton(view).getText();
        }
        SettingsRow settingsRow = getRow(view, row);
        String value = settingsRow.getValueText();
        return value.isEmpty() ? settingsRow.getName() : settingsRow.getName() + ": " + value;
    }

    private boolean isSelected(JavaFxSettingsView view, int row) {
        return lookupRow(view, row).getStyleClass().contains(SettingsRow.SELECTED_STYLE_CLASS);
    }

    private void pressKey(JavaFxSettingsView view, KeyCode key) {
        fireKeyEvent(view, KeyEvent.KEY_PRESSED, key);
    }

    private void releaseKey(JavaFxSettingsView view, KeyCode key) {
        fireKeyEvent(view, KeyEvent.KEY_RELEASED, key);
    }

    private void fireKeyEvent(JavaFxSettingsView view, EventType<KeyEvent> type, KeyCode key) {
        KeyEvent event = new KeyEvent(
                type,
                "",
                "",
                key,
                false,
                false,
                false,
                false
        );

        Event.fireEvent(view.getScene().getRoot(), event);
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

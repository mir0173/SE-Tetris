package tetris.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javafx.application.Platform;
import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;

/**
 * 게임 오버 뒤 이름 입력 카드 (1차: 순위권이면 이름 입력 → 스코어보드)
 * - 최종 점수와 예상 순위를 보여 준다
 * - Enter: 앞뒤 공백을 뗀 이름으로 저장 요청. 빈 이름이면 카드 안에 안내하고 계속 입력받는다
 * - ESC: 기록하지 않고 넘어간다
 * - 결과는 한 번만 알린다. 카드에 들어온 키는 뒤의 게임 화면으로 넘어가지 않는다
 */
class NameEntryPanelTest {

    // AI-assisted code start
    private final List<String> submitted = new ArrayList<>();
    private final AtomicInteger skipped = new AtomicInteger();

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
    void showFinalScoreAndExpectedRank() throws Exception {
        runOnFxThread(() -> {
            // given / when
            NameEntryPanel panel = createPanel(1520L, 3);

            // then
            assertEquals("001520", text(panel, "#name-entry-score"));
            assertTrue(text(panel, "#name-entry-rank").contains("3위"), text(panel, "#name-entry-rank"));
        });
    }

    @Test
    void submitTrimmedNameWithEnter() throws Exception {
        runOnFxThread(() -> {
            // given
            NameEntryPanel panel = createPanel(100L, 1);
            field(panel).setText("  KIM  ");

            // when
            press(panel, KeyCode.ENTER);

            // then
            assertEquals(List.of("KIM"), submitted);
            assertEquals(0, skipped.get());
        });
    }

    @Test
    void rejectBlankNameAndKeepWaiting() throws Exception {
        runOnFxThread(() -> {
            // given: 공백만 입력
            NameEntryPanel panel = createPanel(100L, 1);
            field(panel).setText("   ");

            // when
            press(panel, KeyCode.ENTER);

            // then: 저장하지 않고 카드 안에 안내한다
            assertTrue(submitted.isEmpty());
            assertEquals(NameEntryPanel.BLANK_NAME_MESSAGE, text(panel, "#" + NameEntryPanel.ERROR_ID));

            // when: 이름을 고쳐 다시 Enter
            field(panel).setText("LEE");
            press(panel, KeyCode.ENTER);

            // then
            assertEquals(List.of("LEE"), submitted);
        });
    }

    @Test
    void skipRecordWithEscape() throws Exception {
        runOnFxThread(() -> {
            // given
            NameEntryPanel panel = createPanel(100L, 1);
            field(panel).setText("KIM");

            // when
            press(panel, KeyCode.ESCAPE);

            // then
            assertEquals(1, skipped.get());
            assertTrue(submitted.isEmpty());
        });
    }

    @Test
    void reportResultOnlyOnce() throws Exception {
        runOnFxThread(() -> {
            // given: Enter로 저장한 뒤
            NameEntryPanel panel = createPanel(100L, 1);
            field(panel).setText("KIM");
            press(panel, KeyCode.ENTER);

            // when: 키 반복으로 Enter·ESC가 더 들어온다
            press(panel, KeyCode.ENTER);
            press(panel, KeyCode.ESCAPE);

            // then
            assertEquals(List.of("KIM"), submitted);
            assertEquals(0, skipped.get());
        });
    }

    @Test
    void keepKeysAwayFromGameScreenBehind() throws Exception {
        runOnFxThread(() -> {
            // given: 게임 화면(바깥 노드)이 키를 받는 구조
            NameEntryPanel panel = createPanel(100L, 1);
            AtomicInteger keysBehind = new AtomicInteger();
            StackPane gameScreen = new StackPane(panel);
            gameScreen.setOnKeyPressed(event -> keysBehind.incrementAndGet());
            new Scene(gameScreen);

            // when: 이름을 치는 중 게임 키(스페이스, 방향키)와 ESC를 누른다
            press(field(panel), KeyCode.SPACE);
            press(field(panel), KeyCode.LEFT);
            press(field(panel), KeyCode.ESCAPE);

            // then: 뒤의 게임 화면은 아무 키도 받지 않는다
            assertEquals(0, keysBehind.get());
        });
    }

    private NameEntryPanel createPanel(long score, int rank) {
        return new NameEntryPanel(score, rank, submitted::add, skipped::incrementAndGet);
    }

    private static TextField field(NameEntryPanel panel) {
        return (TextField) panel.lookup("#" + NameEntryPanel.FIELD_ID);
    }

    private static String text(NameEntryPanel panel, String selector) {
        return ((Label) panel.lookup(selector)).getText();
    }

    private static void press(Node target, KeyCode key) {
        Event.fireEvent(target, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key, false, false, false, false));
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

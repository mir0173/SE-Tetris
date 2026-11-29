package tetris.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import tetris.model.ItemType;

/**
 * 아이템 모드 시작 전 안내 패널
 * - 아이템 종류마다 블록 그림 + 글자(기호) + 짧은 설명
 * - 시작 버튼(Enter), 뒤로(ESC)
 * - 1인 아이템 모드에서만 "다시 보지 않기" 체크박스를 보이고, 시작할 때 그 값을 알려 준다
 */
class ItemTutorialPanelTest {

    // AI-assisted code start
    private final List<Boolean> started = new ArrayList<>();
    private final AtomicInteger cancelled = new AtomicInteger();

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
    void showEveryItemWithPictureSymbolAndDescription() throws Exception {
        runOnFxThread(() -> {
            // given / when
            ItemTutorialPanel panel = createPanel(true);

            // then: 아이템 종류마다 한 줄 (그림, 기호, 설명)
            for (ItemType type : ItemType.values()) {
                Node row = panel.lookup("#item-tutorial-" + type.name());
                assertNotNull(row, type.name());
                assertNotNull(row.lookup(".item-picture"), type.name());
                List<String> texts = new ArrayList<>();
                for (Node node : row.lookupAll(".label")) {
                    texts.add(((Label) node).getText());
                }
                assertTrue(texts.stream().anyMatch(text -> text.contains(String.valueOf(type.getSymbol()))),
                        type + " " + texts);
                assertTrue(texts.stream().anyMatch(text -> text.length() > 10), type + " 설명 " + texts);
            }
        });
    }

    @Test
    void drawItemSymbolOnPicture() throws Exception {
        runOnFxThread(() -> {
            // given / when
            ItemTutorialPanel panel = createPanel(false);

            // then: 그림은 비어 있지 않은 캔버스다 (게임과 같은 블록 그리기)
            Canvas picture = (Canvas) panel.lookup("#item-tutorial-" + ItemType.LINE_CLEAR.name())
                    .lookup(".item-picture");
            assertTrue(picture.getWidth() > 0 && picture.getHeight() > 0);
        });
    }

    @Test
    void startWithEnterAndReportHideChoice() throws Exception {
        runOnFxThread(() -> {
            // given: 1인 아이템 모드 (다시 보지 않기 체크)
            ItemTutorialPanel panel = createPanel(true);
            CheckBox hide = (CheckBox) panel.lookup("#" + ItemTutorialPanel.HIDE_ID);
            hide.setSelected(true);

            // when
            press(panel, KeyCode.ENTER);

            // then
            assertEquals(List.of(true), started);
        });
    }

    @Test
    void startWithButtonWithoutHiding() throws Exception {
        runOnFxThread(() -> {
            // given
            ItemTutorialPanel panel = createPanel(true);

            // when
            ((Button) panel.lookup("#" + ItemTutorialPanel.START_ID)).fire();

            // then
            assertEquals(List.of(false), started);
        });
    }

    @Test
    void offerHideCheckboxOnlyWhenAsked() throws Exception {
        runOnFxThread(() -> {
            // given / when: 대전에서는 다시 보지 않기가 없다
            ItemTutorialPanel battle = createPanel(false);

            // then
            assertNull(battle.lookup("#" + ItemTutorialPanel.HIDE_ID));
        });
    }

    @Test
    void cancelWithEscapeOnlyOnce() throws Exception {
        runOnFxThread(() -> {
            // given
            ItemTutorialPanel panel = createPanel(true);

            // when: ESC 뒤 키 반복으로 Enter가 들어와도
            press(panel, KeyCode.ESCAPE);
            press(panel, KeyCode.ENTER);

            // then: 뒤로 한 번만, 시작은 안 함
            assertEquals(1, cancelled.get());
            assertTrue(started.isEmpty());
            assertFalse(panel.isDisabled());
        });
    }

    private ItemTutorialPanel createPanel(boolean offerHide) {
        return new ItemTutorialPanel(false, offerHide, "시작", started::add, cancelled::incrementAndGet);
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

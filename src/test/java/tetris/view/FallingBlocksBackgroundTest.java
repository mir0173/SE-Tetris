package tetris.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javafx.application.Platform;

/**
 * 시작 메뉴 배경의 떨어지는 블록 장식 (그림만 그리고, 효과 줄이기면 멈춘다)
 */
class FallingBlocksBackgroundTest {

    // AI-assisted code start
    private static final double WIDTH = 500;
    private static final double HEIGHT = 600;
    private static final long SEED = 7L;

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
    void decorationDoesNotTakeMouseInputAndStaysFaint() throws Exception {
        runOnFxThread(() -> {
            // given / when
            FallingBlocksBackground background = new FallingBlocksBackground(false);

            // then: 메뉴 버튼 클릭을 가로채지 않고, 글자를 가리지 않게 흐리다
            assertEquals(FallingBlocksBackground.ID, background.getId());
            assertTrue(background.isMouseTransparent());
            assertTrue(background.getOpacity() < 0.5);
        });
    }

    @Test
    void stayStillWhenEffectsAreReduced() throws Exception {
        runOnFxThread(() -> {
            // given / when: 효과 줄이기
            FallingBlocksBackground background = new FallingBlocksBackground(false);

            // then
            assertFalse(background.isAnimating());
        });
    }

    @Test
    void animateWhenEffectsAreNotReducedUntilStopped() throws Exception {
        runOnFxThread(() -> {
            // given
            FallingBlocksBackground background = new FallingBlocksBackground(true);
            assertTrue(background.isAnimating());

            // when
            background.stopAnimation();

            // then
            assertFalse(background.isAnimating());
        });
    }

    @Test
    void spreadBlocksOverScreenAndMoveThemDown() throws Exception {
        runOnFxThread(() -> {
            // given: 크기가 정해진 배경
            FallingBlocksBackground background = createSizedBackground();
            List<Double> before = background.getBlockTops();

            // when: 0.5초가 지난다
            background.step(0.5);

            // then: 모든 블록이 정해진 속도 범위만큼 내려간다
            assertEquals(FallingBlocksBackground.BLOCK_COUNT, before.size());
            List<Double> after = background.getBlockTops();
            for (int i = 0; i < before.size(); i++) {
                double moved = after.get(i) - before.get(i);
                assertTrue(moved >= FallingBlocksBackground.MIN_SPEED * 0.5 - 1e-9, "블록 " + i + ": " + moved);
                assertTrue(moved <= FallingBlocksBackground.MAX_SPEED * 0.5 + 1e-9, "블록 " + i + ": " + moved);
            }
        });
    }

    @Test
    void restartBlocksAboveScreenAfterTheyFallOut() throws Exception {
        runOnFxThread(() -> {
            // given
            FallingBlocksBackground background = createSizedBackground();

            // when: 화면 높이를 다 지나갈 만큼 시간이 흐른다
            background.step(HEIGHT / FallingBlocksBackground.MIN_SPEED + 1);

            // then: 아래로 나간 블록은 화면 위쪽 바깥에서 다시 시작한다
            for (double top : background.getBlockTops()) {
                assertTrue(top < 0, "윗변 " + top);
            }
        });
    }

    private static FallingBlocksBackground createSizedBackground() {
        FallingBlocksBackground background = new FallingBlocksBackground(false, new Random(SEED));
        background.resize(WIDTH, HEIGHT);
        return background;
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

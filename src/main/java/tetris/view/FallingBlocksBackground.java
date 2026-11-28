package tetris.view;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import javafx.animation.AnimationTimer;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import tetris.model.PieceType;
import tetris.model.Position;

// AI-assisted code start (redesign)
/**
 * 시작 메뉴 뒤에서 블록이 천천히 떨어지는 장식 배경.
 * 그림만 그리고 게임 규칙과는 관계없다. 마우스 입력은 통과시킨다.
 * 효과 줄이기를 켜면 블록을 제자리에 그려 두기만 하고 움직이지 않는다.
 * 창에 붙었다가 다른 화면으로 바뀌면(Scene이 창에서 떨어지면) 애니메이션을 스스로 멈춘다.
 */
public final class FallingBlocksBackground extends Pane {

    public static final String ID = "falling-blocks";
    static final double OPACITY = 0.3;
    static final double CELL = 18;
    static final int BLOCK_COUNT = 10;
    static final double MIN_SPEED = 14; // 초당 픽셀
    static final double MAX_SPEED = 34;

    private static final List<PieceType> BASIC_TYPES = List.of(
        PieceType.I, PieceType.O, PieceType.T, PieceType.S, PieceType.Z, PieceType.J, PieceType.L);
    private static final int ROTATION_COUNT = 4;
    private static final double NANOS_PER_SECOND = 1_000_000_000.0;
    private static final double MAX_STEP_SECONDS = 0.1; // 창을 끌거나 멈췄다 돌아와도 한 번에 크게 뛰지 않게
    private static final double SPAWN_GAP_CELLS = 4; // 새 블록은 화면 위쪽 바깥에서 시작한다
    private static final Color OUTLINE = Color.web("#14243d");
    private static final double SIDE_BAND_RATIO = 0.28; // 가운데 메뉴를 피해 양옆 28% 폭에만 떨어진다
    private static final int MAX_BLOCK_CELLS = 4;

    private final Canvas canvas = new Canvas();
    private final List<FallingBlock> blocks = new ArrayList<>();
    private final Random random;
    private final AnimationTimer timer;
    private boolean placed;
    private boolean running;
    private boolean shownInWindow;

    /**
     * @param animated false면 움직이지 않는다 (효과 줄이기)
     */
    public FallingBlocksBackground(boolean animated) {
        this(animated, new Random());
    }

    FallingBlocksBackground(boolean animated, Random random) {
        this.random = random;
        setId(ID);
        setMouseTransparent(true);
        setOpacity(OPACITY);
        getChildren().add(canvas);

        for (int i = 0; i < BLOCK_COUNT; i++) {
            blocks.add(new FallingBlock());
        }

        timer = new AnimationTimer() {
            private long lastNanos = -1;

            @Override
            public void handle(long now) {
                if (isDetachedFromWindow()) {
                    stopAnimation();
                    return;
                }
                if (lastNanos >= 0) {
                    step(Math.min((now - lastNanos) / NANOS_PER_SECOND, MAX_STEP_SECONDS));
                }
                lastNanos = now;
            }
        };

        widthProperty().addListener((observable, before, after) -> redraw());
        heightProperty().addListener((observable, before, after) -> redraw());

        if (animated) {
            running = true;
            timer.start();
        }
    }

    /** 블록이 지금 움직이고 있는지 */
    public boolean isAnimating() {
        return running;
    }

    /** 애니메이션을 멈춘다. 다시 시작하지 않는다 */
    public void stopAnimation() {
        running = false;
        timer.stop();
    }

    @Override
    protected void layoutChildren() {
        // 캔버스는 이 Pane 크기를 그대로 쓴다 (redraw에서 맞춤)
    }

    /**
     * 시간이 seconds초 흐른 만큼 블록을 내린다. 화면 아래로 나간 블록은 위쪽 바깥에서 다시 떨어진다.
     */
    void step(double seconds) {
        double height = getHeight();
        if (height <= 0) {
            return;
        }
        placeBlocksOnce();
        for (FallingBlock block : blocks) {
            block.top += block.speed * seconds;
            if (block.top > height) {
                block.respawn(-SPAWN_GAP_CELLS * CELL);
            }
        }
        redraw();
    }

    /** 각 블록 윗변의 y 좌표 (테스트용) */
    List<Double> getBlockTops() {
        placeBlocksOnce();
        return blocks.stream().map(block -> block.top).toList();
    }

    private boolean isDetachedFromWindow() {
        Scene scene = getScene();
        boolean inWindow = scene != null && scene.getWindow() != null;
        if (inWindow) {
            shownInWindow = true;
        }
        return shownInWindow && !inWindow;
    }

    // 크기를 처음 알게 되었을 때 블록을 화면 곳곳에 흩어 놓는다
    private void placeBlocksOnce() {
        if (placed || getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        placed = true;
        for (FallingBlock block : blocks) {
            block.respawn(random.nextDouble() * getHeight() - CELL * 2);
        }
    }

    private void redraw() {
        double width = getWidth();
        double height = getHeight();
        canvas.setWidth(width);
        canvas.setHeight(height);
        GraphicsContext graphics = canvas.getGraphicsContext2D();
        graphics.clearRect(0, 0, width, height);
        if (width <= 0 || height <= 0) {
            return;
        }
        placeBlocksOnce();
        graphics.setStroke(OUTLINE);
        graphics.setLineWidth(1);
        for (FallingBlock block : blocks) {
            graphics.setFill(BlockRenderer.NORMAL_COLORS.get(block.type));
            double left = Math.round(findLeft(block, width));
            double top = Math.round(block.top);
            for (Position cell : block.type.getCellsAt(block.rotation)) {
                double x = left + cell.column() * CELL;
                double y = top + cell.row() * CELL;
                graphics.fillRect(x, y, CELL, CELL);
                graphics.strokeRect(x + 0.5, y + 0.5, CELL - 1, CELL - 1);
            }
        }
    }

    // 블록 왼쪽 x 좌표. 왼쪽 띠 또는 오른쪽 띠 안에서만 고른다
    private static double findLeft(FallingBlock block, double width) {
        double band = Math.max(0, width * SIDE_BAND_RATIO - CELL * MAX_BLOCK_CELLS);
        double offset = block.leftRatio * band;
        return block.onLeftSide ? offset : width * (1 - SIDE_BAND_RATIO) + offset;
    }

    /** 떨어지는 블록 하나. 가로 위치는 화면 폭에 대한 비율로 둬서 창 크기가 바뀌어도 고르게 퍼진다 */
    private final class FallingBlock {
        private PieceType type;
        private int rotation;
        private boolean onLeftSide;
        private double leftRatio;
        private double top;
        private double speed;

        private FallingBlock() {
            respawn(0);
        }

        private void respawn(double newTop) {
            type = BASIC_TYPES.get(random.nextInt(BASIC_TYPES.size()));
            rotation = random.nextInt(ROTATION_COUNT);
            onLeftSide = random.nextBoolean();
            leftRatio = random.nextDouble();
            top = newTop;
            speed = MIN_SPEED + random.nextDouble() * (MAX_SPEED - MIN_SPEED);
        }
    }
}
// AI-assisted code end

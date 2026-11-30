package tetris.view;

import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;
import tetris.model.Board;
import tetris.model.Item;
import tetris.model.ItemType;
import tetris.model.PieceType;
import tetris.model.Position;

// AI-assisted code start (item tutorial)
/**
 * 아이템 모드를 시작하기 전에 보여 주는 안내 카드.
 * 아이템 종류마다 게임과 같은 모양의 블록 그림, 기호, 짧은 설명을 한 줄씩 보여 준다.
 * Enter(또는 시작 버튼)로 시작, ESC로 뒤로 간다. 1인 아이템 모드에서는 "다시 보지 않기" 체크박스를 함께 둔다.
 * 아이템이 새로 생기면 {@link #DESCRIPTIONS}와 {@link #EXAMPLES}에 한 줄씩 더하면 된다.
 */
public final class ItemTutorialPanel extends VBox {

    public static final String ID = "item-tutorial";
    public static final String START_ID = "item-tutorial-start";
    public static final String HIDE_ID = "item-tutorial-hide";

    private static final String TITLE_TEXT = "아이템 모드";
    private static final String SUBTITLE_TEXT = "10줄을 지울 때마다 다음 블록에 아이템이 나옵니다";
    private static final String HIDE_TEXT = "다시 보지 않기";
    private static final double SPACING = 10;
    private static final double ROW_SPACING = 14;
    private static final double TITLE_FONT_SIZE = 22;
    private static final double TEXT_FONT_SIZE = 14;
    private static final double SYMBOL_FONT_SIZE = 16;
    private static final double PICTURE_CELL = 20;
    private static final int PICTURE_CELLS = 4;
    private static final double TEXT_WIDTH = 330;

    private static final Map<ItemType, String> NAMES = Map.of(
        ItemType.LINE_CLEAR, "줄 삭제",
        ItemType.BLOCK_GENERATE, "블록 생성",
        ItemType.SLOW, "속도 저하",
        ItemType.HEAVY_WEIGHT, "무게추",
        ItemType.SPECIAL_I, "특수 I");
    /** docs/item-requirements.md를 짧게 줄인 설명 */
    private static final Map<ItemType, String> DESCRIPTIONS = Map.of(
        ItemType.LINE_CLEAR, "블록이 고정되면 L이 있는 줄을 지웁니다. 꽉 차지 않아도 지워집니다.",
        ItemType.BLOCK_GENERATE, "B 칸이 부서지면 다음에 가로 두 칸짜리 특수 블록이 나옵니다.",
        ItemType.SLOW, "이 칸이 부서지면 20초 동안 블록이 두 배 느리게 떨어집니다.",
        ItemType.HEAVY_WEIGHT, "닿은 뒤 아래 블록을 모두 부수며 바닥까지 내려갑니다. 내려가는 동안은 조작할 수 없습니다.",
        ItemType.SPECIAL_I, "이 블록으로 한 번에 4줄을 지우면 그 블록으로 얻은 점수가 두 배가 됩니다. 대전 모드에서는 공격 줄도 두 배가 됩니다.");
    /** 그림에 쓸 블록: 블록에 박히는 아이템은 보통 블록의 한 칸에, 전용 블록 아이템은 그 블록 전체로 */
    private static final Map<ItemType, Item> EXAMPLES = Map.of(
        ItemType.LINE_CLEAR, new Item(ItemType.LINE_CLEAR, 1),
        ItemType.BLOCK_GENERATE, new Item(ItemType.BLOCK_GENERATE, 2),
        ItemType.SLOW, new Item(ItemType.SLOW, Item.NOT_EMBEDDED),
        ItemType.HEAVY_WEIGHT, new Item(ItemType.HEAVY_WEIGHT, Item.NOT_EMBEDDED),
        ItemType.SPECIAL_I, new Item(ItemType.SPECIAL_I, Item.NOT_EMBEDDED));
    private static final Map<ItemType, PieceType> EMBEDDED_PIECES = Map.of(
        ItemType.LINE_CLEAR, PieceType.T,
        ItemType.BLOCK_GENERATE, PieceType.J);

    private final BlockRenderer renderer;
    private final CheckBox hideBox;
    private final Consumer<Boolean> onStart;
    private final Runnable onCancel;
    private boolean finished;

    /**
     * @param colorBlindMode 색맹 모드면 블록 그림도 색맹용 색으로
     * @param offerHide      true면 "다시 보지 않기" 체크박스를 둔다 (1인 아이템 모드)
     * @param startText      시작 버튼 글자 (예: "시작", P2P 대기실에서는 "닫기")
     * @param onStart        시작할 때 실행할 동작. 다시 보지 않기를 골랐는지 받는다 (체크박스가 없으면 false)
     * @param onCancel       ESC로 뒤로 갈 때 실행할 동작
     */
    public ItemTutorialPanel(boolean colorBlindMode, boolean offerHide, String startText,
            Consumer<Boolean> onStart, Runnable onCancel) {
        super(SPACING);
        this.renderer = new BlockRenderer(colorBlindMode);
        this.onStart = Objects.requireNonNull(onStart, "onStart");
        this.onCancel = Objects.requireNonNull(onCancel, "onCancel");
        setId(ID);
        getStyleClass().add("item-tutorial");
        setAlignment(Pos.CENTER_LEFT);
        setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);

        Label title = new Label(TITLE_TEXT);
        title.setFont(Theme.uiFont(FontWeight.BOLD, TITLE_FONT_SIZE));
        Label subtitle = createText(SUBTITLE_TEXT);
        subtitle.getStyleClass().add("game-note");
        getChildren().addAll(title, subtitle);

        for (ItemType type : ItemType.values()) {
            getChildren().add(createItemRow(type));
        }

        Button startButton = new Button(startText);
        startButton.setId(START_ID);
        startButton.setOnAction(event -> start());
        HBox actions = new HBox(SPACING * 2, startButton);
        actions.setAlignment(Pos.CENTER_RIGHT);
        KeyHintBar hints = new KeyHintBar().add(startText, "ENTER").add("뒤로", "ESCAPE");
        if (offerHide) {
            hideBox = new CheckBox(HIDE_TEXT);
            hideBox.setId(HIDE_ID);
            actions.getChildren().add(0, hideBox);
            hints.add(HIDE_TEXT, "SPACE");
            // 키를 놓을 때 한 번만 전환하고, 포커스된 시작 버튼으로 Space를 보내지 않는다.
            addEventFilter(KeyEvent.ANY, event -> {
                if (event.getCode() == KeyCode.SPACE) {
                    if (event.getEventType() == KeyEvent.KEY_RELEASED) {
                        hideBox.fire();
                    }
                    event.consume();
                }
            });
        } else {
            hideBox = null;
        }
        hints.getStyleClass().add("item-tutorial-hints");
        getChildren().addAll(actions, hints);

        // Enter와 ESC는 이 카드에서 처리하고 뒤의 화면으로 넘기지 않는다.
        addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            switch (event.getCode()) {
                case ENTER -> {
                    start();
                    event.consume();
                }
                case ESCAPE -> {
                    cancel();
                    event.consume();
                }
                default -> {
                }
            }
        });
    }

    /** 키보드로 바로 시작할 수 있게 시작 버튼에 포커스를 준다 */
    public void focusStart() {
        lookup("#" + START_ID).requestFocus();
    }

    private HBox createItemRow(ItemType type) {
        Canvas picture = drawPicture(type);
        picture.getStyleClass().add("item-picture");

        Label name = createText(type.getSymbol() + "  " + NAMES.getOrDefault(type, type.name()));
        name.setFont(Theme.uiFont(FontWeight.BOLD, SYMBOL_FONT_SIZE));
        Label description = createText(DESCRIPTIONS.getOrDefault(type, ""));
        description.setWrapText(true);
        description.setPrefWidth(TEXT_WIDTH);
        VBox text = new VBox(2, name, description);

        HBox row = new HBox(ROW_SPACING, picture, text);
        row.setId("item-tutorial-" + type.name());
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    // 게임 화면의 다음 블록 칸과 같은 방법(BlockRenderer)으로 아이템 블록을 그린다
    private Canvas drawPicture(ItemType type) {
        Canvas canvas = new Canvas(PICTURE_CELL * PICTURE_CELLS, PICTURE_CELL * PICTURE_CELLS);
        Item item = EXAMPLES.get(type);
        if (item == null) {
            return canvas;
        }
        PieceType piece = item.isEmbedded() ? EMBEDDED_PIECES.get(type) : type.getDedicatedPieceType();
        var cells = piece.getCellsAt(0);
        int minRow = cells.stream().mapToInt(Position::row).min().orElse(0);
        int maxRow = cells.stream().mapToInt(Position::row).max().orElse(0);
        int minColumn = cells.stream().mapToInt(Position::column).min().orElse(0);
        int maxColumn = cells.stream().mapToInt(Position::column).max().orElse(0);
        double offsetX = (canvas.getWidth() - (maxColumn - minColumn + 1) * PICTURE_CELL) / 2;
        double offsetY = (canvas.getHeight() - (maxRow - minRow + 1) * PICTURE_CELL) / 2;

        GraphicsContext graphics = canvas.getGraphicsContext2D();
        for (int index = 0; index < cells.size(); index++) {
            int itemCode = Board.extractItemCode(Board.calculateCellValue(piece, item, index));
            String symbol = itemCode == Board.NO_ITEM_CODE ? null : ItemType.findSymbolByCode(itemCode);
            renderer.drawBlock(graphics, offsetX + (cells.get(index).column() - minColumn) * PICTURE_CELL,
                    offsetY + (cells.get(index).row() - minRow) * PICTURE_CELL, PICTURE_CELL, piece, symbol);
        }
        return canvas;
    }

    private Label createText(String text) {
        Label label = new Label(text);
        label.setFont(Theme.uiFont(TEXT_FONT_SIZE));
        return label;
    }

    private void start() {
        if (finished) {
            return;
        }
        finished = true;
        onStart.accept(hideBox != null && hideBox.isSelected());
    }

    private void cancel() {
        if (finished) {
            return;
        }
        finished = true;
        onCancel.run();
    }
}
// AI-assisted code end

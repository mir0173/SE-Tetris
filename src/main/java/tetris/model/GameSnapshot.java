package tetris.model;

import java.util.List;
import java.util.Map;
import java.util.ArrayList;

public class GameSnapshot {

    private final PuyoDisplay puyo;
    private final int[][] cells;
    private final List<PieceType> nextPieces;
    private final PieceType heldPiece; // 홀드가 없으면 null
    private final long score;
    private final GameStatus status;
    private final long dropInterval;
    private final Item nextPieceItem; // 아이템이 없으면 null
    private final Item heldPieceItem; // 아이템이 없으면 null
    private final List<Integer> clearingRows; // 삭제 대기 중인 줄 번호, 없으면 빈 목록
    private final Map<Position, Integer> ghostPieceCells;
    private final List<int[]> pendingGarbageRows; // 받았지만 아직 보드에 들어가지 않은 공격 줄
    // AI-assisted code start (redesign) 화면 LEVEL 칸용 진행 정보. 모르면(뿌요, P2P 상대 화면) UNKNOWN
    public static final long UNKNOWN = -1;
    private final long level;
    private final long clearedLines;
    private final long activePieceSequence; // AI-assisted (handling)
    // AI-assisted code end

    public GameSnapshot(
            int[][] cells,
            List<PieceType> nextPieces,
            PieceType heldPiece,
            long score,
            GameStatus status,
            long dropInterval,
            Item nextPieceItem,
            Item heldPieceItem,
            List<Integer> clearingRows,
            Map<Position, Integer> ghostPieceCells,
            List<int[]> pendingGarbageRows) {
        this(cells, nextPieces, heldPiece, score, status, dropInterval, nextPieceItem, heldPieceItem,
                clearingRows, ghostPieceCells, pendingGarbageRows, null, UNKNOWN, UNKNOWN, UNKNOWN);
    }

    public static GameSnapshot puyo(int[][] cells, long score, GameStatus status, long dropInterval,
            PuyoDisplay display) {
        return new GameSnapshot(cells, List.of(), null, score, status, dropInterval, null, null,
                List.of(), Map.of(), List.of(), java.util.Objects.requireNonNull(display), UNKNOWN, UNKNOWN, UNKNOWN);
    }

    // AI-assisted code start (redesign)
    /**
     * 레벨과 지금까지 지운 줄 수를 붙인 복사본을 만든다. 다른 값은 그대로다.
     *
     * @param level        현재 레벨 (1부터)
     * @param clearedLines 지금까지 지운 줄 수
     */
    public GameSnapshot withProgress(long level, long clearedLines) {
        return withProgress(level, clearedLines, activePieceSequence);
    }

    /** 화면에 표시할 진행 정보와 입력 반복용 현재 블록 번호를 붙인다. */
    GameSnapshot withProgress(long level, long clearedLines, long activePieceSequence) {
        return new GameSnapshot(cells, nextPieces, heldPiece, score, status, dropInterval, nextPieceItem,
                heldPieceItem, clearingRows, ghostPieceCells, pendingGarbageRows, puyo, level, clearedLines,
                activePieceSequence);
    }

    public long getActivePieceSequence() {
        return activePieceSequence;
    }

    public long getLevel() {
        return level;
    }

    public long getClearedLines() {
        return clearedLines;
    }
    // AI-assisted code end

    private GameSnapshot(int[][] cells, List<PieceType> nextPieces, PieceType heldPiece, long score,
            GameStatus status, long dropInterval, Item nextPieceItem, Item heldPieceItem,
            List<Integer> clearingRows, Map<Position, Integer> ghostPieceCells, List<int[]> pendingGarbageRows,
            PuyoDisplay puyo, long level, long clearedLines, long activePieceSequence) {
        this.puyo = puyo;
        this.level = level; // AI-assisted (redesign)
        this.clearedLines = clearedLines; // AI-assisted (redesign)
        this.activePieceSequence = activePieceSequence;
        this.cells = copyCells(cells);
        this.nextPieces = List.copyOf(nextPieces);
        this.heldPiece = heldPiece;
        this.score = score;
        this.status = status;
        this.dropInterval = dropInterval;
        this.nextPieceItem = nextPieceItem;
        this.heldPieceItem = heldPieceItem;
        this.clearingRows = List.copyOf(clearingRows);
        this.ghostPieceCells = Map.copyOf(ghostPieceCells);
        this.pendingGarbageRows = copyRows(pendingGarbageRows);
    }

    public PuyoDisplay getPuyo() {
        return puyo;
    }

    public int[][] getCells() {
        return copyCells(cells);
    }

    public List<PieceType> getNextPieces() {
        return nextPieces;
    }

    /**
     * 아이템이 없을 시 null 반환 가능
     */
    public Item getNextPieceItem() {
        return nextPieceItem;
    }

    /**
     * hold된 블록이 없으면 null 반환 가능
     */
    public PieceType getHeldPiece() {
        return heldPiece;
    }

    /**
     * hold된 블록에 아이템이 없으면 null 반환 가능
     */
    public Item getHeldPieceItem() {
        return heldPieceItem;
    }

    /**
     * 삭제 대기 중인 줄 번호, 없으면 빈 목록 반환
     */
    public List<Integer> getClearingRows() {
        return clearingRows;
    }

    public long getScore() {
        return score;
    }

    public GameStatus getStatus() {
        return status;
    }

    public long getDropInterval() {
        return dropInterval;
    }

    public Map<Position, Integer> getGhostPieceCells() {
        return ghostPieceCells;
    }

    public List<int[]> getPendingGarbageRows() {
        return copyRows(pendingGarbageRows);
    }

    private static List<int[]> copyRows(List<int[]> rows) {
        List<int[]> copiedRows = new ArrayList<>();
        for (int[] row : rows) {
            copiedRows.add(row.clone());
        }
        return List.copyOf(copiedRows);
    }

    private int[][] copyCells(int[][] source) {
        int[][] copy = new int[source.length][];

        for (int row = 0; row < source.length; row++) {
            copy[row] = source[row].clone();
        }

        return copy;
    }
}

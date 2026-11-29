package tetris.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class GameSnapshotTest {

    // AI-assisted code start
    @Test
    void preserveCellsWhenExternalArraysChange() {
        int[][] cells = new int[20][10];
        cells[0][0] = PieceType.T.getCellId();

        GameSnapshot snapshot = new GameSnapshot(
                cells,
                List.of(PieceType.I),
                null,
                0L,
                GameStatus.READY,
                1_000L,
                null,
                null,
                List.of(),
                Map.of(),
                List.of()
        );

        cells[0][0] = 0;

        int[][] returnedCells = snapshot.getCells();
        returnedCells[0][0] = 0;

        assertEquals(
                PieceType.T.getCellId(),
                snapshot.getCells()[0][0]
        );
    }

    @Test
    void preserveNextPiecesWhenExternalListChanges() {
        List<PieceType> nextPieces = new ArrayList<>();
        nextPieces.add(PieceType.I);

        GameSnapshot snapshot = new GameSnapshot(
                new int[20][10],
                nextPieces,
                null,
                0L,
                GameStatus.READY,
                1_000L,
                null,
                null,
                List.of(),
                Map.of(),
                List.of()
        );

        nextPieces.clear();

        assertEquals(
                List.of(PieceType.I),
                snapshot.getNextPieces()
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> snapshot.getNextPieces().clear()
        );
    }

    @Test
    void provideEmptyClearingRowsByDefault() {
        GameSnapshot snapshot = new GameSnapshot(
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
                List.of()
        );

        assertEquals(List.of(), snapshot.getClearingRows());
    }

    @Test
    void provideClearingRowsGivenAtCreation() {
        GameSnapshot snapshot = new GameSnapshot(
                new int[20][10],
                List.of(PieceType.I),
                null,
                0L,
                GameStatus.CLEARING,
                1_000L,
                null,
                null,
                List.of(18, 19),
                Map.of(),
                List.of()
        );

        assertEquals(List.of(18, 19), snapshot.getClearingRows());
        assertEquals(GameStatus.CLEARING, snapshot.getStatus());
    }

    @Test
    void preserveClearingRowsWhenExternalListChanges() {
        List<Integer> clearingRows = new ArrayList<>();
        clearingRows.add(19);

        GameSnapshot snapshot = new GameSnapshot(
                new int[20][10],
                List.of(PieceType.I),
                null,
                0L,
                GameStatus.CLEARING,
                1_000L,
                null,
                null,
                clearingRows,
                Map.of(),
                List.of()
        );

        clearingRows.clear();

        assertEquals(List.of(19), snapshot.getClearingRows());
    }

    @Test
    void rejectModificationOfClearingRows() {
        GameSnapshot snapshot = new GameSnapshot(
                new int[20][10],
                List.of(PieceType.I),
                null,
                0L,
                GameStatus.CLEARING,
                1_000L,
                null,
                null,
                List.of(19),
                Map.of(),
                List.of()
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> snapshot.getClearingRows().add(18)
        );
    }

    // AI-assisted code start (redesign) 레벨·지운 줄 수 (화면 LEVEL 칸용)
    @Test
    void treatProgressAsUnknownUntilAdded() {
        // given / when: 진행 정보 없이 만든 스냅샷 (뿌요, P2P 상대 화면 등)
        GameSnapshot snapshot = new GameSnapshot(new int[20][10], List.of(), null, 0L, GameStatus.PLAYING,
                1_000L, null, null, List.of(), Map.of(), List.of());

        // then
        assertEquals(GameSnapshot.UNKNOWN, snapshot.getLevel());
        assertEquals(GameSnapshot.UNKNOWN, snapshot.getClearedLines());
    }

    @Test
    void addProgressWithoutChangingOtherValues() {
        // given
        GameSnapshot snapshot = new GameSnapshot(new int[20][10], List.of(PieceType.T), PieceType.I, 120L,
                GameStatus.PLAYING, 800L, null, null, List.of(), Map.of(), List.of());

        // when
        GameSnapshot withProgress = snapshot.withProgress(3, 18);

        // then
        assertEquals(3, withProgress.getLevel());
        assertEquals(18, withProgress.getClearedLines());
        assertEquals(120L, withProgress.getScore());
        assertEquals(800L, withProgress.getDropInterval());
        assertEquals(List.of(PieceType.T), withProgress.getNextPieces());
        assertEquals(PieceType.I, withProgress.getHeldPiece());
    }
    // AI-assisted code end
}
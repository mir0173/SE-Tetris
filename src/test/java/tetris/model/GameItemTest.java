package tetris.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.BooleanSupplier;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class GameItemTest {

    // AI-assisted code start
    private static final int BOARD_WIDTH = 4;
    private static final int BOARD_HEIGHT = 8;
    private static final int WIDE_BOARD_WIDTH = 10;
    private static final int WIDE_BOARD_HEIGHT = 20;
    private static final int ITEM_SPAWN_LINE_COUNT = 10;
    private static final int TETRIS_LINE_COUNT = 4;
    private static final int VERTICAL_COLUMN = 2;
    private static final int FIRST_COLUMN = 0;
    private static final int SECOND_COLUMN = 1;
    private static final int THIRD_COLUMN = 2;
    private static final int FOURTH_COLUMN = 3;
    private static final int BOTTOM_ROW = BOARD_HEIGHT - 1;
    private static final int WIDE_BOTTOM_ROW = WIDE_BOARD_HEIGHT - 1;
    private static final int DRILL_DROP_INTERVAL = 50;
    private static final int SLOW_DURATION_MILLISECONDS = 20_000;
    private static final int HALF_DURATION_DIVISOR = 2;
    private static final int SPAWN_CENTER_DIVISOR = 2;
    private static final int SPECIAL_I_SOFT_DROP_CELLS = 3;
    private static final int HEAVY_DRILL_STACK_HEIGHT = 3;
    private static final int WIDE_TETRIS_BATCH_COUNT = 2;
    private static final int WIDE_VERTICAL_COLUMN = 0;
    private static final int LINE_CLEAR_SEQUENCE_LENGTH = ITEM_SPAWN_LINE_COUNT + 3;
    private static final int LINE_CLEAR_ITEM_BLOCK_INDEX = ITEM_SPAWN_LINE_COUNT + 1;
    private static final int LINE_CLEAR_FOLLOWING_BLOCK_INDEX = ITEM_SPAWN_LINE_COUNT + 2;
    private static final int SLOW_SEQUENCE_LENGTH = ITEM_SPAWN_LINE_COUNT + 2;
    private static final int EXPECTED_ONE_CLEARED_LINE = 1;
    private static final int EXPECTED_TWO_ATTACK_ROWS = 2;
    private static final int EMBEDDED_ITEM_CELL_INDEX = 0;
    private static final int ONE_ROW_ABOVE = 1;
    private static final int ONE_COLUMN_RIGHT = 1;
    private static final int HEAVY_WEIGHT_TOP_ROW_RIGHT_OFFSET = 2;
    private static final int HEAVY_WEIGHT_TOP_ROW_CELL_COUNT = 2;
    private static final int ONE_TICK = 1;
    private static final int SPECIAL_I_ATTACK_COPIES = 2;
    private static final int SPECIAL_I_TETRIS_ATTACK_ROWS = TETRIS_LINE_COUNT * SPECIAL_I_ATTACK_COPIES;
    private static final int MAX_PENDING_GARBAGE_ROWS = 10;
    private static final int EXISTING_PENDING_GARBAGE_ROWS = 3;
    private static final int HEAVY_WEIGHT_LEFT_COLUMN =
            (WIDE_BOARD_WIDTH - PieceType.HEAVY_WEIGHT.getBoxSize()) / SPAWN_CENTER_DIVISOR;
    private static final int HEAVY_WEIGHT_RIGHT_OUTER_COLUMN =
            HEAVY_WEIGHT_LEFT_COLUMN + PieceType.HEAVY_WEIGHT.getBoxSize();
    private static final long RANDOM_SEED = 0L;

    @Test // L 아이템으로 지운 줄도 대전 공격 줄에 포함되는지 확인하는 테스트
    void recordLineClearItemRowAsAttackRow() {
        // given: L 아이템 블록을 세로로 놓아 L 줄과 꽉 찬 줄을 함께 지울 준비를 한다.
        GameFixture fixture = itemModeGame(ItemType.LINE_CLEAR, PieceType.I);
        Game game = fixture.game();
        game.start();
        hardDropAndClearLines(game, ITEM_SPAWN_LINE_COUNT);
        hardDropAndFinishClearing(game);
        game.handleCommand(GameCommand.ROTATE_CLOCKWISE);

        GameSnapshot rotated = game.createSnapshot();
        Position itemAtSpawn = findItemPosition(rotated, ItemType.LINE_CLEAR);
        Position itemLandingPosition = findItemPositionInCells(
                rotated.getGhostPieceCells(), ItemType.LINE_CLEAR);
        int filledColumn = itemLandingPosition.column();
        int fullRow = findGhostRowDifferentFrom(rotated, itemAtSpawn.row(), itemLandingPosition.row());
        for (int column = 0; column < BOARD_WIDTH; column++) {
            if (column != filledColumn) {
                fixture.board().lock(spawnSingleCellAt(BOARD_WIDTH, fullRow, column));
            }
        }
        game.takeAttackRows();

        // when: L 줄과 꽉 찬 줄을 하드 드롭으로 함께 지운다.
        hardDropAndFinishClearing(game);

        // then: 두 줄 모두 공격 줄로 기록된다.
        assertEquals(EXPECTED_TWO_ATTACK_ROWS, game.takeAttackRows().size());
        // 위의 모든 assert를 통과했을 시 아래 출력
        System.out.println("[REQ3-공격] L 줄 포함 2줄 삭제 → 공격 2줄 PASS");
    }

    @Test // 아이템이 든 줄도 공격 줄에는 회색 칸만 전달되는지 확인하는 테스트
    void keepItemCodesOutOfAttackRows() {
        // given: L 줄과 별도 꽉 찬 줄을 준비하고, 꽉 찬 줄에는 B 아이템 칸을 둔다.
        GameFixture fixture = itemModeGame(ItemType.LINE_CLEAR, PieceType.I);
        Game game = fixture.game();
        game.start();
        hardDropAndClearLines(game, ITEM_SPAWN_LINE_COUNT);
        hardDropAndFinishClearing(game);
        game.handleCommand(GameCommand.ROTATE_CLOCKWISE);

        GameSnapshot rotated = game.createSnapshot();
        Position itemAtSpawn = findItemPosition(rotated, ItemType.LINE_CLEAR);
        Position itemLandingPosition = findItemPositionInCells(
                rotated.getGhostPieceCells(), ItemType.LINE_CLEAR);
        int filledColumn = itemLandingPosition.column();
        int fullRow = findGhostRowDifferentFrom(rotated, itemAtSpawn.row(), itemLandingPosition.row());
        int itemColumn = filledColumn == FIRST_COLUMN ? SECOND_COLUMN : FIRST_COLUMN;
        fixture.board().lock(spawnSingleCellItemAt(
                new Item(ItemType.BLOCK_GENERATE, EMBEDDED_ITEM_CELL_INDEX),
                BOARD_WIDTH, fullRow, itemColumn));
        for (int column = 0; column < BOARD_WIDTH; column++) {
            if (column != filledColumn && column != itemColumn) {
                fixture.board().lock(spawnSingleCellAt(BOARD_WIDTH, fullRow, column));
            }
        }
        game.takeAttackRows();

        // when: L 줄과 B 아이템이 있는 꽉 찬 줄을 함께 지운다.
        hardDropAndFinishClearing(game);
        List<int[]> attackRows = game.takeAttackRows();

        // then: 공격 행의 모든 칸은 빈 칸 또는 회색 칸이고 아이템 코드는 없다.
        assertEquals(EXPECTED_TWO_ATTACK_ROWS, attackRows.size());
        for (int[] row : attackRows) {
            for (int cell : row) {
                assertTrue(cell == Board.EMPTY_CELL || cell == Board.GARBAGE_CELL);
                assertEquals(Board.NO_ITEM_CODE, Board.extractItemCode(cell));
            }
        }
        // 위의 모든 assert를 통과했을 시 아래 출력
        System.out.println("[REQ3-공격] 아이템이 있는 줄도 공격 줄에는 회색 칸만 전달 PASS");
    }

    @Test // S 아이템을 다시 부수면 속도 저하 시간이 20초로 재시작되는지 확인하는 테스트
    void restartSlowDurationWhenSlowIsDestroyedAgain() {
        // given: 첫 S는 떨어지는 블록으로 준비하고, 한 줄 위에 두 번째 S를 둔다.
        GameFixture fixture = itemModeGameWithSlowSequence(ItemType.SLOW);
        Game game = fixture.game();
        game.start();
        hardDropAndClearLines(game, ITEM_SPAWN_LINE_COUNT);
        game.handleCommand(GameCommand.HOLD);
        fixture.board().lock(spawnSingleCellItemAt(
                new Item(ItemType.SLOW, Item.NOT_EMBEDDED),
                BOARD_WIDTH, BOTTOM_ROW - ONE_ROW_ABOVE, THIRD_COLUMN));
        for (int column = 0; column < BOARD_WIDTH; column++) {
            if (column != SECOND_COLUMN) {
                fixture.board().lock(spawnSingleCellAt(BOARD_WIDTH, BOTTOM_ROW, column));
            }
        }
        long normalInterval = game.createSnapshot().getDropInterval();

        // when: 첫 S를 줄 삭제로 부수고, 절반쯤 지난 뒤 두 번째 S도 부순다.
        hardDropAndFinishClearing(game);
        long slowedInterval = game.createSnapshot().getDropInterval();
        int expirationTicks = (SLOW_DURATION_MILLISECONDS + (int) slowedInterval - ONE_TICK)
                / (int) slowedInterval;
        repeatTick(game, expirationTicks / HALF_DURATION_DIVISOR);
        fixture.board().lock(spawnSingleCellAt(BOARD_WIDTH, BOTTOM_ROW, FIRST_COLUMN));
        fixture.board().lock(spawnSingleCellAt(BOARD_WIDTH, BOTTOM_ROW, FOURTH_COLUMN));
        hardDropAndFinishClearing(game);

        // then: 첫 발동 시각부터 만료됐을 시점에도 2배 간격을 유지하고, 새 20초가 지나면 복구된다.
        assertEquals(normalInterval * 2, slowedInterval);
        assertEquals(slowedInterval, game.createSnapshot().getDropInterval());
        repeatTick(game, expirationTicks - ONE_TICK);
        assertEquals(slowedInterval, game.createSnapshot().getDropInterval());
        tickAndFinishClearing(game);
        assertEquals(normalInterval, game.createSnapshot().getDropInterval());
        // 위의 모든 assert를 통과했을 시 아래 출력
        System.out.println("[REQ2-아이템] 속도 저하 재발동 시 20초 재시작 PASS");
    }

    @Test // 홀드에서 특수 I를 꺼낼 때, 직전 블록이 얻은 점수는 2배 대상에 들어가지 않는지 확인하는 테스트
    void excludeOtherPieceScoreWhenSpecialIIsSwappedInFromHold() {
        // given: 10줄을 지워 일반 I가 현재 블록이고 특수 I가 미리보기에 있는 게임을 만든다.
        GameFixture fixtureA = itemModeGame(ItemType.SPECIAL_I, PieceType.I);
        GameFixture fixtureB = itemModeGame(ItemType.SPECIAL_I, PieceType.I);
        Game gameA = fixtureA.game();
        Game gameB = fixtureB.game();
        gameA.start();
        gameB.start();
        hardDropAndClearLines(gameA, ITEM_SPAWN_LINE_COUNT);
        hardDropAndClearLines(gameB, ITEM_SPAWN_LINE_COUNT);
        assertEquals(List.of(PieceType.SPECIAL_I), gameA.createSnapshot().getNextPieces());

        // when: 일반 I를 고정하고, 특수 I를 홀드한 뒤 다음 일반 I를 고정한다.
        hardDropAndFinishClearing(gameA);
        hardDropAndFinishClearing(gameB);
        gameA.handleCommand(GameCommand.HOLD);
        gameB.handleCommand(GameCommand.HOLD);
        hardDropAndFinishClearing(gameA);
        hardDropAndFinishClearing(gameB);
        long level = gameA.createSnapshot().getLevel();

        // A만 다음 일반 I를 소프트 드롭한 뒤, 두 게임 모두 홀드한 특수 I로 테트리스를 만든다.
        for (int index = 0; index < SPECIAL_I_SOFT_DROP_CELLS; index++) {
            gameA.handleCommand(GameCommand.SOFT_DROP);
        }
        gameA.handleCommand(GameCommand.HOLD);
        gameB.handleCommand(GameCommand.HOLD);
        prepareVerticalTetris(fixtureA.board(), VERTICAL_COLUMN);
        prepareVerticalTetris(fixtureB.board(), VERTICAL_COLUMN);
        gameA.handleCommand(GameCommand.ROTATE_CLOCKWISE);
        gameB.handleCommand(GameCommand.ROTATE_CLOCKWISE);
        hardDropAndFinishClearing(gameA);
        hardDropAndFinishClearing(gameB);

        // then: 직전 일반 I의 점수는 2배 대상에서 빠져 레벨당 한 번만 차이에 반영된다.
        long scoreDifference = gameA.createSnapshot().getScore() - gameB.createSnapshot().getScore();
        assertEquals(SPECIAL_I_SOFT_DROP_CELLS * level, scoreDifference);
        // 위의 모든 assert를 통과했을 시 아래 출력
        System.out.println("[REQ2-아이템] 홀드로 꺼낸 특수 I는 직전 블록 점수를 2배하지 않음 PASS");
    }

    @Test // 특수 I로 4줄을 지우면 공격 줄이 같은 모양으로 두 번(8줄) 기록되는지 확인하는 테스트
    void sendSpecialITetrisAttackRowsTwice() {
        // given: 특수 I가 현재 블록이고 세로 4줄이 준비된 게임에서 이전 공격 줄을 비운다.
        Game game = prepareTetrisAfterTenLines(GameMode.ITEM, ItemType.SPECIAL_I).game();
        assertTrue(hasItemCode(game.createSnapshot(), ItemType.SPECIAL_I));
        game.takeAttackRows();

        // when: 특수 I를 세워 4줄을 한 번에 지운다.
        game.handleCommand(GameCommand.ROTATE_CLOCKWISE);
        hardDropAndFinishClearing(game);
        List<int[]> attackRows = game.takeAttackRows();

        // then: 지운 4줄이 한 번 더 붙어 8줄이 되고, 모든 줄은 특수 I 칸만 비고 나머지는 회색이다.
        assertEquals(SPECIAL_I_TETRIS_ATTACK_ROWS, attackRows.size());
        for (int[] row : attackRows) {
            for (int column = 0; column < BOARD_WIDTH; column++) {
                int expected = column == VERTICAL_COLUMN ? Board.EMPTY_CELL : Board.GARBAGE_CELL;
                assertEquals(expected, row[column]);
            }
        }
        // 위의 모든 assert를 통과했을 시 아래 출력
        System.out.println("[REQ3-공격] 특수 I 4줄 삭제 → 공격 8줄 PASS");
    }

    @Test // 특수 I 테트리스는 이번에 지운 줄만 두 배로 하고, 일반 I 테트리스는 그대로 4줄인지 확인하는 테스트
    void doubleOnlyRowsFromSpecialITetris() {
        // given: 같은 순서로 10줄을 지운 아이템 모드(특수 I)와 일반 모드(일반 I) 게임. 이전 공격 줄은 비우지 않는다.
        Game specialGame = prepareTetrisAfterTenLines(GameMode.ITEM, ItemType.SPECIAL_I).game();
        Game normalGame = prepareTetrisAfterTenLines(GameMode.NORMAL, null).game();

        // when: 두 게임 모두 세로 I로 4줄을 지운다.
        specialGame.handleCommand(GameCommand.ROTATE_CLOCKWISE);
        normalGame.handleCommand(GameCommand.ROTATE_CLOCKWISE);
        hardDropAndFinishClearing(specialGame);
        hardDropAndFinishClearing(normalGame);
        List<int[]> specialRows = specialGame.takeAttackRows();
        List<int[]> normalRows = normalGame.takeAttackRows();

        // then: 앞서 쌓인 줄은 같고, 특수 I만 이번 4줄을 한 번 더 기록해 정확히 4줄 많다.
        assertEquals(TETRIS_LINE_COUNT, specialRows.size() - normalRows.size());
        // 위의 모든 assert를 통과했을 시 아래 출력
        System.out.println("[REQ3-공격] 특수 I는 이번 4줄만 두 배, 일반 I 테트리스는 4줄 PASS");
    }

    @Test // 특수 I로 4줄보다 적게 지우면 공격 줄을 두 배로 하지 않는지 확인하는 테스트
    void keepAttackRowsForSpecialIUnderFourLines() {
        // given: 특수 I가 현재 블록이고 바닥 줄 하나만 거의 찬 게임에서 이전 공격 줄을 비운다.
        GameFixture fixture = prepareItemAfterTenLines(ItemType.SPECIAL_I);
        Game game = fixture.game();
        prepareFullBottomRowExcept(fixture.board(), SECOND_COLUMN);
        game.takeAttackRows();

        // when: 특수 I를 가로로 떨어뜨려 1줄을 지운다.
        hardDropAndFinishClearing(game);

        // then: 지운 줄 수만큼만 기록된다.
        assertEquals(EXPECTED_ONE_CLEARED_LINE, game.getLastClearedLines());
        assertEquals(EXPECTED_ONE_CLEARED_LINE, game.takeAttackRows().size());
        // 위의 모든 assert를 통과했을 시 아래 출력
        System.out.println("[REQ3-공격] 특수 I 4줄 미만 삭제 → 공격 그대로 PASS");
    }

    @Test // 특수 I의 공격 8줄도 받는 쪽 대기 10줄 제한을 그대로 따르는지 확인하는 테스트
    void capSpecialITetrisAttackAtTenPendingRows() {
        // given: 공격 줄 3줄이 이미 대기 중인 받는 쪽 게임과, 특수 I 테트리스로 만든 공격 8줄
        Game receiver = normalModeGame(PieceType.I).game();
        receiver.start();
        Game sender = prepareTetrisAfterTenLines(GameMode.ITEM, ItemType.SPECIAL_I).game();
        sender.takeAttackRows();
        sender.handleCommand(GameCommand.ROTATE_CLOCKWISE);
        hardDropAndFinishClearing(sender);
        List<int[]> attackRows = sender.takeAttackRows();
        receiver.receiveGarbageRows(attackRows.subList(0, EXISTING_PENDING_GARBAGE_ROWS));

        // when: 받는 쪽이 특수 I 공격 8줄을 받는다.
        receiver.receiveGarbageRows(attackRows);

        // then: 3 + 8 = 11줄이 아니라 최대 10줄만 대기한다.
        assertEquals(SPECIAL_I_TETRIS_ATTACK_ROWS, attackRows.size());
        assertEquals(MAX_PENDING_GARBAGE_ROWS, receiver.getPendingGarbageRowCount());
        // 위의 모든 assert를 통과했을 시 아래 출력
        System.out.println("[REQ3-공격] 특수 I 공격 8줄도 대기 10줄 제한 적용 PASS");
    }

    @Test // L 아이템으로 지운 줄도 다음 아이템 생성 카운터에 포함되는지 확인하는 테스트
    void countLineClearItemRowTowardNextItem() {
        // given: L 아이템을 I에 붙이고, 이후에는 일반 한 칸 블록을 생성하는 게임을 준비한다.
        GameFixture fixture = itemModeGameWithLineClearSequence(ItemType.LINE_CLEAR);
        Game game = fixture.game();
        game.start();
        hardDropAndClearLines(game, ITEM_SPAWN_LINE_COUNT);
        game.handleCommand(GameCommand.HOLD);
        game.handleCommand(GameCommand.ROTATE_CLOCKWISE);

        // when: L 줄 하나와 일반 블록으로 9줄을 차례로 지운다.
        hardDropAndFinishClearing(game);
        assertEquals(EXPECTED_ONE_CLEARED_LINE, game.getLastClearedLines());
        for (int index = 0;
                index < ITEM_SPAWN_LINE_COUNT - EXPECTED_ONE_CLEARED_LINE; index++) {
            int clearColumn = findCompletelyEmptyColumn(fixture.board());
            for (int column = 0; column < BOARD_WIDTH; column++) {
                if (column != clearColumn && fixture.board().isEmpty(BOTTOM_ROW, column)) {
                    fixture.board().lock(spawnSingleCellAt(BOARD_WIDTH, BOTTOM_ROW, column));
                }
            }
            moveGhostPieceToColumn(game, clearColumn);
            hardDropAndFinishClearing(game);
        }

        // then: L 줄 하나와 일반 줄 아홉 개로 10줄이 되어 다음 아이템이 예약된다.
        assertTrue(game.createSnapshot().getNextPieceItem() != null);
        // 위의 모든 assert를 통과했을 시 아래 출력
        System.out.println("[REQ2-아이템] L로 지운 줄도 아이템 카운터에 포함 PASS");
    }

    @Test // 무게추가 부순 칸은 다음 아이템 생성 줄 수에 포함되지 않는지 확인하는 테스트
    void doNotCountHeavyWeightDestroyedCellsTowardNextItem() {
        // given: 너비 10, 높이 20 보드에서 10줄을 지우고 무게추가 뚫을 칸을 쌓는다.
        GameFixture fixture = itemModeGameOnBoard(
                WIDE_BOARD_WIDTH, WIDE_BOARD_HEIGHT, ItemType.HEAVY_WEIGHT, PieceType.I);
        Game game = fixture.game();
        game.start();
        clearWideBoardLinesWithVerticalI(fixture.board(), game, TETRIS_LINE_COUNT);
        clearWideBoardLinesWithVerticalI(fixture.board(), game, TETRIS_LINE_COUNT);
        clearWideBoardLinesWithVerticalI(
                fixture.board(), game, ITEM_SPAWN_LINE_COUNT - WIDE_TETRIS_BATCH_COUNT * TETRIS_LINE_COUNT);
        long clearedBeforeDrill = game.createSnapshot().getClearedLines();
        game.handleCommand(GameCommand.HOLD);
        for (int row = WIDE_BOTTOM_ROW - HEAVY_DRILL_STACK_HEIGHT + ONE_ROW_ABOVE;
                row <= WIDE_BOTTOM_ROW; row++) {
            fixture.board().lock(spawnSingleCellAt(
                    WIDE_BOARD_WIDTH, row, WIDE_VERTICAL_COLUMN + TETRIS_LINE_COUNT));
        }
        long normalInterval = game.createSnapshot().getDropInterval();

        // when: 무게추가 칸을 부수며 바닥까지 내려가고, 일반 I로 9줄 뒤 1줄을 더 지운다.
        hardDropAndFinishClearing(game);
        assertEquals(DRILL_DROP_INTERVAL, game.createSnapshot().getDropInterval());
        for (int tick = 0; tick < WIDE_BOARD_HEIGHT
                && game.createSnapshot().getDropInterval() == DRILL_DROP_INTERVAL; tick++) {
            tickAndFinishClearing(game);
        }
        long clearedAfterDrill = game.createSnapshot().getClearedLines();
        assertEquals(normalInterval, game.createSnapshot().getDropInterval());
        clearWideBoardLinesWithVerticalI(
                fixture.board(), game, TETRIS_LINE_COUNT, WIDE_VERTICAL_COLUMN + ONE_COLUMN_RIGHT);
        clearWideBoardLinesWithVerticalI(
                fixture.board(), game, TETRIS_LINE_COUNT, WIDE_VERTICAL_COLUMN + ONE_COLUMN_RIGHT);
        clearWideBoardLinesWithVerticalI(
                fixture.board(), game, EXPECTED_ONE_CLEARED_LINE, WIDE_VERTICAL_COLUMN + ONE_COLUMN_RIGHT);

        // then: 드릴은 줄 수를 늘리지 않고, 아홉 줄에서는 예약되지 않다가 열 번째 줄에서 예약된다.
        assertEquals(clearedBeforeDrill, clearedAfterDrill);
        assertTrue(game.createSnapshot().getNextPieceItem() == null);
        clearWideBoardLinesWithVerticalI(
                fixture.board(), game, EXPECTED_ONE_CLEARED_LINE, WIDE_VERTICAL_COLUMN + ONE_COLUMN_RIGHT);
        assertTrue(game.createSnapshot().getNextPieceItem() != null);
        // 위의 모든 assert를 통과했을 시 아래 출력
        System.out.println("[REQ2-아이템] 무게추가 부순 칸은 아이템 카운터 제외 PASS");
    }

    @Test // 아이템과 특수 블록 예약이 겹칠 때 아이템이 먼저 미리보기에 나오는지 확인하는 테스트
    void showItemBeforeSpecialBlockWhenBothAreReserved() {
        // given: 9줄을 지우고, B 아이템 칸을 포함해 바닥 줄을 가득 채운다.
        GameFixture fixture = itemModeGame(ItemType.SLOW, PieceType.I);
        Game game = fixture.game();
        game.start();
        hardDropAndClearLines(game, ITEM_SPAWN_LINE_COUNT - EXPECTED_ONE_CLEARED_LINE);
        fixture.board().lock(spawnSingleCellItemAt(
                new Item(ItemType.BLOCK_GENERATE, EMBEDDED_ITEM_CELL_INDEX),
                BOARD_WIDTH, BOTTOM_ROW, FIRST_COLUMN));
        for (int column = SECOND_COLUMN; column < BOARD_WIDTH; column++) {
            fixture.board().lock(spawnSingleCellAt(BOARD_WIDTH, BOTTOM_ROW, column));
        }

        // when: 현재 블록으로 10줄을 넘기는 줄 삭제를 한 뒤 블록을 하나 더 고정한다.
        hardDropAndFinishClearing(game);

        // then: 아이템 블록이 먼저 미리보기에 나오고, 다음 고정 뒤 특수 블록이 나온다.
        assertEquals(List.of(PieceType.SLOW), game.createSnapshot().getNextPieces());
        hardDropAndFinishClearing(game);
        assertEquals(List.of(PieceType.SPECIAL_BLOCK), game.createSnapshot().getNextPieces());
        // 위의 모든 assert를 통과했을 시 아래 출력
        System.out.println("[REQ2-아이템] 아이템과 특수 블록 예약이 겹치면 아이템 먼저 PASS");
    }

    @Test // 아이템 블록을 홀드해도 아이템 종류와 칸 번호가 유지되는지 확인하는 테스트
    void keepItemWhenItemPieceIsHeld() {
        // given: B 아이템을 I 블록에 붙여 현재 블록으로 스폰한다.
        GameFixture fixture = itemModeGame(ItemType.BLOCK_GENERATE, PieceType.I);
        Game game = fixture.game();
        game.start();
        hardDropAndClearLines(game, ITEM_SPAWN_LINE_COUNT);
        hardDropAndFinishClearing(game);
        GameSnapshot beforeHold = game.createSnapshot();
        Position itemPosition = findItemPosition(beforeHold, ItemType.BLOCK_GENERATE);
        int itemCellIndex = Piece.spawn(PieceType.I, BOARD_WIDTH)
                .getAbsolutePositions().indexOf(itemPosition);
        Item expectedItem = new Item(ItemType.BLOCK_GENERATE, itemCellIndex);

        // when: 아이템 블록을 홀드하고, 다음 블록을 고정한 뒤 홀드된 블록을 다시 꺼낸다.
        game.handleCommand(GameCommand.HOLD);
        GameSnapshot held = game.createSnapshot();
        hardDropAndFinishClearing(game);
        game.handleCommand(GameCommand.HOLD);

        // then: 홀드 정보가 블록 종류와 아이템 종류·칸 번호를 보존하고, 꺼낸 블록에도 B가 있다.
        assertEquals(PieceType.I, held.getHeldPiece());
        assertEquals(expectedItem, held.getHeldPieceItem());
        assertTrue(hasItemCode(game.createSnapshot(), ItemType.BLOCK_GENERATE));
        // 위의 모든 assert를 통과했을 시 아래 출력
        System.out.println("[REQ2-아이템] 아이템 블록 홀드 시 아이템 유지 PASS");
    }

    @Test // 무게추가 뚫다가 부순 S 아이템의 속도 저하 효과가 발동하는지 확인하는 테스트
    void triggerDestroyedItemEffectWhenHeavyWeightDrillsThroughIt() {
        // given: 무게추를 스폰하고 그 아래쪽 이동 경로에 S 아이템 칸을 둔다.
        GameFixture fixture = itemModeGame(ItemType.HEAVY_WEIGHT, PieceType.I);
        Game game = fixture.game();
        game.start();
        hardDropAndClearLines(game, ITEM_SPAWN_LINE_COUNT);
        game.handleCommand(GameCommand.HOLD);
        long normalInterval = game.createSnapshot().getDropInterval();
        fixture.board().lock(spawnSingleCellItemAt(
                new Item(ItemType.SLOW, Item.NOT_EMBEDDED),
                BOARD_WIDTH, BOTTOM_ROW, FIRST_COLUMN));

        // when: 무게추를 하드 드롭하고 S를 부수며 바닥까지 뚫는다.
        hardDropAndFinishClearing(game);
        for (int tick = 0; tick < BOARD_HEIGHT
                && game.createSnapshot().getDropInterval() == DRILL_DROP_INTERVAL; tick++) {
            tickAndFinishClearing(game);
        }

        // then: 무게추가 끝나 다음 블록이 나온 뒤 낙하 간격이 원래의 두 배다.
        assertEquals(normalInterval * 2, game.createSnapshot().getDropInterval());
        // 위의 모든 assert를 통과했을 시 아래 출력
        System.out.println("[REQ2-아이템] 무게추가 부순 S 칸 효과 발동 PASS");
    }

    @Test
    void spawnItemAfterTenthClearedLineInItemMode() {
        GameFixture fixture = itemModeGame(ItemType.SLOW, PieceType.I);
        Game game = fixture.game();
        game.start();

        hardDropAndClearLines(game, ITEM_SPAWN_LINE_COUNT);

        GameSnapshot snapshot = game.createSnapshot();
        assertEquals(List.of(PieceType.SLOW), snapshot.getNextPieces());
    }

    @Test
    void doNotSpawnItemAfterTenthClearedLineInNormalMode() {
        GameFixture fixture = normalModeGame(PieceType.I);
        Game game = fixture.game();
        game.start();

        hardDropAndClearLines(game, ITEM_SPAWN_LINE_COUNT);

        GameSnapshot snapshot = game.createSnapshot();
        assertEquals(List.of(PieceType.I), snapshot.getNextPieces());
        assertFalse(hasAnyItemCode(snapshot));
    }

    @Test
    void carryExcessClearedLinesTowardNextItem() {
        GameFixture fixture = itemModeGame(ItemType.SLOW, PieceType.I);
        Game game = fixture.game();
        game.start();
        hardDropAndClearLines(game, ITEM_SPAWN_LINE_COUNT - 1);

        prepareVerticalTetris(fixture.board(), VERTICAL_COLUMN);
        game.handleCommand(GameCommand.ROTATE_CLOCKWISE);
        hardDropAndFinishClearing(game);
        assertEquals(List.of(PieceType.SLOW), game.createSnapshot().getNextPieces());

        hardDropAndFinishClearing(game);
        hardDropAndClearLines(game, 6);
        assertEquals(List.of(PieceType.I), game.createSnapshot().getNextPieces());

        hardDropAndFinishClearing(game);
        assertEquals(List.of(PieceType.SLOW), game.createSnapshot().getNextPieces());
    }

    @Test
    void clearLineContainingLineClearItemImmediately() {
        GameFixture fixture = itemModeGame(ItemType.LINE_CLEAR, PieceType.I);
        Game game = fixture.game();
        game.start();
        hardDropAndClearLines(game, ITEM_SPAWN_LINE_COUNT);
        hardDropAndFinishClearing(game);
        game.handleCommand(GameCommand.ROTATE_CLOCKWISE);

        GameSnapshot before = game.createSnapshot();
        Position itemPosition = findItemPosition(before, ItemType.LINE_CLEAR);
        assertTrue(itemPosition.row() > 0);
        assertTrue(countNonEmptyCells(before, itemPosition.row()) < BOARD_WIDTH);
        int markerColumn = findEmptyColumn(before, itemPosition.row() - 1);
        fixture.board().lock(new Piece(PieceType.SLOW, 0, itemPosition.row() - 1, markerColumn));
        hardDropAndFinishClearing(game);

        assertEquals(1, game.getLastClearedLines());
        assertFalse(hasItemCode(game.createSnapshot(), ItemType.LINE_CLEAR));
        assertEquals(PieceType.SLOW.getCellId(), game.createSnapshot().getCells()[itemPosition.row()][markerColumn]);
    }

    @Test
    void drillWithHeavyWeightItemAndIgnoreInputUntilFloor() {
        GameFixture fixture = itemModeGame(ItemType.HEAVY_WEIGHT, PieceType.I);
        Game game = fixture.game();
        game.start();
        hardDropAndClearLines(game, ITEM_SPAWN_LINE_COUNT);
        hardDropAndFinishClearing(game);

        Position itemPosition = findItemPosition(game.createSnapshot(), ItemType.HEAVY_WEIGHT);
        for (int row = BOTTOM_ROW - 2; row <= BOTTOM_ROW; row++) {
            fixture.board().lock(new Piece(PieceType.SLOW, 0, row, itemPosition.column()));
        }
        long normalInterval = game.createSnapshot().getDropInterval();
        hardDropAndFinishClearing(game);
        assertEquals(DRILL_DROP_INTERVAL, game.createSnapshot().getDropInterval());
        long scoreDuringDrill = game.createSnapshot().getScore();
        int[][] beforeInput = game.createSnapshot().getCells();
        game.handleCommand(GameCommand.MOVE_LEFT);
        assertCellsEqual(beforeInput, game.createSnapshot().getCells());

        int previousMarkerCount = countCellId(game.createSnapshot(), PieceType.SLOW.getCellId());
        for (int tick = 0; tick < BOARD_HEIGHT; tick++) {
            game.tick();
            if (game.createSnapshot().getDropInterval() != DRILL_DROP_INTERVAL) {
                break;
            }
            assertEquals(scoreDuringDrill, game.createSnapshot().getScore());
            int markerCount = countCellId(game.createSnapshot(), PieceType.SLOW.getCellId());
            assertTrue(markerCount < previousMarkerCount);
            previousMarkerCount = markerCount;
        }

        assertEquals(normalInterval, game.createSnapshot().getDropInterval());
        assertTrue(game.getLockedPieceCount() > ITEM_SPAWN_LINE_COUNT);
    }

    @Test // 무게추가 자기 너비 안의 블록만 부수고 바닥에 고정되는지 확인하는 테스트
    void drillOnlyInsideHeavyWeightWidthAndStayAtBottom() {
        // given: 너비 10, 높이 20 보드에서 10줄을 지워 무게추를 준비한다.
        GameFixture fixture = itemModeGameOnBoard(
                WIDE_BOARD_WIDTH, WIDE_BOARD_HEIGHT, ItemType.HEAVY_WEIGHT, PieceType.I);
        Game game = fixture.game();
        game.start();
        clearWideBoardLinesWithVerticalI(fixture.board(), game, TETRIS_LINE_COUNT);
        clearWideBoardLinesWithVerticalI(fixture.board(), game, TETRIS_LINE_COUNT);
        clearWideBoardLinesWithVerticalI(
                fixture.board(), game, ITEM_SPAWN_LINE_COUNT - WIDE_TETRIS_BATCH_COUNT * TETRIS_LINE_COUNT);
        game.handleCommand(GameCommand.HOLD);

        int firstStackRow = WIDE_BOTTOM_ROW - HEAVY_DRILL_STACK_HEIGHT + ONE_ROW_ABOVE;
        int heavyWeightWidth = PieceType.HEAVY_WEIGHT.getBoxSize();
        for (int row = firstStackRow; row <= WIDE_BOTTOM_ROW; row++) {
            for (int column = HEAVY_WEIGHT_LEFT_COLUMN;
                    column < HEAVY_WEIGHT_LEFT_COLUMN + heavyWeightWidth; column++) {
                fixture.board().lock(spawnSingleCellAt(WIDE_BOARD_WIDTH, row, column));
            }
            fixture.board().lock(spawnSingleCellAt(
                    WIDE_BOARD_WIDTH, row, HEAVY_WEIGHT_LEFT_COLUMN - ONE_COLUMN_RIGHT));
            fixture.board().lock(spawnSingleCellAt(
                    WIDE_BOARD_WIDTH, row, HEAVY_WEIGHT_RIGHT_OUTER_COLUMN));
        }
        long normalInterval = game.createSnapshot().getDropInterval();

        // when: 무게추를 하드 드롭하고 드릴이 끝날 때까지 틱한다.
        hardDropAndFinishClearing(game);
        assertEquals(DRILL_DROP_INTERVAL, game.createSnapshot().getDropInterval());
        for (int tick = 0; tick < WIDE_BOARD_HEIGHT
                && game.createSnapshot().getDropInterval() == DRILL_DROP_INTERVAL; tick++) {
            tickAndFinishClearing(game);
        }

        // then: 드릴 경로 안의 표식은 사라지고 바깥 표식은 남으며 무게추 모양으로 바닥에 고정된다.
        assertEquals(normalInterval, game.createSnapshot().getDropInterval());
        int[][] cells = game.createSnapshot().getCells();
        for (int row = firstStackRow; row <= WIDE_BOTTOM_ROW; row++) {
            for (int column = HEAVY_WEIGHT_LEFT_COLUMN;
                    column < HEAVY_WEIGHT_LEFT_COLUMN + heavyWeightWidth; column++) {
                assertFalse(Board.extractCellId(cells[row][column]) == PieceType.SLOW.getCellId());
            }
            assertEquals(
                    PieceType.SLOW.getCellId(),
                    Board.extractCellId(cells[row][HEAVY_WEIGHT_LEFT_COLUMN - ONE_COLUMN_RIGHT]));
            assertEquals(
                    PieceType.SLOW.getCellId(),
                    Board.extractCellId(cells[row][HEAVY_WEIGHT_RIGHT_OUTER_COLUMN]));
        }
        int heavyWeightCellId = PieceType.HEAVY_WEIGHT.getCellId();
        assertEquals(heavyWeightCellId, Board.extractCellId(
                cells[WIDE_BOTTOM_ROW - ONE_ROW_ABOVE][HEAVY_WEIGHT_LEFT_COLUMN + ONE_COLUMN_RIGHT]));
        assertEquals(heavyWeightCellId, Board.extractCellId(
                cells[WIDE_BOTTOM_ROW - ONE_ROW_ABOVE][HEAVY_WEIGHT_LEFT_COLUMN
                        + HEAVY_WEIGHT_TOP_ROW_RIGHT_OFFSET]));
        for (int column = HEAVY_WEIGHT_LEFT_COLUMN;
                column < HEAVY_WEIGHT_LEFT_COLUMN + heavyWeightWidth; column++) {
            assertEquals(heavyWeightCellId, Board.extractCellId(cells[WIDE_BOTTOM_ROW][column]));
        }
        assertEquals(
                heavyWeightWidth + HEAVY_WEIGHT_TOP_ROW_CELL_COUNT,
                countCellId(game.createSnapshot(), heavyWeightCellId));
        // 위의 모든 assert를 통과했을 시 아래 출력
        System.out.println("[REQ2-아이템] 무게추는 4칸 너비 안만 부수고 바닥에 남음 PASS");
    }

    @ParameterizedTest
    @EnumSource(value = ItemType.class, names = {"LINE_CLEAR", "HEAVY_WEIGHT"})
    void keepImmediateLandingEffectsWithoutStartingLockDelay(ItemType item) {
        Game game = prepareItemAfterTenLines(item).game();
        if (item == ItemType.LINE_CLEAR) {
            game.handleCommand(GameCommand.ROTATE_CLOCKWISE);
        }
        BooleanSupplier landed = item == ItemType.LINE_CLEAR
                ? () -> game.getStatus() == GameStatus.CLEARING
                : () -> game.createSnapshot().getDropInterval() == DRILL_DROP_INTERVAL;
        for (int tick = 0; tick < BOARD_HEIGHT && !landed.getAsBoolean(); tick++) {
            game.tick();
            assertEquals(0, game.getPendingLockDelayId());
        }
        assertTrue(landed.getAsBoolean());
        System.out.printf("[락 지연 아이템] %s 기본 착지 효과 유지 PASS%n", item);
    }

    @Test
    void doubleSpecialITetrisScoreIncreaseOnlyForThatPiece() {
        GameFixture specialFixture = prepareTetrisAfterTenLines(GameMode.ITEM, ItemType.SPECIAL_I);
        GameFixture normalFixture = prepareTetrisAfterTenLines(GameMode.NORMAL, null);
        Game specialGame = specialFixture.game();
        Game normalGame = normalFixture.game();

        long specialBefore = specialGame.createSnapshot().getScore();
        long normalBefore = normalGame.createSnapshot().getScore();
        assertTrue(hasItemCode(specialGame.createSnapshot(), ItemType.SPECIAL_I));
        specialGame.handleCommand(GameCommand.ROTATE_CLOCKWISE);
        normalGame.handleCommand(GameCommand.ROTATE_CLOCKWISE);
        hardDropAndFinishClearing(specialGame);
        hardDropAndFinishClearing(normalGame);

        long specialIncrease = specialGame.createSnapshot().getScore() - specialBefore;
        long normalIncrease = normalGame.createSnapshot().getScore() - normalBefore;
        assertEquals(normalIncrease * 2, specialIncrease);

        GameSnapshot nextSpecial = specialGame.createSnapshot();
        assertFalse(hasItemCode(nextSpecial, ItemType.SPECIAL_I));
    }

    @Test
    void doNotDoubleSpecialIScoreForFewerThanFourLines() {
        GameFixture specialFixture = prepareItemAfterTenLines(ItemType.SPECIAL_I);
        GameFixture normalFixture = prepareItemAfterTenLines(null);
        Game specialGame = specialFixture.game();
        Game normalGame = normalFixture.game();
        prepareFullBottomRowExcept(specialFixture.board(), 1);
        prepareFullBottomRowExcept(normalFixture.board(), 1);

        long specialBefore = specialGame.createSnapshot().getScore();
        long normalBefore = normalGame.createSnapshot().getScore();
        hardDropAndFinishClearing(specialGame);
        hardDropAndFinishClearing(normalGame);

        long specialIncrease = specialGame.createSnapshot().getScore() - specialBefore;
        long normalIncrease = normalGame.createSnapshot().getScore() - normalBefore;
        assertEquals(normalIncrease, specialIncrease);
    }

    @Test
    void slowItemDoublesIntervalAndExpiresWhilePausedTimeIsPreserved() {
        GameFixture fixture = itemModeGame(ItemType.SLOW, PieceType.I);
        Game game = fixture.game();
        game.start();
        hardDropAndClearLines(game, ITEM_SPAWN_LINE_COUNT);
        hardDropAndFinishClearing(game);
        prepareFullBottomRowExcept(fixture.board(), 1);
        long normalInterval = game.createSnapshot().getDropInterval();
        hardDropAndFinishClearing(game);

        long slowedInterval = game.createSnapshot().getDropInterval();
        assertEquals(normalInterval * 2, slowedInterval);
        int expirationTicks = (SLOW_DURATION_MILLISECONDS + (int) slowedInterval - 1) / (int) slowedInterval;
        game.handleCommand(GameCommand.PAUSE);
        repeatTick(game, expirationTicks);
        assertEquals(slowedInterval, game.createSnapshot().getDropInterval());
        game.handleCommand(GameCommand.PAUSE);
        repeatTick(game, expirationTicks - 1);
        assertEquals(slowedInterval, game.createSnapshot().getDropInterval());
        tickAndFinishClearing(game);
        assertEquals(normalInterval, game.createSnapshot().getDropInterval());
    }

    @Test
    void reserveSpecialBlockAfterBlockGenerateItemIsDestroyed() {
        GameFixture fixture = itemModeGame(ItemType.BLOCK_GENERATE, PieceType.I);
        Game game = fixture.game();
        game.start();
        hardDropAndClearLines(game, ITEM_SPAWN_LINE_COUNT - 1);

        hardDropAndFinishClearing(game);
        hardDropAndFinishClearing(game);
        game.handleCommand(GameCommand.ROTATE_CLOCKWISE);
        GameSnapshot rotated = game.createSnapshot();
        int itemColumn = findItemPosition(rotated, ItemType.BLOCK_GENERATE).column();
        prepareVerticalTetris(fixture.board(), itemColumn);
        hardDropAndFinishClearing(game);

        assertEquals(List.of(PieceType.SPECIAL_BLOCK), game.createSnapshot().getNextPieces());
        hardDropAndFinishClearing(game);
        assertTrue(hasPieceCellId(game.createSnapshot(), PieceType.SPECIAL_BLOCK));
    }

    private GameFixture prepareTetrisAfterTenLines(GameMode mode, ItemType itemType) {
        GameFixture fixture = mode == GameMode.ITEM
                ? itemModeGame(itemType, PieceType.I)
                : normalModeGame(PieceType.I);
        Game game = fixture.game();
        game.start();
        hardDropAndClearLines(game, ITEM_SPAWN_LINE_COUNT);
        hardDropAndFinishClearing(game);
        prepareVerticalTetris(fixture.board(), VERTICAL_COLUMN);
        return fixture;
    }

    private GameFixture prepareItemAfterTenLines(ItemType itemType) {
        GameFixture fixture = itemType == null
                ? normalModeGame(PieceType.I)
                : itemModeGame(itemType, PieceType.I);
        Game game = fixture.game();
        game.start();
        hardDropAndClearLines(game, ITEM_SPAWN_LINE_COUNT);
        hardDropAndFinishClearing(game);
        return fixture;
    }

    private GameFixture itemModeGameWithSlowSequence(ItemType itemType) {
        PieceType[] sequence = new PieceType[SLOW_SEQUENCE_LENGTH];
        for (int index = 0; index < ITEM_SPAWN_LINE_COUNT; index++) {
            sequence[index] = PieceType.I;
        }
        sequence[ITEM_SPAWN_LINE_COUNT] = PieceType.T;
        sequence[LINE_CLEAR_ITEM_BLOCK_INDEX] = PieceType.SLOW;
        return itemModeGame(itemType, sequence);
    }

    private GameFixture itemModeGameWithLineClearSequence(ItemType itemType) {
        PieceType[] sequence = new PieceType[LINE_CLEAR_SEQUENCE_LENGTH];
        for (int index = 0; index < ITEM_SPAWN_LINE_COUNT; index++) {
            sequence[index] = PieceType.I;
        }
        sequence[ITEM_SPAWN_LINE_COUNT] = PieceType.T;
        sequence[LINE_CLEAR_ITEM_BLOCK_INDEX] = PieceType.I;
        sequence[LINE_CLEAR_FOLLOWING_BLOCK_INDEX] = PieceType.SLOW;
        return itemModeGame(itemType, sequence);
    }

    private GameFixture itemModeGame(ItemType itemType, PieceType... sequence) {
        Board board = new Board(BOARD_WIDTH, BOARD_HEIGHT);
        return new GameFixture(board, new Game(
                board,
                sequenceGenerator(sequence),
                itemGenerator(itemType),
                Difficulty.NORMAL,
                GameMode.ITEM
        ));
    }

    private GameFixture itemModeGameOnBoard(
            int width, int height, ItemType itemType, PieceType... sequence) {
        Board board = new Board(width, height);
        return new GameFixture(board, new Game(
                board,
                sequenceGenerator(sequence),
                itemGenerator(itemType),
                Difficulty.NORMAL,
                GameMode.ITEM
        ));
    }

    private GameFixture normalModeGame(PieceType... sequence) {
        Board board = new Board(BOARD_WIDTH, BOARD_HEIGHT);
        return new GameFixture(board, new Game(
                board,
                sequenceGenerator(sequence),
                itemGenerator(ItemType.SLOW),
                Difficulty.NORMAL,
                GameMode.NORMAL
        ));
    }

    private ItemGenerator itemGenerator(ItemType selectedType) {
        Map<ItemType, Integer> weights = new EnumMap<>(ItemType.class);
        for (ItemType type : ItemType.values()) {
            weights.put(type, type == selectedType ? 1 : 0);
        }
        return new ItemGenerator(new Random(RANDOM_SEED), weights);
    }

    private TetrominoGenerator sequenceGenerator(PieceType... types) {
        return new TetrominoGenerator(new Random(RANDOM_SEED)) {
            private int index;

            @Override
            public PieceType generateNext() {
                return types[Math.min(index++, types.length - 1)];
            }
        };
    }

    private void hardDropAndClearLines(Game game, int count) {
        for (int index = 0; index < count; index++) {
            hardDropAndFinishClearing(game);
        }
    }

    private void prepareVerticalTetris(Board board, int filledColumn) {
        for (int row = BOTTOM_ROW - TETRIS_LINE_COUNT + 1; row <= BOTTOM_ROW; row++) {
            for (int column = 0; column < BOARD_WIDTH; column++) {
                if (column != filledColumn) {
                    board.lock(new Piece(PieceType.SLOW, 0, row, column));
                }
            }
        }
    }

    private void clearWideBoardLinesWithVerticalI(Board board, Game game, int lineCount) {
        clearWideBoardLinesWithVerticalI(board, game, lineCount, WIDE_VERTICAL_COLUMN);
    }

    private void clearWideBoardLinesWithVerticalI(Board board, Game game, int lineCount, int filledColumn) {
        for (int row = board.getHeight() - lineCount; row < board.getHeight(); row++) {
            for (int column = 0; column < board.getWidth(); column++) {
                if (column != filledColumn && board.isEmpty(row, column)) {
                    board.lock(spawnSingleCellAt(board.getWidth(), row, column));
                }
            }
        }
        game.handleCommand(GameCommand.ROTATE_CLOCKWISE);
        moveGhostPieceToColumn(game, filledColumn);
        hardDropAndFinishClearing(game);
    }

    private Piece spawnSingleCellAt(int width, int row, int column) {
        int spawnColumn = (width - PieceType.SLOW.getBoxSize()) / SPAWN_CENTER_DIVISOR;
        return Piece.spawn(PieceType.SLOW, width).move(row, column - spawnColumn);
    }

    private Piece spawnSingleCellItemAt(Item item, int width, int row, int column) {
        int spawnColumn = (width - PieceType.SLOW.getBoxSize()) / SPAWN_CENTER_DIVISOR;
        return Piece.spawn(PieceType.SLOW, item, width).move(row, column - spawnColumn);
    }

    private int findCompletelyEmptyColumn(Board board) {
        for (int column = 0; column < board.getWidth(); column++) {
            boolean empty = true;
            for (int row = 0; row < board.getHeight(); row++) {
                if (!board.isEmpty(row, column)) {
                    empty = false;
                    break;
                }
            }
            if (empty) {
                return column;
            }
        }
        throw new AssertionError("No completely empty column");
    }

    private void moveGhostPieceToColumn(Game game, int targetColumn) {
        int width = game.createSnapshot().getCells()[0].length;
        for (int attempt = 0; attempt < width; attempt++) {
            int currentColumn = findGhostColumn(game.createSnapshot());
            if (currentColumn == targetColumn) {
                return;
            }
            game.handleCommand(currentColumn < targetColumn
                    ? GameCommand.MOVE_RIGHT
                    : GameCommand.MOVE_LEFT);
        }
        assertEquals(targetColumn, findGhostColumn(game.createSnapshot()));
    }

    private int findGhostColumn(GameSnapshot snapshot) {
        for (Position position : snapshot.getGhostPieceCells().keySet()) {
            return position.column();
        }
        throw new AssertionError("No ghost piece cells");
    }

    private Position findItemPositionInCells(Map<Position, Integer> cells, ItemType itemType) {
        int itemCode = itemType.getItemCode();
        for (Map.Entry<Position, Integer> entry : cells.entrySet()) {
            if (Board.extractItemCode(entry.getValue()) == itemCode) {
                return entry.getKey();
            }
        }
        throw new AssertionError("Item is not present in ghost cells: " + itemType);
    }

    private int findGhostRowDifferentFrom(GameSnapshot snapshot, int firstExcludedRow, int secondExcludedRow) {
        for (Position position : snapshot.getGhostPieceCells().keySet()) {
            if (position.row() != firstExcludedRow && position.row() != secondExcludedRow) {
                return position.row();
            }
        }
        throw new AssertionError("No ghost row is available for a full line");
    }

    private void prepareFullBottomRowExcept(Board board, int emptyColumn) {
        for (int column = 0; column < BOARD_WIDTH; column++) {
            if (column != emptyColumn) {
                board.lock(new Piece(PieceType.SLOW, 0, BOTTOM_ROW, column));
            }
        }
    }

    private boolean hasItemCode(GameSnapshot snapshot, ItemType type) {
        int itemCode = type.getItemCode();
        for (int[] row : snapshot.getCells()) {
            for (int cell : row) {
                if (Board.extractItemCode(cell) == itemCode) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean hasAnyItemCode(GameSnapshot snapshot) {
        for (ItemType type : ItemType.values()) {
            if (hasItemCode(snapshot, type)) {
                return true;
            }
        }
        return false;
    }

    private boolean hasPieceCellId(GameSnapshot snapshot, PieceType type) {
        int cellId = type.getCellId();
        for (int[] row : snapshot.getCells()) {
            for (int cell : row) {
                if (Board.extractCellId(cell) == cellId) {
                    return true;
                }
            }
        }
        return false;
    }

    private Position findItemPosition(GameSnapshot snapshot, ItemType type) {
        int itemCode = type.getItemCode();
        int[][] cells = snapshot.getCells();
        for (int row = 0; row < cells.length; row++) {
            for (int column = 0; column < cells[row].length; column++) {
                if (Board.extractItemCode(cells[row][column]) == itemCode) {
                    return new Position(row, column);
                }
            }
        }
        throw new AssertionError("Item is not present: " + type);
    }

    private int findEmptyColumn(GameSnapshot snapshot, int row) {
        int[] cells = snapshot.getCells()[row];
        for (int column = 0; column < cells.length; column++) {
            if (cells[column] == Board.EMPTY_CELL) {
                return column;
            }
        }
        throw new AssertionError("No empty column in row " + row);
    }

    private int countCellId(GameSnapshot snapshot, int cellId) {
        int count = 0;
        for (int[] row : snapshot.getCells()) {
            for (int cell : row) {
                if (Board.extractCellId(cell) == cellId && cell != Board.EMPTY_CELL) {
                    count++;
                }
            }
        }
        return count;
    }

    private int countNonEmptyCells(GameSnapshot snapshot, int row) {
        int count = 0;
        for (int cell : snapshot.getCells()[row]) {
            if (cell != Board.EMPTY_CELL) {
                count++;
            }
        }
        return count;
    }

    private void assertCellsEqual(int[][] expected, int[][] actual) {
        assertEquals(expected.length, actual.length);
        for (int row = 0; row < expected.length; row++) {
            assertArrayEquals(expected[row], actual[row], "row " + row);
        }
    }

    private void hardDropAndFinishClearing(Game game) {
        game.handleCommand(GameCommand.HARD_DROP);
        if (game.createSnapshot().getStatus() == GameStatus.CLEARING) {
            game.finishLineClear();
        }
    }

    private void tickAndFinishClearing(Game game) {
        game.tick();
        if (game.createSnapshot().getStatus() == GameStatus.CLEARING) {
            game.finishLineClear();
        }
    }

    private void repeatTick(Game game, int count) {
        for (int index = 0; index < count; index++) {
            tickAndFinishClearing(game);
        }
    }

    private record GameFixture(Board board, Game game) {
    }
    // AI-assisted code end
}

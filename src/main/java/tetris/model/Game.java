package tetris.model;

import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.Map;
import java.util.HashMap;
import java.util.Deque;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;

import static java.util.Objects.requireNonNull;

public class Game implements ControlledGame {
    private static final long INITIAL_SCORE = 0L;
    private static final long INITIAL_DROP_INTERVAL = 1_000L;
    private static final int MAX_LOCK_DELAY_RESETS = 15;
    private static final int LINES_PER_LEVEL = 5;
    private static final int LINES_PER_ITEM_SPAWN = 10;
    private static final int PIECES_PER_LEVEL = 15;
    private static final long DRILL_INTERVAL = 50L;
    private static final long DROP_INTERVAL_STEP = 100L;
    private static final long MIN_DROP_INTERVAL = 200L;
    private static final long LINE_CLEAR_BONUS = 100L;
    private static final long SLOW_DURATION = 20_000L;
    private static final long SLOW_MULTIPLIER = 2L;
    private static final int MAX_PENDING_GARBAGE_ROWS = 10; // 대기할 수 있는 공격 줄의 최대 수. 넘치면 아래쪽부터 버린다.
    // AI-assisted code start (item balance)
    private static final int SPECIAL_I_ATTACK_LINE_COUNT = 4; // 특수 I로 이 줄 수를 한 번에 지우면 공격 줄을 추가로 보낸다.
    private static final int SPECIAL_I_EXTRA_ATTACK_COPIES = 1; // 특수 I 테트리스 때 공격 줄을 추가로 보내는 횟수 (1이면 ABCD → ABCDABCD)
    // AI-assisted code end

    private final Board board;
    private final TetrominoGenerator generator;
    private final ItemGenerator itemGenerator;
    private final GameMode mode;
    private final Difficulty difficulty;
    private final ItemContext context = new GameItemContext();
    private GameStatus status;
    private GameStatus statusBeforePause; // 일시정지 전에 기억할 게임상태

    private Piece currentPiece; // 현재 드랍중인 블록
    private PieceType nextPieceType; // 다음에 드랍될 블록 타입
    private Item nextItem; // 다음에 생성될 아이템
    private PieceType heldPieceType; // 홀드된 블록 종류
    private Item heldItem; // 홀드된 블록의 아이템 종류
    private boolean holdUsed; // 이번 블록에서 홀드를 이미 썼는지
    private boolean itemReserved; // spawnNextPiece 에서 아이템을 스폰하도록 예약하는 필드
    private boolean drilling; // 아이템 HEAVY WEIGHT(무게추)이 고정되지 않고 아래 칸을 부수는 상태인가
    private boolean doubleScoreReserved; // 점수를 두배로 계산하는 것을 예약하는 변수
    private boolean specialBlockReserved; // 특별 블럭을 스폰하는 것을 예약하는 변수
    private int lastClearedLines; // 마지막 고정 때 지운 줄 수 (T6 점수 계산용)
    private int itemLineCounter; // 아이템 생성까지 지운 줄 수 카운터, 초과분은 이월됨.
    private final Set<Integer> reservedItemRows = new TreeSet<>(); // L 아이템이 지우려고 예약한 줄 번호
    private long lockedPieceCount; // 고정된 블록 수
    private long spawnedPieceCount; // 실제 생성된 블록 수
    private long gravityDropCells; // 자동 낙하 칸 수
    private long softDropCells; // 소프트 드롭 칸 수
    private long activePieceSequence; // AI-assisted (handling): 홀드로 바뀐 블록도 구분한다
    private long hardDropCells; // 하드 드롭 칸 수
    private long score = INITIAL_SCORE;
    private long dropInterval = INITIAL_DROP_INTERVAL;
    private long totalClearedLines;
    private long currentPieceScore; // 지금 블록이 스폰된 뒤 얻은 점수 합계
    private long slowTimeLeft; // 남은 속도 저하 시간
    private long lockDelaySequence;
    private long pendingLockDelayId; // 0이면 고정 대기를 시작하지 않았다.
    private int lockDelayResets; // 현재 블록에서 사용한 이동·회전 리셋 횟수
    private List<Integer> pendingClearRows = List.of(); // 삭제 대기 중인 줄 번호, 없으면 빈 목록
    private final Deque<int[]> pendingGarbageRows = new ArrayDeque<>(); // 상대에게서 받아 아직 보드에 넣지 않은 공격 줄
    private final List<int[]> pendingAttackRows = new ArrayList<>(); // 상대에게 보낼 공격줄 (심판이 꺼내감)

    public Game(Board board, TetrominoGenerator generator, Difficulty difficulty, GameMode mode) {
        this(board, generator, new ItemGenerator(new Random()), difficulty, mode);
    }

    public Game(Board board, TetrominoGenerator generator, ItemGenerator itemGenerator, Difficulty difficulty,
            GameMode mode) {
        requireNonNull(board, "board");
        requireNonNull(generator, "generator");
        requireNonNull(itemGenerator, "itemGenerator");
        requireNonNull(difficulty, "difficulty");
        requireNonNull(mode, "mode");

        this.board = board;
        this.generator = generator;
        this.itemGenerator = itemGenerator;
        this.difficulty = difficulty;
        this.mode = mode;
        this.status = GameStatus.READY;
    }

    /**
     * 초기 낙하 간격을 반환한다.
     * TetrisApplication에서 timer 생성시 사용한다.
     */
    public static long getInitialDropInterval() {
        return INITIAL_DROP_INTERVAL;
    }

    /**
     * 게임 시작 후 고정된 블록의 누적 개수를 반환한다.
     */
    public long getLockedPieceCount() {
        return lockedPieceCount;
    }

    /**
     * 중력(tick)으로 실제로 내려간 칸 수의 누적값을 반환한다.
     */
    public long getGravityDropCells() {
        return gravityDropCells;
    }

    /**
     * 소프트 드롭으로 실제로 내려간 칸 수의 누적값을 반환한다.
     */
    public long getSoftDropCells() {
        return softDropCells;
    }

    /**
     * 하드 드롭으로 실제로 내려간 칸 수의 누적값을 반환한다.
     * 이미 바닥에 붙은 상태에서 누르면 0칸으로 센다.
     */
    public long getHardDropCells() {
        return hardDropCells;
    }

    /**
     * 가장 최근에 블록이 고정될 때 지운 줄 수를 반환한다. 점수 계산에 사용된다.
     * 
     * @return 지운 줄 수 (0~4)
     */
    public int getLastClearedLines() {
        return lastClearedLines;
    }

    /**
     * 현 GameStatus를 반환한다.
     */
    public GameStatus getStatus() {
        return status;
    }

    /**
     * 현 점수를 반환한다.
     */
    public long getScore() {
        return score;
    }

    /**
     * 게임을 시작 가능한 상태에서 실행 상태로 변경하고, 첫 블록을 내보낸다.
     */
    public void start() {
        if (status != GameStatus.READY) {
            return;
        }
        status = GameStatus.PLAYING;
        nextPieceType = generator.generateNext();
        spawnNextPiece();
    }

    /**
     * 사용자 명령을 현재 게임 상태에 적용한다
     * 일시정지 중에는 재개와 종료만 허용한다
     * 이동과 회전은 블록을 놓을 수 없는 위치이면 무시한다
     */
    public void handleCommand(GameCommand command) {
        if (command == GameCommand.QUIT_GAME && (status == GameStatus.PLAYING || status == GameStatus.PAUSED)) {
            stop();
            return;
        }

        if (command == GameCommand.PAUSE) {
            if (status == GameStatus.PAUSED) {
                resume();
            } else {
                pause();
            }
            return;
        }

        if (status != GameStatus.PLAYING) {
            return;
        }

        if (drilling) {
            return;
        }

        long previousDropCells = getTotalDropCells();
        long previousLockedPieceCount = lockedPieceCount;
        long previousSpawnedPieceCount = spawnedPieceCount;

        boolean canResetDelay = lockDelayResets < MAX_LOCK_DELAY_RESETS && isLockDelayRunning();
        boolean repositioned = false;
        switch (command) {
            case MOVE_LEFT -> repositioned = tryReplace(currentPiece.move(0, -1));
            case MOVE_RIGHT -> repositioned = tryReplace(currentPiece.move(0, 1));
            case SHIFT_LEFT_TO_WALL -> repositioned = shiftToWall(-1);
            case SHIFT_RIGHT_TO_WALL -> repositioned = shiftToWall(1);
            case ROTATE_CLOCKWISE -> repositioned = rotate(true);
            case ROTATE_COUNTERCLOCKWISE -> repositioned = rotate(false);
            case SOFT_DROP -> {
                if (softDrop()) {
                    softDropCells++;
                }
            }
            case HARD_DROP -> hardDrop();
            case HOLD -> hold();
            case PAUSE, QUIT_GAME, NONE -> {
            }
        }

        if (canResetDelay && repositioned) {
            lockDelayResets++;
            pendingLockDelayId = ++lockDelaySequence;
        }
        updateLockDelay();
        updateProgress(previousDropCells, previousLockedPieceCount, previousSpawnedPieceCount);
    }

    /**
     * 자동 낙하를 한 번 진행하고 점수와 속도를 갱신한다
     */
    public void tick() {
        if (status != GameStatus.PLAYING) {
            return;
        }

        // 슬로우 남은 시간 계산
        if (slowTimeLeft > 0) {
            slowTimeLeft -= selectTimeInterval();
            slowTimeLeft = Math.max(0, slowTimeLeft);
        }

        // 바뀌기 전 상태 기록
        long previousDropCells = getTotalDropCells();
        long previousLockedPieceCount = lockedPieceCount;
        long previousSpawnedPieceCount = spawnedPieceCount;

        if (drilling) { // 무게추가 뚫는 중이면 한 칸 부수기
            drillDown();
        } else if (softDrop()) { // 아니면 한 칸 내리기
            gravityDropCells++;
        }

        updateLockDelay();
        // 점수, 레벨, 속도 계산
        updateProgress(previousDropCells, previousLockedPieceCount, previousSpawnedPieceCount);
    }

    /**
     * 진행 중이거나 줄 삭제 연출 중인 게임을 일시정지한다.
     */
    public void pause() {
        if (status == GameStatus.PLAYING || status == GameStatus.CLEARING) {
            statusBeforePause = status;
            status = GameStatus.PAUSED;
        }
    }

    /** 일시정지된 게임을 멈추기 전 상태(진행 중 또는 줄 삭제 연출 중)로 되돌린다. 일시정지 상태가 아니면 아무것도 하지 않는다. */
    public void resume() {
        if (isPaused()) {
            status = statusBeforePause;
        }
    }

    /**
     * 게임을 밖에서 끝낸다. 이미 게임 오버이거나 종료된 게임은 그대로 둔다.
     * 대전에서 상대가 졌을 때 심판이 이긴 쪽 게임을 멈출 때 사용한다.
     */
    public void stop() {
        if (!isGameOver() && !isQuit()) {
            pendingLockDelayId = 0;
            status = GameStatus.QUIT;
        }
    }

    public boolean isPaused() {
        return status == GameStatus.PAUSED;
    }

    // 사용자가 게임을 종료했으면 true (GAMEOVER는 포함되지 않음)
    public boolean isQuit() {
        return status == GameStatus.QUIT;
    }

    // 새 블록이 스폰 위치에 놓이지 못해 게임이 끝났으면 true
    public boolean isGameOver() {
        return status == GameStatus.GAMEOVER;
    }

    /**
     * 화면 표시용으로 현재 게임 상태의 사본을 만든다.
     * 셀에는 고정된 블록과 떨어지는 블록이 함께 담기며, 게임오버이거나 시작 전이면 고정된 블록만 담긴다.
     * 홀드된 블록 종류도 함께 담긴다.
     *
     * @return 현재 상태의 스냅샷
     */
    public GameSnapshot createSnapshot() {
        int[][] cells;
        if (isGameOver() || currentPiece == null || isWaitingForLineClear()) {
            cells = board.copyCells();
        } else {
            cells = board.copyCellsWith(currentPiece);
        }
        List<PieceType> list;
        if (nextPieceType != null) {
            list = List.of(nextPieceType);
        } else {
            list = List.of();
        }
        return new GameSnapshot(
                cells,
                list,
                heldPieceType,
                score,
                status,
                selectTimeInterval(),
                nextItem,
                heldItem,
                pendingClearRows,
                findGhostCells(),
                new ArrayList<>(pendingGarbageRows))
                .withProgress(calculateLevel(), totalClearedLines, activePieceSequence);
    }

    /**
     * 삭제 대기를 끝내고 꽉 찬 줄을 지운 뒤 점수와 속도 반영하고 다음 블록 내보냄
     * 삭제 대기 중이 아니면 아무것도 하지 않음
     */
    public void finishLineClear() {
        if (status != GameStatus.CLEARING) {
            return;
        }

        // 전 값들 기록
        long previousDropCells = getTotalDropCells();
        long previousLockedPieceCount = lockedPieceCount;
        long previousSpawnedPieceCount = spawnedPieceCount;

        // 저장해둔 지울 줄 꺼내기
        List<Integer> rowsToClear = pendingClearRows;

        // 지울 줄 초기화
        pendingClearRows = List.of();

        // 상태 변환
        status = GameStatus.PLAYING;

        // 실제 마무리 작업
        completeLock(rowsToClear);

        // 점수, 속도 반영
        updateProgress(previousDropCells, previousLockedPieceCount, previousSpawnedPieceCount);
    }

    /** 현재 블록의 고정 대기 ID를 반환한다. 아직 시작하지 않았으면 0이다. */
    @Override
    public long getPendingLockDelayId() {
        return pendingLockDelayId;
    }

    @Override
    public boolean isLockDelayRunning() {
        return status == GameStatus.PLAYING && currentPiece != null && usesLockDelay()
                && !board.canPlace(currentPiece.move(1, 0));
    }

    /** 현재 블록의 타이머가 바닥에 닿은 상태에서 끝나면 고정한다. */
    @Override
    public boolean finishLockDelay(long id) {
        if (id == 0 || pendingLockDelayId != id || !isLockDelayRunning()) {
            return false;
        }
        long previousDropCells = getTotalDropCells();
        long previousLockedPieceCount = lockedPieceCount;
        long previousSpawnedPieceCount = spawnedPieceCount;
        land();
        updateProgress(previousDropCells, previousLockedPieceCount, previousSpawnedPieceCount);
        return true;
    }

    private void updateLockDelay() {
        // 바닥에서 떨어져도 같은 블록의 남은 시간과 리셋 횟수를 보존한다.
        if (pendingLockDelayId == 0 && isLockDelayRunning()) {
            pendingLockDelayId = ++lockDelaySequence;
        }
    }

    private boolean usesLockDelay() {
        Item item = currentPiece.item();
        return currentPiece.type() != PieceType.HEAVY_WEIGHT
                && (item == null || item.type() != ItemType.LINE_CLEAR);
    }


    /**
     * 상대에게 보낼 공격 줄을 꺼낸다. 앞이 위쪽 줄
     */
    public List<int[]> takeAttackRows() {
        List<int[]> attackRows = new ArrayList<>();
        for (int[] attackRow : pendingAttackRows) {
            attackRows.add(attackRow.clone());
        }
        pendingAttackRows.clear();
        return List.copyOf(attackRows);
    }

    /** 제자리 회전이 막히면 회전 전 상태의 SRS 보정 후보를 차례로 검사한다. */
    private boolean rotate(boolean clockwise) {
        if (!currentPiece.canRotate()) {
            return false;
        }
        Piece rotated = clockwise ? currentPiece.rotateClockwise() : currentPiece.rotateCounterClockwise();
        if (tryReplace(rotated)) {
            return true;
        }
        for (Position offset : SrsWallKick.offsetsFor(currentPiece.type(), currentPiece.rotation(), clockwise)) {
            if (tryReplace(rotated.move(offset.row(), offset.column()))) {
                return true;
            }
        }
        return false;
    }

    // 후보가 놓일 수 있으면 현재 블록을 교체하고 true, 아니면 그대로 두고 false
    private boolean tryReplace(Piece candidate) {
        if (!board.canPlace(candidate)) {
            return false;
        } else {
            currentPiece = candidate;
            return true;
        }
    }

    /**
     * 상대에게서 받은 공격 줄을 대기열 아래쪽에 추가한다. 대기열은 최대 10줄이다.
     * 10줄이 넘어가면 아래 줄부터 버린다.(이미 10줄일 시 새 줄은 모두 무시된다.)
     * 
     * @param garbageRows pendingGarbageRows에 저장할 쓰레기 줄들, 앞이 위쪽 줄
     * @throws NullPointerException     매개변수가 null일 경우
     * @throws IllegalArgumentException 매개변수의 하위 line들의 길이가 board.width와 맞지 않는 경우
     */
    public void receiveGarbageRows(List<int[]> garbageRows) {
        requireNonNull(garbageRows, "garbageRows is null");
        for (int[] garbageRow : garbageRows) {
            if (garbageRow.length != board.getWidth()) {
                throw new IllegalArgumentException("row length must equal board width :  " + garbageRow.length);
            }
        }

        for (int[] garbageRow : garbageRows) {
            pendingGarbageRows.addLast(garbageRow.clone());
        }

        while (pendingGarbageRows.size() > MAX_PENDING_GARBAGE_ROWS) {
            pendingGarbageRows.removeLast();
        }
    }

    /**
     * 아직 보드에 넣지 않은 공격 줄 수를 반환한다.
     */
    public int getPendingGarbageRowCount() {
        return pendingGarbageRows.size();
    }

    // AI-assisted code start (handling)
    private boolean shiftToWall(int direction) {
        Piece target = currentPiece;
        Piece next = target.move(0, direction);
        while (board.canPlace(next)) {
            target = next;
            next = target.move(0, direction);
        }
        if (target == currentPiece) {
            return false;
        }
        currentPiece = target;
        return true;
    }
    // AI-assisted code end

    // 한 칸 내렸으면 true, 못 내려가서 고정했으면 false
    private boolean softDrop() {
        if (tryReplace(currentPiece.move(1, 0))) {
            return true;
        }
        if (!usesLockDelay()) {
            land();
        }
        return false;
    }

    // 바닥까지 한번에 내린 뒤 바로 고정
    private void hardDrop() {
        while (tryReplace(currentPiece.move(1, 0))) {
            hardDropCells++;
        }
        land();
    }

    // 현재 블록을 고정. 꽉 찬 줄이 있으면 삭제 대기로 멈추고, 없으면 마무리
    private void lockAndSpawnNext() {
        // L아이템이 지우려고 예약한 번호 초기화
        reservedItemRows.clear();

        // 실제 보드에 박기
        board.lock(currentPiece);

        // 아이템이 박힌 블록이었을 시 고정 효과를 알림(handleLock)
        if (currentPiece.item() != null && currentPiece.item().isEmbedded()) {
            int cellIndex = currentPiece.item().cellIndex();
            Position position = currentPiece.getAbsolutePositions().get(cellIndex);
            currentPiece.item().type().getItemEffect().handleLock(context, position); // handleLock에서 reservedItemRows
                                                                                      // 예약
        }

        // reservedItemRows에서 중복된 Row가 나와도 처리되도록 TreeSet으로
        Set<Integer> rowsToClear = new TreeSet<>(reservedItemRows);

        // 본디 지워질 Rows들도 추가
        rowsToClear.addAll(board.findFullLines());

        // 지울 줄이 있다면, 삭제 대기상태로 전환
        if (!rowsToClear.isEmpty()) {
            pendingClearRows = List.copyOf(rowsToClear);
            recordAttackRows(rowsToClear);
            status = GameStatus.CLEARING;
            return;
        }

        // 지울 줄이 없다면 마무리
        completeLock(List.of());
    }

    // 줄을 지우고, 아이템 효과와 카운터 반영, 다음 블록을 내보냄
    private void completeLock(List<Integer> rowsToClear) {
        lockedPieceCount++; // 고정된 블록 수 증가
        lastClearedLines = board.clearRows(rowsToClear); // 줄을 실제로 지움
        if (currentPiece.item() != null) { // 특수 I블록용 지워진 줄 수 알림
            currentPiece.item().type().getItemEffect().handleLinesCleared(context, lastClearedLines);
        }
        holdUsed = false; // 새 블록부터 홀드 가능

        // 아이템 모드 시 지운 줄 수 누적
        if (mode == GameMode.ITEM) {
            itemLineCounter += lastClearedLines;
            if (itemLineCounter >= LINES_PER_ITEM_SPAWN) {
                itemLineCounter -= LINES_PER_ITEM_SPAWN;
                itemReserved = true;
            }
        }

        // 지워진칸 속 아이템 효과 발동
        notifyDestroyedItems();

        // 쓰레기 줄 적용
        if (getPendingGarbageRowCount() != 0) {
            boolean overflow = applyPendingGarbageRows();
            if (overflow) {
                status = GameStatus.GAMEOVER;
            } else {
                spawnNextPiece();
            }
        } else {
            spawnNextPiece();
        }
    }

    // nextPieceType를 꺼내 스폰하고, nextPieceType를 새로 채움
    private void spawnNextPiece() {
        spawn(nextPieceType, nextItem);
        if (!isGameOver()) {
            spawnedPieceCount++;
        }
        nextPieceType = generator.generateNext();
        nextItem = null;
        if (itemReserved) {
            nextItem = itemGenerator.generateNext();
            PieceType dedicatedPieceType = nextItem.type().getDedicatedPieceType();
            if (dedicatedPieceType != null) {
                nextPieceType = dedicatedPieceType;
            }
            itemReserved = false;
        } else if (specialBlockReserved) {
            nextPieceType = PieceType.SPECIAL_BLOCK;
            specialBlockReserved = false;
        }
    }

    // 주어진 종류를 스폰 위치에 놓음. 놓을 수 없으면 게임오버
    private void spawn(PieceType type, Item item) {
        pendingLockDelayId = 0;
        lockDelayResets = 0;
        Piece candidate = Piece.spawn(type, item, board.getWidth());
        if (!board.canPlace(candidate)) {
            status = GameStatus.GAMEOVER;
            return;
        }
        currentPiece = candidate;
        activePieceSequence++; // AI-assisted (handling)
        updateLockDelay();
    }

    // 현재 블록을 홀드하거나 홀드된 블록과 바꾼다. 블록 하나당 한번만 가능하다.
    private void hold() {
        if (holdUsed) {
            return;
        }

        PieceType currentType = currentPiece.type();
        Item currentItem = currentPiece.item();
        if (heldPieceType == null) {
            heldPieceType = currentType;
            heldItem = currentItem;
            spawnNextPiece();
        } else {
            PieceType spawnType = heldPieceType;
            Item spawnItem = heldItem;
            heldPieceType = currentType;
            heldItem = currentItem;
            spawn(spawnType, spawnItem);
        }
        currentPieceScore = 0;
        holdUsed = true;
    }

    // AI-assisted code start (redesign)
    /** 낙하 속도가 빨라진 만큼 오르는 레벨 (1부터). 점수 계산과 화면 표시가 같이 쓴다 */
    private long calculateLevel() {
        long speedReduction = INITIAL_DROP_INTERVAL - dropInterval;
        return (speedReduction + DROP_INTERVAL_STEP - 1) / DROP_INTERVAL_STEP + 1;
    }
    // AI-assisted code end

    private long getTotalDropCells() {
        return gravityDropCells + softDropCells + hardDropCells;
    }

    /**
     * 이번 명령 또는 자동 낙하의 결과만 점수에 반영한다
     * 줄 삭제 보너스는 블록이 새로 고정된 경우에만 반영한다
     *
     * @param previousDropCells         실행 전 누적 낙하 칸 수
     * @param previousLockedPieceCount  실행 전 누적 블록 고정 횟수
     * @param previousSpawnedPieceCount 실행 전 누적 블록 생성 수
     */
    private void updateProgress(long previousDropCells, long previousLockedPieceCount, long previousSpawnedPieceCount) {

        long previousScore = score;
        long previousClearedLines = totalClearedLines;
        long level = calculateLevel(); // AI-assisted (redesign) 식을 메서드로 옮김 (값은 그대로)
        long droppedCells = getTotalDropCells() - previousDropCells;
        boolean pieceLocked = lockedPieceCount > previousLockedPieceCount;

        score += droppedCells * level;

        if (pieceLocked) {
            long clearedLines = lastClearedLines;

            score += LINE_CLEAR_BONUS * clearedLines * clearedLines * level;
            totalClearedLines += clearedLines;
        }

        currentPieceScore += score - previousScore;

        if (pieceLocked) {
            if (doubleScoreReserved) {
                score += currentPieceScore;
                doubleScoreReserved = false;
            }
            currentPieceScore = 0;
        }

        long lineIncreases = totalClearedLines / LINES_PER_LEVEL - previousClearedLines / LINES_PER_LEVEL;
        long pieceIncreases = spawnedPieceCount / PIECES_PER_LEVEL - previousSpawnedPieceCount / PIECES_PER_LEVEL;
        long intervalReduction = lineIncreases * difficulty.getLineDropIntervalStep()
                + pieceIncreases * DROP_INTERVAL_STEP;

        dropInterval = Math.max(MIN_DROP_INTERVAL, dropInterval - intervalReduction);
    }

    // 드릴 중 한 칸 아래를 부수며 내려가고, 바닥이면 고정한다.
    private void drillDown() {
        Piece candidate = currentPiece.move(1, 0);
        List<Position> positions = candidate.getAbsolutePositions();
        for (Position pos : positions) {
            if (!board.isInside(pos.row(), pos.column())) {
                drilling = false;
                lockAndSpawnNext();
                return;
            }
        }
        for (Position pos : positions) {
            if (!board.isEmpty(pos.row(), pos.column())) {
                board.clearCell(pos.row(), pos.column());
            }
        }
        notifyDestroyedItems();
        currentPiece = candidate;
    }

    // 블록이 더 내려갈 수 없을 때 아이템 효과에 첫 착지를 알리고, 드릴이 시작되지 않았으면 고정한다.
    private void land() {
        pendingLockDelayId = 0;
        if (currentPiece.item() != null && !drilling) {
            currentPiece.item().type().getItemEffect().handleFirstLanding(context);
        }
        if (!drilling) {
            lockAndSpawnNext();
        }
    }

    // 부서진 아이템 효과를 발동시킨다.
    private void notifyDestroyedItems() {
        for (int itemCode : board.takeDestroyedItemCodes()) {
            ItemType type = ItemType.findTypeByCode(itemCode);
            if (type != null) {
                type.getItemEffect().handleDestroyed(context);
            }
        }
    }

    // 드릴, 속도 저하를 반영한 실제 낙하 간격을 반환한다.
    private long selectTimeInterval() {
        if (drilling) {
            return DRILL_INTERVAL;
        } else if (slowTimeLeft > 0) {
            return dropInterval * SLOW_MULTIPLIER;
        } else {
            return dropInterval;
        }
    }

    // 하드 드롭했을 때 놓일 위치를 구하여 반환한다.
    private Map<Position, Integer> findGhostCells() {
        if (currentPiece == null || isGameOver() || isWaitingForLineClear() || drilling) {
            return Map.of();
        }
        Piece candidate = currentPiece;
        while (board.canPlace(candidate.move(1, 0))) {
            candidate = candidate.move(1, 0);
        }
        List<Position> list = candidate.getAbsolutePositions();
        Map<Position, Integer> map = new HashMap<>();
        for (int i = 0; i < list.size(); i++) {
            Position p = list.get(i);
            map.put(p, Board.calculateCellValue(currentPiece.type(), currentPiece.item(), i));
        }
        return map;
    }

    // 다음 블록 생성 직전에 공격 줄들을 적용하고 넘치는지 유무를 반환하는 함수
    private boolean applyPendingGarbageRows() {
        List<int[]> garbageRows = new ArrayList<>(pendingGarbageRows);
        boolean overflow = board.pushRowsFromBottom(garbageRows);
        pendingGarbageRows.clear();
        return overflow;
    }

    // 지워질 줄들의 모양을 마지막 블록 칸만 비워 공격 줄로 기록한는 함수
    // 특수 I로 4줄을 지우면 이번에 기록한 줄을 같은 순서로 한 번 더 기록한다 (ABCD → ABCDABCD)
    private void recordAttackRows(Set<Integer> rowsToClear) {
        int firstRecordedIndex = pendingAttackRows.size(); // AI-assisted (item balance) 이번 고정의 공격 줄이 시작되는 위치
        Set<Position> lastPieceCells = new HashSet<>(currentPiece.getAbsolutePositions());
        for (int row : rowsToClear) {
            int[] attackRow = new int[board.getWidth()];
            for (int column = 0; column < board.getWidth(); column++) {
                if (!board.isEmpty(row, column) && !lastPieceCells.contains(new Position(row, column))) {
                    attackRow[column] = Board.GARBAGE_CELL;
                }
            }
            pendingAttackRows.add(attackRow);
        }

        // AI-assisted code start (item balance)
        // 이전 고정에서 쌓인 줄은 두 배로 하지 않도록, 이번에 기록한 줄만 복사한다.
        Item item = currentPiece.item();
        boolean specialITetris = item != null && item.type() == ItemType.SPECIAL_I
                && rowsToClear.size() == SPECIAL_I_ATTACK_LINE_COUNT;
        if (specialITetris) {
            List<int[]> recordedRows = new ArrayList<>(
                    pendingAttackRows.subList(firstRecordedIndex, pendingAttackRows.size()));
            for (int copy = 0; copy < SPECIAL_I_EXTRA_ATTACK_COPIES; copy++) {
                for (int[] recordedRow : recordedRows) {
                    pendingAttackRows.add(recordedRow.clone());
                }
            }
        }
        // AI-assisted code end
    }

    // 블록이 고정되어 줄 삭제를 기다리는 중이면 true.
    // 줄 삭제 연출 중(CLEARING)뿐 아니라 그 상태에서 일시정지한 경우도 포함한다
    private boolean isWaitingForLineClear() {
        if (pendingClearRows.isEmpty()) {
            return false;
        }
        return true;
    }

    private class GameItemContext implements ItemContext {
        @Override
        public void clearLine(int rowIndex) {
            reservedItemRows.add(rowIndex);
        }

        @Override
        public void startDrilling() {
            drilling = true;
        }

        @Override
        public void doubleScore() {
            doubleScoreReserved = true;
        }

        @Override
        public void startSlowDown() {
            slowTimeLeft = SLOW_DURATION;
        }

        @Override
        public void reserveSpecialPiece() {
            specialBlockReserved = true;
        }
    }
}

package tetris.view;

import java.util.EnumSet;
import java.util.function.Consumer;

import tetris.model.GameCommand;
import tetris.model.GameSnapshot;
import tetris.model.GameStatus;
import tetris.settings.HandlingSettings;

// AI-assisted code start (handling)
/** 물리 키 입력과 타이머가 만든 반복 입력을 구분한다. 시간은 단조 증가하는 나노초로 받는다. */
final class GameKeyRepeater {
    private static final long NANOS_PER_MILLI = 1_000_000L;
    private static final long SOFT_DROP_HOLD_NANOS = 100 * NANOS_PER_MILLI;
    private static final long INSTANT_SHIFT_REPEAT_NANOS = 16 * NANOS_PER_MILLI;
    private static final int MAX_REPEATS_PER_PULSE = 4;

    private final HandlingSettings settings;
    private final Consumer<GameCommand> send;
    private final EnumSet<GameCommand> pressed = EnumSet.noneOf(GameCommand.class);
    private GameCommand horizontal;
    private boolean softDropHeld;
    private GameStatus status = GameStatus.PLAYING;
    private long pieceSequence = GameSnapshot.UNKNOWN;
    private long dropIntervalNanos;
    private long nextHorizontal;
    private long nextSoftDrop;

    GameKeyRepeater(HandlingSettings settings, long dropIntervalMillis, Consumer<GameCommand> send) {
        this.settings = settings;
        this.dropIntervalNanos = dropIntervalMillis * NANOS_PER_MILLI;
        this.send = send;
    }

    /** 첫 키 입력은 그 자리에서 보낸다. 꾹 누르는 동안 들어오는 OS 반복은 건너뛴다. */
    void press(GameCommand command, long now) {
        if (!command.isBindable() || !pressed.add(command)) {
            return;
        }
        if (status == GameStatus.PLAYING) {
            switch (command) {
                case MOVE_LEFT, MOVE_RIGHT -> {
                    horizontal = command;
                    nextHorizontal = now + settings.dasMillis() * NANOS_PER_MILLI;
                }
                case SOFT_DROP -> {
                    softDropHeld = true;
                    nextSoftDrop = now + SOFT_DROP_HOLD_NANOS;
                }
                case ROTATE_CLOCKWISE, ROTATE_COUNTERCLOCKWISE -> delayHorizontal(now);
                default -> { }
            }
        }
        send.accept(command);
    }

    void release(GameCommand command, long now) {
        pressed.remove(command);
        if (command == GameCommand.SOFT_DROP) {
            softDropHeld = false;
        } else if (command == horizontal) {
            GameCommand opposite = command == GameCommand.MOVE_LEFT ? GameCommand.MOVE_RIGHT : GameCommand.MOVE_LEFT;
            horizontal = pressed.contains(opposite) ? opposite : null;
            nextHorizontal = now + settings.dasMillis() * NANOS_PER_MILLI;
        }
    }

    void update(GameSnapshot snapshot, long now) {
        GameStatus previousStatus = status;
        status = snapshot.getStatus();
        dropIntervalNanos = snapshot.getDropInterval() * NANOS_PER_MILLI;
        if (status != GameStatus.PLAYING && status != GameStatus.CLEARING) {
            horizontal = null;
            softDropHeld = false;
        }
        long nextPiece = snapshot.getActivePieceSequence();
        if (nextPiece != pieceSequence || (previousStatus == GameStatus.CLEARING && status == GameStatus.PLAYING)) {
            pieceSequence = nextPiece;
            delayHorizontal(now);
            // 이전 블록에 밀린 소프트 드롭을 새 블록에 몰아서 보내지 않는다.
            nextSoftDrop = Math.max(nextSoftDrop, now + softDropInterval());
        }
    }

    boolean isRepeating() {
        return status == GameStatus.PLAYING && (horizontal != null || isSoftDropRepeating());
    }

    void pulse(long now) {
        if (status != GameStatus.PLAYING) {
            return;
        }
        long currentPiece = pieceSequence;
        if (horizontal != null && now >= nextHorizontal) {
            if (settings.arrMillis() == 0) {
                nextHorizontal = now + INSTANT_SHIFT_REPEAT_NANOS;
                send.accept(horizontal == GameCommand.MOVE_LEFT
                        ? GameCommand.SHIFT_LEFT_TO_WALL : GameCommand.SHIFT_RIGHT_TO_WALL);
            } else {
                long interval = settings.arrMillis() * NANOS_PER_MILLI;
                for (int i = 0; i < MAX_REPEATS_PER_PULSE && horizontal != null && now >= nextHorizontal; i++) {
                    nextHorizontal += interval;
                    send.accept(horizontal);
                    if (status != GameStatus.PLAYING || currentPiece != pieceSequence) {
                        return;
                    }
                }
                if (now >= nextHorizontal) {
                    nextHorizontal = now + interval;
                }
            }
        }
        if (status != GameStatus.PLAYING || currentPiece != pieceSequence || !isSoftDropRepeating()) {
            return;
        }
        long interval = softDropInterval();
        for (int i = 0; i < MAX_REPEATS_PER_PULSE && now >= nextSoftDrop; i++) {
            nextSoftDrop += interval;
            send.accept(GameCommand.SOFT_DROP);
            if (status != GameStatus.PLAYING || currentPiece != pieceSequence || !softDropHeld) {
                return;
            }
        }
        if (now >= nextSoftDrop) {
            nextSoftDrop = now + interval;
        }
    }

    void reset() {
        pressed.clear();
        horizontal = null;
        softDropHeld = false;
    }

    private boolean isSoftDropRepeating() {
        return softDropHeld && settings.softDropFactor() > 1;
    }

    private long softDropInterval() {
        // 중력은 계속 한 칸씩 내리므로 그 속도에 더할 부분만 소프트 드롭으로 처리한다.
        return Math.max(NANOS_PER_MILLI, dropIntervalNanos / Math.max(1, settings.softDropFactor() - 1));
    }

    private void delayHorizontal(long now) {
        if (horizontal != null) {
            nextHorizontal = Math.max(nextHorizontal, now + settings.dcdMillis() * NANOS_PER_MILLI);
        }
    }
}
// AI-assisted code end

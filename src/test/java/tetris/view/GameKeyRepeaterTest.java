package tetris.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static tetris.model.GameCommand.MOVE_LEFT;
import static tetris.model.GameCommand.MOVE_RIGHT;
import static tetris.model.GameCommand.ROTATE_CLOCKWISE;
import static tetris.model.GameCommand.SHIFT_LEFT_TO_WALL;
import static tetris.model.GameCommand.SOFT_DROP;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import tetris.model.GameCommand;
import tetris.model.GameSnapshot;
import tetris.model.GameStatus;
import tetris.settings.HandlingSettings;

// AI-assisted code start (handling)
class GameKeyRepeaterTest {
    private final List<GameCommand> commands = new ArrayList<>();

    @Test
    void shiftToWallOnlyAfterTheFirstImmediateStepAndDas() {
        var input = repeater(new HandlingSettings(120, 0, 8, 0));
        input.press(MOVE_LEFT, ms(0));
        input.press(MOVE_LEFT, ms(30));
        input.pulse(ms(119));
        assertEquals(List.of(MOVE_LEFT), commands);

        input.pulse(ms(120));
        input.release(MOVE_LEFT, ms(121));
        input.pulse(ms(150));
        assertEquals(List.of(MOVE_LEFT, SHIFT_LEFT_TO_WALL), commands);
        assertFalse(input.isRepeating());
    }

    @Test
    void useTheMostRecentlyPressedHorizontalKeyAndRespectArr() {
        var input = repeater(HandlingSettings.DEFAULT);
        input.press(MOVE_LEFT, ms(0));
        input.press(MOVE_RIGHT, ms(20));
        input.pulse(ms(139));
        assertEquals(List.of(MOVE_LEFT, MOVE_RIGHT), commands);
        input.pulse(ms(140));
        input.pulse(ms(172));
        input.pulse(ms(173));
        input.release(MOVE_RIGHT, ms(180));
        input.pulse(ms(299));
        input.pulse(ms(300));
        assertEquals(List.of(MOVE_LEFT, MOVE_RIGHT, MOVE_RIGHT, MOVE_RIGHT, MOVE_LEFT), commands);
    }

    @Test
    void treatQuickDownTapsAsSingleStepsEvenAtMaximumFactor() {
        var input = repeater(new HandlingSettings(120, 33, 20, 0));
        input.press(SOFT_DROP, ms(0));
        input.release(SOFT_DROP, ms(80));
        input.press(SOFT_DROP, ms(90));
        input.release(SOFT_DROP, ms(130));
        input.pulse(ms(300));
        assertEquals(List.of(SOFT_DROP, SOFT_DROP), commands);
    }

    @Test
    void repeatSoftDropOnlyAfterHeldAndNeverBurstAfterAStall() {
        var input = repeater(new HandlingSettings(120, 33, 20, 0));
        input.press(SOFT_DROP, ms(0));
        input.pulse(ms(99));
        assertEquals(List.of(SOFT_DROP), commands);
        input.pulse(ms(100));
        input.pulse(ms(152));
        assertEquals(2, commands.size());
        input.pulse(ms(153));
        assertEquals(3, commands.size());
        input.pulse(ms(3000));
        assertEquals(7, commands.size());
    }

    @Test
    void useOnlyGravityAfterTheFirstStepAtFactorOne() {
        var input = repeater(new HandlingSettings(120, 33, 1, 0));
        input.press(SOFT_DROP, ms(0));
        input.pulse(ms(1000));
        assertEquals(List.of(SOFT_DROP), commands);
        assertFalse(input.isRepeating());
    }

    @Test
    void delayAutomaticShiftAfterRotationWithoutDelayingATap() {
        var input = repeater(new HandlingSettings(120, 33, 8, 40));
        input.press(MOVE_LEFT, ms(0));
        input.press(ROTATE_CLOCKWISE, ms(110));
        input.press(ROTATE_CLOCKWISE, ms(115));
        input.pulse(ms(149));
        assertEquals(List.of(MOVE_LEFT, ROTATE_CLOCKWISE), commands);
        input.pulse(ms(150));
        assertEquals(List.of(MOVE_LEFT, ROTATE_CLOCKWISE, MOVE_LEFT), commands);
    }

    @Test
    void stopRepeatingOnPauseAndDoNotRestartUntilANewPress() {
        var input = repeater(HandlingSettings.DEFAULT);
        input.press(MOVE_RIGHT, ms(0));
        input.update(snapshot(GameStatus.PAUSED), ms(80));
        input.pulse(ms(200));
        input.update(snapshot(GameStatus.PLAYING), ms(240));
        input.press(MOVE_RIGHT, ms(250));
        input.pulse(ms(400));
        assertEquals(List.of(MOVE_RIGHT), commands);

        input.release(MOVE_RIGHT, ms(401));
        input.press(MOVE_RIGHT, ms(402));
        assertEquals(List.of(MOVE_RIGHT, MOVE_RIGHT), commands);
        input.reset();
        input.pulse(ms(800));
        assertEquals(2, commands.size());
    }

    @Test
    void suspendWhileClearingAndApplyDcdBeforeRepeatingOnTheNextPiece() {
        var input = repeater(new HandlingSettings(120, 33, 8, 40));
        input.press(MOVE_LEFT, ms(0));
        input.update(snapshot(GameStatus.CLEARING), ms(110));
        input.pulse(ms(200));
        input.update(snapshot(GameStatus.PLAYING), ms(300));
        input.pulse(ms(339));
        assertEquals(List.of(MOVE_LEFT), commands);
        input.pulse(ms(340));
        assertEquals(List.of(MOVE_LEFT, MOVE_LEFT), commands);
    }

    private GameKeyRepeater repeater(HandlingSettings settings) {
        return new GameKeyRepeater(settings, 1000, commands::add);
    }

    private static GameSnapshot snapshot(GameStatus status) {
        return new GameSnapshot(new int[2][2], List.of(), null, 0, status, 1000, null, null,
                List.of(), Map.of(), List.of());
    }

    private static long ms(long value) {
        return value * 1_000_000L;
    }
}
// AI-assisted code end

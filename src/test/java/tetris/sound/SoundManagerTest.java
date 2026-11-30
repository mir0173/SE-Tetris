package tetris.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Test;

/**
 * 소리 규칙: 켜기·끄기, 같은 곡 다시 틀지 않기, 메뉴 소리 겹침 거르기, 줄 수에 따라 높아지는 줄 삭제 소리
 */
class SoundManagerTest {

    // AI-assisted code start (sound)
    private final RecordingOutput output = new RecordingOutput();
    private long now;

    @Test
    void playMusicOnceWhenSameMusicIsRequestedAgain() {
        // given
        SoundManager sound = createManager(true);

        // when: 메뉴 화면끼리 옮겨 다니며 같은 곡을 여러 번 부른다
        sound.playMusic(Music.MENU);
        sound.playMusic(Music.MENU);

        // then: 처음부터 다시 틀지 않는다
        assertEquals(List.of("loop MENU"), output.calls);
    }

    @Test
    void switchMusicWhenScreenNeedsAnotherOne() {
        // given
        SoundManager sound = createManager(true);
        sound.playMusic(Music.MENU);

        // when
        sound.playMusic(Music.GAME);

        // then
        assertEquals(List.of("loop MENU", "loop GAME"), output.calls);
    }

    @Test
    void stayQuietWhenSoundIsOff() {
        // given
        SoundManager sound = createManager(false);

        // when
        sound.playMusic(Music.MENU);
        sound.playSelect();
        sound.playLineClear(4);

        // then
        assertTrue(output.calls.isEmpty());
        assertFalse(sound.isEnabled());
    }

    @Test
    void stopMusicWhenSoundIsTurnedOff() {
        // given
        SoundManager sound = createManager(true);
        sound.playMusic(Music.GAME);

        // when
        sound.setEnabled(false);

        // then
        assertEquals(List.of("loop GAME", "stop"), output.calls);
    }

    @Test
    void resumeMusicOfCurrentScreenWhenSoundIsTurnedOn() {
        // given: 소리를 끈 채로 메뉴 → 게임으로 옮겨 왔다
        SoundManager sound = createManager(false);
        sound.playMusic(Music.MENU);
        sound.playMusic(Music.GAME);

        // when
        sound.setEnabled(true);

        // then: 지금 화면(게임)의 곡을 튼다
        assertEquals(List.of("loop GAME"), output.calls);
    }

    @Test
    void ignoreSameEnabledValue() {
        // given
        SoundManager sound = createManager(true);
        sound.playMusic(Music.MENU);

        // when
        sound.setEnabled(true);

        // then: 곡을 다시 틀지 않는다
        assertEquals(List.of("loop MENU"), output.calls);
    }

    @Test
    void playSelectOnceForKeyAndButtonOfSameEnter() {
        // given
        SoundManager sound = createManager(true);

        // when: Enter 한 번에 키 소리와 버튼 소리가 거의 동시에 온다
        sound.playSelect();
        now += SoundManager.SELECT_GAP_NANOS - 1;
        sound.playSelect();

        // then
        assertEquals(List.of("effect SELECT 1.00"), output.calls);
    }

    @Test
    void playSelectAgainForNextMenuMove() {
        // given
        SoundManager sound = createManager(true);
        sound.playSelect();

        // when: 다음 이동
        now += SoundManager.SELECT_GAP_NANOS;
        sound.playSelect();

        // then
        assertEquals(List.of("effect SELECT 1.00", "effect SELECT 1.00"), output.calls);
    }

    @Test
    void raiseLineClearPitchWithMoreLinesAndCapIt() {
        // given
        SoundManager sound = createManager(true);

        // when: 1줄, 4줄(TETRIS), 아주 긴 연쇄
        sound.playLineClear(1);
        sound.playLineClear(4);
        sound.playLineClear(30);

        // then: 줄이 많을수록 높게, 너무 높아지지는 않게
        assertEquals(List.of("effect LINE_CLEAR 1.00", "effect LINE_CLEAR 1.18",
                String.format(Locale.ROOT, "effect LINE_CLEAR %.2f", SoundManager.MAX_LINE_CLEAR_RATE)), output.calls);
    }

    @Test
    void ignoreLineClearWithoutLines() {
        // given
        SoundManager sound = createManager(true);

        // when
        sound.playLineClear(0);

        // then
        assertTrue(output.calls.isEmpty());
    }

    @Test
    void rejectNullArguments() {
        // given
        SoundManager sound = createManager(true);

        // when & then
        assertThrows(NullPointerException.class, () -> new SoundManager(null, true));
        assertThrows(NullPointerException.class, () -> sound.playMusic(null));
    }

    @Test
    void silentOutputAcceptsEveryCall() {
        // given
        SoundManager sound = new SoundManager(SoundOutput.silent(), true);

        // when & then: 소리 장치 없이도 오류 없이 지나간다
        sound.playMusic(Music.MENU);
        sound.playSelect();
        sound.playLineClear(2);
        sound.setEnabled(false);
        assertFalse(sound.isEnabled());
    }

    private SoundManager createManager(boolean enabled) {
        return new SoundManager(output, enabled, () -> now);
    }

    private static final class RecordingOutput implements SoundOutput {
        private final List<String> calls = new ArrayList<>();

        @Override
        public void loopMusic(Music music) {
            calls.add("loop " + music);
        }

        @Override
        public void stopMusic() {
            calls.add("stop");
        }

        @Override
        public void playEffect(SoundEffect effect, double rate) {
            calls.add(String.format(Locale.ROOT, "effect %s %.2f", effect, rate));
        }
    }
    // AI-assisted code end
}

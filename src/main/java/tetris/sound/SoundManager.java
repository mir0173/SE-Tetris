package tetris.sound;

import java.util.Objects;
import java.util.function.LongSupplier;

// AI-assisted code start (sound)
/**
 * 게임의 소리 규칙.
 * - 설정의 "소리"가 꺼져 있으면 아무것도 틀지 않는다. 껐다 켜면 지금 화면에 맞는 배경음악을 다시 튼다
 * - 같은 배경음악을 다시 부르면 처음부터 다시 틀지 않는다 (메뉴 화면끼리 옮겨 다닐 때 음악이 끊기지 않게)
 * - 메뉴 소리는 아주 짧은 간격으로 겹치면 한 번만 낸다 (Enter 한 번에 키 소리와 버튼 소리가 같이 오는 경우)
 * - 줄 삭제 소리는 한 번에 지운 줄 수(뿌요는 연쇄 수)가 많을수록 조금씩 높게 낸다
 */
public final class SoundManager {

    static final long SELECT_GAP_NANOS = 60_000_000L; // 0.06초 안에 다시 오면 같은 입력으로 본다
    static final double LINE_CLEAR_PITCH_STEP = 0.06;
    static final double MAX_LINE_CLEAR_RATE = 1.5;
    private static final double NORMAL_RATE = 1.0;

    private final SoundOutput output;
    private final LongSupplier clock;
    private boolean enabled;
    private Music wantedMusic;
    private Music playingMusic;
    private boolean selectPlayed;
    private long lastSelectNanos;

    public SoundManager(SoundOutput output, boolean enabled) {
        this(output, enabled, System::nanoTime);
    }

    SoundManager(SoundOutput output, boolean enabled, LongSupplier clock) {
        this.output = Objects.requireNonNull(output, "output");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return enabled;
    }

    /** 설정의 "소리" 값이 바뀌면 부른다 */
    public void setEnabled(boolean enabled) {
        if (this.enabled == enabled) {
            return;
        }
        this.enabled = enabled;
        if (enabled) {
            startWantedMusic();
        } else if (playingMusic != null) {
            output.stopMusic();
            playingMusic = null;
        }
    }

    /** 화면에 맞는 배경음악. 이미 나오는 곡이면 그대로 둔다 */
    public void playMusic(Music music) {
        wantedMusic = Objects.requireNonNull(music, "music");
        startWantedMusic();
    }

    /** 메뉴 이동·선택 소리 */
    public void playSelect() {
        if (!enabled) {
            return;
        }
        long now = clock.getAsLong();
        if (selectPlayed && now - lastSelectNanos < SELECT_GAP_NANOS) {
            return;
        }
        selectPlayed = true;
        lastSelectNanos = now;
        output.playEffect(SoundEffect.SELECT, NORMAL_RATE);
    }

    /**
     * 줄 삭제 소리.
     *
     * @param size 한 번에 지운 줄 수, 뿌요는 연쇄 수 (1 이상일 때만 소리를 낸다)
     */
    public void playLineClear(int size) {
        if (!enabled || size <= 0) {
            return;
        }
        output.playEffect(SoundEffect.LINE_CLEAR, findLineClearRate(size));
    }

    static double findLineClearRate(int size) {
        return Math.min(MAX_LINE_CLEAR_RATE, NORMAL_RATE + LINE_CLEAR_PITCH_STEP * (size - 1));
    }

    private void startWantedMusic() {
        if (!enabled || wantedMusic == null || wantedMusic == playingMusic) {
            return;
        }
        output.loopMusic(wantedMusic);
        playingMusic = wantedMusic;
    }
}
// AI-assisted code end

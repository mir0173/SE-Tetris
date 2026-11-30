package tetris.sound;

// AI-assisted code start (sound)
/**
 * 실제로 소리를 내는 장치. 언제 무엇을 틀지는 {@link SoundManager}가 정하고, 이 interface는 틀기만 한다.
 * 테스트에서는 가짜로 바꿔 끼워 소리 없이 규칙만 확인한다.
 */
public interface SoundOutput {

    /** 배경음악을 처음부터 끝없이 반복한다. 이미 다른 곡이 나오고 있으면 그 곡은 멈춘다 */
    void loopMusic(Music music);

    /** 배경음악을 멈춘다 */
    void stopMusic();

    /**
     * 효과음을 한 번 낸다.
     *
     * @param rate 재생 속도(1.0 = 원래 음 높이, 클수록 높고 짧다)
     */
    void playEffect(SoundEffect effect, double rate);

    /** 아무 소리도 내지 않는 장치 (소리 장치를 쓸 수 없을 때, 앱 통합 테스트) */
    static SoundOutput silent() {
        return new SoundOutput() {
            @Override
            public void loopMusic(Music music) {
            }

            @Override
            public void stopMusic() {
            }

            @Override
            public void playEffect(SoundEffect effect, double rate) {
            }
        };
    }
}
// AI-assisted code end

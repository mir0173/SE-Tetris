package tetris.sound;

import java.net.URL;
import java.util.EnumMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.scene.media.AudioClip;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;

// AI-assisted code start (sound)
/**
 * JavaFX로 소리를 낸다. 배경음악은 MediaPlayer(끝없이 반복), 효과음은 AudioClip(짧고 지연이 적음).
 * 소리 장치가 없거나 파일을 읽지 못해도 게임은 계속되어야 하므로, 실패하면 기록만 남기고 조용히 넘어간다.
 */
public final class JavaFxSoundOutput implements SoundOutput {

    private static final Logger LOGGER = Logger.getLogger(JavaFxSoundOutput.class.getName());
    private static final double MUSIC_VOLUME = 0.35; // 효과음이 잘 들리도록 배경음악은 작게
    private static final double EFFECT_VOLUME = 0.8;
    private static final double CENTER_BALANCE = 0;
    private static final double CENTER_PAN = 0;
    private static final int DEFAULT_PRIORITY = 0;

    private final Map<SoundEffect, AudioClip> clips = new EnumMap<>(SoundEffect.class);
    private MediaPlayer musicPlayer;

    @Override
    public void loopMusic(Music music) {
        stopMusic();
        try {
            MediaPlayer player = new MediaPlayer(new Media(findUrl(music.getResourcePath())));
            player.setCycleCount(MediaPlayer.INDEFINITE);
            player.setVolume(MUSIC_VOLUME);
            // 재생 중 오류는 나중에 따로 알려 온다. 게임은 계속하고 기록만 남긴다
            player.setOnError(() -> LOGGER.log(Level.WARNING, "배경음악 재생 오류: " + music, player.getError()));
            player.play();
            musicPlayer = player;
        } catch (RuntimeException exception) {
            LOGGER.log(Level.WARNING, "배경음악을 틀지 못했습니다: " + music, exception);
        }
    }

    @Override
    public void stopMusic() {
        if (musicPlayer != null) {
            musicPlayer.stop();
            musicPlayer.dispose();
            musicPlayer = null;
        }
    }

    @Override
    public void playEffect(SoundEffect effect, double rate) {
        try {
            AudioClip clip = clips.computeIfAbsent(effect, key -> new AudioClip(findUrl(key.getResourcePath())));
            clip.play(EFFECT_VOLUME, CENTER_BALANCE, rate, CENTER_PAN, DEFAULT_PRIORITY);
        } catch (RuntimeException exception) {
            LOGGER.log(Level.WARNING, "효과음을 내지 못했습니다: " + effect, exception);
        }
    }

    /** 실행 파일(jar) 안의 소리 파일 주소 */
    static String findUrl(String resourcePath) {
        URL url = JavaFxSoundOutput.class.getResource(resourcePath);
        if (url == null) {
            throw new IllegalStateException("소리 파일이 없습니다: " + resourcePath);
        }
        return url.toExternalForm();
    }
}
// AI-assisted code end

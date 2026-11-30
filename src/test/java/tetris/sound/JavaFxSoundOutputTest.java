package tetris.sound;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * 소리 파일이 실행 파일 안에 들어 있고, JavaFX가 읽을 수 있는 형식(PCM WAV)인지 확인한다.
 * 실제로 소리를 내는 부분은 테스트 중에 틀지 않는다.
 */
class JavaFxSoundOutputTest {

    // AI-assisted code start (sound)
    private static final float MIN_SAMPLE_RATE = 22_050f;
    private static final double MAX_EFFECT_SECONDS = 1.0;
    private static final double MIN_MUSIC_SECONDS = 20.0;

    @ParameterizedTest
    @EnumSource(Music.class)
    void packEveryMusicAsPcmWav(Music music) throws Exception {
        // given / when
        double seconds = readSeconds(music.getResourcePath());

        // then: 반복해서 틀 만큼 길다
        assertTrue(seconds >= MIN_MUSIC_SECONDS, music + " " + seconds + "s");
    }

    @ParameterizedTest
    @EnumSource(SoundEffect.class)
    void packEveryEffectAsShortPcmWav(SoundEffect effect) throws Exception {
        // given / when
        double seconds = readSeconds(effect.getResourcePath());

        // then: 효과음은 짧다 (메뉴를 빠르게 움직여도 겹쳐 시끄럽지 않게)
        assertTrue(seconds > 0 && seconds <= MAX_EFFECT_SECONDS, effect + " " + seconds + "s");
    }

    @Test
    void findUrlOfPackedFile() {
        // given / when
        String url = JavaFxSoundOutput.findUrl(Music.MENU.getResourcePath());

        // then
        assertTrue(url.endsWith("bgm-menu.wav"), url);
    }

    @Test
    void rejectMissingFile() {
        // given / when & then
        assertThrows(IllegalStateException.class, () -> JavaFxSoundOutput.findUrl("/sound/missing.wav"));
    }

    private static double readSeconds(String resourcePath) throws IOException, UnsupportedAudioFileException {
        InputStream raw = JavaFxSoundOutputTest.class.getResourceAsStream(resourcePath);
        assertTrue(raw != null, resourcePath + " 파일이 없습니다");
        try (AudioInputStream audio = AudioSystem.getAudioInputStream(new BufferedInputStream(raw))) {
            AudioFormat format = audio.getFormat();
            assertTrue(format.getEncoding() == AudioFormat.Encoding.PCM_SIGNED, resourcePath + " " + format);
            assertTrue(format.getSampleRate() >= MIN_SAMPLE_RATE, resourcePath + " " + format);
            return audio.getFrameLength() / format.getFrameRate();
        }
    }
    // AI-assisted code end
}

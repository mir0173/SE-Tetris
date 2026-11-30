package tetris.sound;

// AI-assisted code start (sound)
/** 짧은 효과음. 파일은 src/main/resources/sound/ 에 있다 */
public enum SoundEffect {
    /** 메뉴 이동과 선택 (같은 소리) */
    SELECT("/sound/ui-select.wav"),
    /** 줄 삭제, 뿌요 연쇄 */
    LINE_CLEAR("/sound/line-clear.wav");

    private final String resourcePath;

    SoundEffect(String resourcePath) {
        this.resourcePath = resourcePath;
    }

    public String getResourcePath() {
        return resourcePath;
    }
}
// AI-assisted code end

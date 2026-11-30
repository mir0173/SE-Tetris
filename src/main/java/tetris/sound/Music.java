package tetris.sound;

// AI-assisted code start (sound)
/** 반복해서 트는 배경음악. 파일은 src/main/resources/sound/ 에 있다 */
public enum Music {
    /** 시작 메뉴, 설정, 스코어보드, 대전 준비, P2P 대기실 */
    MENU("/sound/bgm-menu.wav"),
    /** 1인 게임, 뿌요, 로컬 대전, P2P 대전 */
    GAME("/sound/bgm-game.wav");

    private final String resourcePath;

    Music(String resourcePath) {
        this.resourcePath = resourcePath;
    }

    public String getResourcePath() {
        return resourcePath;
    }
}
// AI-assisted code end

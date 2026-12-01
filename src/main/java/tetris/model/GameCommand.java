package tetris.model;

public enum GameCommand {

    NONE,
    MOVE_LEFT,
    MOVE_RIGHT,
    ROTATE_CLOCKWISE,
    ROTATE_COUNTERCLOCKWISE,
    SOFT_DROP,
    HARD_DROP,
    HOLD,
    PAUSE,
    QUIT_GAME,
    // AI-assisted (handling): ARR 0에서만 내부적으로 생성된다.
    SHIFT_LEFT_TO_WALL,
    SHIFT_RIGHT_TO_WALL;

    /** 설정 화면에서 키를 배정할 수 있는 명령인지 반환한다. */
    public boolean isBindable() {
        return this != NONE && this != SHIFT_LEFT_TO_WALL && this != SHIFT_RIGHT_TO_WALL;
    }
}

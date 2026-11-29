package tetris.model;

public enum GameMode {
    NORMAL,
    ITEM,
    // AI-assisted (redesign) 뿌요 모드. 스코어보드 기록을 나누는 데만 쓰고, 테트리스 Game에는 넘기지 않는다
    PUYO
}
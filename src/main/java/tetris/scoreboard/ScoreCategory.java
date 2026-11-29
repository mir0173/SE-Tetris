package tetris.scoreboard;

import tetris.model.Difficulty;
import tetris.model.GameMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public record ScoreCategory(GameMode mode, Difficulty difficulty) {
    // AI-assisted code start
    /** 뿌요는 난이도 구분이 없다. 뿌요 기록은 모두 이 난이도 하나로 저장하고 비교한다 (AI-assisted, redesign) */
    public static final Difficulty PUYO_DIFFICULTY = Difficulty.NORMAL;

    private static final List<ScoreCategory> ALL_CATEGORIES = createAllCategories();

    public ScoreCategory {
        Objects.requireNonNull(mode, "mode is null");
        Objects.requireNonNull(difficulty, "difficulty is null");
        // AI-assisted (redesign) 뿌요는 어떤 난이도로 만들어도 같은 조합(순위표 하나)이 되게 맞춘다
        if (mode == GameMode.PUYO) {
            difficulty = PUYO_DIFFICULTY;
        }
    }

    public static List<ScoreCategory> getAllCategories() {
        return ALL_CATEGORIES;
    }

    private static List<ScoreCategory> createAllCategories() {
        List<ScoreCategory> categories = new ArrayList<>();
        for (GameMode mode : GameMode.values()) {
            if (mode == GameMode.PUYO) {
                categories.add(new ScoreCategory(mode, PUYO_DIFFICULTY)); // AI-assisted (redesign) 뿌요는 하나
                continue;
            }
            for (Difficulty difficulty : Difficulty.values()) {
                categories.add(new ScoreCategory(mode, difficulty));
            }
        }
        return List.copyOf(categories);
    }

    // AI-assisted code start (redesign)
    /** 난이도로 기록을 나누는 모드인지 (뿌요는 false) */
    public boolean hasDifficulty() {
        return mode != GameMode.PUYO;
    }
    // AI-assisted code end

    /**
     * 난이도는 그대로 두고 모드만 offset만큼 이동한 조합을 반환한다.
     * 양 끝은 이어진다. (마지막 모드에서 다음은 첫 모드, 첫 모드에서 이전은 마지막 모드)
     * 뿌요로 가면 난이도는 {@link #PUYO_DIFFICULTY}가 된다.
     *
     * @param offset 이동할 칸 수 (음수는 이전, 양수는 다음)
     * @return 모드만 바뀐 조합
     */
    public ScoreCategory moveMode(int offset) {
        GameMode[] modes = GameMode.values();
        int movedIndex = Math.floorMod(mode.ordinal() + offset, modes.length);
        return new ScoreCategory(modes[movedIndex], difficulty);
    }

    public ScoreCategory moveDifficulty(int offset) {
        Difficulty[] difficulties = Difficulty.values();
        int movedIndex = Math.floorMod(difficulty.ordinal() + offset, difficulties.length);
        return new ScoreCategory(mode, difficulties[movedIndex]);
    }
    // AI-assisted code end
}
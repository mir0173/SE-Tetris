package tetris.settings;

import java.util.Map;
import java.util.Objects;
import tetris.model.GameCommand;
import tetris.model.Difficulty;

public class GameSettings {

    private static final WindowSize DEFAULT_WINDOW_SIZE = WindowSize.MEDIUM;
    private static final boolean DEFAULT_COLOR_BLIND_MODE = false;
    private static final Difficulty DEFAULT_DIFFICULTY = Difficulty.NORMAL;
    private static final boolean DEFAULT_REDUCED_EFFECTS = false; // AI-assisted (redesign)
    private static final boolean DEFAULT_SOUND_ENABLED = true; // AI-assisted (sound)
    private static final Map<GameCommand, String> DEFAULT_KEY_BINDINGS = Map.of(
        GameCommand.MOVE_LEFT, "LEFT",
        GameCommand.MOVE_RIGHT, "RIGHT",
        GameCommand.SOFT_DROP, "DOWN",
        GameCommand.HARD_DROP, "SPACE",
        GameCommand.ROTATE_CLOCKWISE, "UP",
        GameCommand.ROTATE_COUNTERCLOCKWISE, "Z",
        GameCommand.HOLD, "C",
        GameCommand.PAUSE, "P",
        GameCommand.QUIT_GAME, "ESCAPE"
    );

    private final WindowSize windowSize;
    private final Map<GameCommand, String> keyBindings;
    private final boolean colorBlindMode;
    private final Difficulty difficulty;
    private final BattleKeyBindings battleKeyBindings; // AI-assisted (T17)
    private final boolean reducedEffects; // AI-assisted (redesign) 흔들림·낙하 장식 같은 연출을 줄인다
    private final boolean itemTutorialHidden; // AI-assisted (item tutorial) 1인 아이템 모드 시작 전 안내를 건너뛴다
    private final boolean soundEnabled; // AI-assisted (sound) 배경음악·효과음을 켠다
    private final HandlingSettings handlingSettings; // AI-assisted (handling)

    // AI-assisted code start
    /** 대전 키는 기본값을 쓴다 (대전 키가 생기기 전부터 쓰던 생성자) */
    public GameSettings(WindowSize windowSize, Map<GameCommand, String> keyBindings, boolean colorBlindMode, Difficulty difficulty) {
        this(windowSize, keyBindings, colorBlindMode, difficulty, BattleKeyBindings.defaults());
    }

    /** 효과 줄이기는 끈다 (효과 줄이기가 생기기 전부터 쓰던 생성자) */
    public GameSettings(WindowSize windowSize, Map<GameCommand, String> keyBindings, boolean colorBlindMode,
            Difficulty difficulty, BattleKeyBindings battleKeyBindings) {
        this(windowSize, keyBindings, colorBlindMode, difficulty, battleKeyBindings, DEFAULT_REDUCED_EFFECTS);
    }

    public GameSettings(WindowSize windowSize, Map<GameCommand, String> keyBindings, boolean colorBlindMode,
            Difficulty difficulty, BattleKeyBindings battleKeyBindings, boolean reducedEffects) {
        this(windowSize, keyBindings, colorBlindMode, difficulty, battleKeyBindings, reducedEffects, false,
                DEFAULT_SOUND_ENABLED, HandlingSettings.DEFAULT);
    }

    // AI-assisted: 모든 값을 받는 생성자
    private GameSettings(WindowSize windowSize, Map<GameCommand, String> keyBindings, boolean colorBlindMode,
            Difficulty difficulty, BattleKeyBindings battleKeyBindings, boolean reducedEffects,
            boolean itemTutorialHidden, boolean soundEnabled, HandlingSettings handlingSettings) {
        if (difficulty == null) {
            throw new NullPointerException("null difficulty");
        }
        if (battleKeyBindings == null) {
            throw new NullPointerException("null battleKeyBindings");
        }
        this.windowSize = windowSize;
        this.keyBindings = Map.copyOf(keyBindings);
        this.colorBlindMode = colorBlindMode;
        this.difficulty = difficulty;
        this.battleKeyBindings = battleKeyBindings;
        this.reducedEffects = reducedEffects;
        this.itemTutorialHidden = itemTutorialHidden;
        this.soundEnabled = soundEnabled;
        this.handlingSettings = Objects.requireNonNull(handlingSettings, "handlingSettings");
    }
    // AI-assisted code end

    public static Map<GameCommand, String> getDefaultKeyBindings() {
        return DEFAULT_KEY_BINDINGS;
    }

    // AI-assisted code start
    public static WindowSize getDefaultWindowSize() {
        return DEFAULT_WINDOW_SIZE;
    }
    // AI-assisted code end

    public static GameSettings defaults() {
        return new GameSettings(DEFAULT_WINDOW_SIZE, DEFAULT_KEY_BINDINGS, DEFAULT_COLOR_BLIND_MODE, DEFAULT_DIFFICULTY);
    }

    public WindowSize getWindowSize() {
        return windowSize;
    }

    public Map<GameCommand, String> getKeyBindings() {
        return keyBindings;
    }

    public boolean isColorBlindMode() {
        return colorBlindMode;
    }

    public static Difficulty getDefaultDifficulty() {
        return DEFAULT_DIFFICULTY;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    // AI-assisted code start
    public BattleKeyBindings getBattleKeyBindings() {
        return battleKeyBindings;
    }

    public boolean isReducedEffects() {
        return reducedEffects;
    }

    // AI-assisted code start (item tutorial)
    public boolean isItemTutorialHidden() {
        return itemTutorialHidden;
    }

    /** 아이템 안내 다시 보지 않기만 바꾼 새 설정을 만든다 (다른 값은 그대로) */
    public GameSettings withItemTutorialHidden(boolean hidden) {
        return new GameSettings(windowSize, keyBindings, colorBlindMode, difficulty, battleKeyBindings,
                reducedEffects, hidden, soundEnabled, handlingSettings);
    }
    // AI-assisted code end

    // AI-assisted code start (sound)
    public boolean isSoundEnabled() {
        return soundEnabled;
    }

    /** 소리 켜기·끄기만 바꾼 새 설정을 만든다 (다른 값은 그대로) */
    public GameSettings withSoundEnabled(boolean enabled) {
        return new GameSettings(windowSize, keyBindings, colorBlindMode, difficulty, battleKeyBindings,
                reducedEffects, itemTutorialHidden, enabled, handlingSettings);
    }
    // AI-assisted code end

    // AI-assisted code start (handling)
    public HandlingSettings getHandlingSettings() {
        return handlingSettings;
    }

    /** 조작 감도만 바꾼 새 설정을 만든다. */
    public GameSettings withHandlingSettings(HandlingSettings handlingSettings) {
        return new GameSettings(windowSize, keyBindings, colorBlindMode, difficulty, battleKeyBindings,
                reducedEffects, itemTutorialHidden, soundEnabled, handlingSettings);
    }
    // AI-assisted code end
    // AI-assisted code end
}

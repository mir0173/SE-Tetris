package tetris.settings;

// AI-assisted code start (handling)
/** 테트리스에서 키를 누르고 있을 때 적용하는 조작 감도. */
public record HandlingSettings(int dasMillis, int arrMillis, int softDropFactor, int dcdMillis) {

    public static final int MIN_DAS_MILLIS = 50;
    public static final int MAX_DAS_MILLIS = 300;
    public static final int MAX_ARR_MILLIS = 100;
    public static final int MIN_SOFT_DROP_FACTOR = 1;
    public static final int MAX_SOFT_DROP_FACTOR = 20;
    public static final int MAX_DCD_MILLIS = 50;

    public static final HandlingSettings DEFAULT = new HandlingSettings(120, 33, 8, 0);

    public HandlingSettings {
        dasMillis = Math.clamp(dasMillis, MIN_DAS_MILLIS, MAX_DAS_MILLIS);
        arrMillis = Math.clamp(arrMillis, 0, MAX_ARR_MILLIS);
        softDropFactor = Math.clamp(softDropFactor, MIN_SOFT_DROP_FACTOR, MAX_SOFT_DROP_FACTOR);
        dcdMillis = Math.clamp(dcdMillis, 0, MAX_DCD_MILLIS);
    }
}
// AI-assisted code end

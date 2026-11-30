package tetris.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ItemGeneratorTest {

    // AI-assisted code start
    private static final int ONLY_WEIGHT = 1;
    private static final int ZERO_WEIGHT = 0;
    private static final int SAMPLE_COUNT = 100;
    private static final int DISTRIBUTION_DRAW_COUNT = 100_000;
    private static final int RANDOM_SEED = 12345;
    private static final int EXPECTED_CELL_INDEX_COUNT = Item.MAX_CELL_INDEX + 1;
    private static final int NEGATIVE_WEIGHT = -1;
    private static final double RELATIVE_TOLERANCE = 0.05;

    @Test // 기본 가중치로 아이템 5종이 같은 확률(각 20%)로 나오는지 확인하는 테스트
    void generateEveryItemTypeWithEqualProbability() {
        // given: 기본 가중치로 아이템 생성기를 준비한다.
        ItemGenerator generator = new ItemGenerator(new Random(RANDOM_SEED));
        Map<ItemType, Integer> counts = new EnumMap<>(ItemType.class);
        for (ItemType type : ItemType.values()) {
            counts.put(type, 0);
        }

        // when: 100,000번 추첨해 아이템 종류별 횟수를 센다.
        for (int draw = 0; draw < DISTRIBUTION_DRAW_COUNT; draw++) {
            ItemType type = generator.generateNext().type();
            counts.put(type, counts.get(type) + 1);
        }

        // then: 각 종류가 기대 비율의 상대 오차 5% 이내로 나온다.
        double expectedRatio = 1.0 / ItemType.values().length;
        for (ItemType type : ItemType.values()) {
            assertWithinTolerance(counts.get(type), DISTRIBUTION_DRAW_COUNT, expectedRatio);
        }
        // 위의 모든 assert를 통과했을 시 아래 출력
        System.out.println("[REQ2-아이템] 아이템 5종 같은 확률(각 20%) PASS");
    }

    @Test // 블록 한 칸에 붙는 아이템의 칸 번호(0~3)가 같은 확률로 정해지는지 확인하는 테스트
    void generateEmbeddedCellIndexWithEqualProbability() {
        // given: L, B만 가중치 1인 생성기를 준비한다.
        ItemGenerator generator = new ItemGenerator(
                new Random(RANDOM_SEED),
                weightsWithOnlyEmbeddedItems()
        );
        int[] counts = new int[EXPECTED_CELL_INDEX_COUNT];

        // when: 100,000번 추첨해 아이템이 붙은 칸 번호별 횟수를 센다.
        for (int draw = 0; draw < DISTRIBUTION_DRAW_COUNT; draw++) {
            int cellIndex = generator.generateNext().cellIndex();
            counts[cellIndex]++;
        }

        // then: 각 칸 번호가 기대 비율의 상대 오차 5% 이내로 나온다.
        double expectedRatio = 1.0 / (Item.MAX_CELL_INDEX + 1);
        for (int cellIndex = 0; cellIndex < counts.length; cellIndex++) {
            assertWithinTolerance(counts[cellIndex], DISTRIBUTION_DRAW_COUNT, expectedRatio);
        }
        // 위의 모든 assert를 통과했을 시 아래 출력
        System.out.println("[REQ2-아이템] L·B 붙는 칸 0~3 같은 확률(각 25%) PASS");
    }

    @ParameterizedTest
    @EnumSource(ItemType.class)
    void generateOnlyWeightedItemType(ItemType selectedType) {
        ItemGenerator generator = new ItemGenerator(new Random(RANDOM_SEED), weightsWithOnly(selectedType, ONLY_WEIGHT));

        for (int count = 0; count < SAMPLE_COUNT; count++) {
            assertEquals(selectedType, generator.generateNext().type());
        }
    }

    @Test
    void generateEveryEmbeddedCellIndexOverEnoughSamples() {
        ItemGenerator generator = new ItemGenerator(
                new Random(RANDOM_SEED),
                weightsWithOnlyEmbeddedItems()
        );
        boolean[] seen = new boolean[EXPECTED_CELL_INDEX_COUNT];

        for (int count = 0; count < SAMPLE_COUNT; count++) {
            int cellIndex = generator.generateNext().cellIndex();
            assertTrue(cellIndex >= 0 && cellIndex <= Item.MAX_CELL_INDEX);
            seen[cellIndex] = true;
        }

        for (boolean cellIndexSeen : seen) {
            assertTrue(cellIndexSeen);
        }
    }

    @Test
    void generateStandaloneItemWithoutEmbeddedCell() {
        ItemGenerator generator = new ItemGenerator(
                new Random(RANDOM_SEED),
                weightsWithOnly(ItemType.SLOW, ONLY_WEIGHT)
        );

        for (int count = 0; count < SAMPLE_COUNT; count++) {
            assertEquals(Item.NOT_EMBEDDED, generator.generateNext().cellIndex());
        }
    }

    @Test
    void produceSameSequenceForSameSeed() {
        ItemGenerator first = new ItemGenerator(new Random(RANDOM_SEED));
        ItemGenerator second = new ItemGenerator(new Random(RANDOM_SEED));

        for (int count = 0; count < SAMPLE_COUNT; count++) {
            assertEquals(first.generateNext(), second.generateNext());
        }
    }

    @Test
    void rejectNullRandom() {
        assertThrows(NullPointerException.class, () -> new ItemGenerator(null, validWeights()));
    }

    @Test
    void rejectNullWeights() {
        assertThrows(NullPointerException.class, () -> new ItemGenerator(new Random(RANDOM_SEED), null));
    }

    @Test
    void rejectMissingItemTypeWeight() {
        Map<ItemType, Integer> weights = validWeights();
        weights.remove(ItemType.SPECIAL_I);

        assertThrows(
                IllegalArgumentException.class,
                () -> new ItemGenerator(new Random(RANDOM_SEED), weights)
        );
    }

    @Test
    void rejectNegativeWeight() {
        Map<ItemType, Integer> weights = validWeights();
        weights.put(ItemType.SLOW, NEGATIVE_WEIGHT);

        assertThrows(
                IllegalArgumentException.class,
                () -> new ItemGenerator(new Random(RANDOM_SEED), weights)
        );
    }

    @Test
    void rejectZeroTotalWeight() {
        Map<ItemType, Integer> weights = zeroWeights();

        assertThrows(
                IllegalArgumentException.class,
                () -> new ItemGenerator(new Random(RANDOM_SEED), weights)
        );
    }

    private Map<ItemType, Integer> validWeights() {
        Map<ItemType, Integer> weights = zeroWeights();
        weights.put(ItemType.LINE_CLEAR, ONLY_WEIGHT);
        return weights;
    }

    private Map<ItemType, Integer> zeroWeights() {
        Map<ItemType, Integer> weights = new EnumMap<>(ItemType.class);
        for (ItemType type : ItemType.values()) {
            weights.put(type, ZERO_WEIGHT);
        }
        return weights;
    }

    private Map<ItemType, Integer> weightsWithOnly(ItemType selectedType, int weight) {
        Map<ItemType, Integer> weights = zeroWeights();
        weights.put(selectedType, weight);
        return weights;
    }

    private Map<ItemType, Integer> weightsWithOnlyEmbeddedItems() {
        Map<ItemType, Integer> weights = zeroWeights();
        weights.put(ItemType.LINE_CLEAR, ONLY_WEIGHT);
        weights.put(ItemType.BLOCK_GENERATE, ONLY_WEIGHT);
        return weights;
    }

    private void assertWithinTolerance(int count, int total, double expectedRatio) {
        double actualRatio = (double) count / total;
        assertTrue(
                Math.abs(actualRatio - expectedRatio) <= expectedRatio * RELATIVE_TOLERANCE,
                "actual ratio " + actualRatio + ", expected " + expectedRatio);
    }
    // AI-assisted code end
}

package tetris.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * 여러 칸으로 나뉜 메뉴의 방향키 이동 계산.
 * 예시 배치: 왼쪽 칸 [0, 1, 2], 오른쪽 칸 [3, 4, 5, 6, 7], 아래 줄 [8]
 */
class GridNavigatorTest {

    // AI-assisted code start
    private static final List<Integer> LEFT = List.of(0, 1, 2);
    private static final List<Integer> RIGHT = List.of(3, 4, 5, 6, 7);
    private static final List<Integer> FOOTER = List.of(8);

    @Test
    void moveDownAndUpInsideColumn() {
        // given
        GridNavigator navigator = create(0);

        // when / then
        assertEquals(1, navigator.moveDown());
        assertEquals(2, navigator.moveDown());
        assertEquals(1, navigator.moveUp());
    }

    @Test
    void moveFromColumnBottomToFooterAndBackToTopOfSameColumn() {
        // given: 오른쪽 칸 맨 아래
        GridNavigator navigator = create(7);

        // when / then: 아래 줄로 갔다가, 다시 ↓면 오른쪽 칸 맨 위
        assertEquals(8, navigator.moveDown());
        assertEquals(3, navigator.moveDown());
    }

    @Test
    void moveUpFromColumnTopToFooterAndThenToBottomOfThatColumn() {
        // given: 왼쪽 칸 맨 위
        GridNavigator navigator = create(0);

        // when / then
        assertEquals(8, navigator.moveUp());
        assertEquals(2, navigator.moveUp());
    }

    @Test
    void moveSidewaysToSameHeight() {
        // given: 왼쪽 칸 두 번째
        GridNavigator navigator = create(1);

        // when / then
        assertEquals(4, navigator.moveRight());
        assertEquals(1, navigator.moveLeft());
    }

    @Test
    void moveToBottomOfShorterColumn() {
        // given: 오른쪽 칸 다섯 번째 (왼쪽 칸은 세 줄)
        GridNavigator navigator = create(7);

        // when / then
        assertEquals(2, navigator.moveLeft());
    }

    @Test
    void stayAtOuterColumnsAndFooterWhenMovingSideways() {
        // given
        GridNavigator left = create(0);
        GridNavigator right = create(3);
        GridNavigator footer = create(8);

        // when / then: 바깥쪽이나 아래 줄에서는 옆으로 가지 않는다
        assertEquals(0, left.moveLeft());
        assertEquals(3, right.moveRight());
        assertEquals(8, footer.moveLeft());
        assertEquals(8, footer.moveRight());
    }

    @Test
    void rememberColumnChosenByClick() {
        // given: 클릭으로 오른쪽 칸을 고른 뒤 아래 줄로 간다
        GridNavigator navigator = create(0);
        navigator.select(5);
        navigator.moveDown();
        navigator.moveDown();
        assertEquals(8, navigator.moveDown());

        // when / then: 아래 줄에서 ↓면 오른쪽 칸 맨 위
        assertEquals(3, navigator.moveDown());
    }

    @Test
    void walkThroughSeveralFooterItems() {
        // given: 아래 줄이 두 개
        GridNavigator navigator = new GridNavigator(List.of(LEFT, RIGHT), List.of(8, 9), 2);

        // when / then
        assertEquals(8, navigator.moveDown());
        assertEquals(9, navigator.moveDown());
        assertEquals(0, navigator.moveDown());
        assertEquals(9, navigator.moveUp());
    }

    @Test
    void rejectUnknownItemAndEmptyColumn() {
        // given / when / then
        assertThrows(IllegalArgumentException.class, () -> create(99));
        assertThrows(IllegalArgumentException.class, () -> create(0).select(42));
        assertThrows(IllegalArgumentException.class,
                () -> new GridNavigator(List.of(LEFT, List.of()), FOOTER, 0));
    }

    private static GridNavigator create(int start) {
        return new GridNavigator(List.of(LEFT, RIGHT), FOOTER, start);
    }
    // AI-assisted code end
}

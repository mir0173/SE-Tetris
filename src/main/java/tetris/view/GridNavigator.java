package tetris.view;

import java.util.ArrayList;
import java.util.List;

// AI-assisted code start (redesign)
/**
 * 여러 칸(열)으로 나뉜 메뉴에서 방향키로 움직일 위치를 계산한다. 화면과는 관계없는 순수 계산이다.
 *
 * <pre>
 *   칸 0      칸 1
 *   [ 0 ]     [ 6 ]
 *   [ 1 ]     [ 7 ]
 *    ...       ...
 *   [   아래 줄: 16   ]   ← 모든 칸 아래에 놓인 줄 (예: "메뉴로" 버튼)
 * </pre>
 *
 * - 항목은 정수 번호로 부르고, 각 칸은 위에서 아래 순서의 항목 번호 목록이다.
 * - ↑/↓: 같은 칸 안에서 움직인다. 칸 맨 아래에서 ↓면 아래 줄로, 아래 줄 끝에서 ↓면 마지막에 있던 칸의 맨 위로 돌아간다.
 *   (↑는 반대 방향으로 같다)
 * - ←/→: 옆 칸의 같은 높이로 간다. 옆 칸이 짧으면 그 칸의 맨 아래로 간다. 양 끝 칸과 아래 줄에서는 움직이지 않는다.
 */
final class GridNavigator {

    private final List<List<Integer>> columns;
    private final List<Integer> footer;
    private int current;
    private int lastColumn;

    /**
     * @param columns 칸 목록 (각 칸은 위에서 아래 순서의 항목 번호, 비어 있으면 안 됨)
     * @param footer  모든 칸 아래에 놓인 항목 번호 (없으면 빈 목록)
     * @param start   처음 선택할 항목 번호
     */
    GridNavigator(List<List<Integer>> columns, List<Integer> footer, int start) {
        if (columns.isEmpty() || columns.stream().anyMatch(List::isEmpty)) {
            throw new IllegalArgumentException("칸은 하나 이상이고 비어 있으면 안 된다");
        }
        List<List<Integer>> copies = new ArrayList<>();
        for (List<Integer> column : columns) {
            copies.add(List.copyOf(column));
        }
        this.columns = List.copyOf(copies);
        this.footer = List.copyOf(footer);
        select(start);
    }

    int getCurrent() {
        return current;
    }

    /** 클릭 등으로 항목을 바로 고른다. 칸 안의 항목이면 그 칸을 기억한다 */
    void select(int item) {
        if (findColumn(item) < 0 && !footer.contains(item)) {
            throw new IllegalArgumentException("없는 항목: " + item);
        }
        current = item;
        int column = findColumn(item);
        if (column >= 0) {
            lastColumn = column;
        }
    }

    int moveUp() {
        return moveVertically(-1);
    }

    int moveDown() {
        return moveVertically(1);
    }

    int moveLeft() {
        return moveSideways(-1);
    }

    int moveRight() {
        return moveSideways(1);
    }

    // 칸과 아래 줄을 위에서 아래로 이어 붙인 한 줄(지금 칸 + 아래 줄)에서 앞뒤로 움직이고, 양 끝은 이어진다
    private int moveVertically(int direction) {
        List<Integer> path = new ArrayList<>(columns.get(lastColumn));
        path.addAll(footer);
        int index = path.indexOf(current);
        current = path.get(Math.floorMod(index + direction, path.size()));
        return current;
    }

    private int moveSideways(int direction) {
        int column = findColumn(current);
        int target = column + direction;
        if (column < 0 || target < 0 || target >= columns.size()) {
            return current;
        }
        int row = columns.get(column).indexOf(current);
        List<Integer> targetColumn = columns.get(target);
        current = targetColumn.get(Math.min(row, targetColumn.size() - 1));
        lastColumn = target;
        return current;
    }

    private int findColumn(int item) {
        for (int column = 0; column < columns.size(); column++) {
            if (columns.get(column).contains(item)) {
                return column;
            }
        }
        return -1;
    }
}
// AI-assisted code end

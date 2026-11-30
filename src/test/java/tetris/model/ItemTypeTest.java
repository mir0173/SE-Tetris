package tetris.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import tetris.view.BlockRenderer;

class ItemTypeTest {

    // AI-assisted code start
    private static final int UNKNOWN_ITEM_CODE = 0;
    private static final int OTHER_UNKNOWN_ITEM_CODE = 99;
    private static final int MINIMUM_ITEM_CODE = 0;

    @Test // 모든 아이템 종류의 문자가 서로 다르고 일반 블록 문자와 겹치지 않는지 확인하는 테스트
    void useDistinctItemSymbols() {
        // given: 아이템 문자를 모을 집합을 준비한다.
        Set<Character> symbols = new HashSet<>();

        // when: 모든 아이템 종류의 문자를 집합에 넣는다.
        for (ItemType type : ItemType.values()) {
            assertTrue(symbols.add(type.getSymbol()), "duplicate item symbol: " + type);
            assertFalse(
                    BlockRenderer.BLOCK_GLYPH.equals(String.valueOf(type.getSymbol())),
                    "item symbol matches regular block glyph: " + type);
        }

        // then: 모든 아이템 문자가 고유하고 일반 블록 문자와 다르다.
        assertEquals(ItemType.values().length, symbols.size());
        // 위의 모든 assert를 통과했을 시 아래 출력
        System.out.println("[REQ2-아이템] 아이템마다 다른 문자 PASS");
    }

    @Test
    void findEveryItemTypeByItsCode() {
        for (ItemType type : ItemType.values()) {
            assertEquals(type, ItemType.findTypeByCode(type.getItemCode()));
        }
    }

    @Test
    void returnNullForUnknownItemCode() {
        assertNull(ItemType.findTypeByCode(UNKNOWN_ITEM_CODE));
        assertNull(ItemType.findTypeByCode(OTHER_UNKNOWN_ITEM_CODE));
    }

    @Test
    void mapDedicatedPieceTypes() {
        assertNull(ItemType.LINE_CLEAR.getDedicatedPieceType());
        assertNull(ItemType.BLOCK_GENERATE.getDedicatedPieceType());
        assertEquals(PieceType.SLOW, ItemType.SLOW.getDedicatedPieceType());
        assertEquals(PieceType.HEAVY_WEIGHT, ItemType.HEAVY_WEIGHT.getDedicatedPieceType());
        assertEquals(PieceType.SPECIAL_I, ItemType.SPECIAL_I.getDedicatedPieceType());
    }

    @Test
    void matchEmbeddedStateToDedicatedPieceMapping() {
        for (ItemType type : ItemType.values()) {
            assertEquals(type.getDedicatedPieceType() == null, type.isEmbedded());
        }
    }

    @Test
    void useDistinctPositiveItemCodes() {
        Set<Integer> itemCodes = new HashSet<>();

        for (ItemType type : ItemType.values()) {
            assertTrue(type.getItemCode() > MINIMUM_ITEM_CODE);
            assertTrue(itemCodes.add(type.getItemCode()));
        }
    }
    // AI-assisted code end
}

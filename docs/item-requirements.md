# 아이템 요구사항 명세

근거: Req2 p.7~p.10, Req3 p.13. 이 문서의 규칙은 아래 검증 칸의 테스트와 게임 안의 아이템 안내 화면(아이템 모드 시작 전)에서 확인할 수 있다.

## 1. 공통 규칙

| ID | 규칙 | 수용 기준 | 검증 |
| --- | --- | --- | --- |
| ITEM-C-01 | 아이템 모드에서 지운 줄을 플레이어별로 누적해 10줄마다 아이템 하나를 예약한다. 10줄을 넘긴 만큼은 다음 아이템에 이월한다. `L`로 지운 줄은 포함하고, 무게추가 부순 칸은 줄 삭제가 아니므로 세지 않는다. | 9줄에서 2줄을 지우면 아이템이 예약되고, 이후 9줄을 더 지우면 다음 아이템이 예약된다. `L`로 지운 줄도 개수에 더해지고, 무게추가 블록을 부숴도 개수는 늘지 않는다. | `GameItemTest.spawnItemAfterTenthClearedLineInItemMode`, `GameItemTest.carryExcessClearedLinesTowardNextItem`, `GameItemTest.countLineClearItemRowTowardNextItem`, `GameItemTest.doNotCountHeavyWeightDestroyedCellsTowardNextItem` |
| ITEM-C-02 | 예약된 아이템은 다음 블록 미리보기에 새로 나타나는 블록에 붙는다. 이미 미리보기에 있던 블록은 일반 블록으로 나온다. | 10줄째를 지운 직후 미리보기의 새 블록에 아이템이 표시된다. | `GameItemTest.spawnItemAfterTenthClearedLineInItemMode`, 기존 미리보기 블록이 일반 블록으로 나오는 것은 직접 확인 |
| ITEM-C-03 | 일반 모드에서는 아이템이 나오지 않는다. | 일반 모드에서 10줄 이상 지워도 아이템이 없다. | `GameItemTest.doNotSpawnItemAfterTenthClearedLineInNormalMode` |
| ITEM-C-04 | 아이템 5종은 같은 확률(가중치 10)로 선택한다. 블록 한 칸에 붙는 아이템(`L`, `B`)은 붙는 칸을 0~3번 중 무작위로 정한다. | 10만 번 생성하면 5종은 각각 20%, 붙는 칸 0~3번은 각각 25%에서 상대 오차 5% 이내로 나온다. | `ItemGeneratorTest.generateEveryItemTypeWithEqualProbability`, `ItemGeneratorTest.generateEmbeddedCellIndexWithEqualProbability` |
| ITEM-C-05 | 아이템마다 다른 문자를 쓴다(`L`, `B`, `S`, `▣`, `★`). 아이템 칸은 블록 색 위에 흰 칸과 빨간 굵은 글자로 그려 일반 칸(흐린 `O`)과 구분한다. 색맹 모드에서도 같은 방식으로 그리고, 아이템 블록의 색도 색맹 모드 색상표를 따른다. | 미리보기·낙하 중·고정 후 모두 아이템 칸이 흰 칸 + 빨간 글자로 보인다. | `ItemTypeTest.useDistinctItemSymbols`, `BlockRendererTest.drawItemBlockShowsWhiteBoxWithItemLetter`, `BlockRendererTest.everyPieceTypeHasItsOwnColor`, `BlockRendererTest.colorOfFollowsColorBlindSetting` |
| ITEM-C-06 | 아이템으로 지운 줄은 일반 줄과 같은 공식(100 × 줄 수² × 레벨)으로 점수를 받는다. 무게추가 부순 칸은 점수가 없다. | `L` 줄 하나를 지우면 100 × 레벨이 오르고, 무게추가 뚫는 동안 점수가 오르지 않는다. | `GameLineClearItemTest.applyBonusForAllRowsClearedTogether`, `GameItemTest.drillWithHeavyWeightItemAndIgnoreInputUntilFloor` |
| ITEM-C-07 | 아이템 블록도 홀드할 수 있고, 홀드해도 아이템은 유지된다. | 아이템 블록을 홀드했다 꺼내면 같은 아이템이 같은 칸에 붙어 있다. | `GameItemTest.keepItemWhenItemPieceIsHeld` |
| ITEM-C-08 | 대전(로컬·P2P)에서는 각자 아이템을 얻고, 효과는 사용한 플레이어의 게임에만 적용한다. 한 번에 2줄 이상 지우면 공격 줄을 보내며 `L`로 지운 줄도 센다. 특수 I로 4줄을 지우면 공격 줄이 2배(8줄)가 된다(ITEM-03). 공격 줄은 회색 공격 칸으로만 전달하고 아이템은 넘기지 않는다. | 아이템 대전에서 `S` 효과는 발동한 쪽만 느려진다. `L` 줄을 포함해 2줄 이상 지우면 상대 공격 대기 칸에 회색 줄이 나타난다. | `MatchManagerTest.relayOnlyWhenTwoOrMoreLinesCleared`, `GameBattleTest.recordAttackRowsOnTwoLineClear`, `GameItemTest.recordLineClearItemRowAsAttackRow`, `GameItemTest.keepItemCodesOutOfAttackRows`, 자기 게임 적용은 직접 확인 |

## 2. 아이템별 명세

### ITEM-01 블록 생성 `B` (팀 설계)
- 형태: 일반 블록 7종 중 한 칸에 `B`가 붙는다.
- 발동: `B` 칸이 줄 삭제나 무게추로 부서질 때.
- 효과: 가로 두 칸짜리 특수 블록(`OO`)을 다음 미리보기에 예약한다.
- 예외: 10줄 아이템 예약과 겹치면 아이템을 먼저 미리보기에 표시하고, 특수 블록 예약은 유지해 그 다음에 나온다.
- 수용 기준: `B` 칸이 있는 줄을 지우면 다음 미리보기에 가로 두 칸 블록이 나온다.
- 검증: `GameItemTest.reserveSpecialBlockAfterBlockGenerateItemIsDestroyed`, `GameItemTest.showItemBeforeSpecialBlockWhenBothAreReserved`

### ITEM-02 속도 저하 `S` (팀 설계)
- 형태: 한 칸짜리 전용 블록. 칸 전체가 `S`이다.
- 발동: 보드에 고정된 `S` 칸이 줄 삭제나 무게추로 부서질 때.
- 효과: 그 플레이어의 낙하 간격이 20초 동안 2배가 된다.
- 예외: 일시정지 중에는 남은 시간이 줄지 않는다. 효과 중에 다시 발동하면 남은 시간이 20초로 다시 시작된다(누적되지 않음).
- 수용 기준: `S` 칸을 부순 뒤 블록이 눈에 띄게 느리게 떨어지고, 20초 뒤 원래 속도로 돌아온다.
- 검증: `GameItemTest.slowItemDoublesIntervalAndExpiresWhilePausedTimeIsPreserved`, `GameItemTest.restartSlowDurationWhenSlowIsDestroyedAgain`

### ITEM-03 특수 I `★` (팀 설계)
- 형태: I 모양(`OOOO`) 전용 블록. 네 칸 모두 `★`이다.
- 발동: 이 블록을 고정해 한 번에 4줄을 지울 때.
- 효과: 이 블록이 현재 블록이 된 뒤 얻은 점수(낙하 점수 + 줄 삭제 점수)가 2배가 된다. 대전에서는 공격 줄도 2배가 되어, 지운 4줄을 같은 순서로 한 번 더 보내 상대에게 8줄이 넘어간다.
- 예외: 1~3줄을 지우면 기존 점수와 기존 공격 줄만 적용한다. 홀드에서 특수 I를 꺼낸 경우, 그 전에 다른 블록이 얻은 점수는 2배가 되지 않는다. 받는 쪽 공격 대기 칸의 최대 10줄 제한은 그대로 적용되어, 넘치는 아래쪽 줄은 잘린다.
- 근거: 4줄을 지우고 8줄을 보내는 것은 Req3 p.4의 기본 공격 규칙과 다르지만, Req3 p.5 "아이템 사용에 관한 규칙은 자유롭게 결정"에 따른 팀 규칙이다. 1인 모드에서는 공격 줄을 받을 상대가 없어 점수 2배만 보인다.
- 수용 기준: 4줄을 한 번에 지우면 같은 상황의 일반 I 블록보다 정확히 2배의 점수가 오르고, 대전 상대의 공격 대기 칸에 8줄이 나타난다(대기 칸이 비어 있을 때).
- 검증: `GameItemTest.doubleSpecialITetrisScoreIncreaseOnlyForThatPiece`, `GameItemTest.doNotDoubleSpecialIScoreForFewerThanFourLines`, `GameItemTest.excludeOtherPieceScoreWhenSpecialIIsSwappedInFromHold`, `GameItemTest.sendSpecialITetrisAttackRowsTwice`, `GameItemTest.doubleOnlyRowsFromSpecialITetris`, `GameItemTest.keepAttackRowsForSpecialIUnderFourLines`, `GameItemTest.capSpecialITetrisAttackAtTenPendingRows`

### ITEM-04 줄 삭제 `L` (요구사항 제공, Req2 p.8)
- 형태: 일반 블록 7종 중 한 칸에 `L`이 붙는다.
- 발동: 블록이 바닥이나 다른 블록에 닿아 고정될 때. `L` 블록은 고정 지연 없이 닿는 즉시 고정된다.
- 효과: `L`이 있는 줄을 꽉 차지 않아도 지운다. 같은 줄이 이미 꽉 차 있으면 한 번만 지운다.
- 수용 기준: 빈칸이 있는 줄에 `L`을 놓으면 그 줄만 지워지고 위 블록이 내려온다.
- 검증: `GameItemTest.clearLineContainingLineClearItemImmediately`, `GameItemTest.keepImmediateLandingEffectsWithoutStartingLockDelay`, `GameLineClearItemTest.countRowOnlyOnceWhenItemRowIsAlsoFull`

### ITEM-05 무게추 `▣` (요구사항 제공, Req2 p.9)
- 형태: `OO / OOOO` 모양(너비 4) 전용 블록. 모든 칸이 `▣`이고 회전하지 않는다.
- 발동: 처음 바닥이나 다른 블록에 닿을 때. 고정 지연 없이 바로 시작한다.
- 효과: 0.05초마다 한 칸씩 내려가며 4칸 너비 안의 블록(공격 줄 포함)을 모두 부수고, 보드 맨 아래에 닿으면 그 자리에 고정된다. 부서진 칸의 `B`, `S` 효과는 발동한다.
- 예외: 닿기 전에는 자유롭게 좌우 이동할 수 있다. 닿은 뒤에는 이동·회전·하드 드롭·홀드를 모두 막는다(일시정지와 종료는 가능).
- 수용 기준: 쌓인 블록 위로 떨어뜨리면 4칸 너비 안의 블록만 사라지고 무게추가 바닥에 남는다. 뚫는 동안 좌우 키가 먹지 않는다.
- 검증: `GameItemTest.drillWithHeavyWeightItemAndIgnoreInputUntilFloor`, `GameItemTest.drillOnlyInsideHeavyWeightWidthAndStayAtBottom`, `GameItemTest.keepImmediateLandingEffectsWithoutStartingLockDelay`, `GameItemTest.triggerDestroyedItemEffectWhenHeavyWeightDrillsThroughIt`, 회전 불가와 공격 줄 파괴는 직접 확인
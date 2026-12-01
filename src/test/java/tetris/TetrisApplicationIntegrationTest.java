package tetris;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import javafx.util.Duration;
import javafx.stage.Window;

import tetris.battle.BattleMode;
import tetris.model.Difficulty;
import tetris.model.GameKind;
import tetris.model.GameMode;
import tetris.persistence.FileScoreRepository;
import tetris.persistence.FileSettingsRepository;
import tetris.settings.HandlingSettings;
import tetris.settings.WindowSize;
import tetris.sound.Music;
import tetris.sound.SoundEffect;
import tetris.sound.SoundOutput;
import tetris.view.ItemTutorialPanel;
import tetris.view.NameEntryPanel;
import tetris.view.SettingsRow;

// AI-assisted code start
@ResourceLock(Resources.SYSTEM_PROPERTIES)
class TetrisApplicationIntegrationTest {
    @TempDir
    Path temporaryDirectory;

    private String previousUserHome;
    private Stage stage;

    @BeforeAll
    static void initializeJavaFx() throws Exception {
        try {
            Platform.startup(() -> { });
        } catch (IllegalStateException alreadyStarted) {
            // 다른 테스트에서 초기화한 JavaFX를 사용한다.
        }
        onFx(() -> { Platform.setImplicitExit(false); return null; });
    }

    @BeforeEach
    void startApplicationWithTemporaryData() throws Exception {
        previousUserHome = System.getProperty("user.home");
        System.setProperty("user.home", temporaryDirectory.toString());
        onFx(() -> {
            stage = new Stage();
            new TetrisApplication().start(stage);
            return null;
        });
    }

    @AfterEach
    void closeApplicationAndRestoreDataPath() throws Exception {
        try {
            onFx(() -> {
                if (stage != null) {
                    if (stage.getScene().lookup("#game-board") != null) {
                        pressKey(KeyCode.ESCAPE);
                    }
                    for (Window window : new ArrayList<>(Window.getWindows())) {
                        if (window instanceof Stage dialog && dialog.getOwner() == stage) {
                            dialog.close();
                        }
                    }
                    stage.close();
                }
                return null;
            });
        } finally {
            System.setProperty("user.home", previousUserHome);
        }
    }

    @Test
    void saveSettingsImmediatelyAndApplyThemAfterRestart() throws Exception {
        onFx(() -> {
            clickButton("설정");
            // redesign: Enter로 값 바꾸기를 시작하고 ←/→로 바꾼 뒤 Enter로 확정한다
            pressKey(KeyCode.ENTER);
            pressKey(KeyCode.RIGHT);
            pressKey(KeyCode.ENTER);
            pressKey(KeyCode.DOWN);
            pressKey(KeyCode.ENTER);
            pressKey(KeyCode.RIGHT);
            pressKey(KeyCode.ENTER);
            return null;
        });

        var settings = new FileSettingsRepository(dataFile("settings.json")).load();
        assertEquals(WindowSize.LARGE, settings.getWindowSize());
        assertTrue(settings.isColorBlindMode());

        onFx(() -> {
            pressKey(KeyCode.ESCAPE);
            stage.close();
            stage = new Stage();
            new TetrisApplication().start(stage);
            clickButton("일반 모드 시작");
            // 큰 화면(기본 540 x 600의 1.2배)이 다음 실행에도 적용된다
            assertEquals(648, stage.getScene().getWidth(), 1.0);
            assertEquals(720, stage.getScene().getHeight(), 1.0);
            pressKey(KeyCode.ESCAPE);
            clickButton("설정");
            assertTrue(hasSettingRow("화면 크기", "크게"));
            assertTrue(hasSettingRow("색맹 모드", "켜짐"));
            return null;
        });
    }

    @Test
    void runGravityPauseResumeAndReturnToMenu() throws Exception {
        onFx(() -> { clickButton("일반 모드 시작"); return null; });
        awaitScoreGreaterThan(0);

        long pausedScore = onFx(() -> {
            pressKey(KeyCode.P);
            assertTrue(((Label) stage.getScene().lookup("#pause-label")).isVisible());
            return displayedScore();
        });

        Thread.sleep(1_100);
        assertEquals(pausedScore, onFx(this::displayedScore));

        onFx(() -> {
            pressKey(KeyCode.P);
            assertFalse(((Label) stage.getScene().lookup("#pause-label")).isVisible());
            return null;
        });
        awaitScoreGreaterThan(pausedScore);

        onFx(() -> {
            pressKey(KeyCode.ESCAPE);
            assertTrue(stage.getScene().lookup("#game-board") == null);
            assertTrue(hasLabel("TETRIS"));
            return null;
        });
    }

    @Test
    void saveGameOverScoreAndHighlightItOnScoreboard() throws Exception {
        CompletableFuture<Void> nameEntered = new CompletableFuture<>();

        onFx(() -> {
            clickButton("일반 모드 시작");
            for (int index = 0; index < 100; index++) {
                pressKey(KeyCode.SPACE);
            }
            // redesign: 이름은 OS 대화상자가 아니라 게임 화면 위 카드에서 받는다
            enterNameWhenPanelAppears("T10 tester", nameEntered, 0);
            return null;
        });

        nameEntered.get(10, TimeUnit.SECONDS);
        onFx(() -> {
            assertTrue(hasLabel("T10 tester"));
            assertTrue(hasLabel("★"));
            return null;
        });

        var entries = new FileScoreRepository(dataFile("scores.json")).load();
        assertEquals(1, entries.size());
        assertEquals("T10 tester", entries.get(0).getName());
        assertTrue(entries.get(0).getScore() > 0);
    }

    // 뿌요는 색이 무작위라 연쇄가 터질 수 있고, 연쇄가 터지는 동안은 입력을 받지 않는다.
    // 그래서 한꺼번에 누르지 않고 20ms마다 하드 드롭을 눌러, 이름 입력 카드가 뜨면 이름을 넣는다 (최대 약 15초)
    private void hardDropUntilNameEntry(String name, CompletableFuture<Void> done, int attempt) {
        try {
            if (stage.getScene().lookup("#" + NameEntryPanel.FIELD_ID) != null) {
                enterNameWhenPanelAppears(name, done, 0);
                return;
            }
            if (attempt >= 750) {
                throw new AssertionError("뿌요 게임 오버가 되지 않음");
            }
            pressKey(KeyCode.SPACE);
            PauseTransition wait = new PauseTransition(Duration.millis(20));
            wait.setOnFinished(event -> hardDropUntilNameEntry(name, done, attempt + 1));
            wait.play();
        } catch (Throwable exception) {
            done.completeExceptionally(exception);
        }
    }

    // 게임 오버 처리 뒤 이름 입력 카드가 뜨면 이름을 넣고 Enter를 누른다 (뜰 때까지 50ms씩, 최대 5초 기다림)
    private void enterNameWhenPanelAppears(String name, CompletableFuture<Void> done, int attempt) {
        try {
            Node field = stage.getScene().lookup("#" + NameEntryPanel.FIELD_ID);
            if (field == null) {
                if (attempt >= 100) {
                    throw new AssertionError("이름 입력 카드가 뜨지 않음");
                }
                PauseTransition wait = new PauseTransition(Duration.millis(50));
                wait.setOnFinished(event -> enterNameWhenPanelAppears(name, done, attempt + 1));
                wait.play();
                return;
            }
            ((TextField) field).setText(name);
            Event.fireEvent(field, new KeyEvent(
                    KeyEvent.KEY_PRESSED, "", "", KeyCode.ENTER, false, false, false, false));
            done.complete(null);
        } catch (Throwable exception) {
            done.completeExceptionally(exception);
        }
    }

    private Path dataFile(String name) {
        return temporaryDirectory.resolve(".se-tetris").resolve(name);
    }

    @Test
    void openP2pLobbyAndReturnToStartMenu() throws Exception {
        onFx(() -> {
            clickButton("P2P 대전");
            assertEquals("P2P 대전", stage.getTitle());
            assertTrue(stage.getScene().lookup("#p2p-address") != null);
            clickButton("메뉴로");
            assertEquals("Tetris", stage.getTitle());
            assertTrue(hasLabel("TETRIS"));
            return null;
        });
        System.out.println("[P2P 통합] 기존 시작 메뉴 → P2P 대기실 → 시작 메뉴 복귀 PASS");
    }

    @Test
    void startPuyoAndReturnToMenu() throws Exception {
        onFx(() -> {
            clickButton("뿌요 모드 시작");
            assertTrue(hasLabel("연쇄: 0"));
            pressKey(KeyCode.SPACE);
            assertTrue(displayedScore() > 0);
            pressKey(KeyCode.P);
            assertTrue(stage.getScene().lookup("#pause-label").isVisible());
            pressKey(KeyCode.ESCAPE);
            assertEquals("Tetris", stage.getTitle());
            return null;
        });
    }

    // AI-assisted code start (redesign) 뿌요도 게임 오버 뒤 이름을 받아 뿌요 순위표에 기록한다
    @Test
    void savePuyoGameOverScoreOnPuyoScoreboard() throws Exception {
        CompletableFuture<Void> nameEntered = new CompletableFuture<>();

        onFx(() -> {
            clickButton("뿌요 모드 시작");
            hardDropUntilNameEntry("PUYO tester", nameEntered, 0);
            return null;
        });

        nameEntered.get(20, TimeUnit.SECONDS);
        onFx(() -> {
            assertTrue(hasLabel("PUYO tester"));
            assertTrue(hasLabel("★"));
            return null;
        });

        var entries = new FileScoreRepository(dataFile("scores.json")).load();
        assertEquals(1, entries.size());
        assertEquals(GameMode.PUYO, entries.get(0).getMode());
    }
    // AI-assisted code end

    // AI-assisted code start (item tutorial)
    @Test
    void showItemTutorialBeforeItemModeAndStartWithEnter() throws Exception {
        onFx(() -> {
            // given / when: 아이템 모드를 고른다
            clickButton("아이템 모드 시작");

            // then: 게임 대신 아이템 안내가 먼저 보인다
            assertNotNull(stage.getScene().lookup("#" + ItemTutorialPanel.ID));
            assertNull(stage.getScene().lookup("#game-board"));

            // when: Enter로 시작
            pressKeyOnFocused(KeyCode.ENTER);

            // then: 아이템 게임이 시작된다
            assertNotNull(stage.getScene().lookup("#game-board"));
            pressKey(KeyCode.ESCAPE);
            return null;
        });
    }

    @Test
    void skipItemTutorialAfterChoosingNotToSeeItAgain() throws Exception {
        onFx(() -> {
            // given: 안내에서 다시 보지 않기를 고르고 시작한다
            clickButton("아이템 모드 시작");
            CheckBox hide = (CheckBox) stage.getScene().lookup("#" + ItemTutorialPanel.HIDE_ID);
            assertEquals(ItemTutorialPanel.START_ID, stage.getScene().getFocusOwner().getId());
            pressKeyOnFocused(KeyCode.SPACE);
            assertTrue(hide.isSelected());
            assertNull(stage.getScene().lookup("#game-board"));
            pressKeyOnFocused(KeyCode.SPACE);
            assertFalse(hide.isSelected());
            pressKeyOnFocused(KeyCode.SPACE);
            pressKeyOnFocused(KeyCode.ENTER);
            pressKey(KeyCode.ESCAPE); // 메뉴로

            // when: 다시 아이템 모드를 고른다
            clickButton("아이템 모드 시작");

            // then: 안내 없이 바로 게임
            assertNotNull(stage.getScene().lookup("#game-board"));
            pressKey(KeyCode.ESCAPE);
            return null;
        });

        // then: 다음 실행에도 유지되도록 저장되어 있다
        assertTrue(new FileSettingsRepository(dataFile("settings.json")).load().isItemTutorialHidden());
    }

    @Test
    void goBackToMenuFromItemTutorialWithEscape() throws Exception {
        onFx(() -> {
            // given
            clickButton("아이템 모드 시작");

            // when
            pressKeyOnFocused(KeyCode.ESCAPE);

            // then: 게임을 시작하지 않고 시작 메뉴로
            assertTrue(hasLabel("TETRIS"));
            assertNull(stage.getScene().lookup("#game-board"));
            return null;
        });
    }
    @Test
    void showItemTutorialBeforeLocalItemBattleWithoutHideOption() throws Exception {
        onFx(() -> {
            // given: 로컬 대전에서 아이템 모드를 고른다
            clickButton("로컬 대전");
            @SuppressWarnings("unchecked")
            var modeBox = (ComboBox<tetris.battle.BattleMode>) stage.getScene().lookup("#battle-mode");
            modeBox.setValue(tetris.battle.BattleMode.ITEM);

            // when
            clickButton("게임 시작");

            // then: 안내가 먼저 보이고, 대전에는 다시 보지 않기가 없다
            assertNotNull(stage.getScene().lookup("#" + ItemTutorialPanel.ID));
            assertNull(stage.getScene().lookup("#" + ItemTutorialPanel.HIDE_ID));

            // when: 시작
            pressKeyOnFocused(KeyCode.ENTER);

            // then: 대전 화면
            assertNotNull(stage.getScene().lookup("#battle-first-panel"));
            pressKey(KeyCode.ESCAPE);
            return null;
        });
    }

    @Test
    void keepBattleSelectionWhenReturningFromItemTutorial() throws Exception {
        onFx(() -> {
            clickButton("로컬 대전");
            selectBattleOption("battle-mode", BattleMode.ITEM);
            selectBattleOption("battle-difficulty", Difficulty.HARD);
            clickButton("게임 시작");

            pressKeyOnFocused(KeyCode.ESCAPE);

            assertEquals(BattleMode.ITEM, ((ComboBox<?>) stage.getScene().lookup("#battle-mode")).getValue());
            assertEquals(Difficulty.HARD, ((ComboBox<?>) stage.getScene().lookup("#battle-difficulty")).getValue());
            return null;
        });
    }

    @Test
    void keepBattleSelectionAndRefreshKeyGuideAfterChangingKeys() throws Exception {
        onFx(() -> {
            clickButton("로컬 대전");
            selectBattleOption("battle-difficulty", Difficulty.HARD);
            selectBattleOption("battle-game", GameKind.PUYO);
            selectBattleOption("battle-mode", BattleMode.TIME_LIMIT);
            ((Spinner<?>) stage.getScene().lookup("#battle-duration")).decrement(3);

            ((Button) stage.getScene().lookup("#battle-key-settings")).fire();
            pressKey(KeyCode.ENTER);
            pressKey(KeyCode.Q);
            ((Button) stage.getScene().lookup("#battle-key-back")).fire();

            assertEquals(BattleMode.TIME_LIMIT, ((ComboBox<?>) stage.getScene().lookup("#battle-mode")).getValue());
            assertEquals(Difficulty.HARD, ((ComboBox<?>) stage.getScene().lookup("#battle-difficulty")).getValue());
            assertEquals(GameKind.PUYO, ((ComboBox<?>) stage.getScene().lookup("#battle-game")).getValue());
            assertEquals(90, ((Spinner<?>) stage.getScene().lookup("#battle-duration")).getValue());
            assertTrue(stage.getScene().lookup("#battle-key-guide").lookupAll("." + SettingsRow.KEYCAP_STYLE_CLASS)
                    .stream().anyMatch(node -> node instanceof Label label && "Q".equals(label.getText())));
            return null;
        });
    }

    private void selectBattleOption(String id, Enum<?> value) {
        ComboBox<?> options = (ComboBox<?>) stage.getScene().lookup("#" + id);
        options.getSelectionModel().select(options.getItems().indexOf(value));
    }

    // 키보드 포커스가 있는 노드에 키를 보낸다 (안내 카드는 시작 버튼에 포커스를 두고 키를 받는다)
    private void pressKeyOnFocused(KeyCode keyCode) {
        Node target = stage.getScene().getFocusOwner();
        assertNotNull(target, "포커스가 있는 노드가 없음");
        Event.fireEvent(target, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", keyCode, false, false, false, false));
        Event.fireEvent(target, new KeyEvent(KeyEvent.KEY_RELEASED, "", "", keyCode, false, false, false, false));
    }
    // AI-assisted code end

    // AI-assisted code start (sound) 메뉴 소리와 배경음악
    @Test
    void playSelectSoundOnceWhenEnterStartsGame() throws Exception {
        // given: 소리를 기록하는 장치로 앱을 다시 띄운다 (시작 메뉴, 첫 버튼은 일반 모드)
        List<String> sounds = restartWithRecordedSound();

        // when: Enter로 게임을 시작한다 (Enter 키 + 그 키가 누른 버튼)
        onFx(() -> {
            pressKey(KeyCode.ENTER);
            return null;
        });

        // then: 선택 소리는 한 번, 음악은 메뉴 → 게임
        assertEquals(List.of("music MENU", "effect SELECT", "music GAME"), sounds);
    }

    @Test
    void playSelectSoundWhenButtonIsClicked() throws Exception {
        // given
        List<String> sounds = restartWithRecordedSound();

        // when: 마우스로 버튼을 누른 것처럼 (키 입력 없이 버튼만)
        onFx(() -> {
            clickButton("설정");
            return null;
        });

        // then: 선택 소리, 설정 화면도 메뉴 화면이라 음악은 그대로
        assertEquals(List.of("music MENU", "effect SELECT"), sounds);
    }

    @Test
    void playSelectSoundWhenSettingsRowIsClicked() throws Exception {
        List<String> sounds = restartWithRecordedSound();
        onFx(() -> {
            clickButton("설정");
            return null;
        });
        TimeUnit.MILLISECONDS.sleep(100); // 설정을 연 소리와 행 클릭 소리의 간격을 둔다

        onFx(() -> {
            sounds.clear();
            var row = (SettingsRow) stage.getScene().lookup("#settings-difficulty");
            Event.fireEvent(row, new MouseEvent(MouseEvent.MOUSE_CLICKED, 0, 0, 0, 0,
                    MouseButton.PRIMARY, 1, false, false, false, false,
                    false, false, false, false, false, true, null));
            assertEquals("Hard", row.getValueText());
            assertEquals(List.of("effect SELECT"), sounds);
            return null;
        });
    }

    @Test
    void notPlayMenuSoundForGameKeys() throws Exception {
        // given: 게임 화면
        List<String> sounds = restartWithRecordedSound();
        onFx(() -> {
            pressKey(KeyCode.ENTER);
            return null;
        });
        sounds.clear();

        // when: 게임 중 방향키
        onFx(() -> {
            pressKey(KeyCode.LEFT);
            pressKey(KeyCode.DOWN);
            return null;
        });

        // then: 메뉴 소리는 나지 않는다
        assertTrue(sounds.isEmpty(), sounds.toString());
    }

    @Test
    void editHandlingByMouseAndKeyboardAndSaveOnlyOnApply() throws Exception {
        FileSettingsRepository repository = new FileSettingsRepository(dataFile("settings.json"));
        onFx(() -> {
            clickButton("설정");
            Node handlingRow = stage.getScene().lookup("#settings-handling");
            Event.fireEvent(handlingRow, new MouseEvent(MouseEvent.MOUSE_CLICKED, 0, 0, 0, 0,
                    MouseButton.PRIMARY, 1, false, false, false, false,
                    false, false, false, false, false, true, null));
            Slider sdf = (Slider) stage.getScene().lookup("#handling-sdf");
            sdf.setValue(200);
            assertEquals(20.0, sdf.getValue());
            assertEquals("20×", ((Label) stage.getScene().lookup("#handling-sdf-value")).getText());
            fireKey(KeyEvent.KEY_PRESSED, KeyCode.ESCAPE);
            fireKey(KeyEvent.KEY_PRESSED, KeyCode.ESCAPE);
            assertNotNull(stage.getScene().lookup("#handling-sdf"));
            fireKey(KeyEvent.KEY_RELEASED, KeyCode.ESCAPE);
            assertNotNull(stage.getScene().lookup("#settings-content"));
            return null;
        });
        assertEquals(HandlingSettings.DEFAULT, repository.load().getHandlingSettings());

        onFx(() -> {
            fireKey(KeyEvent.KEY_PRESSED, KeyCode.ENTER);
            fireKey(KeyEvent.KEY_PRESSED, KeyCode.ENTER);
            assertNotNull(stage.getScene().lookup("#settings-content"));
            fireKey(KeyEvent.KEY_RELEASED, KeyCode.ENTER);
            Slider sdf = (Slider) stage.getScene().lookup("#handling-sdf");
            assertEquals(8.0, sdf.getValue());
            sdf.requestFocus();
            pressKeyOnFocused(KeyCode.RIGHT);
            assertEquals(9.0, sdf.getValue());
            fireKey(KeyEvent.KEY_PRESSED, KeyCode.ENTER);
            fireKey(KeyEvent.KEY_PRESSED, KeyCode.ENTER);
            assertNotNull(stage.getScene().lookup("#handling-sdf"));
            fireKey(KeyEvent.KEY_RELEASED, KeyCode.ENTER);
            assertNotNull(stage.getScene().lookup("#settings-content"));
            return null;
        });
        assertEquals(new HandlingSettings(120, 33, 9, 0), repository.load().getHandlingSettings());
    }

    private List<String> restartWithRecordedSound() throws Exception {
        List<String> sounds = new ArrayList<>();
        SoundOutput recorder = new SoundOutput() {
            @Override
            public void loopMusic(Music music) {
                sounds.add("music " + music);
            }

            @Override
            public void stopMusic() {
                sounds.add("stop");
            }

            @Override
            public void playEffect(SoundEffect effect, double rate) {
                sounds.add("effect " + effect);
            }
        };
        onFx(() -> {
            stage.close();
            stage = new Stage();
            new TetrisApplication(recorder).start(stage);
            return null;
        });
        return sounds;
    }
    // AI-assisted code end

    @Test
    void startLocalPuyoForBothPlayersAndRouteKeysSeparately() throws Exception {
        onFx(() -> {
            clickButton("로컬 대전");
            var gameBox = (ComboBox<?>) stage.getScene().lookup("#battle-game");
            gameBox.getSelectionModel().select(gameBox.getItems().indexOf(GameKind.PUYO));
            var modeBox = (ComboBox<?>) stage.getScene().lookup("#battle-mode");
            assertFalse(modeBox.getItems().contains(tetris.battle.BattleMode.ITEM));
            clickButton("게임 시작");
            Parent first = (Parent) stage.getScene().lookup("#battle-first-panel");
            Parent second = (Parent) stage.getScene().lookup("#battle-second-panel");
            assertTrue(first.lookup("#puyo-chain").isVisible());
            assertTrue(second.lookup("#puyo-chain").isVisible());

            pressKey(KeyCode.S);
            assertTrue(scoreOf(first) > 0);
            assertEquals(0, scoreOf(second));
            pressKey(KeyCode.PERIOD);
            assertTrue(scoreOf(second) > 0);
            pressKey(KeyCode.ESCAPE);
            assertEquals("Tetris", stage.getTitle());
            return null;
        });
        System.out.println("[로컬 뿌요] 양쪽 뿌요 선택, 각각 하드드롭, 메뉴 복귀 PASS");
    }

    private void clickButton(String text) {
        stage.getScene().getRoot().applyCss();
        Button button = stage.getScene().getRoot().lookupAll(".button").stream()
                .filter(Button.class::isInstance).map(Button.class::cast)
                .filter(candidate -> candidate.getText().equals(text))
                .findFirst().orElseThrow();
        button.fire();
    }

    // 설정 화면의 한 줄(이름 + 값)이 보이는지 확인한다 (redesign: 이름과 값이 따로 보인다)
    private boolean hasSettingRow(String name, String value) {
        stage.getScene().getRoot().applyCss();
        return stage.getScene().getRoot().lookupAll("." + SettingsRow.STYLE_CLASS).stream()
                .map(SettingsRow.class::cast)
                .anyMatch(row -> row.getName().equals(name) && row.getValueText().equals(value));
    }

    private boolean hasLabel(String text) {
        stage.getScene().getRoot().applyCss();
        return stage.getScene().getRoot().lookupAll(".label").stream()
                .filter(Label.class::isInstance).map(Label.class::cast)
                .anyMatch(label -> label.getText().contains(text));
    }

    private void pressKey(KeyCode keyCode) {
        fireKey(KeyEvent.KEY_PRESSED, keyCode);
        fireKey(KeyEvent.KEY_RELEASED, keyCode);
    }

    private void fireKey(javafx.event.EventType<KeyEvent> type, KeyCode keyCode) {
        Event.fireEvent(stage.getScene().getRoot(), new KeyEvent(
                type, "", "", keyCode, false, false, false, false));
    }

    private static long scoreOf(Parent panel) {
        return Long.parseLong(((Label) panel.lookup("#score-label")).getText().strip());
    }

    private long displayedScore() {
        String text = ((Label) stage.getScene().lookup("#score-label")).getText();
        return Long.parseLong(text.substring(text.indexOf(':') + 1).strip());
    }

    private void awaitScoreGreaterThan(long previousScore) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            if (onFx(this::displayedScore) > previousScore) {
                return;
            }
            Thread.sleep(20);
        }
        throw new AssertionError("자동 낙하 후 점수가 증가하지 않았습니다.");
    }

    private static <T> T onFx(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        Platform.runLater(task);
        try {
            return task.get(10, TimeUnit.SECONDS);
        } catch (ExecutionException exception) {
            if (exception.getCause() instanceof Error error) { throw error; }
            if (exception.getCause() instanceof Exception cause) { throw cause; }
            throw new RuntimeException(exception.getCause());
        }
    }
}
// AI-assisted code end

package tetris;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.scene.image.Image;

import java.io.IOException;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

import tetris.battle.BattleSettings;
import tetris.battle.BattleMode;
import tetris.controller.GameController;
import tetris.model.Board;
import tetris.model.ControlledGame;
import tetris.model.Game;
import tetris.model.GameKind;
import tetris.puyo.PuyoGame;
import tetris.model.GameConfig;
import tetris.model.GameMode;
import tetris.model.Difficulty;
import tetris.model.TetrominoGenerator;
import tetris.controller.GameTimer;
import tetris.persistence.FileScoreRepository;
import tetris.persistence.FileSettingsRepository;
import tetris.persistence.RecentPeerAddressRepository;
import tetris.persistence.ScoreRepository;
import tetris.persistence.SettingsRepository;
import tetris.scoreboard.ScoreCategory;
import tetris.scoreboard.ScoreEntry;
import tetris.scoreboard.ScoreboardGroup;
import tetris.settings.GameSettings;
import tetris.settings.KeyBindingValidator;
import tetris.sound.JavaFxSoundOutput;
import tetris.sound.Music;
import tetris.sound.SoundManager;
import tetris.sound.SoundOutput;
import tetris.view.GameView;
import tetris.view.JavaFxGameTimer;
import tetris.view.JavaFxDelayScheduler;
import tetris.view.JavaFxGameView;
import tetris.view.JavaFxHandlingSettingsView;
import tetris.view.ItemTutorialPanel;
import tetris.view.NameEntryPanel;
import tetris.view.JavaFxStartMenuView;
import tetris.view.JavaFxScoreboardView;
import tetris.view.JavaFxSettingsView;
import tetris.battle.LocalPlayer;
import tetris.battle.MatchManager;
import tetris.settings.BattleKeyBindings;
import tetris.view.JavaFxBattleKeySettingsView;
import tetris.view.JavaFxBattleSetupView;
import tetris.view.JavaFxBattleView;
import tetris.view.JavaFxP2pLobbyView;
import tetris.network.P2pLobbyController;
import tetris.network.P2pBattleController;
import tetris.network.MatchStart;
import tetris.network.LobbyState;
import tetris.view.JavaFxP2pGameView;
import tetris.view.Theme;

/**
 * JavaFX 애플리케이션 진입점
 */
public class TetrisApplication extends Application {

    private static final Logger LOGGER = Logger.getLogger(TetrisApplication.class.getName());
    private static final double ITEM_TUTORIAL_PADDING = 24; // AI-assisted (item tutorial)
    // AI-assisted code start (sound)
    static final String SOUND_PROPERTY = "tetris.sound"; // "off"면 소리를 내지 않는다 (앱 통합 테스트)
    private static final String SOUND_OFF = "off";
    // AI-assisted code end
    // AI-assisted (redesign) 창 아이콘 (작은 크기는 단순하게 그린 별도 그림)
    static final List<String> APP_ICON_PATHS = List.of("/icons/se-tetris-16.png", "/icons/se-tetris-32.png",
            "/icons/se-tetris-64.png", "/icons/se-tetris-128.png", "/icons/se-tetris.png");
    private SettingsRepository settingsRepository;
    private ScoreRepository scoreRepository;
    private GameSettings currentSettings = GameSettings.defaults();
    private P2pLobbyController p2pLobbyController;
    private JavaFxP2pLobbyView p2pLobbyView; // AI-assisted (sound)
    private P2pBattleController p2pBattleController;
    private JavaFxP2pGameView p2pBattleView;
    private MatchManager localMatchManager;
    private RecentPeerAddressRepository recentPeerAddresses;
    // AI-assisted code start (sound)
    private final SoundOutput soundOutput; // null이면 start에서 정한다 (실제 장치, 또는 tetris.sound=off면 무음)
    private SoundManager sound = new SoundManager(SoundOutput.silent(), false);
    private boolean menuSoundsOn; // 지금 화면이 메뉴 화면이면 true (게임 화면에서는 방향키에 소리를 내지 않는다)
    private boolean keySoundPlayed; // 이번 키 입력으로 이미 소리를 냈으면 true (그 키가 누른 버튼은 소리를 내지 않는다)

    public TetrisApplication() {
        this(null);
    }

    /** 소리 장치를 바꿔 끼운다 (테스트에서 어떤 소리를 냈는지 기록할 때) */
    TetrisApplication(SoundOutput soundOutput) {
        this.soundOutput = soundOutput;
    }
    // AI-assisted code end

    @Override
    public void start(Stage stage) {
        // AI-assisted (redesign) 크기별 아이콘을 모두 넣어 두면 작업 표시줄·창 제목 줄이 맞는 크기를 고른다
        for (String iconPath : APP_ICON_PATHS) {
            stage.getIcons().add(new Image(TetrisApplication.class.getResourceAsStream(iconPath)));
        }
        Theme.loadFonts(); // AI-assisted (redesign) 첫 화면 전에 테마 글꼴 등록
        Path dataDirectory = Path.of(System.getProperty("user.home"), ".se-tetris");

        settingsRepository = new FileSettingsRepository(dataDirectory.resolve("settings.json"));
        scoreRepository = new FileScoreRepository(dataDirectory.resolve("scores.json"));
        recentPeerAddresses = new RecentPeerAddressRepository(dataDirectory.resolve("last-peer-ip.txt"));
        currentSettings = loadSettings(stage);
        sound = new SoundManager(soundOutput != null ? soundOutput : createSoundOutput(),
                currentSettings.isSoundEnabled()); // AI-assisted (sound)
        addMenuSounds(stage); // AI-assisted (sound)
        showStartMenu(stage);
    }

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void stop() {
        closeP2pLobby();
        closeLocalBattle();
        sound.setEnabled(false); // AI-assisted (sound) 배경음악을 멈추고 정리한다
    }

    // AI-assisted code start (sound)
    private static SoundOutput createSoundOutput() {
        return SOUND_OFF.equals(System.getProperty(SOUND_PROPERTY)) ? SoundOutput.silent() : new JavaFxSoundOutput();
    }

    /**
     * 메뉴 이동·선택 소리 (방향키·Enter·ESC, 버튼 누르기). 메뉴 화면에서만 낸다.
     * 창(Stage)에 붙여서 화면보다 먼저 키를 받는다. 화면에 붙이면 Enter로 다음 화면을 다 만든 뒤에야 키 소리가 나서,
     * 버튼 눌림 소리와 따로 두 번 들렸다. 키로 누른 버튼은 소리를 내지 않고, 마우스로 누른 버튼만 소리를 낸다.
     */
    private void addMenuSounds(Stage stage) {
        EnumSet<KeyCode> heldActionKeys = EnumSet.noneOf(KeyCode.class);
        stage.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (menuSoundsOn && isMenuSoundKey(event)) {
                KeyCode code = event.getCode();
                if ((code != KeyCode.ENTER && code != KeyCode.ESCAPE) || heldActionKeys.add(code)) {
                    sound.playSelect();
                }
                keySoundPlayed = true;
                Platform.runLater(() -> keySoundPlayed = false); // 이 키 입력 처리가 끝나면 다시 버튼 소리를 받는다
            }
        });
        stage.addEventFilter(KeyEvent.KEY_RELEASED, event -> heldActionKeys.remove(event.getCode()));
        stage.focusedProperty().addListener((observable, before, focused) -> {
            if (!focused) {
                heldActionKeys.clear();
            }
        });
        stage.addEventFilter(ActionEvent.ACTION, event -> {
            if (menuSoundsOn && !keySoundPlayed
                    && (p2pLobbyView == null || !p2pLobbyView.isRenderingState())) {
                sound.playSelect();
            }
        });
    }

    /** 메뉴 화면(시작 메뉴, 설정, 스코어보드, 대전 준비, P2P 대기실, 아이템 안내)에 들어왔다. 메뉴 배경음악을 튼다 */
    private void enterMenuScreen() {
        menuSoundsOn = true;
        sound.playMusic(Music.MENU);
    }

    // 글자 입력 칸(IP·포트)에서 ←/→는 커서 이동이라 소리를 내지 않는다
    private static boolean isMenuSoundKey(KeyEvent event) {
        boolean typing = event.getTarget() instanceof TextInputControl;
        return switch (event.getCode()) {
            case UP, DOWN, ENTER, ESCAPE -> true;
            case LEFT, RIGHT -> !typing;
            default -> false;
        };
    }

    /** 게임 화면(1인, 뿌요, 로컬 대전, P2P 대전)에 들어왔다. 게임 배경음악을 튼다 */
    private void enterGameScreen() {
        menuSoundsOn = false;
        sound.playMusic(Music.GAME);
    }
    // AI-assisted code end

    /**
     * 저장된 설정을 불러온다
     * 읽기 실패 시 기본 설정을 사용한다
     * 중복 키가 있으면 기본 키 설정을 사용한다
     *
     */
    private GameSettings loadSettings(Stage stage) {

        try {
            // AI-assisted code start
            GameSettings loadedSettings = settingsRepository.load();
            KeyBindingValidator validator = new KeyBindingValidator();

            if (validator.hasDuplicate(loadedSettings.getKeyBindings())) {
                showError(stage, "중복된 키 설정이 있습니다. 기본 키 설정을 사용합니다.");
                loadedSettings = new GameSettings(loadedSettings.getWindowSize(), GameSettings.getDefaultKeyBindings(),
                        loadedSettings.isColorBlindMode(), loadedSettings.getDifficulty(),
                        loadedSettings.getBattleKeyBindings(), loadedSettings.isReducedEffects())
                        .withItemTutorialHidden(loadedSettings.isItemTutorialHidden()) // AI-assisted (item tutorial)
                        .withSoundEnabled(loadedSettings.isSoundEnabled()) // AI-assisted (sound)
                        .withHandlingSettings(loadedSettings.getHandlingSettings());
            }
            if (loadedSettings.getBattleKeyBindings().hasDuplicate()) {
                showError(stage, "중복된 대전 키 설정이 있습니다. 기본 대전 키 설정을 사용합니다.");
                loadedSettings = new GameSettings(loadedSettings.getWindowSize(), loadedSettings.getKeyBindings(),
                        loadedSettings.isColorBlindMode(), loadedSettings.getDifficulty(),
                        BattleKeyBindings.defaults(), loadedSettings.isReducedEffects())
                        .withItemTutorialHidden(loadedSettings.isItemTutorialHidden()) // AI-assisted (item tutorial)
                        .withSoundEnabled(loadedSettings.isSoundEnabled()) // AI-assisted (sound)
                        .withHandlingSettings(loadedSettings.getHandlingSettings());
            }
            return loadedSettings;
            // AI-assisted code end
        } catch (IOException exception) {
            showError(stage, "설정을 불러오지 못했습니다. 기본 설정을 사용합니다.");
            return GameSettings.defaults();
        }
    }

    private void showP2pLobby(Stage stage) {
        closeP2pLobby();
        JavaFxP2pLobbyView view = new JavaFxP2pLobbyView(currentSettings.isColorBlindMode());
        p2pLobbyView = view; // AI-assisted (sound)
        restorePeerAddress(view);
        P2pLobbyController controller = new P2pLobbyController(
                Platform::runLater, state -> {
                    view.render(state);
                    if (p2pBattleController != null && state.phase() == LobbyState.Phase.IDLE) {
                        if (p2pBattleController.peerDisconnected()) {
                            return;
                        }
                        if (p2pBattleController.hasResult()) {
                            p2pBattleView.setStatus(state.message());
                            p2pBattleView.renderConnectionHealth(null);
                        } else {
                            returnFromP2pBattle(stage, view);
                        }
                    } else if (p2pBattleController != null && state.phase() != LobbyState.Phase.STARTED
                            && state.phase() != LobbyState.Phase.STARTING) {
                        returnFromP2pBattle(stage, view);
                    } else if (p2pBattleView != null) {
                        p2pBattleView.renderConnectionHealth(state.health());
                    }
                }, start -> startP2pBattle(stage, view, start),
                new BattleSettings(BattleMode.NORMAL, currentSettings.getDifficulty(), 0), this::rememberPeerAddress);
        p2pLobbyController = controller;
        view.bind(controller, () -> {
            closeP2pLobby();
            showStartMenu(stage);
        });
        stage.setTitle("P2P 대전");
        stage.setScene(view.getScene());
        enterMenuScreen(); // AI-assisted (sound)
        stage.sizeToScene();
        stage.show();
    }

    private void restorePeerAddress(JavaFxP2pLobbyView view) {
        try {
            recentPeerAddresses.load().ifPresent(view::setRecentAddress);
        } catch (IOException exception) {
            LOGGER.log(Level.WARNING, "최근 접속 IP를 불러오지 못했습니다.", exception);
        }
    }

    private void rememberPeerAddress(String address) {
        try {
            recentPeerAddresses.save(address);
        } catch (IOException exception) {
            LOGGER.log(Level.WARNING, "최근 접속 IP를 저장하지 못했습니다.", exception);
        }
    }

    private void closeP2pLobby() {
        closeP2pBattle();
        if (p2pLobbyController != null) {
            p2pLobbyController.close();
            p2pLobbyController = null;
        }
        p2pLobbyView = null; // AI-assisted (sound)
    }

    private void startP2pBattle(Stage stage, JavaFxP2pLobbyView lobbyView, MatchStart start) {
        lobbyView.closeItemGuide();
        closeP2pBattle();
        JavaFxP2pGameView view = new JavaFxP2pGameView(currentSettings,
                start.settings().mode() == BattleMode.TIME_LIMIT, // AI-assisted (p2p result) 시간제한이면 결과에 점수
                () -> p2pBattleController.requestReturnToLobby());
        p2pBattleView = view;
        view.setOnLocalLineClear(sound::playLineClear); // AI-assisted (sound) 내 보드만
        enterGameScreen(); // AI-assisted (sound)
        view.renderConnectionHealth(p2pLobbyController.getState().health());
        ControlledGame game = createBattleGame(start.settings(), start.matchId());
        p2pBattleController = new P2pBattleController(game, view.getLocalView(),
                new JavaFxGameTimer(Game.getInitialDropInterval()), new JavaFxDelayScheduler(),
                new JavaFxGameTimer(P2pBattleController.STATE_INTERVAL_MILLIS), new JavaFxGameTimer(1_000),
                p2pLobbyController.getBattleLink(start), start, view::renderRemote, view::setStatus,
                view::renderResult, view::renderRemainingSeconds, () -> {
                    if (p2pLobbyController.getState().phase() == LobbyState.Phase.STARTED) {
                        p2pLobbyController.requestReturnToLobby();
                    } else {
                        returnFromP2pBattle(stage, lobbyView);
                    }
                });
        stage.setTitle("P2P 대전");
        stage.setScene(view.getScene());
        stage.setOnCloseRequest(event -> {
            event.consume();
            p2pBattleController.requestWindowClose(() -> {
                stage.setOnCloseRequest(null);
                closeP2pLobby();
                stage.close();
            });
        });
        p2pBattleController.start();
    }

    private void returnFromP2pBattle(Stage stage, JavaFxP2pLobbyView view) {
        closeP2pBattle();
        stage.setOnCloseRequest(null);
        stage.setScene(view.getScene());
        enterMenuScreen(); // AI-assisted (sound)
        stage.setTitle("P2P 대전");
        stage.sizeToScene();
    }

    private void closeP2pBattle() {
        p2pBattleView = null;
        if (p2pBattleController != null) {
            p2pBattleController.close();
            p2pBattleController = null;
        }
    }

    private void showStartMenu(Stage stage) {

        stage.setTitle("Tetris");

        JavaFxStartMenuView menu = new JavaFxStartMenuView(
                () -> startNewGame(stage, GameMode.NORMAL),
                () -> startNewGame(stage, GameMode.ITEM),
                () -> startPuyoGame(stage),
                () -> showBattleSetup(stage),
                () -> showP2pLobby(stage),
                () -> showSettings(stage),
                () -> showScoreboard(stage),
                stage::close,
                currentSettings.isReducedEffects()); // AI-assisted (redesign) 효과 줄이기면 배경 블록을 멈춘다
        stage.setScene(menu.getScene());
        enterMenuScreen(); // AI-assisted (sound)
        stage.sizeToScene();
        stage.show();

        menu.focusFirstButton();
    }

    /**
     * 새로운 보드, 게임, 화면, 컨트롤러를 생성하여 게임을 시작한다
     *
     * @param stage 게임 화면을 표시할 창
     */
    private void startNewGame(Stage stage, GameMode mode) {
        // AI-assisted code start (item tutorial) 아이템 모드는 처음에 아이템 안내를 보여 준다 (다시 보지 않기 전까지)
        if (mode == GameMode.ITEM && !currentSettings.isItemTutorialHidden()) {
            showItemTutorial(stage, true, () -> playNewGame(stage, mode), () -> showStartMenu(stage));
            return;
        }
        playNewGame(stage, mode);
    }

    /**
     * 아이템 안내 화면을 보여 준다.
     *
     * @param offerHide true면 "다시 보지 않기"를 두고, 고르면 설정에 저장한다 (1인 아이템 모드)
     * @param onStart   시작을 눌렀을 때 실행할 동작
     * @param onBack    ESC로 뒤로 갈 때 실행할 동작
     */
    private void showItemTutorial(Stage stage, boolean offerHide, Runnable onStart, Runnable onBack) {
        ItemTutorialPanel panel = new ItemTutorialPanel(currentSettings.isColorBlindMode(), offerHide, "시작",
                hide -> {
                    if (hide) {
                        hideItemTutorial(stage);
                    }
                    onStart.run();
                }, onBack);
        StackPane root = new StackPane(panel);
        root.setPadding(new Insets(ITEM_TUTORIAL_PADDING));
        Scene scene = new Scene(root);
        Theme.apply(scene);
        stage.setTitle("아이템 모드");
        stage.setScene(scene);
        enterMenuScreen(); // AI-assisted (sound)
        stage.sizeToScene();
        panel.focusStart();
    }

    // 다시 보지 않기를 저장한다. 저장에 실패해도 알리기만 하고 게임은 시작한다
    private void hideItemTutorial(Stage stage) {
        GameSettings hidden = currentSettings.withItemTutorialHidden(true);
        try {
            settingsRepository.save(hidden);
            currentSettings = hidden;
        } catch (IOException exception) {
            showError(stage, "설정을 저장하지 못했습니다.");
        }
    }
    // AI-assisted code end

    private void playNewGame(Stage stage, GameMode mode) {

        Difficulty difficulty = currentSettings.getDifficulty();
        Game game = createGame(mode, difficulty);
        JavaFxGameView view = new JavaFxGameView(stage, currentSettings); // AI-assisted (redesign) 이름 입력 카드를 띄울 화면
        view.setOnLineClear(sound::playLineClear); // AI-assisted (sound)
        enterGameScreen(); // AI-assisted (sound)
        GameTimer timer = new JavaFxGameTimer(Game.getInitialDropInterval());
        GameController controller = new GameController(game, view, timer, new JavaFxDelayScheduler(),
                () -> showStartMenu(stage),
                score -> Platform.runLater(() -> handleGameOver(stage, view, score, mode, difficulty)));
        controller.start();
    }

    private void startPuyoGame(Stage stage) {
        PuyoGame game = new PuyoGame(new Random().nextLong());
        JavaFxGameView view = new JavaFxGameView(stage, currentSettings);
        view.setOnLineClear(sound::playLineClear); // AI-assisted (sound) 연쇄마다
        enterGameScreen(); // AI-assisted (sound)
        // AI-assisted (redesign) 뿌요도 테트리스처럼 순위권이면 이름을 받고 스코어보드(뿌요 순위표)로 간다
        GameController controller = new GameController(game, view,
                new JavaFxGameTimer(Game.getInitialDropInterval()), new JavaFxDelayScheduler(),
                () -> showStartMenu(stage), score -> Platform.runLater(() ->
                        handleGameOver(stage, view, score, GameMode.PUYO, ScoreCategory.PUYO_DIFFICULTY)));
        stage.setTitle("SE Tetris - 뿌요");
        controller.start();
    }

    // AI-assisted code start
    /** 로컬 대전 모드 선택 화면을 보인다 */
    private void showBattleSetup(Stage stage) {
        JavaFxBattleSetupView setupView = new JavaFxBattleSetupView(currentSettings,
                (view, battleSettings) -> startLocalBattleFromSetup(stage, view, battleSettings),
                view -> showBattleKeySettings(stage, () -> {
                    view.refreshKeyGuide(currentSettings.getBattleKeyBindings());
                    showBattleSetup(stage, view);
                }),
                () -> showStartMenu(stage));
        showBattleSetup(stage, setupView);
    }

    private void showBattleSetup(Stage stage, JavaFxBattleSetupView setupView) {
        stage.setTitle("로컬 대전");
        stage.setScene(setupView.getScene());
        enterMenuScreen(); // AI-assisted (sound)
        stage.sizeToScene();
        stage.show();
        setupView.focusStartButton();
    }

    // AI-assisted code start (item tutorial)
    // 아이템 대전이면 시작 전에 아이템 안내를 보여 준다 (대전은 매번, 다시 보지 않기 없음). 뒤로 가면 모드 선택으로
    private void startLocalBattleFromSetup(Stage stage, JavaFxBattleSetupView setupView, BattleSettings battleSettings) {
        if (battleSettings.mode() == BattleMode.ITEM) {
            showItemTutorial(stage, false, () -> startLocalBattle(stage, battleSettings),
                    () -> showBattleSetup(stage, setupView));
            return;
        }
        startLocalBattle(stage, battleSettings);
    }
    // AI-assisted code end

    /**
     * 한 창에서 두 사람이 키보드를 나눠 쓰는 대전을 시작한다.
     * 게임·컨트롤러를 두 벌 만들고, MatchManager가 공격 전달·일시정지 맞추기·승패 판정을 맡는다.
     * 대전 결과는 스코어보드에 기록하지 않는다.
     */
    private void startLocalBattle(Stage stage, BattleSettings battleSettings) {
        closeLocalBattle();
        JavaFxBattleView view = new JavaFxBattleView(currentSettings,
                () -> {
                    closeLocalBattle();
                    showStartMenu(stage);
                },
                () -> startLocalBattle(stage, battleSettings),
                () -> {
                    closeLocalBattle();
                    stage.close();
                });

        long seed = new Random().nextLong();
        ControlledGame firstGame = createBattleGame(battleSettings, seed);
        ControlledGame secondGame = createBattleGame(battleSettings, seed);
        GameController firstController = createBattleController(firstGame, view.getFirstPlayerView());
        GameController secondController = createBattleController(secondGame, view.getSecondPlayerView());
        localMatchManager = new MatchManager(new LocalPlayer(firstGame, firstController),
                new LocalPlayer(secondGame, secondController), view::renderResult);

        stage.setTitle("로컬 대전");
        stage.setScene(view.getScene());
        view.setOnLineClear(sound::playLineClear); // AI-assisted (sound) 두 보드 모두
        enterGameScreen(); // AI-assisted (sound)

        localMatchManager.start();
        firstController.start();
        secondController.start();
        // 보드 크기는 첫 화면을 그릴 때 정해지므로, 게임을 시작한 뒤에 창 크기를 내용에 맞춘다
        stage.sizeToScene();
        stage.show();
        if (battleSettings.mode() == BattleMode.TIME_LIMIT) {
            localMatchManager.startTimeLimit(new JavaFxGameTimer(1_000), battleSettings.timeLimitSeconds(),
                    view::renderRemainingSeconds);
        }
    }

    private ControlledGame createBattleGame(BattleSettings settings, long seed) {
        if (settings.gameKind() == GameKind.PUYO) {
            return new PuyoGame(seed);
        }
        GameMode mode = settings.mode() == BattleMode.ITEM ? GameMode.ITEM : GameMode.NORMAL;
        return createGame(mode, settings.difficulty());
    }

    // 대전용 컨트롤러. 메뉴 복귀와 게임오버는 MatchManager의 결과로만 처리하므로 아무것도 하지 않는다
    private GameController createBattleController(ControlledGame game, GameView view) {
        return new GameController(game, view, new JavaFxGameTimer(Game.getInitialDropInterval()),
                new JavaFxDelayScheduler(), () -> { }, score -> { });
    }

    // 진행 중인 로컬 대전을 결과 없이 멈춘다. 이미 끝난 경기면 아무 일도 하지 않는다
    private void closeLocalBattle() {
        if (localMatchManager != null) {
            localMatchManager.cancel();
            localMatchManager = null;
        }
    }
    // AI-assisted code end

    private void showSettings(Stage stage) {
        showSettings(stage, false);
    }

    private void showSettings(Stage stage, boolean returnFromHandling) {
        JavaFxSettingsView settingsView = new JavaFxSettingsView(
                currentSettings,
                newSettings -> saveSettings(stage, newSettings),
                () -> resetScoreboard(stage),
                () -> showBattleKeySettings(stage, () -> showSettings(stage)), // AI-assisted (T17)
                () -> showStartMenu(stage));
        settingsView.setOnMouseRowSelection(sound::playSelect); // AI-assisted (sound)
        settingsView.setOnOpenHandling(() -> showHandlingSettings(stage)); // AI-assisted (handling)
        if (returnFromHandling) {
            settingsView.selectHandlingRow();
        }
        stage.setTitle("설정");
        stage.setScene(settingsView.getScene());
        enterMenuScreen(); // AI-assisted (sound)
        stage.sizeToScene();
        stage.show();
        settingsView.getScene().getRoot().requestFocus();
    }

    // AI-assisted code start
    /**
     * 대전 키 설정 화면을 보인다. 설정 화면과 로컬 대전 모드 선택 화면에서 들어온다.
     *
     * @param onBack 뒤로 갈 때 돌아갈 화면을 여는 동작 (들어온 화면)
     */
    private void showBattleKeySettings(Stage stage, Runnable onBack) {
        JavaFxBattleKeySettingsView keySettingsView = new JavaFxBattleKeySettingsView(
                currentSettings,
                newSettings -> saveSettings(stage, newSettings),
                onBack);
        stage.setTitle("대전 키 설정");
        stage.setScene(keySettingsView.getScene());
        enterMenuScreen(); // AI-assisted (sound)
        stage.sizeToScene();
        stage.show();
        keySettingsView.getScene().getRoot().requestFocus();
    }
    // AI-assisted code end

    // AI-assisted code start (handling)
    private void showHandlingSettings(Stage stage) {
        JavaFxHandlingSettingsView view = new JavaFxHandlingSettingsView(currentSettings.getHandlingSettings(),
                handling -> {
                    if (saveSettings(stage, currentSettings.withHandlingSettings(handling))) {
                        showSettings(stage, true);
                    }
                }, () -> showSettings(stage, true), sound::playSelect);
        stage.setTitle("조작 감도");
        stage.setScene(view.getScene());
        enterMenuScreen();
        stage.sizeToScene();
        stage.show();
    }
    // AI-assisted code end

    private boolean saveSettings(Stage stage, GameSettings newSettings) {

        try {
            settingsRepository.save(newSettings);
            currentSettings = newSettings;
            sound.setEnabled(newSettings.isSoundEnabled()); // AI-assisted (sound) 설정의 소리 켜기·끄기를 바로 반영
            return true;
        } catch (IOException exception) {
            showError(stage, "설정을 저장하지 못했습니다.");
            showSettings(stage);
            return false;
        }
    }

    /**
     * 저장된 기록을 불러와 스코어보드에 표시한다
     * 실패 시 현재 화면을 유지한다
     *
     */
    private void showScoreboard(Stage stage) {

        try {
            ScoreboardGroup group = new ScoreboardGroup(scoreRepository.load());
            ScoreCategory category = new ScoreCategory(GameMode.NORMAL, currentSettings.getDifficulty());
            showScoreboard(stage, group, category, null);
        } catch (IOException exception) {
            showError(stage, "스코어보드를 불러오지 못했습니다.");
        }
    }

    private void showScoreboard(Stage stage, ScoreboardGroup group, ScoreCategory category, UUID highlightEntryId) {

        JavaFxScoreboardView scoreboardView = new JavaFxScoreboardView(
                group,
                category,
                highlightEntryId,
                () -> showStartMenu(stage),
                stage::close);

        stage.setTitle("스코어보드");
        stage.setScene(scoreboardView.getScene());
        enterMenuScreen(); // AI-assisted (sound)
        stage.sizeToScene();
        stage.show();
        scoreboardView.getScene().getRoot().requestFocus();
    }

    private void resetScoreboard(Stage stage) {

        try {
            scoreRepository.save(List.of());
        } catch (IOException exception) {
            showError(stage, "스코어보드를 초기화하지 못했습니다.");
            showSettings(stage);
        }
    }

    /**
     * 게임오버 점수를 확인하고 순위에 들면 이름과 기록을 저장한다
     * 스코어보드 화면을 표시한다
     *
     */
    private void handleGameOver(Stage stage, JavaFxGameView view, long score, GameMode mode, Difficulty difficulty) {
        ScoreboardGroup group;

        try {
            group = new ScoreboardGroup(scoreRepository.load());
        } catch (IOException exception) {
            showError(stage, "점수 기록을 불러오지 못했습니다.");
            showStartMenu(stage);
            return;
        }

        ScoreCategory category = new ScoreCategory(mode, difficulty);

        // AI-assisted code start (redesign) 이름은 OS 대화상자 대신 게임 화면 위 카드에서 받는다
        if (group.isRankIn(category, score)) {
            ScoreboardGroup loadedGroup = group;
            view.showNameEntry(new NameEntryPanel(score, findExpectedRank(loadedGroup, category, score),
                    name -> saveNewRecord(stage, loadedGroup, category, score, name),
                    () -> showScoreboard(stage, loadedGroup, category, null)));
            return;
        }
        showScoreboard(stage, group, category, null);
    }

    /**
     * 입력받은 이름으로 새 기록을 저장하고, 방금 기록을 강조한 스코어보드를 보여 준다.
     * 저장에 실패하면 알리고 기록 없이 스코어보드를 보여 준다.
     */
    private void saveNewRecord(Stage stage, ScoreboardGroup group, ScoreCategory category, long score, String name) {
        ScoreEntry entry = new ScoreEntry(UUID.randomUUID(), name, score, category.mode(), category.difficulty());
        ScoreboardGroup updatedGroup = group.addEntry(entry);

        try {
            scoreRepository.save(updatedGroup.getAllEntries());
        } catch (IOException exception) {
            showError(stage, "새 점수 기록을 저장하지 못했습니다.");
            showScoreboard(stage, group, category, null);
            return;
        }
        showScoreboard(stage, updatedGroup, category, entry.getId());
    }

    // 이 점수가 기록되면 몇 위가 되는지 (동점은 먼저 기록한 쪽이 위라는 스코어보드 규칙 그대로)
    private int findExpectedRank(ScoreboardGroup group, ScoreCategory category, long score) {
        ScoreEntry preview = new ScoreEntry(UUID.randomUUID(), "", score, category.mode(), category.difficulty());
        return group.getScoreboard(category).addEntry(preview).getRank(preview.getId());
    }
    // AI-assisted code end

    /**
     * 파일 읽기 또는 저장 실패를 사용자에게 알린다
     *
     */
    private void showError(Stage stage, String message) {

        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(stage);
        alert.setTitle("오류");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    // 모드와 난이도에 맞는 새 게임을 만든다
    private Game createGame(GameMode mode, Difficulty difficulty) {
        GameConfig config = new GameConfig(GameKind.TETRIS.width(), GameKind.TETRIS.height());
        Board board = new Board(config.getBoardWidth(), config.getBoardHeight());
        TetrominoGenerator generator = new TetrominoGenerator(new Random(), difficulty.createWeights());
        Game game = new Game(board, generator, difficulty, mode);
        return game;
    }

}

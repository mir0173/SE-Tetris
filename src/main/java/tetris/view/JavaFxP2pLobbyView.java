package tetris.view;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;
import tetris.battle.BattleMode;
import tetris.battle.BattleSettings;
import tetris.model.Difficulty;
import tetris.model.GameKind;
import tetris.network.LobbyState;
import tetris.network.MatchStart;
import tetris.network.P2pLobbyController;
import tetris.network.PeerRole;

public final class JavaFxP2pLobbyView {
    private static final double SPACING = 12;
    private static final double PADDING = 24;
    private static final List<String> VIRTUAL_ADAPTER_MARKERS = List.of(
            "virtual", "hamachi", "hyper-v", "vethernet", "wsl", "vpn", "wireguard", "tailscale", "zerotier");
    // AI-assisted code start (redesign)
    private static final double COLUMN_GAP = 28;
    private static final double COLUMN_WIDTH = 330;
    private static final double TITLE_FONT_SIZE = 22;
    private static final double TEXT_FONT_SIZE = 14;
    // AI-assisted code end

    private final TextField addressField = new TextField("127.0.0.1");
    private final TextField portField = new TextField(String.valueOf(P2pLobbyController.DEFAULT_PORT));
    private final Button hostButton = new Button("서버 열기");
    private final Button connectButton = new Button("접속");
    private final Button cancelButton = new Button("연결 취소 / 종료");
    private final Button readyButton = new Button("게임 시작");
    private final Button resetButton = new Button("대기실로 돌아가기");
    private final Button backButton = new Button("메뉴로");
    private final Button itemGuideButton = new Button("아이템 설명"); // AI-assisted (item tutorial) 아이템 모드일 때만 보임
    private final ComboBox<GameKind> gameBox = new ComboBox<>();
    private final ComboBox<BattleMode> modeBox = new ComboBox<>();
    private final ComboBox<Difficulty> difficultyBox = new ComboBox<>();
    private final Spinner<Integer> durationSpinner = new Spinner<>(
            BattleSettings.MIN_TIME_LIMIT_SECONDS, BattleSettings.MAX_TIME_LIMIT_SECONDS,
            BattleSettings.DEFAULT_TIME_LIMIT_SECONDS, 10);
    private final Label statusLabel = new Label();
    private final Label healthLabel = new Label();
    private final Label localReadyLabel = new Label("나: 대기");
    private final Label remoteReadyLabel = new Label("상대: 대기");
    private final Label matchLabel = new Label();
    private final Scene scene;
    private final boolean colorBlindMode;

    private Stage itemGuideStage;
    private P2pLobbyController controller;
    private boolean rendering;

    public JavaFxP2pLobbyView(boolean colorBlindMode) {
        this.colorBlindMode = colorBlindMode;
        addressField.setId("p2p-address");
        portField.setId("p2p-port");
        hostButton.setId("p2p-host");
        connectButton.setId("p2p-connect");
        readyButton.setId("p2p-ready");
        modeBox.setId("p2p-mode");
        gameBox.setId("p2p-game");
        gameBox.getItems().setAll(GameKind.values());
        difficultyBox.setId("p2p-difficulty");
        durationSpinner.setId("p2p-duration");
        statusLabel.setId("p2p-status");
        healthLabel.setId("p2p-health");
        healthLabel.setWrapText(true);
        healthLabel.managedProperty().bind(healthLabel.visibleProperty());
        healthLabel.setVisible(false);
        localReadyLabel.setId("p2p-local-ready");
        remoteReadyLabel.setId("p2p-remote-ready");
        matchLabel.setId("p2p-match");
        resetButton.setId("p2p-reset");
        cancelButton.setId("p2p-cancel");
        backButton.setId("p2p-back");
        // AI-assisted code start (item tutorial)
        itemGuideButton.setId("p2p-item-guide");
        itemGuideButton.managedProperty().bind(itemGuideButton.visibleProperty());
        itemGuideButton.setVisible(false);
        itemGuideButton.setOnAction(event -> showItemGuide());
        // AI-assisted code end

        modeBox.getItems().setAll(BattleMode.values());
        difficultyBox.getItems().setAll(Difficulty.values());
        statusLabel.setWrapText(true);
        matchLabel.setWrapText(true);
        Label ipLabel = new Label("내 LAN IPv4: " + findLocalIpv4());
        ipLabel.setId("p2p-local-ip");
        ipLabel.setWrapText(true);

        // AI-assisted code start (redesign)
        // 왼쪽 칸: 연결(내 IP, 상대 IP·포트, 서버 열기·접속) + 경기 설정(서버만 바꿀 수 있음)
        GridPane connectFields = createFields();
        connectFields.addRow(0, createText("상대 IPv4"), addressField);
        connectFields.addRow(1, createText("포트"), portField);
        GridPane matchFields = createFields();
        matchFields.addRow(0, createText("대전 모드"), modeBox);
        matchFields.addRow(1, createText("난이도"), difficultyBox);
        matchFields.addRow(2, createText("제한시간(초)"), durationSpinner);
        matchFields.addRow(3, createText("게임 종류"), gameBox);
        VBox leftColumn = createColumn(SettingsRow.createGroupTitle("연결"), ipLabel, connectFields,
                new HBox(SPACING, hostButton, connectButton),
                SettingsRow.createGroupTitle("경기 설정 (서버만 변경)"), matchFields);

        // 오른쪽 칸: 상태(연결 메시지, 지연) + 준비(나·상대 준비 상태, 게임 시작)
        for (Label badge : new Label[] {localReadyLabel, remoteReadyLabel}) {
            badge.getStyleClass().add("battle-pill");
        }
        statusLabel.setFont(Theme.uiFont(TEXT_FONT_SIZE));
        VBox rightColumn = createColumn(SettingsRow.createGroupTitle("상태"), statusLabel, healthLabel,
                SettingsRow.createGroupTitle("준비"), new HBox(SPACING, localReadyLabel, remoteReadyLabel),
                readyButton, itemGuideButton, matchLabel, resetButton); // AI-assisted (item tutorial) 아이템 설명 버튼

        Label title = new Label("P2P 대전");
        title.setFont(Theme.uiFont(FontWeight.BOLD, TITLE_FONT_SIZE));
        HBox columns = new HBox(COLUMN_GAP, leftColumn, rightColumn);
        HBox bottomButtons = new HBox(SPACING, cancelButton, backButton);
        bottomButtons.setAlignment(Pos.CENTER);
        VBox root = new VBox(SPACING * 1.5, title, columns, bottomButtons);
        root.setPadding(new Insets(PADDING));

        // 화면 아래 키 안내 (버튼·입력 칸은 Tab으로 고르고 Space로 누른다)
        KeyHintBar keyHints = new KeyHintBar()
                .add("항목 이동", "TAB")
                .add("버튼 누르기", "SPACE")
                .add("값 바꾸기", "UP", "DOWN");
        BorderPane frame = new BorderPane(root);
        frame.setBottom(keyHints);
        scene = new Scene(frame); // 크기는 내용에 맞춘다
        Theme.apply(scene);
        // AI-assisted code end
        gameBox.valueProperty().addListener((observable, previous, current) -> updateSettings());
        modeBox.valueProperty().addListener((observable, previous, current) -> updateSettings());
        difficultyBox.valueProperty().addListener((observable, previous, current) -> updateSettings());
        durationSpinner.valueProperty().addListener((observable, previous, current) -> updateSettings());
    }

    // AI-assisted code start (redesign)
    private GridPane createFields() {
        GridPane fields = new GridPane();
        fields.setHgap(SPACING);
        fields.setVgap(SPACING);
        return fields;
    }

    private VBox createColumn(Node... children) {
        VBox column = new VBox(SPACING, children);
        column.setPrefWidth(COLUMN_WIDTH);
        column.setMinWidth(COLUMN_WIDTH);
        return column;
    }

    private Label createText(String text) {
        Label label = new Label(text);
        label.setFont(Theme.uiFont(TEXT_FONT_SIZE));
        return label;
    }
    // AI-assisted code end

    /** 화면 조작을 컨트롤러와 메뉴 복귀 동작에 연결한다. */
    public void bind(P2pLobbyController controller, Runnable onBack) {
        this.controller = controller;
        hostButton.setOnAction(event -> runAction(() -> controller.host(readPort())));
        connectButton.setOnAction(event -> runAction(() -> controller.connect(addressField.getText(), readPort())));
        cancelButton.setOnAction(event -> controller.cancel());
        readyButton.setOnAction(event -> controller.toggleReady());
        resetButton.setOnAction(event -> controller.returnToLobby());
        backButton.setOnAction(event -> onBack.run());
        controller.refresh();
    }

    public Scene getScene() {
        return scene;
    }

    public void setRecentAddress(String address) {
        addressField.setText(address);
    }

    /** 대기실 상태를 화면에 적용하는 중인지 반환한다. */
    public boolean isRenderingState() {
        return rendering;
    }

    /** 화면 스레드에서 대기실의 최신 상태를 표시한다. */
    public void render(LobbyState state) {
        rendering = true;
        try {
            gameBox.setValue(state.settings().gameKind());
            var modes = BattleSettings.modesFor(state.settings().gameKind());
            if (!modeBox.getItems().equals(modes)) {
                modeBox.getItems().setAll(modes);
            }
            modeBox.setValue(state.settings().mode());
            difficultyBox.setValue(state.settings().difficulty());
            if (state.settings().mode() == BattleMode.TIME_LIMIT) {
                durationSpinner.getValueFactory().setValue(state.settings().timeLimitSeconds());
            }
            boolean idle = state.phase() == LobbyState.Phase.IDLE;
            boolean hostCanConfigure = state.role() == PeerRole.HOST
                    && (state.phase() == LobbyState.Phase.HOSTING || state.phase() == LobbyState.Phase.CONNECTED);
            addressField.setDisable(!idle);
            portField.setDisable(!idle);
            hostButton.setDisable(!idle);
            connectButton.setDisable(!idle);
            cancelButton.setDisable(idle);
            modeBox.setDisable(!hostCanConfigure);
            gameBox.setDisable(!hostCanConfigure);
            difficultyBox.setDisable(!hostCanConfigure || state.settings().gameKind() == GameKind.PUYO);
            durationSpinner.setDisable(!hostCanConfigure || state.settings().mode() != BattleMode.TIME_LIMIT);
            readyButton.setDisable(state.phase() != LobbyState.Phase.CONNECTED);
            readyButton.setText(state.localReady() ? "준비 취소" : "게임 시작");
            localReadyLabel.setText("나: " + (state.localReady() ? "준비 완료" : "대기"));
            remoteReadyLabel.setText("상대: " + (state.remoteReady() ? "준비 완료" : "대기"));
            statusLabel.setText(state.message());
            healthLabel.setText(state.health() == null ? "" : state.health().displayText());
            healthLabel.setVisible(state.health() != null);
            resetButton.setVisible(state.role() == PeerRole.HOST && state.phase() == LobbyState.Phase.STARTED);
            itemGuideButton.setVisible(state.settings().mode() == BattleMode.ITEM); // AI-assisted (item tutorial)
            resetButton.setManaged(resetButton.isVisible());
            if (state.phase() != LobbyState.Phase.STARTED) {
                matchLabel.setText("");
            }
        } finally {
            rendering = false;
        }
    }

    // AI-assisted code start (item tutorial)
    /**
     * 아이템 안내를 대기실 위 작은 창으로 띄운다. 창이 떠 있는 동안에도 연결과 대기실 갱신은 계속된다.
     * 양쪽이 준비를 마쳐 경기를 시작하면 설명 창을 닫는다.
     */
    private void showItemGuide() {
        Stage guide = new Stage();
        if (scene.getWindow() != null) {
            guide.initOwner(scene.getWindow());
            guide.initModality(Modality.WINDOW_MODAL);
        }
        ItemTutorialPanel panel = new ItemTutorialPanel(colorBlindMode, false, "닫기",
                hide -> closeItemGuide(), this::closeItemGuide);
        StackPane root = new StackPane(panel);
        root.setPadding(new Insets(PADDING));
        Scene guideScene = new Scene(root);
        Theme.apply(guideScene);
        guide.setTitle("아이템 설명");
        guide.setScene(guideScene);
        guide.setOnHidden(event -> itemGuideStage = null);
        itemGuideStage = guide;
        guide.show();
        panel.focusStart();
    }

    /** 경기로 넘어가기 전에 대기실의 설명 창을 닫는다. */
    public void closeItemGuide() {
        if (itemGuideStage != null) {
            itemGuideStage.close();
        }
    }
    // AI-assisted code end

    /** 실제 대전 시작 콜백을 연결하기 전까지 준비 완료 결과만 표시한다. */
    public void showMatchReady(MatchStart start) {
        matchLabel.setText("준비 완료 · " + start.settings().mode()
                + " / " + start.settings().difficulty().getDisplayName());
    }

    private void updateSettings() {
        if (rendering || controller == null || modeBox.getValue() == null || difficultyBox.getValue() == null) {
            return;
        }
        GameKind game = gameBox.getValue();
        if (game == null) {
            return;
        }
        BattleMode selected = modeBox.getValue();
        BattleMode mode = BattleSettings.modesFor(game).contains(selected) ? selected : BattleMode.NORMAL;
        runAction(() -> controller.updateSettings(new BattleSettings(mode, difficultyBox.getValue(),
                mode == BattleMode.TIME_LIMIT ? durationSpinner.getValue() : 0, game)));
    }

    private int readPort() {
        try {
            int port = Integer.parseInt(portField.getText().strip());
            if (port < 1 || port > 65_535) {
                throw new NumberFormatException();
            }
            return port;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("포트는 1~65535 사이의 숫자로 입력해주세요.");
        }
    }

    private void runAction(Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException | IllegalStateException exception) {
            statusLabel.setText(exception.getMessage());
        }
    }

    // AI-assisted code start (P2P LAN address)
    private static String findLocalIpv4() {
        try {
            var interfaces = NetworkInterface.getNetworkInterfaces();
            if (interfaces == null) {
                return "LAN 주소 없음";
            }

            List<AdapterAddress> candidates = new ArrayList<>();
            for (NetworkInterface network : Collections.list(interfaces)) {
                if (network.isUp() && !network.isLoopback() && !network.isVirtual()) {
                    network.inetAddresses().forEach(address -> candidates.add(
                            new AdapterAddress(network.getName(), network.getDisplayName(), address)));
                }
            }
            return selectLanIpv4(candidates);
        } catch (SocketException exception) {
            return "주소 조회 실패";
        }
    }

    /** 활성 어댑터의 주소 중 Wi-Fi IPv4를 우선하고, 없으면 유선 LAN 주소를 고른다. */
    static String selectLanIpv4(List<AdapterAddress> candidates) {
        Inet4Address fallback = null;
        for (AdapterAddress candidate : candidates) {
            if (!(candidate.address() instanceof Inet4Address address)
                    || address.isAnyLocalAddress() || address.isLoopbackAddress()
                    || address.isLinkLocalAddress() || address.isMulticastAddress()) {
                continue;
            }

            String name = candidate.name().toLowerCase(Locale.ROOT);
            String description = (name + " " + candidate.displayName()).toLowerCase(Locale.ROOT);
            // Windows의 Hamachi와 Hyper-V는 NetworkInterface.isVirtual()이 false일 수 있다.
            if (VIRTUAL_ADAPTER_MARKERS.stream().anyMatch(description::contains)) {
                continue;
            }
            if (name.startsWith("wireless") || name.startsWith("wlan") || name.startsWith("wlp")
                    || description.contains("wi-fi") || description.contains("wifi")
                    || description.contains("wireless") || description.contains("802.11")) {
                return address.getHostAddress();
            }
            if (fallback == null) {
                fallback = address;
            }
        }
        return fallback == null ? "LAN 주소 없음" : fallback.getHostAddress();
    }

    record AdapterAddress(String name, String displayName, InetAddress address) { }
    // AI-assisted code end
}

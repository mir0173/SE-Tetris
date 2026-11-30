package tetris.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import javafx.application.Platform;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Window;
import tetris.battle.BattleMode;
import tetris.battle.BattleSettings;
import tetris.model.Difficulty;
import tetris.model.PieceType;
import tetris.network.LobbyState;
import tetris.network.MatchStart;
import tetris.network.P2pLobbyController;
import tetris.network.PeerRole;

// AI-assisted code start
class JavaFxP2pLobbyViewTest {
    private final List<Endpoint> endpoints = new ArrayList<>();

    @BeforeAll
    static void initializeJavaFx() throws Exception {
        try {
            Platform.startup(() -> { });
        } catch (IllegalStateException alreadyStarted) {
            // 다른 테스트가 시작한 JavaFX를 공유한다.
        }
        onFx(() -> { Platform.setImplicitExit(false); return null; });
    }

    @AfterEach
    void closeControllers() throws Exception {
        onFx(() -> { endpoints.forEach(endpoint -> endpoint.controller.close()); return null; });
    }

    @Test
    void disableReadyAndConfigurationBeforeConnection() throws Exception {
        Endpoint endpoint = endpoint();
        onFx(() -> {
            assertTrue(endpoint.button("p2p-ready").isDisabled());
            assertTrue(endpoint.view.getScene().lookup("#p2p-mode").isDisabled());
            assertFalse(endpoint.button("p2p-host").isDisabled());
            assertFalse(endpoint.button("p2p-connect").isDisabled());
            return null;
        });
    }

    @Test
    void showInvalidPortWithoutOpeningServer() throws Exception {
        Endpoint endpoint = endpoint();
        onFx(() -> {
            ((TextField) endpoint.view.getScene().lookup("#p2p-port")).setText("not-a-port");
            endpoint.button("p2p-host").fire();
            assertTrue(endpoint.label("p2p-status").getText().contains("포트"));
            assertEquals(LobbyState.Phase.IDLE, endpoint.controller.getState().phase());
            return null;
        });
    }

    @Test
    void synchronizeModeSelectionAndStartWithButtons() throws Exception {
        Endpoint host = endpoint();
        Endpoint client = endpoint();
        connect(host, client);
        onFx(() -> {
            host.modeBox().setValue(BattleMode.ITEM);
            return null;
        });
        client.await(state -> state.settings().mode() == BattleMode.ITEM);
        onFx(() -> {
            assertEquals(BattleMode.ITEM, client.modeBox().getValue());
            assertTrue(client.modeBox().isDisabled());
            assertFalse(host.modeBox().isDisabled());
            host.button("p2p-ready").fire();
            client.button("p2p-ready").fire();
            return null;
        });
        assertNotNull(host.starts.poll(5, TimeUnit.SECONDS));
        assertNotNull(client.starts.poll(5, TimeUnit.SECONDS));
        onFx(() -> {
            assertTrue(host.label("p2p-match").getText().contains("아이템"));
            assertTrue(client.label("p2p-match").getText().contains("아이템"));
            assertTrue(host.button("p2p-ready").isDisabled());
            assertTrue(host.button("p2p-reset").isVisible());
            assertFalse(client.button("p2p-reset").isVisible());
            return null;
        });
        System.out.println("[P2P 화면] 서버 모드 선택 → 상대 표시 → 양쪽 버튼 준비 → 준비 완료 표시 PASS");
    }

    @Test
    void resetDisplayedReadinessAfterSettingsChange() throws Exception {
        Endpoint host = endpoint();
        Endpoint client = endpoint();
        connect(host, client);
        onFx(() -> { host.button("p2p-ready").fire(); return null; });
        client.await(LobbyState::remoteReady);
        onFx(() -> { host.modeBox().setValue(BattleMode.TIME_LIMIT); return null; });
        client.await(state -> state.settings().mode() == BattleMode.TIME_LIMIT);
        onFx(() -> {
            assertEquals("나: 대기", host.label("p2p-local-ready").getText());
            assertEquals("상대: 대기", client.label("p2p-remote-ready").getText());
            assertFalse(host.view.getScene().lookup("#p2p-duration").isDisabled());
            assertTrue(client.view.getScene().lookup("#p2p-duration").isDisabled());
            return null;
        });
    }

    @Test
    void closeControllerWhenReturningToMenu() throws Exception {
        Endpoint endpoint = endpoint();
        onFx(() -> { endpoint.button("p2p-back").fire(); return null; });
        assertEquals(LobbyState.Phase.CLOSED, endpoint.controller.getState().phase());
    }

    private Endpoint endpoint() throws Exception {
        Endpoint endpoint = onFx(Endpoint::new);
        endpoints.add(endpoint);
        return endpoint;
    }

    private void connect(Endpoint host, Endpoint client) throws Exception {
        onFx(() -> { host.controller.host(0); return null; });
        int port = host.await(state -> state.phase() == LobbyState.Phase.HOSTING && state.port() > 0).port();
        onFx(() -> { client.controller.connect("127.0.0.1", port); return null; });
        host.await(state -> state.phase() == LobbyState.Phase.CONNECTED);
        client.await(state -> state.phase() == LobbyState.Phase.CONNECTED);
    }

    private static final class Endpoint {
        private final JavaFxP2pLobbyView view = new JavaFxP2pLobbyView(false);
        private final BlockingQueue<LobbyState> states = new LinkedBlockingQueue<>();
        private final BlockingQueue<MatchStart> starts = new LinkedBlockingQueue<>();
        private final P2pLobbyController controller = new P2pLobbyController(Platform::runLater,
                state -> { view.render(state); states.add(state); },
                start -> { view.showMatchReady(start); starts.add(start); },
                new BattleSettings(BattleMode.NORMAL, Difficulty.NORMAL, 0));

        private Endpoint() {
            view.bind(controller, controller::close);
        }

        private Button button(String id) {
            view.getScene().getRoot().applyCss();
            return (Button) view.getScene().lookup("#" + id);
        }

        private Label label(String id) {
            return (Label) view.getScene().lookup("#" + id);
        }

        @SuppressWarnings("unchecked")
        private ComboBox<BattleMode> modeBox() {
            return (ComboBox<BattleMode>) view.getScene().lookup("#p2p-mode");
        }

        private LobbyState await(Predicate<LobbyState> condition) throws Exception {
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            while (true) {
                LobbyState state = states.poll(Math.max(0, deadline - System.nanoTime()), TimeUnit.NANOSECONDS);
                assertNotNull(state, "화면 갱신 시간 초과: " + controller.getState());
                if (condition.test(state)) {
                    return state;
                }
            }
        }
    }

    private static <T> T onFx(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        Platform.runLater(task);
        try {
            return task.get(10, TimeUnit.SECONDS);
        } catch (ExecutionException exception) {
            if (exception.getCause() instanceof Error error) {
                throw error;
            }
            if (exception.getCause() instanceof Exception cause) {
                throw cause;
            }
            throw new RuntimeException(exception.getCause());
        }
    }

    // AI-assisted code start (item tutorial)
    @Test
    void showItemGuideButtonOnlyInItemMode() throws Exception {
        onFx(() -> {
            // given
            JavaFxP2pLobbyView view = new JavaFxP2pLobbyView(false);
            Button guide = (Button) view.getScene().lookup("#p2p-item-guide");

            // when / then: 일반 모드에서는 숨김
            view.render(lobbyState(BattleMode.NORMAL));
            assertFalse(guide.isVisible());

            // when / then: 아이템 모드면 보임
            view.render(lobbyState(BattleMode.ITEM));
            assertTrue(guide.isVisible());
            return null;
        });
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void openItemTutorialWithLobbyPaletteAndCloseIt(boolean colorBlindMode) throws Exception {
        onFx(() -> {
            // given: 아이템 모드 대기실
            JavaFxP2pLobbyView view = new JavaFxP2pLobbyView(colorBlindMode);
            view.render(lobbyState(BattleMode.ITEM));

            // when: 아이템 설명 버튼
            ((Button) view.getScene().lookup("#p2p-item-guide")).fire();

            // then: 안내 창이 뜨고(다시 보지 않기 없음), 닫기로 닫힌다
            Window guide = Window.getWindows().stream()
                    .filter(window -> window.getScene() != null
                            && window.getScene().lookup("#" + ItemTutorialPanel.ID) != null)
                    .findFirst().orElseThrow();
            try {
                assertNull(guide.getScene().lookup("#" + ItemTutorialPanel.HIDE_ID));
                var row = guide.getScene().lookup("#item-tutorial-LINE_CLEAR");
                Canvas picture = (Canvas) row.lookup(".item-picture");
                var expected = new BlockRenderer(colorBlindMode).colorOf(PieceType.T);
                assertEquals(expected, picture.snapshot(null, null).getPixelReader().getColor(12, 42));
                ((Button) guide.getScene().lookup("#" + ItemTutorialPanel.START_ID)).fire();
                assertFalse(guide.isShowing());
            } finally {
                guide.hide();
            }
            return null;
        });
    }

    @Test
    void preferWifiIpv4WhenEthernetAndVirtualAdaptersComeFirst() throws UnknownHostException {
        String selected = JavaFxP2pLobbyView.selectLanIpv4(List.of(
                adapterAddress("ethernet_1", "LogMeIn Hamachi Virtual Ethernet Adapter", "25.1.2.3"),
                adapterAddress("ethernet_2", "Hyper-V Virtual Ethernet Adapter", "172.23.1.1"),
                adapterAddress("ethernet_3", "Realtek Ethernet", "192.168.1.20"),
                adapterAddress("wireless_4", "MediaTek Wi-Fi Wireless LAN Card", "172.30.1.24")));
        assertEquals("172.30.1.24", selected);
    }

    @Test
    void fallBackToEthernetWhenWifiDoesNotHaveUsableIpv4() throws UnknownHostException {
        String selected = JavaFxP2pLobbyView.selectLanIpv4(List.of(
                adapterAddress("ethernet_1", "LogMeIn Hamachi Virtual Ethernet Adapter", "25.1.2.3"),
                adapterAddress("ethernet_2", "Hyper-V Virtual Ethernet Adapter", "172.23.1.1"),
                adapterAddress("wireless_3", "Wi-Fi", "fe80::1234"),
                adapterAddress("wireless_3", "Wi-Fi", "169.254.1.2"),
                adapterAddress("ethernet_4", "Realtek Ethernet", "192.168.1.20")));
        assertEquals("192.168.1.20", selected);
    }

    @Test
    void reportNoLanAddressWhenOnlyVirtualOrLocalOnlyAddressesExist() throws UnknownHostException {
        String selected = JavaFxP2pLobbyView.selectLanIpv4(List.of(
                adapterAddress("ethernet_1", "Hamachi", "25.1.2.3"),
                adapterAddress("ethernet_2", "vEthernet (WSL)", "172.23.1.1"),
                adapterAddress("lo", "Loopback", "127.0.0.1"),
                adapterAddress("ethernet_3", "Ethernet", "0.0.0.0")));
        assertEquals("LAN 주소 없음", selected);
    }

    private static JavaFxP2pLobbyView.AdapterAddress adapterAddress(String name, String description, String ip)
            throws UnknownHostException {
        return new JavaFxP2pLobbyView.AdapterAddress(name, description, InetAddress.getByName(ip));
    }

    private static LobbyState lobbyState(BattleMode mode) {
        return new LobbyState(LobbyState.Phase.CONNECTED, PeerRole.HOST, 50000,
                new BattleSettings(mode, Difficulty.NORMAL, 0), false, false, "", null);
    }
    // AI-assisted code end
}
// AI-assisted code end

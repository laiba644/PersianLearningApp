package edu.persianlearningapp.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.NotSerializableException;
import java.io.Serializable;
import java.lang.reflect.Proxy;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.rmi.AlreadyBoundException;
import java.rmi.ConnectException;
import java.rmi.NotBoundException;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.rmi.UnknownHostException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.RMIClientSocketFactory;
import java.rmi.server.RMIServerSocketFactory;
import java.rmi.server.UnicastRemoteObject;
import java.util.Collections;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.function.Executable;

import edu.persianlearningapp.client.BusinessFacadeRmiClient;
import edu.persianlearningapp.client.RemoteAccessException;
import edu.persianlearningapp.client.RemoteAccessException.Category;
import edu.persianlearningapp.shared.ContractVersion;
import edu.persianlearningapp.shared.RemoteBusinessFacade;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC4GlossaryEntryDTO;

@Timeout(15)
class Wp04RmiConnectionIntegrationTest {
    private static final String HOST = "127.0.0.1";
    private static final String SERVICE_NAME = "PersianLearning";

    @Test
    void registryLookupAndChapterReadTransferACopyWithPersianAndUrduText() throws Exception {
        UC1ChapterDTO original = new UC1ChapterDTO(13, "درس نخست");
        original.addGlossaryEntry(new UC4GlossaryEntryDTO(7, 13, "کتاب", "یہ ایک کتاب ہے"));
        try (TestRmiServer server = new TestRmiServer(0)) {
            server.bind(chapterService(ContractVersion.CURRENT, original));
            BusinessFacadeRmiClient client = new BusinessFacadeRmiClient(HOST, server.port, SERVICE_NAME);
            client.reconnect();

            UC1ChapterDTO received = client.listChapters().get(0);
            assertNotSame(original, received);
            assertEquals(original.getId(), received.getId());
            assertEquals("درس نخست", received.getTitle());
            UC4GlossaryEntryDTO entry = received.getGlossaryEntries().get(0);
            assertEquals("کتاب", entry.getPersianWord());
            assertEquals("یہ ایک کتاب ہے", entry.getUrduMeaning());

            received.setTitle("عنوان تازه");
            assertEquals("درس نخست", client.listChapters().get(0).getTitle());
        }
    }

    @Test
    void reportsMissingServiceBindingInReachableRegistry() throws Exception {
        try (TestRmiServer server = new TestRmiServer(0)) {
            BusinessFacadeRmiClient client = new BusinessFacadeRmiClient(HOST, server.port, SERVICE_NAME);
            assertTransportFailure(NotBoundException.class, client::reconnect);
        }
    }

    @Test
    void reportsAbsentRegistryAsTransportFailure() throws Exception {
        int unusedPort;
        try (ServerSocket reservation = new ServerSocket(0, 0, InetAddress.getByName(HOST))) {
            unusedPort = reservation.getLocalPort();
        }

        BusinessFacadeRmiClient client = new BusinessFacadeRmiClient(HOST, unusedPort, SERVICE_NAME);
        assertTransportFailure(ConnectException.class, client::reconnect);
    }

    @Test
    void reportsInvalidHostAsTransportFailure() throws Exception {
        try (TestRmiServer server = new TestRmiServer(0)) {
            BusinessFacadeRmiClient client = new BusinessFacadeRmiClient("[invalid]", server.port, SERVICE_NAME);
            assertTransportFailure(UnknownHostException.class, client::reconnect);
        }
    }

    @Test
    void rejectsIncompatibleRemoteContractVersion() throws Exception {
        try (TestRmiServer server = new TestRmiServer(0)) {
            server.bind(chapterService(ContractVersion.CURRENT + "-incompatible", new UC1ChapterDTO(13, "آزمائش")));
            BusinessFacadeRmiClient client = new BusinessFacadeRmiClient(HOST, server.port, SERVICE_NAME);
            RemoteAccessException failure = assertThrows(RemoteAccessException.class, client::reconnect);
            assertEquals(Category.TRANSPORT, failure.getCategory());
            assertTrue(failure.getMessage().contains("ورژن"));
        }
    }

    @Test
    void reportsSerializationFailureAndServiceRemainsReachable() throws Exception {
        try (TestRmiServer server = new TestRmiServer(0)) {
            server.bind(chapterService(ContractVersion.CURRENT, new UnserializableChapter()));
            BusinessFacadeRmiClient client = new BusinessFacadeRmiClient(HOST, server.port, SERVICE_NAME);
            client.reconnect();
            assertTransportFailure(NotSerializableException.class, client::listChapters);
            client.reconnect();
        }
    }

    @Test
    void reportsShutdownAndReconnectsToServiceAfterRestartOnSamePort() throws Exception {
        int port;
        BusinessFacadeRmiClient client;
        try (TestRmiServer server = new TestRmiServer(0)) {
            port = server.port;
            server.bind(chapterService(ContractVersion.CURRENT, new UC1ChapterDTO(13, "آغاز")));
            client = new BusinessFacadeRmiClient(HOST, port, SERVICE_NAME);
            assertEquals("آغاز", client.listChapters().get(0).getTitle());
        }

        RemoteAccessException failedRead = assertThrows(RemoteAccessException.class, client::listChapters);
        assertEquals(Category.TRANSPORT, failedRead.getCategory());
        assertTransportFailure(RemoteException.class, client::reconnect);

        try (TestRmiServer restarted = new TestRmiServer(port)) {
            restarted.bind(chapterService(ContractVersion.CURRENT, new UC1ChapterDTO(13, "دوباره")));
            client.reconnect();
            assertEquals("دوباره", client.listChapters().get(0).getTitle());
        }
    }

    private static void assertTransportFailure(Class<? extends Throwable> expectedCause, Executable call) {
        RemoteAccessException failure = assertThrows(RemoteAccessException.class, call);
        assertEquals(Category.TRANSPORT, failure.getCategory());
        Throwable cause = failure.getCause();
        while (cause != null && !expectedCause.isInstance(cause)) {
            cause = cause.getCause();
        }
        assertTrue(expectedCause.isInstance(cause), () -> "Expected cause " + expectedCause.getName() + ": " + failure);
    }

    // Hand-written responses keep database setup independent of the RMI connection tests.
    private static RemoteBusinessFacade chapterService(String version, UC1ChapterDTO chapter) {
        return (RemoteBusinessFacade) Proxy.newProxyInstance(RemoteBusinessFacade.class.getClassLoader(),
                new Class<?>[]{RemoteBusinessFacade.class}, (proxy, method, args) -> {
                    switch (method.getName()) {
                    case "getContractVersion":
                        return version;
                    case "listChapters":
                        return Collections.singletonList(chapter);
                    case "hashCode":
                        return System.identityHashCode(proxy);
                    case "equals":
                        return proxy == args[0];
                    case "toString":
                        return "RMI chapter test service";
                    default:
                        throw new AssertionError("Unexpected RMI call: " + method.getName());
                    }
                });
    }

    private static final class UnserializableChapter extends UC1ChapterDTO {
        private static final long serialVersionUID = 1L;
        private final Object unsupportedField = new Object();

        UnserializableChapter() {
            super(13, "آزمائش");
        }
    }

    private static final class TestRmiServer implements AutoCloseable {
        private final LoopbackSockets registrySockets = new LoopbackSockets();
        private final LoopbackSockets serviceSockets = new LoopbackSockets();
        private final Registry registry;
        private final int port;
        private RemoteBusinessFacade service;

        TestRmiServer(int port) throws IOException {
            registry = LocateRegistry.createRegistry(port, null, registrySockets);
            this.port = registrySockets.listener.getLocalPort();
        }

        void bind(RemoteBusinessFacade implementation) throws RemoteException, AlreadyBoundException {
            Remote stub = UnicastRemoteObject.exportObject(implementation, 0, serviceSockets, serviceSockets);
            service = implementation;
            registry.bind(SERVICE_NAME, stub);
        }

        @Override
        public void close() throws IOException {
            // Unexporting the registry can leave its listening socket open in this JVM.
            try (LoopbackSockets registryListener = registrySockets; LoopbackSockets serviceListener = serviceSockets) {
                try {
                    if (service != null) {
                        UnicastRemoteObject.unexportObject(service, true);
                    }
                } finally {
                    UnicastRemoteObject.unexportObject(registry, true);
                }
            }
        }
    }

    // Keep the registry and service on this computer, including calls made through the stub.
    private static final class LoopbackSockets
            implements RMIClientSocketFactory, RMIServerSocketFactory, Serializable, AutoCloseable {
        private static final long serialVersionUID = 1L;
        private transient ServerSocket listener;

        @Override
        public Socket createSocket(String host, int port) throws IOException {
            return new Socket(HOST, port);
        }

        @Override
        public ServerSocket createServerSocket(int port) throws IOException {
            ServerSocket socket = new ServerSocket();
            try {
                socket.setReuseAddress(true);
                socket.bind(new InetSocketAddress(HOST, port));
                listener = socket;
                return socket;
            } catch (IOException failure) {
                socket.close();
                throw failure;
            }
        }

        @Override
        public void close() throws IOException {
            if (listener != null) {
                listener.close();
            }
        }
    }
}

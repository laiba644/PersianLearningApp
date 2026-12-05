package edu.persianlearningapp.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.NotSerializableException;
import java.io.Serializable;
import java.lang.reflect.InvocationHandler;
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
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.function.Executable;

import edu.persianlearningapp.client.BusinessFacadeRmiClient;
import edu.persianlearningapp.client.RemoteAccessException;
import edu.persianlearningapp.client.RemoteAccessException.Category;
import edu.persianlearningapp.shared.ContractVersion;
import edu.persianlearningapp.shared.RemoteBusinessFacade;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionSubmissionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseSubmissionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.QuestionResultStatusEnum;
import edu.persianlearningapp.shared.DTO.UC12QuestionFeedbackDTO;
import edu.persianlearningapp.shared.DTO.UC12ResultsDTO;
import edu.persianlearningapp.shared.DTO.UC12SimilarityTypeEnum;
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

    @Test
    void missingServiceAllowsExplicitSubmissionAfterReconnect() throws Exception {
        ExerciseSubmissionDTO submission = sampleSubmission();
        AtomicReference<ExerciseSubmissionDTO> received = new AtomicReference<>();
        AtomicInteger calls = new AtomicInteger();
        try (TestRmiServer server = new TestRmiServer(0)) {
            BusinessFacadeRmiClient client = new BusinessFacadeRmiClient(HOST, server.port, SERVICE_NAME);
            assertTransportFailure(NotBoundException.class, () -> client.submitExercise(submission));

            server.bind(submissionService(sent -> {
                received.set(sent);
                calls.incrementAndGet();
                return sampleResult();
            }));
            client.reconnect();
            assertNull(received.get());
            assertEquals(0, calls.get());

            assertEquals(100.0, client.submitExercise(submission).getOverallScore());
            assertEquals(1, calls.get());
            assertEquals(submission.getExerciseId(), received.get().getExerciseId());
            assertEquals(Integer.valueOf(2), received.get().getResponses().get(0).getSelectedOptionId());
        }
    }

    @Test
    void lostReplyAfterSubmissionReportsUnknownOutcomeWithoutResending() throws Exception {
        ExerciseSubmissionDTO submission = sampleSubmission();
        AtomicInteger calls = new AtomicInteger();
        AtomicReference<ExerciseSubmissionDTO> received = new AtomicReference<>();
        try (TestRmiServer server = new TestRmiServer(0)) {
            server.bind(submissionService(sent -> {
                calls.incrementAndGet();
                received.set(sent);
                UC12ResultsDTO result = sampleResult();
                server.serviceSockets.disconnectClients();
                return result;
            }));
            BusinessFacadeRmiClient client = new BusinessFacadeRmiClient(HOST, server.port, SERVICE_NAME);
            client.reconnect();

            RemoteAccessException failure = assertThrows(RemoteAccessException.class,
                    () -> client.submitExercise(submission));
            assertEquals(Category.UNKNOWN_OUTCOME, failure.getCategory());
            assertEquals(submission.getExerciseId(), received.get().getExerciseId());
            assertEquals(Integer.valueOf(2), received.get().getResponses().get(0).getSelectedOptionId());
            assertEquals(1, calls.get());

            client.reconnect();
            assertEquals(1, calls.get());
        }
    }

    private static ExerciseSubmissionDTO sampleSubmission() {
        return new ExerciseSubmissionDTO("exercise-1", 13, true,
                Collections.singletonList(ExerciseQuestionSubmissionDTO.forMultipleChoice(1, 2)));
    }

    private static UC12ResultsDTO sampleResult() {
        UC12QuestionFeedbackDTO feedback = UC12QuestionFeedbackDTO.builder()
                .questionId(1).exerciseType(ExerciseTypeEnum.MULTIPLE_CHOICE)
                .prompt("سوال").learnerAnswer("آب").modelAnswer("آب")
                .score(100.0).status(QuestionResultStatusEnum.CORRECT)
                .similarityType(UC12SimilarityTypeEnum.NONE).similarityLabel("").build();
        return UC12ResultsDTO.builder().chapterId(13).overallScore(100.0).correctCount(1)
                .questionFeedbacks(Collections.singletonList(feedback)).build();
    }

    @FunctionalInterface
    private interface SubmissionHandler {
        UC12ResultsDTO submit(ExerciseSubmissionDTO submission) throws IOException;
    }

    private static RemoteBusinessFacade submissionService(SubmissionHandler handler) {
        return testService(ContractVersion.CURRENT, (proxy, method, args) -> {
            if ("submitExercise".equals(method.getName())) {
                return handler.submit((ExerciseSubmissionDTO) args[0]);
            }
            throw new AssertionError("Unexpected RMI call: " + method.getName());
        });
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
        return testService(version, (proxy, method, args) -> {
            if ("listChapters".equals(method.getName())) {
                return Collections.singletonList(chapter);
            }
            throw new AssertionError("Unexpected RMI call: " + method.getName());
        });
    }

    private static RemoteBusinessFacade testService(String version, InvocationHandler operations) {
        return (RemoteBusinessFacade) Proxy.newProxyInstance(RemoteBusinessFacade.class.getClassLoader(),
                new Class<?>[]{RemoteBusinessFacade.class}, (proxy, method, args) -> {
                    switch (method.getName()) {
                    case "getContractVersion":
                        return version;
                    case "hashCode":
                        return System.identityHashCode(proxy);
                    case "equals":
                        return proxy == args[0];
                    case "toString":
                        return "RMI test service";
                    default:
                        return operations.invoke(proxy, method, args);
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
        private final transient List<Socket> clients = new CopyOnWriteArrayList<>();

        @Override
        public Socket createSocket(String host, int port) throws IOException {
            return new Socket(HOST, port);
        }

        @Override
        public ServerSocket createServerSocket(int port) throws IOException {
            ServerSocket socket = new ServerSocket() {
                @Override
                public Socket accept() throws IOException {
                    Socket client = super.accept();
                    clients.add(client);
                    return client;
                }
            };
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

        void disconnectClients() throws IOException {
            for (Socket client : clients) {
                client.close();
                clients.remove(client);
            }
        }

        @Override
        public void close() throws IOException {
            if (listener != null) {
                try {
                    listener.close();
                } finally {
                    disconnectClients();
                }
            }
        }
    }
}

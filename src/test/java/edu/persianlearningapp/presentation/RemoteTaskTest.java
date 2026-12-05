package edu.persianlearningapp.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.GraphicsEnvironment;
import java.util.Collections;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import edu.persianlearningapp.client.RemoteAccessException;
import edu.persianlearningapp.client.RemoteAccessException.Category;

class RemoteTaskTest {

    @Test
    void runsCallOffEdtCallbacksOnEdtAndDisablesComponentsWhileRunning() throws Exception {
        JPanel owner = new JPanel();
        JButton button = new JButton("محفوظ کریں");
        CountDownLatch gate = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(1);
        AtomicBoolean callOnEdt = new AtomicBoolean(true);
        AtomicBoolean callbackOnEdt = new AtomicBoolean(false);
        AtomicReference<String> value = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            RemoteTask.run(
                    owner,
                    Collections.singletonList(button),
                    () -> {
                        callOnEdt.set(SwingUtilities.isEventDispatchThread());
                        gate.await(3, TimeUnit.SECONDS);
                        return "ok";
                    },
                    result -> {
                        callbackOnEdt.set(SwingUtilities.isEventDispatchThread());
                        value.set(result);
                        done.countDown();
                    },
                    err -> done.countDown());
            assertFalse(button.isEnabled());
        });

        gate.countDown();
        assertTrue(done.await(3, TimeUnit.SECONDS));
        assertFalse(callOnEdt.get());
        assertTrue(callbackOnEdt.get());
        assertEquals("ok", value.get());
        SwingUtilities.invokeAndWait(() -> assertTrue(button.isEnabled()));
    }

    @Test
    void wrapsUnexpectedRuntimeExceptionIntoSafeRemoteAccessException() throws Exception {
        JPanel owner = new JPanel();
        CountDownLatch done = new CountDownLatch(1);
        AtomicBoolean callbackOnEdt = new AtomicBoolean(false);
        AtomicReference<RemoteAccessException> failure = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> RemoteTask.run(
                owner,
                null,
                () -> {
                    throw new IllegalStateException("internal sql stack");
                },
                ignored -> done.countDown(),
                ex -> {
                    callbackOnEdt.set(SwingUtilities.isEventDispatchThread());
                    failure.set(ex);
                    done.countDown();
                }));

        assertTrue(done.await(3, TimeUnit.SECONDS));
        assertTrue(callbackOnEdt.get());
        assertNotNull(failure.get());
        assertEquals(Category.SERVER, failure.get().getCategory());
        assertFalse(failure.get().getMessage().contains("sql"));
    }

    @Test
    void blocksSecondCallWhileOneIsRunningOnSameOwner() throws Exception {
        JPanel owner = new JPanel();
        CountDownLatch gate = new CountDownLatch(1);
        CountDownLatch firstDone = new CountDownLatch(1);
        AtomicInteger callCount = new AtomicInteger(0);

        SwingUtilities.invokeAndWait(() -> {
            RemoteTask.run(
                    owner,
                    null,
                    () -> {
                        callCount.incrementAndGet();
                        gate.await(3, TimeUnit.SECONDS);
                        return null;
                    },
                    ignored -> firstDone.countDown(),
                    err -> firstDone.countDown());
            RemoteTask.run(
                    owner,
                    null,
                    () -> {
                        callCount.incrementAndGet();
                        return null;
                    },
                    ignored -> {},
                    err -> {});
        });

        gate.countDown();
        assertTrue(firstDone.await(3, TimeUnit.SECONDS));
        assertEquals(1, callCount.get());
    }

    @Test
    void skipsCallbacksWhenDisplayableOwnerIsDisposedBeforeCompletion() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());

        AtomicReference<JFrame> frameRef = new AtomicReference<>();
        CountDownLatch gate = new CountDownLatch(1);
        CountDownLatch callFinished = new CountDownLatch(1);
        AtomicBoolean callbackRan = new AtomicBoolean(false);

        SwingUtilities.invokeAndWait(() -> {
            JFrame frame = new JFrame();
            frame.pack();
            frameRef.set(frame);
            RemoteTask.run(
                    frame,
                    null,
                    () -> {
                        gate.await(3, TimeUnit.SECONDS);
                        callFinished.countDown();
                        return "done";
                    },
                    ignored -> callbackRan.set(true),
                    err -> callbackRan.set(true));
            frame.dispose();
        });

        gate.countDown();
        assertTrue(callFinished.await(3, TimeUnit.SECONDS));
        SwingUtilities.invokeAndWait(() -> {});
        assertFalse(callbackRan.get());
    }
}

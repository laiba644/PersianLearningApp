package edu.persianlearningapp.presentation;

import java.awt.Component;
import java.awt.Cursor;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import edu.persianlearningapp.client.RemoteAccessException;
import edu.persianlearningapp.client.RemoteAccessException.Category;

public final class RemoteTask {

    private static final Set<Component> ACTIVE_OWNERS =
            Collections.newSetFromMap(new IdentityHashMap<Component, Boolean>());

    private RemoteTask() {
    }

    public static <T> void run(
            Component owner,
            Collection<? extends Component> toDisable,
            Callable<T> call,
            Consumer<T> onSuccess,
            Consumer<RemoteAccessException> onFailure) {
        run(owner, toDisable, null, null, call, onSuccess, onFailure);
    }

    public static <T> void run(
            Component owner,
            Collection<? extends Component> toDisable,
            JLabel statusLabel,
            String busyText,
            Callable<T> call,
            Consumer<T> onSuccess,
            Consumer<RemoteAccessException> onFailure) {

        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> run(
                    owner, toDisable, statusLabel, busyText, call, onSuccess, onFailure));
            return;
        }

        if (owner != null && !ACTIVE_OWNERS.add(owner)) {
            return;
        }

        final boolean wasDisplayable = owner != null && owner.isDisplayable();
        final List<Component> disabled = new ArrayList<>();
        if (toDisable != null) {
            for (Component component : toDisable) {
                if (component != null && component.isEnabled()) {
                    component.setEnabled(false);
                    disabled.add(component);
                }
            }
        }

        final Cursor previousCursor = owner != null ? owner.getCursor() : null;
        if (owner != null) {
            owner.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        }

        final String previousStatus = statusLabel != null ? statusLabel.getText() : null;
        if (statusLabel != null && busyText != null) {
            statusLabel.setText(busyText);
        }

        SwingWorker<T, Void> worker = new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return call.call();
            }

            @Override
            protected void done() {
                if (owner != null) {
                    ACTIVE_OWNERS.remove(owner);
                    owner.setCursor(previousCursor != null ? previousCursor : Cursor.getDefaultCursor());
                }
                for (Component component : disabled) {
                    component.setEnabled(true);
                }
                if (statusLabel != null && busyText != null && busyText.equals(statusLabel.getText())) {
                    statusLabel.setText(previousStatus != null ? previousStatus : " ");
                }

                if (wasDisplayable && !owner.isDisplayable()) {
                    return;
                }

                try {
                    T result = get();
                    if (onSuccess != null) {
                        onSuccess.accept(result);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    if (onFailure != null) {
                        onFailure.accept(new RemoteAccessException(
                                Category.TRANSPORT,
                                "کارروائی منقطع ہو گئی۔",
                                e));
                    }
                } catch (ExecutionException e) {
                    if (onFailure != null) {
                        onFailure.accept(toSafeException(e.getCause()));
                    }
                }
            }
        };
        worker.execute();
    }

    private static RemoteAccessException toSafeException(Throwable cause) {
        if (cause instanceof RemoteAccessException) {
            return (RemoteAccessException) cause;
        }
        return new RemoteAccessException(
                Category.SERVER,
                "سرور سے رابطے کے دوران خرابی پیش آئی۔ براہِ کرم دوبارہ کوشش کریں۔",
                cause);
    }
}

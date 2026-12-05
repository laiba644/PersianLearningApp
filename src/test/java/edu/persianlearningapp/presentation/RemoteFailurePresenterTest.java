package edu.persianlearningapp.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.Component;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JOptionPane;
import javax.swing.JPanel;

import org.junit.jupiter.api.Test;

import edu.persianlearningapp.client.RemoteAccessException;
import edu.persianlearningapp.client.RemoteAccessException.Category;

class RemoteFailurePresenterTest {

    @Test
    void transportInvokesReconnectOnlyWhenClicked() {
        AtomicInteger reconnects = new AtomicInteger();
        AtomicInteger reloads = new AtomicInteger();
        PrompterStub prompter = new PrompterStub(JOptionPane.NO_OPTION);

        RemoteFailurePresenter.handle(
                new JPanel(),
                new RemoteAccessException(Category.TRANSPORT, "رابطہ ٹوٹ گیا"),
                reconnects::incrementAndGet,
                reloads::incrementAndGet,
                prompter);
        assertEquals(0, reconnects.get());
        assertEquals(0, reloads.get());

        prompter.optionChoice = JOptionPane.YES_OPTION;
        RemoteFailurePresenter.handle(
                new JPanel(),
                new RemoteAccessException(Category.TRANSPORT, "رابطہ ٹوٹ گیا"),
                reconnects::incrementAndGet,
                reloads::incrementAndGet,
                prompter);
        assertEquals(1, reconnects.get());
        assertEquals(0, reloads.get());
    }

    @Test
    void conflictServerAndUnknownOutcomeInvokeReloadOnlyWhenClicked() {
        for (Category category : new Category[] { Category.CONFLICT, Category.SERVER, Category.UNKNOWN_OUTCOME }) {
            AtomicInteger reconnects = new AtomicInteger();
            AtomicInteger reloads = new AtomicInteger();
            PrompterStub prompter = new PrompterStub(JOptionPane.NO_OPTION);

            RemoteFailurePresenter.handle(
                    new JPanel(),
                    new RemoteAccessException(category, "خرابی"),
                    reconnects::incrementAndGet,
                    reloads::incrementAndGet,
                    prompter);
            assertEquals(0, reloads.get());

            prompter.optionChoice = JOptionPane.YES_OPTION;
            RemoteFailurePresenter.handle(
                    new JPanel(),
                    new RemoteAccessException(category, "خرابی"),
                    reconnects::incrementAndGet,
                    reloads::incrementAndGet,
                    prompter);
            assertEquals(1, reloads.get());
            assertEquals(0, reconnects.get());
        }
    }

    @Test
    void validationAndBusinessShowMessageWithoutReconnectOrReload() {
        for (Category category : new Category[] { Category.VALIDATION, Category.BUSINESS }) {
            AtomicInteger reconnects = new AtomicInteger();
            AtomicInteger reloads = new AtomicInteger();
            PrompterStub prompter = new PrompterStub(JOptionPane.YES_OPTION);

            RemoteFailurePresenter.handle(
                    new JPanel(),
                    new RemoteAccessException(category, "غلط معلومات"),
                    reconnects::incrementAndGet,
                    reloads::incrementAndGet,
                    prompter);
            assertEquals(1, prompter.messageCount);
            assertEquals(0, reconnects.get());
            assertEquals(0, reloads.get());
        }
    }

    private static final class PrompterStub implements RemoteFailurePresenter.DialogPrompter {
        int optionChoice;
        int messageCount;

        PrompterStub(int optionChoice) {
            this.optionChoice = optionChoice;
        }

        @Override
        public void showMessage(Component parent, String message, String title, int messageType) {
            messageCount++;
        }

        @Override
        public int showOption(Component parent, String message, String title, int messageType, Object[] options) {
            return optionChoice;
        }
    }
}

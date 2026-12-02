import java.util.Objects;

public class ReminderDemo {
    interface Reminder { void send(String message); }
    interface PlainLabel {
        default String label(String text) { return text; }
    }
    interface MarkedLabel {
        default String label(String text) { return "[done] " + text; }
    }

    abstract static class BaseReminder implements Reminder {
        private final String prefix;
        BaseReminder(String prefix) { this.prefix = prefix; }
        @Override public final void send(String message) {
            Objects.requireNonNull(message, "message");
            if (message.isEmpty()) { throw new IllegalArgumentException("empty message"); }
            deliver(prefix + message);
        }
        protected abstract void deliver(String message);
    }

    static final class EmailReminder extends BaseReminder
            implements PlainLabel, MarkedLabel {
        EmailReminder() { super("email:"); }
        @Override protected void deliver(String message) {
            System.out.println(message);
        }
        @Override public String label(String text) {
            return MarkedLabel.super.label(text);
        }
    }

    public static void main(String[] args) {
        EmailReminder email = new EmailReminder();
        Reminder reminder = email;
        reminder.send("tea");
        System.out.println(email.label("tea"));
    }
}

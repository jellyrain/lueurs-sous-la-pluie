import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Locale;

public class MeetingTimes {
    public static void main(String[] args) {
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("uuuu-MM-dd", Locale.ROOT)
                .withResolverStyle(ResolverStyle.STRICT);
        LocalDate borrowed = LocalDate.parse("2026-12-02", dateFormat);
        LocalDate due = borrowed.plusDays(3);
        ZoneId shanghai = ZoneId.of("Asia/Shanghai");
        ZonedDateTime meeting = LocalDateTime.of(2026, 12, 2, 9, 0).atZone(shanghai);
        DateTimeFormatter display = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm", Locale.ROOT);
        Instant instant = meeting.toInstant();
        Clock clock = Clock.fixed(instant, shanghai);
        System.out.println("due=" + due);
        System.out.println("days=" + ChronoUnit.DAYS.between(borrowed, due));
        System.out.println("utc=" + instant);
        System.out.println("shanghai=" + display.format(meeting));
        System.out.println("tokyo=" + display.format(meeting.withZoneSameInstant(ZoneId.of("Asia/Tokyo"))));
        System.out.println("hours=" + Duration.between(instant, instant.plusSeconds(7200)).toHours());
        System.out.println("legacyRoundTrip=" + Date.from(instant).toInstant().equals(instant));
        System.out.println("today=" + LocalDate.now(clock));
    }
}

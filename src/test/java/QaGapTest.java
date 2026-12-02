import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * QaGapTest - Extra unit tests that weren't covered by original.
 * These cover things from the manual test plan plus a test for bug EVT-07 that fails until it's fixed
 */

class QaGapTest {
    private static final LocalDate DAY = LocalDate.of(2026, 12, 4);

    @TempDir
    Path dir;

    private EventManager newManager(String name) {
        File f = dir.resolve(name).toFile();
        EventManager m = new EventManager(f, msg -> System.out.println("error: " + msg));
        m.load();
        return m;
    }

    @Test 
    @DisplayName("INV-02: end time equal to the start time is rejected")
    void endTimeSameAsStartIsRejected() {
        CalendarEvent e = new CalendarEvent("Meeting", DAY);
        // 10 AM to 10 AM shouldn't be allowed
        assertThrows(IllegalArgumentException.class, () -> e.setTimes(LocalTime.of(10, 0), LocalTime.of(10,0)));
    }

    @Test
    @DisplayName("REP: repeat every 99 is allowed but 100 is not")
    void repeatIntervalStopsAt99() {
        CalendarEvent e = new CalendarEvent("Gym", DAY);
        e.setRecurrence(Recurrence.WEEKLY);
        e.setInterval(CalendarEvent.MAX_INTERVAL); // 99 is the max
        assertEquals(99, e.getInterval());
        assertThrows(IllegalArgumentException.class, () -> e.setInterval(100));
        assertEquals(99, e.getInterval(), "a bad value should not change the old one");
    }

    @Test
    @DisplayName("SRC-05: searching for something that matches nothing gives no results")
    void searchWithNoMatchesIsEmpty() {
        EventManager m = newManager("search.dat");
        CalendarEvent fight = new CalendarEvent("UFC 300", DAY);
        fight.setLocation("Las Vegas");
        m.add(fight);

        assertTrue(m.search("zzzz", DAY).isEmpty());
        //quick check that a normal search still works
        assertEquals(List.of(fight), m.search("ufc", DAY));
    }

    //Checks that an 11 PM to 1 AM event shows in the time grid
    @Test
    @DisplayName("EVT-07 (bug): timed event crossing midnight shows in the time grid, not All day")
    void overnightTimedEventIsNotAllDay() {
        EventManager m = newManager("overnight.dat");
        CalendarEvent party = new CalendarEvent("Late party", LocalDate.of(2026, 12, 7));
        party.setEndDate(LocalDate.of(2026, 12, 8));
        party.setTimes(LocalTime.of(23, 0), LocalTime.of(1, 0)); // 11 PM to 1 AM the next day
        m.add(party);

        Occurrence day1 = m.getOccurrences(LocalDate.of(2026, 12, 7)).get(0);
        Occurrence day2 = m.getOccurrences(LocalDate.of(2026, 12, 8)).get(0);
        assertFalse(day1.isAllDayOnThisDay(), "Dec 7 should show it in the time grid");
        assertFalse(day2.isAllDayOnThisDay(), "Dec 8 should show it in the time grid");
    }

    //Checks that real all-day trips stay in the All day row so the fix doesn't break them
    @Test
    @DisplayName("EVT-07 (guard): all-day events lasting several days stay in the All day row")
    void multiDayAllDayEventStaysAllDay() {
        EventManager m = newManager("trip.dat");
        CalendarEvent trip = new CalendarEvent("Ski trip", DAY);
        trip.setEndDate(DAY.plusDays(2)); // no times = all day
        m.add(trip);

        for (int i = 0; i <= 2; i++) {
            Occurrence o = m.getOccurrences(DAY.plusDays(i)).get(0);
            assertTrue(o.isAllDayOnThisDay(), "day " + (i + 1) + " should be in the All day row");
        }
    }
}
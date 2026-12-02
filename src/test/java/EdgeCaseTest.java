import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Unusual input and larger calendars, to make sure nothing breaks at the edges. */
class EdgeCaseTest {
    private static final LocalDate DAY = LocalDate.of(2026, 11, 20);
    private static final ZoneId ZONE = ZoneId.of("America/New_York");

    @TempDir
    Path dir;

    private final List<String> errors = new ArrayList<>();

    private EventManager manager(File file) {
        EventManager manager = new EventManager(file, errors::add);
        manager.load();
        return manager;
    }

    @Test
    void unusualCharactersSurviveSavingAndLoading() {
        String[] titles = {
            "Café meeting – São Paulo team",
            "日本語のイベント",
            "Party 🎉🎂",
            "Back\\slash, tab\there; semicolon",
            "Line one\nLine two\r\nLine three",
            "   leading and trailing spaces   ",
        };
        File file = dir.resolve("events.dat").toFile();
        EventManager first = manager(file);
        for (String title : titles) {
            CalendarEvent event = new CalendarEvent(title, DAY);
            event.setNotes(title);
            event.setLocation(title);
            first.add(event);
        }
        EventManager reloaded = manager(file);
        assertTrue(errors.isEmpty(), "no load errors: " + errors);
        assertEquals(titles.length, reloaded.getEvents().size());
        for (CalendarEvent event : reloaded.getEvents()) {
            // titles are trimmed; notes and location are kept exactly as typed
            assertEquals(event.getTitle(), event.getNotes().strip());
            assertEquals(event.getNotes(), event.getLocation());
        }
    }

    @Test
    void longTextWithEmojiExportsAsValidIcsAndComesBack() {
        String notes = "🎉".repeat(60) + " é".repeat(80) + " plain text ".repeat(20);
        CalendarEvent event = new CalendarEvent("Long one; with, punctuation", DAY);
        event.setTimes(LocalTime.of(13, 0), LocalTime.of(14, 0));
        event.setNotes(notes);

        String ics = ICalendar.export(List.of(event), Instant.parse("2026-11-20T12:00:00Z"));
        for (String line : ics.split("\r\n")) {
            assertTrue(line.getBytes(StandardCharsets.UTF_8).length <= 75,
                "every .ics line must be at most 75 bytes: " + line);
            assertFalse(line.contains("�"), "an emoji was split in half");
        }

        ICalendar.Result back = ICalendar.parse(ics, ZONE);
        assertEquals(1, back.events.size());
        assertEquals("Long one; with, punctuation", back.events.get(0).getTitle());
        // import trims spaces at the very end of a value; everything else must match exactly
        assertEquals(notes.strip(), back.events.get(0).getNotes());
        assertEquals(LocalTime.of(13, 0), back.events.get(0).getStartTime());
    }

    @Test
    void eventsFileWithWindowsLineEndingsLoads() throws Exception {
        File file = dir.resolve("events.dat").toFile();
        EventManager first = manager(file);
        first.add(new CalendarEvent("One", DAY));
        first.add(new CalendarEvent("Two", DAY.plusDays(1)));

        String text = Files.readString(file.toPath(), StandardCharsets.UTF_8);
        Files.writeString(file.toPath(), text.replace("\n", "\r\n"), StandardCharsets.UTF_8);

        EventManager reloaded = manager(file);
        assertTrue(errors.isEmpty(), "no load errors: " + errors);
        assertEquals(2, reloaded.getEvents().size());
    }

    @Test
    void emptyEventsFileMeansNoEventsAndNoError() throws Exception {
        File file = dir.resolve("events.dat").toFile();
        Files.writeString(file.toPath(), "");
        EventManager manager = manager(file);
        assertTrue(manager.getEvents().isEmpty());
        assertTrue(errors.isEmpty(), "no load errors: " + errors);
        manager.add(new CalendarEvent("First event", DAY));
        assertEquals(1, manager(file).getEvents().size());
    }

    @Test
    void missingFolderIsCreatedOnFirstSave() {
        File file = dir.resolve("not-yet/created/events.dat").toFile();
        EventManager manager = manager(file);
        manager.add(new CalendarEvent("Hello", DAY));
        assertTrue(file.exists());
        assertTrue(errors.isEmpty(), "no save errors: " + errors);
    }

    @Test
    void aBusyCalendarStillSavesAndLoadsQuickly() {
        File file = dir.resolve("events.dat").toFile();
        EventManager manager = manager(file);
        List<CalendarEvent> many = new ArrayList<>();
        for (int i = 0; i < 2000; i++) {
            CalendarEvent event = new CalendarEvent("Event " + i, DAY.plusDays(i % 365));
            event.setTimes(LocalTime.of(8 + i % 10, 0), LocalTime.of(9 + i % 10, 0));
            event.setNotes("Notes for event " + i);
            many.add(event);
        }
        long start = System.nanoTime();
        manager.importEvents(many, "Import test");
        EventManager reloaded = manager(file);
        long millis = (System.nanoTime() - start) / 1_000_000;

        assertEquals(2000, reloaded.getEvents().size());
        assertTrue(millis < 5000, "saving and loading 2000 events took " + millis + " ms");
    }

    @Test
    void blankTitlesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new CalendarEvent("   ", DAY));
        assertThrows(RuntimeException.class, () -> new CalendarEvent(null, DAY));
    }
}

# Testing

This file explains how OurDay was tested, how to run the tests, and what was found.

## Summary

* **Unit tests (JUnit 5):** 65 tests, all passing (the team's 60 tests plus 5 QA tests).
* **Manual testing:** 108 test cases. The first round passed 102 of 108 (94.4%). Three of the six 
    failures (SRC-04, EVT-07, NAV-07) have been fixed and retested; the other three are still open.

## What was tested

* **Build tested:** OurDay 1.2.0 (`ourday.jar` from Nov 20, 2026)
* **Environment:** Windows 11, Java 21 (Temurin), fullscreen and windowed

## Running the unit tests

**With Maven:**

```bash
mvn test
```

| Test file | What it covers | Tests |
|---|---|---|
| CalendarEventTest | Events, repeats, multi-day events, invalid values | 13 |
| EventManagerTest | Saving, loading, undo/redo, search, damaged files | 16 |
| ReminderServiceTest | Reminder timing, snooze, all-day and multi-day reminders | 12 |
| EdgeCaseTest | Blank titles, big calendars, unusual characters, empty files | 7 |
| SettingsAndFormatsTest | Saved settings, date and time formats, view steps | 6 |
| ICalendarTest | Importing and exporting .ics files | 5 |
| InstanceLockTest | Only one OurDay window at a time | 1 |
| QaGapTest (QA) | Cases the manual tests covered but the unit tests didn't, including EVT-07 | 5 |
| **Total** | | **65** |

## Manual testing

The full test plan and results are in `qa/Manual_Testing.xlsx`. Each test has an ID (for example EVT-07),
the steps, the expected result, the actual result, and Pass/Fail.

* **Round 1 (Nov 20 - 28):** all 108 tests on the Nov 20 build. 102 passed, 6 failed.
* **Round 2 (Dec 1):** the failed tests retested after the fixes. SRC-04, EVT-07 and NAV-07 now pass.

## Bugs found

| ID | What happened | Status |
|---|---|---|
| SRC-04 | Enter didn't open a Find result unless the cursor was in the search box | Fixed |
| EVT-07 | A timed event that crossed midnight showed in the "All day" row | Fixed |
| NAV-07 | The Week button was cut off as "We..." | Fixed |
| PER-04 | In dark mode, checked boxes are hard to see and some text is hard to read on non-Gradient backgrounds | Open |
| PER-02 | Errands events blend into the Peach background in light mode | Open |
| IMP-10 | Imported calendars can't be removed as a group | Known limitation |

## Files in qa/

* **Manual_Testing.xlsx**: the manual test plan and results
* **baseline-results.txt**: the team's 60 unit tests on the Nov 20 code (60/60)
* **qa-results-before-fix.txt**: all 65 tests before the fixes (64/65, EVT-07 failed as expected)
* **qa-results-30th-changes.txt**: all 65 tests after the fixes (65/65)
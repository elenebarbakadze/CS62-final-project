import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/** 
 * Reads .ics files and converts their events into Event objects
 * @author Elene and Ellie
 */
public class CalendarParser {

    /**
     * Parses a .ics file into events 
     *
     * @param file calendar file name
     * @param ownerName the name of owner
     * @param from first day to include
     * @param to last day to include (the whole day is included)
     * @return the events found in the file
     * @throws IOException if the file cannot be read
     */
    public List<Event> parse(File file, String ownerName, LocalDate from, LocalDate to)
    throws IOException {
        // include the entire final day by ending at midnight the next day
        LocalDateTime rangeStart = from.atStartOfDay();
        LocalDateTime rangeEnd = to.plusDays(1).atStartOfDay();
        List<Event> events = new ArrayList<>();
    
        List<String> eventLines = null;

        //read the file
        for (String line : Files.readAllLines(file.toPath())) {
            if (line.startsWith("BEGIN:VEVENT")) {
                // start of the events marked by BEGIN:VEVENT
                // create empty list to start logging data
                eventLines = new ArrayList<>();
            } else if (line.startsWith("END:VEVENT")) {
                // end is marked by END:VEVENT
                // when it reaches the end, creates an Event object
                // a repeating event can be split into many events
                List<Event> built = buildEvents(eventLines, ownerName, rangeStart, rangeEnd);
                for (Event e : built) {
                    events.add(e);
                }
                //clears eventLines 
                eventLines = null;

            } else if (eventLines != null) {
                //while the event still has information, keep adding it to eventlines
                eventLines.add(line);
            }
        }
        return events;
    }

    /**
     * Builds the Events between BEGIN:VEVENT and END:VEVENT.
     * weekly and daily repeats become one Event per occurence in the date range
     * everything else in the range is one Event
     */
    private List<Event> buildEvents(List<String> lines, String owner,
                                    LocalDateTime rangeStart, LocalDateTime rangeEnd) {
        List<Event> result = new ArrayList<>();
        try {
            //parse the start time, marked by DTSTART
            String startText = getValue(lines, "DTSTART");
            //if  startText is empty, return the empty list and stop
            if (startText == null){
                return result;}
            //parse the endtime (DTEND)
            String endText = getValue(lines, "DTEND");
            //parse the title (SUMMARY)
            String title = getValue(lines, "SUMMARY");
            //parse the location (LOCATION)
            String location = getValue(lines, "LOCATION");
            
            if (title == null){
                title = "(no title)";
            }
            
            if (location == null){
                location = "";
            }
            //parse if the event is reccuring (RRULE)
            // null if not
            String recurrenceRule = getValue(lines, "RRULE");
            boolean repeating;
            if (recurrenceRule != null) {
                repeating = true;
            } else {
                repeating = false;
            }
            
            //if its only 8 values, it means its an all day event
            boolean allDay = startText.length() == 8;
            //convert start time to a time object
            LocalDateTime start = parseTime(startText);
            //convert end time to a time object
            LocalDateTime end;
            if (endText != null){
                end = parseTime(endText);}
            else if (allDay) {
                end = start.plusDays(1);
            } else {
                end = start;
            }

            Event.Type type = classify(title);

            // only weekly and daily repeats get copied
            boolean weekly = repeating && recurrenceRule.contains("FREQ=WEEKLY");
            boolean daily = repeating && recurrenceRule.contains("FREQ=DAILY");

            if (!weekly && !daily) {
                // not a weekly/daily repeat so add it once if it's inside the date range
                if (end.isAfter(rangeStart) && start.isBefore(rangeEnd)) {
                    result.add(new Event(owner, title, start, end, type, repeating, location));
                }
                return result;
            }

            // which days it happens on
            String[] dayCodes = {"MO", "TU", "WE", "TH", "FR", "SA", "SU"};
            String byDay = getRulePart(recurrenceRule, "BYDAY");
            if (daily) {
                // daily means every day
                byDay = "MO,TU,WE,TH,FR,SA,SU";
            } else if (byDay == null) {
                // weekly with no without byday means the same weekday as the first one
                byDay = dayCodes[start.getDayOfWeek().getValue() - 1];
            }

            // when the repeats stop (UNTIL)
            LocalDateTime until = rangeEnd;
            String untilText = getRulePart(recurrenceRule, "UNTIL");
            if (untilText != null) {
                until = parseTime(untilText);
            }

            // count: how many times it happens in total (-1 is no limit)
            int maxCount = -1;
            String countText = getRulePart(recurrenceRule, "COUNT");
            if (countText != null) {
                maxCount = Integer.parseInt(countText);
            }
            int count = 0;

            // go forward one day at a time from the first date
            int daysLater = 0;
            LocalDateTime copyStart = start;
            while (copyStart.isBefore(rangeEnd) && !copyStart.isAfter(until)
                   && (maxCount == -1 || count < maxCount)) {
                // the code for this day (ex: MO, monday = 1))
                String todayCode = dayCodes[copyStart.getDayOfWeek().getValue() - 1];

                if (byDay.contains(todayCode)) {
                    // this counts as one of the repeats, even if it's before the date range
                    count++;
                    LocalDateTime copyEnd = end.plusDays(daysLater);
                    // only keep copies inside the date range
                    if (copyEnd.isAfter(rangeStart)) {
                        result.add(new Event(owner, title, copyStart, copyEnd, type, true, location));
                    }
                }

                daysLater++;
                copyStart = start.plusDays(daysLater);
            }
            return result;

        } catch (Exception e) {
            //skip entries with date or time values that can't be parsed.
            return result;
        }
    }

    /**
     * Finds one part of a repeat rule.
     * Returns null if that part isn't in the rule.
     */
    private String getRulePart(String rule, String name) {
        int i = rule.indexOf(name + "=");
        if (i == -1) {
            return null;
        }
        // everything after "NAME="
        String rest = rule.substring(i + name.length() + 1);
        // stop at the next ';' if there is one
        int semicolon = rest.indexOf(';');
        if (semicolon == -1) {
            return rest;
        }
        return rest.substring(0, semicolon);
    }

    /** Finds the line starting with the given name and returns its value */
    private String getValue(List<String> lines, String name) {
        for (String line : lines) {
        
            if (line.startsWith(name + ":") || line.startsWith(name + ";")) {
                //return the value starting after ":"
                return line.substring(line.indexOf(':') + 1).trim();
            }
        }
        return null;
    }

    /** Converts .ics time text into a LocalDateTime */
    private LocalDateTime parseTime(String text) {
        // A date without a time means it's an all-day event
        if (text.length() == 8) {
            return LocalDate.parse(text, DateTimeFormatter.ofPattern("yyyyMMdd")).atStartOfDay();
        }
        DateTimeFormatter format = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss");
        if (text.endsWith("Z")) {
            // Z marks UTC
            // convert that time to the computer's local time zone
            LocalDateTime utc = LocalDateTime.parse(text.substring(0, text.length() - 1), format);
            return utc.atZone(ZoneOffset.UTC).withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
        }
        return LocalDateTime.parse(text, format);
    }

    /** Guesses whether an event is movable or fixed by looking for keywords in its title. */
    public Event.Type classify(String title) {
        //lowercase all titles
        String t = title.toLowerCase();
        // titles with these keywords are movable
        // other events default as hard commitments
        String[] soft = {"gym", "workout", "lunch", "dinner", "breakfast", "coffee", "study", "hang", "nap"};
        for (String word : soft) {
            if (t.contains(word)) return Event.Type.SOFT;
        }
        return Event.Type.HARD;
    }

    // test
    public static void main(String[] args) throws Exception {
        CalendarParser parser = new CalendarParser();
        // parse the calendar over the selected date range
        List<Event> events = parser.parse(
                new File("src/TestEllie.ics"), "Ellie",
                LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 13));

        // print each event and then the total number found
        for (Event e : events) {
            System.out.println(e.getTitle() + " | " + e.getStart() + " - " + e.getEnd()
                    + " | " + e.getType());
        }
        System.out.println(events.size() + " events found");
    } 
}

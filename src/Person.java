import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * One person in the scheduler with all of their events.
 * 
 * Events are sorted by start time, and any overlapping 
 * events are merged into one busy block. Then to check 
 * if someone is free, binary search is used to find the 
 * block right before the time that's what we're looking 
 * for, as only the block right before and the block right 
 * after could cause potential time conflicts. That way, 
 * not all the events have to be looped through to find a 
 * time conflict.
 * 
 * @author Elene and Ellie
 */
public class Person {

    // name of the person  
    private final String name;
    
    // every event from this person's calendar
    private ArrayList<Event> events;

    // busy blocks from hard events only
    private ArrayList<Event> hardBlocks;

    // busy blocks from hard and soft events
    private ArrayList<Event> allBlocks;

    // only true if no new events have been added since and block is up to date
    private boolean blocksUpdated;

    public Person(String name) {
        this.name = name;
        this.events = new ArrayList<Event>();
        this.blocksUpdated = false;
    }

    public String getName() {
        return name;
    }

    public ArrayList<Event> getEvents() {
        return events;
    }

    // adds one event
    public void addEvent(Event e) {
        events.add(e);
        //with a new event added, the blocks are out of date now so need to be updated
        blocksUpdated = false;
    }

    // adds a list of events
    public void addEvents(List<Event> newEvents) {
        for (int i = 0; i < newEvents.size(); i++) {
            addEvent(newEvents.get(i));
        }
    }

    //makes two lists of the busy blocks from the events and only runs when loaded
    private void makeBlocks() {
        ArrayList<Event> hard = new ArrayList<Event>();
        ArrayList<Event> all = new ArrayList<Event>();

        for (int i = 0; i < events.size(); i++) {
            Event e = events.get(i);

            //if an event ends before it gets started than it's not a time block
            boolean hasLength = e.getEnd().isAfter(e.getStart());
            //skips one-day all-day events like birthdays
            boolean allDay = e.getStart().getHour() == 0 && e.getStart().getMinute() == 0
                    && e.getEnd().equals(e.getStart().plusDays(1));

            if (hasLength && !allDay) {
                all.add(e);
                if (e.getType() == Event.Type.HARD) {
                    hard.add(e);
                }
            }
        }

        hardBlocks = joinOverlapping(sortByStart(hard));
        allBlocks = joinOverlapping(sortByStart(all));
        blocksUpdated = true;
    }

    // returns the right list of blocks
    private ArrayList<Event> getBlocks(boolean softIsBusy) {
        if (!blocksUpdated) {
            makeBlocks();
        }
        if (softIsBusy) {
            return allBlocks;
        }
        return hardBlocks;
    }

    // with sorted events, takes ones that overlap and merges them together 
    // (e.g. 1-2:30, 2-3 becomes 1-3)
    private ArrayList<Event> joinOverlapping(ArrayList<Event> sorted) {
        ArrayList<Event> blocks = new ArrayList<Event>();
        if (sorted.size() == 0) {
            return blocks;
        }

        //the block that's being built right now
        LocalDateTime blockStart = sorted.get(0).getStart();
        LocalDateTime blockEnd = sorted.get(0).getEnd();

        for (int i = 1; i < sorted.size(); i++) {
            Event e = sorted.get(i);
            if (e.getStart().isAfter(blockEnd)) {
                //there's a gap so save the block and start another one
                blocks.add(new Event(name, "busy", blockStart, blockEnd, Event.Type.HARD, false, ""));
                blockStart = e.getStart();
                blockEnd = e.getEnd();
            } else if (e.getEnd().isAfter(blockEnd)) {
                // make the block longer since e overlaps
                blockEnd = e.getEnd();
            }
        }
        //save the last block
        blocks.add(new Event(name, "busy", blockStart, blockEnd, Event.Type.HARD, false, ""));
        return blocks;
    }

    // uses binary search to find the index of the block right before the time in question and returns -1 if every block starts after that time
    private int findBlockBefore(ArrayList<Event> blocks, LocalDateTime time) {
        int low = 0;
        int high = blocks.size() - 1;
        int answer = -1;

        while (low <= high) {
            int middle = (low + high) / 2;
            if (blocks.get(middle).getStart().isAfter(time)) {
                //look in left hlaf
                high = middle - 1;
            } else {
                // starts at or before the time but check right for a later time
                answer = middle;
                low = middle + 1;
            }
        }
        return answer;
    }

    /**
     * checks if this person free from start to end
     *
     * @param softIsBusy true if soft events count as busy
     */
    public boolean isFree(LocalDateTime start, LocalDateTime end, boolean softIsBusy) {
        ArrayList<Event> blocks = getBlocks(softIsBusy);
        int i = findBlockBefore(blocks, start);

        // the block that starts before start time
        if (i >= 0 && blocks.get(i).getEnd().isAfter(start)) {
            return false;
        }
        // checks if the next block starts before end time
        if (i + 1 < blocks.size() && blocks.get(i + 1).getStart().isBefore(end)) {
            return false;
        }
        // the blocks don't overlap
        return true;
    }

    // true if the only conflict is a soft event
    // then marked as free if soft event can be bypassed and marked as busy if not
    public boolean hasSoftConflict(LocalDateTime start, LocalDateTime end) {
        return isFree(start, end, false) && !isFree(start, end, true);
    }

    // returns all the busy blacks that overlap in order 
    // Scheduler then uses this for group scheduling
    public ArrayList<Event> getBusyBlocks(LocalDateTime from, LocalDateTime to, boolean softIsBusy) {
        ArrayList<Event> blocks = getBlocks(softIsBusy);
        ArrayList<Event> result = new ArrayList<Event>();
        for (int i = 0; i < blocks.size(); i++) {
            Event b = blocks.get(i);
            // checks for overlaps
            if (b.getStart().isBefore(to) && b.getEnd().isAfter(from)) {
                result.add(b);
            }
        }
        return result;
    }

    // sorts events via mergesort by start time with compareTo
    //also used by Scheduler
    public static ArrayList<Event> sortByStart(ArrayList<Event> list) {
        if (list.size() <= 1) {
            return list;
        }

        int mid = list.size() / 2;
        ArrayList<Event> left = new ArrayList<Event>();
        ArrayList<Event> right = new ArrayList<Event>();
        for (int i = 0; i < mid; i++) {
            left.add(list.get(i));
        }
        for (int i = mid; i < list.size(); i++) {
            right.add(list.get(i));
        }

        //sorts each half and then merges
        return merge(sortByStart(left), sortByStart(right));
    }

    // merges both sorted lists into one sorted list
    private static ArrayList<Event> merge(ArrayList<Event> left, ArrayList<Event> right) {
        ArrayList<Event> result = new ArrayList<Event>();
        int lIndex = 0;
        int rIndex = 0;

        for (int i = 0; i < left.size() + right.size(); i++) {
            if (lIndex >= left.size()) {
                result.add(right.get(rIndex));
                rIndex++;
            } else if (rIndex >= right.size()) {
                result.add(left.get(lIndex));
                lIndex++;
            } else if (left.get(lIndex).compareTo(right.get(rIndex)) <= 0) {
                result.add(left.get(lIndex));
                lIndex++;
            } else {
                result.add(right.get(rIndex));
                rIndex++;
            }
        }
        return result;
    }
    
    public String toString() {
        return name + " (" + events.size() + " events)";
    }

    /** makes a time on Dec 1, 2026 (keeps the test short) */
private static LocalDateTime at(int hour, int minute) {
    return LocalDateTime.of(2026, 12, 1, hour, minute);
}

//testing code
public static void main(String[] args) {
    Person p = new Person("Elene");
    // lecture 1:15-2:30, office hours 2-3; gym 5-6
    p.addEvent(new Event("Elene", "Lecture", at(13, 15), at(14, 30), Event.Type.HARD, false, ""));
    p.addEvent(new Event("Elene", "Office hours", at(14, 0), at(15, 0), Event.Type.HARD, false, ""));
    p.addEvent(new Event("Elene", "Gym", at(17, 0), at(18, 0), Event.Type.SOFT, false, ""));

    System.out.println("2-3pm free? " + p.isFree(at(14, 0), at(15, 0), false) + " (if correct: false)");
    System.out.println("3-4pm free? " + p.isFree(at(15, 0), at(16, 0), false) + " (if correct: true)");
    System.out.println("5-6pm free if gym counts? " + p.isFree(at(17, 0), at(18, 0), true) + " (if correct: false)");
    System.out.println("5-6pm soft conflict? " + p.hasSoftConflict(at(17, 0), at(18, 0)) + " (if correct: true)");
}

}
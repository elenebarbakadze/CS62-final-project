import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;

/**
 * Loads everyone's calendars and looks for when everyone can meet, 
 * as well as who else is free when the user is free. Uses a HashMap 
 * to find a person by name quickly, an ArrayList to go through everyone 
 * to see who's free, and a min heap to add in every available slot 
 * and take out the best one.
 * 
 * @author Elene and Ellie
 */

public class Scheduler {

    // everyone is loaded
    private HashMap<String, Person> people;
    
    // everyone's name to loop over everyone
   
    private ArrayList<String> names;
    
    //reads the .ics files
    private CalendarParser parser;

    public Scheduler() {
        people = new HashMap<String, Person>();
        names = new ArrayList<String>();
        parser = new CalendarParser();
    }

      /**
     * Reads one person's .ics file and adds their events
     *
     * @param name the person's name
     * @param file their calendar file
     * @param from first day to load
     * @param to last day to load
     * @throws IOException if the file cannot be read
     */
    public void loadPerson(String name, File file, LocalDate from, LocalDate to)
    throws IOException {
        Person p = getOrCreatePerson(name);
        p.addEvents(parser.parse(file, name, from, to));
    }

    /**
     * Returns the person with the name or creates them if they're new
     *
     * @param name the person's name
     * @return the Person object
     */
    public Person getOrCreatePerson(String name) {
        Person p = people.get(name);
        if (p == null) {
            // first time we've seen this name so makes a new person and stores it
            p = new Person(name);
            people.put(name, p);
            names.add(name);
        }
        return p;
    }

    /**
     * Finds the best times when everyone in the group is free
     *
     * Does this by trying every start time in 30-minute increments, 
     * and for each start time, checks if every person is free for the 
     * entire hangout. If everyone says yes, then the time is noted as 
     * a suggestion in the heap.
     *
     * @param group names of the people who have to be free
     * @param from first day to search
     * @param to last day to search 
     * @param minutes duration of the hangout is
     * @param earliestHour earliest start hour
     * @param latestHour latest end hour (23 for 11pm)
     * @param softIsBusy true if soft commitments count as busy
     * @param howMany amount of suggestions to return
     * @return the best slots (sorted)
     */
    public ArrayList<TimeSlot> findGroupSlots(ArrayList<String> group, LocalDate from, LocalDate to,
                                          int minutes, int earliestHour, int latestHour,
                                          boolean softIsBusy, int howMany) {
        //names we don't have calendars for are loaded
        for (int i = 0; i < group.size(); i++) {
            if (people.get(group.get(i)) == null) {
                System.out.println("No calendar loaded for " + group.get(i) + ", skipping");
            }
        }

        ArrayList<TimeSlot> heap = new ArrayList<TimeSlot>();
        heap.add(null);

        //goes through each day in the range
        for (LocalDate day = from; !day.isAfter(to); day = day.plusDays(1)) {
            //the first start time that is tired and the latest the hangout can end
            LocalDateTime start = day.atStartOfDay().plusHours(earliestHour);
            LocalDateTime latestEnd = day.atStartOfDay().plusHours(latestHour);

            // continues trying start times so long as the hangout ends on time
            while (!start.plusMinutes(minutes).isAfter(latestEnd)) {
                LocalDateTime end = start.plusMinutes(minutes);

                if (everyoneFree(group, start, end, softIsBusy)) {
                    // everyone can make it, so rank it and add to the heap
                    TimeSlot slot = new TimeSlot(start, end);
                    slot.setScore(score(slot));
                    heapAdd(heap, slot);
                    start = end;
                } else {
                    // someone is busy; tries 30 minutes later
                    start = start.plusMinutes(30);
                }
            }
        }

  //TODO: Takes the best slots from the heap, checks if everyone in the group is 
  //free the entire time, scores the slots, checks who is free for the user, 
  //returns the best slot, and test

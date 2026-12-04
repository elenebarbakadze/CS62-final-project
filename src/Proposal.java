import java.util.ArrayList;
import java.util.HashMap;

/**
 * A class recording participants responses, and finalizing the hangout time. 
 * Suggests time slots from scheduler, asks for responses, and determines
 * the best possible time. 
 * @author Elene and Ellie
 */
public class Proposal {
    
    private String title;
    
    public enum Response {
        YES,
        MAYBE,
        NO,
        NO_RESPONSE
    }
    //people 
    private ArrayList<String> participants;

    //possible meeting times
    private ArrayList<TimeSlot> slots;

    //each person's responses to the slots
    private HashMap<String, ArrayList<Response>> responses;

    // whether the proposal is still accepting responses
    private boolean open;

    // the final selected meeting time
    private TimeSlot finalSlot;

    
    public Proposal(String title, ArrayList<String> participants, ArrayList<TimeSlot> slots) {

        this.title = title;
        this.participants = new ArrayList<String>(participants);
        this.slots = new ArrayList<TimeSlot>(slots);

        this.responses =
            new HashMap<String, ArrayList<Response>>();

        this.open = true;
        this.finalSlot = null;

        //initialize everyone's responses
        for (String person : participants) {
            ArrayList<Response> personResponses =
                new ArrayList<Response>();

            //initially NO_RESPONSE for everyone
            for (int i = 0; i < slots.size(); i++) {
                personResponses.add(Response.NO_RESPONSE);
            }

            responses.put(person, personResponses);
        }
    }

    /**
     * Adds response to the Hashmap
     * @param person the name of the person
     * @param slotIndex the timeslot index in Scheduler output
     * @param respone their response (YES/NO/MAYBE/NO_RESPOSE)
     */
    public void submitResponse(String person, int slotIndex, Response response) {

        if (!open) {
            return;
        }
        if (response == null) {
            return;
        }
        if (!responses.containsKey(person)) {
            return;
        }

        if (slotIndex < 0 || slotIndex >= slots.size()) {
            return;
        }

        responses.get(person).set(slotIndex, response);
    }
    
    /**
     * Retrieves all responses by a person
     */
    public ArrayList<Response> getResponses(String person) {
        return responses.get(person);
    }

    /**
     * Checks if the person has responded to every avaiable time slot
     */
    public boolean hasResponded(String person) {
        ArrayList<Response> personResponses = responses.get(person);

        if (personResponses == null) {
            return false;
        }

        for (Response r : personResponses) {
            if (r == Response.NO_RESPONSE) {
                return false;
            }
        }

        return true;
    }

    /**
     * Assigns scores to responses to calculate priority
     * Yes is 2 points
     * Maybe is 1 point
     * No is 0 points
     * @param slotIndex the time slot
     */
    private int getSlotScore(int slotIndex) {
        int total = 0;

        for (String person : participants) {
            Response r = responses.get(person).get(slotIndex);

            if (r == Response.YES) {
                total += 2;
            } else if (r == Response.MAYBE) {
                total += 1;
            }
        }

        return total;
    }

    /**
     * Gets the time slot with the best response score
     */
    public TimeSlot getBestSlot() {
        if (slots.size() == 0) {
            return null;
        }

        int bestIndex = 0;
        int bestScore = getSlotScore(0);

        for (int i = 1; i < slots.size(); i++) {
            int currentScore = getSlotScore(i);

            if (currentScore > bestScore) {
                bestScore = currentScore;
                bestIndex = i;
            }
        }

        return slots.get(bestIndex);
    }

    /**
     * Finalizes proposal, suggests best time based on responses
     */
    public void finalizeProposal() {
        if (!open) {
            return;
        }

        finalSlot = getBestSlot();
        //stops taking in responses
        open = false;
    }

    /**
     * Check if the responses are still allowed
     */
    public boolean isOpen() {
        return open;
    }

    /**
     * Retrieves the proposed time
     */
    public TimeSlot getFinalSlot() {
        return finalSlot;
    }

    /**
     * Retrieves all avaiable times
     */
    public ArrayList<TimeSlot> getSlots() {
        return new ArrayList<TimeSlot>(slots);
    }

    /**
     * Retrieves all participants
     */
    public ArrayList<String> getParticipants() {
        return new ArrayList<String>(participants);
    }

    /**
     * checks if every person has responded
     */
    public boolean allResponded() {
        for (String person : participants) {
            if (!hasResponded(person)) {
                return false;
            }
        }

        return true;
    }
}

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Scanner;
import java.io.File;
import java.io.IOException;

/**
 * Runs the meeting scheduling application.
 * Creates a Scheduler, defines the meeting participants, and 
 * prompts the user to enter their scheduling preferences, including
 * the date range, meeting duration, and preferred meeting hours.
 * Uses the scheduling preferences to generate possible meeting times 
 * and creates a Proposal to manage participant responses. 
*/
public class Main {

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        // Create scheduler
        Scheduler scheduler = new Scheduler();

        // Define participants
        ArrayList<String> participants = new ArrayList<String>();
        
        System.out.println("How many participants?");
        int numberOfParticipants = Integer.parseInt(scanner.nextLine());

        //Record all participant names
        for (int i = 0; i < numberOfParticipants; i++) {
            System.out.println("Enter participant name:");
            String name = scanner.nextLine();
            participants.add(name);
        }


        // Ask for scheduling preferences
        System.out.println("Enter the start date (YYYY-MM-DD):");
        LocalDate from = LocalDate.parse(scanner.nextLine());

        System.out.println("Enter the end date (YYYY-MM-DD):");
        LocalDate to = LocalDate.parse(scanner.nextLine());

        System.out.println("How long should the meeting be (minutes)?");
        int minutes = Integer.parseInt(scanner.nextLine());

        System.out.println("Earliest meeting hour (0-23):");
        int earliestHour = Integer.parseInt(scanner.nextLine());

        System.out.println("Latest meeting hour (0-23):");
        int latestHour = Integer.parseInt(scanner.nextLine());

        System.out.println("Should soft calendar events count as busy? (true/false)");
        boolean softIsBusy = Boolean.parseBoolean(scanner.nextLine());

        System.out.println("How many meeting suggestions would you like?");
        int howMany = Integer.parseInt(scanner.nextLine());

        // load each person's calendar files and one person can have several calendars (like school + personal)
        for (String person : participants) {
            System.out.println("How many calendar files for " + person + "?");
            int numFiles = Integer.parseInt(scanner.nextLine());

            for (int f = 0; f < numFiles; f++) {
                System.out.println("Enter calendar file " + (f + 1) + " for " + person + ":");
                String filename = scanner.nextLine();
                try {
                    scheduler.loadPerson(person, new File(filename), from, to);
                } catch (IOException e) {
                    System.out.println("Could not load " + filename);
                }
            }
        }
       
        // Generate possible meeting times
        ArrayList<TimeSlot> slots = scheduler.findGroupSlots(
           participants,
            from,
            to,
            minutes,
            earliestHour,
            latestHour,
            softIsBusy,
            howMany
        );

        //if no time works for everyone
        if (slots.size() == 0) {
            System.out.println("No times work for everyone. Try a longer date range, "
                    + "a shorter meeting, or a wider range of hours.");
            scanner.close();
            return;
        }

        // Create proposal
        Proposal proposal =
            new Proposal("Group Meeting", participants, slots);

        // Collect responses
        for (String person : participants) {

            System.out.println("\n" + person + ", enter your responses:");

            for (int i = 0; i < slots.size(); i++) {

                System.out.println("Slot " + i + ": " + slots.get(i));
                System.out.println("1. Yes");
                System.out.println("2. Maybe");
                System.out.println("3. No");

                int choice = scanner.nextInt();

                Proposal.Response response;

                if (choice == 1) {
                    response = Proposal.Response.YES;
                } else if (choice == 2) {
                    response = Proposal.Response.MAYBE;
                } else {
                    response = Proposal.Response.NO;
                }

                proposal.submitResponse(person, i, response);
            }
        }

        // Display results
        System.out.println("\nBest meeting time:");
        System.out.println(proposal.getBestSlot());

        // Finalize
        proposal.finalizeProposal();

        System.out.println("\nFinal meeting time:");
        System.out.println(proposal.getFinalSlot());

        scanner.close();
    }
}

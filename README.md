# Calendar Meeting Scheduler

A command-line Java program that reads participants' `.ics` calendars, finds meeting times that work for a group, and checks who is free during a specific time window.

## Features
- Find an overlapping free time for multiple people to hang out
    - Load each persons' calendar
    - Ask for time-frame, meeting length
    - Return meeting times
    - Collect each participants response
    - Finalize one best fit timeslot based on responses. 

- Find another person who is free at a given time
    - Load each persons' calendar
    - The program lists the other participants who are free for the whole window.


## Project structure

- `src/Main.java` — command-line interface and user prompts.
    - For scheduling a meeting returns:
        "Final meeting time:" + timeslot;
    - For whoIsFree returns:
        "People available from:" start to end;
- `src/Scheduler.java`— coordinates calendar data and availability checks.
    - findGroupSlots checks possible meeting times and advances 30 minutes when the current time slot is busy.
    - Scores slots to favor evenings and weekends, then uses a binary min-heap to return the highest-ranked suggestions first.
    - whoIsFree checks other loaded participants for one specific start and end time.

- `src/CalendarParser.java` — reads .ics files and turns calendar entries into Event objects.
    - Expands daily and weekly recurring events within the requested date range.
    - Classifies events as soft based on keywords like 'dinner', 'nap', 'lunch', in their titles. Soft commitments can be moved. Every other event is an unmovable hard commitments. 
    
- `src/Person.java` — stores one person's events and checks whether they’re free for a time window.
    - Sorts and merges overlapping busy events, then uses binary search to check for conflicts efficiently.
    - Keeps separate busy blocks for hard events and for all events, so soft commitments can be included or ignored.

- `src/Event.java` — represents one calendar event, including its owner, title, start and end times, type, recurrence flag, and location.

- `src/TimeSlot.java` — represents a suggested meeting time and its scheduling score.
    - Compares slots by score, using earlier start times to break ties.
    - Formats slots for display, such as Mon, Nov 9 at 7:00 PM to Mon, Nov 9 at 8:00 PM.

- `src/Proposal.java` — stores participant responses for each suggested slot and selects the final slot.
    - A yes response is worth 2 points, a maybe is worth 1 point, and a no is worth 0 points.
    - The slot with the highest response score is selected; ties keep the earliest slot in the suggestion list.

Each class includes additional methods to improve functionality

- `test/` — contains sample .ics calendar files for trying the program.
    - 2 for Alex - personal and classes
    - 1 for John
    - 1 for Sam

All dates are in November 2026. Recurring events are grouped by weekday.

### `john.ics`

| Event | Date(s) | Starts | Ends |
|---|---|---:|---:|
| Class | Mon, Wed, Fri (Nov 9, 11, 13) | 11:00 AM | 11:50 AM |
| Class | Tue, Thu (Nov 10, 12) | 9:35 AM | 10:50 AM |
| Team meeting | Mon, Nov 9 | 6:00 PM | 7:00 PM |
| Coffee chat | Fri, Nov 13 | 4:00 PM | 5:00 PM |
| Club event | Thu, Nov 12 | 7:00 PM | 9:00 PM |
| Work shift | Sat, Nov 14 | 10:00 AM | 2:00 PM |
| Gym | Sat, Nov 14 | 6:00 PM | 7:00 PM |
| Problem set due | Wed, Nov 11 (all day) | — | — |

### `sam.ics`

| Event | Date(s) | Starts | Ends |
|---|---|---:|---:|
| Class | Mon, Wed (Nov 9, 11) | 9:00 AM | 10:15 AM |
| Class | Tue, Thu (Nov 10, 12) | 11:00 AM | 12:15 PM |
| Lunch | Weekdays (Nov 9–13) | 12:00 PM | 1:00 PM |
| Practice | Tue, Thu (Nov 10, 12) | 4:00 PM | 6:00 PM |
| Dinner with family | Sat, Nov 14 | 5:00 PM | 7:00 PM |
| Study group | Sun, Nov 15 | 1:00 PM | 4:00 PM |

### `alex-classes.ics`

| Event | Date(s) | Starts | Ends |
|---|---|---:|---:|
| Class | Mon, Wed, Fri (Nov 9, 11, 13) | 10:00 AM | 10:50 AM |
| Class | Tue, Thu (Nov 10, 12) | 1:15 PM | 2:30 PM |
| Lab | Wed, Nov 11 | 2:45 PM | 5:45 PM |
| Paper due | Fri, Nov 13 (all day) | — | — |

### `alex-personal.ics`

| Event | Date(s) | Starts | Ends |
|---|---|---:|---:|
| Work shift | Sun, Nov 15 | 4:00 PM | 8:00 PM |
| Gym | Tue, Thu (Nov 10, 12) | 7:00 AM | 8:00 AM |
| Club meeting | Wed, Nov 11 | 7:00 PM | 8:00 PM |
| Dentist | Thu, Nov 12 | 3:00 PM | 4:00 PM |


## Example runs

What would you like to do?
1. Find a group meeting time
2. Check who is free

## Find a group meeting time
- Choice: 1
- Participants: John, Sam, Alex
- Calendars: test/john.ics, test/sam.ics,
           test/alex-classes.ics, test/alex-personal.ics
- Time frame: 2026-11-09 - 2026-11-14
- Suggestions requested: 3
- Ask for input on how they like the suggested time (Yes, Maybe, No) from each user

Final meeting time:
Sat, Nov 14 at 5:45 PM to Sat, Nov 14 at 6:30 PM


## Check who is free
- Choice: 2
- Participants: Sam, John
- Person asking: John
- Date and time: 2026-11-10, 12:15–13:15
- Calendars: test/sam.ics, test/john.ics
- Count soft events as busy? false

People available from Nov 10, 2026 12:15 PM to Nov 10, 2026 1:15 PM:
Sam


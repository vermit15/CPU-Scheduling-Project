import java.util.ArrayList;
import java.util.Comparator;

/**
 * Non-preemptive Priority CPU scheduling.
 * A smaller priority value represents a higher priority.
 */
public class Priority {

    /** One continuous CPU execution interval for the Gantt chart. */
    public static class Segment {
        public final String id;
        public final int start;
        public final int end;

        public Segment(String id, int start, int end) {
            this.id = id;
            this.start = start;
            this.end = end;
        }
    }

    private final ArrayList<Segment> segments = new ArrayList<>();

    /**
     * Runs non-preemptive priority scheduling and updates the supplied
     * Process objects with CT, TAT, WT, and RT values.
     *
     * @param processes processes to schedule; their original order breaks
     *                  ties when arrival time and priority are equal
     */
    public void run(ArrayList<Process> processes) {
        if (processes == null) {
            throw new IllegalArgumentException("Process list cannot be null.");
        }
        if (processes.isEmpty()) {
            segments.clear();
            return;
        }

        segments.clear();

        // Preserve the original input order as the final tie-breaker.
        final class Entry {
            final Process process;
            final int inputOrder;
            Entry(Process process, int inputOrder) {
                this.process = process;
                this.inputOrder = inputOrder;
            }
        }

        ArrayList<Entry> pending = new ArrayList<>();
        for (int i = 0; i < processes.size(); i++) {
            Process p = processes.get(i);
            if (p == null) {
                throw new IllegalArgumentException("Process list cannot contain null entries.");
            }
            if (p.arrival < 0 || p.burst <= 0 || p.priority < 0) {
                throw new IllegalArgumentException(
                    "Arrival and priority must be non-negative; burst must be positive."
                );
            }
            pending.add(new Entry(p, i));

            // Reset calculated fields in case the same objects are run again.
            p.completion = 0;
            p.turnaround = 0;
            p.waiting = 0;
            p.response = 0;
            p.firstStart = -1;
            p.remaining = p.burst;
        }

        int currentTime = 0;
        int completed = 0;

        while (completed < pending.size()) {
            final int timeNow = currentTime;
            Entry selected = pending.stream()
                .filter(entry -> entry.process.completion == 0
                    && entry.process.arrival <= timeNow)
                .min(Comparator
                    .comparingInt((Entry entry) -> entry.process.priority)
                    .thenComparingInt(entry -> entry.process.arrival)
                    .thenComparingInt(entry -> entry.inputOrder))
                .orElse(null);

            // No process has arrived: move the clock to the next arrival.
            if (selected == null) {
                int nextArrival = Integer.MAX_VALUE;
                for (Entry entry : pending) {
                    if (entry.process.completion == 0) {
                        nextArrival = Math.min(nextArrival, entry.process.arrival);
                    }
                }
                if (nextArrival > currentTime) {
                    segments.add(new Segment("Idle", currentTime, nextArrival));
                    currentTime = nextArrival;
                }
                continue;
            }

            Process p = selected.process;
            int startTime = currentTime;
            p.firstStart = startTime;
            currentTime += p.burst;
            p.calculate(currentTime);
            p.remaining = 0;

            segments.add(new Segment(p.id, startTime, currentTime));
            completed++;
        }
    }

    /** Returns a copy so callers cannot modify the scheduler's internal list. */
    public ArrayList<Segment> getSegments() {
        return new ArrayList<>(segments);
    }
}

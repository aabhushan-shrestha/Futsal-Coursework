package futsal.util;

import futsal.model.Booking;

import java.time.LocalDate;
import java.util.ArrayList;

// The data-structure algorithms for searching and sorting bookings.
// They are written out by hand on purpose (no Collections.sort or
// Collections.binarySearch), so they can be explained in the viva.
public final class Algorithms {

    // What to sort or search by.
    public enum SortField { PRICE, DATE, NAME }

    private Algorithms() {
        // utility class, no objects
    }

    // --- Merge sort --------------------------------------------------------
    // Classic merge sort: split the list in half, sort each half, then merge
    // the two sorted halves back together. Runs in about n log n time.
    public static void mergeSort(ArrayList<Booking> list, SortField field, boolean highestFirst) {
        if (list.size() < 2) {
            return; // 0 or 1 items are already sorted
        }
        int middle = list.size() / 2;

        ArrayList<Booking> left = new ArrayList<>(list.subList(0, middle));
        ArrayList<Booking> right = new ArrayList<>(list.subList(middle, list.size()));

        mergeSort(left, field, highestFirst);
        mergeSort(right, field, highestFirst);

        merge(list, left, right, field, highestFirst);
    }

    // Merges two already-sorted lists back into "list" in the right order.
    private static void merge(ArrayList<Booking> list, ArrayList<Booking> left,
                              ArrayList<Booking> right, SortField field, boolean highestFirst) {
        int i = 0; // index into left
        int j = 0; // index into right
        int k = 0; // index into the result

        while (i < left.size() && j < right.size()) {
            int order = compare(left.get(i), right.get(j), field);
            if (highestFirst) {
                order = -order; // flip so bigger values come first
            }
            if (order <= 0) {
                list.set(k++, left.get(i++));
            } else {
                list.set(k++, right.get(j++));
            }
        }
        while (i < left.size()) {
            list.set(k++, left.get(i++));
        }
        while (j < right.size()) {
            list.set(k++, right.get(j++));
        }
    }

    // Compares two bookings by the chosen field, smallest first.
    // Returns a negative number if a is before b, 0 if equal, positive if after.
    private static int compare(Booking a, Booking b, SortField field) {
        if (field == SortField.PRICE) {
            return Integer.compare(a.getPrice(), b.getPrice());
        }
        if (field == SortField.NAME) {
            return a.getCustomer().getName().compareToIgnoreCase(b.getCustomer().getName());
        }
        // DATE: compare the day first, then the start time to break ties
        int byDate = a.getDate().compareTo(b.getDate());
        if (byDate != 0) {
            return byDate;
        }
        return a.getStartTime().compareTo(b.getStartTime());
    }

    // --- Linear search -----------------------------------------------------
    // Walks the whole list and keeps every booking whose customer name
    // contains the typed text (ignoring upper and lower case). Good for
    // partial matches like "maharjan".
    public static ArrayList<Booking> linearSearchByName(ArrayList<Booking> list, String text) {
        ArrayList<Booking> found = new ArrayList<>();
        String needle = text.toLowerCase();
        for (Booking b : list) {
            if (b.getCustomer().getName().toLowerCase().contains(needle)) {
                found.add(b);
            }
        }
        return found;
    }

    // --- Binary search -----------------------------------------------------
    // Binary search needs a sorted list. It jumps to the middle, then keeps
    // halving the part it still needs to look at, so it is faster than a
    // linear search for an exact match. After it finds one match it looks at
    // the neighbours as well, so every equal record is returned.

    // The list must already be sorted by NAME (ascending) before calling this.
    public static ArrayList<Booking> binarySearchByName(ArrayList<Booking> sortedByName, String name) {
        ArrayList<Booking> found = new ArrayList<>();
        int low = 0;
        int high = sortedByName.size() - 1;
        int hit = -1;

        while (low <= high) {
            int mid = (low + high) / 2;
            int cmp = sortedByName.get(mid).getCustomer().getName().compareToIgnoreCase(name);
            if (cmp == 0) {
                hit = mid;
                break;
            } else if (cmp < 0) {
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }
        if (hit == -1) {
            return found; // no exact match
        }
        collectEqualNames(sortedByName, hit, name, found);
        return found;
    }

    // The list must already be sorted by DATE (ascending) before calling this.
    public static ArrayList<Booking> binarySearchByDate(ArrayList<Booking> sortedByDate, LocalDate date) {
        ArrayList<Booking> found = new ArrayList<>();
        int low = 0;
        int high = sortedByDate.size() - 1;
        int hit = -1;

        while (low <= high) {
            int mid = (low + high) / 2;
            int cmp = sortedByDate.get(mid).getDate().compareTo(date);
            if (cmp == 0) {
                hit = mid;
                break;
            } else if (cmp < 0) {
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }
        if (hit == -1) {
            return found;
        }
        // walk outwards from the hit to gather every booking on that date
        int i = hit;
        while (i >= 0 && sortedByDate.get(i).getDate().isEqual(date)) {
            found.add(0, sortedByDate.get(i));
            i--;
        }
        i = hit + 1;
        while (i < sortedByDate.size() && sortedByDate.get(i).getDate().isEqual(date)) {
            found.add(sortedByDate.get(i));
            i++;
        }
        return found;
    }

    // Gathers every neighbour with the same name as the one found.
    private static void collectEqualNames(ArrayList<Booking> list, int hit, String name,
                                          ArrayList<Booking> found) {
        int i = hit;
        while (i >= 0 && list.get(i).getCustomer().getName().equalsIgnoreCase(name)) {
            found.add(0, list.get(i));
            i--;
        }
        i = hit + 1;
        while (i < list.size() && list.get(i).getCustomer().getName().equalsIgnoreCase(name)) {
            found.add(list.get(i));
            i++;
        }
    }
}

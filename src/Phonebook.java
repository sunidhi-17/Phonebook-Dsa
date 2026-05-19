import java.util.*;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Phonebook using:
 * - HashMap for O(1) lookup by ID, name, phone
 * - Merge Sort for alphabetical ordering
 * - Binary Search for sorted insertion / exact lookup
 */
public class Phonebook {
    static class Contact {
        String id;
        String name;
        String phone;
        String email;

        Contact(String id, String name, String phone, String email) {
            this.id = id;
            this.name = name.trim();
            this.phone = phone.trim();
            this.email = email != null ? email.trim() : "";
        }
    }

    // Primary storage
    private final Map<String, Contact> byId = new HashMap<>();
    // Indexes
    private final Map<String, Set<String>> nameIndex = new HashMap<>();   // name.lower -> Set<id>
    private final Map<String, String> phoneIndex = new HashMap<>();       // phone -> id
    // Sorted reference list (always sorted by name asc)
    private final List<Contact> sortedContacts = new ArrayList<>();

    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    // ─── ID generator ─────────────────────────────────
    private String generateId() {
        return Long.toString(System.currentTimeMillis(), 36) +
               Integer.toString((int)(Math.random() * 0xffffff), 36);
    }

    // ─── MERGE SORT (for bulk sorting) ────────────────
    private List<Contact> mergeSort(List<Contact> list) {
        if (list.size() <= 1) return list;
        int mid = list.size() / 2;
        List<Contact> left = mergeSort(new ArrayList<>(list.subList(0, mid)));
        List<Contact> right = mergeSort(new ArrayList<>(list.subList(mid, list.size())));
        return merge(left, right);
    }

    private List<Contact> merge(List<Contact> left, List<Contact> right) {
        List<Contact> result = new ArrayList<>();
        int i = 0, j = 0;
        while (i < left.size() && j < right.size()) {
            if (left.get(i).name.compareToIgnoreCase(right.get(j).name) <= 0) {
                result.add(left.get(i++));
            } else {
                result.add(right.get(j++));
            }
        }
        while (i < left.size()) result.add(left.get(i++));
        while (j < right.size()) result.add(right.get(j++));
        return result;
    }

    // ─── BINARY SEARCH insertion index ────────────────
    private int binarySearchInsertIndex(String name) {
        int low = 0, high = sortedContacts.size();
        while (low < high) {
            int mid = (low + high) / 2;
            if (sortedContacts.get(mid).name.compareToIgnoreCase(name) < 0) {
                low = mid + 1;
            } else {
                high = mid;
            }
        }
        return low;
    }

    // ─── ADD ─────────────────────────────────────────
    public Contact addContact(String name, String phone, String email) {
        lock.writeLock().lock();
        try {
            String id = generateId();
            Contact c = new Contact(id, name, phone, email);
            byId.put(id, c);

            String nameKey = c.name.toLowerCase();
            nameIndex.computeIfAbsent(nameKey, k -> new HashSet<>()).add(id);
            phoneIndex.put(c.phone, id);

            // Insert keeping sorted order using binary search
            int pos = binarySearchInsertIndex(c.name);
            sortedContacts.add(pos, c);
            return c;
        } finally {
            lock.writeLock().unlock();
        }
    }

    // ─── UPDATE ──────────────────────────────────────
    public Contact updateContact(String id, String name, String phone, String email) {
        lock.writeLock().lock();
        try {
            Contact c = byId.get(id);
            if (c == null) return null;

            // Remove old indexes
            nameIndex.getOrDefault(c.name.toLowerCase(), Collections.emptySet()).remove(id);
            phoneIndex.remove(c.phone);
            sortedContacts.remove(c);

            // Update fields
            c.name = name.trim();
            c.phone = phone.trim();
            c.email = (email != null) ? email.trim() : "";

            // Re-index
            String newNameKey = c.name.toLowerCase();
            nameIndex.computeIfAbsent(newNameKey, k -> new HashSet<>()).add(id);
            phoneIndex.put(c.phone, id);

            // Re-insert sorted
            int pos = binarySearchInsertIndex(c.name);
            sortedContacts.add(pos, c);
            return c;
        } finally {
            lock.writeLock().unlock();
        }
    }

    // ─── DELETE ─────────────────────────────────────
    public boolean deleteContact(String id) {
        lock.writeLock().lock();
        try {
            Contact c = byId.remove(id);
            if (c == null) return false;
            nameIndex.getOrDefault(c.name.toLowerCase(), Collections.emptySet()).remove(id);
            phoneIndex.remove(c.phone);
            sortedContacts.remove(c);
            return true;
        } finally {
            lock.writeLock().unlock();
        }
    }

    // ─── SEARCH / RETRIEVE ──────────────────────────
    public List<Contact> getAllSorted(String sortOrder) {
        lock.readLock().lock();
        try {
            List<Contact> list = new ArrayList<>(sortedContacts);
            if ("desc".equalsIgnoreCase(sortOrder)) {
                Collections.reverse(list);
            }
            return list;
        } finally {
            lock.readLock().unlock();
        }
    }

    public Contact findById(String id) {
        lock.readLock().lock();
        try {
            return byId.get(id);
        } finally {
            lock.readLock().unlock();
        }
    }

    public Contact findByPhone(String phone) {
        lock.readLock().lock();
        try {
            String id = phoneIndex.get(phone);
            return id != null ? byId.get(id) : null;
        } finally {
            lock.readLock().unlock();
        }
    }

    public Contact findByNameExact(String name) {
        lock.readLock().lock();
        try {
            Set<String> ids = nameIndex.get(name.toLowerCase());
            if (ids != null && !ids.isEmpty()) {
                return byId.get(ids.iterator().next());
            }
            return null;
        } finally {
            lock.readLock().unlock();
        }
    }

    // Prefix search – linear scan on sorted list with early break
    public List<Contact> searchByPrefix(String prefix) {
        lock.readLock().lock();
        try {
            List<Contact> result = new ArrayList<>();
            String lower = prefix.toLowerCase();
            boolean started = false;
            for (Contact c : sortedContacts) {
                if (c.name.toLowerCase().startsWith(lower)) {
                    result.add(c);
                    started = true;
                } else if (started) {
                    break;  // no more matches possible because list is sorted
                }
            }
            return result;
        } finally {
            lock.readLock().unlock();
        }
    }

    // ─── BULK LOAD (for initial data) ───────────────
    public void rebuildFromList(List<Contact> contacts) {
        lock.writeLock().lock();
        try {
            byId.clear();
            nameIndex.clear();
            phoneIndex.clear();
            sortedContacts.clear();

            for (Contact c : contacts) {
                byId.put(c.id, c);
                nameIndex.computeIfAbsent(c.name.toLowerCase(), k -> new HashSet<>()).add(c.id);
                phoneIndex.put(c.phone, c.id);
            }
            // Sort using merge sort
            sortedContacts.addAll(mergeSort(new ArrayList<>(byId.values())));
        } finally {
            lock.writeLock().unlock();
        }
    }
}

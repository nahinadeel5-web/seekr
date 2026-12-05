
package com.seekr.index;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class InvertedIndex {

    private final Map<String, IndexEntry> index;

    public InvertedIndex() {
        this.index = new HashMap<>();
    }

    public void addTerm(
            String term,
            int documentId,
            int termFrequency
    ) {

        IndexEntry entry = index.computeIfAbsent(
                term,
                IndexEntry::new
        );

        entry.addPosting(
                new Posting(documentId, termFrequency)
        );
    }

    public void removeDocument(int documentId) {

        Iterator<Map.Entry<String, IndexEntry>> iterator =
                index.entrySet().iterator();

        while (iterator.hasNext()) {

            Map.Entry<String, IndexEntry> entry =
                    iterator.next();

            IndexEntry indexEntry = entry.getValue();

            indexEntry.removePosting(documentId);

            // Remove terms that no longer have any documents.
            if (indexEntry.isEmpty()) {
                iterator.remove();
            }
        }
    }

    public IndexEntry getEntry(String term) {
        return index.get(term);
    }

    public List<Posting> search(String term) {

        IndexEntry entry = index.get(term);

        if (entry == null) {
            return List.of();
        }

        return entry.getPostings();
    }

    public boolean containsTerm(String term) {
        return index.containsKey(term);
    }

    public int getUniqueTermCount() {
        return index.size();
    }

    public Map<String, IndexEntry> getAllEntries() {
        return Map.copyOf(index);
    }
}

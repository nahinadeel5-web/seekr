
package com.seekr.index;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class IndexEntry {

    private final String term;
    private final Map<Integer, Posting> postings;

    public IndexEntry(String term) {
        this.term = term;
        this.postings = new HashMap<>();
    }

    public String getTerm() {
        return term;
    }

    public void addPosting(Posting posting) {

        postings.put(
                posting.getDocumentId(),
                posting
        );
    }

    public void removePosting(int documentId) {
        postings.remove(documentId);
    }

    public List<Posting> getPostings() {
        return List.copyOf(postings.values());
    }

    public int getDocumentFrequency() {
        return postings.size();
    }

    public boolean isEmpty() {
        return postings.isEmpty();
    }
}

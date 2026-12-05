
package com.seekr.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DocumentRepository {

    private final List<Document> documents = new ArrayList<>();

    public synchronized void addDocument(Document document) {

        documents.removeIf(existing ->
                existing.getId() == document.getId()
                        || existing.getUrl().equals(document.getUrl())
        );

        documents.add(document);
    }

    public synchronized Optional<Document> findById(int id) {

        return documents.stream()
                .filter(document -> document.getId() == id)
                .findFirst();
    }

    public synchronized Optional<Document> findByUrl(String url) {

        return documents.stream()
                .filter(document -> document.getUrl().equals(url))
                .findFirst();
    }

    public synchronized List<Document> findAll() {
        return List.copyOf(documents);
    }

    public synchronized int count() {
        return documents.size();
    }
}

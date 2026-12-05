
package com.seekr.search;

import com.seekr.index.InvertedIndex;
import com.seekr.index.Posting;
import com.seekr.model.Document;
import com.seekr.model.DocumentRepository;
import com.seekr.parser.ProcessedDocument;
import com.seekr.parser.TextProcessor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class KeywordSearchService {

    private static final double TITLE_BOOST = 2.0;
    private static final int SNIPPET_LENGTH = 180;
    private static final int CONTEXT_BEFORE_MATCH = 60;

    private final InvertedIndex invertedIndex;
    private final DocumentRepository repository;
    private final TextProcessor textProcessor;

    private final TfIdfScorer tfIdfScorer;
    private final BM25Scorer bm25Scorer;

    private final Map<Integer, Map<String, Integer>>
            titleTermFrequencies;

    private RankingStrategy rankingStrategy;

    public KeywordSearchService(
            InvertedIndex invertedIndex,
            DocumentRepository repository,
            List<ProcessedDocument> processedDocuments
    ) {

        this.invertedIndex = invertedIndex;
        this.repository = repository;
        this.textProcessor = new TextProcessor();

        this.tfIdfScorer = new TfIdfScorer(
                invertedIndex,
                repository.count()
        );

        this.bm25Scorer = new BM25Scorer(
                invertedIndex,
                processedDocuments
        );

        this.titleTermFrequencies = new HashMap<>();

        for (ProcessedDocument document : processedDocuments) {

            titleTermFrequencies.put(
                    document.getDocumentId(),
                    document.getTitleTermFrequencies()
            );
        }

        this.rankingStrategy = RankingStrategy.BM25;
    }

    public void setRankingStrategy(RankingStrategy strategy) {

        if (strategy == null) {
            throw new IllegalArgumentException(
                    "Ranking strategy cannot be null."
            );
        }

        this.rankingStrategy = strategy;
    }

    public RankingStrategy getRankingStrategy() {
        return rankingStrategy;
    }

    public List<SearchResult> search(String query) {

        if (query == null || query.isBlank()) {
            return List.of();
        }

        List<String> processedTerms = textProcessor.process(query);

        if (processedTerms.isEmpty()) {
            return List.of();
        }

        Set<String> uniqueTerms = new LinkedHashSet<>(
                processedTerms
        );

        Map<Integer, Double> documentScores = new HashMap<>();

        for (String term : uniqueTerms) {

            List<Posting> postings = invertedIndex.search(term);

            for (Posting posting : postings) {

                int documentId = posting.getDocumentId();

                double score;

                if (rankingStrategy == RankingStrategy.TF_IDF) {

                    score = tfIdfScorer.calculateScore(
                            term,
                            posting.getTermFrequency()
                    );

                } else {

                    score = bm25Scorer.calculateScore(
                            term,
                            posting.getTermFrequency(),
                            documentId
                    );
                }

                int titleFrequency = titleTermFrequencies
                        .getOrDefault(documentId, Map.of())
                        .getOrDefault(term, 0);

                double titleBoost = TITLE_BOOST
                        * titleFrequency
                        * (rankingStrategy == RankingStrategy.TF_IDF
                        ? tfIdfScorer.calculateIdf(term)
                        : bm25Scorer.calculateIdf(term));

                score += titleBoost;

                documentScores.merge(
                        documentId,
                        score,
                        Double::sum
                );
            }
        }

        List<SearchResult> results = new ArrayList<>();

        for (Map.Entry<Integer, Double> entry
                : documentScores.entrySet()) {

            Document document = repository.findById(
                    entry.getKey()
            ).orElse(null);

            if (document == null) {
                continue;
            }

            SearchResult result = new SearchResult(
                    document.getId(),
                    document.getTitle(),
                    document.getUrl(),
                    entry.getValue(),
                    createSnippet(document.getContent(), uniqueTerms)
            );

            results.add(result);
        }

        results.sort(
                (first, second) -> {

                    int scoreComparison = Double.compare(
                            second.getScore(),
                            first.getScore()
                    );

                    if (scoreComparison != 0) {
                        return scoreComparison;
                    }

                    return Integer.compare(
                            first.getDocumentId(),
                            second.getDocumentId()
                    );
                }
        );

        return results;
    }

    private String createSnippet(
            String content,
            Set<String> queryTerms
    ) {

        if (content == null || content.isBlank()) {
            return "";
        }

        String cleanContent = content
                .replaceAll("\\s+", " ")
                .trim();

        if (cleanContent.length() <= SNIPPET_LENGTH) {
            return cleanContent;
        }

        Set<Integer> candidateStarts = new LinkedHashSet<>();

        candidateStarts.add(0);

        // Consider sentence beginnings as possible passages.
        for (int i = 0; i < cleanContent.length() - 1; i++) {

            char character = cleanContent.charAt(i);

            if (character == '.' || character == '!'
                    || character == '?') {

                int nextPosition = i + 1;

                while (nextPosition < cleanContent.length()
                        && Character.isWhitespace(
                                cleanContent.charAt(nextPosition))) {
                    nextPosition++;
                }

                if (nextPosition < cleanContent.length()) {
                    candidateStarts.add(nextPosition);
                }
            }
        }

        // Also consider passages positioned around each query match.
        for (String term : queryTerms) {

            Pattern pattern = createTermPattern(term);
            Matcher matcher = pattern.matcher(cleanContent);

            while (matcher.find()) {

                int candidateStart = Math.max(
                        0,
                        matcher.start() - CONTEXT_BEFORE_MATCH
                );

                candidateStarts.add(candidateStart);
            }
        }

        int bestStart = 0;
        int bestEnd = Math.min(
                SNIPPET_LENGTH,
                cleanContent.length()
        );

        int bestScore = -1;

        // Compare candidate passages and select the most relevant one.
        for (int candidate : candidateStarts) {

            int start = moveToWordBoundary(
                    cleanContent,
                    candidate
            );

            int end = Math.min(
                    start + SNIPPET_LENGTH,
                    cleanContent.length()
            );

            if (end < cleanContent.length()) {

                int previousSpace = cleanContent.lastIndexOf(
                        ' ',
                        end
                );

                if (previousSpace > start) {
                    end = previousSpace;
                } else {

                    int nextSpace = cleanContent.indexOf(
                            ' ',
                            end
                    );

                    if (nextSpace >= 0) {
                        end = nextSpace;
                    }
                }
            }

            if (end <= start) {
                continue;
            }

            String passage = cleanContent.substring(start, end);

            int score = calculatePassageScore(
                    passage,
                    queryTerms
            );

            if (score > bestScore) {

                bestScore = score;
                bestStart = start;
                bestEnd = end;
            }
        }

        String snippet = cleanContent
                .substring(bestStart, bestEnd)
                .trim();

        if (bestStart > 0) {
            snippet = "..." + snippet;
        }

        if (bestEnd < cleanContent.length()) {
            snippet += "...";
        }

        return snippet;
    }

    private int calculatePassageScore(
            String passage,
            Set<String> queryTerms
    ) {

        int score = 0;

        for (String term : queryTerms) {

            Matcher matcher = createTermPattern(term)
                    .matcher(passage);

            if (matcher.find()) {

                // Reward passages containing more distinct query terms.
                score += 100;

                // Also reward repeated occurrences of matching terms.
                score += 1;

                while (matcher.find()) {
                    score++;
                }
            }
        }

        return score;
    }

    private Pattern createTermPattern(String term) {

        return Pattern.compile(
                "(?i)(?<![a-z0-9])"
                        + Pattern.quote(term)
                        + "(?![a-z0-9])"
        );
    }

    private int moveToWordBoundary(
            String content,
            int position
    ) {

        if (position <= 0) {
            return 0;
        }

        int nextSpace = content.indexOf(' ', position);

        if (nextSpace < 0) {
            return position;
        }

        return nextSpace + 1;
    }

    public SearchResponse search(
            String query,
            int page,
            int pageSize
    ) {

        if (page < 1) {
            throw new IllegalArgumentException(
                    "Page number must be at least 1."
            );
        }

        if (pageSize < 1 || pageSize > 100) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 100."
            );
        }

        List<SearchResult> allResults = search(query);

        int totalResults = allResults.size();

        int totalPages = totalResults == 0
                ? 0
                : (int) Math.ceil(
                        (double) totalResults / pageSize
                );

        if (totalResults == 0) {
            return new SearchResponse(
                    List.of(),
                    page,
                    pageSize,
                    0
            );
        }

        if (page > totalPages) {
            return new SearchResponse(
                    List.of(),
                    page,
                    pageSize,
                    totalResults
            );
        }

        int start = (int) ((long) (page - 1) * pageSize);

        int end = Math.min(
                start + pageSize,
                totalResults
        );

        List<SearchResult> pageResults =
                allResults.subList(start, end);

        return new SearchResponse(
                pageResults,
                page,
                pageSize,
                totalResults
        );
    }
}

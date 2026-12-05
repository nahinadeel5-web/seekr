
package com.seekr.search;

public class SearchEvaluation {

    private final double precisionAtK;
    private final double recallAtK;
    private final double reciprocalRankAtK;
    private final int returnedCount;
    private final int relevantReturnedCount;

    public SearchEvaluation(
            double precisionAtK,
            double recallAtK,
            double reciprocalRankAtK,
            int returnedCount,
            int relevantReturnedCount
    ) {

        this.precisionAtK = precisionAtK;
        this.recallAtK = recallAtK;
        this.reciprocalRankAtK = reciprocalRankAtK;
        this.returnedCount = returnedCount;
        this.relevantReturnedCount = relevantReturnedCount;
    }

    public double getPrecisionAtK() {
        return precisionAtK;
    }

    public double getRecallAtK() {
        return recallAtK;
    }

    public double getReciprocalRankAtK() {
        return reciprocalRankAtK;
    }

    public int getReturnedCount() {
        return returnedCount;
    }

    public int getRelevantReturnedCount() {
        return relevantReturnedCount;
    }
}

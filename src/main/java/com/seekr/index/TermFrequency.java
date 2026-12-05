
package com.seekr.index;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TermFrequency {

    public Map<String, Integer> calculate(List<String> tokens) {

        Map<String, Integer> frequencies = new HashMap<>();

        for (String token : tokens) {

            frequencies.put(
                    token,
                    frequencies.getOrDefault(token, 0) + 1
            );
        }

        return frequencies;
    }
}
